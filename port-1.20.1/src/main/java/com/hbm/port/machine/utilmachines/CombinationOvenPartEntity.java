package com.hbm.port.machine.utilmachines;

import com.hbm.port.block.multiblock.DummyProxyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Dummy proxy of the combination oven, migrated to the shared {@link DummyProxyEntity} layer.
 * The original {@code FurnaceCombination} gave every dummy cell a
 * {@code TileEntityProxyCombo().inventory().fluid()}: the inventory flag forwards the item
 * handler (per face, per cell) to the core and {@code IFluidProxy} lets the fluid nodespace
 * subscribe the oven itself, so all rim cells together count as one machine per net.
 */
public class CombinationOvenPartEntity extends DummyProxyEntity {
    public CombinationOvenPartEntity(BlockPos pos, BlockState state) {
        super(UtilMachinesRegistration.FURNACE_COMBINATION_PART_ENTITY.get(), pos, state);
        this.inventory().fluid();
    }
}
