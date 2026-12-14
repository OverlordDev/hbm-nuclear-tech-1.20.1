package com.hbm.port.block.fluidvalves;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of {@code BasePipeAnchor} and its three subclasses {@code FluidPipeAnchor},
 * {@code ExhaustPipeAnchor} and {@code PneumoPipeAnchor}. All three are Material.iron, hardness 5,
 * resistance 10, placed with metadata equal to the clicked face ({@code FACING}) and have the
 * original collision/selection box: 4..12 px in the two perpendicular axes and 4..12 px in the
 * facing axis, extended to the attachment face (the opposite of {@code FACING}). The TESR models
 * are replaced by a static box model per anchor using the byte-identical original
 * {@code pipe_anchor*.png} atlas texture.
 */
public class PipeAnchorBlock extends BaseEntityBlock {
    public enum Kind { FLUID, EXHAUST, PNEUMATIC }

    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    private static final VoxelShape[] SHAPES = new VoxelShape[6];

    static {
        double min = 4D / 16D;
        double max = 12D / 16D;
        for (Direction facing : Direction.values()) {
            Direction dir = facing.getOpposite();
            double minX = dir == Direction.WEST ? 0D : min;
            double maxX = dir == Direction.EAST ? 1D : max;
            double minY = dir == Direction.DOWN ? 0D : min;
            double maxY = dir == Direction.UP ? 1D : max;
            double minZ = dir == Direction.NORTH ? 0D : min;
            double maxZ = dir == Direction.SOUTH ? 1D : max;
            SHAPES[facing.get3DDataValue()] = Shapes.box(minX, minY, minZ, maxX, maxY, maxZ);
        }
    }

    private final Kind kind;

    public PipeAnchorBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.UP));
    }

    public Kind getKind() {
        return this.kind;
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** {@code BasePipeAnchor.onBlockPlaced}: metadata = clicked side. */
    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        return this.defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FACING).get3DDataValue()];
    }

    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES[state.getValue(FACING).get3DDataValue()];
    }

    @Override public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return switch (this.kind) {
            case FLUID -> new FluidPipeAnchorEntity(pos, state);
            case EXHAUST -> new ExhaustPipeAnchorEntity(pos, state);
            case PNEUMATIC -> new PneumoPipeAnchorEntity(pos, state);
        };
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return switch (this.kind) {
            case FLUID -> createTickerHelper(type, FluidValvesRegistration.PIPE_ANCHOR_ENTITY.get(), FluidPipeAnchorEntity::serverTick);
            case EXHAUST -> createTickerHelper(type, FluidValvesRegistration.PIPE_ANCHOR_EXHAUST_ENTITY.get(), ExhaustPipeAnchorEntity::serverTick);
            case PNEUMATIC -> null;
        };
    }

    /** Only {@code FluidPipeAnchor} handles the fluid identifier; the other two return false. */
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (this.kind != Kind.FLUID) return InteractionResult.PASS;
        return FluidValves.handleIdentifier(level, pos, player, player.getItemInHand(hand)) ? InteractionResult.CONSUME : InteractionResult.PASS;
    }
}
