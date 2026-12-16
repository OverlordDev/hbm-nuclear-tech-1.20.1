package com.hbm.port.machine.cyclotron;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import net.minecraft.ChatFormatting;

import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.tileport.MachinePorts;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.BlueprintItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.sound.LoopAudio;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachinePUREX} and its
 * {@code ModuleMachinePUREX}.
 *
 * <p>Values are the original ones: 13 slots (battery, blueprint, two upgrades, three item inputs,
 * six item outputs), three 24,000 mB input tanks and one 24,000 mB output tank, an energy buffer of
 * {@code max(power, maxPower, 1_000_000)} where a selected recipe raises {@code maxPower} to
 * {@code recipe.power * 100}, the original {@code speed}/{@code pow} upgrade formulas and the
 * original per-tick step {@code min(speed / duration, 1)}. The auto-switch groups of
 * {@code GenericRecipes} are reproduced from the recipe field, so a zirnox or PWR waste item in the
 * first input slot selects the matching recipe of the same group.</p>
 *
 * <p>Deviations, all documented in {@code merge/cyclotron/NOTES.md}:
 * {@code Library.chargeTEFromItems} is omitted because the port has no {@code IBatteryItem} API;
 * ports run through the faithful {@code TilePort} layer ({@code setupAllPorts} over the sixteen
 * {@code TilePortShapes.purex} definitions, {@code updatePortPIFIFO} every tick);
 * {@code networkPackNT} is replaced by {@link ContainerData}; the audio loop, the client animation,
 * the upgrade info provider and the redstone-over-radio interface are not ported.</p>
 */
public class PurexEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IEnergyReceiver, IPortManaged, IUpgradeInfoProvider {
    /** {@code public long maxPower = 1_000_000}. */
    public static final long BASE_MAX_POWER = 1_000_000L;
    /** {@code new FluidTank(Fluids.NONE, 24_000)}. */
    public static final int TANK_CAPACITY = 24_000;
    /** {@code super(13)}. */
    public static final int INVENTORY_SIZE = 13;
    public static final int TANK_COUNT = 4;

    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_BLUEPRINT = 1;
    public static final int SLOT_UPGRADE_SPEED = 2;
    public static final int SLOT_UPGRADE_POWER = 3;
    public static final int SLOT_ITEM_INPUT = 4;
    public static final int SLOT_ITEM_OUTPUT = 7;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_MAX_POWER_LOW = 2;
    public static final int DATA_MAX_POWER_HIGH = 3;
    public static final int DATA_TANK_FILL = 4;
    public static final int DATA_TANK_TYPE = 8;
    public static final int DATA_PROGRESS = 12;
    public static final int DATA_DID_PROCESS = 13;
    public static final int DATA_RECIPE_INDEX = 14;
    public static final int DATA_AVAILABLE_COUNT = 15;
    public static final int DATA_RESTRICTED = 16;
    public static final int DATA_COUNT = 17;

    /** {@code inputTanks}: three 24,000 mB tanks conformed to the recipe's fluid inputs. */
    public final HbmFluidTank[] inputTanks = {
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY)
    };
    /** {@code outputTanks}: one 24,000 mB tank conformed to the recipe's fluid output. */
    public final HbmFluidTank[] outputTanks = {new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY)};

    public long power;
    /** {@code setupAllPorts}/{@code updatePortPIFIFO} group. */
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] portDefs;
    public long maxPower = BASE_MAX_POWER;
    public double progress;
    public boolean didProcess;
    public boolean restrictedMode;

    /** Server loop state for the original {@code CHEMPLANT_LOOP} client loop. */
    public final LoopAudio loopAudio = new LoopAudio();
    private String recipe = "null";
    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            if (index == DATA_POWER_LOW) return ShortSync.low((int) Math.min(power, Integer.MAX_VALUE));
            if (index == DATA_POWER_HIGH) return ShortSync.high((int) Math.min(power, Integer.MAX_VALUE));
            if (index == DATA_MAX_POWER_LOW) return ShortSync.low((int) Math.min(maxPower, Integer.MAX_VALUE));
            if (index == DATA_MAX_POWER_HIGH) return ShortSync.high((int) Math.min(maxPower, Integer.MAX_VALUE));
            if (index >= DATA_TANK_FILL && index < DATA_TANK_FILL + TANK_COUNT) return tank(index - DATA_TANK_FILL).getFill();
            if (index >= DATA_TANK_TYPE && index < DATA_TANK_TYPE + TANK_COUNT) return tank(index - DATA_TANK_TYPE).getTankType().getId();
            if (index == DATA_PROGRESS) return (int) Math.round(progress * 1000D);
            if (index == DATA_DID_PROCESS) return didProcess ? 1 : 0;
            if (index == DATA_RECIPE_INDEX) return recipeIndex();
            if (index == DATA_AVAILABLE_COUNT) return availableRecipes().size();
            if (index == DATA_RESTRICTED) return restrictedMode ? 1 : 0;
            return 0;
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public PurexEntity(BlockPos pos, BlockState state) {
        super(CyclotronRegistration.MACHINE_PUREX_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PurexEntity purex) {
        purex.tick();
    }

    /** {@code TileEntityMachinePUREX.updateEntity}, server side, minus battery/ports/packets/audio. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.level instanceof ServerLevel serverLevel) {
            this.ports.setupAllPorts(getPortDefs());
            this.ports.updatePortPIFIFO(serverLevel);
        }

        if (this.maxPower <= 0) this.maxPower = BASE_MAX_POWER;

        PurexRecipe selected = getRecipe();
        if (selected != null) this.maxPower = selected.power() * 100L;
        this.maxPower = Math.max(Math.max(this.power, this.maxPower), BASE_MAX_POWER);

        // Library.chargeTEFromItems(slots, 0, power, maxPower), after the maxPower recompute.
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.maxPower);
        if (this.power != powerBeforeBattery) this.setChanged();

        double speed = 1D;
        double pow = 1D;
        speed += Math.min(upgradeLevel(UpgradeType.SPEED), 3) / 3D;
        speed += Math.min(upgradeLevel(UpgradeType.OVERDRIVE), 3);
        pow -= Math.min(upgradeLevel(UpgradeType.POWER), 3) * 0.25D;
        pow += Math.min(upgradeLevel(UpgradeType.SPEED), 3);
        pow += Math.min(upgradeLevel(UpgradeType.OVERDRIVE), 3) * 10D / 3D;

        if (update(speed, pow)) setChanged();
        this.loopAudio.tick(this.level, this.worldPosition, this.didProcess, LoopAudio.PUREX);
    }

    /** {@code ModuleMachineBase.update}. */
    private boolean update(double speed, double powerMultiplier) {
        PurexRecipe selected = getRecipe();
        boolean changed = setupTanks(selected);
        this.didProcess = false;

        if (selected != null && canProcess(selected, speed, powerMultiplier)) {
            process(selected, speed, powerMultiplier);
            this.didProcess = true;
            return true;
        }

        changed |= this.progress != 0D;
        this.progress = 0D;
        return changed;
    }

    /** {@code ModuleMachineBase.setupTanks}: conform tanks, reset the ones the recipe does not use. */
    private boolean setupTanks(@Nullable PurexRecipe selected) {
        if (selected == null) return false;
        boolean changed = false;
        for (int i = 0; i < inputTanks.length; i++) {
            PurexRecipe.FluidInput input = i < selected.fluidInputCount() ? selected.fluidInput(i) : null;
            changed |= conform(inputTanks[i], input == null ? null : input.fluid());
        }
        for (int i = 0; i < outputTanks.length; i++) {
            PurexRecipe.FluidOutput output = i < selected.fluidOutputCount() ? selected.fluidOutput(i) : null;
            changed |= conform(outputTanks[i], output == null ? null : output.fluid());
        }
        return changed;
    }

    private static boolean conform(HbmFluidTank tank, @Nullable HbmFluid fluid) {
        HbmFluid oldType = tank.getTankType();
        int oldFill = tank.getFill();
        if (fluid == null) tank.resetTank();
        else tank.setTankType(fluid);
        return tank.getTankType() != oldType || tank.getFill() != oldFill;
    }

    /** {@code ModuleMachineBase.canProcess}, including the automatic recipe switch. */
    public boolean canProcess(PurexRecipe selected, double speed, double powerMultiplier) {
        if (selected == null) return false;
        if (autoSwitch(selected)) return false;
        if (powerMultiplier != 1D && this.power < selected.power() * powerMultiplier) return false;
        if (powerMultiplier == 1D && this.power < selected.power()) return false;
        if (!hasInput(selected)) return false;
        return canFitOutput(selected);
    }

    /** {@code GenericRecipes.autoSwitchGroup}: swap to the recipe matching the first input item. */
    private boolean autoSwitch(PurexRecipe selected) {
        if (selected.autoSwitch() == null || this.level == null) return false;
        ItemStack stack = this.items.get(SLOT_ITEM_INPUT);
        if (stack.isEmpty()) return false;
        for (PurexRecipe next : PurexRecipes.group(this.level, selected.autoSwitch())) {
            if (next.name().equals(this.recipe)) continue;
            if (next.itemInputCount() == 0) continue;
            if (!next.itemInput(0).ingredient().test(stack)) continue;
            this.recipe = next.getId().toString();
            return true;
        }
        return false;
    }

    /** {@code ModuleMachineBase.hasInput}. */
    private boolean hasInput(PurexRecipe selected) {
        for (int i = 0; i < selected.itemInputCount(); i++) {
            ItemStack stack = this.items.get(SLOT_ITEM_INPUT + i);
            if (stack.getCount() < selected.itemInput(i).count()) return false;
            if (!selected.itemInput(i).ingredient().test(stack)) return false;
        }
        for (int i = 0; i < selected.fluidInputCount(); i++) {
            if (this.inputTanks[i].getFill() < selected.fluidInput(i).amount()) return false;
        }
        return true;
    }

    /** {@code ModuleMachineBase.canFitOutput}. */
    private boolean canFitOutput(PurexRecipe selected) {
        for (int i = 0; i < selected.itemOutputCount(); i++) {
            ItemStack existing = this.items.get(SLOT_ITEM_OUTPUT + i);
            if (existing.isEmpty()) continue;
            ItemStack single = selected.itemOutput(i).stack();
            if (!ItemStack.isSameItemSameTags(existing, single)) return false;
            if (existing.getCount() + single.getCount() > existing.getMaxStackSize()) return false;
        }
        for (int i = 0; i < selected.fluidOutputCount(); i++) {
            if (selected.fluidOutput(i).amount() + this.outputTanks[i].getFill() > this.outputTanks[i].getMaxFill()) return false;
        }
        return true;
    }

    /** {@code ModuleMachineBase.process}. */
    private void process(PurexRecipe selected, double speed, double powerMultiplier) {
        if (this.restrictedMode) speed *= 0.25;

        this.power -= powerMultiplier == 1D ? selected.power() : (long) (selected.power() * powerMultiplier);
        this.progress += Math.min(speed / selected.duration(), 1D);

        if (this.progress >= 1D) {
            consumeInput(selected);
            produce(selected);
            if (canProcess(selected, speed, powerMultiplier)) this.progress -= 1D;
            else this.progress = 0D;
        }
    }

    /** {@code ModuleMachineBase.consumeInput}. */
    private void consumeInput(PurexRecipe selected) {
        for (int i = 0; i < selected.itemInputCount(); i++) {
            ItemStack stack = this.items.get(SLOT_ITEM_INPUT + i);
            stack.shrink(selected.itemInput(i).count());
            if (stack.isEmpty()) this.items.set(SLOT_ITEM_INPUT + i, ItemStack.EMPTY);
        }
        for (int i = 0; i < selected.fluidInputCount(); i++) {
            this.inputTanks[i].setFill(this.inputTanks[i].getFill() - selected.fluidInput(i).amount());
        }
    }

    /** {@code ModuleMachineBase.produceItem} plus the fluid output. */
    private void produce(PurexRecipe selected) {
        for (int i = 0; i < selected.itemOutputCount(); i++) {
            ItemStack collapsed = selected.itemOutput(i).collapse(this.level.random);
            if (collapsed.isEmpty()) continue;
            ItemStack existing = this.items.get(SLOT_ITEM_OUTPUT + i);
            if (existing.isEmpty()) this.items.set(SLOT_ITEM_OUTPUT + i, collapsed);
            else existing.grow(collapsed.getCount());
        }
        for (int i = 0; i < selected.fluidOutputCount(); i++) {
            this.outputTanks[i].setFill(this.outputTanks[i].getFill() + selected.fluidOutput(i).amount());
        }
    }

    private int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE_SPEED, SLOT_UPGRADE_POWER);
        return this.upgradeManager.getLevel(type);
    }

    @Nullable public PurexRecipe getRecipe() { return PurexRecipes.byId(this.level, this.recipe); }

    public String getRecipeId() { return this.recipe; }

    /** {@code ModuleMachineBase.setRecipe}; {@code ror} enables the 0.25x speed penalty. */
    public void setRecipe(@Nullable String id, boolean ror) {
        this.recipe = id == null || id.isEmpty() ? "null" : id;
        this.restrictedMode = ror;
        setChanged();
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    public List<PurexRecipe> availableRecipes() { return PurexRecipes.all(this.level); }

    /** Index of the stored recipe in the deterministic available list, or -1. */
    public int recipeIndex() {
        if (this.level == null) return -1;
        List<PurexRecipe> available = availableRecipes();
        for (int i = 0; i < available.size(); i++) {
            if (available.get(i).getId().toString().equals(this.recipe)) return i;
        }
        return -1;
    }

    public void cycleRecipe(int direction) {
        if (this.level == null || this.level.isClientSide) return;
        List<PurexRecipe> available = availableRecipes();
        if (available.isEmpty()) {
            this.recipe = "null";
            this.progress = 0D;
            setChanged();
            return;
        }
        int index = recipeIndex();
        int next = index < 0 ? (direction >= 0 ? 0 : available.size() - 1) : Math.floorMod(index + direction, available.size());
        this.recipe = available.get(next).getId().toString();
        this.restrictedMode = false;
        this.progress = 0D;
        setChanged();
        this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 2);
    }

    public ContainerData data() { return this.data; }

    /** Tank by GUI index: 0..2 input, 3 output. */
    public HbmFluidTank tank(int index) { return index < 3 ? this.inputTanks[index] : this.outputTanks[index - 3]; }

    /// PORTS ///

    /** {@code getPorts()}: the sixteen {@code TilePortShapes.purex} definitions. */
    public List<CyclotronLayout.Port> getPorts() { return PurexLayout.ports(this.worldPosition); }

    /** The layout ports as {@code TilePort} definitions, cached like the original {@code cachedPorts}. */
    public PortDef[] getPortDefs() {
        if (this.portDefs == null) {
            List<CyclotronLayout.Port> layout = getPorts();
            this.portDefs = new PortDef[layout.size()];
            for (int i = 0; i < layout.size(); i++) {
                CyclotronLayout.Port port = layout.get(i);
                this.portDefs[i] = PortDef.make(port.pos(), port.directions().toArray(new Direction[0]));
            }
        }
        return this.portDefs;
    }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.machinePUREX"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new PurexMenu(id, inventory, this, this.data);
    }

    @Override public int getContainerSize() { return this.items.size(); }
    @Override public boolean isEmpty() { return this.items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return this.items.get(slot); }

    @Override public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(this.items, slot, count);
        if (!result.isEmpty()) setChanged();
        return result;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(this.items, slot); }

    @Override public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
        setChanged();
    }

    @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { this.items.clear(); setChanged(); }

    /** {@code getAccessibleSlotsFromSide}: the three item inputs and the six item outputs. */
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{4, 5, 6, 7, 8, 9, 10, 11, 12}; }

    /** {@code isItemValidForSlot}: battery, blueprint, the two upgrades and the recipe inputs. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_BATTERY) return true;
        if (slot == SLOT_BLUEPRINT) return stack.getItem() instanceof BlueprintItem;
        if (slot == SLOT_UPGRADE_SPEED || slot == SLOT_UPGRADE_POWER) return stack.getItem() instanceof MachineUpgradeItem;
        return isRecipeInputValid(slot, stack);
    }

    /** {@code ModuleMachineBase.isItemValid}, ignoring the stack size like the original. */
    private boolean isRecipeInputValid(int slot, ItemStack stack) {
        PurexRecipe selected = getRecipe();
        if (selected == null) return false;
        int index = slot - SLOT_ITEM_INPUT;
        if (index < 0 || index >= selected.itemInputCount()) return false;
        return selected.itemInput(index).ingredient().test(stack);
    }

    /** {@code ModuleMachineBase.isSlotClogged}. */
    private boolean isSlotClogged(int slot) {
        if (slot < SLOT_ITEM_INPUT || slot >= SLOT_ITEM_INPUT + 3) return false;
        ItemStack stack = this.items.get(slot);
        if (stack.isEmpty()) return false;
        return !isRecipeInputValid(slot, stack);
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }

    /** {@code canExtractItem}: the six outputs and any input slot clogged with a wrong item. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return (slot >= SLOT_ITEM_OUTPUT && slot < SLOT_ITEM_OUTPUT + 6) || isSlotClogged(slot);
    }

    /// FLUID AND POWER NETWORKS ///

    @Override public HbmFluidTank[] getAllTanks() {
        return new HbmFluidTank[]{this.inputTanks[0], this.inputTanks[1], this.inputTanks[2], this.outputTanks[0]};
    }

    @Override public HbmFluidTank[] getReceivingTanks() { return this.inputTanks; }
    @Override public HbmFluidTank[] getSendingTanks() { return this.outputTanks; }

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = Math.max(0L, Math.min(power, this.maxPower)); }
    @Override public long getMaxPower() { return this.maxPower; }

    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        destroyPorts();
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        this.loaded = false;
        destroyPorts();
        super.setRemoved();
    }

    private void destroyPorts() {
        if (this.level instanceof ServerLevel serverLevel) this.ports.destroyAllPorts(serverLevel);
    }

    /// NBT ///

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        for (int i = 0; i < 3; i++) this.inputTanks[i].readFromNBT(tag, "i" + i);
        this.outputTanks[0].readFromNBT(tag, "o0");
        this.power = tag.getLong("power");
        this.maxPower = tag.getLong("maxPower");
        this.progress = tag.getDouble("progress0");
        this.recipe = tag.getString("recipe0");
        this.restrictedMode = tag.getBoolean("restrictedMode");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        for (int i = 0; i < 3; i++) this.inputTanks[i].writeToNBT(tag, "i" + i);
        this.outputTanks[0].writeToNBT(tag, "o0");
        tag.putLong("power", this.power);
        tag.putLong("maxPower", this.maxPower);
        tag.putDouble("progress0", this.progress);
        tag.putString("recipe0", this.recipe);
        tag.putBoolean("restrictedMode", this.restrictedMode);
    }

    /** {@code getRenderBoundingBox}: the 5 x 5 x 5 volume around the core. */
    @Override public AABB getRenderBoundingBox() {
        return new AABB(this.worldPosition.getX() - 2, this.worldPosition.getY(), this.worldPosition.getZ() - 2,
                this.worldPosition.getX() + 3, this.worldPosition.getY() + 5, this.worldPosition.getZ() + 3);
    }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED || type == UpgradeType.POWER || type == UpgradeType.OVERDRIVE;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_purex"));
        if (type == UpgradeType.SPEED) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_SPEED, "+" + (level * 100 / 3) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "+" + (level * 50) + "%"));
        }
        if (type == UpgradeType.POWER) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "-" + (level * 25) + "%"));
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
