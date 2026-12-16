package com.hbm.port.machine.turbinereformer;

import com.hbm.port.block.multiblock.DummyProxyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One of the three port cells of the large steam turbine: the counterpart of the original
 * {@code TileEntityProxyCombo(false, true, true)} created by {@code makeExtra} at the cells of
 * {@code TileEntityMachineLargeTurbine.getPorts()}, migrated to the shared
 * {@link DummyProxyEntity} layer with the power and fluid flags. Both nodespaces resolve it to
 * the core through those flags, so a duct or cable touching any port subscribes the core
 * exactly once. The original tile does not restrict {@code canConnect}, so every side is a
 * valid fluid and energy face.
 */
public class LargeTurbinePartEntity extends DummyProxyEntity {
    public LargeTurbinePartEntity(BlockPos pos, BlockState state) {
        super(TurbineReformerRegistration.MACHINE_LARGE_TURBINE_PORT_ENTITY.get(), pos, state);
        this.power().fluid();
    }
}
