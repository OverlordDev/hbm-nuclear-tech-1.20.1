package com.hbm.port.machine.orbusprecass;

import com.hbm.port.api.multiblock.IMultiblock;
import com.hbm.port.api.multiblock.MultiblockShape;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/**
 * Port of {@code com.hbm.blocks.machine.MachineOrbus}: a dummyable multiblock with dimensions
 * {@code {4, 0, 2, 1, 2, 1}}, placement offset 1, hardness 5, resistance 10 and the
 * {@code block_steel} texture. The 4 x 5 x 4 volume is filled with invisible
 * {@link OrbusPartBlock} shells; every shell carries a proxy entity because the original offers
 * four fluid ports on the bottom and four on the top face.
 *
 * <p>The original {@code RenderOrbus} TESR and the {@code IPersistentInfoProvider} item tooltip are
 * not ported; the core renders the steel cube. The tank contents survive breaking because the drop
 * keeps the block entity tag through the loot table's {@code copy_nbt} function.</p>
 */
public class OrbusBlock extends BaseEntityBlock implements IPersistentInfoProvider, IMultiblock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Original {@code getDimensions() {4, 0, 2, 1, 2, 1}} with {@code getOffset() 1}. */
    public static final MultiblockShape SHAPE = new MultiblockShape(new int[]{4, 0, 2, 1, 2, 1}, 1);

    @Override public MultiblockShape shape() { return SHAPE; }
    @Override public Block dummyBlock() { return OrbusPrecassRegistration.ORBUS_PART.get(); }
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public OrbusBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = OrbusLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!OrbusLayout.canPlace(context.getLevel(), core, context.getClickedPos(), facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new OrbusEntity(pos, state); }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, OrbusPrecassRegistration.ORBUS_ENTITY.get(), OrbusEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        BlockPos core = OrbusLayout.coreFromAnchor(pos, state.getValue(FACING));
        if (!core.equals(pos)) level.setBlock(core, state, 3);
        IPersistentNBT.restoreData(level, core, stack);
        createParts(level, core, state.getValue(FACING));
    }

    static void createParts(Level level, BlockPos core, Direction facing) {
        for (BlockPos pos : OrbusLayout.occupiedPositions(core, facing)) {
            if (pos.equals(core)) continue;
            BlockState part = OrbusPrecassRegistration.ORBUS_PART.get().defaultBlockState()
                    .setValue(OrbusPartBlock.DX, pos.getX() - core.getX() + OrbusLayout.BIAS_X)
                    .setValue(OrbusPartBlock.DY, pos.getY() - core.getY())
                    .setValue(OrbusPartBlock.DZ, pos.getZ() - core.getZ() + OrbusLayout.BIAS_Z);
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof OrbusEntity orbus)) return InteractionResult.PASS;

        ItemStack held = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (held.getItem() instanceof ItemFluidIdentifier) {
                var type = ItemFluidIdentifier.getPrimary(held);
                orbus.setTankType(type);
                player.displayClientMessage(Component.literal("Changed type to " + type.getName() + "!").withStyle(ChatFormatting.YELLOW), false);
            }
            return InteractionResult.CONSUME;
        }

        if (player instanceof ServerPlayer serverPlayer) NetworkHooks.openScreen(serverPlayer, orbus, pos);
        return InteractionResult.CONSUME;
    }

    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof OrbusEntity orbus ? orbus.getComparatorPower() : 0;
    }

    @Override public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return IPersistentNBT.applyToDrops(super.getDrops(state, params), params.getOptionalParameter(LootContextParams.BLOCK_ENTITY), asItem());
    }

    @Override public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        PersistentInfo.addInformation(stack, this, null, tooltip, flag.isAdvanced());
    }

    /** {@code MachineOrbus.addInformation(persistent)}: the stored tank contents. */
    @Override public void addPersistentInformation(ItemStack stack, CompoundTag persistentTag, Player player, List<Component> list, boolean ext) {
        list.add(PersistentInfo.tankLine(persistentTag, "tank"));
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof OrbusEntity orbus) Containers.dropContents(level, pos, orbus);
            if (!level.isClientSide) dismantle(level, pos, false, state);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /** Removes every shell and optionally the core, mirroring the chemical plant dismantle guard. */
    static void dismantle(Level level, BlockPos core, boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);
            if (coreState.is(OrbusPrecassRegistration.MACHINE_ORBUS.get())) {
                for (BlockPos pos : OrbusLayout.occupiedPositions(core, coreState.getValue(FACING))) {
                    if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                    BlockState partState = level.getBlockState(pos);
                    if (partState.is(OrbusPrecassRegistration.ORBUS_PART.get()) && OrbusPartBlock.core(pos, partState).equals(core)) {
                        level.removeBlock(pos, false);
                    }
                }
            }
            if (destroyCore && level.getBlockState(core).is(OrbusPrecassRegistration.MACHINE_ORBUS.get())) {
                if (level.getBlockEntity(core) instanceof OrbusEntity orbus) Containers.dropContents(level, core, orbus);
                level.destroyBlock(core, true);
            } else if (!destroyCore && level.getBlockState(core).is(OrbusPrecassRegistration.MACHINE_ORBUS.get())) {
                level.removeBlock(core, false);
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
