package com.hbm.port.machine.utilmachines;

import com.hbm.port.config.HbmConfig;
import com.hbm.port.pollution.PollutionSources;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Port of {@code TileEntityChimneyIndustrial}: ash and soot, 0.1 pollution modifier. */
public class ChimneyIndustrialEntity extends ChimneyEntity {
    public ChimneyIndustrialEntity(BlockPos pos, BlockState state) {
        super(UtilMachinesRegistration.CHIMNEY_INDUSTRIAL_ENTITY.get(), pos, state);
    }

    /** {@code TileEntityChimneyIndustrial}: rampant override halved, otherwise 0.1. */
    @Override public double getPollutionMod() {
        return HbmConfig.rampantMode() ? HbmConfig.rampantSmokeStackOverride() / 2 : PollutionSources.CHIMNEY_INDUSTRIAL_POLLUTION_MOD;
    }
    @Override public boolean capturesSoot() { return true; }
}
