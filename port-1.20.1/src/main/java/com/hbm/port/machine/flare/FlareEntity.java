package com.hbm.port.machine.flare;

import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;

import com.hbm.port.api.upgrade.IUpgradeInfoProvider;
import com.hbm.port.api.upgrade.UpgradeManagerNT;
import java.util.HashMap;
import net.minecraft.ChatFormatting;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyProvider;
import com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.api.fluid.trait.FT_Flammable;
import com.hbm.port.api.fluid.trait.FluidTrait;
import com.hbm.port.api.fluid.trait.FluidTrait.FluidReleaseType;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Gaseous;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Gaseous_ART;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.pollution.PollutionSources;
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
 * Port of {@code com.hbm.tileentity.machine.oil.TileEntityMachineGasFlare}.
 *
 * <p>Values are the original ones: a 100,000 HE buffer, one 64,000 mB tank initialised to GAS,
 * six slots (battery 0, fluid container in 1, emptied container out 2, fluid identifier 3,
 * upgrades 4 and 5), a 50 mB/t vent limit and a 10 mB/t burn limit. The burn yield is
 * {@code heat * mB / 1,000 / penalty}, with penalty 5 for gaseous fluids and 10 for the rest, then
 * {@code + yield * level / 3} from the EFFECT upgrade. GAS and OIL carry
 * {@code FT_Flammable(10,000)}, so a gaseous flammable fluid is worth 2 HE/mB and a liquid one
 * 1 HE/mB, exactly like the original.</p>
 *
 * <p>Gates: everything needs {@code isOn} (the flow valve) and a non-empty tank. With the ignition
 * ({@code doesBurn}) off, or with a non-flammable fluid, a gaseous tank is vented at up to
 * 50 mB/t and produces no power; a non-gaseous, non-flammable fluid does nothing. With ignition on
 * and a flammable fluid, at most 10 mB/t are burned for power.</p>
 *
 * <p>Deviations, all documented in {@code merge/pollution/NOTES.md}: the two upgrade slots are
 * read through the UpgradeManagerNT (SPEED raises vent/burn by 100%/level, EFFECT adds
 * yield/3 bonus power); the battery slot has no
 * battery item API to charge from yet; the tilt check, redstone-over-radio, the OpenComputers /
 * EnergyControl info hooks, the gas-flame particles, fire damage and sounds have no equivalent in
 * this slice and are omitted. The pollution half of {@code FluidTrait.onRelease} is applied to
 * both the vent and burn paths; the trait's radiation release half is still omitted. NBT keeps
 * the original {@code powerTime}, {@code gas}, {@code isOn} and {@code doesBurn} keys.</p>
 */
public class FlareEntity extends BlockEntity implements WorldlyContainer, MenuProvider, IFluidStandardReceiver, IEnergyProvider, IFluidCopiable, IUpgradeInfoProvider {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

    /** {@code TileEntityMachineGasFlare.maxPower}. */
    public static final long MAX_POWER = 100_000L;
    /** {@code new FluidTank(Fluids.GAS, 64000)}. */
    public static final int TANK_CAPACITY = 64_000;
    /** {@code int maxVent = 50}. */
    public static final int MAX_VENT = 50;
    /** {@code int maxBurn = 10}. */
    public static final int MAX_BURN = 10;
    /** {@code int penalty = 5} for gaseous fluids. */
    public static final int GAS_PENALTY = 5;
    /** {@code int penalty = 10} for liquids. */
    public static final int LIQUID_PENALTY = 10;
    /** {@code super(6)}. */
    public static final int INVENTORY_SIZE = 6;

    public static final int SLOT_BATTERY = 0;
    public static final int SLOT_FLUID_IN = 1;
    public static final int SLOT_FLUID_OUT = 2;
    public static final int SLOT_FLUID_ID = 3;
    public static final int SLOT_UPGRADE_1 = 4;
    public static final int SLOT_UPGRADE_2 = 5;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_FILL_LOW = 2;
    public static final int DATA_FILL_HIGH = 3;
    public static final int DATA_IS_ON = 4;
    public static final int DATA_DOES_BURN = 5;
    public static final int DATA_TANK_TYPE = 6;
    public static final int DATA_BURNING = 7;
    public static final int DATA_COUNT = 8;

    /** {@code TileEntityMachineGasFlare.tank}. */
    public final HbmFluidTank tank = new HbmFluidTank(HbmFluids.GAS, TANK_CAPACITY);
    private final HbmFluidTank[] tanks = {this.tank};

    public long power;
    public boolean isOn;
    public boolean doesBurn;
    protected int fluidUsed;
    protected int output;

    private final NonNullList<ItemStack> items = NonNullList.withSize(INVENTORY_SIZE, ItemStack.EMPTY);
    public final UpgradeManagerNT upgradeManager = new UpgradeManagerNT(this);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_POWER_LOW -> (int) (power & 0xFFFFL);
                case DATA_POWER_HIGH -> (int) (power >>> 16);
                case DATA_FILL_LOW -> tank.getFill() & 0xFFFF;
                case DATA_FILL_HIGH -> tank.getFill() >>> 16;
                case DATA_IS_ON -> isOn ? 1 : 0;
                case DATA_DOES_BURN -> doesBurn ? 1 : 0;
                case DATA_TANK_TYPE -> tank.getTankType().getId();
                case DATA_BURNING -> isBurning() ? 1 : 0;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public FlareEntity(BlockPos pos, BlockState state) {
        super(FlareRegistration.MACHINE_FLARE_ENTITY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FlareEntity flare) {
        flare.tick();
    }

    /** {@code TileEntityMachineGasFlare.updateEntity}, server side, minus ports/upgrades/effects. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        this.fluidUsed = 0;
        this.output = 0;

        this.setTankTypeFromSlot();
        boolean changed = FluidContainerSlots.drainInto(this.tank, this.items, SLOT_FLUID_IN, SLOT_FLUID_OUT);

        if (this.isOn && this.tank.getFill() > 0) {
            HbmFluid type = this.tank.getTankType();

            this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE_1, SLOT_UPGRADE_2);
            int burnLevel = this.upgradeManager.getLevel(UpgradeType.SPEED);
            int yieldLevel = this.upgradeManager.getLevel(UpgradeType.EFFECT);
            int maxVent = MAX_VENT + MAX_VENT * burnLevel;
            int maxBurn = MAX_BURN + MAX_BURN * burnLevel;

            if (!this.doesBurn || !isFlammable(type)) {
                if (isGaseous(type)) {
                    int eject = Math.min(maxVent, this.tank.getFill());
                    this.fluidUsed = eject;
                    this.tank.setFill(this.tank.getFill() - eject);
                    FluidTrait.onRelease(this.level, this.worldPosition, type, FluidReleaseType.SPILL,
                            eject * PollutionSources.FLARE_RELEASE_MULTIPLIER);
                    changed = true;
                }
            } else {
                int eject = Math.min(maxBurn, this.tank.getFill());
                this.fluidUsed = eject;
                this.tank.setFill(this.tank.getFill() - eject);
                FluidTrait.onRelease(this.level, this.worldPosition, type, FluidReleaseType.BURN,
                        eject * PollutionSources.FLARE_RELEASE_MULTIPLIER);

                int penalty = isGaseous(type) ? GAS_PENALTY : LIQUID_PENALTY;
                long powerProd = type.getTrait(FT_Flammable.class).getHeatEnergy() * eject / 1_000L;
                powerProd /= penalty;
                powerProd += powerProd * yieldLevel / 3;

                this.output = (int) powerProd;
                this.power += powerProd;
                if (this.power > MAX_POWER) this.power = MAX_POWER;
                changed = true;
            }
        }

        // Library.chargeItemsFromTE(slots, 0, power, maxPower), after the burn pass.
        long powerBeforeBattery = this.power;
        this.power = BatterySlots.chargeItemsFromTE(this.items, SLOT_BATTERY, this.power, this.getMaxPower());
        changed |= this.power != powerBeforeBattery;

        if (changed) this.setChanged();
    }

    /** {@code tank.setType(3, slots)}: the fluid identifier item in slot 3 selects the tank type. */
    protected void setTankTypeFromSlot() {
        ItemStack stack = this.items.get(SLOT_FLUID_ID);
        if (!(stack.getItem() instanceof ItemFluidIdentifier)) return;
        HbmFluid type = ItemFluidIdentifier.getPrimary(stack);
        if (this.tank.getTankType() == type) return;
        this.tank.setTankType(type);
        this.setChanged();
    }

    /** {@code FT_Flammable} present; the only requirement for producing power. */
    public static boolean isFlammable(HbmFluid type) {
        return type != null && type.hasTrait(FT_Flammable.class);
    }

    /** {@code FT_Gaseous} or {@code FT_Gaseous_ART}; vents and gets the 5x burn penalty. */
    public static boolean isGaseous(HbmFluid type) {
        return type != null && (type.hasTrait(FT_Gaseous.class) || type.hasTrait(FT_Gaseous_ART.class));
    }

    /** The exact condition of the GUI flame sprite: valve open, ignition on, fuel and flammable. */
    public boolean isBurning() {
        return this.isOn && this.doesBurn && this.tank.getFill() > 0 && isFlammable(this.tank.getTankType());
    }

    /** {@code TileEntityMachineGasFlare.getPorts()}: the four port cells in absolute coordinates. */
    public List<FlareLayout.Port> getPorts() {
        return FlareLayout.ports(this.worldPosition);
    }

    public boolean toggleValve() {
        this.isOn = !this.isOn;
        this.setChanged();
        return true;
    }

    public boolean toggleIgnition() {
        this.doesBurn = !this.doesBurn;
        this.setChanged();
        return true;
    }

    /** {@code receiveControl}: the two GUI buttons flip the flow valve and the ignition. */
    public boolean handleButton(int id) {
        return switch (id) {
            case FlareMenu.BUTTON_VALVE -> this.toggleValve();
            case FlareMenu.BUTTON_IGNITION -> this.toggleIgnition();
            default -> false;
        };
    }

    /// MENU AND INVENTORY ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.machineGasFlare"); }

    @Override @Nullable public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new FlareMenu(id, inventory, this, this.data);
    }

    public ContainerData data() { return this.data; }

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

    @Override public int[] getSlotsForFace(Direction side) { return new int[]{0, 1, 2, 3, 4, 5}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return slot != SLOT_FLUID_OUT; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return true; }

    /// FLUID AND POWER NETWORKS ///

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return this.tanks; }

    /// COPY TOOL ///

    /** Original {@code getSettings}: gas id, flow valve and ignition. */
    @Override public CompoundTag getSettings(net.minecraft.world.level.Level level, BlockPos pos) {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("fluidID", new int[]{this.tank.getTankType().getId()});
        tag.putBoolean("isOn", this.isOn);
        tag.putBoolean("doesBurn", this.doesBurn);
        return tag;
    }

    /** Original {@code pasteSettings}; the index guard only stops hand-crafted tags crashing. */
    @Override public void pasteSettings(CompoundTag nbt, int index, net.minecraft.world.level.Level level,
            @Nullable Player player, BlockPos pos) {
        int[] ids = nbt.getIntArray("fluidID");
        if (index < 0 || index >= ids.length) return;
        this.tank.setTankType(HbmFluids.fromId(ids[index]));
        if (nbt.contains("isOn")) this.isOn = nbt.getBoolean("isOn");
        if (nbt.contains("doesBurn")) this.doesBurn = nbt.getBoolean("doesBurn");
    }

    /** {@code TileEntityMachineGasFlare.getFluidPriority()}. */
    @Override public ConnectionPriority getFluidPriority() { return ConnectionPriority.LOW; }

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = Math.max(0L, Math.min(power, MAX_POWER)); }
    @Override public long getMaxPower() { return MAX_POWER; }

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
        this.power = tag.getLong("powerTime");
        this.tank.readFromNBT(tag, "gas");
        this.isOn = tag.getBoolean("isOn");
        this.doesBurn = tag.getBoolean("doesBurn");
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putLong("powerTime", this.power);
        this.tank.writeToNBT(tag, "gas");
        tag.putBoolean("isOn", this.isOn);
        tag.putBoolean("doesBurn", this.doesBurn);
    }
    /** UpgradeManagerNT.getLevel over slots SLOT_UPGRADE_1..SLOT_UPGRADE_2. */
    public int upgradeLevel(UpgradeType type) {
        this.upgradeManager.checkSlots(this.items, SLOT_UPGRADE_1, SLOT_UPGRADE_2);
        return this.upgradeManager.getLevel(type);
    }
    // IUpgradeInfoProvider (original lines verbatim)
    @Override public boolean canProvideInfo(UpgradeType type, int level, boolean extendedInfo) {
        return type == UpgradeType.SPEED || type == UpgradeType.EFFECT;
    }

    @Override public void provideInfo(UpgradeType type, int level, List<String> info, boolean extendedInfo) {
        info.add(IUpgradeInfoProvider.getStandardLabel("block.hbm.machine_flare"));
        if (type == UpgradeType.SPEED) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_CONSUMPTION, "+" + (level * 100) + "%"));
        }
        if (type == UpgradeType.EFFECT) {
            info.add(ChatFormatting.GREEN + IUpgradeInfoProvider.resolveKey(KEY_EFFICIENCY, "+" + (100 * level / 3) + "%"));
        }
    }

    @Override public HashMap<UpgradeType, Integer> getValidUpgrades() {
        HashMap<UpgradeType, Integer> upgrades = new HashMap<>();
        upgrades.put(UpgradeType.SPEED, 3);
        upgrades.put(UpgradeType.EFFECT, 3);
        return upgrades;
    }

}
