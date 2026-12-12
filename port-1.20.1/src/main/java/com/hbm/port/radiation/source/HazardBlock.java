package com.hbm.port.radiation.source;

import com.hbm.port.radiation.RadiationData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.blocks.generic.BlockHazard}'s chunk radiation part.
 *
 * <p>The original {@code onBlockAdded} read the block item's RADIATION hazard, multiplied it by
 * 0.1 and scheduled an update after {@code tickRate(world) = 20} ticks. {@code updateTick}
 * incremented the chunk radiation by that value and rescheduled itself. The 1.20 port keeps the
 * same cadence through {@link Level#scheduleTick} and {@link Block#tick}. The original instance
 * field {@code rad} becomes {@link #getRadiation()}, recomputed from the registry; it is constant
 * for a block instance, so the observable behaviour is identical.</p>
 *
 * <p>Breaking the block does not cancel an already queued tick, exactly like 1.7.10; the tick is
 * inert because neither vanilla nor this override runs it for a position that no longer holds this
 * block. {@code BlockHotHazard}'s client particles, the beacon flag and the tooltip hooks are not
 * part of the radiation slice. This class is applied only to the storage and fuel blocks that were
 * {@code BlockHazard} in the original.</p>
 */
public class HazardBlock extends Block {
    /** {@code BlockHazard.tickRate(world)} for a radiating block. */
    public static final int TICK_RATE = 20;

    public HazardBlock(Properties properties) {
        super(properties);
    }

    /** {@code BlockHazard.rad}: the block's RADIATION hazard times 0.1. */
    public float getRadiation() {
        return HazardRegistry.getBlockRadiation(this) * 0.1F;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level.isClientSide || getRadiation() <= 0F) return;
        level.scheduleTick(pos, this, TICK_RATE);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.getBlockState(pos).is(this)) return;
        float rad = getRadiation();
        if (rad <= 0F) return;
        RadiationData.increment(level, pos.getX(), pos.getY(), pos.getZ(), rad);
        level.scheduleTick(pos, this, TICK_RATE);
    }
}
