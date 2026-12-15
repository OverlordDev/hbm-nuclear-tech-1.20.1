package com.hbm.port.machine.deuterium;

import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code com.hbm.blocks.machine.MachineBigAssTank}: a 13 x 6 x 13 dummyable tank with
 * offset 6, hardness 5, resistance 10 and the original {@code block_steel} texture.
 *
 * <p>The 594 cells are the core plus invisible parts; the two end-cap cells six blocks in front of
 * and behind the core carry the fluid proxy. The original GUI is the barrel GUI; the port reuses
 * the same texture and slot coordinates with a {@link BigAssTankMenu}. Sneak-right-clicking with a
 * fluid identifier changes the tank type from any cell, like the original block's
 * {@code onBlockActivated}.</p>
 */
public class BigAssTankBlock extends BaseEntityBlock implements IPersistentInfoProvider {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public BigAssTankBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = BigAssTankLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!BigAssTankLayout.canPlace(context.getLevel(), core, context.getClickedPos(), facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BigAssTankEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, DeuteriumRegistration.BIGASSTANK_ENTITY.get(), BigAssTankEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
            ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = BigAssTankLayout.coreFromAnchor(pos, facing);
        if (!core.equals(pos)) level.setBlock(core, state, 3);
        IPersistentNBT.restoreData(level, core, stack);
        createParts(level, core, facing);
    }

    /** Fills the original seven-box {@code fillSpace} footprint around the core. */
    static void createParts(Level level, BlockPos core, Direction facing) {
        Set<BlockPos> ports = new HashSet<>(BigAssTankLayout.portCells(core, facing));
        for (BlockPos pos : BigAssTankLayout.occupiedPositions(core, facing)) {
            if (pos.equals(core)) continue;
            BlockState part = DeuteriumRegistration.BIGASSTANK_PART.get().defaultBlockState()
                    .setValue(DeuteriumPartBlock.DX, pos.getX() - core.getX() + DeuteriumPartBlock.BIAS)
                    .setValue(DeuteriumPartBlock.DY, pos.getY() - core.getY())
                    .setValue(DeuteriumPartBlock.DZ, pos.getZ() - core.getZ() + DeuteriumPartBlock.BIAS)
                    .setValue(DeuteriumPartBlock.PORT, ports.contains(pos));
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return useCore(level, pos, player, hand);
    }

    /** {@code MachineBigAssTank.onBlockActivated}: identifier on sneak, GUI otherwise. */
    static InteractionResult useCore(Level level, BlockPos core, Player player, InteractionHand hand) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(core) instanceof BigAssTankEntity tank)) return InteractionResult.PASS;

        ItemStack held = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (held.getItem() instanceof com.hbm.port.machine.storage.ItemFluidIdentifier) {
                var type = com.hbm.port.machine.storage.ItemFluidIdentifier.getPrimary(held);
                tank.setTankType(type);
                player.displayClientMessage(Component.literal("Changed type to " + type.getName() + "!")
                        .withStyle(ChatFormatting.YELLOW), false);
            }
            return InteractionResult.CONSUME;
        }

        player.openMenu(tank);
        return InteractionResult.CONSUME;
    }

    @Override public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return IPersistentNBT.applyToDrops(super.getDrops(state, params), params.getOptionalParameter(LootContextParams.BLOCK_ENTITY), asItem());
    }

    @Override public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        PersistentInfo.addInformation(stack, this, null, tooltip, flag.isAdvanced());
    }

    /** {@code MachineBigAssTank.addInformation(persistent)}: the stored tank contents. */
    @Override public void addPersistentInformation(ItemStack stack, CompoundTag persistentTag, Player player, List<Component> list, boolean ext) {
        list.add(PersistentInfo.tankLine(persistentTag, "tank"));
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) {
                if (state.is(DeuteriumRegistration.MACHINE_BIGASSTANK.get())
                        && level.getBlockEntity(pos) instanceof BigAssTankEntity tank) {
                    Containers.dropContents(level, pos, tank);
                }
                dismantle(level, pos, false);
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /** Removes every part of the tank around {@code core}, optionally breaking the core. */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            if (destroyCore && level.getBlockState(core).is(DeuteriumRegistration.MACHINE_BIGASSTANK.get())) {
                level.destroyBlock(core, true);
            }
            for (int dx = -BigAssTankLayout.BIAS; dx <= BigAssTankLayout.BIAS; dx++) {
                for (int dy = 0; dy <= BigAssTankLayout.DIMENSIONS[0] + 1; dy++) {
                    for (int dz = -BigAssTankLayout.BIAS; dz <= BigAssTankLayout.BIAS; dz++) {
                        BlockPos pos = core.offset(dx, dy, dz);
                        if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                        BlockState partState = level.getBlockState(pos);
                        if (partState.is(DeuteriumRegistration.BIGASSTANK_PART.get())
                                && DeuteriumPartBlock.core(pos, partState).equals(core)) {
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

    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof BigAssTankEntity tank ? tank.getComparatorPower() : 0;
    }
}
