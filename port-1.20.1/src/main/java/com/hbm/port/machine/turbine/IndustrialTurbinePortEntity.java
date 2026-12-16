package com.hbm.port.machine.turbine;

import com.hbm.port.block.multiblock.DummyProxyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port part of the industrial steam turbine: the counterpart of the original
 * {@code TileEntityProxyCombo().fluid().power()} at the seven {@code getAllPorts} positions,
 * migrated to the shared {@link DummyProxyEntity} layer with the power and fluid flags. Both
 * nodespaces resolve it to the core through those flags, so several ports touching the same
 * net subscribe the core exactly once. Only the seven port cells have this block entity; the
 * other 55 shells have none and cannot be used as a connection.
 */
public class IndustrialTurbinePortEntity extends DummyProxyEntity {
    public IndustrialTurbinePortEntity(BlockPos pos, BlockState state) {
        super(TurbineRegistration.MACHINE_INDUSTRIAL_TURBINE_PORT_ENTITY.get(), pos, state);
        this.power().fluid();
    }
}
