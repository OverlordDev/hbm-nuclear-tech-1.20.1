package com.hbm.port.machine.oil;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** One original {@code TileEntityProxyCombo} port cell of the solidifier. */
public class SolidifierPartEntity extends OilMachinePartEntity {
    public SolidifierPartEntity(BlockPos pos, BlockState state) {
        super(LiquefactorRegistration.MACHINE_SOLIDIFIER_PORT_ENTITY.get(), pos, state);
    }
}
