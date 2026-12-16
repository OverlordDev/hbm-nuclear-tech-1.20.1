package com.hbm.port.machine.oil;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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

/**
 * Port of {@code com.hbm.blocks.machine.MachineCatalyticCracker}: a dummyable multiblock with
 * dimensions {@code {0, 0, 3, 3, 2, 3}}, placement offset 3, hardness 5, resistance 10 and the
 * {@code block_steel} texture. {@code getAllDimensions} adds the four upper prisms of the tower,
 * 368 cells in total; the eight {@code getAllPorts} cells become invisible fluid proxies.
 *
 * <p>The original has no GUI: right-clicking with a fluid identifier retypes the input tank, and
 * every other right click is ignored. The look-overlay tank display and the TESR model are not
 * ported; the core renders as the steel cube.</p>
 */
public class CrackerBlock extends BaseEntityBlock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public CrackerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = CrackerLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!CrackerLayout.canPlace(context.getLevel(), core, context.getClickedPos(), facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CrackerEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, CrackerRegistration.MACHINE_CRACKER_ENTITY.get(), CrackerEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = CrackerLayout.coreFromAnchor(pos, facing);
        if (!core.equals(pos)) level.setBlock(core, state, 3);
        createParts(level, core, facing);
    }

    /** Fills the rest of the original {@code fillSpace} footprint around the core. */
    static void createParts(Level level, BlockPos core, Direction facing) {
        List<BlockPos> ports = CrackerLayout.portPositions(core, facing);
        for (BlockPos pos : CrackerLayout.occupiedPositions(core, facing)) {
            if (pos.equals(core)) continue;
            int dx = pos.getX() - core.getX() + CrackerLayout.RADIUS;
            int dy = pos.getY() - core.getY();
            int dz = pos.getZ() - core.getZ() + CrackerLayout.RADIUS;
            BlockState part = CrackerRegistration.MACHINE_CRACKER_PART.get().defaultBlockState()
                    .setValue(CrackerPartBlock.DX, dx)
                    .setValue(CrackerPartBlock.DY, dy)
                    .setValue(CrackerPartBlock.DZ, dz)
                    .setValue(CrackerPartBlock.PORT, ports.contains(pos));
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof CrackerEntity cracker)) return InteractionResult.PASS;
        return useCracker(level, player, hand, cracker);
    }

    /** Original {@code onBlockActivated}: only a fluid identifier does anything. */
    static InteractionResult useCracker(Level level, Player player, InteractionHand hand, CrackerEntity cracker) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.CONSUME;

        ItemStack held = player.getItemInHand(hand);
        if (!(held.getItem() instanceof ItemFluidIdentifier)) return InteractionResult.PASS;

        HbmFluid type = ItemFluidIdentifier.getPrimary(held);
        cracker.tanks[0].setTankType(type);
        cracker.setChanged();
        player.displayClientMessage(Component.literal("Changed type to " + type.getName() + "!")
                .withStyle(ChatFormatting.YELLOW), false);
        return InteractionResult.CONSUME;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) dismantle(level, pos, false);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /**
     * Removes every shell of the core and optionally the core itself. The scan uses the tower's
     * bounding box (7 x 15 x 7 around the core) and each part's stored core offset, so it does not
     * depend on the facing still being readable from the block state during {@code onRemove}. The
     * guard keeps the nested core removal from recursing.
     */
    static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            if (destroyCore && level.getBlockState(core).is(CrackerRegistration.MACHINE_CRACKER.get())) {
                level.destroyBlock(core, true);
            }
            for (int dy = 0; dy <= CrackerLayout.HEIGHT; dy++) {
                for (int dx = -CrackerLayout.RADIUS; dx <= CrackerLayout.RADIUS; dx++) {
                    for (int dz = -CrackerLayout.RADIUS; dz <= CrackerLayout.RADIUS; dz++) {
                        BlockPos pos = core.offset(dx, dy, dz);
                        if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                        BlockState partState = level.getBlockState(pos);
                        if (partState.is(CrackerRegistration.MACHINE_CRACKER_PART.get())
                                && CrackerPartBlock.core(pos, partState).equals(core)) {
                            level.removeBlock(pos, false);
                        }
                    }
                }
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
