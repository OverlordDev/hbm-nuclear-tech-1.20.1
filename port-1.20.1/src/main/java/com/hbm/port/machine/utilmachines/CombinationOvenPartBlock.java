package com.hbm.port.machine.utilmachines;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Invisible shell of the combination oven. The original {@code FurnaceCombination.createNewTileEntity}
 * returns {@code TileEntityProxyCombo().inventory().fluid()} for every dummy metadata below the
 * core range, so all seventeen shells carry the proxy (migrated in {@code dummyable1}); the
 * {@code PORT} flag still marks the sixteen {@code makeExtra} rim cells for the fluid port table.
 */
public class CombinationOvenPartBlock extends UtilMachinePartBlock {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, CombinationOvenLayout.RADIUS * 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, CombinationOvenLayout.HEIGHT);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, CombinationOvenLayout.RADIUS * 2);
    public static final BooleanProperty PORT = BooleanProperty.create("port");

    public CombinationOvenPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, CombinationOvenLayout.RADIUS)
                .setValue(DY, 0).setValue(DZ, CombinationOvenLayout.RADIUS).setValue(PORT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ, PORT);
    }

    @Override public UtilMachineShape shape() { return CombinationOvenLayout.SHAPE; }
    @Override public Block coreBlock() { return UtilMachinesRegistration.FURNACE_COMBINATION.get(); }
    @Override protected boolean isPort(BlockState state) { return state.getValue(PORT); }
    @Override protected boolean proxyOnAllDummies() { return true; }

    @Override protected BlockEntity createPortEntity(BlockPos pos, BlockState state) {
        return new CombinationOvenPartEntity(pos, state);
    }

    @Override public BlockPos coreOf(BlockPos pos, BlockState state) {
        return pos.offset(CombinationOvenLayout.RADIUS - state.getValue(DX),
                -state.getValue(DY), CombinationOvenLayout.RADIUS - state.getValue(DZ));
    }
}
