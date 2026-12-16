package com.hbm.port.machine.assembly;

import com.hbm.port.block.multiblock.DummyProxyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One of the eight distinct original {@code TileEntityProxyCombo().inventory().power().fluid()} port
 * cells of {@code MachineAssemblyMachine}, on the shared {@link DummyProxyEntity} layer
 * ({@code dummyable3}): the flags gate item/power/fluid delegation to the core exactly like
 * the original.
 */
public class AssemblyPartEntity extends DummyProxyEntity {
    public AssemblyPartEntity(BlockPos pos, BlockState state) {
        super(AssemblyRegistration.ASSEMBLY_PART_ENTITY.get(), pos, state);
        this.inventory().power().fluid();
    }
}
