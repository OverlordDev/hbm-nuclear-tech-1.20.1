package com.hbm.port.missile;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerRegistry;
import com.hbm.port.fluid.container.FluidContainerSlots;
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
 * Port of {@code TileEntityLaunchPadLarge} on top of the {@code TileEntityLaunchPadBase} behaviour
 * the normal pad already carries.
 *
 * <p>Shared with {@link LaunchPadEntity}: the seven slots (missile, designator, battery, fuel
 * in/out, oxidizer in/out), the 100,000 HE buffer, the 75,000 HE launch cost, the two 24,000 mB
 * tanks, the fuel mapping and the original NBT keys. Differences of the large pad, all from the
 * original class:</p>
 *
 * <ul>
 *   <li>launch offset 2 instead of 1 ({@code getLaunchOffset()} is {@code 2D});</li>
 *   <li>the erector/lift state machine with its {@code delay = 20} phase timer, the 1.5/tick
 *       erector and 0.025/tick lift speeds, both halved for {@code HUGE}/{@code ATLAS} form
 *       factors, gated on {@code power >= 75,000};</li>
 *   <li>{@code isReadyForLaunch()} is {@code erected && readyToLoad}, so a missile only launches
 *       after the erector has lowered it onto the pad and raised it again;</li>
 *   <li>{@code finalizeLaunch} clears {@code erected} instead of re-arming a loading delay;</li>
 *   <li>NBT adds {@code erected}, {@code readyToLoad}, {@code lift}, {@code erector} and
 *       {@code formFactor}.</li>
 * </ul>
 *
 * <p>Not ported, documented in {@code merge/missile3/NOTES.md}: the client-side erector/lift
 * animation, its looped door sounds, the two launch smoke particle emitters and the {@code toRender}
 * missile model, because this slice ships no 3D renderer; the lift/erector floats are still
 * simulated and saved so the state machine runs identically on the server. Like the normal pad,
 * the battery slot stays inert ({@code IBatteryItem} is not ported) and energy arrives through the
 * ported power network.</p>
 */
public class LaunchPadLargeEntity extends BlockEntity implements IEnergyReceiver, IFluidStandardReceiver,
        WorldlyContainer, MenuProvider, PadTargetHolder, IFluidCopiable{
    /** The model reaches outside the core cell. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return INFINITE_EXTENT_AABB;
    }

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
    /** {@code TileEntityLaunchPadLarge.delay}, the erector phase timer. */
    public static final int PHASE_DELAY = 20;
    public static final float ERECTOR_START = 90F;
    public static final float LIFT_START = 1F;
    public static final int DATA_COUNT = 12;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private final HbmFluidTank[] tanks = {
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY),
            new HbmFluidTank(HbmFluids.NONE, TANK_CAPACITY)};
    private long power;
    private int delay = PHASE_DELAY;
    private int state = LaunchPadEntity.STATE_MISSING;
    private int targetX;
    private int targetZ;
    private int redstonePower;
    private int prevRedstonePower;
    private boolean loaded = true;
    /** {@code TileEntityLaunchPadLarge.erected}: missile in launch position. */
    public boolean erected;
    /** {@code readyToLoad}: the erector and lift are back in loading position. */
    public boolean readyToLoad;
    /** {@code scheduleErect}: raise the missile once the phase delay has almost run out. */
    public boolean scheduleErect;
    public float lift = LIFT_START;
    public float erector = ERECTOR_START;
    public int formFactor = -1;
    private LazyOptional<IItemHandlerModifiable>[] handlers = SidedInvWrapper.create(this, Direction.values());

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            int powerBits = (int) Math.min(LaunchPadLargeEntity.this.power, Integer.MAX_VALUE);
            return switch (index) {
                case 0 -> LaunchPadLargeEntity.this.state;
                case 1 -> LaunchPadLargeEntity.this.delay;
                case 2 -> ShortSync.low(LaunchPadLargeEntity.this.targetX);
                case 3 -> ShortSync.high(LaunchPadLargeEntity.this.targetX);
                case 4 -> ShortSync.low(LaunchPadLargeEntity.this.targetZ);
                case 5 -> ShortSync.high(LaunchPadLargeEntity.this.targetZ);
                case 6 -> ShortSync.low(powerBits);
                case 7 -> ShortSync.high(powerBits);
                case 8 -> LaunchPadLargeEntity.this.tanks[0].getFill();
                case 9 -> LaunchPadLargeEntity.this.tanks[1].getFill();
                case 10 -> LaunchPadLargeEntity.this.tanks[0].getTankType().getId();
                case 11 -> LaunchPadLargeEntity.this.tanks[1].getTankType().getId();
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public LaunchPadLargeEntity(BlockPos pos, BlockState state) {
        super(Missile3Registration.LAUNCH_PAD_LARGE_ENTITY.get(), pos, state);
        this.targetX = pos.getX();
        this.targetZ = pos.getZ();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, LaunchPadLargeEntity entity) {
        entity.tick();
    }

    /** {@code TileEntityLaunchPadLarge.updateEntity} plus the base-class update of the original. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;

        this.setFuelFromMissile();
        FluidContainerSlots.drainInto(this.tanks[0], this.items, SLOT_FUEL_IN, SLOT_FUEL_OUT);
        FluidContainerSlots.drainInto(this.tanks[1], this.items, SLOT_OXIDIZER_IN, SLOT_OXIDIZER_OUT);

        // Library.chargeTEFromItems(slots, 2, power, maxPower) from TileEntityLaunchPadBase.
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.getMaxPower());

        int signal = this.redstoneSignal();
        if (signal > 0 && this.prevRedstonePower <= 0) this.launchFromTarget();
        this.prevRedstonePower = signal;
        this.redstonePower = signal;

        this.updateErector();
    }

    private int redstoneSignal() {
        int signal = 0;
        if (this.level.hasNeighborSignal(this.worldPosition)) signal++;
        for (int i = 0; i < PadPartBlock.count(true); i++) {
            BlockPos part = this.worldPosition.offset(PadPartBlock.offsetX(true, i), 0, PadPartBlock.offsetZ(true, i));
            if (this.level.hasNeighborSignal(part)) signal++;
        }
        return signal;
    }

    /** {@code TileEntityLaunchPadLarge.updateEntity}: the original erector/lift machine. */
    private void updateErector() {
        float erectorSpeed = 1.5F;
        float liftSpeed = 0.025F;

        if (this.isMissileValid()) {
            MissileItem item = (MissileItem) this.items.get(SLOT_MISSILE).getItem();
            this.formFactor = item.profile.formFactor().ordinal();
            if (item.profile.formFactor() == MissileItem.MissileFormFactor.ATLAS
                    || item.profile.formFactor() == MissileItem.MissileFormFactor.HUGE) {
                erectorSpeed /= 2F;
                liftSpeed /= 2F;
            }
            if (this.erector == ERECTOR_START && this.lift == LIFT_START) this.readyToLoad = true;
        } else {
            this.readyToLoad = false;
            this.erected = false;
            this.delay = PHASE_DELAY;
        }

        if (this.power >= LAUNCH_POWER) {
            if (this.delay > 0) {
                this.delay--;
                if (this.delay < 10 && this.scheduleErect) {
                    this.erected = true;
                    this.scheduleErect = false;
                }
                // if there is no missile or the erector has not returned to loading position, retract
                if (this.items.get(SLOT_MISSILE).isEmpty() || !this.readyToLoad) {
                    if (this.erector < ERECTOR_START) {
                        this.erector = Math.min(this.erector + erectorSpeed, ERECTOR_START);
                        if (this.erector == ERECTOR_START) this.delay = PHASE_DELAY;
                    } else if (this.lift < LIFT_START) {
                        this.lift = Math.min(this.lift + liftSpeed, LIFT_START);
                        /* Original condition kept verbatim: it compares the erector, not the lift. */
                        if (this.erector == LIFT_START) {
                            this.readyToLoad = true;
                            this.delay = PHASE_DELAY;
                        }
                    }
                }
            } else {
                // only extend if the erector is not up yet and the missile can be loaded
                if (!this.erected && this.readyToLoad) {
                    this.state = LaunchPadEntity.STATE_LOADING;
                    if (this.erector != 0F) {
                        this.erector = Math.max(this.erector - erectorSpeed, 0F);
                        if (this.erector == 0F) this.delay = PHASE_DELAY;
                    } else if (this.lift > 0F) {
                        this.lift = Math.max(this.lift - liftSpeed, 0F);
                        if (this.lift == 0F) {
                            this.scheduleErect = true;
                            this.delay = PHASE_DELAY;
                        }
                    }
                } else {
                    if (this.erector < ERECTOR_START) {
                        this.erector = Math.min(this.erector + erectorSpeed, ERECTOR_START);
                        if (this.erector == ERECTOR_START) this.delay = PHASE_DELAY;
                    } else if (this.lift < LIFT_START) {
                        this.lift = Math.min(this.lift + liftSpeed, LIFT_START);
                        if (this.erector == LIFT_START) {
                            this.readyToLoad = true;
                            this.delay = PHASE_DELAY;
                        }
                    }
                }
            }
        }

        if (!this.hasFuel() || !this.isMissileValid()) this.state = LaunchPadEntity.STATE_MISSING;
        if (this.erected && this.canLaunch()) this.state = LaunchPadEntity.STATE_READY;
    }

    /** Original {@code setFuel(ItemMissile)}, identical to the normal pad. */
    public void setFuelFromMissile() {
        if (!this.isMissileValid()) return;
        MissileItem item = (MissileItem) this.items.get(SLOT_MISSILE).getItem();
        switch (item.profile.fuel()) {
            case ETHANOL_PEROXIDE, KEROSENE_PEROXIDE -> {
                this.tanks[0].setTankType(HbmFluids.KEROSENE);
                this.tanks[1].setTankType(HbmFluids.PEROXIDE);
            }
            case KEROSENE_LOXY, JETFUEL_LOXY -> {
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

    public boolean hasFuel() {
        if (this.power < LAUNCH_POWER) return false;
        if (this.isMissileValid()) {
            MissileItem item = (MissileItem) this.items.get(SLOT_MISSILE).getItem();
            int cap = item.profile.fuelCap();
            return this.tanks[0].getFill() >= cap && this.tanks[1].getFill() >= cap;
        }
        return false;
    }

    /** Original {@code isReadyForLaunch()} of the large pad. */
    public boolean isReadyForLaunch() { return this.erected && this.readyToLoad; }

    /** Original {@code canLaunch}. */
    public boolean canLaunch() { return this.isMissileValid() && this.hasFuel() && this.isReadyForLaunch(); }

    public MissileEntity instantiateMissile(int targetX, int targetZ) {
        if (!this.isMissileValid()) return null;
        MissileItem item = (MissileItem) this.items.get(SLOT_MISSILE).getItem();
        return new MissileEntity(this.level, this.worldPosition.getX() + 0.5D,
                this.worldPosition.getY() + 2D, this.worldPosition.getZ() + 0.5D,
                targetX, targetZ, item.profile);
    }

    public void finalizeLaunch(MissileEntity missile) {
        this.level.addFreshEntity(missile);
        this.consumeLaunchCost();
    }

    /** Original {@code launchFromDesignator}: designator in slot 1, else the stored target. */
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

    public AbmMissileEntity instantiateAbm() {
        if (!this.isMissileValid()) return null;
        AbmMissileEntity abm = new AbmMissileEntity(com.hbm.port.entity.fx.FxEntityRegistration.ABM.get(), this.level);
        abm.setPos(this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 2D,
                this.worldPosition.getZ() + 0.5D);
        abm.setDeltaMovement(0D, AbmMissileEntity.BASE_SPEED, 0D);
        return abm;
    }

    public void finalizeAbmLaunch(AbmMissileEntity missile) {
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
        this.erected = false;
        this.setChanged();
    }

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

    public int getGaugeState(int tank) {
        if (!this.isMissileValid()) return 0;
        MissileItem item = (MissileItem) this.items.get(SLOT_MISSILE).getItem();
        if (item.profile.fuel() == MissileItem.MissileFuel.SOLID) return 0;
        return this.tanks[tank].getFill() >= item.profile.fuelCap() ? 1 : -1;
    }

    public HbmFluidTank fuelTank() { return this.tanks[0]; }
    public HbmFluidTank oxidizerTank() { return this.tanks[1]; }
    public int delay() { return this.delay; }
    public int state() { return this.state; }
    public float lift() { return this.lift; }
    public float erector() { return this.erector; }
    public int redstonePower() { return this.redstonePower; }

    public void setDelay(int delay) { this.delay = delay; this.setChanged(); }
    public void setPower(long power) { this.power = power; }

    @Override public long getPower() { return this.power; }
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

    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        return switch (slot) {
            case SLOT_MISSILE -> this.isMissileValid(stack);
            case SLOT_DESIGNATOR -> stack.getItem() instanceof Designator;
            case SLOT_BATTERY -> BatterySlots.isBatteryItem(stack);
            case SLOT_FUEL_IN, SLOT_OXIDIZER_IN -> FluidContainerRegistry.getAmount(stack) > 0;
            default -> false;
        };
    }

    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_MISSILE}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return this.canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    @Override public BlockPos padPos() { return this.worldPosition; }
    @Override public int targetX() { return this.targetX; }
    @Override public int targetZ() { return this.targetZ; }
    @Override public void setTarget(int x, int z) { this.targetX = x; this.targetZ = z; this.setChanged(); }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.power = tag.getLong("power");
        this.tanks[0].readFromNBT(tag, "t0");
        this.tanks[1].readFromNBT(tag, "t1");
        this.delay = tag.contains("delay") ? tag.getInt("delay") : PHASE_DELAY;
        this.erected = tag.getBoolean("erected");
        this.readyToLoad = tag.getBoolean("readyToLoad");
        this.lift = tag.contains("lift") ? tag.getFloat("lift") : LIFT_START;
        this.erector = tag.contains("erector") ? tag.getFloat("erector") : ERECTOR_START;
        this.formFactor = tag.getInt("formFactor");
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
        tag.putBoolean("erected", this.erected);
        tag.putBoolean("readyToLoad", this.readyToLoad);
        tag.putFloat("lift", this.lift);
        tag.putFloat("erector", this.erector);
        tag.putInt("formFactor", this.formFactor);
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

    public List<HbmFluidTank> tanks() { return List.of(this.tanks[0], this.tanks[1]); }
}
