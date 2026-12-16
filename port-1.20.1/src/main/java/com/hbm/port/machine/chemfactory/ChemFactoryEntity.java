package com.hbm.port.machine.chemfactory;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import net.minecraft.ChatFormatting;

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
import com.hbm.port.api.tile.IConditionalItemAccess;
import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.api.tile.PortType;
import com.hbm.port.machine.chemical.ChemicalPlantRecipe;
import com.hbm.port.machine.chemical.ChemicalPlantRecipes;
import com.hbm.port.tileport.MachinePorts;
import com.hbm.port.tileport.TilePort;
import com.hbm.port.tileport.TilePortShapes;
import java.util.List;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineChemicalFactory} (block id 515).
 *
 * <p>Values are the original ones: 32 slots, four independent chemical plant modules with three
 * item inputs, three item outputs and three 24,000 mB input tanks and three 24,000 mB output tanks
 * each, a 4,000 mB water tank and a 4,000 mB low-pressure-steam tank, and an energy buffer of
 * {@code max(power, sum(recipe.power * 100), 1,000,000)} HE. Each module is a
 * {@code ModuleMachineChemplant} driven with {@code speed * 2} and {@code pow * 2}, so an operation
 * takes half the chemical plant's time and twice its per-tick power. Every tick a module processes,
 * 100 mB of water are converted into 100 mB of spent steam, which is why the machine stops without
 * coolant.</p>
 *
 * <p>The recipe set is {@code ChemicalPlantRecipes} in the original as well
 * ({@code ModuleMachineChemplant.getRecipeSet}), so the factory runs the exact same twelve ported
 * recipes as the chemical plant and needs no recipe type of its own.</p>
 *
 * <p>Ports run through the faithful {@link TilePort} layer: power ports and recipe fluid ports are
 * the machine's own {@link MachinePorts} groups built from the original
 * {@code getPowerPorts()}/{@code getFluidPorts()} tables, and the coolant line subscribes only the
 * {@link DelegateChemicalFactory} on the four coolant cells, exactly like the original.</p>
 *
 * <p>Deviations, all documented in {@code merge/chemfactory/NOTES.md}: {@code Library.chargeTEFromItems}
 * is omitted because the port has no {@code IBatteryItem} API, so the battery slot is inert;
 * {@code networkPackNT} is replaced by {@link ContainerData}; the audio loop, the TESR, the client
 * animation, the upgrade info provider and the redstone-over-radio interface are not ported.</p>
 */
public class ChemFactoryEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IEnergyReceiver, IPortManaged, IConditionalItemAccess, IUpgradeInfoProvider {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 2, worldPosition.getY(), worldPosition.getZ() - 2,
                worldPosition.getX() + 3, worldPosition.getY() + 3, worldPosition.getZ() + 3);
    }

    /** {@code maxPower = 1_000_000} and {@code BobMathUtil.max(power, maxPower, 1_000_000)}. */
    public static final long BASE_MAX_POWER = 1_000_000L;
    /** {@code new FluidTank(Fluids.NONE, 24_000)}. */
    public static final int TANK_CAPACITY = 24_000;
    /** {@code new FluidTank(Fluids.WATER, 4_000)} / {@code new FluidTank(Fluids.SPENTSTEAM, 4_000)}. */
    public static final int COOLANT_CAPACITY = 4_000;
    /** {@code super(32)}. */
    public static final int INVENTORY_SIZE = 32;
    public static final int MODULES = 4;
    public static final int TANKS_PER_MODULE = 3;
    public static final int ITEM_INPUTS_PER_MODULE = 3;
    public static final int TANK_COUNT = 12;
    /** {@code water.setFill(water.getFill() - 100); lps.setFill(lps.getFill() + 100);}. */
    public static final int COOLANT_PER_TICK = 100;

    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_UPGRADE_SPEED = 1;
    public static final int SLOT_UPGRADE_POWER = 2;
    public static final int SLOT_UPGRADE_OVERDRIVE = 3;
    public static final int SLOT_BLUEPRINT = 4;
    public static final int SLOT_ITEM_INPUT = 5;
    public static final int SLOT_ITEM_OUTPUT = 8;
    /** Distance between two module slot blocks: {@code 4 + i * 7}. */
    public static final int SLOTS_PER_MODULE = 7;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_MAX_POWER_LOW = 2;
    public static final int DATA_MAX_POWER_HIGH = 3;
    public static final int DATA_INPUT_FILL = 4;
    public static final int DATA_OUTPUT_FILL = DATA_INPUT_FILL + TANK_COUNT;
    public static final int DATA_WATER_FILL = DATA_OUTPUT_FILL + TANK_COUNT;
    public static final int DATA_LPS_FILL = DATA_WATER_FILL + 1;
    public static final int DATA_INPUT_TYPE = DATA_LPS_FILL + 1;
    public static final int DATA_OUTPUT_TYPE = DATA_INPUT_TYPE + TANK_COUNT;
    public static final int DATA_WATER_TYPE = DATA_OUTPUT_TYPE + TANK_COUNT;
    public static final int DATA_LPS_TYPE = DATA_WATER_TYPE + 1;
    public static final int DATA_PROGRESS = DATA_LPS_TYPE + 1;
    public static final int DATA_RECIPE_INDEX = DATA_PROGRESS + MODULES;
    public static final int DATA_DID_PROCESS = DATA_RECIPE_INDEX + MODULES;
    public static final int DATA_RESTRICTED = DATA_DID_PROCESS + MODULES;
    public static final int DATA_COUNT = DATA_RESTRICTED + 1;

    /** {@code inputTanks}: twelve 24,000 mB tanks, three per module. */
    public final HbmFluidTank[] inputTanks = new HbmFluidTank[TANK_COUNT];
    /** {@code outputTanks}: twelve 24,000 mB tanks, three per module. */
    public final HbmFluidTank[] outputTanks = new HbmFluidTank[TANK_COUNT];
    /** {@code water}: the coolant receiver, always typed {@code WATER}. */
    public final HbmFluidTank water = new HbmFluidTank(HbmFluids.WATER, COOLANT_CAPACITY);
    /** {@code lps}: the low-pressure-steam sender, always typed {@code SPENTSTEAM}. */
    public final HbmFluidTank lps = new HbmFluidTank(HbmFluids.SPENTSTEAM, COOLANT_CAPACITY);

    /// TILEPORTS (original setupPowerPorts/setupFluidPorts + coolant delegate ports) ///
    public final MachinePorts ports = new MachinePorts(this);
    public TilePort coolantInPort;
    public TilePort coolantOutPort;
    public final DelegateChemicalFactory delegate = new DelegateChemicalFactory();
    private PortDef[] powerPortDefs;
    private PortDef[] fluidPortDefs;
    private PortDef coolantPortDef;

    public long power;
    public long maxPower = BASE_MAX_POWER;
    public final double[] progress = new double[MODULES];
    public final boolean[] didProcess = new boolean[MODULES];
    /** Server loop state for the original {@code CHEMPLANT_LOOP} client loop. */
    public final LoopAudio loopAudio = new LoopAudio();
    public boolean restrictedMode;

    private final String[] recipe = {"null", "null", "null", "null"};
    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private boolean loaded = true;
    private boolean operationCompleted;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            if (index == DATA_POWER_LOW) return ShortSync.low((int) Math.min(power, Integer.MAX_VALUE));
            if (index == DATA_POWER_HIGH) return ShortSync.high((int) Math.min(power, Integer.MAX_VALUE));
            if (index == DATA_MAX_POWER_LOW) return ShortSync.low((int) Math.min(maxPower, Integer.MAX_VALUE));
            if (index == DATA_MAX_POWER_HIGH) return ShortSync.high((int) Math.min(maxPower, Integer.MAX_VALUE));
            if (index >= DATA_INPUT_FILL && index < DATA_INPUT_FILL + TANK_COUNT) return inputTanks[index - DATA_INPUT_FILL].getFill();
            if (index >= DATA_OUTPUT_FILL && index < DATA_OUTPUT_FILL + TANK_COUNT) return outputTanks[index - DATA_OUTPUT_FILL].getFill();
            if (index == DATA_WATER_FILL) return water.getFill();
            if (index == DATA_LPS_FILL) return lps.getFill();
            if (index >= DATA_INPUT_TYPE && index < DATA_INPUT_TYPE + TANK_COUNT) return inputTanks[index - DATA_INPUT_TYPE].getTankType().getId();
            if (index >= DATA_OUTPUT_TYPE && index < DATA_OUTPUT_TYPE + TANK_COUNT) return outputTanks[index - DATA_OUTPUT_TYPE].getTankType().getId();
            if (index == DATA_WATER_TYPE) return water.getTankType().getId();
            if (index == DATA_LPS_TYPE) return lps.getTankType().getId();
            if (index >= DATA_PROGRESS && index < DATA_PROGRESS + MODULES) return (int) Math.round(progress[index - DATA_PROGRESS] * 1000D);
            if (index >= DATA_RECIPE_INDEX && index < DATA_RECIPE_INDEX + MODULES) return recipeIndex(index - DATA_RECIPE_INDEX);
            if (index >= DATA_DID_PROCESS && index < DATA_DID_PROCESS + MODULES) return didProcess[index - DATA_DID_PROCESS] ? 1 : 0;
            if (index == DATA_RESTRICTED) return restrictedMode ? 1 : 0;
            return 0;
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public ChemFactoryEntity(BlockPos pos, BlockState state) {
        super(ChemFactoryRegistration.entityType(), pos, state);
        for (int i = 0; i < TANK_COUNT; i++) {
            this.inputTanks[i] = new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY);
            this.outputTanks[i] = new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ChemFactoryEntity factory) {
        factory.tick();
    }

    /** {@code TileEntityMachineChemicalFactory.updateEntity}, server side, minus battery/packets/sound. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.maxPower <= 0L) this.maxPower = 10_000_000L;

        if (this.level instanceof ServerLevel serverLevel) {
            this.ports.setupPowerPorts(getPowerPorts());
            this.ports.setupFluidPorts(getFluidPorts());
            if (this.coolantInPort == null) this.coolantInPort = new TilePort().setupOwner(this.delegate).setupPort(getCoolantPort()).setupType(PortType.fluid(this.water.getTankType()));
            if (this.coolantOutPort == null) this.coolantOutPort = new TilePort().setupOwner(this.delegate).setupPort(getCoolantPort()).setupType(PortType.fluid(this.lps.getTankType()));
            this.ports.updatePortPIFIFO(serverLevel);
            this.coolantInPort.update(serverLevel);
            this.coolantInPort.checkSubscribe(serverLevel);
            this.coolantOutPort.update(serverLevel);
            this.coolantOutPort.checkProvide(serverLevel);
        }

        long nextMaxPower = 0L;
        for (int i = 0; i < MODULES; i++) {
            ChemicalPlantRecipe selected = getRecipe(i);
            if (selected != null) nextMaxPower += selected.power() * 100L;
        }
        this.maxPower = Math.max(Math.max(this.power, nextMaxPower), BASE_MAX_POWER);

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

        boolean changed = false;
        for (int i = 0; i < MODULES; i++) {
            changed |= updateModule(i, speed * 2D, pow * 2D, canCool());
            if (this.didProcess[i]) {
                this.water.setFill(this.water.getFill() - COOLANT_PER_TICK);
                this.lps.setFill(this.lps.getFill() + COOLANT_PER_TICK);
            }
        }

        changed |= shareFluids();
        boolean anyActive = false;
        for (boolean active : this.didProcess) if (active) anyActive = true;
        this.loopAudio.tick(this.level, this.worldPosition, anyActive, LoopAudio.CHEMPLANT);
        if (changed || this.operationCompleted) setChanged();
        this.operationCompleted = false;
    }

    /** {@code ModuleMachineBase.update}: pool gate, tank conformance, process or reset progress. */
    private boolean updateModule(int index, double speed, double powerMultiplier, boolean coolant) {
        ChemicalPlantRecipe selected = getRecipe(index);

        if (selected != null && selected.pool() != null
                && !selected.pool().equals(BlueprintItem.pool(this.items.get(SLOT_BLUEPRINT + index * SLOTS_PER_MODULE)))) {
            this.didProcess[index] = false;
            this.progress[index] = 0D;
            this.recipe[index] = "null";
            return true;
        }

        boolean changed = setupTanks(index, selected);
        this.didProcess[index] = false;

        if (coolant && canProcess(index, selected, speed, powerMultiplier)) {
            process(index, selected, speed, powerMultiplier);
            this.didProcess[index] = true;
            return true;
        }

        changed |= this.progress[index] != 0D;
        this.progress[index] = 0D;
        return changed;
    }

    /** {@code ModuleMachineBase.setupTanks}: conform the three tanks of one module, reset unused ones. */
    private boolean setupTanks(int index, @Nullable ChemicalPlantRecipe selected) {
        if (selected == null) return false;
        boolean changed = false;
        for (int i = 0; i < TANKS_PER_MODULE; i++) {
            int tank = index * TANKS_PER_MODULE + i;
            ChemicalPlantRecipe.FluidInput input = i < selected.fluidInputCount() ? selected.fluidInput(i) : null;
            ChemicalPlantRecipe.FluidOutput output = i < selected.fluidOutputCount() ? selected.fluidOutput(i) : null;
            changed |= conform(this.inputTanks[tank], input == null ? null : input.fluid(), input == null ? 0 : input.pressure());
            changed |= conform(this.outputTanks[tank], output == null ? null : output.fluid(), output == null ? 0 : output.pressure());
        }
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
    public boolean canProcess(int index, @Nullable ChemicalPlantRecipe selected, double speed, double powerMultiplier) {
        if (selected == null) return false;
        if (powerMultiplier != 1D && this.power < selected.power() * powerMultiplier) return false;
        if (powerMultiplier == 1D && this.power < selected.power()) return false;
        if (!hasInput(index, selected)) return false;
        return canFitOutput(index, selected);
    }

    /** {@code ModuleMachineBase.hasInput}. */
    private boolean hasInput(int index, ChemicalPlantRecipe selected) {
        for (int i = 0; i < selected.itemInputCount(); i++) {
            ItemStack stack = this.items.get(SLOT_ITEM_INPUT + index * SLOTS_PER_MODULE + i);
            if (stack.getCount() < selected.itemInput(i).count()) return false;
            if (!selected.itemInput(i).ingredient().test(stack)) return false;
        }
        for (int i = 0; i < selected.fluidInputCount(); i++) {
            if (this.inputTanks[index * TANKS_PER_MODULE + i].getFill() < selected.fluidInput(i).amount()) return false;
        }
        return true;
    }

    /** {@code ModuleMachineBase.canFitOutput}. A weighted group slot must be empty to run. */
    private boolean canFitOutput(int index, ChemicalPlantRecipe selected) {
        int offset = selected.weightedOutputCount() > 0 ? 1 : 0;
        if (offset == 1 && !this.items.get(SLOT_ITEM_OUTPUT + index * SLOTS_PER_MODULE).isEmpty()) return false;
        for (int i = 0; i < selected.itemOutputCount(); i++) {
            ItemStack existing = this.items.get(SLOT_ITEM_OUTPUT + index * SLOTS_PER_MODULE + offset + i);
            if (existing.isEmpty()) continue;
            ItemStack single = selected.itemOutput(i).stack();
            if (!ItemStack.isSameItem(existing, single)) return false;
            if (existing.getCount() + single.getCount() > existing.getMaxStackSize()) return false;
        }
        for (int i = 0; i < selected.fluidOutputCount(); i++) {
            HbmFluidTank tank = this.outputTanks[index * TANKS_PER_MODULE + i];
            if (selected.fluidOutput(i).amount() + tank.getFill() > tank.getMaxFill()) return false;
        }
        return true;
    }

    /** {@code ModuleMachineBase.process}. */
    private void process(int index, ChemicalPlantRecipe selected, double speed, double powerMultiplier) {
        if (this.restrictedMode) speed *= 0.25D;
        this.power -= powerMultiplier == 1D ? selected.power() : (long) (selected.power() * powerMultiplier);
        double step = Math.min(speed / selected.duration(), 1D);
        this.progress[index] += step;

        if (this.progress[index] >= 1D) {
            consumeInput(index, selected);
            produce(index, selected);
            if (canProcess(index, selected, speed, powerMultiplier)) this.progress[index] -= 1D;
            else this.progress[index] = 0D;
        }
    }

    /** {@code ModuleMachineBase.consumeInput}. */
    private void consumeInput(int index, ChemicalPlantRecipe selected) {
        for (int i = 0; i < selected.itemInputCount(); i++) {
            int slot = SLOT_ITEM_INPUT + index * SLOTS_PER_MODULE + i;
            ItemStack stack = this.items.get(slot);
            stack.shrink(selected.itemInput(i).count());
            if (stack.isEmpty()) this.items.set(slot, ItemStack.EMPTY);
        }
        for (int i = 0; i < selected.fluidInputCount(); i++) {
            HbmFluidTank tank = this.inputTanks[index * TANKS_PER_MODULE + i];
            tank.setFill(tank.getFill() - selected.fluidInput(i).amount());
        }
    }

    /** {@code ModuleMachineBase.produceItem} plus the fluid outputs and the module's dirty flag. */
    private void produce(int index, ChemicalPlantRecipe selected) {
        int offset = selected.weightedOutputCount() > 0 ? 1 : 0;
        if (offset == 1) {
            ItemStack rolled = selected.collapseWeighted(this.level.random);
            int slot = SLOT_ITEM_OUTPUT + index * SLOTS_PER_MODULE;
            if (!rolled.isEmpty() && this.items.get(slot).isEmpty()) this.items.set(slot, rolled);
        }
        for (int i = 0; i < selected.itemOutputCount(); i++) {
            ItemStack collapsed = selected.itemOutput(i).collapse(this.level.random);
            if (collapsed.isEmpty()) continue;
            int slot = SLOT_ITEM_OUTPUT + index * SLOTS_PER_MODULE + offset + i;
            ItemStack existing = this.items.get(slot);
            if (existing.isEmpty()) this.items.set(slot, collapsed);
            else existing.grow(collapsed.getCount());
        }
        for (int i = 0; i < selected.fluidOutputCount(); i++) {
            HbmFluidTank tank = this.outputTanks[index * TANKS_PER_MODULE + i];
            tank.setFill(tank.getFill() + selected.fluidOutput(i).amount());
        }
        this.operationCompleted = true;
    }

    /**
     * The original internal fluid sharing: an output tank of the same fluid and pressure refills a
     * matching input tank by up to 50 mB per tick, all 144 combinations.
     */
    private boolean shareFluids() {
        boolean changed = false;
        for (HbmFluidTank in : this.inputTanks) {
            if (in.getTankType() == HbmFluids.NONE) continue;
            for (HbmFluidTank out : this.outputTanks) {
                if (out.getTankType() == HbmFluids.NONE) continue;
                if (out.getTankType() != in.getTankType()) continue;
                if (out.getPressure() != in.getPressure()) continue;
                int toMove = Math.min(Math.min(in.getMaxFill() - in.getFill(), out.getFill()), 50);
                if (toMove > 0) {
                    in.setFill(in.getFill() + toMove);
                    out.setFill(out.getFill() - toMove);
                    changed = true;
                }
            }
        }
        return changed;
    }

    /** {@code canCool()}: 100 mB of water in and 100 mB of steam space out. */
    public boolean canCool() {
        return this.water.getFill() >= COOLANT_PER_TICK && this.lps.getFill() <= this.lps.getMaxFill() - COOLANT_PER_TICK;
    }

    private int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE_SPEED, SLOT_UPGRADE_OVERDRIVE);
        return this.upgradeManager.getLevel(type);
    }

    /** {@code ModuleMachineBase.isItemValid}, ignoring the stack size like the original. */
    private boolean isRecipeInputValid(int index, int slot, ItemStack stack) {
        ChemicalPlantRecipe selected = getRecipe(index);
        if (selected == null) return false;
        int input = slot - (SLOT_ITEM_INPUT + index * SLOTS_PER_MODULE);
        if (input < 0 || input >= selected.itemInputCount()) return false;
        return selected.itemInput(input).ingredient().test(stack);
    }

    /** {@code ModuleMachineBase.isSlotClogged}: an occupied input slot of a module that rejects the item. */
    private boolean isSlotClogged(int index, int slot) {
        int first = SLOT_ITEM_INPUT + index * SLOTS_PER_MODULE;
        if (slot < first || slot >= first + ITEM_INPUTS_PER_MODULE) return false;
        ItemStack stack = this.items.get(slot);
        if (stack.isEmpty()) return false;
        return !isRecipeInputValid(index, slot, stack);
    }

    @Nullable
    public ChemicalPlantRecipe getRecipe(int index) {
        return ChemicalPlantRecipes.byId(this.level, this.recipe[index]);
    }

    public String getRecipeId(int index) { return this.recipe[index]; }

    /** {@code ModuleMachineBase.setRecipe}; {@code ror} enables the 0.25x speed penalty. */
    public void setRecipe(int index, @Nullable String id, boolean ror) {
        this.recipe[index] = id == null || id.isEmpty() ? "null" : id;
        this.restrictedMode = ror;
        setChanged();
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 2);
        }
    }

    public List<ChemicalPlantRecipe> availableRecipes(int index) {
        return ChemicalPlantRecipes.available(this.level, BlueprintItem.pool(this.items.get(SLOT_BLUEPRINT + index * SLOTS_PER_MODULE)));
    }

    /** Index of the module's stored recipe in its deterministic available list, or -1. */
    public int recipeIndex(int index) {
        if (this.level == null) return -1;
        List<ChemicalPlantRecipe> available = availableRecipes(index);
        for (int i = 0; i < available.size(); i++) {
            if (available.get(i).getId().toString().equals(this.recipe[index])) return i;
        }
        return -1;
    }

    public void cycleRecipe(int index, int direction) {
        if (this.level == null || this.level.isClientSide) return;
        List<ChemicalPlantRecipe> available = availableRecipes(index);
        if (available.isEmpty()) {
            this.recipe[index] = "null";
            this.progress[index] = 0D;
            setChanged();
            return;
        }
        int current = recipeIndex(index);
        int next = current < 0 ? (direction >= 0 ? 0 : available.size() - 1) : Math.floorMod(current + direction, available.size());
        this.recipe[index] = available.get(next).getId().toString();
        this.restrictedMode = false;
        this.progress[index] = 0D;
        setChanged();
        this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 2);
    }

    public ContainerData data() { return this.data; }

    /** GUI tank index: 0..11 recipe inputs, 12..23 recipe outputs, 24 water, 25 spent steam. */
    public HbmFluidTank tank(int index) {
        if (index < TANK_COUNT) return this.inputTanks[index];
        if (index < TANK_COUNT * 2) return this.outputTanks[index - TANK_COUNT];
        return index == TANK_COUNT * 2 ? this.water : this.lps;
    }

    /// PORTS ///

    /** {@code getAllPorts()}: the thirty original port definitions of the placed facing. */
    public List<ChemFactoryLayout.Port> getPorts() {
        Direction facing = getBlockState().getBlock() instanceof ChemFactoryBlock
                ? getBlockState().getValue(ChemFactoryBlock.FACING) : Direction.NORTH;
        return ChemFactoryLayout.ports(this.worldPosition, facing);
    }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.machineChemicalFactory"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ChemFactoryMenu(id, inventory, this, this.data);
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

    /** {@code getAccessibleSlotsFromSide}: the four modules' item inputs and outputs, 24 slots. */
    @Override public int[] getSlotsForFace(Direction side) {
        return new int[]{
                5, 6, 7, 8, 9, 10,
                12, 13, 14, 15, 16, 17,
                19, 20, 21, 22, 23, 24,
                26, 27, 28, 29, 30, 31
        };
    }

    /** {@code isItemValidForSlot}. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_BATTERY) return true;
        for (int i = 0; i < MODULES; i++) {
            if (slot == SLOT_BLUEPRINT + i * SLOTS_PER_MODULE && stack.getItem() instanceof BlueprintItem) return true;
        }
        if (slot >= SLOT_UPGRADE_SPEED && slot <= SLOT_UPGRADE_OVERDRIVE && stack.getItem() instanceof MachineUpgradeItem) return true;
        for (int i = 0; i < MODULES; i++) if (isRecipeInputValid(i, slot, stack)) return true;
        return false;
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return this.canPlaceItem(slot, stack);
    }

    /** {@code canExtractItem}: the item outputs and any input slot clogged with a wrong item. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        for (int i = 0; i < MODULES; i++) {
            int output = SLOT_ITEM_OUTPUT + i * SLOTS_PER_MODULE;
            if (slot >= output && slot < output + TANKS_PER_MODULE) return true;
            if (isSlotClogged(i, slot)) return true;
        }
        return false;
    }

    /// TILEPORT DEFINITIONS (original getPowerPorts/getFluidPorts/getCoolantPort/getIOPos) ///

    /** {@code getPowerPorts()}: 26 defs - 8 facing-based, the 8-cell absolute ring and 10 roof cells. */
    public PortDef[] getPowerPorts() {
        if (this.powerPortDefs == null) {
            Direction dir = this.getBlockState().getValue(ChemFactoryBlock.FACING);
            Direction rot = TilePortShapes.rotation(dir);
            int x = this.worldPosition.getX();
            int y = this.worldPosition.getY();
            int z = this.worldPosition.getZ();
            this.powerPortDefs = new PortDef[] {
                    PortDef.make(x + rot.getStepX() + dir.getStepX() * 2, y, z + rot.getStepZ() + dir.getStepZ() * 2, dir),
                    PortDef.make(x - rot.getStepX() + dir.getStepX() * 2, y, z - rot.getStepZ() + dir.getStepZ() * 2, dir),
                    PortDef.make(x + rot.getStepX() - dir.getStepX() * 2, y, z + rot.getStepZ() - dir.getStepZ() * 2, dir.getOpposite()),
                    PortDef.make(x - rot.getStepX() - dir.getStepX() * 2, y, z - rot.getStepZ() - dir.getStepZ() * 2, dir.getOpposite()),
                    PortDef.make(x + dir.getStepX() + rot.getStepX() * 2, y, z + dir.getStepZ() + rot.getStepZ() * 2, rot),
                    PortDef.make(x - dir.getStepX() + rot.getStepX() * 2, y, z - dir.getStepZ() + rot.getStepZ() * 2, rot),
                    PortDef.make(x + dir.getStepX() - rot.getStepX() * 2, y, z + dir.getStepZ() - rot.getStepZ() * 2, rot.getOpposite()),
                    PortDef.make(x - dir.getStepX() - rot.getStepX() * 2, y, z - dir.getStepZ() - rot.getStepZ() * 2, rot.getOpposite()),
                    PortDef.make(x + 2, y, z + 0, Direction.EAST),
                    PortDef.make(x + 2, y, z + 2, Direction.EAST, Direction.SOUTH),
                    PortDef.make(x + 0, y, z + 2, Direction.SOUTH),
                    PortDef.make(x - 2, y, z + 2, Direction.WEST, Direction.SOUTH),
                    PortDef.make(x - 2, y, z + 0, Direction.WEST),
                    PortDef.make(x - 2, y, z - 2, Direction.WEST, Direction.NORTH),
                    PortDef.make(x + 0, y, z - 2, Direction.NORTH),
                    PortDef.make(x + 2, y, z - 2, Direction.EAST, Direction.NORTH),
                    PortDef.make(x + dir.getStepX() * 2 + rot.getStepX() * 2, y + 2, z + dir.getStepZ() * 2 + rot.getStepZ() * 2, Direction.UP),
                    PortDef.make(x + dir.getStepX() * 1 + rot.getStepX() * 2, y + 2, z + dir.getStepZ() * 1 + rot.getStepZ() * 2, Direction.UP),
                    PortDef.make(x + dir.getStepX() * 0 + rot.getStepX() * 2, y + 2, z + dir.getStepZ() * 0 + rot.getStepZ() * 2, Direction.UP),
                    PortDef.make(x - dir.getStepX() * 1 + rot.getStepX() * 2, y + 2, z - dir.getStepZ() * 1 + rot.getStepZ() * 2, Direction.UP),
                    PortDef.make(x - dir.getStepX() * 2 + rot.getStepX() * 2, y + 2, z - dir.getStepZ() * 2 + rot.getStepZ() * 2, Direction.UP),
                    PortDef.make(x + dir.getStepX() * 2 - rot.getStepX() * 2, y + 2, z + dir.getStepZ() * 2 - rot.getStepZ() * 2, Direction.UP),
                    PortDef.make(x + dir.getStepX() * 1 - rot.getStepX() * 2, y + 2, z + dir.getStepZ() * 1 - rot.getStepZ() * 2, Direction.UP),
                    PortDef.make(x + dir.getStepX() * 0 - rot.getStepX() * 2, y + 2, z + dir.getStepZ() * 0 - rot.getStepZ() * 2, Direction.UP),
                    PortDef.make(x - dir.getStepX() * 1 - rot.getStepX() * 2, y + 2, z - dir.getStepZ() * 1 - rot.getStepZ() * 2, Direction.UP),
                    PortDef.make(x - dir.getStepX() * 2 - rot.getStepX() * 2, y + 2, z - dir.getStepZ() * 2 - rot.getStepZ() * 2, Direction.UP),
            };
        }
        return this.powerPortDefs;
    }

    /** {@code getFluidPorts()}: 26 defs - the 4 side cells, the ring, the roof and the 4 outer IO cells. */
    public PortDef[] getFluidPorts() {
        if (this.fluidPortDefs == null) {
            Direction dir = this.getBlockState().getValue(ChemFactoryBlock.FACING);
            Direction rot = TilePortShapes.rotation(dir);
            int x = this.worldPosition.getX();
            int y = this.worldPosition.getY();
            int z = this.worldPosition.getZ();
            this.fluidPortDefs = new PortDef[] {
                    PortDef.make(x + dir.getStepX() + rot.getStepX() * 2, y, z + dir.getStepZ() + rot.getStepZ() * 2, rot),
                    PortDef.make(x - dir.getStepX() + rot.getStepX() * 2, y, z - dir.getStepZ() + rot.getStepZ() * 2, rot),
                    PortDef.make(x + dir.getStepX() - rot.getStepX() * 2, y, z + dir.getStepZ() - rot.getStepZ() * 2, rot.getOpposite()),
                    PortDef.make(x - dir.getStepX() - rot.getStepX() * 2, y, z - dir.getStepZ() - rot.getStepZ() * 2, rot.getOpposite()),
                    PortDef.make(x + 2, y, z + 0, Direction.EAST),
                    PortDef.make(x + 2, y, z + 2, Direction.EAST, Direction.SOUTH),
                    PortDef.make(x + 0, y, z + 2, Direction.SOUTH),
                    PortDef.make(x - 2, y, z + 2, Direction.WEST, Direction.SOUTH),
                    PortDef.make(x - 2, y, z + 0, Direction.WEST),
                    PortDef.make(x - 2, y, z - 2, Direction.WEST, Direction.NORTH),
                    PortDef.make(x + 0, y, z - 2, Direction.NORTH),
                    PortDef.make(x + 2, y, z - 2, Direction.EAST, Direction.NORTH),
                    PortDef.make(x + dir.getStepX() * 2 + rot.getStepX() * 2, y + 2, z + dir.getStepZ() * 2 + rot.getStepZ() * 2, Direction.UP),
                    PortDef.make(x + dir.getStepX() * 1 + rot.getStepX() * 2, y + 2, z + dir.getStepZ() * 1 + rot.getStepZ() * 2, Direction.UP),
                    PortDef.make(x + dir.getStepX() * 0 + rot.getStepX() * 2, y + 2, z + dir.getStepZ() * 0 + rot.getStepZ() * 2, Direction.UP),
                    PortDef.make(x - dir.getStepX() * 1 + rot.getStepX() * 2, y + 2, z - dir.getStepZ() * 1 + rot.getStepZ() * 2, Direction.UP),
                    PortDef.make(x - dir.getStepX() * 2 + rot.getStepX() * 2, y + 2, z - dir.getStepZ() * 2 + rot.getStepZ() * 2, Direction.UP),
                    PortDef.make(x + dir.getStepX() * 2 - rot.getStepX() * 2, y + 2, z + dir.getStepZ() * 2 - rot.getStepZ() * 2, Direction.UP),
                    PortDef.make(x + dir.getStepX() * 1 - rot.getStepX() * 2, y + 2, z + dir.getStepZ() * 1 - rot.getStepZ() * 2, Direction.UP),
                    PortDef.make(x + dir.getStepX() * 0 - rot.getStepX() * 2, y + 2, z + dir.getStepZ() * 0 - rot.getStepZ() * 2, Direction.UP),
                    PortDef.make(x - dir.getStepX() * 1 - rot.getStepX() * 2, y + 2, z - dir.getStepZ() * 1 - rot.getStepZ() * 2, Direction.UP),
                    PortDef.make(x - dir.getStepX() * 2 - rot.getStepX() * 2, y + 2, z - dir.getStepZ() * 2 - rot.getStepZ() * 2, Direction.UP),
                    PortDef.make(x + dir.getStepX() + rot.getStepX() * 3, y, z + dir.getStepZ() + rot.getStepZ() * 3, rot),
                    PortDef.make(x - dir.getStepX() + rot.getStepX() * 3, y, z - dir.getStepZ() + rot.getStepZ() * 3, rot),
                    PortDef.make(x + dir.getStepX() - rot.getStepX() * 3, y, z + dir.getStepZ() - rot.getStepZ() * 3, rot.getOpposite()),
                    PortDef.make(x - dir.getStepX() - rot.getStepX() * 3, y, z - dir.getStepZ() - rot.getStepZ() * 3, rot.getOpposite()),
            };
        }
        return this.fluidPortDefs;
    }

    /** {@code getCoolantPort()}: the four coolant-line cells combined into one passthrough def. */
    public PortDef getCoolantPort() {
        if (this.coolantPortDef == null) {
            Direction dir = this.getBlockState().getValue(ChemFactoryBlock.FACING);
            Direction rot = TilePortShapes.rotation(dir);
            int x = this.worldPosition.getX();
            int y = this.worldPosition.getY();
            int z = this.worldPosition.getZ();
            this.coolantPortDef = PortDef.combine(
                    PortDef.make(x + rot.getStepX() + dir.getStepX() * 2, y, z + rot.getStepZ() + dir.getStepZ() * 2, dir),
                    PortDef.make(x - rot.getStepX() + dir.getStepX() * 2, y, z - rot.getStepZ() + dir.getStepZ() * 2, dir),
                    PortDef.make(x + rot.getStepX() - dir.getStepX() * 2, y, z + rot.getStepZ() - dir.getStepZ() * 2, dir.getOpposite()),
                    PortDef.make(x - rot.getStepX() - dir.getStepX() * 2, y, z - rot.getStepZ() - dir.getStepZ() * 2, dir.getOpposite())
            );
        }
        return this.coolantPortDef;
    }

    /** {@code getIOPos()}: the four outer fluid cells one step beyond the footprint, with their outward dirs. */
    public com.hbm.port.api.tile.DirPos[] getIOPos() {
        Direction dir = this.getBlockState().getValue(ChemFactoryBlock.FACING);
        Direction rot = TilePortShapes.rotation(dir);
        int x = this.worldPosition.getX();
        int y = this.worldPosition.getY();
        int z = this.worldPosition.getZ();
        return new com.hbm.port.api.tile.DirPos[] {
                new com.hbm.port.api.tile.DirPos(new BlockPos(x + dir.getStepX() + rot.getStepX() * 3, y, z + dir.getStepZ() + rot.getStepZ() * 3), rot),
                new com.hbm.port.api.tile.DirPos(new BlockPos(x - dir.getStepX() + rot.getStepX() * 3, y, z - dir.getStepZ() + rot.getStepZ() * 3), rot),
                new com.hbm.port.api.tile.DirPos(new BlockPos(x + dir.getStepX() - rot.getStepX() * 3, y, z + dir.getStepZ() - rot.getStepZ() * 3), rot.getOpposite()),
                new com.hbm.port.api.tile.DirPos(new BlockPos(x - dir.getStepX() - rot.getStepX() * 3, y, z - dir.getStepZ() - rot.getStepZ() * 3), rot.getOpposite()),
        };
    }

    /** Conditional access: through an IO cell above its outward neighbour, only that module's slots. */
    @Override public int[] getAccessibleSlotsFromSide(BlockPos from, Direction side) {
        com.hbm.port.api.tile.DirPos[] io = getIOPos();
        for (int i = 0; i < io.length; i++) {
            if (io[i].compare(from.getX() + io[i].dir().getStepX(), from.getY(), from.getZ() + io[i].dir().getStepZ())) {
                return new int[] {
                        5 + i * 7, 6 + i * 7, 7 + i * 7,
                        8, 9, 10,
                        15, 16, 17,
                        22, 23, 24,
                        29, 30, 31
                };
            }
        }
        return getSlotsForFace(side);
    }

    /** Conditional {@code canInsertItem(x, y, z, ...)} delegates to the slot validity check. */
    @Override public boolean canInsertItem(BlockPos from, int slot, ItemStack stack, Direction side) {
        return this.canPlaceItem(slot, stack);
    }

    /** Conditional {@code canExtractItem(x, y, z, ...)} delegates to the face extract check. */
    @Override public boolean canExtractItem(BlockPos from, int slot, ItemStack stack, Direction side) {
        return this.canTakeItemThroughFace(slot, stack, side);
    }

    /**
     * {@code DelegateChemicalFactoy} (original spelling kept in the port's notes): the coolant-line
     * delegate. Only the water and spent-steam tanks are reachable through it, so the proxies on
     * the coolant cells access coolant but not the recipe fluids.
     */
    public class DelegateChemicalFactory implements IFluidStandardTransceiver {
        @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[] {ChemFactoryEntity.this.water}; }
        @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[] {ChemFactoryEntity.this.lps}; }
        @Override public HbmFluidTank[] getAllTanks() { return ChemFactoryEntity.this.getAllTanks(); }
        @Override public boolean isLoaded() { return ChemFactoryEntity.this.isLoaded(); }
    }

    /// FLUID AND POWER NETWORKS ///

    @Override public HbmFluidTank[] getAllTanks() {
        HbmFluidTank[] tanks = new HbmFluidTank[TANK_COUNT * 2 + 2];
        System.arraycopy(this.inputTanks, 0, tanks, 0, TANK_COUNT);
        System.arraycopy(this.outputTanks, 0, tanks, TANK_COUNT, TANK_COUNT);
        tanks[TANK_COUNT * 2] = this.water;
        tanks[TANK_COUNT * 2 + 1] = this.lps;
        return tanks;
    }

    /** {@code getSendingTanks()}: the twelve recipe outputs; spent steam goes through the coolant delegate. */
    @Override public HbmFluidTank[] getSendingTanks() { return this.outputTanks; }

    /** {@code getReceivingTanks()}: the twelve recipe inputs; water goes through the coolant delegate. */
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

    @Override public void setRemoved() {
        this.loaded = false;
        destroyPorts();
        super.setRemoved();
    }

    /** {@code TileEntityLoadedBase.onChunkUnload}/{@code invalidate}: the port nodes leave with the tile. */
    private void destroyPorts() {
        if (this.level instanceof ServerLevel serverLevel) {
            this.ports.destroyAllPorts(serverLevel);
            if (this.coolantInPort != null) this.coolantInPort.disableIfPresent(serverLevel);
            if (this.coolantOutPort != null) this.coolantOutPort.disableIfPresent(serverLevel);
        }
    }

    /// NBT ///

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        for (int i = 0; i < TANK_COUNT; i++) {
            this.inputTanks[i].readFromNBT(tag, "i" + i);
            this.outputTanks[i].readFromNBT(tag, "o" + i);
        }
        this.water.readFromNBT(tag, "w");
        this.lps.readFromNBT(tag, "s");
        this.power = tag.getLong("power");
        this.maxPower = tag.getLong("maxPower");
        for (int i = 0; i < MODULES; i++) {
            this.progress[i] = tag.getDouble("progress" + i);
            this.recipe[i] = tag.getString("recipe" + i);
        }
        this.restrictedMode = tag.getBoolean("restrictedMode");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        for (int i = 0; i < TANK_COUNT; i++) {
            this.inputTanks[i].writeToNBT(tag, "i" + i);
            this.outputTanks[i].writeToNBT(tag, "o" + i);
        }
        this.water.writeToNBT(tag, "w");
        this.lps.writeToNBT(tag, "s");
        tag.putLong("power", this.power);
        tag.putLong("maxPower", this.maxPower);
        for (int i = 0; i < MODULES; i++) {
            tag.putDouble("progress" + i, this.progress[i]);
            tag.putString("recipe" + i, this.recipe[i]);
        }
        tag.putBoolean("restrictedMode", this.restrictedMode);
    }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED || type == UpgradeType.POWER || type == UpgradeType.OVERDRIVE;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_chemical_factory"));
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
