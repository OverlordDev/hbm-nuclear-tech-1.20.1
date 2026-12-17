package com.hbm.port.machine.boiler;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.HashSet;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code com.hbm.blocks.machine.MachineHeatBoiler}: a single registered block with
 * invisible dummy parts, dimensions {3, 0, 1, 1, 1, 1} and placement offset 1. Hardness 5,
 * resistance 10, pickaxe mineable, no GUI.
 *
 * <p>The original has no GUI at all: the block only reacts to the fluid identifier. A right click
 * with the identifier tries to set the water tank type (only boilable types are accepted), like
 * the original {@code FT_Heatable} check. The look-overlay tooltip is omitted because the port has
 * no look-overlay system yet; this is documented in the package notes.</p>
 */
public class HeatBoilerBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Original {@code isOn}; swaps the front texture for its lit variant. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public HeatBoilerBlock(Properties properties) {
        super(properties.noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = HeatBoilerLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!HeatBoilerLayout.canPlace(context.getLevel(), core, context.getClickedPos())) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HeatBoilerEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, BoilerRegistration.MACHINE_BOILER_ENTITY.get(), HeatBoilerEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = HeatBoilerLayout.coreFromAnchor(pos, facing);
        // The item was used on the front-middle part; move the core block behind it and fill the
        // remaining cells with invisible parts (including the clicked position).
        level.setBlock(core, state, 3);
        createParts(level, core, facing);
    }

    public static void createParts(Level level, BlockPos core, Direction facing) {
        for (BlockPos pos : HeatBoilerLayout.occupiedPositions(core)) {
            if (pos.equals(core)) continue;
            BlockState part = BoilerRegistration.MACHINE_BOILER_PART.get().defaultBlockState()
                    .setValue(HeatBoilerPartBlock.DX, pos.getX() - core.getX() + HeatBoilerLayout.RADIUS)
                    .setValue(HeatBoilerPartBlock.DY, pos.getY() - core.getY())
                    .setValue(HeatBoilerPartBlock.DZ, pos.getZ() - core.getZ() + HeatBoilerLayout.RADIUS)
                    .setValue(HeatBoilerPartBlock.PORT, HeatBoilerLayout.isPort(core, facing, pos));
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof HeatBoilerEntity boiler)) return InteractionResult.PASS;
        return useBoiler(level, player, hand, boiler);
    }

    /** Shared by the core and every shell part; the original only acts when not sneaking. */
    public static InteractionResult useBoiler(Level level, Player player, InteractionHand hand, HeatBoilerEntity boiler) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.CONSUME;

        ItemStack held = player.getItemInHand(hand);
        if (!(held.getItem() instanceof ItemFluidIdentifier)) return InteractionResult.PASS;

        HbmFluid type = ItemFluidIdentifier.getPrimary(held);
        if (boiler.setBoilerType(type)) {
            player.displayClientMessage(Component.literal("Changed type to " + type.getName() + "!").withStyle(ChatFormatting.YELLOW), false);
        }
        return InteractionResult.CONSUME;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) dismantle(level, pos, false);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /**
     * Removes every part of the core. The footprint is the axis-aligned 3 x 4 x 3 box, so no
     * facing is needed; the guard keeps the nested core removal from recursing.
     */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            if (destroyCore && level.getBlockState(core).is(BoilerRegistration.MACHINE_BOILER.get())) level.destroyBlock(core, true);
            for (BlockPos pos : HeatBoilerLayout.occupiedPositions(core)) {
                if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                BlockState partState = level.getBlockState(pos);
                if (partState.is(BoilerRegistration.MACHINE_BOILER_PART.get())
                        && HeatBoilerPartBlock.core(pos, partState).equals(core)) {
                    level.removeBlock(pos, false);
                }
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
