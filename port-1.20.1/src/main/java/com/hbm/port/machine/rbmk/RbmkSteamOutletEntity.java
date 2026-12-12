package com.hbm.port.machine.rbmk;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardSender;
import com.hbm.port.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityRBMKOutlet}: with the ReaSim boiler dial enabled, pulls up to 16,000 mB
 * of ReaSim steam from each of the four horizontal RBMK columns into its 32,000 mB tank.
 */
public class RbmkSteamOutletEntity extends RbmkSteamPortEntity implements IFluidStandardSender {
    private static final Direction[] HORIZONTALS = { Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST };

    public RbmkSteamOutletEntity(BlockPos pos, BlockState state) {
        super(RbmkAuxRegistration.RBMK_STEAM_OUTLET_ENTITY.get(), pos, state, HbmFluids.SUPERHOTSTEAM);
    }

    @Override
    public void serverTick() {
        if (this.level == null || this.level.isClientSide || !RBMKDials.getReasimBoilers(this.level)) return;

        for (Direction direction : HORIZONTALS) {
            if (!(this.level.getBlockEntity(this.worldPosition.relative(direction)) instanceof RbmkColumnEntity column)) continue;
            int provided = Math.min(this.tank.getMaxFill() - this.tank.getFill(), column.reasimSteam);
            if (provided <= 0) continue;
            column.reasimSteam -= provided;
            this.tank.setFill(this.tank.getFill() + provided);
            column.setChanged();
            this.setChanged();
        }
    }

    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[] { this.tank }; }
}
