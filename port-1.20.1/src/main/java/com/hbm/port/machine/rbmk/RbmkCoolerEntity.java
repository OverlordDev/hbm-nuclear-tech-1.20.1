package com.hbm.port.machine.rbmk;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.HbmFluidTank;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.rbmk.TileEntityRBMKCooler}: two 4,000 mB
 * perfluoromethyl tanks. Every operation consumes 50 mB of cold coolant and produces 50 mB of
 * warm coolant; in exchange every RBMK column in the cached 5 x 5 area at the cooler's Y level
 * loses 200 TU, clamped at the original 20 TU floor. The cache is rebuilt every 60 ticks.
 */
public class RbmkCoolerEntity extends RbmkColumnEntity implements IFluidStandardTransceiver {
    public static final int TANK_CAPACITY = 4_000;
    public static final int OPERATION_AMOUNT = 50;
    public static final double HEAT_REMOVED = 200D;

    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.PERFLUOROMETHYL_COLD, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.PERFLUOROMETHYL, TANK_CAPACITY)
    };
    public int timer;
    protected final RbmkColumnEntity[] neighborCache = new RbmkColumnEntity[25];

    public RbmkCoolerEntity(BlockPos pos, BlockState state) {
        super(RbmkAuxRegistration.RBMK_COOLER_ENTITY.get(), pos, state);
    }

    @Override
    public void tickColumn() {
        if (this.level instanceof ServerLevel server) this.cool(server);
        super.tickColumn();
    }

    protected void cool(ServerLevel level) {
        if (this.timer <= 0) {
            this.timer = 60;
            for (int i = 0; i < 25; i++) {
                int x = this.worldPosition.getX() - 2 + i / 5;
                int z = this.worldPosition.getZ() - 2 + i % 5;
                BlockPos pos = new BlockPos(x, this.worldPosition.getY(), z);
                this.neighborCache[i] = level.getBlockEntity(pos) instanceof RbmkColumnEntity column ? column : null;
            }
        } else {
            this.timer--;
        }

        if (this.tanks[0].getFill() >= OPERATION_AMOUNT
                && this.tanks[1].getMaxFill() - this.tanks[1].getFill() >= OPERATION_AMOUNT) {
            this.tanks[0].setFill(this.tanks[0].getFill() - OPERATION_AMOUNT);
            this.tanks[1].setFill(this.tanks[1].getFill() + OPERATION_AMOUNT);

            for (RbmkColumnEntity neighbor : this.neighborCache) {
                if (neighbor == null) continue;
                neighbor.heat -= HEAT_REMOVED;
                if (neighbor.heat < MIN_HEAT) neighbor.heat = MIN_HEAT;
            }
            this.setChanged();
        }
    }

    @Override public RbmkColumnType getConsoleType() { return RbmkColumnType.COOLER; }
    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[] { this.tanks[0] }; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[] { this.tanks[1] }; }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        this.tanks[0].writeToNBT(tag, "t0");
        this.tanks[1].writeToNBT(tag, "t1");
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.tanks[0].readFromNBT(tag, "t0");
        this.tanks[1].readFromNBT(tag, "t1");
    }
}
