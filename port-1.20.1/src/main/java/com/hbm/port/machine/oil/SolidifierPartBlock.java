package com.hbm.port.machine.oil;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Invisible shell of the solidifier; only the five port cells carry a proxy entity. */
public class SolidifierPartBlock extends OilMachinePartBlock {
    public SolidifierPartBlock(Properties properties) {
        super(properties);
    }

    @Override protected Block coreBlock() { return LiquefactorRegistration.MACHINE_SOLIDIFIER.get(); }
    @Override protected Block partBlock() { return LiquefactorRegistration.MACHINE_SOLIDIFIER_PART.get(); }

    @Override protected BlockEntity createPartEntity(BlockPos pos, BlockState state) {
        return new SolidifierPartEntity(pos, state);
    }
}
