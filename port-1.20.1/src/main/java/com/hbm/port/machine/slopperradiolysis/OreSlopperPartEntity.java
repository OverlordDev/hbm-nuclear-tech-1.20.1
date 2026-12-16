package com.hbm.port.machine.slopperradiolysis;

import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.block.multiblock.DummyProxyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One of the eight original {@code TileEntityProxyCombo().inventory().power().fluid()} cells
 * of the ore slopper, migrated to the shared {@link DummyProxyEntity} layer: the flags gate
 * item/power/fluid delegation exactly like the original, so a hopper or pipe touching a port
 * reaches the core inventory. The part is {@link IPortManaged}, so network participation runs
 * through the core's port nodes, not through this cell.
 */
public class OreSlopperPartEntity extends DummyProxyEntity implements IPortManaged {
    public OreSlopperPartEntity(BlockPos pos, BlockState state) {
        super(SlopperRadiolysisRegistration.ORE_SLOPPER_PART_ENTITY.get(), pos, state);
        this.inventory().power().fluid();
    }
}
