package com.hbm.port.block.legacy3;

import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.api.rtty.ComputerPeripheral;
import com.hbm.port.api.rtty.ROR;
import com.hbm.port.api.rtty.RTTYSystem;
import com.hbm.port.block.signals.RadioEndpoint;
import com.hbm.port.machine.battery.BatteryEntity;
import com.hbm.port.machine.satellite.SatelliteBase;
import com.hbm.port.machine.satellite.SatelliteDetector;
import com.hbm.port.machine.satellite.SatelliteDetector.BurstIntensity;
import com.hbm.port.machine.satellite.SatelliteSavedData;
import com.hbm.port.sound.HbmSounds;
import com.hbm.port.item.battery.ItemBatteryCreative;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;

/**
 * Port of {@code TileEntityMachineTrackingRadar}: 100,000,000 HE buffer, 1,000,000 HE/tick
 * consumption, mode -1/0/1/2 toggle, progress discovery speed, secondary/tertiary triangulation
 * timers, data stream, known satellite list, the original NBT keys and the RoR command surface.
 */
public class TrackingRadarEntity extends BlockEntity implements IEnergyReceiver, WorldlyContainer, MenuProvider,
        RadioEndpoint.Provider, RadioEndpoint.Interactive {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 5, worldPosition.getY(), worldPosition.getZ() - 5,
                worldPosition.getX() + 6, worldPosition.getY() + 16, worldPosition.getZ() + 6);
    }

    public static final float SPEED = 0.25F;
    public static final float ACTIVE_ROT = -15F;
    public static final float ACTIVE_LIFT = -45F;
    public static final float INACTIVE_ROT = 0F;
    public static final float INACTIVE_LIFT = -85F;
    /** {@code maxPower}. */
    public static final long MAX_POWER = 100_000_000L;
    /** {@code CONSUMPTION}. */
    public static final long CONSUMPTION = 1_000_000L;

    public float rot = INACTIVE_ROT;
    public float prevRot = INACTIVE_ROT;
    public float lift = INACTIVE_LIFT;
    public float prevLift = INACTIVE_LIFT;
    public boolean wasActive;
    public long power;
    public double progress;
    public int mode = -1;
    public int dataStream;
    public int lastSecondaryTimer;
    public int lastTertiaryTimer;
    @Nullable public BlockPos lastSecondary;
    @Nullable public BlockPos lastTertiary;
    /** Integer array of four, [SAT FREQ/TYPE] - X - Y - Z. */
    public final List<int[]> knownSats = new ArrayList<>();

    private final NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
    private boolean loaded = true;
    private final LazyOptional<net.minecraftforge.energy.IEnergyStorage> energyCap;

    public TrackingRadarEntity(BlockPos pos, BlockState state) {
        super(Legacy3Registration.RADAR_ENTITY.get(), pos, state);
        this.energyCap = LazyOptional.of(() -> new Legacy3EnergyStorage(this, true, false));
    }

    public static void tick(Level level, BlockPos pos, BlockState state, TrackingRadarEntity radar) {
        radar.tick();
    }

    public void tick() {
        if (this.level == null) return;
        if (this.level.isClientSide) {
            this.prevRot = this.rot;
            this.prevLift = this.lift;
            float targetR = this.wasActive ? ACTIVE_ROT : INACTIVE_ROT;
            float targetL = this.wasActive ? ACTIVE_LIFT : INACTIVE_LIFT;
            if (Math.abs(this.rot - targetR) <= SPEED) this.rot = targetR;
            else if (this.rot < targetR) this.rot += SPEED;
            else if (this.rot > targetR) this.rot -= SPEED;
            if (Math.abs(this.lift - targetL) <= SPEED) this.lift = targetL;
            else if (this.lift < targetL) this.lift += SPEED;
            else if (this.lift > targetL) this.lift -= SPEED;
            return;
        }
        this.loaded = true;
        this.power = BatteryEntity.chargeTEFromItems(this.items, 0, this.power, MAX_POWER);

        if (this.mode < 0) {
            this.wasActive = false;
        } else {
            if (this.power < CONSUMPTION || Legacy3Height.terrainHeight(this.level,
                    this.worldPosition.getX(), this.worldPosition.getZ()) > this.worldPosition.getY()) {
                this.wasActive = false;
            } else {
                this.wasActive = true;
                this.power -= CONSUMPTION;
                if (this.level.getGameTime() % 20L == 0L) {
                    SatelliteDetector.reportEvent(this.level, 60, BurstIntensity.MEDIUM,
                            this.worldPosition.getX(), this.worldPosition.getZ());
                }
            }
            if (this.mode == 0) {
                double speed = this.getProcessingSpeed();
                if (speed > 0D) {
                    this.progress += speed;
                    if (this.progress >= 1D) {
                        this.progress -= 1D;
                        this.discoverNewSat();
                        this.setChanged();
                    }
                }
            } else if (this.level.getGameTime() % 20L == 0L) {
                this.dataStream = this.level.random.nextInt();
            }
        }

        if (this.lastSecondaryTimer > 0) this.lastSecondaryTimer--;
        if (this.lastTertiaryTimer > 0) this.lastTertiaryTimer--;
        if (this.wasActive && (this.level.getGameTime() + this.worldPosition.getX() + this.worldPosition.getZ()) % 60L == 0L) {
            HbmSounds.play(this.level, this.worldPosition.getX(), this.worldPosition.getY(), this.worldPosition.getZ(),
                    "block.sonarPing", 2.0F, 1.25F);
        }
        if (this.level.getGameTime() % 10L == 0L) Legacy3Network.broadcastRadarSync(this);
    }

    /** {@code getProcessingSpeed}. */
    public double getProcessingSpeed() {
        if (!this.wasActive) return 0D;
        if (this.lastSecondaryTimer <= 0 || this.lastTertiaryTimer <= 0) return 0D;
        if (this.lastSecondary == null || this.lastTertiary == null) return 0D;
        double dxS = this.worldPosition.getX() - this.lastSecondary.getX();
        double dzS = this.worldPosition.getZ() - this.lastSecondary.getZ();
        double dxT = this.worldPosition.getX() - this.lastTertiary.getX();
        double dzT = this.worldPosition.getZ() - this.lastTertiary.getZ();
        double dxST = this.lastSecondary.getX() - this.lastTertiary.getX();
        double dzST = this.lastSecondary.getZ() - this.lastTertiary.getZ();
        double p2s = Math.sqrt(dxS * dxS + dzS * dzS);
        double p2t = Math.sqrt(dxT * dxT + dzT * dzT);
        double s2t = Math.sqrt(dxST * dxST + dzST * dzST);
        double min = Math.min(p2s, Math.min(p2t, s2t));
        double maxSpeed = 1D / 300D;
        return Math.min(min * maxSpeed / 1_000D, maxSpeed);
    }

    /** {@code discoverNewSat}. */
    public void discoverNewSat() {
        if (this.level == null) return;
        SatelliteSavedData data = SatelliteSavedData.get(this.level);
        List<Map.Entry<Integer, SatelliteBase>> sats = new ArrayList<>(data.sats.entrySet());
        if (sats.isEmpty()) return;
        Map.Entry<Integer, SatelliteBase> randEntry = sats.get(this.level.random.nextInt(sats.size()));
        SatelliteBase sat = randEntry.getValue();
        if (!sat.isTrackable()) return;
        for (int[] known : this.knownSats) {
            if (known[0] == randEntry.getKey()) return;
        }
        this.knownSats.add(new int[]{randEntry.getKey(), sat.posX, sat.posY, sat.posZ});
    }

    /** {@code receiveControl}: toggles the requested mode or switches mode off when already selected. */
    public void control(int requested) {
        int clamped = Mth.clamp(requested, 0, 2);
        this.mode = this.mode == clamped ? -1 : clamped;
        this.setChanged();
    }

    /** {@code IControlReceiver.receiveControl}: reads the {@code b} byte from the GUI data tag. */
    public void receiveControl(Player player, CompoundTag data) {
        if (data != null && data.contains("b")) this.control(data.getByte("b"));
    }

    /** Client-side application of the server radar state packet. */
    public void applySync(long power, int mode, int secondaryTimer, int tertiaryTimer, float progress,
            boolean wasActive, List<int[]> known) {
        this.power = power;
        this.mode = mode;
        this.lastSecondaryTimer = secondaryTimer;
        this.lastTertiaryTimer = tertiaryTimer;
        this.progress = progress;
        this.wasActive = wasActive;
        this.knownSats.clear();
        this.knownSats.addAll(known);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        Legacy3Nbt.loadItems(tag, this.items);
        this.power = tag.getLong("power");
        this.progress = tag.getDouble("progress");
        this.mode = tag.getInt("mode");
        this.dataStream = tag.getInt("dataStream");
        this.lastSecondaryTimer = tag.getInt("lastSecondaryTimer");
        this.lastTertiaryTimer = tag.getInt("lastTertiaryTimer");
        this.lastSecondary = readPos(tag, "lastSecondary");
        this.lastTertiary = readPos(tag, "lastTertiary");
        this.knownSats.clear();
        int satCount = tag.getInt("satCount");
        for (int i = 0; i < satCount; i++) {
            int[] sat = tag.getIntArray("s" + i);
            if (sat != null && sat.length == 4) this.knownSats.add(sat);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        Legacy3Nbt.saveItems(tag, this.items);
        tag.putLong("power", this.power);
        tag.putDouble("progress", this.progress);
        tag.putInt("mode", this.mode);
        tag.putInt("dataStream", this.dataStream);
        tag.putInt("lastSecondaryTimer", this.lastSecondaryTimer);
        tag.putInt("lastTertiaryTimer", this.lastTertiaryTimer);
        if (this.lastSecondary != null) tag.putIntArray("lastSecondary", new int[]{this.lastSecondary.getX(),
                this.lastSecondary.getY(), this.lastSecondary.getZ()});
        if (this.lastTertiary != null) tag.putIntArray("lastTertiary", new int[]{this.lastTertiary.getX(),
                this.lastTertiary.getY(), this.lastTertiary.getZ()});
        tag.putInt("satCount", this.knownSats.size());
        for (int i = 0; i < this.knownSats.size(); i++) tag.putIntArray("s" + i, this.knownSats.get(i));
    }

    @Nullable
    private static BlockPos readPos(CompoundTag tag, String key) {
        int[] array = tag.getIntArray(key);
        return array != null && array.length == 3 ? new BlockPos(array[0], array[1], array[2]) : null;
    }

    /// ENERGY ///

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }
    @Override public boolean canConnect(Direction side) { return side != null && side.getAxis().isHorizontal(); }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction side) {
        if (!this.remove && capability == ForgeCapabilities.ENERGY) return this.energyCap.cast();
        return super.getCapability(capability, side);
    }

    @Override public void invalidateCaps() {
        super.invalidateCaps();
        this.energyCap.invalidate();
    }

    /// CONTAINER (one battery slot) ///

    @Override public int getContainerSize() { return 1; }
    @Override public boolean isEmpty() { return this.items.get(0).isEmpty(); }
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

    public static boolean isBatteryItem(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        if (stack.getItem() instanceof ItemBatteryCreative) return true;
        return stack.getItem() instanceof IBatteryItem;
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return this.isBatteryItem(stack); }
    /** Original {@code TileEntityMachineBase.getAccessibleSlotsFromSide} returns an empty array. */
    @Override public int[] getSlotsForFace(Direction side) { return new int[0]; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return false; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return false; }

    /// MENU ///

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.machineTrackingRadar"); }
    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new TrackingRadarMenu(id, inventory, this);
    }

    /// ROR ///

    public String[] getFunctionInfo() { return this.functionInfo(); }

    public String[] functionInfo() {
        return new String[]{
                this.mode > 0 ? Legacy3Ror.PREFIX_VALUE + "datastream" : Legacy3Ror.PREFIX_VALUE + "detectioncount",
                Legacy3Ror.PREFIX_FUNCTION + "sec" + Legacy3Ror.NAME_SEPARATOR + "x" + Legacy3Ror.PARAM_SEPARATOR
                        + "y" + Legacy3Ror.PARAM_SEPARATOR + "z" + Legacy3Ror.PARAM_SEPARATOR + "data",
                Legacy3Ror.PREFIX_FUNCTION + "tert" + Legacy3Ror.NAME_SEPARATOR + "x" + Legacy3Ror.PARAM_SEPARATOR
                        + "y" + Legacy3Ror.PARAM_SEPARATOR + "z" + Legacy3Ror.PARAM_SEPARATOR + "data",
                Legacy3Ror.PREFIX_FUNCTION + "getdata" + Legacy3Ror.NAME_SEPARATOR + "index"
                        + Legacy3Ror.PARAM_SEPARATOR + "returnfreq",
                Legacy3Ror.PREFIX_FUNCTION + "clear",
        };
    }

    @Override
    public String provideRORValue(String name) {
        if (this.mode > 0) {
            if (name.equals(Legacy3Ror.PREFIX_VALUE + "datastream")) {
                return (this.mode == 1 ? "sec" : "tert") + Legacy3Ror.NAME_SEPARATOR + this.worldPosition.getX()
                        + Legacy3Ror.PARAM_SEPARATOR + this.worldPosition.getY() + Legacy3Ror.PARAM_SEPARATOR
                        + this.worldPosition.getZ() + Legacy3Ror.PARAM_SEPARATOR + this.dataStream;
            }
        }
        if (this.mode == 0 && name.equals(Legacy3Ror.PREFIX_VALUE + "detectioncount")) {
            return "" + this.knownSats.size();
        }
        return null;
    }

    @Override
    public void runRORFunction(String name, String[] params) {
        if (this.level == null) return;
        if (name.equals(Legacy3Ror.PREFIX_FUNCTION + "sec") && params.length == 4) {
            BlockPos pos = this.isDataValid(params, 1);
            if (pos != null) {
                this.lastSecondary = pos;
                this.lastSecondaryTimer = 20;
            }
        }
        if (name.equals(Legacy3Ror.PREFIX_FUNCTION + "tert") && params.length == 4) {
            BlockPos pos = this.isDataValid(params, 2);
            if (pos != null) {
                this.lastTertiary = pos;
                this.lastTertiaryTimer = 20;
            }
        }
        if (name.equals(Legacy3Ror.PREFIX_FUNCTION + "getdata") && params.length == 2) {
            int index = ROR.parseInt(params[0]) - 1;
            if (index < 0 || index >= this.knownSats.size()) return;
            int[] sat = this.knownSats.get(index);
            RTTYSystem.broadcast(this.level, params[1], sat[1] + "-" + sat[2] + "-" + sat[3]);
        }
        if (name.equals(Legacy3Ror.PREFIX_FUNCTION + "clear")) {
            this.knownSats.clear();
            this.setChanged();
        }
    }

    @Nullable
    protected BlockPos isDataValid(String[] params, int requiredMode) {
        int x = ROR.parseInt(params[0]);
        int y = ROR.parseInt(params[1]);
        int z = ROR.parseInt(params[2]);
        int d = ROR.parseInt(params[3]);
        if (this.level == null || !this.level.hasChunkAt(new BlockPos(x, y, z))) return null;
        BlockEntity tile = this.level.getBlockEntity(new BlockPos(x, y, z));
        if (tile instanceof TrackingRadarEntity radar) {
            if (radar.dataStream == d && radar.mode == requiredMode && radar.wasActive) return new BlockPos(x, y, z);
        }
        return null;
    }

    @Override public void onChunkUnloaded() { this.loaded = false; super.onChunkUnloaded(); }
    @Override public void setRemoved() { this.loaded = false; super.setRemoved(); }
    @Override public void reviveCaps() { super.reviveCaps(); this.loaded = true; }
}
