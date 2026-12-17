package com.hbm.port.machine.assemblyfactory;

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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineAssemblyFactory}.
 *
 * <p>Values are the original ones: 60 slots, four independent assembler modules of 14 slots each
 * (template, twelve inputs, one output), an energy buffer that is at least 1,000,000 HE and
 * otherwise {@code sum(recipe.power * 100)}, four 4,000 mB recipe input tanks, four 4,000 mB
 * recipe output tanks, a 4,000 mB water tank and a 4,000 mB low-pressure-steam tank. Every module
 * is stepped with the original {@code speed * 2} and {@code pow * 2} multipliers, so the factory
 * processes twice as fast as the assembly machine at twice the power, and each module that
 * processed consumes 100 mB of water and produces 100 mB of spent steam.</p>
 *
 * <p>Deviations, documented in {@code merge/assemblyfactory/NOTES.md}: the original
 * {@code TilePort}/{@code TileEntityProxyDyn} machinery is replaced by the ring proxies of
 * {@link AssemblyFactoryPartEntity}; {@code Library.chargeTEFromItems} is omitted because the port
 * has no {@code IBatteryItem} API, so the battery slot is inert; {@code networkPackNT} is replaced
 * by {@link ContainerData}; the audio loop, the client arm animation, the upgrade-info provider, the
 * redstone-over-radio interface and the recipe-selector screen are not ported (the four module
 * buttons cycle the ported recipes instead); {@code UpgradeManagerNT.checkSlots} has no equivalent
 * and the upgrade slots are simply read.</p>
 */
public class AssemblyFactoryEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IEnergyReceiver, IUpgradeInfoProvider {
    /** The model reaches outside the core cell. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    /** {@code new FluidTank(Fluids.NONE, 4_000)}. */
    public static final int TANK_CAPACITY = 4_000;
    /** {@code maxPower} floor: {@code BobMathUtil.max(power, maxPower, 1_000_000)}. */
    public static final long BASE_MAX_POWER = 1_000_000L;
    /** {@code super(60)}. */
    public static final int INVENTORY_SIZE = 60;
    public static final int MODULE_COUNT = 4;
    public static final int MODULE_SLOTS = 14;
    /** {@code 100} mB of water per processed module and tick. */
    public static final int COOLANT_PER_OPERATION = 100;

    public static final int SLOT_BATTERY = 0;
    /** {@code upgradeManager.checkSlots(slots, 1, 3)}: three upgrade slots. */
    public static final int SLOT_UPGRADE = 1;
    public static final int UPGRADE_SLOTS = 3;
    /** {@code 4 + i * 14}: the blueprint slot of a module. */
    public static final int SLOT_TEMPLATE = 4;
    /** {@code 5 + i * 14}: the first of a module's twelve item inputs. */
    public static final int SLOT_INPUT = 5;
    public static final int INPUT_COUNT = 12;
    /** {@code 17 + i * 14}: the output slot of a module. */
    public static final int SLOT_OUTPUT = 17;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_MAX_POWER_LOW = 2;
    public static final int DATA_MAX_POWER_HIGH = 3;
    public static final int DATA_MODULE_PROGRESS = 4;
    public static final int DATA_MODULE_ACTIVE = 8;
    public static final int DATA_MODULE_RECIPE = 12;
    public static final int DATA_MODULE_RECIPES = 16;
    public static final int DATA_INPUT_FILL = 20;
    public static final int DATA_INPUT_TYPE = 24;
    public static final int DATA_OUTPUT_FILL = 28;
    public static final int DATA_OUTPUT_TYPE = 32;
    public static final int DATA_WATER = 36;
    public static final int DATA_STEAM = 37;
    public static final int DATA_CAN_COOL = 38;
    public static final int DATA_COUNT = 39;

    /** {@code inputTanks}: one 4,000 mB recipe tank per module. */
    public final HbmFluidTank[] inputTanks = new HbmFluidTank[MODULE_COUNT];
    /** {@code outputTanks}: one 4,000 mB recipe tank per module. */
    public final HbmFluidTank[] outputTanks = new HbmFluidTank[MODULE_COUNT];
    /** {@code water = new FluidTank(Fluids.WATER, 4_000)}. */
    public final HbmFluidTank water = new HbmFluidTank(HbmFluids.WATER, TANK_CAPACITY);
    /** {@code lps = new FluidTank(Fluids.SPENTSTEAM, 4_000)}. */
    public final HbmFluidTank steam = new HbmFluidTank(HbmFluids.SPENTSTEAM, TANK_CAPACITY);

    public long power;
    public long maxPower = BASE_MAX_POWER;

    private final Module[] modules = new Module[MODULE_COUNT];
    /** Server loop state for the original {@code ELECTRIC_MOTOR_LOOP} client loop. */
    public final LoopAudio loopAudio = new LoopAudio();
    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            if (index == DATA_POWER_LOW) return ShortSync.low((int) Math.min(power, Integer.MAX_VALUE));
            if (index == DATA_POWER_HIGH) return ShortSync.high((int) Math.min(power, Integer.MAX_VALUE));
            if (index == DATA_MAX_POWER_LOW) return ShortSync.low((int) Math.min(maxPower, Integer.MAX_VALUE));
            if (index == DATA_MAX_POWER_HIGH) return ShortSync.high((int) Math.min(maxPower, Integer.MAX_VALUE));
            if (index >= DATA_MODULE_PROGRESS && index < DATA_MODULE_PROGRESS + MODULE_COUNT) return (int) Math.round(modules[index - DATA_MODULE_PROGRESS].progress * 1000D);
            if (index >= DATA_MODULE_ACTIVE && index < DATA_MODULE_ACTIVE + MODULE_COUNT) return modules[index - DATA_MODULE_ACTIVE].didProcess ? 1 : 0;
            if (index >= DATA_MODULE_RECIPE && index < DATA_MODULE_RECIPE + MODULE_COUNT) return modules[index - DATA_MODULE_RECIPE].recipeIndex();
            if (index >= DATA_MODULE_RECIPES && index < DATA_MODULE_RECIPES + MODULE_COUNT) return modules[index - DATA_MODULE_RECIPES].availableRecipes().size();
            if (index >= DATA_INPUT_FILL && index < DATA_INPUT_FILL + MODULE_COUNT) return inputTanks[index - DATA_INPUT_FILL].getFill();
            if (index >= DATA_INPUT_TYPE && index < DATA_INPUT_TYPE + MODULE_COUNT) return inputTanks[index - DATA_INPUT_TYPE].getTankType().getId();
            if (index >= DATA_OUTPUT_FILL && index < DATA_OUTPUT_FILL + MODULE_COUNT) return outputTanks[index - DATA_OUTPUT_FILL].getFill();
            if (index >= DATA_OUTPUT_TYPE && index < DATA_OUTPUT_TYPE + MODULE_COUNT) return outputTanks[index - DATA_OUTPUT_TYPE].getTankType().getId();
            if (index == DATA_WATER) return water.getFill();
            if (index == DATA_STEAM) return steam.getFill();
            if (index == DATA_CAN_COOL) return canCool() ? 1 : 0;
            return 0;
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public AssemblyFactoryEntity(BlockPos pos, BlockState state) {
        super(AssemblyFactoryRegistration.MACHINE_ASSEMBLY_FACTORY_ENTITY.get(), pos, state);
        for (int i = 0; i < MODULE_COUNT; i++) {
            this.inputTanks[i] = new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY);
            this.outputTanks[i] = new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY);
            this.modules[i] = new Module(i);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AssemblyFactoryEntity factory) {
        factory.tick();
    }

    /** {@code TileEntityMachineAssemblyFactory.updateEntity}, server side, minus ports/audio/packets. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.maxPower <= 0) this.maxPower = 10_000_000L;

        long nextMaxPower = 0L;
        for (Module module : this.modules) {
            AssemblyFactoryRecipe recipe = module.recipe();
            if (recipe != null) nextMaxPower += recipe.power() * 100L;
        }
        this.maxPower = Math.max(Math.max(this.power, nextMaxPower), BASE_MAX_POWER);

        // Library.chargeTEFromItems(slots, 0, power, maxPower), after the maxPower recompute.
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.maxPower);
        if (this.power != powerBeforeBattery) this.setChanged();

        int speedLevel = Math.min(upgradeLevel(UpgradeType.SPEED), 3);
        int powerLevel = Math.min(upgradeLevel(UpgradeType.POWER), 3);
        int overdriveLevel = Math.min(upgradeLevel(UpgradeType.OVERDRIVE), 3);

        double speed = 1D;
        double pow = 1D;
        speed += speedLevel / 3D;
        speed += overdriveLevel;
        pow -= powerLevel * 0.25D;
        pow += speedLevel;
        pow += overdriveLevel * 10D / 3D;

        boolean changed = false;
        boolean cooling = canCool();

        for (int i = 0; i < MODULE_COUNT; i++) {
            Module module = this.modules[i];
            double oldProgress = module.progress;
            boolean oldActive = module.didProcess;
            String oldRecipe = module.recipe;

            module.update(speed * 2D, pow * 2D, cooling, this.items.get(SLOT_TEMPLATE + i * MODULE_SLOTS));

            changed |= oldProgress != module.progress || oldActive != module.didProcess || !oldRecipe.equals(module.recipe);
            if (module.didProcess) {
                this.water.setFill(this.water.getFill() - COOLANT_PER_OPERATION);
                this.steam.setFill(this.steam.getFill() + COOLANT_PER_OPERATION);
            }
        }

        if (changed) this.setChanged();
        boolean anyActive = false;
        for (Module module : this.modules) if (module.didProcess()) anyActive = true;
        this.loopAudio.tick(this.level, this.worldPosition, anyActive, LoopAudio.MOTOR);
    }

    /** {@code canCool()}: {@code water.getFill() >= 100 && lps.getFill() <= lps.getMaxFill() - 100}. */
    public boolean canCool() {
        return this.water.getFill() >= COOLANT_PER_OPERATION && this.steam.getFill() <= this.steam.getMaxFill() - COOLANT_PER_OPERATION;
    }

    private int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE, SLOT_UPGRADE + UPGRADE_SLOTS - 1);
        return this.upgradeManager.getLevel(type);
    }

    /// MODULES ///

    public Module module(int index) { return this.modules[index]; }

    /** Recipe cycler used by the four module buttons in place of the original selector screen. */
    public void cycleRecipe(int module, int direction) {
        if (this.level == null || this.level.isClientSide) return;
        Module target = this.modules[module];
        List<AssemblyFactoryRecipe> available = target.availableRecipes();
        if (available.isEmpty()) {
            target.setRecipe(null, false);
            return;
        }
        int index = target.recipeIndex();
        int next = index < 0 ? (direction >= 0 ? 0 : available.size() - 1) : Math.floorMod(index + direction, available.size());
        target.setRecipe(available.get(next).getId().toString(), false);
        this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 2);
    }

    /**
     * One {@code ModuleMachineAssembler} of the original. The original module owns the recipe,
     * progress and process logic; here it reads the factory's slots, power and level.
     */
    public final class Module {
        private final int index;
        private String recipe = "null";
        private double progress;
        private boolean didProcess;
        private boolean restrictedMode;

        private Module(int index) { this.index = index; }

        public int index() { return this.index; }
        public double progress() { return this.progress; }
        public boolean didProcess() { return this.didProcess; }
        public boolean restrictedMode() { return this.restrictedMode; }
        public String recipeId() { return this.recipe; }

        public int templateSlot() { return SLOT_TEMPLATE + this.index * MODULE_SLOTS; }
        public int inputSlot(int local) { return SLOT_INPUT + this.index * MODULE_SLOTS + local; }
        public int outputSlot() { return SLOT_OUTPUT + this.index * MODULE_SLOTS; }

        @Nullable
        public AssemblyFactoryRecipe recipe() {
            return AssemblyFactoryRecipes.byId(AssemblyFactoryEntity.this.level, this.recipe);
        }

        /** {@code GUIScreenRecipeSelector}'s result plus the port's button: {@code ror} stays false. */
        public void setRecipe(@Nullable String id, boolean ror) {
            this.recipe = id == null || id.isEmpty() ? "null" : id;
            this.restrictedMode = ror;
            this.progress = 0D;
            AssemblyFactoryEntity.this.setChanged();
        }

        public List<AssemblyFactoryRecipe> availableRecipes() {
            return AssemblyFactoryRecipes.available(AssemblyFactoryEntity.this.level,
                    BlueprintItem.pool(AssemblyFactoryEntity.this.items.get(templateSlot())));
        }

        /** Index of the stored recipe in the deterministic available list, or -1. */
        public int recipeIndex() {
            if (AssemblyFactoryEntity.this.level == null) return -1;
            List<AssemblyFactoryRecipe> available = availableRecipes();
            for (int i = 0; i < available.size(); i++) {
                if (available.get(i).getId().toString().equals(this.recipe)) return i;
            }
            return -1;
        }

        /** {@code ModuleMachineBase.update}: pool gate, tank conformance, process or reset progress. */
        private void update(double speed, double powerMultiplier, boolean extraCondition, ItemStack blueprint) {
            AssemblyFactoryRecipe selected = recipe();

            if (selected == null) {
                ensureRecipeSelected();
                selected = recipe();
            }

            if (selected != null && selected.pool() != null && !selected.pool().equals(BlueprintItem.pool(blueprint))) {
                this.didProcess = false;
                this.progress = 0D;
                this.recipe = "null";
                return;
            }

            setupTanks(selected);
            this.didProcess = false;

            if (extraCondition && canProcess(selected, speed, powerMultiplier)) {
                process(selected, speed, powerMultiplier);
                this.didProcess = true;
            } else {
                this.progress = 0D;
            }
        }

        /** First recipe of the current blueprint pool, like the port's assembly machine selector. */
        private void ensureRecipeSelected() {
            if (AssemblyFactoryEntity.this.level == null || AssemblyFactoryEntity.this.level.isClientSide) return;
            if (!"null".equals(this.recipe) && !this.recipe.isEmpty()) return;
            List<AssemblyFactoryRecipe> available = availableRecipes();
            if (available.isEmpty()) return;
            this.recipe = available.get(0).getId().toString();
            this.progress = 0D;
        }

        /**
         * {@code ModuleMachineBase.setupTanks} plus {@code ModuleMachineAssembler.setupTanks}: the two
         * module tanks are conformed to the recipe fluid (a type change voids them, like
         * {@code FluidTank.conform}) and resized to {@code max(fill, amount * 2, 4000)}; a tank the
         * recipe does not use is reset, exactly like {@code FluidTank.resetTank}.
         */
        private void setupTanks(@Nullable AssemblyFactoryRecipe selected) {
            if (selected == null) return;
            conform(inputTanks[this.index], selected.inputFluid(), selected.inputFluidAmount());
            conform(outputTanks[this.index], selected.outputFluid(), selected.outputFluidAmount());
        }

        private void conform(HbmFluidTank tank, @Nullable HbmFluid fluid, int amount) {
            if (fluid == null) {
                tank.resetTank();
                return;
            }
            tank.setTankType(fluid);
            tank.withPressure(0);
            tank.changeTankSize(Math.max(Math.max(tank.getFill(), amount * 2), TANK_CAPACITY));
        }

        /** {@code ModuleMachineBase.canProcess}, including the original auto-switch group restart. */
        public boolean canProcess(@Nullable AssemblyFactoryRecipe selected, double speed, double powerMultiplier) {
            if (selected == null) return false;

            if (selected.group() != null && !items.get(inputSlot(0)).isEmpty()) {
                ItemStack itemToSwitchBy = items.get(inputSlot(0));
                for (AssemblyFactoryRecipe next : AssemblyFactoryRecipes.inGroup(AssemblyFactoryEntity.this.level, selected.group())) {
                    if (next.getId().toString().equals(this.recipe) || next.inputCount() == 0) continue;
                    if (next.input(0).test(itemToSwitchBy)) {
                        this.recipe = next.getId().toString();
                        return false;
                    }
                }
            }

            if (powerMultiplier != 1D && AssemblyFactoryEntity.this.power < selected.power() * powerMultiplier) return false;
            if (powerMultiplier == 1D && AssemblyFactoryEntity.this.power < selected.power()) return false;
            if (!hasInput(selected)) return false;
            return canFitOutput(selected);
        }

        /** {@code ModuleMachineBase.hasInput}: positional inputs with the recipe counts. */
        private boolean hasInput(AssemblyFactoryRecipe selected) {
            for (int i = 0; i < Math.min(selected.inputCount(), INPUT_COUNT); i++) {
                ItemStack stack = items.get(inputSlot(i));
                if (stack.getCount() < selected.count(i) || !selected.input(i).test(stack)) return false;
            }
            if (selected.inputFluid() != null && inputTanks[this.index].getFill() < selected.inputFluidAmount()) return false;
            return true;
        }

        /** {@code ModuleMachineBase.canFitOutput}. */
        private boolean canFitOutput(AssemblyFactoryRecipe selected) {
            ItemStack existing = items.get(outputSlot());
            if (!existing.isEmpty()) {
                ItemStack single = selected.output();
                if (!ItemStack.isSameItemSameTags(existing, single)) return false;
                if (existing.getCount() + single.getCount() > existing.getMaxStackSize()) return false;
            }
            if (selected.outputFluid() == null) return true;
            HbmFluidTank tank = outputTanks[this.index];
            return tank.getFill() + selected.outputFluidAmount() <= tank.getMaxFill();
        }

        /** {@code ModuleMachineBase.process}. */
        private void process(AssemblyFactoryRecipe selected, double speed, double powerMultiplier) {
            if (this.restrictedMode) speed *= 0.25D;
            AssemblyFactoryEntity.this.power -= powerMultiplier == 1D ? selected.power() : (long) (selected.power() * powerMultiplier);
            double step = Math.min(speed / selected.duration(), 1D);
            this.progress += step;

            if (this.progress >= 1D) {
                consumeInput(selected);
                produceItem(selected);
                if (canProcess(selected, speed, powerMultiplier)) this.progress -= 1D;
                else this.progress = 0D;
            }
        }

        /** {@code ModuleMachineBase.consumeInput}. */
        private void consumeInput(AssemblyFactoryRecipe selected) {
            for (int i = 0; i < Math.min(selected.inputCount(), INPUT_COUNT); i++) {
                ItemStack stack = items.get(inputSlot(i));
                stack.shrink(selected.count(i));
                if (stack.isEmpty()) items.set(inputSlot(i), ItemStack.EMPTY);
            }
            if (selected.inputFluid() != null) {
                HbmFluidTank tank = inputTanks[this.index];
                tank.setFill(tank.getFill() - selected.inputFluidAmount());
            }
        }

        /** {@code ModuleMachineBase.produceItem}. */
        private void produceItem(AssemblyFactoryRecipe selected) {
            ItemStack output = selected.output();
            ItemStack existing = items.get(outputSlot());
            if (existing.isEmpty()) items.set(outputSlot(), output);
            else existing.grow(output.getCount());
            if (selected.outputFluid() != null) {
                HbmFluidTank tank = outputTanks[this.index];
                tank.setFill(tank.getFill() + selected.outputFluidAmount());
            }
        }

        /** {@code ModuleMachineBase.isItemValid}, ignoring the stack size like the original. */
        public boolean isItemValid(int slot, ItemStack stack) {
            AssemblyFactoryRecipe selected = recipe();
            if (selected == null) return false;
            int local = slot - inputSlot(0);
            if (local < 0 || local >= INPUT_COUNT) return false;

            if (local < selected.inputCount() && selected.input(local).test(stack)) return true;
            if (selected.group() != null && local == 0) {
                for (AssemblyFactoryRecipe next : AssemblyFactoryRecipes.inGroup(AssemblyFactoryEntity.this.level, selected.group())) {
                    if (next.inputCount() > 0 && next.input(0).test(stack)) return true;
                }
            }
            return false;
        }

        /** {@code ModuleMachineBase.isSlotClogged}: an input slot holding an item the recipe rejects. */
        public boolean isSlotClogged(int slot) {
            if (slot < inputSlot(0) || slot >= inputSlot(0) + INPUT_COUNT) return false;
            ItemStack stack = items.get(slot);
            if (stack.isEmpty()) return false;
            return !isItemValid(slot, stack);
        }

        private void load(CompoundTag tag) {
            this.progress = tag.getDouble("progress" + this.index);
            this.recipe = tag.getString("recipe" + this.index);
            this.restrictedMode = tag.getBoolean("restrictedMode");
        }

        private void save(CompoundTag tag) {
            tag.putDouble("progress" + this.index, this.progress);
            tag.putString("recipe" + this.index, this.recipe);
            tag.putBoolean("restrictedMode", this.restrictedMode);
        }
    }

    /// MENU AND INVENTORY ///

    public ContainerData data() { return this.data; }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.machineAssemblyFactory"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new AssemblyFactoryMenu(id, inventory, this, this.data);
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

    /** {@code getAccessibleSlotsFromSide}: the twelve inputs and the output of every module. */
    @Override public int[] getSlotsForFace(Direction side) {
        int[] slots = new int[MODULE_COUNT * (INPUT_COUNT + 1)];
        for (int module = 0; module < MODULE_COUNT; module++) {
            for (int local = 1; local <= INPUT_COUNT + 1; local++) {
                slots[module * (INPUT_COUNT + 1) + local - 1] = SLOT_TEMPLATE + module * MODULE_SLOTS + local;
            }
        }
        return slots;
    }

    /** {@code isItemValidForSlot}. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_BATTERY) return true;
        if (slot >= SLOT_UPGRADE && slot < SLOT_UPGRADE + UPGRADE_SLOTS) return stack.getItem() instanceof MachineUpgradeItem;
        for (int i = 0; i < MODULE_COUNT; i++) {
            if (slot == SLOT_TEMPLATE + i * MODULE_SLOTS) return stack.getItem() instanceof BlueprintItem;
        }
        for (int i = 0; i < MODULE_COUNT; i++) {
            if (this.modules[i].isItemValid(slot, stack)) return true;
        }
        return false;
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return this.canPlaceItem(slot, stack);
    }

    /** {@code canExtractItem}: every module output and every input slot clogged with a wrong item. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        for (int i = 0; i < MODULE_COUNT; i++) {
            if (slot == this.modules[i].outputSlot()) return true;
            if (this.modules[i].isSlotClogged(slot)) return true;
        }
        return false;
    }

    /// FLUID AND POWER NETWORKS ///

    /** {@code allTanks}: four recipe inputs, four recipe outputs, water and low-pressure steam. */
    @Override public HbmFluidTank[] getAllTanks() {
        HbmFluidTank[] tanks = new HbmFluidTank[MODULE_COUNT * 2 + 2];
        for (int i = 0; i < MODULE_COUNT; i++) {
            tanks[i] = this.inputTanks[i];
            tanks[MODULE_COUNT + i] = this.outputTanks[i];
        }
        tanks[tanks.length - 2] = this.water;
        tanks[tanks.length - 1] = this.steam;
        return tanks;
    }

    @Override public HbmFluidTank[] getReceivingTanks() {
        return new HbmFluidTank[]{this.inputTanks[0], this.inputTanks[1], this.inputTanks[2], this.inputTanks[3], this.water};
    }

    @Override public HbmFluidTank[] getSendingTanks() {
        return new HbmFluidTank[]{this.outputTanks[0], this.outputTanks[1], this.outputTanks[2], this.outputTanks[3], this.steam};
    }

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = Math.max(0L, Math.min(power, this.maxPower)); }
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
        for (int i = 0; i < MODULE_COUNT; i++) {
            this.inputTanks[i].readFromNBT(tag, "i" + i);
            this.outputTanks[i].readFromNBT(tag, "o" + i);
            this.modules[i].load(tag);
        }
        this.water.readFromNBT(tag, "w");
        this.steam.readFromNBT(tag, "s");
        this.power = tag.getLong("power");
        this.maxPower = tag.getLong("maxPower");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        for (int i = 0; i < MODULE_COUNT; i++) {
            this.inputTanks[i].writeToNBT(tag, "i" + i);
            this.outputTanks[i].writeToNBT(tag, "o" + i);
            this.modules[i].save(tag);
        }
        this.water.writeToNBT(tag, "w");
        this.steam.writeToNBT(tag, "s");
        tag.putLong("power", this.power);
        tag.putLong("maxPower", this.maxPower);
    }

    /** Fluid tank by GUI index: 0..3 recipe inputs, 4..7 recipe outputs, 8 water, 9 steam. */
    public HbmFluidTank tank(int index) {
        if (index < MODULE_COUNT) return this.inputTanks[index];
        if (index < MODULE_COUNT * 2) return this.outputTanks[index - MODULE_COUNT];
        return index == MODULE_COUNT * 2 ? this.water : this.steam;
    }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED || type == UpgradeType.POWER || type == UpgradeType.OVERDRIVE;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_assembly_factory"));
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
