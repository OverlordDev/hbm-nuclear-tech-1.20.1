package com.hbm.port.machine.deuterium;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityMachinePuF6Tank}. The original class is an empty {@code TileEntity}
 * subclass: it stores nothing, ticks nothing and exposes no tank or port. The port therefore only
 * exists so the block has the same bare block entity identity.
 */
public class PuF6TankEntity extends BlockEntity {
    public PuF6TankEntity(BlockPos pos, BlockState state) {
        super(DeuteriumRegistration.PUF6_TANK_ENTITY.get(), pos, state);
    }
}
