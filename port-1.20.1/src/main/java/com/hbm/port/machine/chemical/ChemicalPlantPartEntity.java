package com.hbm.port.machine.chemical;

import com.hbm.port.block.multiblock.DummyProxyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One of the eight original {@code TileEntityProxyCombo().inventory().power().fluid()} port parts
 * of the chemical plant, migrated to the shared {@link DummyProxyEntity} layer: the flags gate
 * item/power/fluid delegation exactly like the original, and both nodespaces resolve it to the
 * core, so a duct or cable touching any ring cell subscribes the machine itself.
 */
public class ChemicalPlantPartEntity extends DummyProxyEntity {
    public ChemicalPlantPartEntity(BlockPos pos, BlockState state) {
        super(ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT_PART_ENTITY.get(), pos, state);
        this.inventory().power().fluid();
    }
}
