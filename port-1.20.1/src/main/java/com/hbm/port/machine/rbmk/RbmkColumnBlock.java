package com.hbm.port.machine.rbmk;

import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of the passive RBMK column blocks ({@code RBMKBlank}, {@code RBMKModerator},
 * {@code RBMKAbsorber}, {@code RBMKReflector}). All original columns share hardness 3,
 * resistance 30 and the iron material; the multiblock shell and lids are collapsed into this
 * single block in stage 1.
 */
public class RbmkColumnBlock extends Block implements EntityBlock {
    private final BiFunction<BlockPos, BlockState, BlockEntity> factory;

    public RbmkColumnBlock(Properties properties, BiFunction<BlockPos, BlockState, BlockEntity> factory) {
        super(properties);
        this.factory = factory;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return this.factory.apply(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return (tickLevel, pos, tickState, blockEntity) -> {
            if (tickLevel instanceof ServerLevel server) RbmkSimulation.get(server).serverTick();
        };
    }
}
