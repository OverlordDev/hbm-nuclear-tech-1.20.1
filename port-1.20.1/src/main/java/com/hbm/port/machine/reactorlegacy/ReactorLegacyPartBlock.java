package com.hbm.port.machine.reactorlegacy;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * One of the two invisible {@code BlockDummyable} cells above a legacy reactor core. {@code DY} is
 * the distance above the core, exactly the original dummy metadata {@code findCore} walks back.
 */
public class ReactorLegacyPartBlock extends Block {
    public static final IntegerProperty DY = IntegerProperty.create("dy", 1, ReactorLegacyLayout.PART_COUNT);

    public ReactorLegacyPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DY, 1));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DY);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    public static BlockPos coreOf(BlockPos pos, BlockState state) { return pos.below(state.getValue(DY)); }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        MenuProvider provider = ReactorLegacyLayout.coreEntity(level, pos, state);
        if (provider == null) return InteractionResult.PASS;
        if (!level.isClientSide) player.openMenu(provider);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide) {
            ReactorLegacyLayout.dismantle(level, coreOf(pos, state), true);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
