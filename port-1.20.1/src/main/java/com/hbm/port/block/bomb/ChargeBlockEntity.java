package com.hbm.port.block.bomb;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.bomb.TileEntityCharge}: a countdown in ticks plus the
 * {@code started} flag. The original had no NBT serialisation at all (the timer was only network
 * synced and reset on reload); the port keeps the two fields and also stores them, so a world reload
 * no longer silently disarms a running charge.
 */
public class ChargeBlockEntity extends BlockEntity {
    public boolean started;
    public int timer;

    public ChargeBlockEntity(BlockPos pos, BlockState state) {
        super(ExplosivesRegistration.CHARGE_ENTITY.get(), pos, state);
    }

    /** {@code TileEntityCharge.updateEntity}. */
    public static void serverTick(Level level, BlockPos pos, BlockState state, ChargeBlockEntity charge) {
        if (!charge.started) return;
        charge.timer--;
        if (charge.timer <= 0) {
            charge.started = false;
            if (state.getBlock() instanceof BombBlock bomb) bomb.explode(level, pos);
        }
    }

    /** Remaining whole seconds, exactly the original {@code getSeconds}. */
    public String getSeconds() {
        String seconds = "" + (this.timer / 20) % 60;
        return seconds.length() == 1 ? "0" + seconds : seconds;
    }

    /** Remaining whole minutes, exactly the original {@code getMinutes}. */
    public String getMinutes() {
        String minutes = "" + this.timer / 1200;
        return minutes.length() == 1 ? "0" + minutes : minutes;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("started", this.started);
        tag.putInt("timer", this.timer);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.started = tag.getBoolean("started");
        this.timer = tag.getInt("timer");
    }

    @Override
    public CompoundTag getUpdateTag() { return this.saveWithoutMetadata(); }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
