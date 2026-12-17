package com.hbm.port.machine.fusion;

import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.fluid.HbmFluidTank;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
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
 * Port of {@code TileEntityFusionPlasmaForge}.
 *
 * <p>The machine, slot table and recipe driver are the original ones: 16 slots (0 battery, 1
 * blueprint, 2 booster, 3..14 the twelve recipe inputs, 15 the output), a 16,000 mB input tank, a
 * 10,000,000 HE default buffer that follows {@code recipe.power * 100} and never drops below
 * 100,000, the {@code booster != 0 ? 4 : 1} speed multiplier, the {@code ignitionTemp <=
 * plasmaEnergySync} gate, and the original {@code ModuleMachineBase} arithmetic for progress,
 * input consumption and output. A running recipe relays {@code ceil(plasmaEnergySync * 0.75)} TU,
 * the neutron flux and its plasma colour to every receiver of its provider node, which is the
 * original {@code receiveFusionPower} fan-out of the plasma forge.</p>
 *
 * <p>Deviations, all documented in {@code merge/fusion2/NOTES.md}: the battery slot is inert
 * because {@code IBatteryItem} is not ported, so the buffer is filled from the energy network
 * instead of items; the blueprint slot is inert because blueprints do not exist, so every ported
 * recipe is always selectable; the arm/ring animation, the striker sound and the OpenComputers and
 * redstone-over-radio values are not ported. The recipes2b slice adds the single fluid-output
 * tank the original {@code GenericRecipe.outputFluid} presupposes: {@code ModuleMachinePlasma}
 * declares zero output tanks, so {@code plsm.bronzetubes} silently drops its perfluoromethyl in
 * 1.7.10; the port conforms, fits-checks and fills one 16,000 mB output tank instead, exposed as
 * a sending tank (no GUI gauge, as in the original).</p>
 */
public class FusionPlasmaForgeEntity extends BlockEntity implements WorldlyContainer, IEnergyReceiver,
        IFluidStandardTransceiver, IFusionPowerReceiver, net.minecraft.world.MenuProvider {
    /** The model reaches outside the core cell. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    public static final int INVENTORY_SIZE = 16;
    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_BLUEPRINT = 1;
    public static final int SLOT_BOOSTER = 2;
    public static final int SLOT_INPUT_FIRST = 3;
    public static final int INPUT_SLOTS = 12;
    public static final int SLOT_OUTPUT = 15;
    /** {@code new FluidTank(Fluids.NONE, 16_000)}. */
    public static final int TANK_CAPACITY = 16_000;
    /** {@code maxPower = 10_000_000}. */
    public static final long DEFAULT_MAX_POWER = 10_000_000L;
    /** {@code BobMathUtil.max(this.power, this.maxPower, 100_000)}. */
    public static final long MIN_MAX_POWER = 100_000L;
    /** {@code Math.ceil(this.plasmaEnergySync * 0.75)}. */
    public static final double PLASMA_PASSTHROUGH = 0.75D;
    /** {@code TileEntityMachineBase.getUseRange()}. */
    public static final double USE_RANGE = 12D;

    public final HbmFluidTank inputTank = new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY);

    /** The {@code GenericRecipe.outputFluid} tank (recipes2b); conformed to the selected recipe. */
    public final HbmFluidTank outputTank = new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY);

    public long power;
    public long maxPower = DEFAULT_MAX_POWER;
    public boolean didProcess;
    public boolean connected;

    public float plasmaRed;
    public float plasmaGreen;
    public float plasmaBlue;
    public long plasmaEnergy;
    public long plasmaEnergySync;
    public double neutronEnergy;

    public int booster;
    public int maxBooster;

    public String recipe = "null";
    public double progress;
    public boolean markDirty;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            if (index >= Fusion2Data.PF_POWER && index < Fusion2Data.PF_POWER + 5) return FusionData.word(power, index - Fusion2Data.PF_POWER);
            if (index >= Fusion2Data.PF_MAX_POWER && index < Fusion2Data.PF_MAX_POWER + 5) return FusionData.word(maxPower, index - Fusion2Data.PF_MAX_POWER);
            if (index >= Fusion2Data.PF_PLASMA && index < Fusion2Data.PF_PLASMA + 5) return FusionData.word(plasmaEnergySync, index - Fusion2Data.PF_PLASMA);
            if (index >= Fusion2Data.PF_PROGRESS && index < Fusion2Data.PF_PROGRESS + 5) return FusionData.word(Double.doubleToLongBits(progress), index - Fusion2Data.PF_PROGRESS);
            if (index >= Fusion2Data.PF_BOOSTER && index < Fusion2Data.PF_BOOSTER + 2) return FusionData.word(booster, index - Fusion2Data.PF_BOOSTER);
            if (index >= Fusion2Data.PF_MAX_BOOSTER && index < Fusion2Data.PF_MAX_BOOSTER + 2) return FusionData.word(maxBooster, index - Fusion2Data.PF_MAX_BOOSTER);
            if (index >= Fusion2Data.PF_POS && index < Fusion2Data.PF_POS + 5) return FusionData.word(worldPosition.asLong(), index - Fusion2Data.PF_POS);
            return switch (index) {
                case Fusion2Data.PF_RECIPE -> FusionForgeRecipes.indexOf(recipe) + 1;
                case Fusion2Data.PF_DID_PROCESS -> didProcess ? 1 : 0;
                case Fusion2Data.PF_TANK_FILL -> FusionData.word(inputTank.getFill(), 0);
                case Fusion2Data.PF_TANK_FILL + 1 -> FusionData.word(inputTank.getFill(), 1);
                case Fusion2Data.PF_TANK_TYPE -> inputTank.getTankType().getId();
                case Fusion2Data.PF_CONNECTED -> connected ? 1 : 0;
                default -> 0;
            };
        }

        @Override public void set(int index, int value) { }

        @Override public int getCount() { return Fusion2Data.FORGE_COUNT; }
    };

    public FusionPlasmaForgeEntity(BlockPos pos, BlockState state) {
        super(FusionStage2Registration.FUSION_PLASMA_FORGE_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FusionPlasmaForgeEntity forge) {
        forge.tick();
    }

    public ContainerData data() { return this.data; }

    /** {@code TileEntityFusionPlasmaForge.updateEntity}, server side, minus charging and animation. */
    public void tick() {
        if (!(this.level instanceof ServerLevel server)) return;
        this.loaded = true;

        if (this.maxPower <= 0L) this.maxPower = 1_000_000L;

        this.plasmaEnergySync = this.plasmaEnergy;
        this.plasmaEnergy = 0L;

        this.consumeBooster();

        BlockState state = this.getBlockState();
        Direction lateral = FusionMachineBlock.lateral(state);
        BlockPos receiverNode = FusionMachineBlock.lateralNode(this.worldPosition, state, true);
        BlockPos providerNode = FusionMachineBlock.lateralNode(this.worldPosition, state, false);
        FusionNodes.getOrCreate(server, FusionNodes.Kind.PLASMA, receiverNode, lateral);
        FusionNodes.addReceiver(server, FusionNodes.Kind.PLASMA, receiverNode, this);
        FusionNodes.getOrCreate(server, FusionNodes.Kind.PLASMA, providerNode, lateral.getOpposite());
        FusionNodes.addProvider(server, FusionNodes.Kind.PLASMA, providerNode, this);

        FusionForgeRecipes.Recipe recipe = FusionForgeRecipes.byName(this.recipe);
        if (recipe != null) this.maxPower = recipe.power() * 100L;
        this.maxPower = Math.max(Math.max(this.power, this.maxPower), MIN_MAX_POWER);

        // Library.chargeTEFromItems(slots, 0, power, maxPower), after the maxPower recompute.
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.maxPower);
        if (this.power != powerBeforeBattery) this.setChanged();

        double speed = this.booster > 0 ? 4D : 1D;
        boolean ignition = recipe == null || recipe.ignitionTemp() <= this.plasmaEnergySync;
        this.update(recipe, speed, ignition);

        long powerReceived = (long) Math.ceil(this.plasmaEnergySync * PLASMA_PASSTHROUGH);
        List<Object> receivers = FusionNodes.receivers(server, FusionNodes.Kind.PLASMA, providerNode);
        this.connected = !receivers.isEmpty();
        if (powerReceived > 0L) {
            for (Object member : receivers) {
                if (member instanceof IFusionPowerReceiver receiver) {
                    receiver.receiveFusionPower(powerReceived, this.neutronEnergy, this.plasmaRed, this.plasmaGreen, this.plasmaBlue);
                }
            }
        }

        if (this.didProcess && this.booster > 0) this.booster--;
        this.neutronEnergy = 0D;
    }

    /** The booster slot refill of the original {@code updateEntity}. */
    protected void consumeBooster() {
        if (this.booster > 0) return;
        ItemStack stack = this.items.get(SLOT_BOOSTER);
        FusionForgeRecipes.Booster entry = FusionForgeRecipes.boosterFor(stack);
        if (entry == null) return;
        this.maxBooster = this.booster = entry.ticks();
        stack.shrink(1);
        if (stack.isEmpty()) this.items.set(SLOT_BOOSTER, ItemStack.EMPTY);
    }

    /// RECIPE DRIVER ///

    /** {@code ModuleMachineBase.update}. */
    protected void update(@Nullable FusionForgeRecipes.Recipe recipe, double speed, boolean extraCondition) {
        this.didProcess = false;
        this.markDirty = false;
        this.setupTanks(recipe);

        if (extraCondition && this.canProcess(recipe, speed, 1D)) {
            this.process(recipe, speed, 1D);
            this.didProcess = true;
        } else {
            this.progress = 0D;
        }
    }

    /** {@code ModuleMachinePlasma.setupTanks}: conform the tank, then grow it to twice the amount. */
    protected void setupTanks(@Nullable FusionForgeRecipes.Recipe recipe) {
        if (recipe == null) return;
        if (recipe.hasFluidInput()) {
            this.inputTank.setTankType(recipe.inputFluid());
            this.inputTank.changeTankSize(Math.max(Math.max(this.inputTank.getFill(), recipe.inputFluidAmount() * 2), TANK_CAPACITY));
        } else {
            this.inputTank.resetTank();
            this.inputTank.changeTankSize(TANK_CAPACITY);
        }
        // ModuleMachineBase.setupTanks output conform (the plasma module resizes only its input).
        if (recipe.hasFluidOutput()) {
            this.outputTank.setTankType(recipe.outputFluid());
            this.outputTank.withPressure(0);
        } else {
            this.outputTank.resetTank();
            this.outputTank.changeTankSize(TANK_CAPACITY);
        }
    }

    /** {@code ModuleMachineBase.canProcess}, including the autoswitch group of the welded plates. */
    protected boolean canProcess(@Nullable FusionForgeRecipes.Recipe recipe, double speed, double power) {
        if (recipe == null) return false;
        if (this.autoSwitch(recipe)) return false;
        if (this.power < recipe.power()) return false;
        if (!this.hasInput(recipe)) return false;
        return this.canFitOutput(recipe);
    }

    /** {@code ModuleMachineBase.canProcess} autoswitch: swap to the recipe the first input belongs to. */
    protected boolean autoSwitch(FusionForgeRecipes.Recipe recipe) {
        if (recipe.group() == null) return false;
        ItemStack toSwitchBy = this.items.get(SLOT_INPUT_FIRST);
        if (toSwitchBy.isEmpty()) return false;
        for (FusionForgeRecipes.Recipe next : FusionForgeRecipes.inGroup(recipe.group())) {
            if (next.name().equals(this.recipe) || next.inputs().isEmpty()) continue;
            if (!next.inputs().get(0).matchesIngredient(toSwitchBy)) continue;
            this.recipe = next.name();
            return true;
        }
        return false;
    }

    protected boolean hasInput(FusionForgeRecipes.Recipe recipe) {
        List<FusionForgeRecipes.Input> inputs = recipe.inputs();
        for (int i = 0; i < Math.min(inputs.size(), INPUT_SLOTS); i++) {
            if (!inputs.get(i).matches(this.items.get(SLOT_INPUT_FIRST + i))) return false;
        }
        if (recipe.hasFluidInput() && this.inputTank.getFill() < recipe.inputFluidAmount()) return false;
        return true;
    }

    protected boolean canFitOutput(FusionForgeRecipes.Recipe recipe) {
        // ModuleMachineBase.canFitOutput: the fluid output must fit its tank as well.
        if (recipe.hasFluidOutput()
                && recipe.outputFluidAmount() + this.outputTank.getFill() > this.outputTank.getMaxFill()) return false;
        ItemStack current = this.items.get(SLOT_OUTPUT);
        if (current.isEmpty()) return true;
        ItemStack single = recipe.output();
        return ItemStack.isSameItemSameTags(current, single)
                && current.getCount() + single.getCount() <= current.getMaxStackSize();
    }

    /** {@code ModuleMachineBase.process}. */
    protected void process(FusionForgeRecipes.Recipe recipe, double speed, double power) {
        this.power -= power == 1D ? recipe.power() : (long) (recipe.power() * power);
        double step = Math.min(speed / recipe.duration(), 1D);
        this.progress += step;

        if (this.progress >= 1D) {
            this.consumeInput(recipe);
            this.produceItem(recipe);
            if (this.canProcess(recipe, speed, power)) this.progress -= 1D;
            else this.progress = 0D;
        }
    }

    protected void consumeInput(FusionForgeRecipes.Recipe recipe) {
        List<FusionForgeRecipes.Input> inputs = recipe.inputs();
        for (int i = 0; i < Math.min(inputs.size(), INPUT_SLOTS); i++) {
            ItemStack stack = this.items.get(SLOT_INPUT_FIRST + i);
            stack.shrink(inputs.get(i).count());
            if (stack.getCount() <= 0) this.items.set(SLOT_INPUT_FIRST + i, ItemStack.EMPTY);
        }
        if (recipe.hasFluidInput()) this.inputTank.setFill(this.inputTank.getFill() - recipe.inputFluidAmount());
    }

    protected void produceItem(FusionForgeRecipes.Recipe recipe) {
        ItemStack current = this.items.get(SLOT_OUTPUT);
        ItemStack single = recipe.output();
        if (current.isEmpty()) this.items.set(SLOT_OUTPUT, single.copy());
        else current.grow(single.getCount());
        if (recipe.hasFluidOutput()) this.outputTank.setFill(this.outputTank.getFill() + recipe.outputFluidAmount());
        this.markDirty = true;
        this.setChanged();
    }

    /// FUSION NETWORK ///

    @Override public boolean receivesFusionPower() { return true; }

    @Override
    public void receiveFusionPower(long fusionPower, double neutronPower, float r, float g, float b) {
        this.plasmaEnergy = fusionPower;
        this.neutronEnergy = neutronPower;
        this.plasmaRed = r;
        this.plasmaGreen = g;
        this.plasmaBlue = b;
    }

    /// ENERGY NETWORK ///

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return Math.max(this.maxPower, MIN_MAX_POWER); }

    /// FLUID NETWORK ///

    @Override public HbmFluidTank[] getAllTanks() { return new HbmFluidTank[]{this.inputTank, this.outputTank}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.inputTank}; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.outputTank}; }
    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() { this.loaded = false; super.onChunkUnloaded(); }
    @Override public void setRemoved() { this.loaded = false; super.setRemoved(); }

    /// INVENTORY ///

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm.fusion_plasma_forge");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new FusionPlasmaForgeMenu(id, inventory, this, this.data);
    }

    @Override public int getContainerSize() { return INVENTORY_SIZE; }
    @Override public boolean isEmpty() { return this.items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return this.items.get(slot); }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack result = ContainerHelper.removeItem(this.items, slot, count);
        if (!result.isEmpty()) this.setChanged();
        return result;
    }

    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(this.items, slot); }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) stack.setCount(this.getMaxStackSize());
        this.setChanged();
    }

    /** {@code isItemValidForSlot}: booster in 2, recipe inputs in 3..14, the rest inert. */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_BATTERY) return true;
        if (slot == SLOT_BOOSTER) return FusionForgeRecipes.boosterFor(stack) != null;
        if (slot >= SLOT_INPUT_FIRST && slot < SLOT_INPUT_FIRST + INPUT_SLOTS) return this.acceptsInput(slot - SLOT_INPUT_FIRST, stack);
        return false;
    }

    /** {@code ModuleMachineBase.isItemValid}: the slot must match the current recipe input. */
    protected boolean acceptsInput(int index, ItemStack stack) {
        FusionForgeRecipes.Recipe recipe = FusionForgeRecipes.byName(this.recipe);
        if (recipe == null || index >= recipe.inputs().size()) return false;
        return recipe.inputs().get(index).matchesIngredient(stack);
    }

    /** {@code canExtractItem}: the output slot, or a clogged recipe input. */
    public boolean canExtract(int slot) {
        return slot == SLOT_OUTPUT || this.isSlotClogged(slot);
    }

    public boolean isSlotClogged(int slot) {
        if (slot < SLOT_INPUT_FIRST || slot >= SLOT_INPUT_FIRST + INPUT_SLOTS) return false;
        ItemStack stack = this.items.get(slot);
        if (stack.isEmpty()) return false;
        return !this.acceptsInput(slot - SLOT_INPUT_FIRST, stack);
    }

    @Override
    public boolean stillValid(Player player) {
        if (this.level == null || this.level.getBlockEntity(this.worldPosition) != this) return false;
        return player.distanceToSqr(this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 0.5D,
                this.worldPosition.getZ() + 0.5D) <= USE_RANGE * USE_RANGE;
    }

    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    /** {@code getAccessibleSlotsFromSide}: the booster slot and the twelve recipe inputs. */
    @Override
    public int[] getSlotsForFace(Direction side) {
        int[] slots = new int[1 + INPUT_SLOTS];
        slots[0] = SLOT_BOOSTER;
        for (int i = 0; i < INPUT_SLOTS; i++) slots[i + 1] = SLOT_INPUT_FIRST + i;
        return slots;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return this.canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return this.canExtract(slot);
    }

    /// SELECTION ///

    /** {@code receiveControl}: the recipe selector packet of the original GUI. */
    public void setRecipe(String name) {
        this.recipe = name == null ? "null" : name;
        this.progress = 0D;
        this.setChanged();
    }

    /// NBT AND SYNC ///

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.inputTank.readFromNBT(tag, "i");
        this.outputTank.readFromNBT(tag, "o");
        this.power = tag.getLong("power");
        this.maxPower = tag.getLong("maxPower");
        this.booster = tag.getInt("booster");
        this.maxBooster = tag.getInt("maxBooster");
        this.progress = tag.getDouble("progress0");
        this.recipe = tag.getString("recipe0");
        if (this.recipe.isEmpty()) this.recipe = "null";
        this.loaded = true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        this.inputTank.writeToNBT(tag, "i");
        this.outputTank.writeToNBT(tag, "o");
        tag.putLong("power", this.power);
        tag.putLong("maxPower", this.maxPower);
        tag.putInt("booster", this.booster);
        tag.putInt("maxBooster", this.maxBooster);
        tag.putDouble("progress0", this.progress);
        tag.putString("recipe0", this.recipe);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return this.saveWithoutMetadata();
    }

    @Nullable
    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }
}
