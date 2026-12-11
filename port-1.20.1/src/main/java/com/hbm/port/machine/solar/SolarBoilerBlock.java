package com.hbm.port.machine.solar;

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
 * Port of {@code com.hbm.blocks.machine.MachineSolarBoiler}: dimensions {@code {2, 0, 1, 1, 1, 1}}
 * and placement offset 1, i.e. a 3 x 3 x 3 multiblock with the core on the bottom layer. Hardness
 * 5, resistance 10, pickaxe mineable, no GUI (the original only has a fluid look overlay).
 *
 * <p>The original block has no facing metadata beyond the dummy rotation used by the renderer; the
 * port keeps a horizontal facing state so the static boiler model can be rotated exactly like
 * {@code RenderSolarBoiler} rotated the original model.</p>
 */
public class SolarBoilerBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public SolarBoilerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = SolarBoilerLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!SolarBoilerLayout.canPlace(context.getLevel(), core, context.getClickedPos())) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SolarBoilerEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, SolarRegistration.MACHINE_SOLAR_BOILER_ENTITY.get(), SolarBoilerEntity::tick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = SolarBoilerLayout.coreFromAnchor(pos, facing);
        // The item was used on the front-middle part; move the core behind it and fill the rest of
        // the 3 x 3 x 3 volume with invisible parts (the clicked cell included).
        level.setBlock(core, state, Block.UPDATE_ALL);
        createParts(level, core);
    }

    public static void createParts(Level level, BlockPos core) {
        for (BlockPos pos : SolarBoilerLayout.occupiedPositions(core)) {
            if (pos.equals(core)) continue;
            BlockState part = SolarRegistration.MACHINE_SOLAR_BOILER_PART.get().defaultBlockState()
                    .setValue(SolarBoilerPartBlock.DX, pos.getX() - core.getX() + SolarBoilerLayout.RADIUS)
                    .setValue(SolarBoilerPartBlock.DY, pos.getY() - core.getY())
                    .setValue(SolarBoilerPartBlock.DZ, pos.getZ() - core.getZ() + SolarBoilerLayout.RADIUS)
                    .setValue(SolarBoilerPartBlock.PORT, SolarBoilerLayout.isProxyPort(core, pos));
            level.setBlock(pos, part, Block.UPDATE_ALL);
        }
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) dismantle(level, pos, false);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /**
     * Removes every part of the core. The footprint is the axis-aligned 3 x 3 x 3 box, so no facing
     * is needed; the guard keeps the nested core removal from recursing.
     */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            if (destroyCore && level.getBlockState(core).is(SolarRegistration.MACHINE_SOLAR_BOILER.get())) level.destroyBlock(core, true);
            for (BlockPos pos : SolarBoilerLayout.occupiedPositions(core)) {
                if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                BlockState partState = level.getBlockState(pos);
                if (partState.is(SolarRegistration.MACHINE_SOLAR_BOILER_PART.get())
                        && SolarBoilerPartBlock.core(pos, partState).equals(core)) {
                    level.removeBlock(pos, false);
                }
            }
        } finally {
            active.remove(core);
            if (active.isEmpty()) DISMANTLING.remove();
        }
    }

    /** The original block name key; the merge fragments use the original {@code tile.*} keys. */
    @Override public String getDescriptionId() { return "tile.machine_solar_boiler.name"; }
}
