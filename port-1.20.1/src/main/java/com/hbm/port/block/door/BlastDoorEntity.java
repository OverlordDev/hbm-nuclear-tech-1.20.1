package com.hbm.port.block.door;

import com.hbm.port.item.lock.ILockable;
import com.hbm.port.item.lock.LockLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityBlastDoor}.
 *
 * <p>The original state machine, unchanged: {@code state} is 0 closed, 1 moving, 2 open;
 * {@code open()} is only accepted from 0 and {@code close()} only from 2; while moving the timer
 * counts up and one segment is removed every {@value #STEP_TICKS} ticks from the bottom up when
 * opening (segment 1 immediately, 2 at 20, 3 at 40, 4 at 60, 5 at 80) and restored from the top
 * down when closing (5 at 20, 4 at 40, 3 at 60, 2 at 80, 1 at 100); at
 * {@value #OPEN_TICKS} ticks the move finishes. The sixth segment is the fixed lintel and is never
 * removed, exactly like the original, which only ever handled {@code y + 1 .. y + 5}.</p>
 *
 * <p>Redstone: the original condition is {@code (!isLocked() && powered(x, y, z)) ||
 * powered(x, y + 6, z)} (the {@code &&} binds tighter, so the lintel can open a locked door); the
 * {@code redstoned} latch makes it a rising edge only. Six horizontal neighbours with the same lock
 * open and close together through {@code openNeigh}/{@code closeNeigh}.</p>
 *
 * <p>Locking: the original block extended {@code TileEntityLockableBase}; this port implements
 * {@link ILockable} with the same NBT keys, so {@code ItemLock} padlocks, matching keys,
 * pin-picking and the counterfeit key kit all apply through {@link LockLogic}. Locking a core
 * still propagates to unlocked horizontal neighbours through {@link #lockNeigh()}.</p>
 */
public class BlastDoorEntity extends BlockEntity implements ILockable {
    /** {@code timer >= 100} finishes opening or closing. */
    public static final int OPEN_TICKS = 100;
    /** {@code timer >= 20` per segment. */
    public static final int STEP_TICKS = 20;
    /** Segments 1..5 move; segment 6 is the fixed lintel. */
    public static final int MOVING_SEGMENTS = 5;
    public static final int STATE_CLOSED = 0;
    public static final int STATE_MOVING = 1;
    public static final int STATE_OPEN = 2;

    public boolean isOpening;
    public int state = STATE_CLOSED;
    public int timer;
    public boolean redstoned;
    public long sysTime;

    private int lock;
    private boolean locked;
    private double lockMod = 0.1D;
    private boolean cheesable = true;

    public BlastDoorEntity(BlockPos pos, BlockState state) {
        super(DoorRegistration.BLAST_DOOR_ENTITY.get(), pos, state);
    }

    public static void tick(Level level, BlockPos pos, BlockState state, BlastDoorEntity door) {
        door.tick();
    }

    /** {@code TileEntityBlastDoor.updateEntity}, server half (the client half was the TESR packet). */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;

        boolean powered = (!this.locked && this.level.hasNeighborSignal(this.worldPosition))
                || this.level.hasNeighborSignal(this.worldPosition.above(BlastDoorBlock.SEGMENTS));
        if (powered) {
            if (!this.redstoned) this.tryToggle();
            this.redstoned = true;
        } else {
            this.redstoned = false;
        }

        if (this.state != STATE_MOVING) {
            this.timer = 0;
            return;
        }

        this.timer++;
        if (this.isOpening) {
            for (int i = 1; i <= MOVING_SEGMENTS; i++) {
                if (this.timer >= (i - 1) * STEP_TICKS) removeSegment(i);
            }
            if (this.timer >= OPEN_TICKS) finishOpen();
        } else {
            for (int i = MOVING_SEGMENTS; i >= 1; i--) {
                if (this.timer >= (MOVING_SEGMENTS - i + 1) * STEP_TICKS) placeSegment(i);
            }
            if (this.timer >= OPEN_TICKS) finishClose();
        }
    }

    public void open() {
        if (this.state != STATE_CLOSED) return;
        this.isOpening = true;
        this.state = STATE_MOVING;
        this.sysTime = System.currentTimeMillis();
        play(DoorRegistration.REACTOR_START, 0.5F, 0.75F);
        this.setChanged();
    }

    public void close() {
        if (this.state != STATE_OPEN) return;
        this.isOpening = false;
        this.state = STATE_MOVING;
        this.sysTime = System.currentTimeMillis();
        play(DoorRegistration.REACTOR_START, 0.5F, 0.75F);
        this.setChanged();
    }

    public void finishOpen() {
        this.state = STATE_OPEN;
        play(DoorRegistration.REACTOR_STOP, 0.5F, 1.0F);
        this.setChanged();
    }

    public void finishClose() {
        this.state = STATE_CLOSED;
        play(DoorRegistration.REACTOR_STOP, 0.5F, 1.0F);
        this.setChanged();
    }

    public boolean canOpen() { return this.state == STATE_CLOSED; }
    public boolean canClose() { return this.state == STATE_OPEN; }

    public void tryToggle() {
        if (canOpen()) {
            open();
            openNeigh();
        } else if (canClose()) {
            close();
            closeNeigh();
        }
    }

    /** {@code TileEntityBlastDoor.openNeigh}: every unlocked neighbour with the same lock opens too. */
    public void openNeigh() {
        propagate(true);
    }

    public void closeNeigh() {
        propagate(false);
    }

    public void lockNeigh() {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (!(this.level.getBlockEntity(this.worldPosition.relative(direction)) instanceof BlastDoorEntity other)) continue;
            if (other.locked) continue;
            other.setPins(this.lock);
            other.lock();
            other.setMod(this.lockMod);
        }
    }

    private void propagate(boolean opening) {
        if (this.level == null) return;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (!(this.level.getBlockEntity(this.worldPosition.relative(direction)) instanceof BlastDoorEntity other)) continue;
            if (opening ? !other.canOpen() : !other.canClose()) continue;
            if (other.locked && other.lock != this.lock) continue;
            if (opening) other.open();
            else other.close();
            if (opening) other.openNeigh();
            else other.closeNeigh();
        }
    }

    private void removeSegment(int index) {
        BlockPos pos = this.worldPosition.above(index);
        if (!this.level.getBlockState(pos).is(DoorRegistration.BLAST_DOOR_PART.get())) return;
        BlastDoorPartBlock.safeBreak = true;
        try {
            this.level.removeBlock(pos, false);
        } finally {
            BlastDoorPartBlock.safeBreak = false;
        }
    }

    private void placeSegment(int index) {
        BlastDoorBlock.placeSegment(this.level, this.worldPosition, index, true);
    }

    private void play(SoundEvent sound, float volume, float pitch) {
        if (this.level == null) return;
        this.level.playSound(null, this.worldPosition, sound, SoundSource.BLOCKS, volume, pitch);
    }

    /// LOCKING ///
    public boolean isLocked() { return this.locked; }

    public void lock() {
        this.locked = true;
        this.setChanged();
        this.lockNeigh();
    }

    public void unlock() {
        this.locked = false;
        this.setChanged();
    }

    public void setPins(int pins) {
        this.lock = pins;
        this.setChanged();
    }

    public int getPins() { return this.lock; }

    public void setMod(double mod) {
        this.lockMod = mod;
        this.setChanged();
    }

    public double getMod() { return this.lockMod; }

    @Override public boolean isCheesable() { return this.cheesable; }

    @Override public void setCheesable(boolean cheesable) {
        this.cheesable = cheesable;
        this.setChanged();
    }

    /** {@code TileEntityLockableBase.canAccess}. */
    @Override public boolean canAccess(Player player) {
        return LockLogic.canAccess(this, player);
    }

    /// NBT ///
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.isOpening = tag.getBoolean("isOpening");
        this.state = tag.getInt("state");
        this.sysTime = tag.getLong("sysTime");
        this.timer = tag.getInt("timer");
        this.redstoned = tag.getBoolean("redstoned");
        this.lock = tag.getInt("lock");
        this.cheesable = tag.getBoolean("cheesable");
        this.locked = tag.getBoolean("isLocked");
        if (tag.contains("lockMod")) this.lockMod = tag.getDouble("lockMod");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("isOpening", this.isOpening);
        tag.putInt("state", this.state);
        tag.putLong("sysTime", this.sysTime);
        tag.putInt("timer", this.timer);
        tag.putBoolean("redstoned", this.redstoned);
        tag.putInt("lock", this.lock);
        tag.putBoolean("cheesable", this.cheesable);
        tag.putBoolean("isLocked", this.locked);
        tag.putDouble("lockMod", this.lockMod);
    }
}
