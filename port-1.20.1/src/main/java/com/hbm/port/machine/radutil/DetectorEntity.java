package com.hbm.port.machine.radutil;

import com.hbm.port.api.energy.IEnergyReceiver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineDetector}.
 *
 * <p>The original keeps a five-HE buffer. Each server tick it receives power from its six ports,
 * sets metadata 1 and consumes one HE when the buffer is positive, and otherwise sets metadata 0.
 * The maximum, the one-HE-per-tick decay and {@link ConnectionPriority#HIGH} are unchanged; the
 * original port layout (all six sides) is kept. One tick of power therefore produces a one-tick
 * redstone pulse, exactly as before.</p>
 *
 * <p>The original does not write its transient {@code power} field to NBT (only the inherited
 * muffled/tilted flags are saved), so a reload drops the pulse. The port keeps that behaviour; the
 * block state flag itself is part of the saved block state and is cleared by the next tick.</p>
 */
public class DetectorEntity extends BlockEntity implements IEnergyReceiver {
    /** Original {@code getMaxPower()}: 5. */
    public static final long MAX_POWER = 5L;

    private long power;
    private boolean unloaded;

    public DetectorEntity(BlockPos pos, BlockState state) {
        super(RadUtilRegistration.DETECTOR_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DetectorEntity entity) {
        entity.tick();
    }

    /** {@code TileEntityMachineDetector.updateEntity}, server branch. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;

        int state = 0;
        if (this.power > 0) {
            state = 1;
            this.power--;
        }

        BlockState current = this.getBlockState();
        if (current.getValue(PowerDetectorBlock.POWERED) != (state == 1)) {
            this.level.setBlock(this.worldPosition, current.setValue(PowerDetectorBlock.POWERED, state == 1), 3);
        }
    }

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public ConnectionPriority getPriority() { return ConnectionPriority.HIGH; }
    @Override public boolean canConnect(Direction side) { return true; }

    @Override public boolean isLoaded() {
        return !this.unloaded && !this.isRemoved() && this.level != null;
    }

    @Override public void onChunkUnloaded() {
        super.onChunkUnloaded();
        this.unloaded = true;
    }

    @Override public void setRemoved() {
        super.setRemoved();
        this.unloaded = true;
    }

    @Override public void clearRemoved() {
        super.clearRemoved();
        this.unloaded = false;
    }
}
