package com.hbm.port.block.rad2;

import com.hbm.port.block.radiation.RadiationBlocksRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.blocks.bomb.CrystalVirus} ({@code crystal_virus}): Material.iron,
 * hardness 15, resistance infinity, randomly ticking.
 *
 * <p>While {@code GeneralConfig.enableVirus} is enabled (original config default false) a random
 * tick converts each of the six neighbors in +X, +Y, +Z, -X, -Y, -Z order to Dark Crystal unless
 * it is already Dark Crystal, air, Hardened Dark Crystal or Pulsating Crystal, then converts
 * itself to Hardened Dark Crystal. With the config off the tick does nothing. A neighbor change
 * converts this block to Hardened Dark Crystal when all six neighbors are air, Dark Crystal,
 * Hardened Dark Crystal or Pulsating Crystal, matching the original condition.</p>
 */
final class CrystalVirus extends Block {
    private static final Direction[] ORDER = {Direction.EAST, Direction.UP, Direction.SOUTH,
            Direction.WEST, Direction.DOWN, Direction.NORTH};

    CrystalVirus(Properties properties) { super(properties); }

    private boolean susceptible(BlockState state) {
        return !state.isAir() && !state.is(this) && !state.is(RadiationBlocksRegistration.CRYSTAL.get())
                && !state.is(Rad2Registration.CRYSTAL_PULSAR.get());
    }

    private void virusTick(ServerLevel level, BlockPos pos) {
        if (!Rad2Registration.ENABLE_VIRUS.get()) return;
        for (Direction direction : ORDER) {
            BlockPos target = pos.relative(direction);
            if (susceptible(level.getBlockState(target))) {
                level.setBlock(target, defaultBlockState(), 3);
            }
        }
        level.setBlock(pos, RadiationBlocksRegistration.CRYSTAL.get().defaultBlockState(), 3);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        virusTick(level, pos);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        virusTick(level, pos);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from,
            boolean moving) {
        if (level.isClientSide) return;
        for (Direction direction : ORDER) {
            if (susceptible(level.getBlockState(pos.relative(direction)))) return;
        }
        level.setBlock(pos, RadiationBlocksRegistration.CRYSTAL.get().defaultBlockState(), 3);
    }
}
