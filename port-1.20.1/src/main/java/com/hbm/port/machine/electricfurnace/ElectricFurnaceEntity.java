package com.hbm.port.machine.electricfurnace;

import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import java.util.List;
import net.minecraft.ChatFormatting;

import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.tileport.MachinePorts;
import com.hbm.port.tileport.TilePortShapes;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.machine.ShortSync;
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
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code TileEntityMachineElectricFurnace}. The power port subscription of the original
 * (Nodespace/PowerNetMK2 in-world cables) is not part of this port; the block entity is a plain
 * {@link IEnergyReceiver} that an external {@code PowerNet} can drive.
 */
public class ElectricFurnaceEntity extends BlockEntity implements IEnergyReceiver, WorldlyContainer, MenuProvider, IPortManaged, IUpgradeInfoProvider {
    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_INPUT = 1;
    public static final int SLOT_OUTPUT = 2;
    public static final int SLOT_UPGRADE = 3;
    public static final long MAX_POWER = 100_000L;
    public static final int MAX_PROGRESS = 100;
    public static final int CONSUMPTION = 50;
    /** Original slots_io = {0, 1, 2}; the upgrade slot is not automation-accessible. */
    private static final int[] SLOTS_IO = {SLOT_BATTERY, SLOT_INPUT, SLOT_OUTPUT};

    private final NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private long power;
    private int progress;
    /** Original runtime-only cooldown; writeToNBT did not store it, so neither do we. */
    private int cooldown;
    /** Effective maxProgress/consumption of the last tick, after upgrades (original fields). */
    public int maxProgressEff = MAX_PROGRESS;
    public int consumptionEff = CONSUMPTION;
    /** Cached working state, mirroring the block's LIT property for menu sync. */
    private boolean lit;
    private boolean loaded = true;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            int p = (int) Math.max(0L, Math.min(power, MAX_POWER));
            return switch (index) {
                case 0 -> ShortSync.low(p);
                case 1 -> ShortSync.high(p);
                case 2 -> progress;
                case 3 -> maxProgressEff;
                case 4 -> consumptionEff;
                case 5 -> lit ? 1 : 0;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return 6; }
    };

    public ElectricFurnaceEntity(BlockPos pos, BlockState state) { super(ElectricFurnaceRegistration.ELECTRIC_FURNACE_ENTITY.get(), pos, state); }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.electric_furnace"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new ElectricFurnaceMenu(id, inventory, this, data); }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ElectricFurnaceEntity furnace) { furnace.tick(level, pos, state); }

    /** {@code setupPowerPorts(getPorts())} group; {@code getPorts()} is {@code TilePortShapes.around}. */
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] cachedPorts;

    public PortDef[] getPorts() {
        if (this.cachedPorts == null) this.cachedPorts = TilePortShapes.around(this.worldPosition);
        return this.cachedPorts;
    }

    /** Original updateEntity body; battery charging is not ported, upgrades are (slot 3). */
    public void tick(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide) return;

        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            this.ports.setupPowerPorts(getPorts());
            this.ports.updateAllPorts(serverLevel);
            this.ports.receivePower(serverLevel);
        }
        boolean wasLit = state.getValue(ElectricFurnaceBlock.LIT);

        if (cooldown > 0) cooldown--;

        // Library.chargeTEFromItems(slots, 0, power, maxPower).
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.getMaxPower());
        boolean batteryChanged = this.power != powerBeforeBattery;

        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE, SLOT_UPGRADE);
        int speedLevel = this.upgradeManager.getLevel(UpgradeType.SPEED);
        int powerLevel = this.upgradeManager.getLevel(UpgradeType.POWER);
        int maxProgress = MAX_PROGRESS - speedLevel * 25 + powerLevel * 10;
        int consumption = CONSUMPTION + speedLevel * 50 - powerLevel * 15;
        this.maxProgressEff = maxProgress;
        this.consumptionEff = consumption;

        if (!hasPower()) cooldown = 20;

        if (hasPower() && canProcess()) {
            progress++;
            power -= consumption;
            if (level.getGameTime() % 20 == 0) {
                PollutionHandler.pollute(level, pos, PollutionType.SOOT, PollutionSources.ELECTRIC_FURNACE_SOOT);
            }

            if (progress >= maxProgress) {
                progress = 0;
                processItem();
            }
        } else {
            progress = 0;
        }

        boolean working = isLit();
        this.lit = working;
        if (working != wasLit) level.setBlock(pos, state.setValue(ElectricFurnaceBlock.LIT, working), 3);
        if (working || wasLit || batteryChanged) setChanged();
    }

    /** Original canProcess including the cooldown gate and the output stack rules. */
    public boolean canProcess() {
        ItemStack input = items.get(SLOT_INPUT);
        if (input.isEmpty() || cooldown > 0) return false;
        ItemStack result = smeltingResult(input);
        if (result == null) return false;
        ItemStack output = items.get(SLOT_OUTPUT);
        if (output.isEmpty()) return true;
        if (!ItemStack.isSameItem(output, result)) return false;
        if (output.getCount() < getMaxStackSize() && output.getCount() < output.getMaxStackSize()) return true;
        return output.getCount() < result.getMaxStackSize();
    }

    /** Original processItem: copy the vanilla smelting result and consume one input. */
    private void processItem() {
        if (!canProcess()) return;
        ItemStack result = smeltingResult(items.get(SLOT_INPUT));
        if (result == null) return;
        ItemStack output = items.get(SLOT_OUTPUT);
        if (output.isEmpty()) items.set(SLOT_OUTPUT, result.copy());
        else if (ItemStack.isSameItem(output, result)) output.grow(result.getCount());

        ItemStack input = items.get(SLOT_INPUT);
        input.shrink(1);
        if (input.isEmpty()) items.set(SLOT_INPUT, ItemStack.EMPTY);
        setChanged();
    }

    @Nullable private ItemStack smeltingResult(ItemStack stack) {
        if (level == null || stack.isEmpty()) return null;
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SimpleContainer(stack), level)
                .map(recipe -> recipe.getResultItem(level.registryAccess()))
                .filter(result -> !result.isEmpty())
                .orElse(null);
    }

    public int getProgressScaled(int scale) { return progress * scale / MAX_PROGRESS; }
    public long getPowerScaled(long scale) { return power * scale / MAX_POWER; }
    public boolean hasPower() { return power >= consumptionEff; }
    public boolean isProcessing() { return progress > 0; }
    private boolean isLit() { return progress > 0 || (hasPower() && canProcess()); }

    public ContainerData data() { return data; }
    public int progress() { return progress; }
    public int cooldown() { return cooldown; }
    public int maxProgress() { return maxProgressEff; }
    public int consumption() { return consumptionEff; }

    @Override public long getPower() { return power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return MAX_POWER; }

    @Override public boolean isLoaded() { return loaded && !isRemoved() && level != null; }
    @Override public void onChunkUnloaded() { loaded = false; destroyPorts(); super.onChunkUnloaded(); }
    @Override public void setRemoved() { loaded = false; destroyPorts(); super.setRemoved(); }

    private void destroyPorts() {
        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) this.ports.destroyAllPorts(serverLevel);
    }

    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int count) { ItemStack result = ContainerHelper.removeItem(items, slot, count); if (!result.isEmpty()) setChanged(); return result; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize()); setChanged(); }
    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { items.clear(); setChanged(); }

    /** Original isItemValidForSlot: slot 0 required IBatteryItem (not ported), slot 1 must smelt, slot 3 accepts upgrades. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_BATTERY) return BatterySlots.isBatteryItem(stack);
        if (slot == SLOT_UPGRADE) return stack.getItem() instanceof com.hbm.port.machine.assembly.MachineUpgradeItem;
        return slot == SLOT_INPUT && smeltingResult(stack) != null;
    }

    @Override public int[] getSlotsForFace(Direction side) { return SLOTS_IO; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == SLOT_OUTPUT; }

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, items);
        power = tag.getLong("power");
        progress = tag.getInt("progress");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, items);
        tag.putLong("power", power);
        tag.putInt("progress", progress);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER)
            return handlers[side == Direction.UP ? 0 : side == Direction.DOWN ? 1 : 2].cast();
        return super.getCapability(capability, side);
    }

    @Override public void reviveCaps() { super.reviveCaps(); loaded = true; handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH); }
    @Override public void invalidateCaps() { super.invalidateCaps(); for (LazyOptional<IItemHandlerModifiable> handler : handlers) handler.invalidate(); }
    /** UpgradeManagerNT.getLevel over slots SLOT_UPGRADE..SLOT_UPGRADE. */
    public int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE, SLOT_UPGRADE);
        return this.upgradeManager.getLevel(type);
    }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED || type == UpgradeType.POWER;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_electric_furnace"));
        if (type == UpgradeType.SPEED) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "-" + (level * 25) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "+" + (level * 100) + "%"));
        }
        if (type == UpgradeType.POWER) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "-" + (level * 30) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "+" + (level * 10) + "%"));
        }
    }

    @Override public HashMap<UpgradeType, Integer> getValidUpgrades() {
        HashMap<UpgradeType, Integer> upgrades = new HashMap<>();
        upgrades.put(UpgradeType.SPEED, 3);
        upgrades.put(UpgradeType.POWER, 3);
        return upgrades;
    }

}
