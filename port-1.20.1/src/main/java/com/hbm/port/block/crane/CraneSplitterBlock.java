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
 * Port of {@code com.hbm.blocks.network.CraneSplitter} (the original "Conveyor Splitter").
 *
 * <p>The original is a two-block {@code BlockDummyable} lying along the belt, with the core being
 * the left lane. This port collapses it to one block because there is no dummyable conveyor
 * geometry; the ratio edit therefore lives on the core: the screwdriver on the facing (front) face
 * raises the left ratio, on the back face the right ratio, shift lowers, both clamp 1..16. Both
 * ratio values and the exact {@code splitStack} state machine are unchanged.</p>
 */
public class CraneSplitterBlock extends CraneBlock {
    public CraneSplitterBlock(Properties properties) { super(properties); }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CraneSplitterEntity(pos, state);
    }

    /** The original dummyable places horizontally, like the partitioner. */
    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Player player = context.getPlayer();
        Direction facing = player == null ? Direction.NORTH : Direction.fromYRot(player.getYRot()).getOpposite();
        if (!facing.getAxis().isHorizontal()) facing = Direction.NORTH;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float hitX, float hitY,
            float hitZ, com.hbm.port.material.tool.special.SpecialToolType tool) {
        if (!(level.getBlockEntity(pos) instanceof CraneSplitterEntity splitter)) return false;
        return splitter.adjustRatio(level, player, side, tool);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, CraneRegistration.CRANE_SPLITTER_ENTITY.get(), CraneBlockEntity::tick);
    }
}
