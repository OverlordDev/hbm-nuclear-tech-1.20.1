package com.hbm.port.block.wands;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code com.hbm.blocks.machine.FloodlightBeam}. */
public class FloodlightBeamBlock extends BeamBaseBlock implements EntityBlock {
    FloodlightBeamBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FloodlightBeamEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != WandsRegistration.FLOODLIGHT_BEAM_ENTITY.get() ? null
                : (l, p, s, t) -> ((FloodlightBeamEntity) t).serverTick();
    }
}
