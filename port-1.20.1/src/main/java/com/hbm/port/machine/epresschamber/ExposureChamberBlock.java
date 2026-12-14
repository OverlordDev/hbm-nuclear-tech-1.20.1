package com.hbm.port.machine.epresschamber;

import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/**
 * Port of {@code MachineExposureChamber}: a {@code BlockDummyable} with {@code getDimensions() ==
 * {4, 0, 2, 2, 2, 2}}, {@code getOffset() == 2}, Material.iron, hardness 5, resistance 10 and the
 * {@code block_aluminium} texture. The 173-cell footprint (5 x 5 x 11, 172 shells) is documented on
 * {@link EPressChamberLayout}.
 *
 * <p>The original {@code fillSpace}/{@code checkRequirement} pair is reproduced through
 * {@link EPressChamberShape}: every shell cell becomes a {@link ExposureChamberPartBlock}, and every
 * shell carries an {@link ExposureChamberPartEntity} that proxies the item and energy capabilities
 * to the core, exactly like the original {@code TileEntityProxyCombo().inventory().power()}.</p>
 */
public class ExposureChamberBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public ExposureChamberBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = EPressChamberLayout.CHAMBER.coreFromAnchor(context.getClickedPos(), facing);
        if (!EPressChamberLayout.CHAMBER.canPlace(context.getLevel(), core, facing, context.getClickedPos())) return null;
        return this.defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new ExposureChamberEntity(pos, state); }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, EPressChamberRegistration.EXPOSURE_CHAMBER_ENTITY.get(), ExposureChamberEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = EPressChamberLayout.CHAMBER.coreFromAnchor(pos, facing);
        if (!core.equals(pos)) level.setBlock(core, state, 3);
        createParts(level, core, facing);
    }

    /** Fills the 172 shell cells around {@code core}, each one carrying its offset in its state. */
    public static void createParts(Level level, BlockPos core, Direction facing) {
        EPressChamberShape shape = EPressChamberLayout.CHAMBER;
        for (BlockPos cell : shape.cells()) {
            BlockPos pos = core.offset(EPressChamberShape.rotate(cell, facing));
            if (pos.equals(core)) continue;
            level.setBlock(pos, EPressChamberRegistration.EXPOSURE_CHAMBER_PART.get().defaultBlockState()
                    .setValue(ExposureChamberPartBlock.FACING, facing)
                    .setValue(ExposureChamberPartBlock.DX, shape.dx(cell))
                    .setValue(ExposureChamberPartBlock.DY, shape.dy(cell))
                    .setValue(ExposureChamberPartBlock.DZ, shape.dz(cell)), 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ExposureChamberEntity chamber && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, chamber, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) dismantle(level, pos, state.getValue(FACING), true);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /** Removes the whole hull. Contents drop once at the core; the core item comes from the part loot table. */
    public static void dismantle(Level level, BlockPos core, Direction facing, boolean dropContents) {
        if (!level.hasChunkAt(core)) return;
        if (!DISMANTLING.get().add(core.immutable())) return;
        try {
            if (dropContents && level.getBlockEntity(core) instanceof ExposureChamberEntity chamber) {
                Containers.dropContents(level, core, chamber);
            }
            if (level.getBlockState(core).is(EPressChamberRegistration.EXPOSURE_CHAMBER.get())) level.removeBlock(core, false);
            for (BlockPos cell : EPressChamberLayout.CHAMBER.cells()) {
                BlockPos pos = core.offset(EPressChamberShape.rotate(cell, facing));
                if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                if (level.getBlockState(pos).is(EPressChamberRegistration.EXPOSURE_CHAMBER_PART.get())) level.removeBlock(pos, false);
            }
        } finally {
            DISMANTLING.get().remove(core);
            if (DISMANTLING.get().isEmpty()) DISMANTLING.remove();
        }
    }

    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);
}
