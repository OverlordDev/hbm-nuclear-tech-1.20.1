package com.hbm.port.machine.oil;

import com.hbm.port.api.multiblock.IMultiblock;
import com.hbm.port.api.multiblock.MultiblockShape;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

/**
 * Shared port of {@code MachineLiquefactor} and {@code MachineSolidifier}: the two original blocks
 * only differ in their tile entity, everything else is {@code BlockDummyable} with dimensions
 * {@code {3, 0, 1, 1, 1, 1}}, placement offset 1, hardness 10, resistance 20, the
 * {@code block_steel_machine} texture and the six {@code TilePortShapes.liquefactor} ports.
 *
 * <p>Every dummy cell is invisible, exactly like the original {@code BlockDummyable}
 * ({@code getRenderType() == -1}); the core renders the steel-machine texture. The originally
 * {@code makeExtra} port cells carry a proxy block entity; all other shells have none.</p>
 */
abstract class OilMachineBlock extends BaseEntityBlock implements IMultiblock {
    static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Original {@code getDimensions() {3, 0, 1, 1, 1, 1}} with {@code getOffset() 1}. */
    static final MultiblockShape SHAPE = new MultiblockShape(new int[]{3, 0, 1, 1, 1, 1}, 1);

    @Override public MultiblockShape shape() { return SHAPE; }
    @Override public Block dummyBlock() { return partBlock(); }
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    protected OilMachineBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    protected abstract Block coreBlock();

    protected abstract Block partBlock();

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = OilMachineLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!OilMachineLayout.canPlace(context.getLevel(), core, context.getClickedPos())) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        BlockPos core = OilMachineLayout.coreFromAnchor(pos, state.getValue(FACING));
        level.setBlock(core, state, 3);
        createParts(level, core);
    }

    /** Fills the rest of the original {@code fillSpace} footprint around the core. */
    void createParts(Level level, BlockPos core) {
        for (BlockPos pos : OilMachineLayout.occupiedPositions(core)) {
            if (pos.equals(core)) continue;
            int dx = pos.getX() - core.getX() + OilMachineLayout.RADIUS;
            int dy = pos.getY() - core.getY();
            int dz = pos.getZ() - core.getZ() + OilMachineLayout.RADIUS;
            BlockState part = partBlock().defaultBlockState()
                    .setValue(OilMachinePartBlock.DX, dx)
                    .setValue(OilMachinePartBlock.DY, dy)
                    .setValue(OilMachinePartBlock.DZ, dz)
                    .setValue(OilMachinePartBlock.PORT, OilMachineLayout.isPortOffset(dx, dy, dz));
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
        if (level.getBlockEntity(core) instanceof MenuProvider provider && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, provider, core);
        }
        return InteractionResult.CONSUME;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) dismantle(level, coreBlock(), partBlock(), pos, false, state);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /**
     * Removes the whole machine. Breaking a shell destroys the core with its loot and contents;
     * breaking the core only removes the shells because the core loot is already being produced.
     * {@code knownCoreState} is the state passed to {@code onRemove}: 1.20 replaces the block
     * before {@code onRemove} runs, so reading it back would see air.
     */
    static void dismantle(Level level, Block coreBlock, Block partBlock, BlockPos core, boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);

            if (destroyCore && level.getBlockState(core).is(coreBlock)) {
                if (level.getBlockEntity(core) instanceof Container container) {
                    Containers.dropContents(level, core, container);
                }
                level.destroyBlock(core, true);
            }

            if (coreState.is(coreBlock)) {
                for (BlockPos pos : OilMachineLayout.occupiedPositions(core)) {
                    if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                    BlockState partState = level.getBlockState(pos);
                    if (partState.is(partBlock) && OilMachinePartBlock.core(pos, partState).equals(core)) {
                        level.removeBlock(pos, false);
                    }
                }
            }

            if (!destroyCore && level.getBlockState(core).is(coreBlock)) level.removeBlock(core, false);
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
