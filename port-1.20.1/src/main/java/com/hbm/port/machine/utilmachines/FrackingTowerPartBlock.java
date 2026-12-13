package com.hbm.port.machine.utilmachines;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * One of the 444 invisible shells of the fracking tower. The original gives every dummy a
 * {@code TileEntityProxyCombo(false, true, true)}, but the only port is the core, so the shells stay
 * without a block entity in the port; a right click still opens the core GUI.
 */
public class FrackingTowerPartBlock extends UtilMachinePartBlock {
    public static final IntegerProperty DX = IntegerProperty.create("dx", 0, FrackingTowerLayout.RADIUS * 2);
    public static final IntegerProperty DY = IntegerProperty.create("dy", 0, FrackingTowerLayout.BELOW + FrackingTowerLayout.ABOVE);
    public static final IntegerProperty DZ = IntegerProperty.create("dz", 0, FrackingTowerLayout.RADIUS * 2);

    public FrackingTowerPartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(DX, FrackingTowerLayout.RADIUS)
                .setValue(DY, FrackingTowerLayout.BELOW).setValue(DZ, FrackingTowerLayout.RADIUS));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DX, DY, DZ);
    }

    @Override public UtilMachineShape shape() { return FrackingTowerLayout.SHAPE; }
    @Override public Block coreBlock() { return UtilMachinesRegistration.MACHINE_FRACKING_TOWER.get(); }

    @Override public BlockPos coreOf(BlockPos pos, BlockState state) {
        return pos.offset(FrackingTowerLayout.RADIUS - state.getValue(DX),
                FrackingTowerLayout.BELOW - state.getValue(DY),
                FrackingTowerLayout.RADIUS - state.getValue(DZ));
    }
}
