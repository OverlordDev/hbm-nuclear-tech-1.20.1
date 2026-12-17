package com.hbm.port.machine.condenser;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Invisible shell of the high-power steam condenser; 62 of them fill the 7 x 3 x 3 volume around
 * the core. The state stores the part's world offset from the core (DX/DZ biased by the radius,
 * DY the vertical offset), so the core can be found without knowing the facing direction. Only
 * the six original {@code getAllPorts} cells carry a block entity ({@code PORT = true}), the
 * counterpart of the original {@code TileEntityProxyCombo().power().fluid()}; every other shell
 * has no block entity and therefore cannot be used as a connection.
 */
public class CondenserPoweredPartBlock extends BaseEntityBlock {
    /** The long axis follows the facing, so both horizontal offsets need the larger half-width. */
    static final int BIAS = Math.max(CondenserPoweredLayout.LATERAL_RADIUS, CondenserPoweredLayout.DEPTH);
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, BIAS * 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, CondenserPoweredLayout.HEIGHT);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, BIAS * 2);
    public static final BooleanProperty PORT = BooleanProperty.create("port");

    public CondenserPoweredPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, BIAS)
                .setValue(DY, 0).setValue(DZ, BIAS).setValue(PORT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, PORT);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PORT) ? new CondenserPoweredPortEntity(pos, state) : null;
    }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(BIAS - state.getValue(DX), -state.getValue(DY),
                BIAS - state.getValue(DZ));
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) CondenserPoweredBlock.dismantle(level, core(pos, state), true);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
