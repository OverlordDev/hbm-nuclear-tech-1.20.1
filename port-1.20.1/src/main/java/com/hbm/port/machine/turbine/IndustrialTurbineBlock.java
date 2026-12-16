package com.hbm.port.machine.turbine;

import com.hbm.port.api.multiblock.IMultiblock;
import com.hbm.port.api.multiblock.MultiblockShape;
import java.util.HashSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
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

/**
 * Port of {@code com.hbm.blocks.machine.MachineIndustrialTurbine}: a single registered block with
 * invisible dummy parts, dimensions {2, 0, 3, 3, 1, 1} and placement offset 3, hardness 5,
 * resistance 10, pickaxe mineable, {@code block_steel} texture, no GUI.
 *
 * <p>The original has no GUI and right-clicking only pulls the compressor lever, which switches
 * the tank to the hot steam variants. Those variants are not part of this slice, so this block has
 * no right-click behaviour at all, exactly as the task requires. The TESR (rotor and flywheel) and
 * the turbine audio loop are also out of scope; the in-world appearance is the static
 * {@code block_steel} cube.</p>
 */
public class IndustrialTurbineBlock extends BaseEntityBlock implements IMultiblock {
    /** The model is drawn by a block entity renderer. An occluding core is lit with 0 and renders black. */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getOcclusionShape(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Original {@code getDimensions() {2, 0, 3, 3, 1, 1}} with {@code getOffset() 3}. */
    public static final MultiblockShape SHAPE = new MultiblockShape(new int[]{2, 0, 3, 3, 1, 1}, 3);

    @Override public MultiblockShape shape() { return SHAPE; }
    @Override public Block dummyBlock() { return TurbineRegistration.MACHINE_INDUSTRIAL_TURBINE_PART.get(); }
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public IndustrialTurbineBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = TurbineLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!TurbineLayout.canPlace(context.getLevel(), core, context.getClickedPos(), facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new IndustrialTurbineEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide
                ? createTickerHelper(type, TurbineRegistration.MACHINE_INDUSTRIAL_TURBINE_ENTITY.get(), IndustrialTurbineEntity::clientTick)
                : createTickerHelper(type, TurbineRegistration.MACHINE_INDUSTRIAL_TURBINE_ENTITY.get(), IndustrialTurbineEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = TurbineLayout.coreFromAnchor(pos, facing);
        // The item was used on the front-middle part; move the core block three blocks behind it
        // and fill the remaining 62 cells with invisible parts (including the clicked position).
        level.setBlock(core, state, 3);
        createParts(level, core, facing);
    }

    public static void createParts(Level level, BlockPos core, Direction facing) {
        for (BlockPos pos : TurbineLayout.occupiedPositions(core, facing)) {
            if (pos.equals(core)) continue;
            BlockState part = TurbineRegistration.MACHINE_INDUSTRIAL_TURBINE_PART.get().defaultBlockState()
                    .setValue(IndustrialTurbinePartBlock.DX, pos.getX() - core.getX() + TurbineLayout.DEPTH)
                    .setValue(IndustrialTurbinePartBlock.DY, pos.getY() - core.getY())
                    .setValue(IndustrialTurbinePartBlock.DZ, pos.getZ() - core.getZ() + TurbineLayout.DEPTH)
                    .setValue(IndustrialTurbinePartBlock.PORT, TurbineLayout.isPort(core, facing, pos));
            level.setBlock(pos, part, 3);
        }
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) dismantle(level, pos, false);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /**
     * Removes every part belonging to the core. The 7 x 3 x 7 scan covers both possible long-axis
     * orientations, so it does not need the facing (which may already be gone when a core is
     * replaced). The guard keeps the nested core removal from recursing.
     */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            if (destroyCore && level.getBlockState(core).is(TurbineRegistration.MACHINE_INDUSTRIAL_TURBINE.get())) level.destroyBlock(core, true);
            for (int dx = -TurbineLayout.DEPTH; dx <= TurbineLayout.DEPTH; dx++) {
                for (int dy = 0; dy <= TurbineLayout.HEIGHT; dy++) {
                    for (int dz = -TurbineLayout.DEPTH; dz <= TurbineLayout.DEPTH; dz++) {
                        BlockPos pos = core.offset(dx, dy, dz);
                        if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                        BlockState partState = level.getBlockState(pos);
                        if (partState.is(TurbineRegistration.MACHINE_INDUSTRIAL_TURBINE_PART.get())
                                && IndustrialTurbinePartBlock.core(pos, partState).equals(core)) {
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
}
