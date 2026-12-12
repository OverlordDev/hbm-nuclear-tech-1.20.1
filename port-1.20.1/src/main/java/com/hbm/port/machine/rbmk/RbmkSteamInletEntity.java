package com.hbm.port.machine.rbmk;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityRBMKInlet}: with the ReaSim boiler dial enabled, pushes up to 16,000 mB
 * from its 32,000 mB water tank into each of the four horizontal RBMK columns.
 */
public class RbmkSteamInletEntity extends RbmkSteamPortEntity implements IFluidStandardReceiver {
    private static final Direction[] HORIZONTALS = { Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST };

    public RbmkSteamInletEntity(BlockPos pos, BlockState state) {
        super(RbmkAuxRegistration.RBMK_STEAM_INLET_ENTITY.get(), pos, state, HbmFluids.WATER);
    }

    @Override
    public void serverTick() {
        if (this.level == null || this.level.isClientSide || !RBMKDials.getReasimBoilers(this.level)) return;

        for (Direction direction : HORIZONTALS) {
            if (!(this.level.getBlockEntity(this.worldPosition.relative(direction)) instanceof RbmkColumnEntity column)) continue;
            int provided = Math.min(RbmkColumnEntity.MAX_WATER - column.reasimWater, this.tank.getFill());
            if (provided <= 0) continue;
            column.reasimWater += provided;
            this.tank.setFill(this.tank.getFill() - provided);
            column.setChanged();
            this.setChanged();
        }
    }

    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[] { this.tank }; }
}
