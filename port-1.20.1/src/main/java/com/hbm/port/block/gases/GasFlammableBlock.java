package com.hbm.port.block.gases;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code BlockGasFlammable}: colour (0.8, 0.8, 0.2), fire sources fire/lava/torch/lit
 * pumpkin (the Tinkers' Construct stone torch compat is skipped: TIC is not ported), 1/3 vertical
 * else horizontal movement, horizontal fallback, delay 16..20, 1/20 dissipation when the block
 * below is air, combusts into fire when any of the six neighbours is a fire source, when a burning
 * entity is inside, or when a fire source is placed next to it (neighbour change schedules a
 * 2-tick update without touching the dormant flag). {@code isFlammable} is always true.
 */
public class GasFlammableBlock extends GasBlock {
    private static final Set<Block> FIRE_SOURCES =
            Set.of(Blocks.FIRE, Blocks.LAVA, Blocks.TORCH, Blocks.JACK_O_LANTERN);

    public GasFlammableBlock(Properties properties) {
        super(0.8F, 0.8F, 0.2F, properties);
    }

    @Override
    public Direction getFirstDirection(ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) == 0) return Direction.from3DDataValue(random.nextInt(2));
        return randomHorizontal(random);
    }

    @Override
    public Direction getSecondDirection(ServerLevel level, BlockPos pos, RandomSource random) {
        return randomHorizontal(random);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.isClientSide) {
            for (Direction dir : Direction.values()) {
                if (isFireSource(level.getBlockState(pos.relative(dir)).getBlock())) {
                    combust(level, pos);
                    return;
                }
            }
            if (random.nextInt(20) == 0 && level.getBlockState(pos.below()).is(Blocks.AIR)) {
                removeGas(level, pos);
                return;
            }
        }
        super.tick(state, level, pos, random);
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!level.isClientSide && entity.isOnFire()) {
            combust(level, pos);
        }
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
            BlockPos neighborPos, boolean movedByPiston) {
        if (level.isClientSide) return;
        for (Direction dir : Direction.values()) {
            if (isFireSource(level.getBlockState(pos.relative(dir)).getBlock())) {
                level.scheduleTick(pos, this, 2);
            }
        }
    }

    protected void combust(Level level, BlockPos pos) {
        level.setBlock(pos, Blocks.FIRE.defaultBlockState(), Block.UPDATE_ALL);
    }

    public boolean isFireSource(Block block) {
        return FIRE_SOURCES.contains(block);
    }

    @Override
    public boolean isFlammable(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return true;
    }

    @Override
    public int getDelay(Level level, RandomSource random) {
        return random.nextInt(5) + 16;
    }
}
