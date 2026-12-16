package com.hbm.port.machine.oil;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import net.minecraft.ChatFormatting;

import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.tileport.MachinePorts;
import com.hbm.port.tileport.PortDefs;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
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
 * Port of {@code com.hbm.tileentity.machine.oil.TileEntityMachineSolidifier}.
 *
 * <p>Values are the original ones: a 100,000 HE buffer, 250 HE per active tick, a 60 tick process
 * time, a 24,000 mB input tank, five slots (0 output, 1 battery, 2/3 upgrades, 4 fluid identifier)
 * and the original speed/power upgrade formulas. A fluid identifier in slot 4 retypes the tank, and
 * one solidification consumes the recipe's fluid amount and adds the recipe's item stack to the
 * output slot when progress reaches the process time.</p>
 *
 * <p>Deviations, all documented in {@code merge/liquefactor/NOTES.md}: the port has no
 * {@code IBatteryItem} API, so {@code Library.chargeTEFromItems} is omitted and the battery slot is
 * inert; the {@code TilePort} machinery is replaced by passive proxy parts; the GUI sync uses
 * {@link ContainerData}; the original TESR model is replaced by the {@code block_steel_machine}
 * cube; and the upgrade info panel/energy-control hooks are not ported.</p>
 */
public class SolidifierEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardReceiver, IEnergyReceiver, IFluidCopiable, IPortManaged, IUpgradeInfoProvider {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 1, worldPosition.getY(), worldPosition.getZ() - 1,
                worldPosition.getX() + 2, worldPosition.getY() + 4, worldPosition.getZ() + 2);
    }

    /** {@code maxPower}. */
    public static final long MAX_POWER = 100_000L;
    /** {@code usageBase}. */
    public static final int USAGE_BASE = 250;
    /** {@code processTimeBase}. */
    public static final int PROCESS_TIME_BASE = 60;
    /** {@code new FluidTank(Fluids.NONE, 24_000)}. */
    public static final int TANK_CAPACITY = 24_000;
    /** {@code super(5)}. */
    public static final int INVENTORY_SIZE = 5;
    public static final int SLOT_OUTPUT = 0;
    public static final int SLOT_BATTERY = 1;
    public static final int SLOT_UPGRADE_SPEED_POWER_A = 2;
    public static final int SLOT_UPGRADE_SPEED_POWER_B = 3;
    public static final int SLOT_FLUID_ID = 4;
    /** {@code getValidUpgrades()}: SPEED and POWER both cap at level 3. */
    public static final int MAX_UPGRADE_LEVEL = 3;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_PROGRESS = 2;
    public static final int DATA_PROCESS_TIME = 3;
    public static final int DATA_USAGE = 4;
    public static final int DATA_FILL_LOW = 5;
    public static final int DATA_FILL_HIGH = 6;
    public static final int DATA_TANK_TYPE = 7;
    public static final int DATA_COUNT = 8;

    /** {@code new FluidTank(Fluids.NONE, 24_000)}. */
    public final HbmFluidTank tank = new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY);
    private final HbmFluidTank[] tanks = {this.tank};

    public long power;
    public int usage;
    public int progress;
    public int processTime;
    private int syncedTankType = -1;
    private int syncedTankFill = -1;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_POWER_LOW -> (int) (power & 0xFFFFL);
                case DATA_POWER_HIGH -> (int) (power >>> 16);
                case DATA_PROGRESS -> progress;
                case DATA_PROCESS_TIME -> processTime;
                case DATA_USAGE -> usage;
                case DATA_FILL_LOW -> tank.getFill() & 0xFFFF;
                case DATA_FILL_HIGH -> tank.getFill() >>> 16;
                case DATA_TANK_TYPE -> tank.getTankType().getId();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public SolidifierEntity(BlockPos pos, BlockState state) {
        super(LiquefactorRegistration.MACHINE_SOLIDIFIER_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SolidifierEntity solidifier) {
        solidifier.tick();
    }
    /** {@code setupAllPorts}/{@code updatePortPIFIFO.} group. */
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] portDefs;

    /** Layout ports as {@code TilePort} definitions, cached like the original {@code cachedPorts}. */
    public PortDef[] getTilePorts() {
        if (this.portDefs == null) {
            this.portDefs = PortDefs.groupByCell(getPorts(), OilMachineLayout.Port::pos, OilMachineLayout.Port::side);
        }
        return this.portDefs;
    }


    /** {@code TileEntityMachineSolidifier.updateEntity}, server side, minus battery/ports/packets. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            this.ports.setupAllPorts(getTilePorts());
            this.ports.updatePortPIFIFO(serverLevel);
        }
        // Library.chargeTEFromItems(slots, 1, power, maxPower), after the port pass.
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.getMaxPower());
        if (this.power != powerBeforeBattery) this.setChanged();

        this.applyIdentifierSlot();
        this.applyUpgrades();

        if (this.canProcess()) this.process();
        else this.progress = 0;
        this.syncTankState();
    }

    /** Pushes the tank type/fill to the renderer client when it changed. */
    private void syncTankState() {
        int type = this.tank.getTankType().getId();
        int fill = this.tank.getFill();
        if (type != this.syncedTankType || fill != this.syncedTankFill) {
            this.syncedTankType = type;
            this.syncedTankFill = fill;
            if (this.level != null) {
                this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
            }
        }
    }

    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        this.tank.writeToNBT(tag, "tank");
        return tag;
    }

    @Override public void handleUpdateTag(CompoundTag tag) {
        this.tank.readFromNBT(tag, "tank");
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) this.handleUpdateTag(packet.getTag());
    }

    /** {@code tank.setType(4, slots)}: the identifier retypes the tank and voids its contents. */
    private void applyIdentifierSlot() {
        ItemStack stack = this.items.get(SLOT_FLUID_ID);
        if (stack.isEmpty() || !(stack.getItem() instanceof ItemFluidIdentifier)) return;
        HbmFluid type = ItemFluidIdentifier.getPrimary(stack);
        if (this.tank.getTankType() != type) this.tank.setTankType(type);
    }

    /** {@code UpgradeManagerNT.checkSlots(slots, 2, 3)} for the two upgrade types of this machine. */
    private void applyUpgrades() {
        int speed = this.upgradeLevel(UpgradeType.SPEED);
        int powerSaving = this.upgradeLevel(UpgradeType.POWER);
        this.processTime = PROCESS_TIME_BASE - (PROCESS_TIME_BASE / 4) * speed;
        this.usage = (USAGE_BASE + (USAGE_BASE * speed)) / (powerSaving + 1);
    }

    private int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE_SPEED_POWER_A, SLOT_UPGRADE_SPEED_POWER_B);
        return this.upgradeManager.getLevel(type);
    }

    /** {@code canProcess()}. */
    public boolean canProcess() {
        if (this.power < this.usage) return false;

        SolidificationRecipe recipe = SolidificationRecipes.find(this.level, this.tank.getTankType());
        if (recipe == null) return false;
        if (recipe.amount() > this.tank.getFill()) return false;

        ItemStack output = recipe.output();
        ItemStack existing = this.items.get(SLOT_OUTPUT);
        if (!existing.isEmpty()) {
            if (existing.getItem() != output.getItem()) return false;
            if (existing.getDamageValue() != output.getDamageValue()) return false;
            if (existing.getCount() + output.getCount() > existing.getMaxStackSize()) return false;
        }
        return true;
    }

    /** {@code process()}. */
    public void process() {
        this.power -= this.usage;
        this.progress++;

        if (this.progress >= this.processTime) {
            SolidificationRecipe recipe = SolidificationRecipes.find(this.level, this.tank.getTankType());
            if (recipe == null) {
                this.progress = 0;
                return;
            }
            this.tank.setFill(this.tank.getFill() - recipe.amount());
            ItemStack produced = recipe.output();
            ItemStack existing = this.items.get(SLOT_OUTPUT);
            if (existing.isEmpty()) this.items.set(SLOT_OUTPUT, produced);
            else existing.grow(produced.getCount());
            this.progress = 0;
            this.setChanged();
        }
    }

    /// PORTS ///

    /** {@code getPorts()}: the same six {@code TilePortShapes.liquefactor} cells. */
    public List<OilMachineLayout.Port> getPorts() {
        return OilMachineLayout.ports(this.worldPosition);
    }

    public ContainerData data() { return this.data; }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.machineSolidifier"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new SolidifierMenu(id, inventory, this, this.data);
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

    @Override public boolean stillValid(Player player) { return net.minecraft.world.Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_OUTPUT}; }

    /** {@code isItemValidForSlot}: 2/3 accept upgrades, 4 accepts a fluid identifier. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_BATTERY) return BatterySlots.isBatteryItem(stack);
        if (slot == SLOT_UPGRADE_SPEED_POWER_A || slot == SLOT_UPGRADE_SPEED_POWER_B) return stack.getItem() instanceof MachineUpgradeItem;
        if (slot == SLOT_FLUID_ID) return stack.getItem() instanceof ItemFluidIdentifier;
        return false;
    }

    /** {@code canInsertItem} is {@code isItemValidForSlot}, so slot 0 never accepts items. */
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return false; }

    /** {@code canExtractItem}: only the output slot leaves the machine. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == SLOT_OUTPUT; }

    /// FLUID AND POWER NETWORKS ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return this.tanks; }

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

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.tank.readFromNBT(tag, "tank");
        this.power = tag.getLong("power");
        this.progress = tag.getInt("progress");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        this.tank.writeToNBT(tag, "tank");
        tag.putLong("power", this.power);
        tag.putInt("progress", this.progress);
    }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED || type == UpgradeType.POWER;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_solidifier"));
        if (type == UpgradeType.SPEED) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "-" + (level * 25) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "+" + (level * 100) + "%"));
        }
        if (type == UpgradeType.POWER) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "-" + (100 - 100 / (level + 1)) + "%"));
        }
    }

    @Override public HashMap<UpgradeType, Integer> getValidUpgrades() {
        HashMap<UpgradeType, Integer> upgrades = new HashMap<>();
        upgrades.put(UpgradeType.SPEED, 3);
        upgrades.put(UpgradeType.POWER, 3);
        return upgrades;
    }

}
