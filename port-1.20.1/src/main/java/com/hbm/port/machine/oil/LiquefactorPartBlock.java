package com.hbm.port.machine.oil;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Invisible shell of the liquefactor; only the five port cells carry a proxy entity. */
public class LiquefactorPartBlock extends OilMachinePartBlock {
    public LiquefactorPartBlock(Properties properties) {
        super(properties);
    }

    @Override protected Block coreBlock() { return LiquefactorRegistration.MACHINE_LIQUEFACTOR.get(); }
    @Override protected Block partBlock() { return LiquefactorRegistration.MACHINE_LIQUEFACTOR_PART.get(); }

    @Override protected BlockEntity createPartEntity(BlockPos pos, BlockState state) {
        return new LiquefactorPartEntity(pos, state);
    }
}
