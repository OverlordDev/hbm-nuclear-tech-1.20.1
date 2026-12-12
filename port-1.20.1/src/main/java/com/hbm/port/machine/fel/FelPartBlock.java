package com.hbm.port.machine.fel;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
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
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Invisible dummy of the FEL, the 1.20 counterpart of the metadata-6..11 dummy blocks. The state
 * stores the facing frame offsets (depth 0..6, side 0..2, height 0..2) so the part can find its
 * core; the energy port cell carries a {@link FelPartEntity}, all other dummies have no block
 * entity, exactly like the original {@code TileEntityProxyEnergy} split.
 */
public class FelPartBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty DEPTH = IntegerProperty.create("depth", 0, FelLayout.BACK + FelLayout.FRONT);
    public static final IntegerProperty SIDE = IntegerProperty.create("side", 0, FelLayout.SIDE * 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, FelLayout.HEIGHT);
    public static final BooleanProperty PORT = BooleanProperty.create("port");
    /** The original 7 x 3 x 3 volume; the dummies use the full block shape. */
    private static final VoxelShape SHAPE = Shapes.block();

    public FelPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(DEPTH, FelLayout.BACK).setValue(SIDE, FelLayout.SIDE).setValue(DY, 0).setValue(PORT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, DEPTH, SIDE, DY, PORT);
    }

    @Override public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PORT) ? new FelPartEntity(pos, state) : null;
    }

    public static BlockPos core(BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        return pos.relative(facing, -(state.getValue(DEPTH) - FelLayout.BACK))
                .relative(facing.getClockWise(), -(state.getValue(SIDE) - FelLayout.SIDE))
                .below(state.getValue(DY));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        if (level.getBlockEntity(core) instanceof FelEntity fel) {
            if (!level.isClientSide && !player.isShiftKeyDown()) player.openMenu(fel);
            return player.isShiftKeyDown() ? InteractionResult.PASS : InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            FelBlock.dismantle(level, core(pos, state), state.getValue(FACING), true);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
