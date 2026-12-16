package com.hbm.port.machine.satellite;

import com.hbm.port.api.multiblock.IDummyPart;
import com.hbm.port.block.multiblock.MultiblockHelper;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Invisible shell cell of the three multiblocks of this slice: the 3 x 3 x 5 large radar, the
 * 3 x 3 x 1 cargo landing pad and the 2 x 2 x 1 radar screen. Migrated to the shared
 * dummyable layer in {@code dummyable3}: the state carries the world offset from the core
 * (biased by two) and the shape, so the core resolves from the cell alone, and tile entities
 * exist exactly where the originals put proxies - every dock cell (inventory), the large
 * radar's four power ports, and nowhere on the screen. Breaking a shell dismantles the whole
 * machine like the original dummyable blocks, and orphan shells remove themselves.
 */
public class SatellitePartBlock extends BaseEntityBlock implements IDummyPart {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, 4);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, 4);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, 4);
    public static final IntegerProperty SHAPE = IntegerProperty.create("shape", 0, 2);

    public SatellitePartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, 2).setValue(DY, 0).setValue(DZ, 2)
                .setValue(SHAPE, SatelliteMultiblockBlock.Shape.DOCK.ordinal()));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, SHAPE);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        SatelliteMultiblockBlock.Shape shape = SatelliteMultiblockBlock.Shape.values()[state.getValue(SHAPE)];
        return switch (shape) {
            case DOCK -> new SatellitePartEntity(pos, state);
            case RADAR_LARGE -> isExtra(state) ? new SatellitePartEntity(pos, state) : null;
            case SCREEN -> null;
        };
    }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(2 - state.getValue(DX), -state.getValue(DY), 2 - state.getValue(DZ));
    }

    @Override public BlockPos coreOf(BlockPos pos, BlockState state) { return core(pos, state); }

    /** One shell block serves the three cores, so the exact core block is left to the shape. */
    @Override @Nullable public Block coreBlock() { return null; }

    @Nullable
    public static Block coreBlockFor(int shapeOrdinal) {
        return switch (SatelliteMultiblockBlock.Shape.values()[shapeOrdinal]) {
            case RADAR_LARGE -> SatelliteRegistration.MACHINE_RADAR_LARGE.get();
            case SCREEN -> SatelliteRegistration.RADAR_SCREEN.get();
            case DOCK -> SatelliteRegistration.SAT_DOCK.get();
        };
    }

    @Override public boolean isExtra(BlockState state) {
        SatelliteMultiblockBlock.Shape shape = SatelliteMultiblockBlock.Shape.values()[state.getValue(SHAPE)];
        return switch (shape) {
            case DOCK -> true;
            case RADAR_LARGE -> state.getValue(DY) == 0
                    && Math.abs(state.getValue(DX) - 2) + Math.abs(state.getValue(DZ) - 2) == 1;
            case SCREEN -> false;
        };
    }

    /** {@code BlockDummyable.onNeighborBlockChange}: an orphan shell removes itself. */
    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighbor, neighborPos, movedByPiston);
        MultiblockHelper.destroyIfOrphan(level, pos, this);
    }

    /** The large radar's four {@code getAllPorts} cells forward the core's redstone output. */
    @Override public boolean isSignalSource(BlockState state) { return true; }

    @Override
    public int getSignal(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
            net.minecraft.core.Direction direction) {
        if (level instanceof Level l && isExtra(state)
                && l.getBlockEntity(core(pos, state)) instanceof RadarEntity radar) {
            return radar.getRedPower();
        }
        return 0;
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        BlockState coreState = level.getBlockState(core);
        Block coreBlock = coreBlockFor(state.getValue(SHAPE));
        if (coreBlock == null || !coreState.is(coreBlock)) return InteractionResult.PASS;
        BlockHitResult retargeted = new BlockHitResult(hit.getLocation(), hit.getDirection(), core, hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS);
        return coreBlock.use(coreState, level, core, player, hand, retargeted);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            SatelliteMultiblockBlock.dismantle(level, core(pos, state), true, null);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
