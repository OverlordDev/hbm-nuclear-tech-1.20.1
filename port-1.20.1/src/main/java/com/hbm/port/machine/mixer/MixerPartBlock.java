package com.hbm.port.machine.mixer;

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
 * Invisible dummy of the industrial mixer. The state stores the vertical offset from the core
 * (0 for the first shell, 1 for the second) so the core can be resolved without any rotation.
 * Only the second shell has {@code PORT = true} and therefore a block entity, like the original
 * {@code makeExtra} upgraded exactly the top cell of {@code TilePortShapes.mixer}.
 */
public class MixerPartBlock extends BaseEntityBlock {
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, 1);
    public static final BooleanProperty PORT = BooleanProperty.create("port");

    public MixerPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DY, 0).setValue(PORT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DY, PORT);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PORT) ? new MixerPartEntity(pos, state) : null;
    }

    /** The core is {@code dy + 1} blocks below the shell. */
    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.below(state.getValue(DY) + 1);
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core) || !level.getBlockState(core).is(MixerRegistration.MACHINE_MIXER.get())) return InteractionResult.PASS;
        return MixerBlock.openMenu(level, core, player);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) MixerBlock.dismantle(level, core(pos, state), true, null);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
