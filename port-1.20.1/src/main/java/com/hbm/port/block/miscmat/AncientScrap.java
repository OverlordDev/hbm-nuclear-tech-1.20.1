package com.hbm.port.block.miscmat;

import com.hbm.port.block.gases.GasesRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * {@code BlockOutgas(Material.iron, true, 1, true, true)} for {@code ancient_scrap}:
 * hardness 100, resistance 6000, stone sound, radon-tomb gas on random tick, on all six air
 * neighbours with a 1/3 chance per neighbour change, at the block position on harvest and in the
 * 5x5x5 shell with 0 < |x+y+z| < 5 on removal. The original {@code rate = 1} only fed
 * {@code tickRate}, which nothing scheduled; {@code setTickRandomly(true)} is {@code randomTicks()}.
 */
final class AncientScrap extends Block {
    AncientScrap() {
        super(MiscMatRegistration.solid(100F, 6000F).randomTicks());
    }

    private static void emit(Level level, BlockPos pos) {
        if (level.getBlockState(pos).is(Blocks.AIR)) {
            level.setBlockAndUpdate(pos, GasesRegistration.GAS_RADON_TOMB.get().defaultBlockState());
        }
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        emit(level, pos.relative(Direction.from3DDataValue(random.nextInt(6))));
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos from, boolean moving) {
        if (!level.isClientSide && level.random.nextInt(3) == 0) {
            for (Direction direction : Direction.values()) emit(level, pos.relative(direction));
        }
    }

    /** {@code dropBlockAsItemWithChance} with {@code onBreak = true}: the block position becomes gas. */
    @Override
    public void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean xp) {
        super.spawnAfterBreak(state, level, pos, tool, xp);
        emit(level, pos);
    }

    /** {@code BlockOutgas.breakBlock}: the same 5x5x5 shell test as the original, including |x+y+z|. */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        super.onRemove(state, level, pos, next, moving);
        if (level.isClientSide || next.is(this)) return;
        for (int x = -2; x <= 2; x++) for (int y = -2; y <= 2; y++) for (int z = -2; z <= 2; z++) {
            int sum = Math.abs(x + y + z);
            if (sum > 0 && sum < 5) emit(level, pos.offset(x, y, z));
        }
    }
}
