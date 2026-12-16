package com.hbm.port.machine.assemblyfactory;

import com.hbm.port.block.multiblock.DummyProxyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One of the sixteen original {@code TileEntityProxyDyn().inventory().power().fluid()} port
 * parts of the assembly factory, migrated to the shared {@link DummyProxyEntity} layer: the
 * flags gate item/power/fluid delegation exactly like the original, and both nodespaces resolve
 * it to the core, so a duct or cable touching any ring cell subscribes the machine itself.
 */
public class AssemblyFactoryPartEntity extends DummyProxyEntity {
    public AssemblyFactoryPartEntity(BlockPos pos, BlockState state) {
        super(AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY_PART_ENTITY.get(), pos, state);
        this.inventory().power().fluid();
    }
}
