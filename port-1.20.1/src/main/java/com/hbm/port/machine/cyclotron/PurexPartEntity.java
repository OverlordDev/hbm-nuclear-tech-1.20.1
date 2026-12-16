package com.hbm.port.machine.cyclotron;

import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.block.multiblock.DummyProxyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One of the sixteen original {@code TileEntityProxyCombo().inventory().power().fluid()} port
 * parts of the PUREX, migrated to the shared {@link DummyProxyEntity} layer. Network
 * participation runs through the core's {@code TilePort} nodes on the ring cells, so this part
 * is {@link IPortManaged} and the nodespace neighbour scan skips it; capability lookups delegate
 * gated by the original flags.
 */
public class PurexPartEntity extends DummyProxyEntity implements IPortManaged {
    public PurexPartEntity(BlockPos pos, BlockState state) {
        super(CyclotronRegistration.MACHINE_PUREX_PART_ENTITY.get(), pos, state);
        this.inventory().power().fluid();
    }
}
