package com.hbm.port.machine.cyclotron;

import com.hbm.port.api.tile.IConditionalItemAccess;
import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.block.multiblock.DummyProxyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One of the twelve original {@code TileEntityProxyCombo().inventory().power().fluid()} port
 * parts of the cyclotron, migrated to the shared {@link DummyProxyEntity} layer. Network
 * participation runs through the core's {@code TilePort} nodes on the ring cells, so this part
 * is {@link IPortManaged} and the nodespace neighbour scan skips it; capability lookups delegate
 * gated by the original flags, with the core's conditional per-cell item access at this cell.
 */
public class CyclotronPartEntity extends DummyProxyEntity implements IPortManaged, IConditionalItemAccess {
    public CyclotronPartEntity(BlockPos pos, BlockState state) {
        super(CyclotronRegistration.MACHINE_CYCLOTRON_PART_ENTITY.get(), pos, state);
        this.inventory().power().fluid();
    }

    /** Conditional item access: the core answers per interacting cell, the part is the cell. */
    @Override public int[] getAccessibleSlotsFromSide(BlockPos from, Direction side) {
        return this.getTile() instanceof CyclotronEntity cyclotron
                ? cyclotron.getAccessibleSlotsFromSide(this.worldPosition, side) : new int[0];
    }
}
