package com.hbm.port.machine.oil;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.multiblock.IMultiblock;
import com.hbm.port.api.multiblock.MultiblockShape;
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
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code com.hbm.blocks.machine.MachineFractionTower}: a dummyable multiblock with
 * dimensions {@code {2, 0, 1, 1, 1, 1}}, placement offset 1, hardness 5, resistance 10 and the
 * {@code block_steel} texture. The 3 x 3 x 3 volume has 26 invisible shells; the four edge centres
 * of the bottom layer are the original {@code makeExtra} fluid ports.
 *
 * <p>The original has no GUI: right-clicking with a fluid identifier retypes the input tank, and
 * every other right click is ignored. Only the bottom segment may be retyped; a tower with another
 * fractioning tower three blocks below refuses the change with a red chat message. The look-overlay
 * tank display and the TESR model are not ported; the core renders as the steel cube.</p>
 */
public class FractionTowerBlock extends BaseEntityBlock implements IMultiblock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Original {@code getDimensions() {2, 0, 1, 1, 1, 1}} with {@code getOffset() 1}. */
    public static final MultiblockShape SHAPE = new MultiblockShape(new int[]{2, 0, 1, 1, 1, 1}, 1);

    @Override public MultiblockShape shape() { return SHAPE; }
    @Override public Block dummyBlock() { return FractionRegistration.MACHINE_FRACTION_TOWER_PART.get(); }
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public FractionTowerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = FractionLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!FractionLayout.canPlace(context.getLevel(), core, context.getClickedPos())) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FractionTowerEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, FractionRegistration.MACHINE_FRACTION_TOWER_ENTITY.get(), FractionTowerEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = FractionLayout.coreFromAnchor(pos, facing);
        if (!core.equals(pos)) level.setBlock(core, state, 3);
        createParts(level, core);
    }

    /** Fills the rest of the original {@code fillSpace} footprint around the core. */
    static void createParts(Level level, BlockPos core) {
        for (BlockPos pos : FractionLayout.occupiedPositions(core)) {
            if (pos.equals(core)) continue;
            int dx = pos.getX() - core.getX() + FractionLayout.RADIUS;
            int dy = pos.getY() - core.getY();
            int dz = pos.getZ() - core.getZ() + FractionLayout.RADIUS;
            BlockState part = FractionRegistration.MACHINE_FRACTION_TOWER_PART.get().defaultBlockState()
                    .setValue(FractionTowerPartBlock.DX, dx)
                    .setValue(FractionTowerPartBlock.DY, dy)
                    .setValue(FractionTowerPartBlock.DZ, dz)
                    .setValue(FractionTowerPartBlock.PORT, FractionLayout.isPortOffset(dx, dy, dz));
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof FractionTowerEntity tower)) return InteractionResult.PASS;
        return useTower(level, player, hand, tower);
    }

    /**
     * Original {@code onBlockActivated}: only a fluid identifier does anything. Changing the type
     * of an upper segment is refused because the lower segment owns the input tank.
     */
    static InteractionResult useTower(Level level, Player player, InteractionHand hand, FractionTowerEntity tower) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.CONSUME;

        ItemStack held = player.getItemInHand(hand);
        if (!(held.getItem() instanceof ItemFluidIdentifier)) return InteractionResult.PASS;

        if (level.getBlockEntity(tower.getBlockPos().below(3)) instanceof FractionTowerEntity) {
            player.displayClientMessage(Component.literal("You can only change the type in the bottom segment!")
                    .withStyle(ChatFormatting.RED), false);
            return InteractionResult.CONSUME;
        }

        HbmFluid type = ItemFluidIdentifier.getPrimary(held);
        tower.tanks[0].setTankType(type);
        tower.setChanged();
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
     * Removes every shell of the core and optionally the core itself. The footprint is the
     * axis-aligned 3 x 3 x 3 box, so no facing is needed; the guard keeps the nested core removal
     * from recursing.
     */
    static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            if (destroyCore && level.getBlockState(core).is(FractionRegistration.MACHINE_FRACTION_TOWER.get())) {
                level.destroyBlock(core, true);
            }
            for (BlockPos pos : FractionLayout.occupiedPositions(core)) {
                if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                BlockState partState = level.getBlockState(pos);
                if (partState.is(FractionRegistration.MACHINE_FRACTION_TOWER_PART.get())
                        && FractionTowerPartBlock.core(pos, partState).equals(core)) {
                    level.removeBlock(pos, false);
                }
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
