package com.hbm.port.machine.oil;

import com.hbm.port.block.multiblock.DummyProxyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One of the five original {@code TileEntityProxyCombo(true, true, true)} port shells of a
 * liquefactor/solidifier, migrated to the shared {@link DummyProxyEntity} layer: the flags
 * gate item/power/fluid delegation exactly like the original, and both nodespaces resolve it
 * to the core, so a duct or cable touching any port subscribes the machine itself exactly once.
 */
abstract class OilMachinePartEntity extends DummyProxyEntity {
    protected OilMachinePartEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        this.inventory().power().fluid();
    }
}
