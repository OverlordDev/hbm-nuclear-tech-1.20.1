package com.hbm.port.machine.assembly;

import com.hbm.port.api.multiblock.IMultiblock;
import com.hbm.port.api.multiblock.MultiblockShape;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code com.hbm.blocks.machine.MachineAssemblyMachine}: a {@code BlockDummyable} with
 * dimensions {@code {2, 0, 1, 1, 1, 1}}, placement offset 1 and the eight distinct {@code makeExtra} ring cells (twelve authored entries)
 * port cells. Migrated to the shared dummyable layer ({@code dummyable3}): placement puts the
 * core one cell behind the clicked anchor and fills the other 26 cells of the 3 x 3 x 3 body
 * with invisible {@link AssemblyPartBlock} shells, the eight port cells carrying an
 * inventory/power/fluid {@link AssemblyPartEntity}. Breaking any cell dismantles the whole
 * machine with a single core drop and one contents spill.
 */
public class AssemblyBlock extends BaseEntityBlock implements IMultiblock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Original {@code getDimensions() {2, 0, 1, 1, 1, 1}} with {@code getOffset() 1}. */
    public static final MultiblockShape SHAPE = new MultiblockShape(new int[]{2, 0, 1, 1, 1, 1}, 1);
    /** Original {@code getAllPorts} authored cells ({@code x, y, z, ForgeDirection ordinal}). */
    public static final int[][] PORTS = {
        {-1, 0, -1, 4}, {-1, 0, -1, 2}, {-1, 0, 0, 4}, {-1, 0, 1, 4},
        {-1, 0, 1, 3}, {0, 0, -1, 2}, {0, 0, 1, 3}, {1, 0, -1, 5},
        {1, 0, -1, 2}, {1, 0, 0, 5}, {1, 0, 1, 5}, {1, 0, 1, 3}
    };

    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);
    private static final ThreadLocal<Set<BlockPos>> PLACING = ThreadLocal.withInitial(HashSet::new);

    @Override public MultiblockShape shape() { return SHAPE; }
    @Override public Block dummyBlock() { return AssemblyRegistration.ASSEMBLY_MACHINE_PART.get(); }

    public AssemblyBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(FACING); }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = SHAPE.coreFromAnchor(context.getClickedPos(), facing);
        if (!SHAPE.canPlace(context.getLevel(), core, context.getClickedPos(), facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new AssemblyEntity(pos, state); }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, AssemblyRegistration.ASSEMBLY_ENTITY.get(), AssemblyEntity::serverTick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos anchor, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = SHAPE.coreFromAnchor(anchor, facing);
        if (!core.equals(anchor)) {
            Set<BlockPos> placing = PLACING.get();
            BlockPos key = anchor.immutable();
            placing.add(key);
            try {
                level.removeBlock(anchor, false);
            } finally {
                placing.remove(key);
                if (placing.isEmpty()) PLACING.remove();
            }
        }
        level.setBlock(core, state, 3);
        createParts(level, core, facing, anchor);
    }

    /** Fills the 26 non-core cells; port cells are the rotated original {@code getAllPorts}. */
    public static void createParts(Level level, BlockPos core, Direction facing, BlockPos anchor) {
        Set<BlockPos> ports = new HashSet<>();
        for (int[] port : SHAPE.rotatePorts(PORTS, facing)) ports.add(anchor.offset(port[0], port[1], port[2]));
        for (BlockPos pos : SHAPE.occupiedPositions(core, facing)) {
            if (pos.equals(core)) continue;
            BlockState part = AssemblyRegistration.ASSEMBLY_MACHINE_PART.get().defaultBlockState()
                    .setValue(AssemblyPartBlock.DX, pos.getX() - core.getX() + 1)
                    .setValue(AssemblyPartBlock.DY, pos.getY() - core.getY())
                    .setValue(AssemblyPartBlock.DZ, pos.getZ() - core.getZ() + 1)
                    .setValue(AssemblyPartBlock.PORT, ports.contains(pos));
            level.setBlock(pos, part, 3);
        }
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof AssemblyEntity entity) player.openMenu(entity);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (PLACING.get().contains(pos)) {
                super.onRemove(state, level, pos, next, moving);
                return;
            }
            if (!level.isClientSide) dismantle(level, pos, false, state);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /**
     * Removes every shell cell of the machine. {@code destroyCore} (a shell was broken) spills
     * the contents once and destroys the core with its loot; a broken core removes only its
     * shells here and spills its contents once itself.
     */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore, @Nullable BlockState knownCoreState) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            BlockState coreState = knownCoreState != null ? knownCoreState : level.getBlockState(core);
            boolean corePresent = coreState.is(AssemblyRegistration.ASSEMBLY_MACHINE.get());
            if (corePresent || knownCoreState == null) {
                Direction facing = coreState.hasProperty(FACING) ? coreState.getValue(FACING) : Direction.NORTH;
                for (BlockPos pos : SHAPE.occupiedPositions(core, facing)) {
                    if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                    BlockState partState = level.getBlockState(pos);
                    if (partState.is(AssemblyRegistration.ASSEMBLY_MACHINE_PART.get())
                            && AssemblyPartBlock.core(pos, partState).equals(core)) {
                        level.removeBlock(pos, false);
                    }
                }
            }
            if (corePresent) {
                if (level.getBlockEntity(core) instanceof AssemblyEntity entity) Containers.dropContents(level, core, entity);
                if (level.getBlockState(core).is(AssemblyRegistration.ASSEMBLY_MACHINE.get())) {
                    if (destroyCore) {
                        level.destroyBlock(core, true);
                    } else {
                        level.removeBlock(core, false);
                    }
                }
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }
}
