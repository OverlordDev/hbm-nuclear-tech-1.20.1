package com.hbm.port.machine.oil;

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
 * Invisible shell of a liquefactor/solidifier multiblock. The state stores the part offset from
 * the core (biased by one on X/Z, uncompressed on Y), so the core can be resolved without knowing
 * the facing. Only the five original port cells other than the core have {@code PORT = true} and
 * therefore a block entity, like the original {@code makeExtra} upgraded them to
 * {@code TileEntityProxyCombo}; the core block itself is the sixth port.
 */
abstract class OilMachinePartBlock extends BaseEntityBlock {
    static final IntegerProperty DX = IntegerProperty.create("dx", 0, OilMachineLayout.RADIUS * 2);
    static final IntegerProperty DY = IntegerProperty.create("dy", 0, OilMachineLayout.HEIGHT);
    static final IntegerProperty DZ = IntegerProperty.create("dz", 0, OilMachineLayout.RADIUS * 2);
    static final BooleanProperty PORT = BooleanProperty.create("port");

    protected OilMachinePartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, OilMachineLayout.RADIUS).setValue(DY, 0)
                .setValue(DZ, OilMachineLayout.RADIUS).setValue(PORT, false));
    }

    protected abstract Block coreBlock();

    protected abstract Block partBlock();

    protected abstract BlockEntity createPartEntity(BlockPos pos, BlockState state);

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, PORT);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PORT) ? createPartEntity(pos, state) : null;
    }

    static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(OilMachineLayout.RADIUS - state.getValue(DX), -state.getValue(DY),
                OilMachineLayout.RADIUS - state.getValue(DZ));
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        return OilMachineBlock.openMenu(level, core(pos, state), player);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) {
                OilMachineBlock.dismantle(level, coreBlock(), partBlock(), core(pos, state), true, null);
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
