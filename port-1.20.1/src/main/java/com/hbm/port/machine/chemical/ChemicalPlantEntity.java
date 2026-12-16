package com.hbm.port.machine.chemical;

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
import com.hbm.port.fluid.container.FluidContainerSlots;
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
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineChemicalPlant}.
 *
 * <p>Values are the original ones: 22 slots, six 24,000 mB tanks (three in, three out), an energy
 * buffer that is at least 100,000 HE and otherwise {@code recipe.power * 100}, and the original
 * per-tick recipe step {@code min(speed / duration, 1)}. Power is drawn per tick and the operation
 * only completes once progress reaches 1, consuming the item and fluid inputs and adding the
 * outputs. Speed, power and overdrive upgrades use the original formulas
 * {@code speed = 1 + speed / 3 + overdrive} and
 * {@code pow = 1 - power * 0.25 + speed + overdrive * 10 / 3}. Output tanks and input tanks are
 * retyped every tick from the selected recipe, voiding contents on a type or pressure change,
 * exactly like {@code FluidTank.conform}/{@code resetTank}.</p>
 *
 * <p>Deviations, all documented in {@code merge/chemplant/NOTES.md}:
 * {@code Library.chargeTEFromItems} is omitted because the port has no {@code IBatteryItem} API, so
 * the battery slot is inert; {@code TilePort}/{@code setupAllPorts} are replaced by the eight
 * passive ring proxies; {@code networkPackNT} is replaced by {@link ContainerData}; the meteorite
 * sword easter egg, the audio loop, the client animation, the upgrade info provider, the redstone
 * over radio interface and {@code IFluidCopiable} are not ported because those systems or items do
 * not exist in this slice; {@code UpgradeManagerNT.checkSlots} has no equivalent and the upgrade
 * slots are simply read.</p>
 */
public class ChemicalPlantEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IEnergyReceiver, IUpgradeInfoProvider {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 1, worldPosition.getY(), worldPosition.getZ() - 1,
                worldPosition.getX() + 2, worldPosition.getY() + 3, worldPosition.getZ() + 2);
    }

    /** {@code maxPower = 100_000} and {@code BobMathUtil.max(power, maxPower, 100_000)}. */
    public static final long BASE_MAX_POWER = 100_000L;
    /** {@code new FluidTank(Fluids.NONE, 24_000)}. */
    public static final int TANK_CAPACITY = 24_000;
    /** {@code super(22)}. */
    public static final int INVENTORY_SIZE = 22;
    public static final int TANK_COUNT = 3;

    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_BLUEPRINT = 1;
    public static final int SLOT_UPGRADE_SPEED = 2;
    public static final int SLOT_UPGRADE_POWER = 3;
    public static final int SLOT_ITEM_INPUT = 4;
    public static final int SLOT_ITEM_OUTPUT = 7;
    public static final int SLOT_FLUID_INPUT = 10;
    public static final int SLOT_FLUID_INPUT_OUT = 13;
    public static final int SLOT_FLUID_OUTPUT = 16;
    public static final int SLOT_FLUID_OUTPUT_OUT = 19;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_TANK_FILL = 2;
    public static final int DATA_TANK_TYPE = 8;
    public static final int DATA_PROGRESS = 14;
    public static final int DATA_DID_PROCESS = 15;
    public static final int DATA_MAX_POWER_LOW = 16;
    public static final int DATA_MAX_POWER_HIGH = 17;
    public static final int DATA_RECIPE_INDEX = 18;
    public static final int DATA_AVAILABLE_COUNT = 19;
    public static final int DATA_RESTRICTED = 20;
    public static final int DATA_COUNT = 21;

    /** {@code inputTanks}: three 24,000 mB tanks conformed to the recipe's fluid inputs. */
    public final HbmFluidTank[] inputTanks = {
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY)
    };
    /** {@code outputTanks}: three 24,000 mB tanks conformed to the recipe's fluid outputs. */
    public final HbmFluidTank[] outputTanks = {
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY)
    };

    public long power;
    public long maxPower = BASE_MAX_POWER;
    public double progress;
    public boolean didProcess;
    /** Client-side render animation (original {@code anim}/{@code prevAnim}/{@code frame}). */
    public int anim;
    public int prevAnim;
    public boolean frame;
    /** Recipe fluid display colour averaged on the server and synced in the update tag. */
    public int renderColorR;
    public int renderColorG;
    public int renderColorB;
    public int renderColors;
    private boolean renderSyncInit;
    private boolean syncedDidProcess;
    private int syncedColor;
    /** Server loop state for the original {@code CHEMPLANT_LOOP} client loop. */
    public final LoopAudio loopAudio = new LoopAudio();
    public boolean restrictedMode;

    private String recipe = "null";
    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            if (index == DATA_POWER_LOW) return ShortSync.low((int) Math.min(power, Integer.MAX_VALUE));
            if (index == DATA_POWER_HIGH) return ShortSync.high((int) Math.min(power, Integer.MAX_VALUE));
            if (index >= DATA_TANK_FILL && index < DATA_TANK_FILL + TANK_COUNT * 2) {
                HbmFluidTank tank = tank(index - DATA_TANK_FILL);
                return tank.getFill();
            }
            if (index >= DATA_TANK_TYPE && index < DATA_TANK_TYPE + TANK_COUNT * 2) {
                return tank(index - DATA_TANK_TYPE).getTankType().getId();
            }
            if (index == DATA_PROGRESS) return (int) Math.round(progress * 1000D);
            if (index == DATA_DID_PROCESS) return didProcess ? 1 : 0;
            if (index == DATA_MAX_POWER_LOW) return ShortSync.low((int) Math.min(maxPower, Integer.MAX_VALUE));
            if (index == DATA_MAX_POWER_HIGH) return ShortSync.high((int) Math.min(maxPower, Integer.MAX_VALUE));
            if (index == DATA_RECIPE_INDEX) return recipeIndex();
            if (index == DATA_AVAILABLE_COUNT) return availableRecipes().size();
            if (index == DATA_RESTRICTED) return restrictedMode ? 1 : 0;
            return 0;
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public ChemicalPlantEntity(BlockPos pos, BlockState state) {
        super(ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ChemicalPlantEntity chemicalPlant) {
        chemicalPlant.tick();
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, ChemicalPlantEntity chemicalPlant) {
        chemicalPlant.clientTick();
    }

    /** Original client {@code updateEntity} branch: anim++, frame refreshed every 20 ticks. */
    public void clientTick() {
        this.prevAnim = this.anim;
        if (this.didProcess) this.anim++;
        if (this.level != null && this.level.getGameTime() % 20L == 0L) {
            this.frame = !this.level.getBlockState(this.worldPosition.above(3)).isAir();
        }
    }

    /** Computes the original renderer's averaged fluid colour from the selected recipe. */
    private void computeRenderColor() {
        int r = 0, g = 0, b = 0, colors = 0;
        ChemicalPlantRecipe selected = getRecipe();
        if (selected != null) {
            for (int i = 0; i < selected.fluidOutputCount(); i++) {
                int c = selected.fluidOutput(i).fluid().getColor();
                r += (c >> 16) & 0xFF;
                g += (c >> 8) & 0xFF;
                b += c & 0xFF;
                colors++;
            }
            if (colors == 0) {
                for (int i = 0; i < selected.fluidInputCount(); i++) {
                    int c = selected.fluidInput(i).fluid().getColor();
                    r += (c >> 16) & 0xFF;
                    g += (c >> 8) & 0xFF;
                    b += c & 0xFF;
                    colors++;
                }
            }
        }
        this.renderColorR = colors > 0 ? r / colors : 0;
        this.renderColorG = colors > 0 ? g / colors : 0;
        this.renderColorB = colors > 0 ? b / colors : 0;
        this.renderColors = colors;
    }

    private void syncRenderState() {
        this.computeRenderColor();
        int color = (this.renderColors << 24) | (this.renderColorR << 16) | (this.renderColorG << 8) | this.renderColorB;
        boolean changed = !this.renderSyncInit || this.syncedDidProcess != this.didProcess || this.syncedColor != color;
        this.renderSyncInit = true;
        this.syncedDidProcess = this.didProcess;
        this.syncedColor = color;
        if (changed && this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
    }

    @Override public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("r3didProcess", this.didProcess);
        tag.putInt("r3colorR", this.renderColorR);
        tag.putInt("r3colorG", this.renderColorG);
        tag.putInt("r3colorB", this.renderColorB);
        tag.putInt("r3colors", this.renderColors);
        return tag;
    }

    @Override public void handleUpdateTag(CompoundTag tag) {
        this.didProcess = tag.getBoolean("r3didProcess");
        this.renderColorR = tag.getInt("r3colorR");
        this.renderColorG = tag.getInt("r3colorG");
        this.renderColorB = tag.getInt("r3colorB");
        this.renderColors = tag.getInt("r3colors");
    }

    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) this.handleUpdateTag(packet.getTag());
    }

    /** {@code TileEntityMachineChemicalPlant.updateEntity}, server side, minus battery/ports/packets. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.maxPower <= 0) this.maxPower = 1_000_000L;

        ChemicalPlantRecipe selected = getRecipe();
        if (selected != null) this.maxPower = selected.power() * 100L;
        this.maxPower = Math.max(Math.max(this.power, this.maxPower), BASE_MAX_POWER);

        // Library.chargeTEFromItems(slots, 0, power, maxPower), after the maxPower recompute.
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.maxPower);
        boolean changed = this.power != powerBeforeBattery;

        for (int i = 0; i < TANK_COUNT; i++) {
            changed |= FluidContainerSlots.drainInto(inputTanks[i], items, SLOT_FLUID_INPUT + i, SLOT_FLUID_INPUT_OUT + i);
            changed |= FluidContainerSlots.fillFrom(outputTanks[i], items, SLOT_FLUID_OUTPUT + i, SLOT_FLUID_OUTPUT_OUT + i);
        }

        double speed = 1D;
        double pow = 1D;
        speed += Math.min(upgradeLevel(UpgradeType.SPEED), 3) / 3D;
        speed += Math.min(upgradeLevel(UpgradeType.OVERDRIVE), 3);
        pow -= Math.min(upgradeLevel(UpgradeType.POWER), 3) * 0.25D;
        pow += Math.min(upgradeLevel(UpgradeType.SPEED), 3);
        pow += Math.min(upgradeLevel(UpgradeType.OVERDRIVE), 3) * 10D / 3D;

        changed |= update(speed, pow);
        if (didProcess && items.get(SLOT_BATTERY).is(
                com.hbm.port.item.miscitems.MiscItemsRegistration.item("meteorite_sword_machined"))) {
            items.set(SLOT_BATTERY, new ItemStack(
                    com.hbm.port.item.miscitems.MiscItemsRegistration.item("meteorite_sword_treated")));
            changed = true;
        }
        if (changed) setChanged();
        this.syncRenderState();
        this.loopAudio.tick(this.level, this.worldPosition, this.didProcess, LoopAudio.CHEMPLANT);
    }

    /** {@code ModuleMachineBase.update}: pool gate, tank conformance, process or reset progress. */
    private boolean update(double speed, double powerMultiplier) {
        ChemicalPlantRecipe selected = getRecipe();

        if (selected != null && selected.pool() != null && !selected.pool().equals(BlueprintItem.pool(items.get(SLOT_BLUEPRINT)))) {
            didProcess = false;
            progress = 0D;
            recipe = "null";
            return true;
        }

        boolean changed = setupTanks(selected);
        didProcess = false;

        if (selected != null && canProcess(selected, speed, powerMultiplier)) {
            process(selected, speed, powerMultiplier);
            didProcess = true;
            return true;
        }

        changed |= progress != 0D;
        progress = 0D;
        return changed;
    }

    /** {@code ModuleMachineBase.setupTanks}: conform tanks, reset the ones the recipe does not use. */
    private boolean setupTanks(@Nullable ChemicalPlantRecipe selected) {
        if (selected == null) return false;
        boolean changed = false;
        for (int i = 0; i < TANK_COUNT; i++) {
            ChemicalPlantRecipe.FluidInput input = i < selected.fluidInputCount() ? selected.fluidInput(i) : null;
            ChemicalPlantRecipe.FluidOutput output = i < selected.fluidOutputCount() ? selected.fluidOutput(i) : null;
            changed |= conform(inputTanks[i], input == null ? null : input.fluid(), input == null ? 0 : input.pressure());
            changed |= conform(outputTanks[i], output == null ? null : output.fluid(), output == null ? 0 : output.pressure());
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
    public boolean canProcess(ChemicalPlantRecipe selected, double speed, double powerMultiplier) {
        if (selected == null) return false;
        if (powerMultiplier != 1D && this.power < selected.power() * powerMultiplier) return false;
        if (powerMultiplier == 1D && this.power < selected.power()) return false;
        if (!hasInput(selected)) return false;
        return canFitOutput(selected);
    }

    /** {@code ModuleMachineBase.hasInput}. */
    private boolean hasInput(ChemicalPlantRecipe selected) {
        for (int i = 0; i < selected.itemInputCount(); i++) {
            ItemStack stack = items.get(SLOT_ITEM_INPUT + i);
            if (stack.getCount() < selected.itemInput(i).count()) return false;
            if (!selected.itemInput(i).ingredient().test(stack)) return false;
        }
        for (int i = 0; i < selected.fluidInputCount(); i++) {
            if (inputTanks[i].getFill() < selected.fluidInput(i).amount()) return false;
        }
        return true;
    }

    /** {@code ModuleMachineBase.canFitOutput}. A weighted group slot must be empty to run. */
    private boolean canFitOutput(ChemicalPlantRecipe selected) {
        int offset = selected.weightedOutputCount() > 0 ? 1 : 0;
        if (offset == 1 && !items.get(SLOT_ITEM_OUTPUT).isEmpty()) return false;
        for (int i = 0; i < selected.itemOutputCount(); i++) {
            ItemStack existing = items.get(SLOT_ITEM_OUTPUT + offset + i);
            if (existing.isEmpty()) continue;
            ItemStack single = selected.itemOutput(i).stack();
            if (!ItemStack.isSameItem(existing, single)) return false;
            if (existing.getCount() + single.getCount() > existing.getMaxStackSize()) return false;
        }
        for (int i = 0; i < selected.fluidOutputCount(); i++) {
            if (selected.fluidOutput(i).amount() + outputTanks[i].getFill() > outputTanks[i].getMaxFill()) return false;
        }
        return true;
    }

    /** {@code ModuleMachineBase.process}. */
    private void process(ChemicalPlantRecipe selected, double speed, double powerMultiplier) {
        if (this.restrictedMode) speed *= 0.25;
        this.power -= powerMultiplier == 1D ? selected.power() : (long) (selected.power() * powerMultiplier);
        double step = Math.min(speed / selected.duration(), 1D);
        this.progress += step;

        if (this.progress >= 1D) {
            consumeInput(selected);
            produce(selected);
            if (canProcess(selected, speed, powerMultiplier)) this.progress -= 1D;
            else this.progress = 0D;
        }
    }

    /** {@code ModuleMachineBase.consumeInput}. */
    private void consumeInput(ChemicalPlantRecipe selected) {
        for (int i = 0; i < selected.itemInputCount(); i++) {
            ItemStack stack = items.get(SLOT_ITEM_INPUT + i);
            stack.shrink(selected.itemInput(i).count());
            if (stack.isEmpty()) items.set(SLOT_ITEM_INPUT + i, ItemStack.EMPTY);
        }
        for (int i = 0; i < selected.fluidInputCount(); i++) {
            inputTanks[i].setFill(inputTanks[i].getFill() - selected.fluidInput(i).amount());
        }
    }

    /** {@code ModuleMachineBase.produceItem} plus the fluid outputs. */
    private void produce(ChemicalPlantRecipe selected) {
        int offset = selected.weightedOutputCount() > 0 ? 1 : 0;
        if (offset == 1) {
            ItemStack rolled = selected.collapseWeighted(this.level.random);
            if (!rolled.isEmpty() && items.get(SLOT_ITEM_OUTPUT).isEmpty()) items.set(SLOT_ITEM_OUTPUT, rolled);
        }
        for (int i = 0; i < selected.itemOutputCount(); i++) {
            ItemStack collapsed = selected.itemOutput(i).collapse(this.level.random);
            if (collapsed.isEmpty()) continue;
            ItemStack existing = items.get(SLOT_ITEM_OUTPUT + offset + i);
            if (existing.isEmpty()) items.set(SLOT_ITEM_OUTPUT + offset + i, collapsed);
            else existing.grow(collapsed.getCount());
        }
        for (int i = 0; i < selected.fluidOutputCount(); i++) {
            outputTanks[i].setFill(outputTanks[i].getFill() + selected.fluidOutput(i).amount());
        }
    }

    private int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE_SPEED, SLOT_UPGRADE_POWER);
        return this.upgradeManager.getLevel(type);
    }

    /** {@code ModuleMachineBase.isItemValid}, ignoring the stack size like the original. */
    private boolean isRecipeInputValid(int slot, ItemStack stack) {
        ChemicalPlantRecipe selected = getRecipe();
        if (selected == null) return false;
        int index = slot - SLOT_ITEM_INPUT;
        if (index < 0 || index >= selected.itemInputCount()) return false;
        return selected.itemInput(index).ingredient().test(stack);
    }

    /** {@code ModuleMachineBase.isSlotClogged}. */
    private boolean isSlotClogged(int slot) {
        if (slot < SLOT_ITEM_INPUT || slot >= SLOT_ITEM_INPUT + 3) return false;
        ItemStack stack = items.get(slot);
        if (stack.isEmpty()) return false;
        return !isRecipeInputValid(slot, stack);
    }

    @Nullable
    public ChemicalPlantRecipe getRecipe() { return ChemicalPlantRecipes.byId(this.level, this.recipe); }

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

    public List<ChemicalPlantRecipe> availableRecipes() {
        return ChemicalPlantRecipes.available(this.level, BlueprintItem.pool(items.get(SLOT_BLUEPRINT)));
    }

    /** Index of the stored recipe in the deterministic available list, or -1. */
    public int recipeIndex() {
        if (this.level == null) return -1;
        List<ChemicalPlantRecipe> available = availableRecipes();
        for (int i = 0; i < available.size(); i++) {
            if (available.get(i).getId().toString().equals(this.recipe)) return i;
        }
        return -1;
    }

    public void cycleRecipe(int direction) {
        if (this.level == null || this.level.isClientSide) return;
        List<ChemicalPlantRecipe> available = availableRecipes();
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

    /** Tank by GUI index: 0..2 input, 3..5 output. */
    public HbmFluidTank tank(int index) {
        return index < TANK_COUNT ? inputTanks[index] : outputTanks[index - TANK_COUNT];
    }

    /// PORTS ///

    /** {@code getPorts()}: the twelve {@code TilePortShapes.assembler} definitions. */
    public List<ChemicalPlantLayout.Port> getPorts() {
        return ChemicalPlantLayout.ports(this.worldPosition);
    }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.machineChemicalPlant"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ChemicalPlantMenu(id, inventory, this, this.data);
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

    /** {@code getAccessibleSlotsFromSide}: the three item inputs and the three item outputs. */
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{4, 5, 6, 7, 8, 9}; }

    /** {@code isItemValidForSlot}. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_BATTERY) return true;
        if (slot == SLOT_BLUEPRINT) return stack.getItem() instanceof BlueprintItem;
        if (slot == SLOT_UPGRADE_SPEED || slot == SLOT_UPGRADE_POWER) return stack.getItem() instanceof MachineUpgradeItem;
        if (slot >= SLOT_FLUID_INPUT && slot <= SLOT_FLUID_INPUT + 2) return true;
        if (slot >= SLOT_FLUID_OUTPUT && slot <= SLOT_FLUID_OUTPUT + 2) return true;
        return isRecipeInputValid(slot, stack);
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return this.canPlaceItem(slot, stack);
    }

    /** {@code canExtractItem}: the item outputs and any input slot clogged with a wrong item. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return (slot >= SLOT_ITEM_OUTPUT && slot <= SLOT_ITEM_OUTPUT + 2) || isSlotClogged(slot);
    }

    /// FLUID AND POWER NETWORKS ///

    @Override public HbmFluidTank[] getAllTanks() {
        return new HbmFluidTank[]{inputTanks[0], inputTanks[1], inputTanks[2], outputTanks[0], outputTanks[1], outputTanks[2]};
    }

    @Override public HbmFluidTank[] getSendingTanks() { return this.outputTanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return this.inputTanks; }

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
        for (int i = 0; i < TANK_COUNT; i++) {
            this.inputTanks[i].readFromNBT(tag, "i" + i);
            this.outputTanks[i].readFromNBT(tag, "o" + i);
        }
        this.power = tag.getLong("power");
        this.maxPower = tag.getLong("maxPower");
        this.progress = tag.getDouble("progress0");
        this.recipe = tag.getString("recipe0");
        this.restrictedMode = tag.getBoolean("restrictedMode");
        if (tag.contains("r3didProcess")) {
            this.didProcess = tag.getBoolean("r3didProcess");
            this.renderColorR = tag.getInt("r3colorR");
            this.renderColorG = tag.getInt("r3colorG");
            this.renderColorB = tag.getInt("r3colorB");
            this.renderColors = tag.getInt("r3colors");
        }
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        for (int i = 0; i < TANK_COUNT; i++) {
            this.inputTanks[i].writeToNBT(tag, "i" + i);
            this.outputTanks[i].writeToNBT(tag, "o" + i);
        }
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
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_chemical_plant"));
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
