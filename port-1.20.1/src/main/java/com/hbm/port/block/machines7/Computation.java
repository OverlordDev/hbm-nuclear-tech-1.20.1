package com.hbm.port.block.machines7;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.battery.BatteryEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;

record Computation(String name, int duration, long power, List<Media> inputs, int count, Media output,
        Media broken, int chance, int amount, HbmFluid coolant, int volume, HbmFluid exhaust, int waste) {
    static final List<Computation> RECIPES = new ArrayList<>();
    static {
        triplet("flightcalc", Media.DRIVE_FLASH_EMPTY, Media.DRIVE_FLASH_FLIGHTSIM, 18000, 3000, 1200, 95, 50, 25);
        triplet("particlecalc", Media.DRIVE_FLASH_EMPTY, Media.DRIVE_FLASH_PARTICLESIM, 18000, 3000, 1200, 95, 50, 25);
        triplet("processflight", Media.DRIVE_DISK_FLIGHTDATA, Media.DRIVE_DISK_FLIGHTDATA_PROCESSED, 36000, 18000, 2400, 99, 95, 90);
        triplet("processorbit", Media.DRIVE_DISK_ORBITDATA, Media.DRIVE_DISK_ORBITDATA_PROCESSED, 72000, 36000, 6000, 75, 65, 50);
        copy("copyflightcalc", Media.DRIVE_FLASH_FLIGHTSIM, Media.DRIVE_FLASH_EMPTY, 95);
        copy("copyparticlecalc", Media.DRIVE_FLASH_PARTICLESIM, Media.DRIVE_FLASH_EMPTY, 95);
        copy("copyfligthdata", Media.DRIVE_DISK_FLIGHTDATA_PROCESSED, Media.DRIVE_DISK_EMPTY, 75);
        RECIPES.add(new Computation("com.klaus", 72000, 5000000, List.of(Media.DRIVE_DISK_EMPTY, Media.DRIVE_DISK_EMPTY,
                Media.DRIVE_DISK_EMPTY), 64, Media.DRIVE_KLAUS, null, 100, 1, HbmFluids.WATER, 1000000, HbmFluids.SLOP, 1000));
    }
    private static void triplet(String name, Media input, Media output, int a, int b, int c, int x, int y, int z) {
        Media broken = input == Media.DRIVE_FLASH_EMPTY ? Media.DRIVE_FLASH_BROKEN : Media.DRIVE_DISK_BROKEN;
        RECIPES.add(new Computation("com." + name + "_water", a, 10000, List.of(input), 1, output, broken, x, 1,
                HbmFluids.WATER, 16000, HbmFluids.SPENTSTEAM, 16000));
        RECIPES.add(new Computation("com." + name + "_pfm", b, 10000, List.of(input), 1, output, broken, y, 1,
                HbmFluids.PERFLUOROMETHYL_COLD, 16000, HbmFluids.PERFLUOROMETHYL, 16000));
        RECIPES.add(new Computation("com." + name + "_helium", c, 10000, List.of(input), 1, output, broken, z, 1,
                HbmFluids.HELIUM4, 16000, HbmFluids.NONE, 0));
    }
    private static void copy(String name, Media full, Media empty, int chance) {
        RECIPES.add(new Computation("com." + name, 18000, 10000, List.of(full, empty), 1, full,
                empty == Media.DRIVE_FLASH_EMPTY ? Media.DRIVE_FLASH_BROKEN : Media.DRIVE_DISK_BROKEN,
                chance, 2, HbmFluids.NONE, 0, HbmFluids.NONE, 0));
    }
    boolean accepts(int slot, ItemStack s) {
        return slot >= 2 && slot - 2 < inputs.size() && s.is(inputs.get(slot - 2).item.get());
    }
    private boolean ready(MachineEntity m) {
        if (m.power < power || m.tanks[0].getFill() < volume || m.tanks[1].getFill() + waste > m.tanks[1].getMaxFill()) return false;
        for (int i = 0; i < inputs.size(); i++) {
            ItemStack s = m.getItem(i + 2);
            if (!accepts(i + 2, s) || s.getCount() < count) return false;
        }
        ItemStack out = m.getItem(5);
        return out.isEmpty() || broken == null && out.is(output.item.get()) && out.getCount() + amount <= out.getMaxStackSize();
    }
    private static void conform(HbmFluidTank tank, HbmFluid type, int fill) {
        tank.setTankType(type);
        if (fill > 0) tank.changeTankSize(Math.max(tank.getFill(), Math.max(fill * 2, 4000)));
    }
    static void run(MachineEntity m, RandomSource random) {
        Computation r = m.recipe;
        if (m.maxPower <= 0) m.maxPower = 1000000;
        long max = Math.max(Math.max(m.power, 100000), r == null ? m.maxPower : r.power * 100);
        if (m.maxPower != max) { m.maxPower = max; m.setChanged(); }
        long charge = BatteryEntity.chargeTEFromItems(m.slots, 0, m.power, max);
        if (charge != m.power) m.setPower(charge);
        if (r != null) {
            conform(m.tanks[0], r.coolant, r.volume);
            conform(m.tanks[1], r.exhaust, r.waste);
        }
        if (r == null || !r.ready(m)) {
            if (m.progress != 0 || m.processing) { m.progress = 0; m.processing = false; m.setChanged(); }
            return;
        }
        m.processing = true;
        m.power -= r.power;
        m.progress += 1D / r.duration;
        if (m.progress >= 1) {
            for (int i = 0; i < r.inputs.size(); i++) m.getItem(i + 2).shrink(r.count);
            m.tanks[0].setFill(m.tanks[0].getFill() - r.volume);
            m.tanks[1].setFill(m.tanks[1].getFill() + r.waste);
            Media result = r.broken == null || random.nextInt(100) < r.chance ? r.output : r.broken;
            m.slots.set(5, result.stack(m.getItem(5).getCount() + r.amount));
            m.progress = r.ready(m) ? m.progress - 1 : 0;
        }
        m.setChanged();
    }
}
