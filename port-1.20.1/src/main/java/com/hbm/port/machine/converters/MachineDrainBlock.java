package com.hbm.port.machine.converters;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.multiblock.IMultiblock;
import com.hbm.port.api.multiblock.MultiblockShape;
import com.hbm.port.block.multiblock.DummyBlock;
import com.hbm.port.block.multiblock.MultiblockHelper;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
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
 * Port of {@code com.hbm.blocks.machine.MachineDrain}: {@code Material.iron}, hardness 5,
 * resistance 10, the {@code concrete} texture, no GUI.
 *
 * <p>The original is a {@code BlockDummyable} whose {@code getDimensions()} is
 * {@code {0, 0, 2, 0, 0, 0}} and whose {@code getOffset()} is 0, i.e. a one-block core with two
 * invisible dummy cells behind it. Migrated to the shared dummyable layer ({@code dummyable1}):
 * placement fills the two {@link MachineDrainPartBlock} shells, breaking any cell dismantles the
 * machine with a single core drop, and interaction on a shell resolves to the core. Right-clicking
 * with a fluid identifier sets the tank type without sneaking, exactly like the original
 * {@code onBlockActivated}.</p>
 */
public class MachineDrainBlock extends BaseEntityBlock implements IMultiblock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Original {@code getDimensions() {0, 0, 2, 0, 0, 0}} with {@code getOffset() 0}. */
    public static final MultiblockShape SHAPE = new MultiblockShape(new int[]{0, 0, 2, 0, 0, 0}, 0);

    @Override public MultiblockShape shape() { return SHAPE; }
    @Override public Block dummyBlock() { return ConverterRegistration.MACHINE_DRAIN_PART.get(); }

    public MachineDrainBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** Original {@code checkRequirement}: refused when a dummy cell is obstructed. */
    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos anchor = context.getClickedPos().relative(context.getClickedFace());
        BlockPos core = SHAPE.coreFromAnchor(anchor, facing);
        if (!SHAPE.canPlace(context.getLevel(), core, anchor, facing)) return null;
        return this.defaultBlockState().setValue(FACING, facing);
    }

    /** Original {@code fillSpace}: the two dummy cells behind the core. */
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = SHAPE.coreFromAnchor(pos, facing);
        for (MultiblockShape.Cell cell : SHAPE.cells(facing)) {
            if (cell.core()) continue;
            BlockPos at = core.offset(cell.relative());
            int step = Math.max(Math.abs(cell.relative().getX()), Math.abs(cell.relative().getZ()));
            BlockState part = ConverterRegistration.MACHINE_DRAIN_PART.get().defaultBlockState()
                    .setValue(MachineDrainPartBlock.FACING, facing)
                    .setValue(MachineDrainPartBlock.STEP, Math.min(2, Math.max(1, step)));
            level.setBlock(at, part, 3);
        }
        if (level instanceof net.minecraft.server.level.ServerLevel server) {
            MultiblockHelper.schedulePlacementChecks(server, pos);
        }
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !moving && !level.isClientSide && !MultiblockHelper.isSafeRemove()) {
            MultiblockHelper.dismantle(level, pos, this, ConverterRegistration.MACHINE_DRAIN_PART.get(), false, state);
        }
        super.onRemove(state, level, pos, next, moving);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MachineDrainEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type,
                ConverterRegistration.MACHINE_DRAIN_ENTITY.get(), MachineDrainEntity::serverTick);
    }

    /** {@code MachineDrain.onBlockActivated}: identifier in, no sneaking, no GUI. */
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.CONSUME;

        ItemStack held = player.getItemInHand(hand);
        if (!(held.getItem() instanceof ItemFluidIdentifier)) return InteractionResult.PASS;
        if (!(level.getBlockEntity(pos) instanceof MachineDrainEntity drain)) return InteractionResult.PASS;

        HbmFluid type = ItemFluidIdentifier.getPrimary(held);
        drain.tank.setTankType(type);
        drain.setChanged();
        player.displayClientMessage(Component.literal("Changed type to " + type.getName() + "!")
                .withStyle(ChatFormatting.YELLOW), false);
        return InteractionResult.CONSUME;
    }
}
