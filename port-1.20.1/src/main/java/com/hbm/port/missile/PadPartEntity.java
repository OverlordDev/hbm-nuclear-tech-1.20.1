package com.hbm.port.missile;

import com.hbm.port.block.multiblock.DummyProxyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Proxy cell of the large launch pad, the port of the original {@code TileEntityProxyCombo}
 * created for every non-core cell, on the shared {@link DummyProxyEntity} layer
 * ({@code dummyable3}) with the original per-cell flags: the eight {@code makeExtra} port
 * cells are inventory/power/fluid, the other 72 cells inventory-only. Forge capabilities and
 * the nodespace proxies resolve to the core through the metadata walk.
 */
public class PadPartEntity extends DummyProxyEntity {
    public PadPartEntity(BlockPos pos, BlockState state) {
        super(Missile3Registration.PAD_PART_ENTITY.get(), pos, state);
        this.inventory();
        if (PadPartBlock.isPort(state)) this.power().fluid();
    }
}
