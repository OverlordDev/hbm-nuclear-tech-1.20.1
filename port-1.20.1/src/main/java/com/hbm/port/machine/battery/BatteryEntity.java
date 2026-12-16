package com.hbm.port.machine.battery;

import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.api.persist.IPersistentNBT;
import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.tileport.MachinePorts;
import com.hbm.port.tileport.TilePortShapes;
import com.hbm.port.item.battery.ItemBatteryCreative;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.server.level.ServerLevel;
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
 * Port of {@code com.hbm.tileentity.machine.storage.TileEntityMachineBattery}: a two-slot energy
 * buffer whose capacity comes from the {@link BatteryBlock} that owns it.
 *
 * <p>Values are the original ones: capacity from the block, provider speed {@code maxPower / 600}
 * in modes 2/1, receiver speed {@code maxPower / 200} in modes 0/1, priority LOW, {@code redLow = 0}
 * and {@code redHigh = 2}. Mode 0 is input only, 1 buffer, 2 output only, 3 nothing. Unlike the
 * original, the mode is evaluated live through {@code hasNeighborSignal} instead of once per tick
 * into {@code modeCache}; the result is the same and it keeps the value correct for the very first
 * query after a redstone change.</p>
 *
 * <p>Power ports run through the faithful {@code TilePort} layer: {@code setupPowerPorts} with the
 * {@code TilePortShapes.solderer} layout for the block's facing, then {@code updateAllPorts},
 * {@code providePower} and {@code receivePower} every tick, exactly like the original
 * {@code updateEntity}. The socket, FEnSU and BAT9000 multiblocks keep their dummy-part proxies,
 * which is also how their originals connect (no {@code TilePort} setup in those classes).</p>
 */
public class BatteryEntity extends BlockEntity implements IEnergyProvider, IEnergyReceiver, WorldlyContainer, MenuProvider, IPortManaged, IPersistentNBT {
    public static final int MODE_INPUT = 0;
    public static final int MODE_BUFFER = 1;
    public static final int MODE_OUTPUT = 2;
    public static final int MODE_NONE = 3;
    public static final int SLOT_DISCHARGE = 0;
    public static final int SLOT_CHARGE = 1;
    public static final int SLOT_COUNT = 2;

    public static final int DATA_POWER = 0;
    public static final int DATA_MAX = 4;
    public static final int DATA_DELTA = 8;
    public static final int DATA_RED_LOW = 12;
    public static final int DATA_RED_HIGH = 13;
    public static final int DATA_PRIORITY = 14;
    public static final int DATA_COUNT = 15;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    public final long[] log = new long[20];
    public long power;
    public long delta;
    public long prevPowerState;
    public short redLow = 0;
    public short redHigh = 2;
    public ConnectionPriority priority = ConnectionPriority.LOW;
    public byte lastRedstone = 0;

    private long bufferedMax;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            if (index >= DATA_POWER && index < DATA_POWER + 4) return BatterySync.word(power, index - DATA_POWER);
            if (index >= DATA_MAX && index < DATA_MAX + 4) return BatterySync.word(getMaxPower(), index - DATA_MAX);
            if (index >= DATA_DELTA && index < DATA_DELTA + 4) return BatterySync.word(delta, index - DATA_DELTA);
            return switch (index) {
                case DATA_RED_LOW -> redLow;
                case DATA_RED_HIGH -> redHigh;
                case DATA_PRIORITY -> priority.ordinal();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public BatteryEntity(BlockPos pos, BlockState state) {
        super(BatteryRegistration.BATTERY_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BatteryEntity battery) {
        battery.tick();
    }

    /** {@code cachedPorts} of the original: the solderer layout for this block's facing. */
    private PortDef[] cachedPorts;

    /** {@code setupPowerPorts(getPorts())} group. */
    public final MachinePorts ports = new MachinePorts(this);

    /** {@code getPorts()}: {@code TilePortShapes.solderer(x, y, z, metadata)} with the facing. */
    public PortDef[] getPorts() {
        if (this.cachedPorts == null) {
            Direction facing = this.getBlockState().getValue(BatteryBlock.FACING);
            this.cachedPorts = TilePortShapes.solderer(this.worldPosition, facing);
        }
        return this.cachedPorts;
    }

    /** {@code TileEntityMachineBattery.updateEntity}, server side, minus the packet code. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;

        if (this.level instanceof ServerLevel serverLevel) {
            this.ports.setupPowerPorts(getPorts());
            this.ports.updateAllPorts(serverLevel);
            this.ports.providePower(serverLevel);
            this.ports.receivePower(serverLevel);
        }

        if (this.priority == null || this.priority.ordinal() == 0 || this.priority.ordinal() == 4) {
            this.priority = ConnectionPriority.LOW;
        }

        long prevPower = this.power;

        // Library.chargeItemsFromTE(slots, 1, power, getMaxPower())
        this.power = chargeItemsFromTE(this.items, SLOT_CHARGE, this.power, this.getMaxPower());

        byte comp = this.getComparatorPower();
        if (comp != this.lastRedstone) this.setChanged();
        this.lastRedstone = comp;

        // Library.chargeTEFromItems(slots, 0, power, getMaxPower())
        this.power = chargeTEFromItems(this.items, SLOT_DISCHARGE, this.power, this.getMaxPower());

        long avg = (this.power + prevPower) / 2L;
        this.delta = avg - this.log[0];
        for (int i = 1; i < this.log.length; i++) this.log[i - 1] = this.log[i];
        this.log[19] = avg;
        this.prevPowerState = this.power;
    }

    /** {@code Library.chargeItemsFromTE}: drains the battery into the stack in {@code index}. */
    public static long chargeItemsFromTE(NonNullList<ItemStack> slots, int index, long power, long maxPower) {
        if (power < 0) return 0;
        if (power > maxPower) return maxPower;
        ItemStack stack = slots.get(index);
        if (stack.isEmpty()) return power;
        if (stack.getItem() instanceof ItemBatteryCreative) return 0;
        if (stack.getItem() instanceof IBatteryItem battery) {
            long batMax = battery.getMaxCharge(stack);
            long batCharge = battery.getCharge(stack);
            long batRate = battery.getChargeRate(stack);
            long toCharge = Math.min(Math.min(power, batRate), batMax - batCharge);
            power -= toCharge;
            battery.chargeBattery(stack, toCharge);
        }
        return power;
    }

    /** {@code Library.chargeTEFromItems}: fills the buffer from the stack in {@code index}. */
    public static long chargeTEFromItems(NonNullList<ItemStack> slots, int index, long power, long maxPower) {
        ItemStack stack = slots.get(index);
        if (stack.isEmpty()) return power;
        if (stack.getItem() instanceof ItemBatteryCreative) return maxPower;
        if (stack.getItem() instanceof IBatteryItem battery) {
            long batCharge = battery.getCharge(stack);
            long batRate = battery.getDischargeRate(stack);
            long toDischarge = Math.min(Math.min(maxPower - power, batRate), batCharge);
            battery.dischargeBattery(stack, toDischarge);
            power += toDischarge;
        }
        return power;
    }

    /** {@code TileEntityMachineBattery.getPowerRemainingScaled}. */
    public long getPowerRemainingScaled(long scale) {
        return this.power * scale / this.getMaxPower();
    }

    /** {@code TileEntityMachineBattery.getComparatorPower}. */
    public byte getComparatorPower() {
        if (this.power == 0) return 0;
        double frac = (double) this.power / (double) this.getMaxPower() * 15D;
        return (byte) Math.max(0, Math.min(15, (int) frac + 1));
    }

    /// ENERGY ///
    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = power; this.setChanged(); }

    @Override public long getMaxPower() {
        if (this.bufferedMax == 0L && this.getBlockState().getBlock() instanceof BatteryBlock battery) {
            this.bufferedMax = battery.capacity();
        }
        return this.bufferedMax;
    }

    /** {@code getRelevantMode}: {@code redHigh} while powered, {@code redLow} otherwise. */
    public short getRelevantMode() {
        boolean powered = this.level != null && this.level.hasNeighborSignal(this.worldPosition);
        return powered ? this.redHigh : this.redLow;
    }

    @Override public long getProviderSpeed() {
        short mode = this.getRelevantMode();
        return mode == MODE_OUTPUT || mode == MODE_BUFFER ? this.getMaxPower() / 600L : 0L;
    }

    @Override public long getReceiverSpeed() {
        short mode = this.getRelevantMode();
        return mode == MODE_INPUT || mode == MODE_BUFFER ? this.getMaxPower() / 200L : 0L;
    }

    @Override public ConnectionPriority getPriority() { return this.priority; }
    @Override public boolean canConnect(Direction side) { return true; }
    @Override public boolean isLoaded() { return !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        destroyPorts();
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        destroyPorts();
        super.setRemoved();
    }

    private void destroyPorts() {
        if (this.level instanceof ServerLevel serverLevel) this.ports.destroyAllPorts(serverLevel);
    }

    /// INVENTORY ///
    @Override public Component getDisplayName() { return Component.translatable("container.hbm.battery"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new BatteryMenu(id, inventory, this, this.data);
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

    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    /** Original {@code isItemValidForSlot} accepts every item in both slots. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return true; }

    /** {@code getAccessibleSlotsFromSide}: DOWN 0+1, UP 0, horizontal 1. */
    @Override public int[] getSlotsForFace(Direction side) {
        if (side == Direction.DOWN) return new int[]{SLOT_DISCHARGE, SLOT_CHARGE};
        if (side == Direction.UP) return new int[]{SLOT_DISCHARGE};
        return new int[]{SLOT_CHARGE};
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return true; }

    /** {@code canExtractItem}: slot 0 only when empty, slot 1 only when full. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        if (stack.getItem() instanceof IBatteryItem battery) {
            if (slot == SLOT_DISCHARGE && battery.getCharge(stack) == 0) return true;
            if (slot == SLOT_CHARGE && battery.getCharge(stack) == battery.getMaxCharge(stack)) return true;
        }
        return false;
    }

    /// GUI ACTIONS ///
    public void cycleLow() { this.redLow = (short) ((this.redLow + 1) % 4); this.setChanged(); }
    public void cycleHigh() { this.redHigh = (short) ((this.redHigh + 1) % 4); this.setChanged(); }

    public void cyclePriority() {
        int ordinal = this.priority.ordinal() + 1;
        if (ordinal > ConnectionPriority.HIGH.ordinal()) ordinal = ConnectionPriority.LOW.ordinal();
        this.priority = ConnectionPriority.values()[ordinal];
        this.setChanged();
    }

    public void setRedLow(short redLow) { this.redLow = (short) Math.max(0, Math.min(3, redLow)); this.setChanged(); }
    public void setRedHigh(short redHigh) { this.redHigh = (short) Math.max(0, Math.min(3, redHigh)); this.setChanged(); }
    public void setPriority(ConnectionPriority priority) { this.priority = priority; this.setChanged(); }

    /// PERSISTENT ITEM NBT ///

    /** {@code TileEntityMachineBattery.writeNBT}: power, prevPowerState, redLow, redHigh, priority as int. */
    @Override public void writePersistentNBT(CompoundTag nbt) {
        CompoundTag data = new CompoundTag();
        data.putLong("power", this.power);
        data.putLong("prevPowerState", this.prevPowerState);
        data.putShort("redLow", this.redLow);
        data.putShort("redHigh", this.redHigh);
        data.putInt("priority", this.priority.ordinal());
        nbt.put(NBT_PERSISTENT_KEY, data);
    }

    /** {@code TileEntityMachineBattery.readNBT}; out-of-range priority falls back to LOW (the original indexed directly). */
    @Override public void readPersistentNBT(CompoundTag nbt) {
        CompoundTag data = nbt.getCompound(NBT_PERSISTENT_KEY);
        this.power = data.getLong("power");
        this.prevPowerState = data.getLong("prevPowerState");
        this.redLow = data.getShort("redLow");
        this.redHigh = data.getShort("redHigh");
        int ordinal = data.getInt("priority");
        this.priority = ordinal >= 0 && ordinal < ConnectionPriority.values().length
                ? ConnectionPriority.values()[ordinal] : ConnectionPriority.LOW;
        if (this.level != null) this.setChanged();
    }

    /// NBT ///
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.power = tag.getLong("power");
        this.redLow = tag.getShort("redLow");
        this.redHigh = tag.getShort("redHigh");
        this.lastRedstone = tag.getByte("lastRedstone");
        int ordinal = tag.getByte("priority");
        this.priority = ordinal >= 0 && ordinal < ConnectionPriority.values().length
                ? ConnectionPriority.values()[ordinal] : ConnectionPriority.LOW;
        ContainerHelper.loadAllItems(tag, this.items);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putLong("power", this.power);
        tag.putShort("redLow", this.redLow);
        tag.putShort("redHigh", this.redHigh);
        tag.putByte("lastRedstone", this.lastRedstone);
        tag.putByte("priority", (byte) this.priority.ordinal());
        ContainerHelper.saveAllItems(tag, this.items);
    }
}
