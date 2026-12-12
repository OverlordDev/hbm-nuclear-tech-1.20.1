package com.hbm.port.machine.condenser;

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
 * Port of {@code com.hbm.blocks.machine.MachineCondenserPowered}: a single registered block with
 * invisible dummy parts, dimensions {2, 0, 1, 1, 3, 3} and placement offset 1, hardness 5,
 * resistance 10, pickaxe mineable and the original {@code block_steel_machine} texture.
 *
 * <p>The 1.7.10 block has no GUI and does not override {@code onBlockActivated}; right-clicking
 * therefore does nothing here as well. {@code ILookOverlay} is not ported because the port has no
 * look-overlay system.</p>
 */
public class CondenserPoweredBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public CondenserPoweredBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = CondenserPoweredLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!CondenserPoweredLayout.canPlace(context.getLevel(), core, context.getClickedPos(), facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CondenserPoweredEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, CondenserPoweredRegistration.MACHINE_CONDENSER_POWERED_ENTITY.get(), CondenserPoweredEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = CondenserPoweredLayout.coreFromAnchor(pos, facing);
        // The item was used on the front-middle part; move the core block one block behind it
        // and fill the remaining 62 cells with invisible parts (including the clicked position).
        level.setBlock(core, state, 3);
        createParts(level, core, facing);
    }

    public static void createParts(Level level, BlockPos core, Direction facing) {
        for (BlockPos pos : CondenserPoweredLayout.occupiedPositions(core, facing)) {
            if (pos.equals(core)) continue;
            BlockState part = CondenserPoweredRegistration.MACHINE_CONDENSER_POWERED_PART.get().defaultBlockState()
                    .setValue(CondenserPoweredPartBlock.DX, pos.getX() - core.getX() + CondenserPoweredLayout.LATERAL_RADIUS)
                    .setValue(CondenserPoweredPartBlock.DY, pos.getY() - core.getY())
                    .setValue(CondenserPoweredPartBlock.DZ, pos.getZ() - core.getZ() + CondenserPoweredLayout.DEPTH)
                    .setValue(CondenserPoweredPartBlock.PORT, CondenserPoweredLayout.isPort(core, facing, pos));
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
     * Removes every part belonging to the core. The 7 x 7 x 3 scan covers both possible long-axis
     * orientations, so it does not need the facing (which may already be gone when a core is
     * replaced). The guard keeps the nested core removal from recursing.
     */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            if (destroyCore && level.getBlockState(core).is(CondenserPoweredRegistration.MACHINE_CONDENSER_POWERED.get())) {
                level.destroyBlock(core, true);
            }
            for (int dx = -CondenserPoweredLayout.LATERAL_RADIUS; dx <= CondenserPoweredLayout.LATERAL_RADIUS; dx++) {
                for (int dy = 0; dy <= CondenserPoweredLayout.HEIGHT; dy++) {
                    for (int dz = -CondenserPoweredLayout.LATERAL_RADIUS; dz <= CondenserPoweredLayout.LATERAL_RADIUS; dz++) {
                        BlockPos pos = core.offset(dx, dy, dz);
                        if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                        BlockState partState = level.getBlockState(pos);
                        if (partState.is(CondenserPoweredRegistration.MACHINE_CONDENSER_POWERED_PART.get())
                                && CondenserPoweredPartBlock.core(pos, partState).equals(core)) {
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
