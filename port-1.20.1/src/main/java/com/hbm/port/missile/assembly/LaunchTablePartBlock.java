package com.hbm.port.missile.assembly;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * One of the 80 deck cells of the launch table.
 *
 * <p>The original used two dummy blocks ({@code dummy_plate_launch_table} and
 * {@code dummy_port_launch_table}), each with a {@code TileEntityDummy} that stored the core
 * coordinates. The port stores the index of the cell inside the original 9 x 9 footprint instead,
 * so the core can be recomputed after a reload without a block entity; the port/plate distinction
 * only selected which dummy could relay energy and fluid, and the port's networks scan the core
 * directly, so both kinds share the original {@code block_steel} texture. Like
 * {@code DummyOldBase}, a broken part destroys its core and a right click opens the core GUI.</p>
 */
public class LaunchTablePartBlock extends Block {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, LaunchTableBlock.PART_COUNT);

    public LaunchTablePartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PART, 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(PART); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    public static BlockPos core(BlockPos part, BlockState state) {
        return core(part, state.getValue(PART));
    }

    public static BlockPos core(BlockPos part, int index) {
        int side = LaunchTableBlock.RANGE * 2 + 1;
        return part.offset(LaunchTableBlock.RANGE - index / side, 0, LaunchTableBlock.RANGE - index % side);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        if (level.getBlockEntity(core) instanceof LaunchTableEntity table) {
            if (!level.isClientSide) player.openMenu(table);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) LaunchTableBlock.dismantle(level, core(pos, state), true);
        super.onRemove(state, level, pos, next, moving);
    }
}
