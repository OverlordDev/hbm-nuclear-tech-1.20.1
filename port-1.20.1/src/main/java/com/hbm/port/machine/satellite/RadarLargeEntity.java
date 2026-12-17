package com.hbm.port.machine.satellite;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineRadarLarge}: the normal radar with a
 * 3,000 block range instead of 1,000 ({@code radarLargeRange}) and the larger render box, which
 * this slice does not need. Everything else, including the power drain and the map, is inherited.
 */
public class RadarLargeEntity extends RadarEntity {
    /** The model reaches outside the core cell. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    /** {@code TileEntityMachineRadarLarge.radarLargeRange}. */
    public static final int RADAR_LARGE_RANGE = 3_000;

    public RadarLargeEntity(BlockPos pos, BlockState state) {
        super(SatelliteRegistration.RADAR_LARGE_ENTITY.get(), pos, state);
    }

    @Override public int getRange() { return RADAR_LARGE_RANGE; }
}
