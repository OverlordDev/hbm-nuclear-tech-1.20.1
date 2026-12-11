package com.hbm.port.machine.solar;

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
 * Invisible shell of the solar boiler; 26 of them fill the 3 x 3 x 3 volume around the core.
 *
 * <p>The state stores the part's offset from the core (DX/DZ biased by 1, DY the vertical offset),
 * so the core can be found without knowing the facing. Only the top-centre shell carries a block
 * entity ({@code PORT = true}), the counterpart of the original {@code makeExtra} call on
 * {@code (x, y + 2, z)}, which created a {@code TileEntityProxyCombo(false, false, true)}. The
 * bottom port is the core block entity itself, exactly like the original {@code getPorts()} entry
 * at {@code (x, y, z)}.</p>
 */
public class SolarBoilerPartBlock extends BaseEntityBlock {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, SolarBoilerLayout.RADIUS * 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, SolarBoilerLayout.HEIGHT);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, SolarBoilerLayout.RADIUS * 2);
    public static final BooleanProperty PORT = BooleanProperty.create("port");

    public SolarBoilerPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, 1).setValue(DY, 0).setValue(DZ, 1).setValue(PORT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, PORT);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }

    @Override @Nullable public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(PORT) ? new SolarBoilerPortEntity(pos, state) : null;
    }

    public static BlockPos core(BlockPos pos, BlockState state) {
        return pos.offset(SolarBoilerLayout.RADIUS - state.getValue(DX), -state.getValue(DY),
                SolarBoilerLayout.RADIUS - state.getValue(DZ));
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock())) {
            if (!level.isClientSide) SolarBoilerBlock.dismantle(level, core(pos, state), true);
            super.onRemove(state, level, pos, next, moving);
        }
    }
}
