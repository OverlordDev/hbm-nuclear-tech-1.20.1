package com.hbm.port.machine.industrial;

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
import com.hbm.port.api.persist.IPersistentInfoProvider;
import com.hbm.port.api.persist.IPersistentNBT;
import com.hbm.port.api.persist.PersistentInfo;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/**
 * Port of {@code com.hbm.blocks.machine.MachineHydrotreater}: a dummyable multiblock with
 * dimensions {@code {6, 0, 1, 1, 1, 1}}, placement offset 1, hardness 5, resistance 10 and the
 * {@code block_steel} texture. The eight original port definitions of
 * {@code TilePortShapes.refinery} cover the four base corners, which are the only parts upgraded to
 * proxies (they carry a {@link HydrotreaterPortEntity} with both fluid and power forwarding).
 *
 * <p>The original TESR is not ported; the core renders the original {@code block_steel} cube. The
 * {@code IPersistentNBT} item tooltip is not ported because the port has no block-item NBT
 * copying; see {@code merge/industrial/NOTES.md}.</p>
 */
public class HydrotreaterBlock extends BaseEntityBlock implements IPersistentInfoProvider {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public HydrotreaterBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = HydrotreaterLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!HydrotreaterLayout.canPlace(context.getLevel(), core, context.getClickedPos())) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HydrotreaterEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, IndustrialRegistration.MACHINE_HYDROTREATER_ENTITY,
                HydrotreaterEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        BlockPos core = HydrotreaterLayout.coreFromAnchor(pos, state.getValue(FACING));
        if (!core.equals(pos)) level.setBlock(core, state, 3);
        IPersistentNBT.restoreData(level, core, stack);
        createParts(level, core);
    }

    /** Fills the rest of the original {@code fillSpace} footprint around the core. */
    static void createParts(Level level, BlockPos core) {
        for (BlockPos pos : HydrotreaterLayout.occupiedPositions(core)) {
            if (pos.equals(core)) continue;
            int dx = pos.getX() - core.getX() + HydrotreaterLayout.RADIUS;
            int dy = pos.getY() - core.getY();
            int dz = pos.getZ() - core.getZ() + HydrotreaterLayout.RADIUS;
            BlockState part = IndustrialRegistration.MACHINE_HYDROTREATER_PART.defaultBlockState()
                    .setValue(HydrotreaterPartBlock.DX, dx)
                    .setValue(HydrotreaterPartBlock.DY, dy)
                    .setValue(HydrotreaterPartBlock.DZ, dz)
                    .setValue(HydrotreaterPartBlock.PORT, HydrotreaterLayout.isPortOffset(dx, dy, dz));
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return openMenu(level, pos, player);
    }

    /** {@code standardOpenBehavior}: opens the machine menu unless the player is sneaking. */
    static InteractionResult openMenu(Level level, BlockPos core, Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.CONSUME;
        if (level.getBlockEntity(core) instanceof HydrotreaterEntity hydrotreater && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, hydrotreater, core);
        }
        return InteractionResult.CONSUME;
    }

    @Override public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return IPersistentNBT.applyToDrops(super.getDrops(state, params), params.getOptionalParameter(LootContextParams.BLOCK_ENTITY), asItem());
    }

    @Override public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        PersistentInfo.addInformation(stack, this, null, tooltip, flag.isAdvanced());
    }

    /** {@code MachineHydrotreater.addInformation(persistent)}: the four stored tanks. */
    @Override public void addPersistentInformation(ItemStack stack, CompoundTag persistentTag, Player player, List<Component> list, boolean ext) {
        PersistentInfo.addTankLines(list, persistentTag, "0", "1", "2", "3");
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) dismantle(level, pos, false, state);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /**
     * Removes every part and then the core. {@code destroyCore} is used when a shell is broken: the
     * core is destroyed with its loot and contents, while a broken core removes only its shells
     * because the core loot is already being produced by the break itself.
     *
     * <p>{@code knownCoreState} is the state passed to {@code onRemove}: 1.20 replaces the block
     * before {@code onRemove} runs, so reading it back would see air.</p>
     */
    static void dismantle(Level level, BlockPos core, boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);

            if (coreState.is(IndustrialRegistration.MACHINE_HYDROTREATER)) {
                for (BlockPos pos : HydrotreaterLayout.occupiedPositions(core)) {
                    if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                    BlockState partState = level.getBlockState(pos);
                    if (partState.is(IndustrialRegistration.MACHINE_HYDROTREATER_PART)
                            && HydrotreaterPartBlock.core(pos, partState).equals(core)) {
                        level.removeBlock(pos, false);
                    }
                }
            }

            if (destroyCore && level.getBlockState(core).is(IndustrialRegistration.MACHINE_HYDROTREATER)) {
                BlockEntity blockEntity = level.getBlockEntity(core);
                if (blockEntity instanceof HydrotreaterEntity hydrotreater) {
                    Containers.dropContents(level, core, hydrotreater);
                }
                level.destroyBlock(core, true);
            } else if (!destroyCore && level.getBlockState(core).is(IndustrialRegistration.MACHINE_HYDROTREATER)) {
                level.removeBlock(core, false);
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
