package com.hbm.port.block.utility;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.persist.IPersistentNBT;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.machine.battery.BatteryEntity;
import com.hbm.port.machine.oil.OilRegistration;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

final class DerrickEntity extends UtilityEntity implements IEnergyReceiver, IFluidStandardTransceiver, IFluidCopiable, IPersistentNBT {
    final HbmFluidTank oil = new HbmFluidTank(HbmFluids.OIL, 64000);
    final HbmFluidTank gas = new HbmFluidTank(HbmFluids.GAS, 64000);
    private final HbmFluidTank[] tanks = {oil, gas};
    private long power;
    int indicator;

    DerrickEntity(BlockPos pos, BlockState state) { super(pos, state); }

    private int tier(UpgradeType type) {
        int value = 0;
        for (int i = 5; i <= 7; i++) {
            if (getItem(i).getItem() instanceof MachineUpgradeItem upgrade && upgrade.type() == type) value += upgrade.tier();
        }
        return Math.min(3, value);
    }

    @Override void tick() {
        boolean changed = FluidContainerSlots.fillFrom(oil, items, 1, 2);
        changed |= FluidContainerSlots.fillFrom(gas, items, 3, 4);
        long before = power;
        int burn = Math.min(gas.getFill(), tier(UpgradeType.AFTERBURN) * 10);
        if (burn > 0) {
            gas.setFill(gas.getFill() - burn);
            setPower(power + burn * 5);
            changed = true;
        }
        power = BatteryEntity.chargeTEFromItems(items, 0, power, getMaxPower());
        int speed = tier(UpgradeType.SPEED), efficiency = tier(UpgradeType.POWER), multiplier = 1 + tier(UpgradeType.OVERDRIVE);
        int cost = (100 + 25 * speed - 25 * efficiency) * multiplier;
        int delay = Math.max(1, (50 - 50 / 4 * speed + 5 * efficiency) / multiplier);
        if (power >= cost && oil.getFill() < oil.getMaxFill() && gas.getFill() < gas.getMaxFill()) {
            power -= cost;
            if (level.getGameTime() % delay == 0) drill();
            changed = true;
        } else indicator = 2;
        if (changed || before != power) setChanged();
    }

    void drill() {
        indicator = 0;
        int floor = level.getMinBuildHeight() + 5;
        for (BlockPos p = worldPosition.below(); p.getY() >= floor; p = p.below()) {
            BlockState state = level.getBlockState(p);
            if (state.is(OilRegistration.OIL_PIPE.get())) {
                if (p.getY() == floor) indicator = 1;
                continue;
            }
            if (suck(p, 0, new HashSet<>())) return;
            if (state.getBlock().getExplosionResistance() < 1000) level.setBlockAndUpdate(p, OilRegistration.OIL_PIPE.get().defaultBlockState());
            else indicator = 2;
            return;
        }
    }

    private boolean suck(BlockPos pos, int depth, Set<BlockPos> visited) {
        if (depth > 64 || !visited.add(pos)) return false;
        BlockState state = level.getBlockState(pos);
        if (state.is(OilRegistration.ORE_OIL.get())) {
            level.playSound(null, worldPosition, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 2, 0.5F);
            oil.setFill(oil.getFill() + 500);
            gas.setFill(gas.getFill() + 100 + level.random.nextInt(401));
            if (level.random.nextDouble() < 0.05D) level.setBlockAndUpdate(pos, OilRegistration.ORE_OIL_EMPTY.get().defaultBlockState());
            return true;
        }
        if (state.is(OilRegistration.ORE_OIL_EMPTY.get())) {
            for (Direction d : Direction.allShuffled(level.random)) if (suck(pos.relative(d), depth + 1, visited)) return true;
        }
        return false;
    }

    @Override public long getPower() { return power; }
    @Override public void setPower(long value) { power = Math.max(0, Math.min(value, getMaxPower())); setChanged(); }
    @Override public long getMaxPower() { return 100000; }
    @Override public boolean isLoaded() { return level != null && !isRemoved(); }
    @Override public HbmFluidTank[] getAllTanks() { return tanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return HbmFluidTank.EMPTY_ARRAY; }
    /// PERSISTENT ITEM NBT ///

    /**
     * {@code TileEntityOilDrillBase.writeNBT} for the oil well: power and the t0 (oil) / t1 (gas) tanks flat at the tag root, only when non-empty.
     */
    @Override public void writePersistentNBT(CompoundTag nbt) {
        boolean empty = this.power == 0 && this.oil.getFill() == 0 && this.gas.getFill() == 0;
        if (!empty) {
            nbt.putLong("power", this.power);
            this.oil.writeToNBT(nbt, "t0");
            this.gas.writeToNBT(nbt, "t1");
        }
    }

    @Override public void readPersistentNBT(CompoundTag nbt) {
        this.power = nbt.getLong("power");
        this.oil.readFromNBT(nbt, "t0");
        this.gas.readFromNBT(nbt, "t1");
        if (this.level != null) this.setChanged();
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("power", power);
        oil.writeToNBT(tag, "t0");
        gas.writeToNBT(tag, "t1");
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        power = tag.getLong("power");
        oil.readFromNBT(tag, "t0");
        gas.readFromNBT(tag, "t1");
    }
}
