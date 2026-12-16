package com.hbm.port.machine.pyrocoker;

import com.hbm.port.block.multiblock.DummyProxyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One of the four original {@code TileEntityProxyCombo().inventory().fluid()} port parts of the
 * coker (the {@code meta >= extra} cells), migrated to the shared {@link DummyProxyEntity}
 * layer. The fluid nodespace resolves it to the core through the fluid flag; the coker consumes
 * heat from the block below, not from the network, so the power flag stays off.
 */
public class CokerPartEntity extends DummyProxyEntity {
    public CokerPartEntity(BlockPos pos, BlockState state) {
        super(PyroCokerRegistration.MACHINE_COKER_PORT_ENTITY.get(), pos, state);
        this.inventory().fluid();
    }
}
