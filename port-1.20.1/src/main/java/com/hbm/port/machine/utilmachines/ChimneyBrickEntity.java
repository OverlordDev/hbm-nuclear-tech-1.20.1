package com.hbm.port.machine.utilmachines;

import com.hbm.port.pollution.PollutionSources;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code TileEntityChimneyBrick}: ash yes, soot no, 0.25 pollution modifier. */
public class ChimneyBrickEntity extends ChimneyEntity {
    public ChimneyBrickEntity(BlockPos pos, BlockState state) {
        super(UtilMachinesRegistration.CHIMNEY_BRICK_ENTITY.get(), pos, state);
    }

    @Override public double getPollutionMod() { return PollutionSources.CHIMNEY_BRICK_POLLUTION_MOD; }
}
