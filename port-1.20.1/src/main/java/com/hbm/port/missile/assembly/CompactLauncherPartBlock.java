package com.hbm.port.missile.assembly;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One of the eight cells around the compact launcher core.
 *
 * <p>The original used two dummy blocks ({@code dummy_plate_compact_launcher} and
 * {@code dummy_port_compact_launcher}), each with a {@code TileEntityDummy} that stored the core
 * coordinates. The port stores the index of the cell inside the original 3 x 3 footprint instead,
 * so the core can be recomputed after a reload without a block entity. The four even indices are
 * the original ports (full cubes, exactly as {@code DummyBlockMachine} without a bounds override),
 * the four odd indices are the original plates, whose one pixel top plate keeps the original
 * zero-height collision plane at {@code y + 1}. Both original dummies used the {@code block_steel}
 * texture.</p>
 */
public class CompactLauncherPartBlock extends Block {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, CompactLauncherBlock.PART_COUNT - 1);
    /** The original plate plane, kept as the visible top pixel of the block. */
    private static final VoxelShape TOP_PLATE = Block.box(0.0D, 15.0D, 0.0D, 16.0D, 16.0D, 16.0D);
    /** Original {@code DummyBlockMachine} default bounds: the ports were full cubes. */
    private static final VoxelShape FULL_CUBE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D);

    public CompactLauncherPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PART, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(PART); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return CompactLauncherBlock.isPort(state.getValue(PART)) ? FULL_CUBE : TOP_PLATE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return getShape(state, level, pos, context);
    }

    public static BlockPos core(BlockPos part, BlockState state) {
        return core(part, state.getValue(PART));
    }

    public static BlockPos core(BlockPos part, int index) {
        return part.offset(-CompactLauncherBlock.partX(index), 0, -CompactLauncherBlock.partZ(index));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        if (level.getBlockEntity(core) instanceof CompactLauncherEntity launcher) {
            if (!level.isClientSide) player.openMenu(launcher);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) CompactLauncherBlock.dismantle(level, core(pos, state), true);
        super.onRemove(state, level, pos, next, moving);
    }
}
