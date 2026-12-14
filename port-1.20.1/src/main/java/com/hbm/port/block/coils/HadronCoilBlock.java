package com.hbm.port.block.coils;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.blocks.machine.BlockHadronCoil}. The original was a plain full-cube
 * {@code Material.iron} block with no tile entity, GUI, tooltip, drops override, light, random
 * tick or stat accessors. Its only behaviour was the connected-texture link rule:
 * {@code canConnect} returned {@code block instanceof BlockHadronCoil}, so all nine variants form
 * one connection group regardless of coil type.
 *
 * <p>The 1.7.10 {@code CT} renderer is not ported; the port block renders as a static full cube
 * using the original {@code hadron_coil_<variant>.png} texture. {@link #canConnect} keeps the
 * exact original rule available for a future CT renderer and for contract tests.</p>
 */
public class HadronCoilBlock extends Block {
    public HadronCoilBlock(Properties properties) {
        super(properties);
    }

    /**
     * Port of {@code BlockHadronCoil.canConnect(IBlockAccess, int, int, int, Block)}: any coil
     * connects to any coil variant. The original ignored the world and coordinates.
     */
    public boolean canConnect(LevelReader level, BlockPos pos, Block block) {
        return block instanceof HadronCoilBlock;
    }

    /** The same original rule applied to a neighbouring block state. */
    public boolean canConnect(BlockState neighbor) {
        return neighbor.getBlock() instanceof HadronCoilBlock;
    }
}
