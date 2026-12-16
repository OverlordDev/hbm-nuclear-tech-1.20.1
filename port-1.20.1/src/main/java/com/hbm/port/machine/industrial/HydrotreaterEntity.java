package com.hbm.port.machine.industrial;

import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.tileport.MachinePorts;
import com.hbm.port.tileport.PortDefs;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.persist.IPersistentNBT;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.oil.TileEntityMachineHydrotreater}.
 *
 * <p>Values are the original ones: an 11-slot inventory, a 1,000,000 HE buffer, 20,000 HE and
 * 100 mB of input per operation, one operation attempt every second tick
 * ({@code getTotalWorldTime() % 2 == 0}), a 64,000 mB input tank, a 64,000 mB hydrogen tank at
 * pressure 1, a 24,000 mB desulfated-oil tank, a 24,000 mB sour-gas tank, and the catalytic
 * converter in slot 10 as the hard catalyst requirement. Tank types follow the original: the
 * hydrogen tank is retyped to the recipe hydrogen (pressure 1), the two output tanks to the recipe
 * outputs, and both outputs become NONE when the input fluid has no recipe.</p>
 *
 * <p>Deviations, all documented in {@code merge/industrial/NOTES.md}:
 * {@code Library.chargeTEFromItems} is ported inline (battery slot 0) but the original
 * {@code battery_creative} shortcut is omitted because the port has no such item; the
 * {@code TilePort}/{@code setupAllPorts} FIFO is replaced by the four passive corner proxies; the
 * GUI sync uses {@link ContainerData} instead of {@code networkPackNT};
 * {@code IPersistentNBT}/{@code IFluidCopiable} and the persistent-tag item tooltip are not ported
 * because the port has no block-item NBT copying; the original TESR is replaced by the
 * {@code block_steel} cube.</p>
 */
public class HydrotreaterEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IEnergyReceiver, IFluidCopiable, IPortManaged, IPersistentNBT {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 1, worldPosition.getY(), worldPosition.getZ() - 1,
                worldPosition.getX() + 2, worldPosition.getY() + 7, worldPosition.getZ() + 2);
    }

    /** {@code maxPower}. */
    public static final long MAX_POWER = 1_000_000L;
    /** {@code new FluidTank(Fluids.OIL, 64_000)}. */
    public static final int INPUT_CAPACITY = 64_000;
    /** {@code new FluidTank(Fluids.HYDROGEN, 64_000).withPressure(1)}. */
    public static final int HYDROGEN_CAPACITY = 64_000;
    /** {@code new FluidTank(Fluids.OIL_DS, 24_000)} and {@code new FluidTank(Fluids.SOURGAS, 24_000)}. */
    public static final int OUTPUT_CAPACITY = 24_000;
    /** {@code if(tanks[0].getFill() < 100) return;}. */
    public static final int INPUT_PER_OPERATION = 100;
    /** {@code if(power < 20_000) return;} / {@code power -= 20_000;}. */
    public static final int POWER_PER_OPERATION = 20_000;
    /** {@code super(11)}. */
    public static final int INVENTORY_SIZE = 11;
    /** {@code tanks[1]}: {@code withPressure(1)} and the recipe hydrogen pressure. */
    public static final int HYDROGEN_PRESSURE = 1;

    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_INPUT_CAN_IN = 1;
    public static final int SLOT_INPUT_CAN_OUT = 2;
    public static final int SLOT_HYDROGEN_CAN_IN = 3;
    public static final int SLOT_HYDROGEN_CAN_OUT = 4;
    public static final int SLOT_OUTPUT_CAN_IN = 5;
    public static final int SLOT_OUTPUT_CAN_OUT = 6;
    public static final int SLOT_SOURGAS_CAN_IN = 7;
    public static final int SLOT_SOURGAS_CAN_OUT = 8;
    public static final int SLOT_FLUID_ID = 9;
    public static final int SLOT_CATALYST = 10;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_TANK_FILL = 2;
    public static final int DATA_TANK_TYPE = 10;
    public static final int DATA_COUNT = 14;

    /** {@code tanks}: 0 OIL, 1 HYDROGEN, 2 OIL_DS, 3 SOURGAS. */
    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.OIL, INPUT_CAPACITY),
            new HbmFluidTank(HbmFluids.HYDROGEN, HYDROGEN_CAPACITY).withPressure(HYDROGEN_PRESSURE),
            new HbmFluidTank(HbmFluids.OIL_DS, OUTPUT_CAPACITY),
            new HbmFluidTank(HbmFluids.SOURGAS, OUTPUT_CAPACITY)
    };

    public long power;
    public boolean isOn;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            if (index == DATA_POWER_LOW) return (int) (power & 0xFFFFL);
            if (index == DATA_POWER_HIGH) return (int) (power >>> 16);
            if (index >= DATA_TANK_FILL && index < DATA_TANK_FILL + tanks.length * 2) {
                int tank = (index - DATA_TANK_FILL) / 2;
                return (index - DATA_TANK_FILL) % 2 == 0 ? tanks[tank].getFill() & 0xFFFF : tanks[tank].getFill() >>> 16;
            }
            if (index >= DATA_TANK_TYPE && index < DATA_TANK_TYPE + tanks.length) {
                return tanks[index - DATA_TANK_TYPE].getTankType().getId();
            }
            return 0;
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public HydrotreaterEntity(BlockPos pos, BlockState state) {
        super(IndustrialRegistration.MACHINE_HYDROTREATER_ENTITY, pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HydrotreaterEntity hydrotreater) {
        hydrotreater.tick();
    }
    /** {@code setupAllPorts}/{@code updatePortPIFIFO.} group. */
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] portDefs;

    /** Layout ports as {@code TilePort} definitions, cached like the original {@code cachedPorts}. */
    public PortDef[] getTilePorts() {
        if (this.portDefs == null) {
            this.portDefs = PortDefs.groupByCell(getPorts(), HydrotreaterLayout.Port::pos, HydrotreaterLayout.Port::side);
        }
        return this.portDefs;
    }


    /** {@code TileEntityMachineHydrotreater.updateEntity}, server side, minus ports/packets. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            this.ports.setupAllPorts(getTilePorts());
            this.ports.updatePortPIFIFO(serverLevel);
        }
        this.isOn = false;

        this.chargeFromBattery();
        this.applyIdentifierSlot();

        boolean changed = FluidContainerSlots.drainInto(this.tanks[0], this.items, SLOT_INPUT_CAN_IN, SLOT_INPUT_CAN_OUT);
        changed |= FluidContainerSlots.drainInto(this.tanks[1], this.items, SLOT_HYDROGEN_CAN_IN, SLOT_HYDROGEN_CAN_OUT);

        if (this.level.getGameTime() % 2 == 0) changed |= this.reform();

        changed |= FluidContainerSlots.fillFrom(this.tanks[2], this.items, SLOT_OUTPUT_CAN_IN, SLOT_OUTPUT_CAN_OUT);
        changed |= FluidContainerSlots.fillFrom(this.tanks[3], this.items, SLOT_SOURGAS_CAN_IN, SLOT_SOURGAS_CAN_OUT);

        if (changed) this.setChanged();
    }

    /** {@code Library.chargeTEFromItems(slots, 0, power, maxPower)}. */
    private void chargeFromBattery() {
        ItemStack stack = this.items.get(SLOT_BATTERY);
        if (stack.isEmpty() || !(stack.getItem() instanceof IBatteryItem battery)) return;
        long charge = battery.getCharge(stack);
        long rate = battery.getDischargeRate(stack);
        long amount = Math.min(Math.min(MAX_POWER - this.power, rate), charge);
        if (amount <= 0) return;
        battery.dischargeBattery(stack, amount);
        this.power += amount;
    }

    /** {@code tanks[0].setType(9, slots)}: a fluid identifier in slot 9 retypes the input tank. */
    private void applyIdentifierSlot() {
        ItemStack stack = this.items.get(SLOT_FLUID_ID);
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemFluidIdentifier)) return;
        HbmFluid type = ItemFluidIdentifier.getPrimary(stack);
        if (this.tanks[0].getTankType() != type) this.tanks[0].setTankType(type);
    }

    /**
     * {@code reform()}: look up the recipe for the input tank type, retype the hydrogen and output
     * tanks, then run one 100 mB / 20,000 HE operation if the catalyst is present and the outputs
     * have room. The tank retyping happens before every stop condition, exactly like the original.
     */
    protected boolean reform() {
        HydrotreatingRecipes.Recipe recipe = HydrotreatingRecipes.getOutput(this.tanks[0].getTankType());
        if (recipe == null) {
            boolean changed = this.tanks[2].getTankType() != HbmFluids.NONE || this.tanks[3].getTankType() != HbmFluids.NONE;
            this.tanks[2].setTankType(HbmFluids.NONE);
            this.tanks[3].setTankType(HbmFluids.NONE);
            return changed;
        }

        boolean changed = false;
        changed |= this.tanks[1].getPressure() != recipe.hydrogenPressure();
        this.tanks[1].withPressure(recipe.hydrogenPressure()).setTankType(recipe.hydrogen());
        for (int i = 0; i < 2; i++) {
            HbmFluid output = i == 0 ? recipe.output1() : recipe.output2();
            changed |= this.tanks[2 + i].getTankType() != output;
            this.tanks[2 + i].setTankType(output);
        }

        if (this.power < POWER_PER_OPERATION) return changed;
        if (this.tanks[0].getFill() < INPUT_PER_OPERATION) return changed;
        if (this.tanks[1].getFill() < recipe.hydrogenAmount()) return changed;
        ItemStack catalyst = this.items.get(SLOT_CATALYST);
        if (catalyst.isEmpty() || catalyst.getItem() != IndustrialRegistration.catalyticConverter()) return changed;

        if (this.tanks[2].getFill() + recipe.output1Amount() > this.tanks[2].getMaxFill()) return changed;
        if (this.tanks[3].getFill() + recipe.output2Amount() > this.tanks[3].getMaxFill()) return changed;

        this.tanks[0].setFill(this.tanks[0].getFill() - INPUT_PER_OPERATION);
        this.tanks[1].setFill(this.tanks[1].getFill() - recipe.hydrogenAmount());
        this.tanks[2].setFill(this.tanks[2].getFill() + recipe.output1Amount());
        this.tanks[3].setFill(this.tanks[3].getFill() + recipe.output2Amount());
        this.power -= POWER_PER_OPERATION;
        this.isOn = true;
        return true;
    }

    public ContainerData data() { return this.data; }

    /// PORTS ///

    /** {@code getPorts()}: the eight {@code TilePortShapes.refinery} definitions. */
    public List<HydrotreaterLayout.Port> getPorts() {
        return HydrotreaterLayout.ports(this.worldPosition);
    }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.hydrotreater"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new HydrotreaterMenu(id, inventory, this, this.data);
    }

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

    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    /** {@code getAccessibleSlotsFromSide} returns an empty array in {@code TileEntityMachineBase}. */
    @Override public int[] getSlotsForFace(Direction side) { return new int[0]; }
    /** {@code isItemValidForSlot} is always false; the container's plain slots still accept manual input. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    /// FLUID AND POWER NETWORKS ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tanks[2], this.tanks[3]}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tanks[0], this.tanks[1]}; }

    /** {@code canConnect}: every side except DOWN, like the original. */
    @Override public boolean canConnect(HbmFluid type, Direction side) { return side != null && side != Direction.DOWN; }

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = Math.max(0L, Math.min(power, MAX_POWER)); }
    @Override public long getMaxPower() { return MAX_POWER; }

    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        destroyPorts();
        super.onChunkUnloaded();
    }

    private void destroyPorts() {
        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) this.ports.destroyAllPorts(serverLevel);
    }

    @Override public void setRemoved() {
        this.loaded = false;
        destroyPorts();
        super.setRemoved();
    }

    /// NBT ///

    /// PERSISTENT ITEM NBT ///

    /** {@code TileEntityMachineHydrotreater.writeNBT}: the four tanks under numeric keys. */
    @Override public void writePersistentNBT(CompoundTag nbt) {
        if (this.tanks[0].getFill() == 0 && this.tanks[1].getFill() == 0 && this.tanks[2].getFill() == 0 && this.tanks[3].getFill() == 0) return;
        CompoundTag data = new CompoundTag();
        this.tanks[0].writeToNBT(data, "0");
        this.tanks[1].writeToNBT(data, "1");
        this.tanks[2].writeToNBT(data, "2");
        this.tanks[3].writeToNBT(data, "3");
        nbt.put(NBT_PERSISTENT_KEY, data);
    }

    @Override public void readPersistentNBT(CompoundTag nbt) {
        CompoundTag data = nbt.getCompound(NBT_PERSISTENT_KEY);
        this.tanks[0].readFromNBT(data, "0");
        this.tanks[1].readFromNBT(data, "1");
        this.tanks[2].readFromNBT(data, "2");
        this.tanks[3].readFromNBT(data, "3");
        if (this.level != null) this.setChanged();
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.power = tag.getLong("power");
        this.tanks[0].readFromNBT(tag, "t0");
        this.tanks[1].readFromNBT(tag, "t1");
        this.tanks[2].readFromNBT(tag, "t2");
        this.tanks[3].readFromNBT(tag, "t3");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putLong("power", this.power);
        this.tanks[0].writeToNBT(tag, "t0");
        this.tanks[1].writeToNBT(tag, "t1");
        this.tanks[2].writeToNBT(tag, "t2");
        this.tanks[3].writeToNBT(tag, "t3");
    }
}
