package com.hbm.port.missile;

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
 * One of the eight invisible cells around the launch pad core. The index selects the offset of
 * the cell inside the original 3 x 3 footprint, so a part can find its core after a reload without
 * storing coordinates. Only the four corner cells carry a {@link LaunchPadPartEntity} (the
 * original {@code makeExtra} cells); the edge cells had no tile entity in the original and
 * have none here. Migrated to the shared dummyable layer in {@code dummyable3}
 * ({@code IDummyPart} + orphan removal + redstone forwarding).
 */
public class LaunchPadPartBlock extends BaseEntityBlock implements IDummyPart {
    /** Corner indices in {@link #DX}/{@link #DZ} order: the original {@code makeExtra} cells. */
    public static final java.util.Set<Integer> CORNERS = java.util.Set.of(0, 2, 5, 7);
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 7);
    /** Offsets of the eight parts from the core, in the original footprint order. */
    public static final int[] DX = {-1, 0, 1, -1, 1, -1, 0, 1};
    public static final int[] DZ = {-1, -1, -1, 0, 0, 1, 1, 1};

    public LaunchPadPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PART, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(PART); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return CORNERS.contains(state.getValue(PART)) ? new LaunchPadPartEntity(pos, state) : null;
    }

    public static BlockPos core(BlockPos part, BlockState state) {
        int index = state.getValue(PART);
        return part.offset(-DX[index], 0, -DZ[index]);
    }

    @Override public BlockPos coreOf(BlockPos pos, BlockState state) { return core(pos, state); }

    @Override public Block coreBlock() { return MissileRegistration.LAUNCH_PAD.get(); }

    @Override public boolean isExtra(BlockState state) { return CORNERS.contains(state.getValue(PART)); }

    /** {@code BlockDummyable.onNeighborBlockChange}: an orphan shell removes itself. */
    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighbor, neighborPos, movedByPiston);
        MultiblockHelper.destroyIfOrphan(level, pos, this);
    }

    @Override public int getSignal(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, Direction side) {
        return level instanceof Level l ? MultiblockHelper.signal(l, pos, side, false) : 0;
    }

    @Override public int getDirectSignal(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos, Direction side) {
        return level instanceof Level l ? MultiblockHelper.signal(l, pos, side, true) : 0;
    }

    public static BlockPos part(BlockPos core, int index) {
        return core.offset(DX[index], 0, DZ[index]);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        if (level.getBlockEntity(core) instanceof LaunchPadEntity pad) {
            if (!level.isClientSide && !player.isShiftKeyDown()) player.openMenu(pad);
            return player.isShiftKeyDown() ? InteractionResult.PASS : InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) LaunchPadBlock.dismantle(level, core(pos, state), true);
        super.onRemove(state, level, pos, next, moving);
    }
}
