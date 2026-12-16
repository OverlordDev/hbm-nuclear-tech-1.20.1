package com.hbm.port.machine.orbusprecass;

import com.hbm.port.block.multiblock.DummyProxyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One of the eight original {@code TileEntityProxyCombo().inventory().power().fluid()} port
 * cells of the precision assembly machine (inherited from {@code MachineAssemblyMachine}),
 * migrated to the shared {@link DummyProxyEntity} layer: the flags gate item/power/fluid
 * delegation exactly like the original, and both nodespaces resolve it to the core.
 */
public class PrecAssPartEntity extends DummyProxyEntity {
    public PrecAssPartEntity(BlockPos pos, BlockState state) {
        super(OrbusPrecassRegistration.PRECASS_PART_ENTITY.get(), pos, state);
        this.inventory().power().fluid();
    }
}
