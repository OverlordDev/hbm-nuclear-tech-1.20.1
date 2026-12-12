package com.hbm.port.machine.radutil;

import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.material.waste.WasteLongClass;
import com.hbm.port.material.waste.WasteRegistration;
import com.hbm.port.material.waste.WasteShortClass;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineRadGen}.
 *
 * <p>The original is the waste-decay generator called "Radiation-Powered Engine": it does not read
 * the ambient chunk radiation at all. Twelve input slots burn radioactive waste items and twelve
 * output slots collect the depleted item, and every burning slot adds its {@code production} HE to
 * the buffer once per tick for {@code duration} ticks. The original fuel table is transferred
 * exactly:</p>
 *
 * <ul>
 *   <li>short waste: 1,500 HE/t for 36,000 ticks, output short depleted;</li>
 *   <li>short tiny waste: 150 HE/t for 3,600 ticks, output short depleted tiny;</li>
 *   <li>long waste: 500 HE/t for 144,000 ticks, output long depleted;</li>
 *   <li>long tiny waste: 50 HE/t for 14,400 ticks, output long depleted tiny.</li>
 * </ul>
 *
 * <p>The buffer is 1,000,000 HE and the visible {@code output} is the sum produced during the
 * current tick. The original also lists {@code scrap_nuclear} (50 HE/t, 6,000 ticks, no output)
 * and {@code gem_rad} (25,000 HE/t, 36,000 ticks, one diamond); neither item exists in this slice,
 * so those two entries are omitted rather than invented. The fuel key is the item itself because
 * the port registers one item per original damage value.</p>
 *
 * <p>Slots, input/output split, the original per-slot duration/output-fit rule, the
 * {@code progress}/{@code maxProgress}/{@code production} arrays, {@code isOn}, the 1,000,000 HE
 * cap, the NBT key names and the {@code container.radGen} title are all unchanged. The port
 * collapses the original 6 x 3 x 3 dummyable body (core plus power-port proxies) into one block;
 * energy connects on all six sides instead of only the rear port. This is documented in
 * {@code merge/radutil/NOTES.md}.</p>
 */
public class RadGenEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IEnergyProvider {
    public static final int INPUT_SLOTS = 12;
    public static final int OUTPUT_SLOTS = 12;
    public static final int SLOT_COUNT = INPUT_SLOTS + OUTPUT_SLOTS;
    public static final long MAX_POWER = 1_000_000L;

    /** Original fuel triplets. {@code duration} is in ticks. */
    public record Fuel(int production, int duration, ItemStack output) { }

    private static final int SHORT_PRODUCTION = 1_500;
    private static final int SHORT_DURATION = 30 * 60 * 20;
    private static final int SHORT_TINY_PRODUCTION = 150;
    private static final int SHORT_TINY_DURATION = 3 * 60 * 20;
    private static final int LONG_PRODUCTION = 500;
    private static final int LONG_DURATION = 2 * 60 * 60 * 20;
    private static final int LONG_TINY_PRODUCTION = 50;
    private static final int LONG_TINY_DURATION = 12 * 60 * 20;

    public static final int DATA_PROGRESS_LOW = 0;
    public static final int DATA_PROGRESS_HIGH = 12;
    public static final int DATA_MAX_LOW = 24;
    public static final int DATA_MAX_HIGH = 36;
    public static final int DATA_PRODUCTION = 48;
    public static final int DATA_POWER_LOW = 60;
    public static final int DATA_POWER_HIGH = 61;
    public static final int DATA_ON = 62;
    public static final int DATA_COUNT = 63;

    private static Map<Item, Fuel> fuels;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    public final int[] progress = new int[INPUT_SLOTS];
    public final int[] maxProgress = new int[INPUT_SLOTS];
    public final int[] production = new int[INPUT_SLOTS];
    public final ItemStack[] processing = new ItemStack[INPUT_SLOTS];
    private long power;
    public int output;
    public boolean isOn;
    private boolean unloaded;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            if (index < DATA_PROGRESS_HIGH) return ShortSync.low(progress[index]);
            if (index < DATA_MAX_LOW) return ShortSync.high(progress[index - DATA_PROGRESS_HIGH]);
            if (index < DATA_MAX_HIGH) return ShortSync.low(maxProgress[index - DATA_MAX_LOW]);
            if (index < DATA_PRODUCTION) return ShortSync.high(maxProgress[index - DATA_MAX_HIGH]);
            if (index < DATA_POWER_LOW) return production[index - DATA_PRODUCTION];
            return switch (index) {
                case DATA_POWER_LOW -> ShortSync.low((int) power);
                case DATA_POWER_HIGH -> ShortSync.high((int) power);
                case DATA_ON -> isOn ? 1 : 0;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public RadGenEntity(BlockPos pos, BlockState state) {
        super(RadUtilRegistration.RADGEN_ENTITY.get(), pos, state);
        Arrays.fill(this.processing, ItemStack.EMPTY);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RadGenEntity entity) {
        entity.tick();
    }

    /** The original fuel lookup, keyed by the port item (one item per original damage value). */
    public static Fuel fuelFor(ItemStack stack) {
        if (stack.isEmpty()) return null;
        return fuels().get(stack.getItem());
    }

    private static Map<Item, Fuel> fuels() {
        Map<Item, Fuel> table = fuels;
        if (table != null) return table;
        table = new HashMap<>();
        for (WasteShortClass type : WasteShortClass.values()) {
            table.put(WasteRegistration.shortWaste(type), new Fuel(SHORT_PRODUCTION, SHORT_DURATION,
                    new ItemStack(WasteRegistration.shortWasteDepleted(type))));
            table.put(WasteRegistration.shortWasteTiny(type), new Fuel(SHORT_TINY_PRODUCTION, SHORT_TINY_DURATION,
                    new ItemStack(WasteRegistration.shortWasteDepletedTiny(type))));
        }
        for (WasteLongClass type : WasteLongClass.values()) {
            table.put(WasteRegistration.longWaste(type), new Fuel(LONG_PRODUCTION, LONG_DURATION,
                    new ItemStack(WasteRegistration.longWasteDepleted(type))));
            table.put(WasteRegistration.longWasteTiny(type), new Fuel(LONG_TINY_PRODUCTION, LONG_TINY_DURATION,
                    new ItemStack(WasteRegistration.longWasteDepletedTiny(type))));
        }
        fuels = table;
        return table;
    }

    /** {@code TileEntityMachineRadGen.updateEntity}, server branch, in the original order. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.output = 0;

        for (int i = 0; i < INPUT_SLOTS; i++) {
            if (!processing[i].isEmpty() || items.get(i).isEmpty()) continue;
            Fuel fuel = fuelFor(items.get(i));
            if (fuel == null || !canFitOutput(i, fuel.output())) continue;

            progress[i] = 0;
            maxProgress[i] = fuel.duration();
            production[i] = fuel.production();
            processing[i] = items.get(i).copyWithCount(1);
            items.get(i).shrink(1);
            if (items.get(i).isEmpty()) items.set(i, ItemStack.EMPTY);
            setChanged();
        }

        boolean on = false;
        for (int i = 0; i < INPUT_SLOTS; i++) {
            if (processing[i].isEmpty()) continue;

            on = true;
            this.power += production[i];
            this.output += production[i];
            progress[i]++;

            if (progress[i] >= maxProgress[i]) {
                progress[i] = 0;
                Fuel fuel = fuelFor(processing[i]);
                ItemStack result = fuel == null ? ItemStack.EMPTY : fuel.output().copy();
                if (!result.isEmpty()) {
                    if (items.get(i + INPUT_SLOTS).isEmpty()) items.set(i + INPUT_SLOTS, result);
                    else items.get(i + INPUT_SLOTS).grow(result.getCount());
                }
                processing[i] = ItemStack.EMPTY;
                setChanged();
            }
        }

        this.isOn = on;
        if (this.power > MAX_POWER) this.power = MAX_POWER;
    }

    /** Original output-slot fit test performed when a new fuel is taken from the input slot. */
    private boolean canFitOutput(int slot, ItemStack result) {
        if (result.isEmpty()) return true;
        ItemStack existing = items.get(slot + INPUT_SLOTS);
        return existing.isEmpty() || (ItemStack.isSameItemSameTags(existing, result)
                && existing.getCount() + result.getCount() <= existing.getMaxStackSize());
    }

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public boolean canConnect(Direction side) { return true; }

    @Override public boolean isLoaded() {
        return !this.unloaded && !this.isRemoved() && this.level != null;
    }

    @Override public void onChunkUnloaded() {
        super.onChunkUnloaded();
        this.unloaded = true;
    }

    @Override public void setRemoved() {
        super.setRemoved();
        this.unloaded = true;
    }

    @Override public void clearRemoved() {
        super.clearRemoved();
        this.unloaded = false;
    }

    public ContainerData data() { return this.data; }

    @Override public Component getDisplayName() { return Component.translatable("container.radGen"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RadGenMenu(id, inventory, this, this.data);
    }

    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }

    @Override public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(items, slot, count);
        if (!result.isEmpty()) setChanged();
        return result;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }

    @Override public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
        setChanged();
    }

    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { items.clear(); setChanged(); }

    /** {@code TileEntityMachineRadGen.isItemValidForSlot}, including the original equal-stack rule. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot >= INPUT_SLOTS || fuelFor(stack) == null) return false;
        if (items.get(slot).isEmpty()) return true;

        int size = items.get(slot).getCount();
        for (int j = 0; j < INPUT_SLOTS; j++) {
            if (items.get(j).isEmpty()) return false;
            if (items.get(j).is(stack.getItem()) && items.get(j).getCount() < size) return false;
        }
        return true;
    }

    @Override public int[] getSlotsForFace(Direction side) {
        int[] slots = new int[SLOT_COUNT];
        for (int i = 0; i < SLOT_COUNT; i++) slots[i] = i;
        return slots;
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return slot < INPUT_SLOTS && canPlaceItem(slot, stack);
    }

    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot >= INPUT_SLOTS;
    }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        loadItems(tag);

        int[] loaded = tag.getIntArray("progress");
        if (loaded.length != INPUT_SLOTS) {
            Arrays.fill(progress, 0);
            return;
        }
        System.arraycopy(loaded, 0, progress, 0, INPUT_SLOTS);
        int[] loadedMax = tag.getIntArray("maxProgress");
        int[] loadedProduction = tag.getIntArray("production");
        System.arraycopy(loadedMax, 0, maxProgress, 0, Math.min(INPUT_SLOTS, loadedMax.length));
        System.arraycopy(loadedProduction, 0, production, 0, Math.min(INPUT_SLOTS, loadedProduction.length));
        this.power = tag.getLong("power");
        this.isOn = tag.getBoolean("isOn");

        ListTag list = tag.getList("progressing", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getByte("slot") & 0xFF;
            if (slot < INPUT_SLOTS) processing[slot] = ItemStack.of(entry);
        }
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        saveItems(tag);
        tag.putIntArray("progress", this.progress);
        tag.putIntArray("maxProgress", this.maxProgress);
        tag.putIntArray("production", this.production);
        tag.putLong("power", this.power);
        tag.putBoolean("isOn", this.isOn);

        ListTag list = new ListTag();
        for (int i = 0; i < INPUT_SLOTS; i++) {
            if (processing[i].isEmpty()) continue;
            CompoundTag entry = new CompoundTag();
            entry.putByte("slot", (byte) i);
            processing[i].save(entry);
            list.add(entry);
        }
        tag.put("progressing", list);
    }

    /** The original {@code TileEntityMachineBase} inventory key is {@code items} (lowercase). */
    private void saveItems(CompoundTag tag) {
        ListTag list = new ListTag();
        for (int i = 0; i < SLOT_COUNT; i++) {
            if (items.get(i).isEmpty()) continue;
            CompoundTag entry = new CompoundTag();
            entry.putByte("slot", (byte) i);
            items.get(i).save(entry);
            list.add(entry);
        }
        tag.put("items", list);
    }

    private void loadItems(CompoundTag tag) {
        items.clear();
        ListTag list = tag.getList("items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getByte("slot") & 0xFF;
            if (slot < SLOT_COUNT) items.set(slot, ItemStack.of(entry));
        }
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) return handlers[side.ordinal()].cast();
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        handlers = SidedInvWrapper.create(this, Direction.values());
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<IItemHandlerModifiable> handler : handlers) handler.invalidate();
    }
}
