package com.hbm.port.machine.zirnox;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Invisible shell of the ZIRNOX reactor, the 1.20 counterpart of the {@code BlockDummyable}
 * dummy metadata: relative core offsets plus a port flag. Only the five port cells carry a
 * {@link ZirnoxPortEntity}; the other 77 cells have no block entity and cannot be used as a
 * connection.
 */
public class ZirnoxPartBlock extends BaseEntityBlock {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, ZirnoxLayout.RADIUS * 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, ZirnoxLayout.HEIGHT);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, ZirnoxLayout.RADIUS * 2);
    public static final BooleanProperty PORT = BooleanProperty.create("port");

    public ZirnoxPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, ZirnoxLayout.RADIUS).setValue(DY, 0)
                .setValue(DZ, ZirnoxLayout.RADIUS).setValue(PORT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, PORT);
    }

    @Override public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PORT) ? new ZirnoxPortEntity(pos, state) : null;
    }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(ZirnoxLayout.RADIUS - state.getValue(DX), -state.getValue(DY), ZirnoxLayout.RADIUS - state.getValue(DZ));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core)) return InteractionResult.PASS;
        if (level.getBlockEntity(core) instanceof ZirnoxEntity zirnox) {
            if (!level.isClientSide && !player.isShiftKeyDown()) {
                com.hbm.port.entity.mob2.Mob2Hooks.markFBI(player);
                player.openMenu(zirnox);
            }
            return player.isShiftKeyDown() ? InteractionResult.PASS : InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) ZirnoxBlock.dismantle(level, core(pos, state), true);
        super.onRemove(state, level, pos, newState, moving);
    }

    @Override public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, BlockPos fromPos, boolean moving) {
        super.neighborChanged(state, level, pos, neighbor, fromPos, moving);
        if (!level.isClientSide) ZirnoxBlock.updateRedstone(level, core(pos, state));
    }
}
