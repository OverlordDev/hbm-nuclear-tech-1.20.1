package com.hbm.port.machine.storage;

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
import net.minecraft.world.level.LevelAccessor;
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
 * Port of {@code com.hbm.blocks.machine.MachineFluidTank}. The original places the core one block
 * behind the clicked block via {@code BlockDummyable} offset 1 and fills a 5 x 3 x 3 volume with
 * dummies; the port does the same by moving the just-placed block to the core position and
 * creating invisible {@link MachineFluidTankPartBlock} parts around it.
 *
 * <p>The 1.7.10 renderer used a TESR with a fluid-dependent texture and hazard labels. The port
 * uses the static {@code fluidtank.obj} frame with the original {@code tank.png}; the fluid level
 * and the label sprites are not rendered in the world (the GUI still shows the level).</p>
 */
public class MachineFluidTankBlock extends BaseEntityBlock implements IPersistentInfoProvider {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public MachineFluidTankBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = MachineFluidTankLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!MachineFluidTankLayout.canPlace(context.getLevel(), core, context.getClickedPos(), facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new MachineFluidTankEntity(pos, state); }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, TankRegistration.MACHINE_FLUIDTANK_ENTITY.get(), MachineFluidTankEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = MachineFluidTankLayout.coreFromAnchor(pos, facing);
        // The item was placed on the front-middle part; move the core block behind it and fill
        // the rest of the 5 x 3 x 3 volume with parts (including the clicked position).
        level.setBlock(core, state, 3);
        IPersistentNBT.restoreData(level, core, stack);
        createParts(level, core, facing);
    }

    public static void createParts(LevelAccessor level, BlockPos core, Direction facing) {
        for (BlockPos pos : MachineFluidTankLayout.occupiedPositions(core, facing)) {
            if (pos.equals(core)) continue;
            BlockState part = TankRegistration.MACHINE_FLUIDTANK_PART.get().defaultBlockState()
                    .setValue(MachineFluidTankPartBlock.DX, pos.getX() - core.getX() + 2)
                    .setValue(MachineFluidTankPartBlock.DY, pos.getY() - core.getY())
                    .setValue(MachineFluidTankPartBlock.DZ, pos.getZ() - core.getZ() + 2);
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof MachineFluidTankEntity tank)) return InteractionResult.PASS;

        ItemStack held = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (held.getItem() instanceof ItemFluidIdentifier) {
                var type = ItemFluidIdentifier.getPrimary(held);
                tank.setTankType(type);
                player.displayClientMessage(Component.literal("Changed type to " + type.getName() + "!").withStyle(ChatFormatting.YELLOW), false);
            }
            return InteractionResult.CONSUME;
        }

        if (tank.hasExploded()) return InteractionResult.CONSUME;
        player.openMenu(tank);
        return InteractionResult.CONSUME;
    }

    @Override public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return IPersistentNBT.applyToDrops(super.getDrops(state, params), params.getOptionalParameter(LootContextParams.BLOCK_ENTITY), asItem());
    }

    @Override public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        PersistentInfo.addInformation(stack, this, null, tooltip, flag.isAdvanced());
    }

    /** {@code MachineFluidTank.addInformation(persistent)}: the stored tank contents. */
    @Override public void addPersistentInformation(ItemStack stack, CompoundTag persistentTag, Player player, List<Component> list, boolean ext) {
        list.add(PersistentInfo.tankLine(persistentTag, "tank"));
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof MachineFluidTankEntity tank) {
                Containers.dropContents(level, pos, tank);
            }
            if (!level.isClientSide) dismantle(level, pos, false);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /**
     * Removes every part belonging to the core. The guard keeps the nested core removal from
     * recursing; the scan covers both possible long-axis orientations, so it does not need the
     * facing (which may already be gone when a core is replaced).
     */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            if (destroyCore && level.getBlockState(core).is(TankRegistration.MACHINE_FLUIDTANK.get())) level.destroyBlock(core, true);
            for (int dx = -MachineFluidTankLayout.LATERAL_RADIUS; dx <= MachineFluidTankLayout.LATERAL_RADIUS; dx++) {
                for (int dy = 0; dy <= MachineFluidTankLayout.HEIGHT; dy++) {
                    for (int dz = -MachineFluidTankLayout.LATERAL_RADIUS; dz <= MachineFluidTankLayout.LATERAL_RADIUS; dz++) {
                        BlockPos pos = core.offset(dx, dy, dz);
                        if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                        BlockState partState = level.getBlockState(pos);
                        if (partState.is(TankRegistration.MACHINE_FLUIDTANK_PART.get())
                                && MachineFluidTankPartBlock.core(pos, partState).equals(core)) {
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
        return level.getBlockEntity(pos) instanceof MachineFluidTankEntity tank ? tank.getComparatorPower() : 0;
    }
}
