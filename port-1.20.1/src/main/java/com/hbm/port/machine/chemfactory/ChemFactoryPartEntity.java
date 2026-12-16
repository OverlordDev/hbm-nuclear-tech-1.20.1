package com.hbm.port.machine.chemfactory;

import com.hbm.port.api.tile.IConditionalItemAccess;
import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.block.multiblock.DummyProxyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One of the twenty six original {@code TileEntityProxyDyn().inventory().power().fluid()} port
 * parts of the chemical factory, migrated to the shared {@link DummyProxyEntity} layer. Network
 * participation no longer runs through this part: the core owns {@code TilePort} nodes on the
 * original port cells (including the coolant delegate line), so this part is {@link IPortManaged}
 * and the nodespace neighbour scan skips it. Capability lookups delegate gated by the original
 * flags, with the core's conditional per-cell item access applied at this cell's own position.
 */
public class ChemFactoryPartEntity extends DummyProxyEntity implements IPortManaged, IConditionalItemAccess {
    public ChemFactoryPartEntity(BlockPos pos, BlockState state) {
        super(ChemFactoryRegistration.partEntityType(), pos, state);
        this.inventory().power().fluid();
    }

    /** Conditional item access: the core answers per interacting cell, the part is the cell. */
    @Override public int[] getAccessibleSlotsFromSide(BlockPos from, Direction side) {
        return this.getTile() instanceof ChemFactoryEntity factory
                ? factory.getAccessibleSlotsFromSide(this.worldPosition, side) : new int[0];
    }
}
