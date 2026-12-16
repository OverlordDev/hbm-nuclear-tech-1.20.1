package com.hbm.port.missile;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerRegistry;
import com.hbm.port.machine.ShortSync;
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
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandlerModifiable;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/**
 * Port of {@code TileEntityLaunchPad} + {@code TileEntityLaunchPadBase}:
 *
 * <ul>
 *   <li>the original seven slots: missile, designator, battery, fuel in/out, oxidizer in/out;</li>
 *   <li>the original 100,000 HE buffer, 75,000 HE launch cost and two 24,000 mB fuel tanks;</li>
 *   <li>the original fuel mapping (ethanol/peroxide, kerosene/peroxide, kerosene/oxygen,
 *       jet fuel/oxygen) and the original per-missile fuel capacities;</li>
 *   <li>the original 100 tick loading delay, loading/ready/missing states and the redstone rising
 *       edge launch;</li>
 *   <li>the original NBT keys for power, tanks, delay and redstone counters.</li>
 * </ul>
 *
 * <p>Deviations, all documented in {@code merge/missiles/NOTES.md}: the battery slot stays inert
 * because {@code IBatteryItem} is not ported; the designator slot now accepts the ported
 * {@link Designator} items and a ready designator overrides the target, while a pad without a
 * designator uses the coordinate pair stored on the pad and edited in the GUI (the original
 * required a designator for every launch); energy is received through the ported UNINOS power
 * network and fluid through the ported UNINOS fluid network; the original fluid-container loading
 * is kept through the ported container registry. The existing fluid audit pins {@code ETHANOL} and
 * {@code KEROSENE_REFORM} as absent, so the two unported fuel sides use {@code KEROSENE}; the
 * missile fuel enum, capacities and amounts stay original.</p>
 */
public class LaunchPadEntity extends BlockEntity implements IEnergyReceiver, IFluidStandardReceiver, WorldlyContainer, MenuProvider, PadTargetHolder, IFluidCopiable{
    public static final int SLOT_MISSILE = 0;
    public static final int SLOT_DESIGNATOR = 1;
    public static final int SLOT_BATTERY = 2;
    public static final int SLOT_FUEL_IN = 3;
    public static final int SLOT_FUEL_OUT = 4;
    public static final int SLOT_OXIDIZER_IN = 5;
    public static final int SLOT_OXIDIZER_OUT = 6;
    public static final int SLOT_COUNT = 7;
    public static final int TANK_CAPACITY = 24_000;
    public static final long MAX_POWER = 100_000L;
    public static final long LAUNCH_POWER = 75_000L;
    public static final int LOADING_DELAY = 100;
    public static final int STATE_MISSING = 0;
    public static final int STATE_LOADING = 1;
    public static final int STATE_READY = 2;
    public static final int DATA_COUNT = 12;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY)};
    private long power;
    private int delay;
    private int state = STATE_MISSING;
    private int targetX;
    private int targetZ;
    private int redstonePower;
    private int prevRedstonePower;
    private boolean loaded = true;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            int powerBits = (int) Math.min(power, Integer.MAX_VALUE);
            return switch (index) {
                case 0 -> state;
                case 1 -> delay;
                case 2 -> ShortSync.low(targetX);
                case 3 -> ShortSync.high(targetX);
                case 4 -> ShortSync.low(targetZ);
                case 5 -> ShortSync.high(targetZ);
                case 6 -> ShortSync.low(powerBits);
                case 7 -> ShortSync.high(powerBits);
                case 8 -> tanks[0].getFill();
                case 9 -> tanks[1].getFill();
                case 10 -> tanks[0].getTankType().getId();
                case 11 -> tanks[1].getTankType().getId();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public LaunchPadEntity(BlockPos pos, BlockState state) {
        super(MissileRegistration.LAUNCH_PAD_ENTITY.get(), pos, state);
        this.targetX = pos.getX();
        this.targetZ = pos.getZ();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, LaunchPadEntity entity) {
        entity.tick();
    }

    /** Original {@code TileEntityLaunchPad.updateEntity} server branch plus the base-class update. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.setFuelFromMissile();

        int signal = this.redstoneSignal();
        if (signal > 0 && this.prevRedstonePower <= 0) this.launchFromTarget();
        this.prevRedstonePower = signal;
        this.redstonePower = signal;

        if (this.delay > 0) this.delay--;
        if (!this.isMissileValid() || !this.hasFuel()) this.delay = LOADING_DELAY;

        if (!this.isMissileValid() || !this.hasFuel()) {
            this.state = STATE_MISSING;
        } else {
            this.state = this.delay > 0 ? STATE_LOADING : STATE_READY;
        }

        // Library.chargeTEFromItems(slots, 2, power, maxPower) from TileEntityLaunchPadBase.
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.getMaxPower());

        this.loadTank(SLOT_FUEL_IN, SLOT_FUEL_OUT, this.tanks[0]);
        this.loadTank(SLOT_OXIDIZER_IN, SLOT_OXIDIZER_OUT, this.tanks[1]);
    }

    private int redstoneSignal() {
        int signal = 0;
        if (this.level.hasNeighborSignal(this.worldPosition)) signal++;
        for (int i = 0; i < LaunchPadPartBlock.DX.length; i++) {
            if (this.level.hasNeighborSignal(LaunchPadPartBlock.part(this.worldPosition, i))) signal++;
        }
        return signal;
    }

    /** Original {@code setFuel(ItemMissile)}. */
    public void setFuelFromMissile() {
        if (!this.isMissileValid()) return;
        MissileItem item = (MissileItem) this.items.get(SLOT_MISSILE).getItem();
        switch (item.profile.fuel()) {
            case ETHANOL_PEROXIDE -> {
                /* The port's fluid table has no ETHANOL (ChemicalPlantGameTests pins that); kerosene
                   is the ported liquid hydrocarbon used for the original 4,000 mB ethanol side. */
                this.tanks[0].setTankType(HbmFluids.KEROSENE);
                this.tanks[1].setTankType(HbmFluids.PEROXIDE);
            }
            case KEROSENE_PEROXIDE -> {
                this.tanks[0].setTankType(HbmFluids.KEROSENE);
                this.tanks[1].setTankType(HbmFluids.PEROXIDE);
            }
            case KEROSENE_LOXY -> {
                this.tanks[0].setTankType(HbmFluids.KEROSENE);
                this.tanks[1].setTankType(HbmFluids.OXYGEN);
            }
            case JETFUEL_LOXY -> {
                /* KEROSENE_REFORM is likewise absent; kerosene stands in for the 16,000 mB side. */
                this.tanks[0].setTankType(HbmFluids.KEROSENE);
                this.tanks[1].setTankType(HbmFluids.OXYGEN);
            }
            case SOLID -> { }
        }
    }

    public boolean isMissileValid() {
        return !this.items.get(SLOT_MISSILE).isEmpty() && this.isMissileValid(this.items.get(SLOT_MISSILE));
    }

    public boolean isMissileValid(ItemStack stack) {
        return stack.getItem() instanceof MissileItem item && item.profile != null && item.profile.launchable();
    }

    /** Original {@code hasFuel}: 75,000 HE and both tanks at the missile's fuel capacity. */
    public boolean hasFuel() {
        if (this.power < LAUNCH_POWER) return false;
        if (this.isMissileValid()) {
            MissileItem item = (MissileItem) this.items.get(SLOT_MISSILE).getItem();
            int cap = item.profile.fuelCap();
            return this.tanks[0].getFill() >= cap && this.tanks[1].getFill() >= cap;
        }
        return false;
    }

    /** Original {@code canLaunch}. */
    public boolean canLaunch() {
        return this.isMissileValid() && this.hasFuel() && this.delay <= 0;
    }

    public MissileEntity instantiateMissile(int targetX, int targetZ) {
        if (!this.isMissileValid()) return null;
        MissileItem item = (MissileItem) this.items.get(SLOT_MISSILE).getItem();
        return new MissileEntity(this.level, this.worldPosition.getX() + 0.5D,
                this.worldPosition.getY() + 1D, this.worldPosition.getZ() + 0.5D,
                targetX, targetZ, item.profile);
    }

    /** Original {@code finalizeLaunch}: consumes power, both fuel tanks and the missile item. */
    public void finalizeLaunch(MissileEntity missile) {
        this.level.addFreshEntity(missile);
        this.consumeLaunchCost();
    }

    /**
     * Original {@code launchFromDesignator}: a ready designator in slot 1 supplies the coordinates,
     * otherwise the target pair stored on the pad (the port's replacement for the designator-only
     * targeting of the original) is used.
     */
    public boolean launchFromTarget() {
        ItemStack designator = this.items.get(SLOT_DESIGNATOR);
        if (designator.getItem() instanceof Designator item && item.isReady(designator)) {
            return this.launchToCoordinate(item.targetX(designator), item.targetZ(designator));
        }
        return this.launchToCoordinate(this.targetX, this.targetZ);
    }

    public boolean launchToCoordinate(int targetX, int targetZ) {
        if (!this.canLaunch()) return false;
        MissileItem item = (MissileItem) this.items.get(SLOT_MISSILE).getItem();
        if (item.profile == com.hbm.port.missile.MissileSpecialType.ANTI_BALLISTIC) {
            AbmMissileEntity abm = this.instantiateAbm();
            this.finalizeAbmLaunch(abm);
            return true;
        }
        MissileEntity missile = this.instantiateMissile(targetX, targetZ);
        if (missile == null) return false;
        this.finalizeLaunch(missile);
        return true;
    }

    /** Original {@code instantiateMissile} ABM branch: no target coordinates, starts upward at 1.5. */
    public AbmMissileEntity instantiateAbm() {
        if (!this.isMissileValid()) return null;
        AbmMissileEntity abm = new AbmMissileEntity(com.hbm.port.entity.fx.FxEntityRegistration.ABM.get(), this.level);
        abm.setPos(this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 1D,
                this.worldPosition.getZ() + 0.5D);
        abm.setDeltaMovement(0D, AbmMissileEntity.BASE_SPEED, 0D);
        return abm;
    }

    public void finalizeAbmLaunch(AbmMissileEntity missile) {
        if (missile.tracking == null) {
            /* launchToCoordinate: original leaves tracking null so the ABM searches after activation. */
        }
        this.level.addFreshEntity(missile);
        this.consumeLaunchCost();
    }

    private void consumeLaunchCost() {
        this.power -= LAUNCH_POWER;
        if (this.isMissileValid()) {
            MissileItem item = (MissileItem) this.items.get(SLOT_MISSILE).getItem();
            int cap = item.profile.fuelCap();
            this.tanks[0].setFill(this.tanks[0].getFill() - cap);
            this.tanks[1].setFill(this.tanks[1].getFill() - cap);
        }
        this.items.get(SLOT_MISSILE).shrink(1);
        if (this.items.get(SLOT_MISSILE).isEmpty()) this.items.set(SLOT_MISSILE, ItemStack.EMPTY);
        this.delay = LOADING_DELAY;
        this.setChanged();
    }

    /** Original {@code launchToEntity}: an ABM gets the entity as tracking target, others aim at its coordinates. */
    public boolean launchToEntity(net.minecraft.world.entity.Entity target) {
        if (!this.canLaunch()) return false;
        MissileItem item = (MissileItem) this.items.get(SLOT_MISSILE).getItem();
        if (item.profile == com.hbm.port.missile.MissileSpecialType.ANTI_BALLISTIC) {
            AbmMissileEntity abm = this.instantiateAbm();
            abm.tracking = target;
            this.finalizeAbmLaunch(abm);
            return true;
        }
        return this.launchToCoordinate((int) Math.floor(target.getX()), (int) Math.floor(target.getZ()));
    }

    /** Original {@code getFuelState}; -1 short, 0 solid, 1 full. */
    public int getFuelState() { return this.getGaugeState(0); }
    public int getOxidizerState() { return this.getGaugeState(1); }

    public int getGaugeState(int tank) {
        if (!this.isMissileValid()) return 0;
        MissileItem item = (MissileItem) this.items.get(SLOT_MISSILE).getItem();
        if (item.profile.fuel() == MissileItem.MissileFuel.SOLID) return 0;
        return this.tanks[tank].getFill() >= item.profile.fuelCap() ? 1 : -1;
    }

    /** Original {@code FluidTank.loadTank} through the ported container registry. */
    private boolean loadTank(int in, int out, HbmFluidTank tank) {
        ItemStack input = this.items.get(in);
        if (input.isEmpty()) return false;
        int amount = FluidContainerRegistry.getAmount(input);
        if (amount <= 0) return false;
        HbmFluid fluid = FluidContainerRegistry.getFluid(input);
        if (fluid != tank.getTankType()) return false;
        if (tank.getFill() + amount > tank.getMaxFill()) return false;
        ItemStack empty = FluidContainerRegistry.getEmptyContainer(input);
        if (empty == null || empty.isEmpty()) return false;
        ItemStack output = this.items.get(out);
        if (!output.isEmpty() && (!ItemStack.isSameItemSameTags(output, empty)
                || output.getCount() + 1 > output.getMaxStackSize())) return false;

        tank.setFill(tank.getFill() + amount);
        input.shrink(1);
        if (input.isEmpty()) this.items.set(in, ItemStack.EMPTY);
        if (output.isEmpty()) this.items.set(out, empty.copy());
        else output.grow(1);
        this.setChanged();
        return true;
    }

    public HbmFluidTank fuelTank() { return this.tanks[0]; }
    public HbmFluidTank oxidizerTank() { return this.tanks[1]; }
    public int delay() { return this.delay; }
    public int state() { return this.state; }
    public int targetX() { return this.targetX; }
    public int targetZ() { return this.targetZ; }
    public int redstonePower() { return this.redstonePower; }

    @Override public BlockPos padPos() { return this.worldPosition; }

    @Override
    public void setTarget(int x, int z) {
        this.targetX = x;
        this.targetZ = z;
        this.setChanged();
    }

    public void setDelay(int delay) { this.delay = delay; this.setChanged(); }

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }
    @Override public boolean canConnect(Direction side) { return side != Direction.UP && side != Direction.DOWN; }

    @Override public HbmFluidTank[] getAllTanks() { return this.tanks; }
    @Override public HbmFluidTank[] getReceivingTanks() { return this.tanks; }
    @Override public boolean canConnect(HbmFluid type, Direction side) { return side != Direction.UP && side != Direction.DOWN; }

    public ContainerData data() { return this.data; }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.launch_pad"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) { return new LaunchPadMenu(id, inventory, this, this.data); }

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

    /** Original {@code isItemValidForSlot} plus the fluid-container rules of the two input slots. */
    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        return switch (slot) {
            case SLOT_MISSILE -> this.isMissileValid(stack);
            case SLOT_DESIGNATOR -> stack.getItem() instanceof Designator;
            case SLOT_BATTERY -> BatterySlots.isBatteryItem(stack);
            case SLOT_FUEL_IN, SLOT_OXIDIZER_IN -> FluidContainerRegistry.getAmount(stack) > 0;
            default -> false;
        };
    }

    /** Original {@code getAccessibleSlotsFromSide} is the missile slot only, extraction disabled. */
    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_MISSILE}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return this.canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.power = tag.getLong("power");
        this.tanks[0].readFromNBT(tag, "t0");
        this.tanks[1].readFromNBT(tag, "t1");
        this.delay = tag.getInt("delay");
        this.targetX = tag.contains("targetX") ? tag.getInt("targetX") : this.worldPosition.getX();
        this.targetZ = tag.contains("targetZ") ? tag.getInt("targetZ") : this.worldPosition.getZ();
        this.redstonePower = tag.getInt("redstonePower");
        this.prevRedstonePower = tag.getInt("prevRedstonePower");
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putLong("power", this.power);
        this.tanks[0].writeToNBT(tag, "t0");
        this.tanks[1].writeToNBT(tag, "t1");
        tag.putInt("delay", this.delay);
        tag.putInt("targetX", this.targetX);
        tag.putInt("targetZ", this.targetZ);
        tag.putInt("redstonePower", this.redstonePower);
        tag.putInt("prevRedstonePower", this.prevRedstonePower);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!this.remove && side != null && capability == ForgeCapabilities.ITEM_HANDLER) {
            return this.handlers[side.ordinal()].cast();
        }
        return super.getCapability(capability, side);
    }

    @Override public void onChunkUnloaded() { this.loaded = false; super.onChunkUnloaded(); }
    @Override public void setRemoved() { this.loaded = false; super.setRemoved(); }
    @Override public void reviveCaps() { super.reviveCaps(); this.loaded = true; this.handlers = SidedInvWrapper.create(this, Direction.values()); }
    @Override public void invalidateCaps() { super.invalidateCaps(); for (LazyOptional<IItemHandlerModifiable> handler : this.handlers) handler.invalidate(); }

    /** Used by the menu to mirror {@code getFuelState}/{@code getOxidizerState}. */
    public List<HbmFluidTank> tanks() { return List.of(this.tanks[0], this.tanks[1]); }
}
