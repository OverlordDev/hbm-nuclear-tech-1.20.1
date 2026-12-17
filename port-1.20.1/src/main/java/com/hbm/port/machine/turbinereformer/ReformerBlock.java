package com.hbm.port.machine.turbinereformer;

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
 * Port of {@code com.hbm.blocks.machine.MachineCatalyticReformer}: dimensions
 * {@code {2, 0, 1, 1, 2, 2}}, placement offset 1 and the two {@code MultiblockHandlerXR} boxes of
 * {@link ReformerLayout}, hardness 5, resistance 10 and the {@code block_steel} texture.
 *
 * <p>{@code standardOpenBehavior} is the original interaction: right-click opens the tile GUI
 * unless the player sneaks. The six cells of the tile port list become the invisible proxy parts;
 * the block's own {@code getAllPorts} table names a different set and is kept in
 * {@link ReformerLayout#blockConnectors} for reference. The original TESR, the persistent-NBT
 * tooltip and {@code getRenderBoundingBox} are not ported; see
 * {@code merge/turbinereformer/NOTES.md}.</p>
 */
public class ReformerBlock extends BaseEntityBlock implements IPersistentInfoProvider {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public ReformerBlock(Properties properties) {
        super(properties.noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = ReformerLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!ReformerLayout.canPlace(context.getLevel(), core, context.getClickedPos(), facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ReformerEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, TurbineReformerRegistration.MACHINE_CATALYTIC_REFORMER_ENTITY.get(), ReformerEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = ReformerLayout.coreFromAnchor(pos, facing);
        level.setBlock(core, state, 3);
        IPersistentNBT.restoreData(level, core, stack);
        createParts(level, core, pos, facing);
    }

    /** Fills the rest of the original {@code fillSpace} footprint around the core. */
    public static void createParts(Level level, BlockPos core, BlockPos anchor, Direction facing) {
        for (BlockPos pos : ReformerLayout.occupiedPositions(core, anchor, facing)) {
            if (pos.equals(core)) continue;
            int dx = pos.getX() - core.getX();
            int dy = pos.getY() - core.getY();
            int dz = pos.getZ() - core.getZ();
            BlockState part = TurbineReformerRegistration.MACHINE_CATALYTIC_REFORMER_PART.get().defaultBlockState()
                    .setValue(ReformerPartBlock.DX, dx + ReformerLayout.RADIUS)
                    .setValue(ReformerPartBlock.DY, dy)
                    .setValue(ReformerPartBlock.DZ, dz + ReformerLayout.RADIUS)
                    .setValue(ReformerPartBlock.PORT, ReformerLayout.isPort(core, facing, pos));
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return openMenu(level, pos, player);
    }

    /** {@code standardOpenBehavior}: opens the tile GUI unless the player is sneaking. */
    static InteractionResult openMenu(Level level, BlockPos core, Player player) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.CONSUME;
        if (level.getBlockEntity(core) instanceof ReformerEntity reformer && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, reformer, core);
        }
        return InteractionResult.CONSUME;
    }

    @Override public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return IPersistentNBT.applyToDrops(super.getDrops(state, params), params.getOptionalParameter(LootContextParams.BLOCK_ENTITY), asItem());
    }

    @Override public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        PersistentInfo.addInformation(stack, this, null, tooltip, flag.isAdvanced());
    }

    /** {@code MachineCatalyticReformer.addInformation(persistent)}: the four stored tanks. */
    @Override public void addPersistentInformation(ItemStack stack, CompoundTag persistentTag, Player player, List<Component> list, boolean ext) {
        PersistentInfo.addTankLines(list, persistentTag, "0", "1", "2", "3");
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) dismantle(level, pos, false);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /**
     * Removes every part belonging to the core. The 5 x 7 x 5 scan covers all four facings because
     * the part state is core-relative. {@code destroyCore} is used when a shell is broken, so the
     * core drops its contents and loot once.
     */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            for (int dx = -ReformerLayout.RADIUS; dx <= ReformerLayout.RADIUS; dx++) {
                for (int dy = 0; dy <= ReformerLayout.HEIGHT; dy++) {
                    for (int dz = -ReformerLayout.RADIUS; dz <= ReformerLayout.RADIUS; dz++) {
                        BlockPos pos = core.offset(dx, dy, dz);
                        if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                        BlockState partState = level.getBlockState(pos);
                        if (partState.is(TurbineReformerRegistration.MACHINE_CATALYTIC_REFORMER_PART.get())
                                && ReformerPartBlock.core(pos, partState).equals(core)) {
                            level.removeBlock(pos, false);
                        }
                    }
                }
            }
            if (destroyCore && level.getBlockState(core).is(TurbineReformerRegistration.MACHINE_CATALYTIC_REFORMER.get())) {
                BlockEntity blockEntity = level.getBlockEntity(core);
                if (blockEntity instanceof ReformerEntity reformer) Containers.dropContents(level, core, reformer);
                level.destroyBlock(core, true);
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
