package com.hbm.port.machine.diesel;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.fluid.trait.FT_Combustible;
import com.hbm.port.api.fluid.trait.FT_Combustible.FuelGrade;
import com.hbm.port.api.fluid.trait.FluidTrait.FluidReleaseType;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerRegistry;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.pollution.PollutionSources;
import com.hbm.port.pollution.TileEntityMachinePolluting;
import com.hbm.port.sound.LoopAudio;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineDiesel}.
 *
 * <p>Values are the original ones: a 16,000 mB DIESEL tank, a 50,000 HE buffer ({@code maxPower}),
 * four slots (0 fuel container in, 1 emptied container out, 2 battery, 3 fluid identifier), the
 * original fuel efficiency table (MEDIUM 0.5, HIGH 0.75, AERO 0.1) and the original
 * {@code getHEFromFuel}: {@code combustionEnergy / 1,000 * efficiency}, with LOW-grade fuels
 * rejected. DIESEL carries {@code FT_Combustible(HIGH, 500,000)}, so 1 mB produces exactly
 * 500,000 / 1,000 * 0.75 = 375 HE. One mB is consumed each tick while the machine is switched on,
 * has fuel, has an accepted fuel type and receives no redstone signal.</p>
 *
 * <p>NBT keeps the original {@code isOn}, {@code powerTime}, {@code powerCap} and {@code fuel}
 * (plus the tank's {@code _max}/{@code _type}/{@code _p} keys). The port has no
 * {@code IBatteryItem} API, so the battery slot is inert and the original
 * {@code Library.chargeItemsFromTE} call is omitted. The original
 * {@code pollute(type, BURN, 5F)} call is ported: every 5th world tick the consumed diesel fills
 * the three 100 mB smoke tanks through the {@link TileEntityMachinePolluting} base, and overflow
 * enters the world grid. {@link #getSendingTanks()} returns the three smoke tanks exactly like
 * the original, so a ducted smokestack consumes the buffered smoke (pollution2 slice).</p>
 *
 * <p>The original registers one generic port group with {@code TilePortShapes.around(x, y, z)};
 * the port's nodespace discovers block entities through their six neighbours, so
 * {@link #getPorts()} exposes the same six faces and {@link #canConnect(HbmFluid, Direction)}
 * accepts the current tank type on every side.</p>
 */
public class DieselEntity extends TileEntityMachinePolluting implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IEnergyProvider, IFluidCopiable{
    /** The model reaches outside the core cell. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    /** {@code TileEntityMachineDiesel.maxPower}. */
    public static long maxPower = 50_000L;
    /** {@code TileEntityMachineDiesel.fuelCap}. */
    public static int fuelCap = 16_000;
    /** {@code int maxBurn}: the original consumes one mB per generating tick. */
    public static final int FUEL_PER_TICK = 1;
    /** {@code super(4, 100)}: four machine slots. */
    public static final int INVENTORY_SIZE = 4;

    public static final int SLOT_FUEL_IN = 0;
    public static final int SLOT_FUEL_OUT = 1;
    public static final int SLOT_BATTERY = 2;
    public static final int SLOT_FLUID_ID = 3;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_FILL_LOW = 2;
    public static final int DATA_FILL_HIGH = 3;
    public static final int DATA_IS_ON = 4;
    public static final int DATA_WAS_ON = 5;
    public static final int DATA_TANK_TYPE = 6;
    public static final int DATA_ACCEPTABLE_FUEL = 7;
    public static final int DATA_POWER_CAP_LOW = 8;
    public static final int DATA_POWER_CAP_HIGH = 9;
    public static final int DATA_COUNT = 10;

    /** {@code TileEntityMachineDiesel.fuelEfficiency}. */
    public static final Map<FuelGrade, Double> fuelEfficiency = Map.of(
            FuelGrade.MEDIUM, 0.5D,
            FuelGrade.HIGH, 0.75D,
            FuelGrade.AERO, 0.1D);

    /** {@code new FluidTank(Fluids.DIESEL, fuelCap)}. */
    public final HbmFluidTank tank;
    private final HbmFluidTank[] tanks;

    public boolean isOn;
    public long power;
    public long powerCap = maxPower;
    public boolean wasOn;
    /** Server loop state for the original {@code ENGINE_LOOP} client loop. */
    public final LoopAudio loopAudio = new LoopAudio();

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_POWER_LOW -> (int) (power & 0xFFFFL);
                case DATA_POWER_HIGH -> (int) (power >>> 16);
                case DATA_FILL_LOW -> tank.getFill() & 0xFFFF;
                case DATA_FILL_HIGH -> tank.getFill() >>> 16;
                case DATA_IS_ON -> isOn ? 1 : 0;
                case DATA_WAS_ON -> wasOn ? 1 : 0;
                case DATA_TANK_TYPE -> tank.getTankType().getId();
                case DATA_ACCEPTABLE_FUEL -> hasAcceptableFuel() ? 1 : 0;
                case DATA_POWER_CAP_LOW -> (int) (powerCap & 0xFFFFL);
                case DATA_POWER_CAP_HIGH -> (int) (powerCap >>> 16);
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public DieselEntity(BlockPos pos, BlockState state) {
        super(DieselRegistration.MACHINE_DIESEL_ENTITY.get(), pos, state, 100);
        this.tank = new HbmFluidTank(HbmFluids.DIESEL, fuelCap);
        this.tanks = new HbmFluidTank[]{this.tank};
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DieselEntity diesel) {
        diesel.tick();
    }

    /** {@code TileEntityMachineDiesel.updateEntity}, server side, minus ports/audio/battery/pollution. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        this.wasOn = false;
        boolean changed = this.applyIdentifierSlot();
        changed |= FluidContainerSlots.drainInto(this.tank, this.items, SLOT_FUEL_IN, SLOT_FUEL_OUT);
        // Library.chargeItemsFromTE(slots, 2, power, powerCap), before generate().
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeItemsFromTE(this.items, SLOT_BATTERY, this.power, this.powerCap);
        changed |= this.power != powerBeforeBattery;
        if (this.isOn) generate();

        if (changed) this.setChanged();
        this.loopAudio.tick(this.level, this.worldPosition, this.wasOn, LoopAudio.ENGINE);
    }

    /** {@code tank.setType(3, slots)}: the identifier in slot 3 changes the type and voids the tank. */
    private boolean applyIdentifierSlot() {
        ItemStack stack = this.items.get(SLOT_FLUID_ID);
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemFluidIdentifier)) return false;
        HbmFluid type = ItemFluidIdentifier.getPrimary(stack);
        if (this.tank.getTankType() == type) return false;
        this.tank.setTankType(type);
        return true;
    }

    /** {@code TileEntityMachineDiesel.generate}. */
    public void generate() {
        if (!this.isOn) return;
        if (this.level == null || this.level.hasNeighborSignal(this.worldPosition)) return;
        if (!hasAcceptableFuel()) return;
        if (this.tank.getFill() <= 0) return;

        this.wasOn = true;
        this.tank.setFill(this.tank.getFill() - FUEL_PER_TICK);
        if (this.tank.getFill() < 0) this.tank.setFill(0);

        if (this.level.getGameTime() % PollutionSources.DIESEL_INTERVAL == 0) {
            this.pollute(this.tank.getTankType(), FluidReleaseType.BURN, PollutionSources.DIESEL_BURN_AMOUNT);
        }

        long he = getHEFromFuel();
        if (this.power + he <= this.powerCap) this.power += he;
        else this.power = this.powerCap;
    }

    /** {@code TileEntityMachineDiesel.hasAcceptableFuel}. */
    public boolean hasAcceptableFuel() {
        return getHEFromFuel() > 0;
    }

    /** {@code TileEntityMachineDiesel.getHEFromFuel()}. */
    public long getHEFromFuel() {
        return getHEFromFuel(this.tank.getTankType());
    }

    /** {@code TileEntityMachineDiesel.getHEFromFuel(FluidType)}. */
    public static long getHEFromFuel(HbmFluid type) {
        if (type != null && type.hasTrait(FT_Combustible.class)) {
            FT_Combustible fuel = type.getTrait(FT_Combustible.class);
            return getHEFromGrade(fuel.getGrade(), fuel.getCombustionEnergy());
        }
        return 0;
    }

    /** The formula of {@code getHEFromFuel}, split out so the LOW rejection is directly testable. */
    public static long getHEFromGrade(FuelGrade grade, long combustionEnergy) {
        double efficiency = fuelEfficiency.getOrDefault(grade, 0.0D);
        if (grade != FuelGrade.LOW) return (long) (combustionEnergy / 1_000L * efficiency);
        return 0;
    }

    public long getPowerScaled(long scale) {
        return (this.power * scale) / this.powerCap;
    }

    /** {@code receiveControl}: the GUI button toggles {@code turnOn}. */
    public boolean handleButton(int id) {
        if (id != DieselMenu.BUTTON_TOGGLE) return false;
        this.isOn = !this.isOn;
        this.setChanged();
        return true;
    }

    /// PORTS ///

    /** {@code TilePortShapes.around(x, y, z)}: one generic port group over all six faces. */
    public List<Port> getPorts() {
        return List.of(
                new Port(this.worldPosition.relative(Direction.DOWN), Direction.DOWN),
                new Port(this.worldPosition.relative(Direction.UP), Direction.UP),
                new Port(this.worldPosition.relative(Direction.NORTH), Direction.NORTH),
                new Port(this.worldPosition.relative(Direction.SOUTH), Direction.SOUTH),
                new Port(this.worldPosition.relative(Direction.WEST), Direction.WEST),
                new Port(this.worldPosition.relative(Direction.EAST), Direction.EAST));
    }

    /** Connection cell plus the face it lies on. */
    public record Port(BlockPos pos, Direction side) {
        public Port {
            pos = pos.immutable();
        }
    }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() {
        return Component.translatable("container.hbm.machineDiesel");
    }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new DieselMenu(id, inventory, this, this.data);
    }

    public ContainerData data() { return this.data; }

    @Override public int getContainerSize() { return this.items.size(); }
    @Override public boolean isEmpty() { return this.items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return this.items.get(slot); }

    @Override public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(this.items, slot, count);
        if (!result.isEmpty()) this.setChanged();
        return result;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(this.items, slot); }

    @Override public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) stack.setCount(this.getMaxStackSize());
        this.setChanged();
    }

    @Override public boolean stillValid(Player player) {
        return net.minecraft.world.Container.stillValidBlockEntity(this, player);
    }

    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    /** {@code isItemValidForSlot}: slot 0 accepts a container of the current fuel type. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_FUEL_IN) return com.hbm.port.fluid.container.FluidContainerSlots.canDrain(stack, this.tank.getTankType());
        if (slot == SLOT_BATTERY) return BatterySlots.isBatteryItem(stack);
        return false;
    }

    /** {@code getAccessibleSlotsFromSide}: top 0, bottom 1/2, sides 2. */
    @Override public int[] getSlotsForFace(Direction side) {
        if (side == Direction.DOWN) return new int[]{SLOT_FUEL_OUT, SLOT_BATTERY};
        if (side == Direction.UP) return new int[]{SLOT_FUEL_IN};
        return new int[]{SLOT_BATTERY};
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return slot == SLOT_FUEL_IN && this.canPlaceItem(SLOT_FUEL_IN, stack);
    }

    /** {@code canExtractItem}: the emptied container leaves through slot 1. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == SLOT_FUEL_OUT;
    }

    /// FLUID AND POWER NETWORKS ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return this.tanks; }

    /** {@code TileEntityMachineDiesel.getSendingTanks}: the three smoke buffers go to the fluid network. */
    @Override public HbmFluidTank[] getSendingTanks() { return this.getSmokeTanks(); }

    /** Fuel type on every side (unchanged), plus the three smoke types for the smokestacks. */
    @Override public boolean canConnect(HbmFluid type, Direction side) {
        return side != null && (type == this.tank.getTankType() || type == HbmFluids.SMOKE
                || type == HbmFluids.SMOKE_LEADED || type == HbmFluids.SMOKE_POISON);
    }

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = Math.max(0L, Math.min(power, maxPower)); }
    @Override public long getMaxPower() { return maxPower; }

    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        this.loaded = false;
        super.setRemoved();
    }

    /// NBT ///

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.isOn = tag.getBoolean("isOn");
        this.power = tag.getLong("powerTime");
        this.powerCap = tag.getLong("powerCap");
        this.tank.readFromNBT(tag, "fuel");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putBoolean("isOn", this.isOn);
        tag.putLong("powerTime", this.power);
        tag.putLong("powerCap", this.powerCap);
        this.tank.writeToNBT(tag, "fuel");
    }
}
