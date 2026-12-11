package com.hbm.port.block.deco;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of com.hbm.blocks.generic.ReinforcedLamp. The original kept two blocks: the lit variant
 * swaps itself for the unlit one four ticks after it loses redstone power, the unlit variant
 * swaps for the lit one as soon as it gets power. Only the lit block emits light and only the
 * unlit block is shown in the creative tab, exactly like the original.
 */
public class ReinforcedLampBlock extends Block {
    private final boolean lit;

    public ReinforcedLampBlock(boolean lit, Properties properties) {
        super(properties);
        this.lit = lit;
    }

    public boolean isLit() {
        return this.lit;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        update(level, pos);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        update(level, pos);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (this.lit && !level.hasNeighborSignal(pos)) {
            level.setBlock(pos, Deco2Registration.REINFORCED_LAMP_OFF.get().defaultBlockState(), 2);
        }
    }

    private void update(Level level, BlockPos pos) {
        if (level.isClientSide) return;
        if (this.lit && !level.hasNeighborSignal(pos)) {
            level.scheduleTick(pos, this, 4);
        } else if (!this.lit && level.hasNeighborSignal(pos)) {
            level.setBlock(pos, Deco2Registration.REINFORCED_LAMP_ON.get().defaultBlockState(), 2);
        }
    }
}
