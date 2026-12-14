package com.hbm.port.machine.deuterium;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Invisible shell cell shared by the deuterium tower and the big tank, the 1.20 equivalent of the
 * {@code BlockDummyable} dummies. The state stores the signed offset from the core (biased into
 * positive ranges), so the core can be resolved without knowing the facing, which may already be
 * gone when a shell is broken.
 *
 * <p>{@code PORT} is true only on the original {@code makeExtra} cells: the four bottom cells of
 * the tower and the two end-cap cells of the big tank. Those cells carry the proxy entity; all
 * other cells have no block entity at all, exactly like the plain dummies.</p>
 */
public class DeuteriumPartBlock extends BaseEntityBlock {
    /** Both machines fit inside {@code -6..6} horizontally; the tower is 9 blocks tall. */
    public static final int BIAS = 6;
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, BIAS * 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, 9);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, BIAS * 2);
    public static final BooleanProperty PORT = BooleanProperty.create("port");
    private static final VoxelShape SHAPE = Shapes.block();

    public DeuteriumPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, BIAS).setValue(DY, 0).setValue(DZ, BIAS)
                .setValue(PORT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, PORT);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
            CollisionContext context) {
        return SHAPE;
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PORT) ? new DeuteriumPartEntity(pos, state) : null;
    }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(BIAS - state.getValue(DX), -state.getValue(DY), BIAS - state.getValue(DZ));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        if (level.getBlockEntity(core) instanceof BigAssTankEntity) {
            return BigAssTankBlock.useCore(level, core, player, hand);
        }
        return InteractionResult.PASS;
    }

    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }

    @Override public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        BlockPos core = core(pos, state);
        return level.hasChunkAt(core) && level.getBlockEntity(core) instanceof BigAssTankEntity tank
                ? tank.getComparatorPower() : 0;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            BlockPos core = core(pos, state);
            if (level.getBlockState(core).is(DeuteriumRegistration.MACHINE_DEUTERIUM_TOWER.get())) {
                DeuteriumTowerBlock.dismantle(level, core, true);
            } else if (level.getBlockState(core).is(DeuteriumRegistration.MACHINE_BIGASSTANK.get())) {
                BigAssTankBlock.dismantle(level, core, true);
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
