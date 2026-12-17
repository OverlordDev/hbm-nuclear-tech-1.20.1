package com.hbm.port.machine.rbmk;

import com.hbm.port.api.energy.IEnergyReceiver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityRBMKControl}: extraction level, target level and the original
 * 0.00277 per-tick movement (about 18 seconds for the full travel), scaled by the control
 * speed dial. {@code level} is the original extraction value: 0 blocks the stream completely,
 * 1 passes it unchanged.
 *
 * <p>The original {@code isPowered()} blocks also need 5,000 HE per movement tick from a cable
 * below the column, with a 50,000 HE buffer. The port keeps the same numbers through
 * {@link IEnergyReceiver}: the cable network fills {@link #power} over the bottom face and the
 * own tick drains it exactly like {@code TileEntityRBMKControl.updateEntity}. The unpowered
 * manual and automatic controls keep the original zero capacity and never connect.</p>
 */
public abstract class RbmkControlEntity extends RbmkColumnEntity implements IEnergyReceiver {
    public static final double SPEED = 0.00277D;
    public static final long CONSUMPTION = 5_000L;
    public static final long MAX_POWER = CONSUMPTION * 10L;

    public double lastLevel;
    public double level;
    public double targetLevel;
    public boolean hasPower = true;
    public long power;

    /** {@code TileEntityRBMKControl.isLidRemovable}: the control column carries its own fixed cover. */
    @Override
    public boolean isLidRemovable() {
        return false;
    }

    protected RbmkControlEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** {@code TileEntityRBMKControl.isPowered}. */
    public boolean isPowered() {
        return this.getBlockState().getBlock() instanceof RbmkPoweredBlock powered && powered.isPoweredColumn();
    }

    @Override
    public void tickColumn() {
        this.hasPower = true;
        if (this.isPowered() && this.power < CONSUMPTION) this.hasPower = false;

        this.lastLevel = this.level;

        if (this.hasPower) {
            if (this.level < this.targetLevel) {
                this.level += SPEED * RBMKDials.getControlSpeed(this.getLevel());
                if (this.level > this.targetLevel) this.level = this.targetLevel;
            }
            if (this.level > this.targetLevel) {
                this.level -= SPEED * RBMKDials.getControlSpeed(this.getLevel());
                if (this.level < this.targetLevel) this.level = this.targetLevel;
            }
            if (this.isPowered() && this.level != this.lastLevel) this.power -= CONSUMPTION;
        }

        super.tickColumn();
    }

    public void setTarget(double target) {
        this.targetLevel = target;
    }

    public double getMult() {
        return this.level;
    }

    @Override
    public long getPower() {
        return this.power;
    }

    @Override
    public void setPower(long power) {
        this.power = power;
    }

    @Override
    public long getMaxPower() {
        return this.isPowered() ? MAX_POWER : 0L;
    }

    @Override
    public long getReceiverSpeed() {
        return MAX_POWER;
    }

    @Override
    public boolean canConnect(Direction dir) {
        return this.isPowered() && dir == Direction.DOWN;
    }

    /** {@code TileEntityRBMKControl.getPriority}: the original LOW, not NORMAL. */
    @Override
    public ConnectionPriority getPriority() {
        return ConnectionPriority.LOW;
    }

    @Override
    public boolean isLoaded() {
        return !this.isRemoved() && this.getLevel() != null;
    }

    /** GUI/network state, not a 1.7.10 NBT key. */
    public CompoundTag settingsTag() {
        CompoundTag data = new CompoundTag();
        data.putDouble("level", this.targetLevel);
        data.putDouble("extraction", this.level);
        data.putBoolean("auto", false);
        return data;
    }

    /** Applies a {@link #settingsTag()} on the client; the server uses {@code receiveControl}. */
    public void applySettings(CompoundTag data) {
        if (data.contains("level")) this.setTarget(data.getDouble("level"));
    }

    @Override
    public RbmkType getRbmkType() {
        return RbmkType.CONTROL_ROD;
    }

    @Override
    public RbmkColumnType getConsoleType() {
        return RbmkColumnType.CONTROL;
    }

    /** {@code TileEntityRBMKControl.getNBTForConsole}. */
    @Override
    public CompoundTag getNBTForConsole() {
        CompoundTag data = new CompoundTag();
        data.putDouble("level", this.level);
        data.putDouble("targetLevel", this.targetLevel);
        return data;
    }

    /** {@code TileEntityRBMKControl.onMelt}: rod debris, graphite when moderated, then the melt. */
    @Override
    public void onMelt(int reduce) {
        if (this.isModerated()) {
            int count = 2 + this.getLevel().random.nextInt(2);
            for (int i = 0; i < count; i++) this.spawnDebris(RbmkDebrisType.GRAPHITE);
        }
        int count = 2 + this.getLevel().random.nextInt(2);
        for (int i = 0; i < count; i++) this.spawnDebris(RbmkDebrisType.ROD);
        this.standardMelt(reduce);
    }

    @Override
    public void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putDouble("level", this.level);
        tag.putDouble("targetLevel", this.targetLevel);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.level = tag.getDouble("level");
        this.targetLevel = tag.getDouble("targetLevel");
    }
}
