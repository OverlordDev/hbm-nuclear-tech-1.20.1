package com.hbm.port.machine.oil;

import com.hbm.port.block.multiblock.DummyProxyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One of the four original {@code TileEntityProxyCombo().fluid().power().inventory()} port
 * parts of the refinery, migrated to the shared {@link DummyProxyEntity} layer: the flags gate
 * item/power/fluid delegation exactly like the original, and both nodespaces resolve it to the
 * core, so a duct or cable touching any corner subscribes the machine itself exactly once.
 */
public class RefineryPartEntity extends DummyProxyEntity {
    public RefineryPartEntity(BlockPos pos, BlockState state) {
        super(RefineryRegistration.MACHINE_REFINERY_PORT_ENTITY.get(), pos, state);
        this.inventory().power().fluid();
    }
}
