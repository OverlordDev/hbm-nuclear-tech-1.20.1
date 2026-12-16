package com.hbm.port.machine.icf;

import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
 * Port of {@code com.hbm.blocks.machine.MachineICF} ({@code ModBlocks.icf}), the ICF reactor core.
 *
 * <p>The original {@code BlockDummyable} is a 17 x 6 x 3 vessel with two 17 x 3 x 2 wings and five
 * port cells; {@link IcfStructureLayout} carries the exact fillSpace union. Directly placing the
 * core uses the original offset 1 (core one cell behind the clicked anchor) and fills the 407
 * remaining cells with invisible parts. The intended construction path is
 * {@code struct_icf_core}, which scans the component shell and calls
 * {@link IcfReactorBlock#placeCore}.</p>
 *
 * <p>Material.iron, hardness 5, resistance 60, {@code block_steel} texture, no TESR. The original
 * {@code getRenderBoundingBox} and {@code getMaxRenderDistanceSquared} only served the TESR and
 * are not needed. In {@code dummyable3} the shells sit on the shared dummyable layer
 * ({@code IDummyPart} + orphan/redstone forwarding + facing-aware dismantle); the footprint
 * stays a multi-box union owned by {@link IcfStructureLayout}, so the core does not implement
 * the single-box {@code IMultiblock} contract.</p>
 */
public class IcfReactorBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> PLACING = ThreadLocal.withInitial(HashSet::new);

    public IcfReactorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = IcfStructureLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!IcfStructureLayout.canPlace(context.getLevel(), core, context.getClickedPos(), facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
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

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new IcfReactorEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, IcfRegistration.ICF_ENTITY.get(), IcfReactorEntity::serverTick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = IcfStructureLayout.coreFromAnchor(pos, facing);
        if (!core.equals(pos)) {
            Set<BlockPos> placing = PLACING.get();
            BlockPos key = pos.immutable();
            placing.add(key);
            try {
                level.removeBlock(pos, false);
            } finally {
                placing.remove(key);
                if (placing.isEmpty()) PLACING.remove();
            }
        }
        level.setBlock(core, state, 3);
        IcfStructureLayout.createParts(level, core, facing);
    }

    /** The {@code struct_icf_core} conversion: core at the scan centre and the 407 parts around it. */
    public static void placeCore(Level level, BlockPos core, Direction facing) {
        level.setBlock(core, IcfRegistration.ICF.get().defaultBlockState().setValue(FACING, facing), 3);
        IcfStructureLayout.createParts(level, core, facing);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof IcfReactorEntity reactor) player.openMenu(reactor);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (PLACING.get().contains(pos)) {
                super.onRemove(state, level, pos, next, moving);
                return;
            }
            if (!level.isClientSide) {
                if (level.getBlockEntity(pos) instanceof IcfReactorEntity reactor) Containers.dropContents(level, pos, reactor);
                IcfStructureLayout.dismantle(level, pos, false, state.getValue(FACING));
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
