package com.hbm.port.block.crane;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.blocks.network.CranePartitioner} (the original "Acidizer Input
 * Partitioner"): material iron, hardness 5, resistance 10, horizontal placement, 0.75 high block.
 */
public class CranePartitionerBlock extends CraneBlock {
    public CranePartitionerBlock(Properties properties) { super(properties); }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CranePartitionerEntity(pos, state);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Player player = context.getPlayer();
        Direction facing = player == null ? Direction.NORTH : Direction.fromYRot(player.getYRot()).getOpposite();
        if (!facing.getAxis().isHorizontal()) facing = Direction.NORTH;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, CraneRegistration.CRANE_PARTITIONER_ENTITY.get(), CraneBlockEntity::tick);
    }
}
