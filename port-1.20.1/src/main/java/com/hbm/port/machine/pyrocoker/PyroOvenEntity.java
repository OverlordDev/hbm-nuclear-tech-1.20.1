package com.hbm.port.machine.pyrocoker;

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
import com.hbm.port.api.fluid.IFluidStandardTransceiver;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.pollution.PollutionHandler;
import com.hbm.port.pollution.TileEntityMachinePolluting;
import com.hbm.port.sound.HbmSounds;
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
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of {@code com.hbm.tileentity.machine.oil.TileEntityMachinePyroOven}.
 *
 * <p>Values are the original ones: a 10,000,000 HE buffer, 10,000 HE per tick while progressing,
 * two 24,000 mB tanks, six slots, the 50 mB smoke buffer of
 * {@code TileEntityMachinePolluting(6, 50)} and the upgrade-manager speed/power/overdrive maths.
 * {@code progress} is a 0..1 float advanced by {@code 1 / duration'} per tick; the recipe is looked
 * up by tank fluid and input item exactly like {@code doesRecipeMatch}.</p>
 *
 * <p>Deviations, all documented in {@code merge/pyrocoker/NOTES.md}: the battery slot is inert
 * because the port has no {@code IBatteryItem} API ({@code Library.chargeTEFromItems} is omitted);
 * {@code TilePort}/{@code setupAllPorts} are replaced by the six passive port proxies; the GUI sync
 * uses {@link ContainerData} instead of {@code networkPackNT}; the audio loop, the jet particles,
 * the vent tower effect and {@code IFluidCopiable} are not ported.</p>
 */
public class PyroOvenEntity extends TileEntityMachinePolluting
        implements WorldlyContainer, MenuProvider, IFluidStandardTransceiver, IEnergyReceiver, IFluidCopiable, IPortManaged, IUpgradeInfoProvider {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 3, worldPosition.getY(), worldPosition.getZ() - 3,
                worldPosition.getX() + 4, worldPosition.getY() + 3.5, worldPosition.getZ() + 4);
    }

    /** {@code maxPower}. */
    public static final long MAX_POWER = 10_000_000L;
    /** {@code consumption}: HE per tick at speed level 0 and power-saving level 0. */
    public static final int CONSUMPTION = 10_000;
    /** {@code new FluidTank(Fluids.NONE, 24_000)} for both tanks. */
    public static final int TANK_CAPACITY = 24_000;
    /** {@code super(6, 50)}: 6 slots and 50 mB per smoke tank. */
    public static final int INVENTORY_SIZE = 6;
    public static final int SMOKE_CAPACITY = 50;
    /** {@code getValidUpgrades()}: SPEED, POWER and OVERDRIVE cap at level 3. */
    public static final int MAX_UPGRADE_LEVEL = 3;

    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_INPUT = 1;
    public static final int SLOT_OUTPUT = 2;
    public static final int SLOT_FLUID_ID = 3;
    public static final int SLOT_UPGRADE_A = 4;
    public static final int SLOT_UPGRADE_B = 5;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_PROGRESS = 2;
    public static final int DATA_PROGRESSING = 3;
    public static final int DATA_IN_FILL_LOW = 4;
    public static final int DATA_IN_FILL_HIGH = 5;
    public static final int DATA_IN_TYPE = 6;
    public static final int DATA_OUT_FILL_LOW = 7;
    public static final int DATA_OUT_FILL_HIGH = 8;
    public static final int DATA_OUT_TYPE = 9;
    public static final int DATA_VENTING = 10;
    public static final int DATA_UPGRADE_BASE = 11;
    public static final int DATA_COUNT = DATA_UPGRADE_BASE + UpgradeType.values().length;

    /** {@code tanks[0]} receives the fluid input, {@code tanks[1]} sends the fluid output. */
    public final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY)
    };

    public long power;
    public boolean isVenting;
    public boolean isProgressing;
    public float progress;

    /** Server loop state for the original {@code block.pyroOperate} client loop. */
    public final LoopAudio loopAudio = new LoopAudio();
    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private boolean loaded = true;
    @Nullable private PyroOvenRecipe lastValidRecipe;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            int syncedPower = (int) Math.max(0L, Math.min(power, MAX_POWER));
            return switch (index) {
                case DATA_POWER_LOW -> ShortSync.low(syncedPower);
                case DATA_POWER_HIGH -> ShortSync.high(syncedPower);
                case DATA_PROGRESS -> Math.round(progress * 1_000F);
                case DATA_PROGRESSING -> isProgressing ? 1 : 0;
                case DATA_IN_FILL_LOW -> ShortSync.low(tanks[0].getFill());
                case DATA_IN_FILL_HIGH -> ShortSync.high(tanks[0].getFill());
                case DATA_IN_TYPE -> tanks[0].getTankType().getId();
                case DATA_OUT_FILL_LOW -> ShortSync.low(tanks[1].getFill());
                case DATA_OUT_FILL_HIGH -> ShortSync.high(tanks[1].getFill());
                case DATA_OUT_TYPE -> tanks[1].getTankType().getId();
                case DATA_VENTING -> isVenting ? 1 : 0;
                default -> index >= DATA_UPGRADE_BASE && index < DATA_COUNT
                        ? IUpgradeInfoProvider.infoLevels(PyroOvenEntity.this)[index - DATA_UPGRADE_BASE] : 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public PyroOvenEntity(BlockPos pos, BlockState state) {
        super(PyroCokerRegistration.MACHINE_PYROOVEN_ENTITY.get(), pos, state, SMOKE_CAPACITY);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PyroOvenEntity oven) {
        oven.tick();
    }
    /** {@code setupAllPorts}/{@code updatePortPIFIFO.} group. */
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] portDefs;

    /** Layout ports as {@code TilePort} definitions, cached like the original {@code cachedPorts}. */
    public PortDef[] getTilePorts() {
        if (this.portDefs == null) {
            this.portDefs = PortDefs.groupByCell(getPorts(), PyroOvenLayout.Port::pos, PyroOvenLayout.Port::side);
        }
        return this.portDefs;
    }


    /** {@code TileEntityMachinePyroOven.updateEntity}, server side, minus battery/ports/packets. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            this.ports.setupAllPorts(getTilePorts());
            this.ports.updatePortPIFIFO(serverLevel);
        }

        // Library.chargeTEFromItems(slots, 0, power, maxPower), after the port pass.
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.getMaxPower());
        if (this.power != powerBeforeBattery) this.setChanged();

        this.applyIdentifierSlot();

        int speed = this.upgradeLevel(UpgradeType.SPEED);
        int powerSaving = this.upgradeLevel(UpgradeType.POWER);
        int overdrive = this.upgradeLevel(UpgradeType.OVERDRIVE);

        this.isProgressing = false;
        this.isVenting = false;

        boolean changed = false;
        if (this.canProcess()) {
            PyroOvenRecipe recipe = this.getMatchingRecipe();
            this.progress += 1F / Math.max((recipe.duration() - speed * (recipe.duration() / 4)) / (overdrive * 2 + 1), 1);
            this.isProgressing = true;
            this.power -= getConsumption(speed + overdrive * 2, powerSaving);

            if (this.progress >= 1F) {
                this.progress = 0F;
                this.finishRecipe(recipe);
                changed = true;
            }

            this.pollute(PollutionType.SOOT, PollutionHandler.SOOT_PER_SECOND);
            changed = true;
        } else {
            if (this.progress != 0F) changed = true;
            this.progress = 0F;
        }

        if (changed) this.setChanged();
        this.loopAudio.tick(this.level, this.worldPosition, this.isProgressing, LoopAudio.PYRO);
    }

    /** {@code TileEntityMachinePyroOven.getConsumption}. */
    public static int getConsumption(int speed, int powerSaving) {
        return (int) (CONSUMPTION * Math.pow(speed + 1, 2)) / (powerSaving + 1);
    }

    /** {@code tanks[0].setType(3, slots)}: a fluid identifier in slot 3 retypes the input tank. */
    private void applyIdentifierSlot() {
        ItemStack stack = this.items.get(SLOT_FLUID_ID);
        if (!(stack.getItem() instanceof ItemFluidIdentifier)) return;
        HbmFluid type = ItemFluidIdentifier.getPrimary(stack);
        if (this.tanks[0].getTankType() != type) this.tanks[0].setTankType(type);
    }

    /** {@code UpgradeManagerNT.checkSlots} + {@code getLevel}: one level per matching upgrade item. */
    public int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE_A, SLOT_UPGRADE_B);
        return this.upgradeManager.getLevel(type);
    }

    @Nullable public PyroOvenRecipe getMatchingRecipe() {
        if (this.level == null) return null;
        if (this.lastValidRecipe != null
                && PyroOvenRecipes.matches(this.lastValidRecipe, this.tanks[0].getTankType(), this.items.get(SLOT_INPUT))) {
            return this.lastValidRecipe;
        }
        PyroOvenRecipe recipe = PyroOvenRecipes.find(this.level, this.tanks[0].getTankType(), this.items.get(SLOT_INPUT));
        if (recipe != null) this.lastValidRecipe = recipe;
        return recipe;
    }

    /** {@code canProcess}: power, recipe, input amounts and output room. */
    public boolean canProcess() {
        int speed = this.upgradeLevel(UpgradeType.SPEED);
        int powerSaving = this.upgradeLevel(UpgradeType.POWER);
        if (this.power < getConsumption(speed, powerSaving)) return false;

        PyroOvenRecipe recipe = this.getMatchingRecipe();
        if (recipe == null) return false;
        if (recipe.hasInputFluid() && this.tanks[0].getFill() < recipe.inputFluid().amount()) return false;
        if (recipe.hasInputItem() && this.items.get(SLOT_INPUT).getCount() < recipe.inputItemCount()) return false;

        if (recipe.hasOutputFluid()) {
            PyroOvenRecipe.FluidAmount out = recipe.outputFluid();
            if (out.amount() + this.tanks[1].getFill() > this.tanks[1].getMaxFill()
                    && out.fluid() == this.tanks[1].getTankType()) {
                return false;
            }
        }

        ItemStack output = this.items.get(SLOT_OUTPUT);
        if (recipe.hasOutputItem() && !output.isEmpty()) {
            ItemStack expected = recipe.outputItem();
            if (expected.getCount() + output.getCount() > output.getMaxStackSize()) return false;
            // The original compares getItem() and getItemDamage(), not the item tags.
            if (expected.getItem() != output.getItem() || expected.getDamageValue() != output.getDamageValue()) return false;
        }

        return true;
    }

    /** {@code finishRecipe}: outputs first, then the input consumption. */
    public void finishRecipe(PyroOvenRecipe recipe) {
        if (recipe.hasOutputItem()) {
            ItemStack output = this.items.get(SLOT_OUTPUT);
            if (output.isEmpty()) {
                this.items.set(SLOT_OUTPUT, recipe.outputItem());
            } else {
                output.grow(recipe.outputItem().getCount());
            }
        }
        if (recipe.hasOutputFluid()) {
            this.tanks[1].setTankType(recipe.outputFluid().fluid());
            this.tanks[1].setFill(this.tanks[1].getFill() + recipe.outputFluid().amount());
        }
        if (recipe.hasInputItem()) {
            this.items.get(SLOT_INPUT).shrink(recipe.inputItemCount());
        }
        if (recipe.hasInputFluid()) {
            this.tanks[0].setFill(this.tanks[0].getFill() - recipe.inputFluid().amount());
        }
    }

    /** {@code TileEntityMachinePyroOven.vent()}: the flag the GUI uses, without the base hiss. */
    @Override protected void vent() {
        this.isVenting = true;
    }

    /** {@code getPorts()}: the five fluid/power cells of the west face. */
    public List<PyroOvenLayout.Port> getPorts() {
        return PyroOvenLayout.ports(this.worldPosition, this.facing());
    }

    /** {@code getSmokePorts()}: the single top smoke cell. */
    public PyroOvenLayout.Port getSmokePort() {
        return PyroOvenLayout.smokePort(this.worldPosition, this.facing());
    }

    private Direction facing() {
        BlockState state = this.getBlockState();
        return state.hasProperty(PyroOvenBlock.FACING) ? state.getValue(PyroOvenBlock.FACING) : Direction.NORTH;
    }

    public ContainerData data() { return this.data; }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.machinePyroOven"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new PyroOvenMenu(id, inventory, this, this.data);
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
        if ((slot == SLOT_UPGRADE_A || slot == SLOT_UPGRADE_B) && stack.getItem() instanceof MachineUpgradeItem
                && this.level != null && !this.level.isClientSide) {
            HbmSounds.play(this.level, this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 0.5D,
                    this.worldPosition.getZ() + 0.5D, "item.upgradePlug", 1.0F, 1.0F);
        }
        this.setChanged();
    }

    @Override public boolean stillValid(Player player) { return net.minecraft.world.Container.stillValidBlockEntity(this, player); }
    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    /** {@code getAccessibleSlotsFromSide}: only the input and the output are exposed to pipes. */
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_INPUT, SLOT_OUTPUT}; }
    /** {@code isItemValidForSlot}: automation may only insert into the input slot. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot == SLOT_INPUT; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return slot == SLOT_INPUT; }
    /** {@code canExtractItem}: only the output slot. */
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == SLOT_OUTPUT; }

    /// FLUID AND POWER NETWORKS ///

    @Override public HbmFluidTank[] getAllTanks() { return new HbmFluidTank[]{this.tanks[0], this.tanks[1], this.smoke}; }
    @Override public HbmFluidTank[] getSendingTanks() { return new HbmFluidTank[]{this.tanks[1], this.smoke}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[]{this.tanks[0]}; }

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
        this.tanks[0].readFromNBT(tag, "t0");
        this.tanks[1].readFromNBT(tag, "t1");
        this.progress = tag.getFloat("prog");
        this.power = tag.getLong("power");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        this.tanks[0].writeToNBT(tag, "t0");
        this.tanks[1].writeToNBT(tag, "t1");
        tag.putFloat("prog", this.progress);
        tag.putLong("power", this.power);
    }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED || type == UpgradeType.POWER;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_pyrooven"));
        if (type == UpgradeType.SPEED) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_DELAY, "-" + (level * 25) + "%"));
            info.add(ChatFormatting.RED + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "+" + (Math.pow(level + 1, 2) * 100 - 100) + "%"));
        }
        if (type == UpgradeType.POWER) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "-" + (100 - 100 / (level + 1)) + "%"));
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
