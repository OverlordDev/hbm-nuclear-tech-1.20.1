package com.hbm.port.machine.industrial;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.multiblock.IMultiblock;
import com.hbm.port.api.multiblock.MultiblockShape;
import com.hbm.port.block.multiblock.MultiblockHelper;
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
 * Port of {@code com.hbm.blocks.machine.MachineHeatBoilerIndustrial}: a dummyable multiblock with
 * dimensions {@code {4, 0, 1, 1, 1, 1}}, placement offset 1, hardness 5, resistance 10 and the
 * {@code block_steel} texture. The five port cells of the original {@code getAllPorts} table are
 * the four lateral neighbours of the core and the centre of the top layer.
 *
 * <p>The original has no GUI at all: the block only reacts to the fluid identifier. A right click
 * with the identifier tries to set the input tank type (only types with a positive {@code BOILER}
 * efficiency are accepted), like the original {@code FT_Heatable} check. The look-overlay tooltip
 * and the TESR are omitted because the port has neither system; the core renders the original
 * {@code block_steel} texture as a cube. This is documented in the package notes.</p>
 */
public class IndustrialBoilerBlock extends BaseEntityBlock implements IMultiblock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Original {@code getDimensions() {4, 0, 1, 1, 1, 1}} with {@code getOffset() 1}. */
    public static final MultiblockShape SHAPE = new MultiblockShape(new int[]{4, 0, 1, 1, 1, 1}, 1);
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    @Override public MultiblockShape shape() { return SHAPE; }
    @Override public Block dummyBlock() { return IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER_PART; }

    public IndustrialBoilerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = IndustrialBoilerLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!IndustrialBoilerLayout.canPlace(context.getLevel(), core, context.getClickedPos())) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new IndustrialBoilerEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER_ENTITY,
                IndustrialBoilerEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        BlockPos core = IndustrialBoilerLayout.coreFromAnchor(pos, state.getValue(FACING));
        if (!core.equals(pos)) level.setBlock(core, state, 3);
        createParts(level, core);
    }

    /** Fills the rest of the original {@code fillSpace} footprint around the core. */
    static void createParts(Level level, BlockPos core) {
        for (BlockPos pos : IndustrialBoilerLayout.occupiedPositions(core)) {
            if (pos.equals(core)) continue;
            int dx = pos.getX() - core.getX() + IndustrialBoilerLayout.RADIUS;
            int dy = pos.getY() - core.getY();
            int dz = pos.getZ() - core.getZ() + IndustrialBoilerLayout.RADIUS;
            BlockState part = IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER_PART.defaultBlockState()
                    .setValue(IndustrialBoilerPartBlock.DX, dx)
                    .setValue(IndustrialBoilerPartBlock.DY, dy)
                    .setValue(IndustrialBoilerPartBlock.DZ, dz)
                    .setValue(IndustrialBoilerPartBlock.PORT, IndustrialBoilerLayout.isPortOffset(dx, dy, dz));
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof IndustrialBoilerEntity boiler)) return InteractionResult.PASS;
        return useBoiler(level, player, hand, boiler);
    }

    /** Shared by the core and every shell part; the original only acts when not sneaking. */
    public static InteractionResult useBoiler(Level level, Player player, InteractionHand hand, IndustrialBoilerEntity boiler) {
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
            if (!level.isClientSide && state.getBlock() instanceof IndustrialBoilerBlock) dismantle(level, pos, false, state);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /**
     * Removes every part and then the core. {@code destroyCore} is used when a shell is broken: the
     * core is destroyed with its loot, while a broken core removes only its shells because the core
     * loot is already being produced by the break itself.
     *
     * <p>{@code knownCoreState} is the state passed to {@code onRemove}: 1.20 replaces the block
     * before {@code onRemove} runs, so reading it back would see air.</p>
     */
    static void dismantle(Level level, BlockPos core, boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        boolean previousSafeRem = MultiblockHelper.enterSafeRemove();
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);

            if (coreState.is(IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER)) {
                for (BlockPos pos : IndustrialBoilerLayout.occupiedPositions(core)) {
                    if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                    BlockState partState = level.getBlockState(pos);
                    if (partState.is(IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER_PART)
                            && IndustrialBoilerPartBlock.core(pos, partState).equals(core)) {
                        level.removeBlock(pos, false);
                    }
                }
            }

            if (destroyCore && level.getBlockState(core).is(IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER)) {
                level.destroyBlock(core, true);
            } else if (!destroyCore && level.getBlockState(core).is(IndustrialRegistration.MACHINE_INDUSTRIAL_BOILER)) {
                level.removeBlock(core, false);
            }
        } finally {
            MultiblockHelper.exitSafeRemove(previousSafeRem);
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
