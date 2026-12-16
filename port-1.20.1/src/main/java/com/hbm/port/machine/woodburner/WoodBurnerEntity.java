package com.hbm.port.machine.woodburner;

import com.hbm.port.HbmPort;
import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.ashpit.AshType;
import com.hbm.port.machine.firebox.FireboxEntity;
import com.hbm.port.module.ModuleBurnTime;
import com.hbm.port.pollution.PollutionHandler;
import com.hbm.port.pollution.PollutionSources;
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
 * Port of {@code TileEntityMachineWoodBurner}, solid fuel path only. The liquid burner, its
 * 16,000mB wood oil tank, the fluid identifier/container/output slots and the battery charging
 * of the original are not ported: there is no fluid tank or IBatteryItem in the port yet, so
 * slots 2-5 are placeholders that reject every item. Pollution, the client smoke particle and
 * the Energy Control info provider are omitted as well.
 */
public class WoodBurnerEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IEnergyProvider {
    public static final int SLOT_FUEL = 0;
    public static final int SLOT_ASH = 1;
    public static final int SLOT_FLUID_ID = 2;
    public static final int SLOT_FLUID_CONTAINER = 3;
    public static final int SLOT_FLUID_OUTPUT = 4;
    public static final int SLOT_BATTERY = 5;
    public static final int SLOT_COUNT = 6;

    public static final long MAX_POWER = 100_000L;
    public static final int POWER_PER_TICK = 100;
    public static final int ASH_THRESHOLD = 2000;
    /** TileEntityMachineWoodBurner.burnModule, values unchanged. */
    public static final ModuleBurnTime BURN_MODULE = new ModuleBurnTime().setLogTimeMod(4).setWoodTimeMod(2);

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    public long power;
    public int burnTime;
    public int maxBurnTime;
    public boolean isOn;
    public int powerGen;
    public int ashLevelWood;
    public int ashLevelCoal;
    public int ashLevelMisc;
    private int playersUsing;
    private boolean unloaded;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());
    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case 0 -> ShortSync.low((int) power);
                case 1 -> ShortSync.high((int) power);
                case 2 -> ShortSync.low(burnTime);
                case 3 -> ShortSync.high(burnTime);
                case 4 -> ShortSync.low(maxBurnTime);
                case 5 -> ShortSync.high(maxBurnTime);
                case 6 -> isOn ? 1 : 0;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return 7; }
    };

    public WoodBurnerEntity(BlockPos pos, BlockState state) { super(WoodBurnerRegistration.WOOD_BURNER_ENTITY.get(), pos, state); }

    public static void serverTick(Level level, BlockPos pos, BlockState state, WoodBurnerEntity burner) { burner.tick(); }

    /** TileEntityMachineWoodBurner.updateEntity, solid fuel branch, in the original order. */
    public void tick() {
        this.powerGen = 0;

        // Library.chargeItemsFromTE(slots, 5, power, maxPower), before the burn pass.
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeItemsFromTE(this.items, SLOT_BATTERY, this.power, this.getMaxPower());
        if (this.power != powerBeforeBattery) this.setChanged();

        if (this.burnTime <= 0) {
            ItemStack fuel = items.get(SLOT_FUEL);
            if (!fuel.isEmpty()) {
                int burn = BURN_MODULE.getBurnTime(fuel);
                if (burn > 0) {
                    addAsh(FireboxEntity.getAshFromFuel(fuel), burn);
                    processAshThresholds();

                    this.maxBurnTime = this.burnTime = burn;
                    ItemStack container = fuel.getCraftingRemainingItem();
                    fuel.shrink(1);
                    if (fuel.isEmpty()) items.set(SLOT_FUEL, container);
                    setChanged();
                }
            }
        } else if (this.power < MAX_POWER && this.isOn) {
            this.burnTime--;
            this.powerGen += POWER_PER_TICK;
            if (level.getGameTime() % 20 == 0) {
                PollutionHandler.pollute(level, this.worldPosition,
                        PollutionType.SOOT, PollutionSources.WOOD_BURNER_SOOT);
            }
        }

        this.power += this.powerGen;
        if (this.power > MAX_POWER) this.power = MAX_POWER;
    }

    /** TileEntityFireboxBase.getAshFromFuel result added to the matching counter. */
    protected void addAsh(AshType type, int amount) {
        switch (type) {
            case WOOD -> ashLevelWood += amount;
            case COAL -> ashLevelCoal += amount;
            case MISC -> ashLevelMisc += amount;
            default -> { }
        }
    }

    /** The original while loops: one ash item per full 2000 units, as long as the ash slot accepts it. */
    protected void processAshThresholds() {
        while (processAsh(ashLevelWood, AshType.WOOD, ASH_THRESHOLD)) ashLevelWood -= ASH_THRESHOLD;
        while (processAsh(ashLevelCoal, AshType.COAL, ASH_THRESHOLD)) ashLevelCoal -= ASH_THRESHOLD;
        while (processAsh(ashLevelMisc, AshType.MISC, ASH_THRESHOLD)) ashLevelMisc -= ASH_THRESHOLD;
    }

    /** TileEntityMachineWoodBurner.processAsh: fill the empty ash slot or grow the matching stack. */
    protected boolean processAsh(int level, AshType type, int threshold) {
        if (level < threshold) return false;

        ItemStack ash = new ItemStack(ashItem(type));
        ItemStack existing = items.get(SLOT_ASH);
        if (existing.isEmpty()) {
            items.set(SLOT_ASH, ash);
            return true;
        }
        if (existing.getCount() < existing.getMaxStackSize() && existing.is(ash.getItem())) {
            existing.grow(1);
            return true;
        }
        return false;
    }

    /** ModItems.powder_ash metadata -> the three ported ash items; FLY/SOOT are never returned by getAshFromFuel. */
    public static Item ashItem(AshType type) {
        return switch (type) {
            case WOOD -> HbmPort.ASH_WOOD.get();
            case COAL -> HbmPort.ASH_COAL.get();
            default -> HbmPort.ASH_MISC.get();
        };
    }

    /** IControlReceiver "toggle". */
    public void toggle() {
        this.isOn = !this.isOn;
        setChanged();
    }

    /** Opens the GUI counter of the original. */
    public void openInventory() {
        if (level != null && !level.isClientSide) playersUsing++;
    }

    public void closeInventory() {
        if (level != null && !level.isClientSide) playersUsing--;
    }

    public int playersUsing() { return playersUsing; }

    public ContainerData data() { return data; }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.machine_wood_burner"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new WoodBurnerMenu(id, inventory, this, data); }

    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int count) { ItemStack result = ContainerHelper.removeItem(items, slot, count); if (!result.isEmpty()) setChanged(); return result; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize()); setChanged(); }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { items.clear(); setChanged(); }

    /** TileEntityMachineWoodBurner.isItemValidForSlot: slot 0 only, and only if the module has a burn time. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot == SLOT_FUEL && BURN_MODULE.getBurnTime(stack) > 0; }
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_FUEL, SLOT_ASH}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == SLOT_ASH; }

    @Override public long getPower() { return power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return MAX_POWER; }

    @Override public boolean isLoaded() { return !unloaded && level != null && !isRemoved(); }
    @Override public void onChunkUnloaded() { super.onChunkUnloaded(); unloaded = true; }
    @Override public void setRemoved() { super.setRemoved(); unloaded = true; }
    @Override public void clearRemoved() { super.clearRemoved(); unloaded = false; }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, items);
        this.power = tag.getLong("power");
        this.burnTime = tag.getInt("burnTime");
        this.maxBurnTime = tag.getInt("maxBurnTime");
        this.isOn = tag.getBoolean("isOn");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putLong("power", power);
        tag.putInt("burnTime", burnTime);
        tag.putInt("maxBurnTime", maxBurnTime);
        tag.putBoolean("isOn", isOn);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) return handlers[side.ordinal()].cast();
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() { super.reviveCaps(); handlers = SidedInvWrapper.create(this, Direction.values()); }
    @Override public void invalidateCaps() { super.invalidateCaps(); for (LazyOptional<IItemHandlerModifiable> handler : handlers) handler.invalidate(); }
}
