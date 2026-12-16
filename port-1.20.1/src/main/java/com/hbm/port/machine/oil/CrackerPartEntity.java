package com.hbm.port.machine.oil;

import com.hbm.port.block.multiblock.DummyProxyEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port part of the catalytic cracking tower: the counterpart of the original
 * {@code TileEntityProxyCombo(false, false, true)} at the eight {@code getPorts()} cells,
 * migrated to the shared {@link DummyProxyEntity} layer with only the fluid flag. Fluid
 * nodespace resolves it through the fluid flag before subscribing, so all eight ports subscribe
 * the same core exactly once per net. The other 359 shells have no block entity and therefore
 * cannot be used as a fluid connection.
 */
public class CrackerPartEntity extends DummyProxyEntity {
    public CrackerPartEntity(BlockPos pos, BlockState state) {
        super(CrackerRegistration.MACHINE_CRACKER_PORT_ENTITY.get(), pos, state);
        this.fluid();
    }
}
