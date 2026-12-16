package com.hbm.port.machine.oil;

import java.util.HashSet;
import java.util.List;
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
import com.hbm.port.api.persist.IPersistentInfoProvider;
import com.hbm.port.api.persist.IPersistentNBT;
import com.hbm.port.api.persist.PersistentInfo;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import com.hbm.port.machine.battery.BatteryFormat;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/**
 * Port of {@code com.hbm.blocks.machine.MachinePumpjack}: a dummyable multiblock with dimensions
 * {@code {3, 0, 0, 0, 0, 6}}, placement offset 0 (the clicked block is the core), hardness 5,
 * resistance 20 and the {@code block_steel} texture. The four original port cells are upgraded to
 * {@code makeExtra} proxies; here they are invisible part state with {@code PORT = true} and a
 * {@link PumpjackPartEntity}.
 *
 * <p>Every dummy cell is invisible, exactly like the original {@code BlockDummyable}
 * ({@code getRenderType() == -1}); the core renders the steel block. The moving beam of
 * {@code RenderPumpjack} is not ported; the original {@code rot}/{@code prevRot} values only exist
 * for that TESR, so the block entity keeps none of them.</p>
 */
public class PumpjackBlock extends BaseEntityBlock implements IPersistentInfoProvider {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public PumpjackBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = context.getClickedPos();
        if (!PumpjackLayout.canPlace(context.getLevel(), core, core, facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PumpjackEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide
                ? createTickerHelper(type, OilRegistration.MACHINE_PUMPJACK_ENTITY.get(), PumpjackEntity::clientTick)
                : createTickerHelper(type, OilRegistration.MACHINE_PUMPJACK_ENTITY.get(), PumpjackEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        IPersistentNBT.restoreData(level, pos, stack);
        createParts(level, pos, state.getValue(FACING));
    }

    /** Fills the rest of the original {@code fillSpace} footprint around the core. */
    public static void createParts(Level level, BlockPos core, Direction facing) {
        List<BlockPos> ports = PumpjackLayout.portPositions(core, facing);
        for (BlockPos pos : PumpjackLayout.occupiedPositions(core, facing)) {
            if (pos.equals(core)) continue;
            BlockState part = OilRegistration.MACHINE_PUMPJACK_PART.get().defaultBlockState()
                    .setValue(PumpjackPartBlock.DX, pos.getX() - core.getX() + 6)
                    .setValue(PumpjackPartBlock.DY, pos.getY() - core.getY())
                    .setValue(PumpjackPartBlock.DZ, pos.getZ() - core.getZ() + 6)
                    .setValue(PumpjackPartBlock.PORT, ports.contains(pos));
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return openMenu(level, pos, player);
    }

    /** Shared by the core and all parts; the original only acts when not sneaking. */
    public static InteractionResult openMenu(Level level, BlockPos core, Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.CONSUME;
        if (level.getBlockEntity(core) instanceof PumpjackEntity pumpjack && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, pumpjack, core);
        }
        return InteractionResult.CONSUME;
    }

    @Override public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return IPersistentNBT.applyToDrops(super.getDrops(state, params), params.getOptionalParameter(LootContextParams.BLOCK_ENTITY), asItem());
    }

    @Override public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        PersistentInfo.addInformation(stack, this, null, tooltip, flag.isAdvanced());
    }

    /** {@code MachinePumpjack.addInformation(persistent)}: stored power and the two tanks (see the gate note in {@link PersistentInfo}). */
    @Override public void addPersistentInformation(ItemStack stack, CompoundTag persistentTag, Player player, List<Component> list, boolean ext) {
        list.add(Component.literal(BatteryFormat.shortNumber(persistentTag.getLong("power")) + "HE").withStyle(ChatFormatting.GREEN));
        for (int i = 0; i < 2; i++) list.add(PersistentInfo.tankLine(persistentTag, "t" + i));
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) dismantle(level, pos, false, state);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        dismantle(level, core, destroyCore, null);
    }

    /**
     * Removes every part and then the core. {@code destroyCore} is used when a shell is broken: the
     * core is destroyed with its loot and contents, while a broken core removes only its shells
     * because the core loot is already being produced by the break itself.
     *
     * <p>{@code knownCoreState} is the state passed to {@code onRemove}: 1.20 has already replaced
     * the block in the level by the time {@code onRemove} runs, so reading it back would see air
     * and skip the whole footprint.</p>
     */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);
            if (coreState.getBlock() instanceof PumpjackBlock) {
                Direction facing = coreState.getValue(FACING);
                for (BlockPos pos : PumpjackLayout.occupiedPositions(core, facing)) {
                    if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                    BlockState partState = level.getBlockState(pos);
                    if (partState.is(OilRegistration.MACHINE_PUMPJACK_PART.get())
                            && PumpjackPartBlock.core(pos, partState).equals(core)) {
                        level.removeBlock(pos, false);
                    }
                }
            }
            if (coreState.is(OilRegistration.MACHINE_PUMPJACK.get())) {
                if (destroyCore) {
                    if (level.getBlockEntity(core) instanceof PumpjackEntity pumpjack) {
                        Containers.dropContents(level, core, pumpjack);
                    }
                    level.destroyBlock(core, true);
                } else if (level.getBlockState(core).is(OilRegistration.MACHINE_PUMPJACK.get())) {
                    level.removeBlock(core, false);
                }
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
