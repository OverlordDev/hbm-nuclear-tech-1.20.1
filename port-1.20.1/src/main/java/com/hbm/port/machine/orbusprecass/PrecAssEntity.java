package com.hbm.port.machine.orbusprecass;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import net.minecraft.ChatFormatting;

import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.tileport.MachinePorts;
import com.hbm.port.tileport.TilePortShapes;

import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code TileEntityMachinePrecAss}: 22 slots (battery, blueprint, two upgrades, nine item
 * inputs at 4..12 and nine item outputs at 13..21), a 4,000 mB input and output tank, a 100,000 HE
 * base buffer that grows to {@code recipe.power * 100}, the original per-tick power draw and the
 * original speed/power/overdrive upgrade maths.
 *
 * <p>The original drives the recipe through {@code ModuleMachinePrecAss}; this port keeps the same
 * {@code ModuleMachineBase} steps inline: the pool gate on the blueprint slot, {@code setupTanks}
 * (including the "twice the recipe fill, at least 4,000" resize), {@code canProcess},
 * {@code process} with {@code min(speed / duration, 1)} progress per tick, and the consumption and
 * production helpers. Battery item charging ({@code Library.chargeTEFromItems}) is not ported
 * because the port has no {@code IBatteryItem}, so slot 0 stays inert like in the other machines.</p>
 *
 * <p>The client-side ring/arm/striker animation state is ported ({@link #clientTick()}),
 * driven by the synced {@code didProcess} flag exactly like the original client branch.</p>
 */
public class PrecAssEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IEnergyReceiver, IPortManaged, IUpgradeInfoProvider {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 1, worldPosition.getY(), worldPosition.getZ() - 1,
                worldPosition.getX() + 2, worldPosition.getY() + 3, worldPosition.getZ() + 2);
    }

    public static final long BASE_MAX_POWER = 100_000L;
    public static final int TANK_CAPACITY = 4_000;
    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_BLUEPRINT = 1;
    public static final int SLOT_UPGRADE_SPEED = 2;
    public static final int SLOT_UPGRADE_POWER = 3;
    public static final int SLOT_ITEM_INPUT = 4;
    public static final int INPUT_COUNT = 9;
    public static final int SLOT_ITEM_OUTPUT = 13;
    public static final int OUTPUT_COUNT = 9;
    public static final int INVENTORY_SIZE = 22;
    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_PROGRESS = 2;
    public static final int DATA_DID_PROCESS = 3;
    public static final int DATA_MAX_POWER_LOW = 4;
    public static final int DATA_MAX_POWER_HIGH = 5;
    public static final int DATA_RECIPE_INDEX = 6;
    public static final int DATA_AVAILABLE_COUNT = 7;
    public static final int DATA_RESTRICTED = 8;
    public static final int DATA_INPUT_FILL = 9;
    public static final int DATA_INPUT_TYPE = 10;
    public static final int DATA_OUTPUT_FILL = 11;
    public static final int DATA_OUTPUT_TYPE = 12;
    public static final int DATA_COUNT = 13;
    /** {@code getAccessibleSlotsFromSide}: every recipe input and output slot. */
    private static final int[] SLOTS_IO = {4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21};

    public final HbmFluidTank inputTank = new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY);
    public final HbmFluidTank outputTank = new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY);
    private final HbmFluidTank[] inputTanks = {this.inputTank};
    private final HbmFluidTank[] outputTanks = {this.outputTank};
    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    public long power;
    public long maxPower = BASE_MAX_POWER;
    public double progress;
    public boolean didProcess;
    /** Server loop state for the original {@code block.motor} client loop. */
    public final LoopAudio loopAudio = new LoopAudio();
    /* Original TileEntityMachinePrecAss client animation state (RenderPrecAss). */
    public boolean frame;
    public double prevRing;
    public double ring;
    public double ringSpeed;
    public double ringTarget;
    public int ringDelay;
    public double[] armAngles = new double[] {45, -15, -5};
    public double[] prevArmAngles = new double[] {45, -15, -5};
    public double[] strikers = new double[4];
    public double[] prevStrikers = new double[4];
    public boolean[] strikerDir = new boolean[4];
    protected int strikerIndex;
    protected int strikerDelay;
    public double[] NULL_POSITION = new double[] {45, -30, 45};
    public double[] WORKING_POSITION = new double[] {45, -15, -5};
    private String recipe = "null";
    private boolean restrictedMode;
    private boolean loaded = true;
    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_POWER_LOW -> ShortSync.low((int) Math.min(PrecAssEntity.this.power, Integer.MAX_VALUE));
                case DATA_POWER_HIGH -> ShortSync.high((int) Math.min(PrecAssEntity.this.power, Integer.MAX_VALUE));
                case DATA_PROGRESS -> (int) Math.round(PrecAssEntity.this.progress * 1000D);
                case DATA_DID_PROCESS -> PrecAssEntity.this.didProcess ? 1 : 0;
                case DATA_MAX_POWER_LOW -> ShortSync.low((int) Math.min(PrecAssEntity.this.maxPower, Integer.MAX_VALUE));
                case DATA_MAX_POWER_HIGH -> ShortSync.high((int) Math.min(PrecAssEntity.this.maxPower, Integer.MAX_VALUE));
                case DATA_RECIPE_INDEX -> PrecAssEntity.this.recipeIndex();
                case DATA_AVAILABLE_COUNT -> PrecAssEntity.this.availableRecipes().size();
                case DATA_RESTRICTED -> PrecAssEntity.this.restrictedMode ? 1 : 0;
                case DATA_INPUT_FILL -> PrecAssEntity.this.inputTank.getFill();
                case DATA_INPUT_TYPE -> PrecAssEntity.this.inputTank.getTankType().getId();
                case DATA_OUTPUT_FILL -> PrecAssEntity.this.outputTank.getFill();
                case DATA_OUTPUT_TYPE -> PrecAssEntity.this.outputTank.getTankType().getId();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public PrecAssEntity(BlockPos pos, BlockState state) { super(OrbusPrecassRegistration.PRECASS_ENTITY.get(), pos, state); }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PrecAssEntity precAss) { precAss.tick(); }
    /** {@code setupAllPorts}/{@code updatePortPIFIFO.} group. */
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] portDefs;

    /** Layout ports as {@code TilePort} definitions, cached like the original {@code cachedPorts}. */
    public PortDef[] getTilePorts() {
        if (this.portDefs == null) {
            this.portDefs = TilePortShapes.assembler(this.worldPosition);
        }
        return this.portDefs;
    }


    /** {@code TileEntityMachinePrecAss.updateEntity}, server side, minus battery/audio/packets. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            this.ports.setupAllPorts(getTilePorts());
            this.ports.updatePortPIFIFO(serverLevel);
        }
        if (this.maxPower <= 0) this.maxPower = 1_000_000L;

        PrecAssRecipe selected = this.getRecipe();
        if (selected != null) this.maxPower = selected.power() * 100L;
        this.maxPower = Math.max(Math.max(this.power, this.maxPower), BASE_MAX_POWER);

        // Library.chargeTEFromItems(slots, 0, power, maxPower), after the maxPower recompute.
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.maxPower);
        if (this.power != powerBeforeBattery) this.setChanged();

        double speed = 1D;
        double pow = 1D;
        speed += Math.min(this.upgradeLevel(UpgradeType.SPEED), 3) / 3D;
        speed += Math.min(this.upgradeLevel(UpgradeType.OVERDRIVE), 3);
        pow -= Math.min(this.upgradeLevel(UpgradeType.POWER), 3) * 0.25D;
        pow += Math.min(this.upgradeLevel(UpgradeType.SPEED), 3);
        pow += Math.min(this.upgradeLevel(UpgradeType.OVERDRIVE), 3) * 10D / 3D;

        if (this.update(speed, pow)) this.setChanged();
        this.loopAudio.tick(this.level, this.worldPosition, this.didProcess, LoopAudio.MOTOR);
        // Original networkPackNT(100) every tick; the client ring/arm animation keys off didProcess.
        this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
    }

    /**
     * Original client {@code updateEntity} ring/arm/striker choreography, minus the client
     * strike/start/stop sounds (the port has no muffled flag or client sound helper here).
     * Runs only from the client ticker; the state fields are plain doubles so the GameTests
     * can drive it directly.
     */
    public void clientTick() {
        if (this.level == null) return;
        if (this.level.getGameTime() % 20 == 0) {
            this.frame = !this.level.getBlockState(this.worldPosition.above(3)).isAir();
        }
        for (int i = 0; i < 3; i++) this.prevArmAngles[i] = this.armAngles[i];
        for (int i = 0; i < 4; i++) this.prevStrikers[i] = this.strikers[i];
        this.prevRing = this.ring;
        for (int i = 0; i < 4; i++) {
            if (this.strikerDir[i]) {
                this.strikers[i] = -0.75D;
                this.strikerDir[i] = false;
            } else {
                this.strikers[i] = Math.max(-0.75D, Math.min(0D, this.strikers[i] + 0.5D));
            }
        }
        if (this.ring != this.ringTarget) {
            double ringDelta = Math.abs(this.ringTarget - this.ring);
            if (ringDelta <= this.ringSpeed) this.ring = this.ringTarget;
            if (this.ringTarget > this.ring) this.ring += this.ringSpeed;
            if (this.ringTarget < this.ring) this.ring -= this.ringSpeed;
            if (this.ringTarget == this.ring) {
                double sub = this.ringTarget >= 360 ? -360D : 360D;
                this.ringTarget += sub;
                this.ring += sub;
                this.prevRing += sub;
                this.ringDelay = 100 + this.level.random.nextInt(21);
            }
        }
        if (this.didProcess) {
            if (this.ring == this.ringTarget) {
                if (this.ringDelay > 0) this.ringDelay--;
                if (this.ringDelay <= 0) {
                    this.ringTarget += 45 * (this.level.random.nextBoolean() ? -1 : 1);
                    this.ringSpeed = 10D + this.level.random.nextDouble() * 5D;
                }
            }
            if (!this.isInWorkingPosition(this.armAngles) && this.canArmsMove()) this.move(this.WORKING_POSITION);
            if (this.isInWorkingPosition(this.armAngles)) {
                this.strikerDelay--;
                if (this.strikerDelay <= 0) {
                    this.strikerDir[this.strikerIndex] = true;
                    this.strikerIndex = (this.strikerIndex + 1) % this.strikers.length;
                    this.strikerDelay = this.strikerIndex == 3 ? (10 + this.level.random.nextInt(3)) : 2;
                }
            }
        } else {
            for (int i = 0; i < 4; i++) this.strikerDir[i] = false;
            if (this.canArmsMove()) this.move(this.NULL_POSITION);
        }
    }

    private boolean canArmsMove() {
        for (int i = 0; i < 4; i++) if (this.strikers[i] != 0) return false;
        return true;
    }

    private boolean isInWorkingPosition(double[] arms) {
        for (int i = 0; i < 3; i++) if (arms[i] != this.WORKING_POSITION[i]) return false;
        return true;
    }

    private boolean move(double[] targetAngles) {
        boolean didMove = false;
        for (int i = 0; i < this.armAngles.length; i++) {
            if (this.armAngles[i] == targetAngles[i]) continue;
            didMove = true;
            double angle = this.armAngles[i];
            double target = targetAngles[i];
            double delta = Math.abs(angle - target);
            if (delta <= 15D) { this.armAngles[i] = targetAngles[i]; continue; }
            if (angle < target) this.armAngles[i] += 15D;
            else this.armAngles[i] -= 15D;
        }
        return !didMove;
    }

    /** {@code ModuleMachineBase.update}: pool gate, tank conformance, process or reset progress. */
    private boolean update(double speed, double powerMultiplier) {
        PrecAssRecipe selected = this.getRecipe();

        if (selected != null && selected.pool() != null && !selected.pool().equals(BlueprintItem.pool(this.items.get(SLOT_BLUEPRINT)))) {
            this.didProcess = false;
            this.progress = 0D;
            this.recipe = "null";
            return true;
        }

        boolean changed = this.setupTanks(selected);
        this.didProcess = false;

        if (selected != null && this.canProcess(selected, speed, powerMultiplier)) {
            this.process(selected, speed, powerMultiplier);
            this.didProcess = true;
            return true;
        }

        changed |= this.progress != 0D;
        this.progress = 0D;
        return changed;
    }

    /** {@code ModuleMachinePrecAss.setupTanks}: conform, then resize to twice the recipe fill or 4,000. */
    private boolean setupTanks(@Nullable PrecAssRecipe selected) {
        if (selected == null) return false;
        boolean changed = false;
        PrecAssRecipe.FluidInput input = selected.fluidInput();
        PrecAssRecipe.FluidOutput output = selected.fluidOutput();
        changed |= conform(this.inputTank, input == null ? null : input.fluid(), input == null ? 0 : input.pressure());
        changed |= conform(this.outputTank, output == null ? null : output.fluid(), output == null ? 0 : output.pressure());
        if (input != null) changed |= this.inputTank.changeTankSize(Math.max(Math.max(this.inputTank.getFill(), input.amount() * 2), TANK_CAPACITY)) > 0;
        if (output != null) changed |= this.outputTank.changeTankSize(Math.max(Math.max(this.outputTank.getFill(), output.amount() * 2), TANK_CAPACITY)) > 0;
        return changed;
    }

    /** {@code FluidTank.conform} on a recipe fluid, {@code resetTank} otherwise. */
    private static boolean conform(HbmFluidTank tank, @Nullable HbmFluid fluid, int pressure) {
        HbmFluid oldType = tank.getTankType();
        int oldFill = tank.getFill();
        int oldPressure = tank.getPressure();
        if (fluid == null) {
            tank.resetTank();
        } else {
            tank.setTankType(fluid);
            tank.withPressure(pressure);
        }
        return tank.getTankType() != oldType || tank.getFill() != oldFill || tank.getPressure() != oldPressure;
    }

    /** {@code ModuleMachineBase.canProcess}. */
    public boolean canProcess(PrecAssRecipe selected, double speed, double powerMultiplier) {
        if (selected == null) return false;
        if (powerMultiplier != 1D && this.power < selected.power() * powerMultiplier) return false;
        if (powerMultiplier == 1D && this.power < selected.power()) return false;
        if (!this.hasInput(selected)) return false;
        return this.canFitOutput(selected);
    }

    /** {@code ModuleMachineBase.hasInput}. */
    private boolean hasInput(PrecAssRecipe selected) {
        for (int i = 0; i < selected.itemInputCount() && i < INPUT_COUNT; i++) {
            if (!selected.itemInput(i).test(this.items.get(SLOT_ITEM_INPUT + i), false)) return false;
        }
        if (selected.fluidInput() != null && this.inputTank.getFill() < selected.fluidInput().amount()) return false;
        return true;
    }

    /** {@code ModuleMachineBase.canFitOutput}, including the "multi output needs an empty slot" rule. */
    private boolean canFitOutput(PrecAssRecipe selected) {
        for (int i = 0; i < selected.outputCount() && i < OUTPUT_COUNT; i++) {
            PrecAssRecipe.OutputSlot slot = selected.output(i);
            ItemStack existing = this.items.get(SLOT_ITEM_OUTPUT + i);
            if (slot.multi()) {
                if (!existing.isEmpty()) return false;
                continue;
            }
            if (existing.isEmpty()) continue;
            ItemStack single = slot.single();
            if (!ItemStack.isSameItem(existing, single)) return false;
            if (existing.getCount() + single.getCount() > existing.getMaxStackSize()) return false;
        }
        if (selected.fluidOutput() != null && selected.fluidOutput().amount() + this.outputTank.getFill() > this.outputTank.getMaxFill()) return false;
        return true;
    }

    /** {@code ModuleMachineBase.process}. */
    private void process(PrecAssRecipe selected, double speed, double powerMultiplier) {
        if (this.restrictedMode) speed *= 0.25D;
        this.power -= powerMultiplier == 1D ? selected.power() : (long) (selected.power() * powerMultiplier);
        double step = Math.min(speed / selected.duration(), 1D);
        this.progress += step;

        if (this.progress >= 1D) {
            this.consumeInput(selected);
            this.produce(selected);
            if (this.canProcess(selected, speed, powerMultiplier)) this.progress -= 1D;
            else this.progress = 0D;
        }
    }

    /** {@code ModuleMachineBase.consumeInput}. */
    private void consumeInput(PrecAssRecipe selected) {
        for (int i = 0; i < selected.itemInputCount() && i < INPUT_COUNT; i++) {
            ItemStack stack = this.items.get(SLOT_ITEM_INPUT + i);
            stack.shrink(selected.itemInput(i).count());
            if (stack.isEmpty()) this.items.set(SLOT_ITEM_INPUT + i, ItemStack.EMPTY);
        }
        if (selected.fluidInput() != null) this.inputTank.setFill(this.inputTank.getFill() - selected.fluidInput().amount());
    }

    /** {@code ModuleMachineBase.produceItem} plus the fluid output. */
    private void produce(PrecAssRecipe selected) {
        for (int i = 0; i < selected.outputCount() && i < OUTPUT_COUNT; i++) {
            PrecAssRecipe.OutputSlot slot = selected.output(i);
            ItemStack collapsed = slot.collapse(this.level.random);
            if (collapsed.isEmpty()) continue;
            ItemStack existing = this.items.get(SLOT_ITEM_OUTPUT + i);
            if (existing.isEmpty()) this.items.set(SLOT_ITEM_OUTPUT + i, collapsed);
            else existing.grow(collapsed.getCount());
        }
        if (selected.fluidOutput() != null) this.outputTank.setFill(this.outputTank.getFill() + selected.fluidOutput().amount());
    }

    private int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE_SPEED, SLOT_UPGRADE_POWER);
        return this.upgradeManager.getLevel(type);
    }

    /** {@code ModuleMachineBase.isItemValid}, ignoring the stack size like the original. */
    private boolean isRecipeInputValid(int slot, ItemStack stack) {
        PrecAssRecipe selected = this.getRecipe();
        if (selected == null) return false;
        int index = slot - SLOT_ITEM_INPUT;
        if (index < 0 || index >= selected.itemInputCount() || index >= INPUT_COUNT) return false;
        return selected.itemInput(index).test(stack, true);
    }

    /** {@code ModuleMachineBase.isSlotClogged}. */
    public boolean isSlotClogged(int slot) {
        if (slot < SLOT_ITEM_INPUT || slot >= SLOT_ITEM_INPUT + INPUT_COUNT) return false;
        ItemStack stack = this.items.get(slot);
        if (stack.isEmpty()) return false;
        return !this.isRecipeInputValid(slot, stack);
    }

    @Nullable
    public PrecAssRecipe getRecipe() { return PrecAssRecipes.byName(this.recipe); }

    public String getRecipeId() { return this.recipe; }

    /** {@code ModuleMachineBase.setRecipe}; {@code ror} enables the 0.25x speed penalty. */
    public void setRecipe(@Nullable String name, boolean ror) {
        this.recipe = name == null || name.isEmpty() ? "null" : name;
        this.restrictedMode = ror;
        this.progress = 0D;
        this.setChanged();
        if (this.level != null && !this.level.isClientSide) this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
    }

    public List<PrecAssRecipe> availableRecipes() {
        return PrecAssRecipes.available(BlueprintItem.pool(this.items.get(SLOT_BLUEPRINT)));
    }

    /** Index of the stored recipe in the deterministic available list, or -1. */
    public int recipeIndex() {
        List<PrecAssRecipe> available = this.availableRecipes();
        for (int i = 0; i < available.size(); i++) {
            if (available.get(i).name().equals(this.recipe)) return i;
        }
        return -1;
    }

    /** The original opens {@code GUIScreenRecipeSelector}; the port cycles the ported list instead. */
    public void cycleRecipe(int direction) {
        if (this.level == null || this.level.isClientSide) return;
        List<PrecAssRecipe> available = this.availableRecipes();
        if (available.isEmpty()) {
            this.recipe = "null";
            this.progress = 0D;
            this.setChanged();
            return;
        }
        int index = this.recipeIndex();
        int next = index < 0 ? (direction >= 0 ? 0 : available.size() - 1) : Math.floorMod(index + direction, available.size());
        this.recipe = available.get(next).name();
        this.restrictedMode = false;
        this.progress = 0D;
        this.setChanged();
        this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
    }

    public ContainerData data() { return this.data; }

    /// MENU AND INVENTORY ///
    @Override public Component getDisplayName() { return Component.translatable("container.hbm.machine_precass"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new PrecAssMenu(id, inventory, this, this.data);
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

    /** {@code isItemValidForSlot}. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_BATTERY) return true;
        if (slot == SLOT_BLUEPRINT) return stack.getItem() instanceof BlueprintItem;
        if (slot == SLOT_UPGRADE_SPEED || slot == SLOT_UPGRADE_POWER) return stack.getItem() instanceof MachineUpgradeItem;
        return this.isRecipeInputValid(slot, stack);
    }

    @Override public int[] getSlotsForFace(Direction side) { return SLOTS_IO; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return this.canPlaceItem(slot, stack); }

    /** {@code canExtractItem}: the outputs and any input slot clogged with a wrong item. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return (slot >= SLOT_ITEM_OUTPUT && slot < SLOT_ITEM_OUTPUT + OUTPUT_COUNT) || this.isSlotClogged(slot);
    }

    /// FLUID AND POWER NETWORKS ///
    @Override public HbmFluidTank[] getAllTanks() { return new HbmFluidTank[]{this.inputTank, this.outputTank}; }
    @Override public HbmFluidTank[] getSendingTanks() { return this.outputTanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return this.inputTanks; }

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = Math.max(0L, Math.min(power, this.maxPower)); }
    @Override public long getMaxPower() { return this.maxPower; }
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
        this.inputTank.readFromNBT(tag, "i");
        this.outputTank.readFromNBT(tag, "o");
        this.power = tag.getLong("power");
        this.maxPower = tag.getLong("maxPower");
        this.progress = tag.getDouble("progress0");
        this.recipe = tag.getString("recipe0");
        this.restrictedMode = tag.getBoolean("restrictedMode");
        if (tag.contains("didProcess")) this.didProcess = tag.getBoolean("didProcess");
    }

    /** {@code serialize}/{@code deserialize}: the persistent save plus the {@code didProcess} flag. */
    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = this.saveWithoutMetadata();
        tag.putBoolean("didProcess", this.didProcess);
        return tag;
    }

    @Override public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        this.inputTank.writeToNBT(tag, "i");
        this.outputTank.writeToNBT(tag, "o");
        tag.putLong("power", this.power);
        tag.putLong("maxPower", this.maxPower);
        tag.putDouble("progress0", this.progress);
        tag.putString("recipe0", this.recipe);
        tag.putBoolean("restrictedMode", this.restrictedMode);
    }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED || type == UpgradeType.POWER || type == UpgradeType.OVERDRIVE;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_precass"));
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
