package com.hbm.port.machine.workshop;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import java.util.List;
import net.minecraft.ChatFormatting;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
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
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code TileEntityMachineSolderingStation}.
 *
 * <p>Values are the original ones: eleven slots (three toppings, two PCBs, one solder, one
 * output, battery, fluid identifier and two upgrades), an 8,000 mB {@code NONE} tank, the 2,000 HE
 * base buffer and the original per-tick {@code progress += 1 + overdrive} step. Speed, power and
 * overdrive use the exact original formulas
 * {@code processTime = duration - duration * speed / 6 + duration * power / 3},
 * {@code consumption = (consumption + consumption * speed - consumption * power / 6) * 2^overdrive}
 * and {@code maxPower = max(consumption * 20, power)}. A missing recipe resets the progress and
 * reports the original 100 HE / 2,000 HE idle values.</p>
 *
 * <p>Not ported, documented in {@code merge/workshops/NOTES.md}:
 * {@code Library.chargeTEFromItems} because the port has no {@code IBatteryItem} API, the
 * {@code TilePort}/{@code setupAllPorts} system (replaced by the four proxy cells), the upgrade
 * slot sound, the recipe output display packet, the collision-prevention toggle (no control
 * packet; the field defaults to false and is still read/written), the client particle packet,
 * the TESR and the upgrade info provider.</p>
 */
public class SolderingStationEntity extends BlockEntity implements WorldlyContainer, MenuProvider,
        IFluidStandardReceiver, IEnergyReceiver, IFluidCopiable, IUpgradeInfoProvider {
    /** The model reaches outside the core cell. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    /** {@code new FluidTank(Fluids.NONE, 8_000)}. */
    public static final int TANK_CAPACITY = 8_000;
    /** {@code maxPower = 2_000} before the first tick. */
    public static final long BASE_MAX_POWER = 2_000L;
    /** {@code super(11)}. */
    public static final int INVENTORY_SIZE = 11;

    public static final int SLOT_TOPPING_1 = 0;
    public static final int SLOT_TOPPING_2 = 1;
    public static final int SLOT_TOPPING_3 = 2;
    public static final int SLOT_PCB_1 = 3;
    public static final int SLOT_PCB_2 = 4;
    public static final int SLOT_SOLDER = 5;
    public static final int SLOT_OUTPUT = 6;
    public static final int SLOT_BATTERY = 7;
    public static final int SLOT_FLUID_ID = 8;
    public static final int SLOT_UPGRADE_SPEED = 9;
    public static final int SLOT_UPGRADE_POWER = 10;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_MAX_POWER_LOW = 2;
    public static final int DATA_MAX_POWER_HIGH = 3;
    public static final int DATA_CONSUMPTION_LOW = 4;
    public static final int DATA_CONSUMPTION_HIGH = 5;
    public static final int DATA_PROGRESS = 6;
    public static final int DATA_PROCESS_TIME = 7;
    public static final int DATA_TANK_FILL = 8;
    public static final int DATA_TANK_TYPE = 9;
    public static final int DATA_COLLISION = 10;
    public static final int DATA_UPGRADE_BASE = 11;
    public static final int DATA_COUNT = DATA_UPGRADE_BASE + UpgradeType.values().length;

    public long power;
    public long maxPower = BASE_MAX_POWER;
    public long consumption;
    public int progress;
    public int processTime = 1;
    public boolean collisionPrevention = false;
    public final HbmFluidTank tank = new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY);

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private boolean loaded = true;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_POWER_LOW -> ShortSync.low((int) Math.min(power, Integer.MAX_VALUE));
                case DATA_POWER_HIGH -> ShortSync.high((int) Math.min(power, Integer.MAX_VALUE));
                case DATA_MAX_POWER_LOW -> ShortSync.low((int) Math.min(maxPower, Integer.MAX_VALUE));
                case DATA_MAX_POWER_HIGH -> ShortSync.high((int) Math.min(maxPower, Integer.MAX_VALUE));
                case DATA_CONSUMPTION_LOW -> ShortSync.low((int) Math.min(consumption, Integer.MAX_VALUE));
                case DATA_CONSUMPTION_HIGH -> ShortSync.high((int) Math.min(consumption, Integer.MAX_VALUE));
                case DATA_PROGRESS -> progress;
                case DATA_PROCESS_TIME -> processTime;
                case DATA_TANK_FILL -> tank.getFill();
                case DATA_TANK_TYPE -> tank.getTankType().getId();
                case DATA_COLLISION -> collisionPrevention ? 1 : 0;
                default -> index >= DATA_UPGRADE_BASE && index < DATA_COUNT
                        ? IUpgradeInfoProvider.infoLevels(SolderingStationEntity.this)[index - DATA_UPGRADE_BASE] : 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public SolderingStationEntity(BlockPos pos, BlockState state) {
        super(WorkshopRegistration.SOLDERING_STATION_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SolderingStationEntity station) {
        station.tick();
    }

    /** {@code TileEntityMachineSolderingStation.updateEntity}, server side, minus battery/ports/packets. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        // Library.chargeTEFromItems(slots, 7, this.getPower(), this.getMaxPower()), before the recipe pass.
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.getPower(), this.getMaxPower());
        boolean changed = this.power != powerBeforeBattery;
        changed |= this.applyIdentifierSlot();
        SolderingRecipe recipe = this.getRecipe();
        int speedLevel = this.upgradeLevel(UpgradeType.SPEED);
        int powerLevel = this.upgradeLevel(UpgradeType.POWER);
        int overdriveLevel = this.upgradeLevel(UpgradeType.OVERDRIVE);
        long intendedMaxPower;

        if (recipe != null) {
            int newProcessTime = recipe.duration() - recipe.duration() * speedLevel / 6 + recipe.duration() * powerLevel / 3;
            long newConsumption = recipe.consumption() + recipe.consumption() * speedLevel - recipe.consumption() * powerLevel / 6;
            newConsumption *= (long) Math.pow(2, overdriveLevel);
            changed |= newProcessTime != this.processTime || newConsumption != this.consumption;
            this.processTime = newProcessTime;
            this.consumption = newConsumption;
            intendedMaxPower = this.consumption * 20;

            if (this.canProcess(recipe)) {
                this.progress += 1 + overdriveLevel;
                this.power -= this.consumption;
                changed = true;

                if (this.progress >= this.processTime) {
                    this.progress = 0;
                    recipe.consume(this);
                    if (recipe.fluid() != null) this.tank.setFill(this.tank.getFill() - recipe.fluidAmount());

                    ItemStack output = this.items.get(SLOT_OUTPUT);
                    if (output.isEmpty()) {
                        this.items.set(SLOT_OUTPUT, recipe.output());
                    } else {
                        output.grow(recipe.output().getCount());
                    }
                    this.setChanged();
                }
            } else {
                changed |= this.progress != 0;
                this.progress = 0;
            }
        } else {
            changed |= this.progress != 0 || this.consumption != 100L;
            this.progress = 0;
            this.consumption = 100L;
            intendedMaxPower = 2_000L;
        }

        long newMaxPower = Math.max(intendedMaxPower, this.power);
        changed |= newMaxPower != this.maxPower;
        this.maxPower = newMaxPower;
        if (changed) this.setChanged();
    }

    /** {@code tank.setType(8, slots)}: a fluid identifier in slot 8 retypes the tank in place. */
    private boolean applyIdentifierSlot() {
        ItemStack identifier = this.items.get(SLOT_FLUID_ID);
        if (identifier.isEmpty() || !(identifier.getItem() instanceof ItemFluidIdentifier)) return false;
        HbmFluid type = ItemFluidIdentifier.getPrimary(identifier);
        if (this.tank.getTankType() == type) return false;
        this.tank.setTankType(type);
        return true;
    }

    /** {@code SolderingRecipes.find(getRecipe())}. */
    @Nullable
    public SolderingRecipe getRecipe() {
        return SolderingRecipes.find(this.level, this.items.get(SLOT_TOPPING_1), this.items.get(SLOT_TOPPING_2),
                this.items.get(SLOT_TOPPING_3), this.items.get(SLOT_PCB_1), this.items.get(SLOT_PCB_2),
                this.items.get(SLOT_SOLDER));
    }

    /** {@code canProcess}: power, optional fluid type/amount, collision guard and output space. */
    public boolean canProcess(SolderingRecipe recipe) {
        if (this.power < this.consumption) return false;

        if (recipe.fluid() != null) {
            if (this.tank.getTankType() != recipe.fluid()) return false;
            if (this.tank.getFill() < recipe.fluidAmount()) return false;
        }

        if (this.collisionPrevention && recipe.fluid() == null && this.tank.getFill() > 0) return false;

        ItemStack output = this.items.get(SLOT_OUTPUT);
        if (!output.isEmpty()) {
            if (!ItemStack.isSameItemSameTags(output, recipe.output())) return false;
            if (output.getCount() + recipe.output().getCount() > output.getMaxStackSize()) return false;
        }

        return true;
    }

    /** {@code UpgradeManagerNT.checkSlots}: levels are summed per type and capped at three. */
    public int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE_SPEED, SLOT_UPGRADE_POWER);
        return this.upgradeManager.getLevel(type);
    }

    public ContainerData data() { return this.data; }

    public HbmFluidTank getTank() { return this.tank; }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.machineSolderingStation"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new SolderingStationMenu(id, inventory, this, this.data);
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

    /** {@code getAccessibleSlotsFromSide}: slots 0..6 on every side. */
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{0, 1, 2, 3, 4, 5, 6}; }

    /**
     * {@code isItemValidForSlot}: the three input groups accept only items of their recipe pool
     * and never two equal stacks in the same group; the battery, identifier, upgrades and output
     * return false, exactly like the original.
     */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot < 3) return this.validForGroup(SolderingRecipes.GROUP_TOPPINGS, slot, 0, 3, stack);
        if (slot < 5) return this.validForGroup(SolderingRecipes.GROUP_PCB, slot, 3, 5, stack);
        if (slot < 6) return this.validForGroup(SolderingRecipes.GROUP_SOLDER, slot, 5, 6, stack);
        return false;
    }

    private boolean validForGroup(int group, int slot, int firstSlot, int lastSlotExclusive, ItemStack stack) {
        for (int i = firstSlot; i < lastSlotExclusive; i++) {
            if (i != slot && !this.items.get(i).isEmpty() && ItemStack.isSameItem(this.items.get(i), stack)) return false;
        }
        return SolderingRecipes.matchesGroup(this.level, group, stack);
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return this.canPlaceItem(slot, stack);
    }

    /** {@code canExtractItem}: the output slot only. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == SLOT_OUTPUT; }

    /// FLUID AND POWER NETWORKS ///

    @Override public HbmFluidTank[] getAllTanks() { return new HbmFluidTank[]{this.tank}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tank}; }

    @Override public long getPower() { return Math.max(Math.min(this.power, this.maxPower), 0L); }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return this.maxPower; }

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
        this.power = tag.getLong("power");
        this.maxPower = tag.getLong("maxPower");
        this.progress = tag.getInt("progress");
        this.processTime = tag.getInt("processTime");
        this.collisionPrevention = tag.getBoolean("collisionPrevention");
        this.tank.readFromNBT(tag, "t");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putLong("power", this.power);
        tag.putLong("maxPower", this.maxPower);
        tag.putInt("progress", this.progress);
        tag.putInt("processTime", this.processTime);
        tag.putBoolean("collisionPrevention", this.collisionPrevention);
        this.tank.writeToNBT(tag, "t");
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!this.remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) return this.handlers[side.ordinal()].cast();
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() {
        super.reviveCaps();
        this.handlers = SidedInvWrapper.create(this, Direction.values());
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<IItemHandlerModifiable> handler : this.handlers) handler.invalidate();
    }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED || type == UpgradeType.POWER || type == UpgradeType.OVERDRIVE;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_soldering_station"));
        if (type == UpgradeType.SPEED) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "-" + (level * 100 / 6) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "+" + (level * 100) + "%"));
        }
        if (type == UpgradeType.POWER) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "-" + (level * 100 / 6) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "+" + (level * 100 / 3) + "%"));
        }
        if (type == UpgradeType.OVERDRIVE) {
            info.add(IUpgradeInfoProvider.blinkYes());
        }
    }

    @Override public HashMap<UpgradeType, Integer> getValidUpgrades() {
        HashMap<UpgradeType, Integer> upgrades = new HashMap<>();
        upgrades.put(UpgradeType.SPEED, 3);
        upgrades.put(UpgradeType.POWER, 3);
        upgrades.put(UpgradeType.OVERDRIVE, 3);
        return upgrades;
    }

}
