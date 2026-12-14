package com.hbm.port.block.fluidvalves;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port-only invisible cell of the 3 x 1 x 1 flow control pump ({@code BlockDummyable} dimensions
 * {@code {0, 0, 0, 0, 1, 1}}). {@code FACING} is copied from the core; {@code OUT} marks the cell
 * in the {@code FACING} direction. It is a full cube with no rendering, like the original dummy
 * block, carries the port entity and forwards right clicks (identifier / GUI) to the core.
 */
public class FlowControlPumpPartBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty OUT = BooleanProperty.create("out");

    public FlowControlPumpPartBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OUT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OUT);
    }

    public static BlockPos corePos(BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        return state.getValue(OUT) ? pos.relative(facing.getOpposite()) : pos.relative(facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FlowControlPumpPartEntity(pos, state);
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return FlowControlPumpBlock.useAtCore(level, player, hand, corePos(pos, state));
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) FlowControlPumpParts.dismantle(level, corePos(pos, state));
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
