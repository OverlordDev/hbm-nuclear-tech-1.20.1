package com.hbm.port.machine.pyrocoker;

import com.hbm.port.block.multiblock.DummyProxyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One of the six original {@code TileEntityProxyCombo().inventory().power().fluid()} port parts
 * of the pyro oven, migrated to the shared {@link DummyProxyEntity} layer: the flags gate
 * item/power/fluid delegation exactly like the original, and both nodespaces resolve it to the
 * core, so a duct or cable touching any port subscribes the machine itself exactly once per net.
 */
public class PyroOvenPartEntity extends DummyProxyEntity {
    public PyroOvenPartEntity(BlockPos pos, BlockState state) {
        super(PyroCokerRegistration.MACHINE_PYROOVEN_PORT_ENTITY.get(), pos, state);
        this.inventory().power().fluid();
    }
}
