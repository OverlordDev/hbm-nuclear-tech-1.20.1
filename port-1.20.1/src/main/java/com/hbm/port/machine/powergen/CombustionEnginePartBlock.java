package com.hbm.port.machine.powergen;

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
 * Invisible shell of the combustion engine; 23 of them fill the 2 x 2 x 6 volume around the core.
 *
 * <p>The state stores the world offset of the cell from the core (DX/DZ biased by
 * {@link CombustionEngineLayout#BIAS}, DY unprefixed), so the core can be found without knowing the
 * facing direction. Only the four original {@code getAllPorts} cells carry a block entity
 * ({@code PORT = true}), the counterpart of the original {@code makeExtra} upgrade; every other
 * shell has no block entity and therefore cannot be used as a port.</p>
 */
public class CombustionEnginePartBlock extends BaseEntityBlock {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, CombustionEngineLayout.BIAS * 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, CombustionEngineLayout.HEIGHT);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, CombustionEngineLayout.BIAS * 2);
    public static final BooleanProperty PORT = BooleanProperty.create("port");

    public CombustionEnginePartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, CombustionEngineLayout.BIAS)
                .setValue(DY, 0).setValue(DZ, CombustionEngineLayout.BIAS).setValue(PORT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, PORT);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PORT) ? new CombustionEnginePartEntity(pos, state) : null;
    }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(CombustionEngineLayout.BIAS - state.getValue(DX), -state.getValue(DY),
                CombustionEngineLayout.BIAS - state.getValue(DZ));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos core = core(pos, state);
        if (!level.hasChunkAt(core) || !level.getBlockState(core).is(PowerGenRegistration.MACHINE_COMBUSTION_ENGINE.get())) return InteractionResult.PASS;
        return CombustionEngineBlock.openMenu(level, core, player);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) CombustionEngineBlock.dismantle(level, core(pos, state), true);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
