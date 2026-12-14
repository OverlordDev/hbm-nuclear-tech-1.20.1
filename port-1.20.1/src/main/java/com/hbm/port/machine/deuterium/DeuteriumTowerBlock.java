package com.hbm.port.machine.deuterium;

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
 * Port of {@code com.hbm.blocks.machine.DeuteriumTower}: a dummyable 2 x 10 x 3 tower with offset 0,
 * hardness 10, resistance 20 and the original {@code concrete} texture.
 *
 * <p>The 40 cells are the core plus 39 invisible parts, and the four bottom cells carry the port
 * proxy entity. The original TESR {@code machine_deuterium_tower.obj} is used as a static Forge OBJ
 * block model on the core; the exact 1.7.10 GL translation for each of the four facings is not
 * reproduced, only the net y rotation (documented in {@code merge/deuterium/NOTES.md}).</p>
 */
public class DeuteriumTowerBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final ThreadLocal<Set<BlockPos>> DISMANTLING = ThreadLocal.withInitial(HashSet::new);

    public DeuteriumTowerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override @Nullable public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockPos core = DeuteriumTowerLayout.coreFromAnchor(context.getClickedPos(), facing);
        if (!DeuteriumTowerLayout.canPlace(context.getLevel(), core, context.getClickedPos(), facing)) return null;
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DeuteriumTowerEntity(pos, state);
    }

    @Override @Nullable public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide ? null
                : createTickerHelper(type, DeuteriumRegistration.DEUTERIUM_TOWER_ENTITY.get(),
                        DeuteriumExtractorEntity::serverTick);
    }

    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
            ItemStack stack) {
        if (level.isClientSide) return;
        Direction facing = state.getValue(FACING);
        BlockPos core = DeuteriumTowerLayout.coreFromAnchor(pos, facing);
        if (!core.equals(pos)) level.setBlock(core, state, 3);
        createParts(level, core, facing);
    }

    /** Fills the rest of the original {@code fillSpace} volume around the core. */
    static void createParts(Level level, BlockPos core, Direction facing) {
        Set<BlockPos> ports = new HashSet<>(DeuteriumTowerLayout.portCells(core, facing));
        for (BlockPos pos : DeuteriumTowerLayout.occupiedPositions(core, facing)) {
            if (pos.equals(core)) continue;
            BlockState part = DeuteriumRegistration.DEUTERIUM_TOWER_PART.get().defaultBlockState()
                    .setValue(DeuteriumPartBlock.DX, pos.getX() - core.getX() + DeuteriumPartBlock.BIAS)
                    .setValue(DeuteriumPartBlock.DY, pos.getY() - core.getY())
                    .setValue(DeuteriumPartBlock.DZ, pos.getZ() - core.getZ() + DeuteriumPartBlock.BIAS)
                    .setValue(DeuteriumPartBlock.PORT, ports.contains(pos));
            level.setBlock(pos, part, 3);
        }
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) dismantle(level, pos, false);
            super.onRemove(state, level, pos, next, moving);
        }
    }

    /** Removes every part of the tower around {@code core}, optionally breaking the core. */
    public static void dismantle(Level level, BlockPos core, boolean destroyCore) {
        if (!level.hasChunkAt(core)) return;
        Set<BlockPos> active = DISMANTLING.get();
        if (!active.add(core.immutable())) return;
        try {
            if (destroyCore && level.getBlockState(core).is(DeuteriumRegistration.MACHINE_DEUTERIUM_TOWER.get())) {
                level.destroyBlock(core, true);
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = 0; dy <= DeuteriumTowerLayout.DIMENSIONS[0]; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos pos = core.offset(dx, dy, dz);
                        if (pos.equals(core) || !level.hasChunkAt(pos)) continue;
                        BlockState partState = level.getBlockState(pos);
                        if (partState.is(DeuteriumRegistration.DEUTERIUM_TOWER_PART.get())
                                && DeuteriumPartBlock.core(pos, partState).equals(core)) {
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
