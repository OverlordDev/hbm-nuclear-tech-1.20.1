package com.hbm.port.machine.ironfurnace;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Invisible dummy of the iron furnace. The blockstate stores the cell of the part inside the
 * 2 x 2 x 2 volume (dx/dy/dz relative to the core corner) plus the core facing, from which
 * {@link #core(BlockPos, BlockState)} reconstructs the core position, like the blast furnace
 * part block does.
 */
public class IronFurnacePartBlock extends Block {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, 1);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, 1);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, 1);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public IronFurnacePartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(DX, 0).setValue(DY, 0).setValue(DZ, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING, DX, DY, DZ); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    public static BlockPos core(BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        return pos.relative(facing, state.getValue(DX))
                .relative(facing.getCounterClockWise(), state.getValue(DZ))
                .below(state.getValue(DY));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        if (level.getBlockEntity(core) instanceof IronFurnaceEntity furnace) {
            if (!level.isClientSide) player.openMenu(furnace);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            IronFurnaceBlock.dismantle(level, core(pos, state), state.getValue(FACING), true);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
