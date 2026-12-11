package com.hbm.port.machine.firebox;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * Invisible dummy of the firebox. The state stores the cell inside the 3 x 3 footprint, from
 * which {@link #core(BlockPos, BlockState)} reconstructs the core position like the blast
 * furnace part block does.
 */
public class FireboxPartBlock extends Block {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, 2);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, 2);

    public FireboxPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, 1).setValue(DZ, 1));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(DX, DZ); }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(1 - state.getValue(DX), 0, 1 - state.getValue(DZ));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        if (level.getBlockEntity(core) instanceof FireboxEntity firebox) {
            if (!level.isClientSide) player.openMenu(firebox);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            FireboxBlock.dismantle(level, core(pos, state), true);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
