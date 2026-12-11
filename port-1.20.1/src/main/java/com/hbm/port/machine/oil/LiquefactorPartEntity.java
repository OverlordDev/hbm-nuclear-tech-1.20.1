package com.hbm.port.machine.oil;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** One original {@code TileEntityProxyCombo} port cell of the liquefactor. */
public class LiquefactorPartEntity extends OilMachinePartEntity {
    public LiquefactorPartEntity(BlockPos pos, BlockState state) {
        super(LiquefactorRegistration.MACHINE_LIQUEFACTOR_PORT_ENTITY.get(), pos, state);
    }
}
