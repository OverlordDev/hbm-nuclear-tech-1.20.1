package com.hbm.port.block.soyuz;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerRegistry;
import com.hbm.port.machine.satellite.SatChip;
import com.hbm.port.machine.satellite.SatelliteRegistry;
import com.hbm.port.machine.satellite.SatelliteType;
import com.hbm.port.missile.Designator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

class PadEntity extends SoyuzInventory implements IEnergyReceiver, IFluidStandardReceiver, IFluidCopiable{
    final float[] positions, previous, target, speed;
    final HbmFluidTank[] tanks;
    long power;
    boolean cargoMode, starting;
    int countdown;
    Integer targetX, targetZ;

    PadEntity(BlockPos pos, BlockState state, int axes) {
        super(pos, state);
        if (layout == Layout.LEGACY) countdown = 600;
        positions = new float[axes];
        previous = new float[axes];
        target = new float[axes];
        speed = new float[axes];
        boolean lambda = layout == Layout.LAMBDA;
        HbmFluid fuel = lambda ? HbmFluids.GASOLINE_LEADED : layout == Layout.LEGACY ? HbmFluids.KEROSENE : HbmFluids.KEROSENE_REFORM;
        int capacity = lambda ? 64_000 : 128_000;
        tanks = new HbmFluidTank[]{new HbmFluidTank(fuel, capacity), new HbmFluidTank(lambda ? HbmFluids.PEROXIDE : HbmFluids.OXYGEN, capacity)};
    }

    @Override public long getMaxPower() { return 1_000_000; }
    @Override public long getPower() { return power; }
    @Override public void setPower(long value) { power = value; setChanged(); }
    @Override public boolean isLoaded() { return level != null && !isRemoved(); }
    @Override public boolean canConnect(Direction side) { return true; }
    @Override public boolean canConnect(HbmFluid type, Direction side) { return true; }
    @Override public HbmFluidTank[] getAllTanks() { return tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return tanks; }

    @Override public int[] getSlotsForFace(Direction side) {
        if (layout == Layout.LAMBDA) return new int[]{0, 1};
        if (layout == Layout.LEGACY) return new int[0];
        return new int[]{0,2,3,9,10,11,12,13,14,15,16,17,18,19,20,21,22,23,24,25,26};
    }

    static boolean is(ItemStack stack, String name) {
        return !stack.isEmpty() && stack.is(ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", name)));
    }

    static boolean needsOrbiter(ItemStack stack) {
        return is(stack, "sat_gerald") || SatelliteRegistry.typeOf(stack) == SatelliteType.MINER_LUNAR;
    }

    static int skin(ItemStack stack) {
        for (int i = 0; i < SoyuzRegistration.ROCKETS.size(); i++) if (stack.is(SoyuzRegistration.ROCKETS.get(i).get())) return i;
        return -1;
    }

    boolean hasRocketLoaded() {
        return layout == Layout.LAMBDA ? is(getItem(0), "missile_lambda") : skin(getItem(0)) >= 0;
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction side) { return canPlaceItem(slot, stack); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (layout == Layout.LEGACY) return true;
        boolean lambda = layout == Layout.LAMBDA;
        if (slot == 0) return lambda ? is(stack, "missile_lambda") : skin(stack) >= 0;
        if (slot == 1) return lambda ? stack.getItem() instanceof SatChip && !needsOrbiter(stack) : stack.getItem() instanceof Designator;
        if (!lambda && slot == 2) return !cargoMode && stack.getItem() instanceof SatChip;
        if (!lambda && slot == 3) return !cargoMode && is(stack, "missile_soyuz_lander");
        int battery = lambda ? 6 : 8;
        if (slot == battery) return stack.getItem() instanceof IBatteryItem;
        if (slot > battery) return cargoMode && skin(stack) < 0 && !(stack.getItem() instanceof Designator);
        return slot % 2 == 0 && FluidContainerRegistry.getFluid(stack) == tanks[(slot - battery + 4) / 2].getTankType();
    }

    private void loadTank(int in, int out, HbmFluidTank tank) {
        ItemStack input = items.get(in);
        if (input.isEmpty()) return;
        int amount = FluidContainerRegistry.getAmount(input);
        if (amount <= 0 || FluidContainerRegistry.getFluid(input) != tank.getTankType() || tank.getFill() + amount > tank.getMaxFill()) return;
        ItemStack empty = FluidContainerRegistry.getEmptyContainer(input);
        if (empty == null || empty.isEmpty()) return;
        ItemStack output = items.get(out);
        if (!output.isEmpty() && (!ItemStack.isSameItemSameTags(output, empty) || output.getCount() >= output.getMaxStackSize())) return;
        tank.setFill(tank.getFill() + amount);
        input.shrink(1);
        if (output.isEmpty()) items.set(out, empty.copy());
        else output.grow(1);
        setChanged();
    }

    @Override void tick() {
        int slot = layout == Layout.LAMBDA ? 6 : 8;
        ItemStack cell = getItem(slot);
        if (cell.getItem() instanceof IBatteryItem battery) {
            long amount = Math.min(getMaxPower() - power, Math.min(battery.getCharge(cell), battery.getDischargeRate(cell)));
            if (amount > 0) {
                battery.dischargeBattery(cell, amount);
                setPower(power + amount);
            }
        }
        loadTank(slot - 4, slot - 3, tanks[0]);
        loadTank(slot - 2, slot - 1, tanks[1]);
        boolean sync = !finishedAllMoving() || starting || power >= 10_000;
        update();
        if (sync) {
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    // The deprecated machine resets the timer whenever a prerequisite disappears.
    void update() {
        if (!starting || !canLaunch()) {
            countdown = 600;
            starting = false;
        } else if (countdown > 0) {
            if (--countdown > 0 && countdown % 100 == 0) sound("alarm.hatch");
        } else {
            starting = false;
            sound("entity.soyuztakeoff");
            liftOff();
        }
    }

    void sound(String name) {
        var event = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("hbm_soyuz", name));
        level.playSound(null, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), event, SoundSource.BLOCKS, 100F, 1.1F);
    }

    boolean finishedMoving(int i) { return positions[i] == target[i]; }
    boolean wasMoving(int i) { return positions[i] != previous[i]; }
    boolean finishedAllMoving() {
        for (int i = 0; i < positions.length; i++) if (!finishedMoving(i)) return false;
        return true;
    }

    void move(boolean advance) {
        for (int i = 0; i < positions.length; i++) {
            previous[i] = positions[i];
            if (!advance) continue;
            float delta = target[i] - positions[i];
            if (Math.abs(delta) <= speed[i]) positions[i] = target[i];
            else positions[i] += Math.copySign(speed[i], delta);
            if (finishedMoving(i) && wasMoving(i) && (layout == Layout.SOYUZ ? i < 5 : i == 3 && positions[i] == 90)) {
                Direction dir = getBlockState().getValue(SoyuzBlock.FACING);
                boolean lambda = layout == Layout.LAMBDA;
                BlockPos p = lambda ? worldPosition.above(12) : worldPosition.relative(dir, -4).relative(dir.getCounterClockWise(), 2).above(25);
                var stop = ForgeRegistries.SOUND_EVENTS.getValue(new ResourceLocation("hbm_soyuz", "door.sliding_seal_stop"));
                level.playSound(null, p.getX()+0.5, p.getY(), p.getZ()+0.5, stop, SoundSource.BLOCKS, lambda ? 25F : 35F, 0.75F);
            }
        }
    }

    private boolean confirmTarget() {
        ItemStack stack = getItem(1);
        if (stack.getItem() instanceof Designator d && d.isReady(stack)) {
            targetX = d.targetX(stack);
            targetZ = d.targetZ(stack);
            return true;
        }
        return layout == Layout.SOYUZ && targetX != null && targetZ != null;
    }

    int fuelRequired() {
        if (layout == Layout.LAMBDA) return 24_000;
        if (layout == Layout.SOYUZ) return 100_000;
        if (!cargoMode) return 128_000;
        double distance = confirmTarget() ? Math.hypot(worldPosition.getX() - targetX, worldPosition.getZ() - targetZ) : 0;
        return (int) Math.min(5_000 + distance, 128_000);
    }

    boolean hasAllFuel() {
        int cost = fuelRequired();
        return tanks[0].getFill() >= cost && tanks[1].getFill() >= cost;
    }

    boolean canLaunch() {
        if (!hasRocketLoaded()) return false;
        if (layout == Layout.LEGACY) {
            // Original canLaunch checks hasRocket twice and never calls hasOxy.
            if (power < 750_000 || tanks[0].getFill() < fuelRequired()) return false;
        } else if (power < 10_000 || !hasAllFuel()) return false;
        if (layout == Layout.LAMBDA) return canPlaceItem(1, getItem(1));
        if (cargoMode) return confirmTarget() && (layout == Layout.LEGACY || items.subList(9, 27).stream().anyMatch(s -> !s.isEmpty()));
        return !getItem(2).isEmpty() && (!needsOrbiter(getItem(2)) || is(getItem(3), "missile_soyuz_lander"));
    }

    void launch() {
        if (!canLaunch()) return;
        if (this instanceof SoyuzPadEntity pad) {
            if (pad.soyuzStatus != SoyuzPadEntity.SoyuzStatus.READY) return;
            pad.soyuzStatus = SoyuzPadEntity.SoyuzStatus.LAUNCHING;
            countdown = 600;
        } else if (this instanceof LambdaPadEntity lambda) {
            if (!lambda.erected) return;
            countdown = 200;
        }
        else starting = true;
        setChanged();
    }

    void liftOff() {
        boolean lambda = layout == Layout.LAMBDA;
        Direction dir = getBlockState().getValue(SoyuzBlock.FACING);
        BlockPos p = switch (layout) {
            case LAMBDA -> worldPosition.above(2);
            case SOYUZ -> worldPosition.relative(dir, -4).relative(dir.getCounterClockWise(), -4).above(4);
            default -> worldPosition.above();
        };
        Flight flight = new Flight((lambda ? SoyuzRegistration.LAMBDA_FLIGHT : SoyuzRegistration.SOYUZ_FLIGHT).get(), level);
        flight.setPos(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
        flight.skin(lambda ? 0 : skin(getItem(0)));
        flight.cargo = cargoMode;
        int cost = fuelRequired();
        for (HbmFluidTank tank : tanks) tank.setFill(tank.getFill() - cost);
        if (layout == Layout.LEGACY) power -= 750_000;
        if (cargoMode) {
            for (int i = 0; i < 18; i++) flight.payload.set(i, removeItemNoUpdate(i + 9));
            flight.targetX = targetX;
            flight.targetZ = targetZ;
            targetX = targetZ = null;
        } else {
            if (!lambda && needsOrbiter(getItem(2))) removeItemNoUpdate(3);
            flight.payload.set(0, removeItemNoUpdate(lambda ? 1 : 2));
        }
        removeItemNoUpdate(0);
        level.addFreshEntity(flight);
        if (this instanceof LambdaPadEntity pad) pad.erected = false;
        setChanged();
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("power", power);
        tag.putBoolean("cargoMode", cargoMode);
        if (layout != Layout.LEGACY) tag.putInt("countdown", countdown);
        tanks[0].writeToNBT(tag, "tank0");
        tanks[1].writeToNBT(tag, "tank1");
        for (int i = 0; i < positions.length; i++) {
            tag.putFloat("p" + i, positions[i]);
            tag.putFloat("s" + i, speed[i]);
            tag.putFloat("t" + i, target[i]);
        }
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        if (!tag.contains("power")) return;
        power = tag.getLong("power");
        cargoMode = tag.getBoolean("cargoMode");
        countdown = tag.contains("countdown") ? tag.getInt("countdown") : 600;
        starting = tag.getBoolean("starting");
        tanks[0].readFromNBT(tag, "tank0");
        tanks[1].readFromNBT(tag, "tank1");
        for (int i = 0; i < positions.length; i++) {
            previous[i] = positions[i];
            positions[i] = tag.getFloat("p" + i);
            speed[i] = tag.getFloat("s" + i);
            target[i] = tag.getFloat("t" + i);
        }
    }
}
