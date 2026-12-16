package com.hbm.port.machine.fusion;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code MachineFusionKlystron} and {@code MachineFusionKlystronCreative}.
 *
 * <p>The original klystrons are 8 x 5 x 4 dummyables whose functional part is the core block and
 * whose only visible shape is the {@code fusion_klystron} model; the port collapses them into the
 * single functional block with the original front facing (the side the player faces when placing,
 * which is also where the original energy and air ports are). The klystron beam leaves through
 * the opposite side; see {@link FusionKlystronEntity#nodePos}.</p>
 */
public class FusionKlystronBlock extends BaseEntityBlock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private final boolean creative;

    public FusionKlystronBlock(Properties properties, boolean creative) {
        super(properties);
        this.creative = creative;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public boolean isCreative() {
        return this.creative;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    @Nullable
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return this.creative ? new FusionKlystronCreativeEntity(pos, state) : new FusionKlystronEntity(pos, state);
    }

    @Override
    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return this.creative
                    ? createTickerHelper(type, FusionRegistration.FUSION_KLYSTRON_CREATIVE_ENTITY.get(), FusionKlystronCreativeEntity::clientTick)
                    : createTickerHelper(type, FusionRegistration.FUSION_KLYSTRON_ENTITY.get(), FusionKlystronEntity::clientTick);
        }
        if (this.creative) {
            return createTickerHelper(type, FusionRegistration.FUSION_KLYSTRON_CREATIVE_ENTITY.get(), FusionKlystronCreativeEntity::serverTick);
        }
        return createTickerHelper(type, FusionRegistration.FUSION_KLYSTRON_ENTITY.get(), FusionKlystronEntity::serverTick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (this.creative || player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof FusionKlystronEntity klystron) player.openMenu(klystron);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static Direction facing(BlockState state) {
        return state.hasProperty(FACING) ? state.getValue(FACING) : Direction.NORTH;
    }
}
