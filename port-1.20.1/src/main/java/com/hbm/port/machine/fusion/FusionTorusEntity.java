package com.hbm.port.machine.fusion;

import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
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
import net.minecraft.util.Mth;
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
 * Port of {@code TileEntityFusionTorus} on top of {@code TileEntityCooledBase}.
 *
 * <p>The simulation is the original one: the passive 2.5 K/tick heating capped at 293 K, the
 * perfluoromethyl coolant loop (0.5 K per mB, at most 7.5 K per tick), the four 4,000 mB fuel and
 * output tanks, the 10,000,000 HE buffer, the four klystron/plasma network ports, the original
 * speed scaling ({@code getSpeedScaled}: linear up to half of the buffer/tank, then 100%), the
 * ignition check against the recipe's {@code ignitionTemp}, the 25,000 HE/t process cost, the
 * 100 tick recipe duration with the collector bonus bar, and the per-port plasma output divided by
 * {@code getOuputIntensity}.</p>
 *
 * <p>Deliberate omissions, all listed in {@code merge/fusion/NOTES.md}: {@code IBatteryItem} does
 * not exist in the port, so slot 0 is inert; blueprints do not exist, so the recipe is selected
 * through the menu instead of requiring a blueprint item; the collector bonus count is always 0
 * because the collector is not part of stage 1; the audio loop, magnet animation, satellite ray
 * scan and OpenComputers/redstone-over-radio hooks are not ported; gravity tilting is off because
 * both original gravity config options default to false outside 528 mode.</p>
 */
public class FusionTorusEntity extends BlockEntity implements WorldlyContainer, IEnergyReceiver, IFluidStandardTransceiver, net.minecraft.world.MenuProvider {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 8, worldPosition.getY(), worldPosition.getZ() - 8,
                worldPosition.getX() + 9, worldPosition.getY() + 5, worldPosition.getZ() + 9);
    }

    public static final long MAX_POWER = 10_000_000L;
    public static final int TANK_CAPACITY = 4_000;
    public static final int COOLANT_CAPACITY = 4_000;
    public static final int INVENTORY_SIZE = 3;
    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_BLUEPRINT = 1;
    public static final int SLOT_OUTPUT = 2;

    public static final float KELVIN = 273F;
    public static final float TEMPERATURE_TARGET = KELVIN - 150F;
    public static final float TEMP_CHANGE_PER_MB = 0.5F;
    public static final float TEMP_PASSIVE_HEATING = 2.5F;
    public static final float TEMP_CHANGE_MAX = 5F + TEMP_PASSIVE_HEATING;

    public final HbmFluidTank[] tanks = new HbmFluidTank[4];
    public final HbmFluidTank[] coolantTanks = new HbmFluidTank[2];
    public final boolean[] connections = new boolean[4];

    public long power;
    public long klystronEnergy;
    public long plasmaEnergy;
    public double fuelConsumption;
    public float temperature = KELVIN + 20F;
    public float r;
    public float g;
    public float b;

    public String recipe = "null";
    public double progress;
    public double bonus;
    public boolean didProcess;
    public boolean markDirty;
    public double processSpeed = 1D;
    public double bonusSpeed;

    /** Original client magnet animation and plasma time offset. */
    public float magnet;
    public float prevMagnet;
    public float magnetSpeed;
    public static final float MAGNET_ACCELERATION = 0.25F;
    public int timeOffset = -1;
    private int syncTimer;
    private boolean syncedDidProcess;
    private int syncedConnections;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            if (inRange(index, FusionData.POWER, 5)) return FusionData.word(power, index - FusionData.POWER);
            if (inRange(index, FusionData.KLYSTRON_ENERGY, 5)) return FusionData.word(klystronEnergy, index - FusionData.KLYSTRON_ENERGY);
            if (inRange(index, FusionData.PLASMA_ENERGY, 5)) return FusionData.word(plasmaEnergy, index - FusionData.PLASMA_ENERGY);
            if (inRange(index, FusionData.FUEL_CONSUMPTION, 5)) return FusionData.word(Double.doubleToLongBits(fuelConsumption), index - FusionData.FUEL_CONSUMPTION);
            if (inRange(index, FusionData.PROGRESS, 5)) return FusionData.word(Double.doubleToLongBits(progress), index - FusionData.PROGRESS);
            if (inRange(index, FusionData.BONUS, 5)) return FusionData.word(Double.doubleToLongBits(bonus), index - FusionData.BONUS);
            return switch (index) {
                case FusionData.TEMPERATURE -> Math.round(temperature * 100F);
                case FusionData.RECIPE -> FusionRecipes.indexOf(recipe) + 1;
                case FusionData.DID_PROCESS -> didProcess ? 1 : 0;
                case FusionData.CONNECTIONS -> (connections[0] ? 1 : 0) | (connections[1] ? 2 : 0)
                        | (connections[2] ? 4 : 0) | (connections[3] ? 8 : 0);
                case FusionData.TANK0_FILL -> FusionData.word(tanks[0].getFill(), 0);
                case FusionData.TANK0_FILL + 1 -> FusionData.word(tanks[0].getFill(), 1);
                case FusionData.TANK0_TYPE -> tanks[0].getTankType().getId();
                case FusionData.TANK1_FILL -> FusionData.word(tanks[1].getFill(), 0);
                case FusionData.TANK1_FILL + 1 -> FusionData.word(tanks[1].getFill(), 1);
                case FusionData.TANK1_TYPE -> tanks[1].getTankType().getId();
                case FusionData.TANK2_FILL -> FusionData.word(tanks[2].getFill(), 0);
                case FusionData.TANK2_FILL + 1 -> FusionData.word(tanks[2].getFill(), 1);
                case FusionData.TANK2_TYPE -> tanks[2].getTankType().getId();
                case FusionData.TANK3_FILL -> FusionData.word(tanks[3].getFill(), 0);
                case FusionData.TANK3_FILL + 1 -> FusionData.word(tanks[3].getFill(), 1);
                case FusionData.TANK3_TYPE -> tanks[3].getTankType().getId();
                case FusionData.COOLANT0_FILL -> FusionData.word(coolantTanks[0].getFill(), 0);
                case FusionData.COOLANT0_FILL + 1 -> FusionData.word(coolantTanks[0].getFill(), 1);
                case FusionData.COOLANT1_FILL -> FusionData.word(coolantTanks[1].getFill(), 0);
                case FusionData.COOLANT1_FILL + 1 -> FusionData.word(coolantTanks[1].getFill(), 1);
                default -> 0;
            };
        }

        @Override public void set(int index, int value) { }

        @Override public int getCount() { return FusionData.TORUS_COUNT; }
    };

    public FusionTorusEntity(BlockPos pos, BlockState state) {
        super(FusionRegistration.FUSION_TORUS_ENTITY.get(), pos, state);
        for (int i = 0; i < 4; i++) this.tanks[i] = new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY);
        this.coolantTanks[0] = new HbmFluidTank(HbmFluids.PERFLUOROMETHYL_COLD, COOLANT_CAPACITY);
        this.coolantTanks[1] = new HbmFluidTank(HbmFluids.PERFLUOROMETHYL, COOLANT_CAPACITY);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FusionTorusEntity torus) {
        torus.tick();
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, FusionTorusEntity torus) {
        torus.tickClientAnimation();
    }

    /** Original client branch of {@code updateEntity}: magnet acceleration and wrap. */
    public void tickClientAnimation() {
        if (this.timeOffset == -1) this.timeOffset = this.level == null ? 0 : this.level.random.nextInt(30_000);
        double powerFactor = getSpeedScaled(MAX_POWER, this.power);
        if (this.didProcess) this.magnetSpeed += MAGNET_ACCELERATION;
        else this.magnetSpeed -= MAGNET_ACCELERATION;
        this.magnetSpeed = Math.max(0F, Math.min(30F * (float) powerFactor, this.magnetSpeed));
        this.prevMagnet = this.magnet;
        this.magnet += this.magnetSpeed;
        if (this.magnet >= 360F) {
            this.magnet -= 360F;
            this.prevMagnet -= 360F;
        }
    }

    public ContainerData data() { return this.data; }

    /// SIMULATION ///

    /** {@code TileEntityFusionTorus.updateEntity}, server side. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        ServerLevel server = (ServerLevel) this.level;

        this.tickTemperature();

        // Library.chargeTEFromItems(slots, 0, power, getMaxPower()).
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.getMaxPower());
        if (this.power != powerBeforeBattery) this.setChanged();

        int receiverCount = 0;
        int collectors = 0;
        for (int i = 0; i < 4; i++) {
            BlockPos nodePos = FusionLayout.nodePos(this.worldPosition, FusionLayout.NODE_SIDES[i]);
            Direction dir = FusionLayout.NODE_SIDES[i];
            FusionNodes.getOrCreate(server, FusionNodes.Kind.KLYSTRON, nodePos, dir);
            FusionNodes.addReceiver(server, FusionNodes.Kind.KLYSTRON, nodePos, this);
            FusionNodes.getOrCreate(server, FusionNodes.Kind.PLASMA, nodePos, dir);
            FusionNodes.addProvider(server, FusionNodes.Kind.PLASMA, nodePos, this);

            List<Object> klystrons = FusionNodes.providers(server, FusionNodes.Kind.KLYSTRON, nodePos);
            List<Object> receivers = FusionNodes.receivers(server, FusionNodes.Kind.PLASMA, nodePos);
            this.connections[i] = !klystrons.isEmpty() || !receivers.isEmpty();

            for (Object thing : receivers) {
                if (thing instanceof BlockEntity blockEntity && blockEntity.isRemoved()) continue;
                if (thing instanceof IFusionPowerReceiver receiver && receiver.receivesFusionPower()) receiverCount++;
                if (thing instanceof IFusionCollectorBonus) collectors++;
                break;
            }
        }

        FusionRecipes.FusionRecipe recipe = FusionRecipes.byName(this.recipe);

        double powerFactor = getSpeedScaled(MAX_POWER, this.power);
        double fuel0Factor = recipe != null && recipe.inputFluids.length > 0 ? getSpeedScaled(this.tanks[0].getMaxFill(), this.tanks[0].getFill()) : 1D;
        double fuel1Factor = recipe != null && recipe.inputFluids.length > 1 ? getSpeedScaled(this.tanks[1].getMaxFill(), this.tanks[1].getFill()) : 1D;
        double fuel2Factor = recipe != null && recipe.inputFluids.length > 2 ? getSpeedScaled(this.tanks[2].getMaxFill(), this.tanks[2].getFill()) : 1D;
        double factor = Math.min(Math.min(powerFactor, fuel0Factor), Math.min(fuel1Factor, fuel2Factor));

        boolean ignition = recipe == null || recipe.ignitionTemp <= this.klystronEnergy;

        this.plasmaEnergy = 0L;
        this.fuelConsumption = 0D;
        this.r = 0F;
        this.g = 0F;
        this.b = 0F;
        this.update(recipe, factor, collectors * 0.5D, this.isCool() && ignition);

        if (this.didProcess && recipe != null) {
            this.plasmaEnergy = (long) Math.ceil(recipe.outputTemp * factor);
            this.fuelConsumption = factor;
            this.r = recipe.r;
            this.g = recipe.g;
            this.b = recipe.b;
        }

        double outputIntensity = getOuputIntensity(receiverCount);
        double outputFlux = recipe != null ? recipe.neutronFlux * factor : 0D;

        if (this.plasmaEnergy > 0) {
            for (int i = 0; i < 4; i++) {
                BlockPos nodePos = FusionLayout.nodePos(this.worldPosition, FusionLayout.NODE_SIDES[i]);
                for (Object thing : FusionNodes.receivers(server, FusionNodes.Kind.PLASMA, nodePos)) {
                    if (thing instanceof IFusionPowerReceiver receiver) {
                        long powerReceived = (long) Math.ceil(this.plasmaEnergy * outputIntensity);
                        receiver.receiveFusionPower(powerReceived, outputFlux, this.r, this.g, this.b);
                    }
                }
            }
        }

        this.klystronEnergy = 0L;
        int connectionMask = 0;
        for (int i = 0; i < 4; i++) if (this.connections[i]) connectionMask |= 1 << i;
        if (++this.syncTimer >= 150 || this.syncedDidProcess != this.didProcess || this.syncedConnections != connectionMask) {
            this.syncTimer = 0;
            this.syncedDidProcess = this.didProcess;
            this.syncedConnections = connectionMask;
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
        if (this.didProcess) this.setChanged();
    }

    /** {@code TileEntityCooledBase}: passive heating capped at 293 K, then the coolant loop. */
    protected void tickTemperature() {
        this.temperature += TEMP_PASSIVE_HEATING;
        if (this.temperature > KELVIN + 20F) this.temperature = KELVIN + 20F;

        if (this.temperature > TEMPERATURE_TARGET) {
            int cyclesTemp = (int) Math.ceil((Math.min(this.temperature - TEMPERATURE_TARGET, TEMP_CHANGE_MAX)) / TEMP_CHANGE_PER_MB);
            int cyclesCool = this.coolantTanks[0].getFill();
            int cyclesHot = this.coolantTanks[1].getMaxFill() - this.coolantTanks[1].getFill();
            int cycles = Math.min(cyclesTemp, Math.min(cyclesCool, cyclesHot));

            this.coolantTanks[0].setFill(this.coolantTanks[0].getFill() - cycles);
            this.coolantTanks[1].setFill(this.coolantTanks[1].getFill() + cycles);
            this.temperature -= TEMP_CHANGE_PER_MB * cycles;
        }
    }

    public boolean isCool() {
        return this.temperature <= TEMPERATURE_TARGET;
    }

    /** {@code ModuleMachineFusion.preUpdate} followed by {@code update}. */
    protected void update(FusionRecipes.FusionRecipe recipe, double factor, double bonusSpeed, boolean extraCondition) {
        this.processSpeed = factor;
        this.bonusSpeed = bonusSpeed;
        this.didProcess = false;
        this.markDirty = false;
        this.setupTanks(recipe);

        if (extraCondition && this.canProcess(recipe)) {
            this.process(recipe);
            this.didProcess = true;
        } else {
            this.progress = 0D;
        }
    }

    private void setupTanks(FusionRecipes.FusionRecipe recipe) {
        if (recipe == null) return;
        for (int i = 0; i < 3; i++) {
            if (i < recipe.inputFluids.length) this.tanks[i].setTankType(recipe.inputFluids[i]);
            else this.tanks[i].resetTank();
        }
        if (recipe.outputFluid != null) this.tanks[3].setTankType(recipe.outputFluid);
        else this.tanks[3].resetTank();
    }

    protected boolean canProcess(FusionRecipes.FusionRecipe recipe) {
        if (recipe == null) return false;
        if (this.power < recipe.power) return false;
        if (!this.hasInput(recipe)) return false;
        return this.canFitOutput(recipe);
    }

    /** {@code ModuleMachineFusion.hasInput}: a non-empty tank must hold a whole step. */
    protected boolean hasInput(FusionRecipes.FusionRecipe recipe) {
        if (this.processSpeed <= 0D) return false;
        for (int i = 0; i < Math.min(recipe.inputFluids.length, this.tanks.length); i++) {
            if (this.tanks[i].getFill() > 0 && this.tanks[i].getFill() < (int) Math.ceil(recipe.inputAmounts[i] * this.processSpeed)) return false;
        }
        return true;
    }

    protected boolean canFitOutput(FusionRecipes.FusionRecipe recipe) {
        if (recipe.hasItemOutput()) {
            ItemStack output = this.items.get(SLOT_OUTPUT);
            ItemStack single = recipe.outputItem();
            if (!output.isEmpty() && (!ItemStack.isSameItemSameTags(output, single)
                    || output.getCount() + single.getCount() > output.getMaxStackSize())) return false;
        }
        if (recipe.outputFluid != null) {
            if (recipe.outputAmount + this.tanks[3].getFill() > this.tanks[3].getMaxFill()) return false;
        }
        return true;
    }

    /** {@code ModuleMachineFusion.process}. */
    protected void process(FusionRecipes.FusionRecipe recipe) {
        this.power -= (long) Math.ceil(recipe.power * this.processSpeed);
        double step = Math.min(1D / recipe.duration * this.processSpeed, 1D);
        this.progress += step;
        this.bonus += step * this.bonusSpeed;
        this.bonus = Math.min(this.bonus, 1.5D);

        for (int i = 0; i < Math.min(recipe.inputFluids.length, this.tanks.length); i++) {
            this.tanks[i].setFill(Math.max(this.tanks[i].getFill() - (int) Math.ceil(recipe.inputAmounts[i] * this.processSpeed), 0));
        }

        if (this.progress >= 1D) {
            this.produceItem(recipe);
            if (this.canProcess(recipe)) this.progress -= 1D;
            else this.progress = 0D;
        }

        if (this.bonus >= 1D && this.canFitOutput(recipe)) {
            this.produceItem(recipe);
            this.bonus -= 1D;
        }
    }

    private void produceItem(FusionRecipes.FusionRecipe recipe) {
        if (recipe.hasItemOutput()) {
            ItemStack output = this.items.get(SLOT_OUTPUT);
            ItemStack single = recipe.outputItem();
            if (output.isEmpty()) this.items.set(SLOT_OUTPUT, single.copy());
            else output.grow(single.getCount());
        }
        if (recipe.outputFluid != null) {
            this.tanks[3].setFill(this.tanks[3].getFill() + recipe.outputAmount);
        }
        this.markDirty = true;
        this.setChanged();
    }

    /** {@code TileEntityFusionTorus.getOuputIntensity}: 100%, 125%, 150% or 175% in total. */
    public static double getOuputIntensity(int receiverCount) {
        if (receiverCount == 1) return 1D;
        if (receiverCount == 2) return 0.625D;
        if (receiverCount == 3) return 0.5D;
        return 0.4375D;
    }

    /** Linearly scales up from 0% to 100% from 0 to 0.5, then stays at 100%. */
    public static double getSpeedScaled(double max, double level) {
        if (max == 0) return 0D;
        if (level >= max * 0.5D) return 1D;
        return level / max * 2D;
    }

    /** {@code TileEntityFusionKlystron.provideKyU} target. */
    public void addKlystronEnergy(long energy) {
        this.klystronEnergy += energy;
    }

    public void setRecipe(String name) {
        this.recipe = name == null ? "null" : name;
        this.progress = 0D;
        this.bonus = 0D;
        this.setChanged();
        if (this.level != null && !this.level.isClientSide) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
    }

    public int[] variantCounts() {
        return FusionLayout.variantCounts();
    }

    /// MENU, INVENTORY AND NETWORK ///

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.hbm.fusion_torus");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new FusionTorusMenu(id, inventory, this, this.data);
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

    /** {@code TileEntityFusionTorus.isUseableByPlayer}: the block entity itself, 32 blocks. */
    @Override
    public boolean stillValid(Player player) {
        if (this.level == null || this.level.getBlockEntity(this.worldPosition) != this) return false;
        return player.distanceToSqr(this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 0.5D,
                this.worldPosition.getZ() + 0.5D) <= 32D * 32D;
    }
    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_OUTPUT}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == SLOT_OUTPUT; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot == SLOT_BATTERY; }

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public HbmFluidTank[] getAllTanks() { return new HbmFluidTank[]{this.coolantTanks[0], this.coolantTanks[1], this.tanks[0], this.tanks[1], this.tanks[2], this.tanks[3]}; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.coolantTanks[1], this.tanks[3]}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.coolantTanks[0], this.tanks[0], this.tanks[1], this.tanks[2]}; }

    @Override public void onChunkUnloaded() { this.loaded = false; super.onChunkUnloaded(); }
    @Override public void setRemoved() { this.loaded = false; super.setRemoved(); }

    /// NBT AND SYNC ///

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        for (int i = 0; i < 4; i++) this.tanks[i].readFromNBT(tag, "ft" + i);
        this.coolantTanks[0].readFromNBT(tag, "t0");
        this.coolantTanks[1].readFromNBT(tag, "t1");
        this.power = tag.getLong("power");
        this.temperature = tag.getFloat("temperature");
        this.recipe = tag.getString("recipe0");
        if (this.recipe.isEmpty()) this.recipe = "null";
        this.progress = tag.getDouble("progress0");
        this.bonus = tag.getDouble("bonus0");
        this.klystronEnergy = tag.getLong("klystronEnergy");
        this.plasmaEnergy = tag.getLong("plasmaEnergy");
        this.fuelConsumption = tag.getDouble("fuelConsumption");
        this.loaded = true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        for (int i = 0; i < 4; i++) this.tanks[i].writeToNBT(tag, "ft" + i);
        this.coolantTanks[0].writeToNBT(tag, "t0");
        this.coolantTanks[1].writeToNBT(tag, "t1");
        tag.putLong("power", this.power);
        tag.putFloat("temperature", this.temperature);
        tag.putString("recipe0", this.recipe);
        tag.putDouble("progress0", this.progress);
        tag.putDouble("bonus0", this.bonus);
        tag.putLong("klystronEnergy", this.klystronEnergy);
        tag.putLong("plasmaEnergy", this.plasmaEnergy);
        tag.putDouble("fuelConsumption", this.fuelConsumption);
    }

    /** Client sync of the display state, the 1.20 counterpart of {@code networkPackNT}. */
    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = this.saveWithoutMetadata();
        tag.putBoolean("syncDidProcess", this.didProcess);
        int mask = 0;
        for (int i = 0; i < 4; i++) if (this.connections[i]) mask |= 1 << i;
        tag.putInt("syncConnections", mask);
        tag.putLong("syncPlasma", this.plasmaEnergy);
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        this.load(tag);
        this.didProcess = tag.getBoolean("syncDidProcess");
        int mask = tag.getInt("syncConnections");
        for (int i = 0; i < 4; i++) this.connections[i] = (mask & (1 << i)) != 0;
        this.plasmaEnergy = tag.getLong("syncPlasma");
    }

    @Nullable
    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(net.minecraft.network.Connection net,
            net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) this.handleUpdateTag(packet.getTag());
    }

    private static boolean inRange(int value, int start, int length) {
        return value >= start && value < start + length;
    }

    /** Marker for the original collector bonus speed (0.5 per collector and port). */
    public interface IFusionCollectorBonus { }
}
