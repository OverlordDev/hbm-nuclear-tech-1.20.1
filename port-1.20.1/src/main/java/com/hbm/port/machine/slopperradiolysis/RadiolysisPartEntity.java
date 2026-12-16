package com.hbm.port.machine.slopperradiolysis;

import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.block.multiblock.DummyProxyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One of the four original {@code TileEntityProxyCombo(true, true, true)} port cells of the
 * radiolysis chamber, migrated to the shared {@link DummyProxyEntity} layer: the flags gate
 * item/power/fluid delegation exactly like the original. The part is {@link IPortManaged}, so
 * network participation runs through the core's port nodes, not through this cell.
 */
public class RadiolysisPartEntity extends DummyProxyEntity implements IPortManaged {
    public RadiolysisPartEntity(BlockPos pos, BlockState state) {
        super(SlopperRadiolysisRegistration.RADIOLYSIS_PART_ENTITY.get(), pos, state);
        this.inventory().power().fluid();
    }
}
