package com.hbm.port.machine.rbmk;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code RBMKDebrisDigamma}: two ticks after placement it overwrites every directly
 * adjacent debris shell that is not itself digamma, then stops. The original also accepts
 * {@code corium_block} and {@code block_corium}; neither block is ported, so only the debris
 * branches remain.
 */
public class RbmkDigammaDebrisBlock extends RbmkDebrisBlock {
    public RbmkDigammaDebrisBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide) level.scheduleTick(pos, this, 2);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        for (Direction dir : Direction.values()) {
            BlockPos neighbour = pos.relative(dir);
            Block block = level.getBlockState(neighbour).getBlock();
            if (block instanceof RbmkDebrisBlock && !(block instanceof RbmkDigammaDebrisBlock)) {
                level.setBlock(neighbour, this.defaultBlockState(), 3);
            }
        }
    }
}
