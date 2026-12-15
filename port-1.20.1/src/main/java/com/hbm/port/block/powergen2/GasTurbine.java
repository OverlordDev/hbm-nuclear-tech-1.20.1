package com.hbm.port.block.powergen2;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_NoID;
import com.hbm.port.api.fluid.trait.FT_Combustible;
import com.hbm.port.api.fluid.trait.FluidTrait.FluidReleaseType;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.battery.BatteryEntity;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.pollution.TileEntityMachinePolluting;
import com.hbm.port.sound.HbmSounds;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.level.block.state.BlockState;

final class GasTurbine extends TileEntityMachinePolluting implements MachineMenu.Owner, IEnergyProvider, IFluidCopiable {
    static final long MAX_POWER = 1_000_000;
    // Fluids.registerCalculatedFuel after Fluids.round, absent from the port's gas traits.
    private static final Map<HbmFluid, Integer> ENERGY = Map.of(HbmFluids.GAS, 75000, HbmFluids.GAS_COKER, 93700,
            HbmFluids.PETROLEUM, 2470000, HbmFluids.REFORMGAS, 15700000, HbmFluids.BIOGAS, 78100,
            HbmFluids.SYNGAS, 2060000, HbmFluids.OXYHYDROGEN, 15000);
    final HbmFluidTank[] tanks = {new HbmFluidTank(HbmFluids.GAS, 100000), new HbmFluidTank(HbmFluids.LUBRICANT, 16000),
            new HbmFluidTank(HbmFluids.WATER, 16000), new HbmFluidTank(HbmFluids.HOTSTEAM, 160000)};
    final SimpleContainer items = new SimpleContainer(2);
    long power;
    int state, counter, rpm, temp, slider, throttle, output, lastRpm, lastTemp;
    boolean auto;
    private int syncedRpm, syncedState;
    static java.util.function.Consumer<GasTurbine> clientSound;
    boolean playing;
    double fraction, waterToBoil;

    GasTurbine(BlockPos pos, BlockState state) {
        super(Powergen2Registration.GAS.get(), pos, state, 150);
        items.addListener(inv -> setChanged());
    }

    static long energy(HbmFluid fluid) {
        FT_Combustible trait = fluid.getTrait(FT_Combustible.class);
        if (trait != null && trait.getGrade() == FT_Combustible.FuelGrade.GAS) return trait.getCombustionEnergy();
        return ENERGY.getOrDefault(fluid, 0);
    }

    static double rate(HbmFluid fluid) {
        if (fluid == HbmFluids.GAS) return 50;
        if (fluid == HbmFluids.SYNGAS) return 10;
        return fluid == HbmFluids.OXYHYDROGEN ? 100 : 5;
    }

    void tick(long time) {
        waterToBoil = 0;
        throttle = slider * 100 / 60;
        if (items.getItem(1).getItem() instanceof ItemFluidIdentifier) {
            HbmFluid fluid = ItemFluidIdentifier.getPrimary(items.getItem(1));
            if (energy(fluid) > 0) tanks[0].setTankType(fluid);
        }
        int fuel = tanks[0].getFill();
        if (auto) {
            int target = 60 - (int) (60 * power / MAX_POWER);
            if (fuel * 10 <= tanks[0].getMaxFill()) target = (int) (fuel * 0.0001 * target);
            slider += Integer.compare(target, slider);
        }
        int phase = state;
        if (fuel == 0 || tanks[1].getFill() == 0 || energy(tanks[0].getTankType()) == 0) state = 0;
        // The original checks readiness inside the selected phase, completing that tick.
        if (phase == -1) startup();
        else if (phase == 1) run(time);
        else shutdown();
        if (!items.getItem(0).isEmpty()) power = BatteryEntity.chargeItemsFromTE(contents(), 0, power, MAX_POWER);
        power = Math.min(MAX_POWER, power);
        if (syncedRpm != rpm || syncedState != state) {
            syncedRpm = rpm;
            syncedState = state;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
        setChanged();
    }

    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("rpm", rpm);
        tag.putInt("state", state);
        return tag;
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public void handleUpdateTag(CompoundTag tag) {
        rpm = tag.getInt("rpm");
        state = tag.getInt("state");
    }
    @Override public void onDataPacket(net.minecraft.network.Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) handleUpdateTag(packet.getTag());
    }

    private void sound(String key) {
        HbmSounds.play(level, worldPosition.getX(), worldPosition.getY() + 2, worldPosition.getZ(), key, 1, 1);
    }

    private void startup() {
        counter++;
        if (counter <= 20) rpm = 5 * counter;
        else if (counter <= 40) rpm = 100 - 5 * (counter - 20);
        else if (counter == 50) sound("block.turbinegasStartup");
        else if (counter > 50) {
            rpm = 10 * (counter - 50) / 530;
            temp = 300 * (counter - 50) / 530;
        }
        if (counter == 580) {
            counter = 225;
            state = 1;
        }
    }

    private void shutdown() {
        auto = false;
        output = 0;
        if (slider > 0) slider--;
        if (rpm <= 10 && counter > 0) {
            if (counter == 225) {
                sound("block.turbinegasShutdown");
                lastRpm = rpm;
                lastTemp = temp;
            }
            counter--;
            rpm = lastRpm * counter / 225;
            temp = lastTemp * counter / 225;
        } else if (rpm >= 11) {
            counter = rpm == 11 ? 225 : 42069;
            rpm--;
        }
    }

    private void run(long time) {
        HbmFluid fluid = tanks[0].getTankType();
        long combustion = energy(fluid);
        int target = (int) (throttle * 0.9) + 10;
        if (target > rpm && time % 5 == 0) rpm++;
        else if (target < rpm && time % 2 == 0) rpm--;
        int max = (int) Math.floor(800 - Math.pow(Math.E, -combustion / 100000D) * 300);
        if (time % 2 == 0) temp += Integer.compare(throttle * 5 * (max - 300) / 500, temp - 300);
        double rate = rate(fluid);
        double consumption = rate * 0.05 + rate * throttle / 100;
        if (time % 5 == 0) pollute(fluid, FluidReleaseType.BURN, (float) consumption * 0.5F);
        fraction += consumption;
        tanks[0].setFill(tanks[0].getFill() - (int) fraction);
        fraction -= (int) fraction;
        if (time % 10 == 0) tanks[1].setFill(tanks[1].getFill() - 1);
        long perMb = combustion / 1000;
        double desired = rate * perMb * (rpm - 10) / 90;
        if (output < desired) output = (int) Math.min(desired, output + Math.random() * 0.005 * rate * perMb);
        else if (output > desired) output = (int) Math.max(desired, output - Math.random() * 0.011 * rate * perMb);
        power += output;
        waterToBoil = rate * perMb * (temp - 300) / 220000;
        int cycles = Math.min((int) Math.floor(waterToBoil), Math.min(tanks[2].getFill(), (160000 - tanks[3].getFill()) / 10));
        tanks[2].setFill(tanks[2].getFill() - cycles);
        tanks[3].setFill(tanks[3].getFill() + cycles * 10);
    }

    @Override public SimpleContainer items() { return items; }
    @Override public boolean isLoaded() { return level != null && !isRemoved(); }
    @Override public boolean canConnect(Direction side) { return side != Direction.DOWN; }
    @Override public boolean canConnect(HbmFluid fluid, Direction side) { return canConnect(side); }
    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public long getPower() { return power; }
    @Override public void setPower(long power) { this.power = power; setChanged(); }
    @Override public HbmFluidTank[] getAllTanks() { return tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{tanks[0], tanks[1], tanks[2]}; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{tanks[3], smoke, smoke_leaded, smoke_poison}; }

    /** Original defaults over the own tanks (the port class is no {@code IFluidUser}). */
    @Override public int[] getFluidIDToCopy() {
        java.util.List<Integer> types = new java.util.ArrayList<>();
        for (HbmFluidTank tank : tanks) {
            if (!tank.getTankType().hasTrait(FT_NoID.class)) types.add(tank.getTankType().getId());
        }
        return types.stream().mapToInt(Integer::intValue).toArray();
    }

    @Override public HbmFluidTank getTankToPaste() { return tanks[0]; }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        saveSlots(tag);
        tag.putLong("power", power);
        tag.putBoolean("automode", auto);
        tag.putInt("state", state == 1 ? 1 : 0);
        tag.putInt("rpm", state == 1 ? rpm : 0);
        tag.putInt("temperature", state == 1 ? temp : 20);
        tag.putInt("slidPos", state == 1 ? slider : 0);
        tag.putInt("instPwr", state == 1 ? output : 0);
        tag.putInt("counter", state == 1 ? 225 : 0);
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        loadSlots(tag);
        power = tag.getLong("power");
        auto = tag.getBoolean("automode");
        state = tag.getInt("state");
        rpm = tag.getInt("rpm");
        temp = tag.getInt("temperature");
        slider = tag.getInt("slidPos");
        output = tag.getInt("instPwr");
        counter = tag.getInt("counter");
    }
}
