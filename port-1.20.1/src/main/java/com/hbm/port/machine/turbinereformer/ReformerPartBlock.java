package com.hbm.port.machine.turbinereformer;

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
 * Invisible dummy of the catalytic reformer; 84 of them fill the 85-cell multiblock. The state
 * stores the part offset from the core with the original asymmetry (DX/DZ biased by two, DY
 * uncompressed), so the core can be resolved without knowing the facing. Only the six tile port
 * cells have {@code PORT = true} and therefore a block entity, like the original
 * {@code TileEntityProxyCombo().fluid().power()} proxies.
 */
public class ReformerPartBlock extends BaseEntityBlock {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, ReformerLayout.RADIUS * 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, ReformerLayout.HEIGHT);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, ReformerLayout.RADIUS * 2);
    public static final BooleanProperty PORT = BooleanProperty.create("port");

    public ReformerPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, ReformerLayout.RADIUS)
                .setValue(DY, 0).setValue(DZ, ReformerLayout.RADIUS).setValue(PORT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, PORT);
    }

    @Override public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PORT) ? new ReformerPartEntity(pos, state) : null;
    }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(ReformerLayout.RADIUS - state.getValue(DX), -state.getValue(DY),
                ReformerLayout.RADIUS - state.getValue(DZ));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core) || !level.getBlockState(core).is(TurbineReformerRegistration.MACHINE_CATALYTIC_REFORMER.get())) return InteractionResult.PASS;
        return ReformerBlock.openMenu(level, core, player);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) ReformerBlock.dismantle(level, core(pos, state), true);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
