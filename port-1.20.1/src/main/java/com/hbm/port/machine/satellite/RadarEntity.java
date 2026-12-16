package com.hbm.port.machine.satellite;

import com.hbm.port.api.energy.BatterySlots;
import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.turret.RadarCommandReceiver;
import com.hbm.port.machine.turret.TurretRadarCommandEntity;
import com.hbm.port.missile.MissileEntity;
import com.hbm.port.missile.MissileProfile;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.network.NetworkHooks;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineRadarNT}.
 *
 * <p>Values are the original ones: a 100,000 HE buffer, 500 HE per scan, a 1,000 block range,
 * a 30 block altitude buffer above the radar, the 55 block minimum altitude, a 10 chunk load cap,
 * the 80 tick ping period and the 40,000 byte / 200 x 200 height map clamped to 50..128. The ten
 * slots keep the original layout: eight linker slots 0..7, the radar screen linker in slot 8 and
 * the battery in slot 9. The six scan/mode flags, the target list, the two redstone modes and the
 * NBT keys {@code power}, {@code scanMissiles}, {@code scanShells}, {@code scanPlayers},
 * {@code smartMode}, {@code redMode}, {@code showMap} and {@code map} are unchanged.</p>
 *
 * <p>The scan uses the same two gates as the original: the radar must be at or above altitude 55,
 * and a scan tick costs 500 HE (below that the buffer is reset to 0). An entity is listed when its
 * dimension matches, its X and Z are within the range around the block centre and it is more than
 * 30 blocks above the radar. Missiles contribute their tier as blip level and, in smart mode, only
 * descending missiles drive the redstone output; players are blip level 11; any other
 * {@link RadarDetectable} is taken as is.</p>
 *
 * <p>Not ported, documented in {@code merge/satellite/NOTES.md}: the digamma jammer check (no
 * digamma value in the port), the sonar ping sound, the rotating dish (client field still ticks),
 * the OpenComputers component, the RTTY and ray-scan event reports (the satellite detector's MEDIUM
 * burst report is ported) and the launch-from-map hotkeys. The turret command path (linkers in
 * slots 0..7, {@code getNearestEntry} and {@code commandLinkedTurrets}) is ported by turrets2.
 * The map is still scanned and saved, and the GUI still shows it.</p>
 */
public class RadarEntity extends BlockEntity implements IEnergyReceiver, WorldlyContainer, MenuProvider {
    public static final int SLOT_COUNT = 10;
    public static final int LINKER_SLOTS = 8;
    public static final int SLOT_LINKER = 8;
    public static final int SLOT_BATTERY = 9;

    /** {@code TileEntityMachineRadarNT.maxPower}. */
    public static final long MAX_POWER = 100_000L;
    /** {@code consumption}. */
    public static final int CONSUMPTION = 500;
    /** {@code radarRange}. */
    public static final int RADAR_RANGE = 1_000;
    /** {@code radarBuffer}. */
    public static final int RADAR_BUFFER = 30;
    /** {@code radarAltitude}. */
    public static final int RADAR_ALTITUDE = 55;
    /** {@code chunkLoadCap}. */
    public static final int CHUNK_LOAD_CAP = 10;
    /** {@code generateChunks}. */
    public static final boolean GENERATE_CHUNKS = false;
    /** {@code maxTimer}, the original sonar ping period. */
    public static final int MAX_TIMER = 80;
    /** {@code map.length}. */
    public static final int MAP_SIZE = 40_000;
    /** One map side, {@code map.length / 200}. */
    public static final int MAP_DIM = 200;

    public static final int DATA_POWER_LOW = 0;
    public static final int DATA_POWER_HIGH = 1;
    public static final int DATA_SCAN_MISSILES = 2;
    public static final int DATA_SCAN_SHELLS = 3;
    public static final int DATA_SCAN_PLAYERS = 4;
    public static final int DATA_SMART = 5;
    public static final int DATA_RED = 6;
    public static final int DATA_SHOW_MAP = 7;
    public static final int DATA_JAMMED = 8;
    public static final int DATA_RANGE = 9;
    public static final int DATA_ENTRIES = 10;
    public static final int DATA_ALTITUDE = 11;
    public static final int DATA_COUNT = 12;

    public boolean scanMissiles = true;
    public boolean scanShells = true;
    public boolean scanPlayers = true;
    public boolean smartMode = true;
    public boolean redMode = true;
    public boolean showMap = false;
    public boolean jammed = false;

    public float prevRotation;
    public float rotation;
    public long power;

    protected int pingTimer = 0;
    protected int lastPower;

    public byte[] map = new byte[MAP_SIZE];
    public boolean clearFlag = false;
    public final List<RadarEntry> entries = new ArrayList<>();

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOT_COUNT, ItemStack.EMPTY);
    private boolean loaded = true;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int index) {
            return switch (index) {
                case DATA_POWER_LOW -> ShortSync.low((int) Math.min(power, Integer.MAX_VALUE));
                case DATA_POWER_HIGH -> ShortSync.high((int) Math.min(power, Integer.MAX_VALUE));
                case DATA_SCAN_MISSILES -> scanMissiles ? 1 : 0;
                case DATA_SCAN_SHELLS -> scanShells ? 1 : 0;
                case DATA_SCAN_PLAYERS -> scanPlayers ? 1 : 0;
                case DATA_SMART -> smartMode ? 1 : 0;
                case DATA_RED -> redMode ? 1 : 0;
                case DATA_SHOW_MAP -> showMap ? 1 : 0;
                case DATA_JAMMED -> jammed ? 1 : 0;
                case DATA_RANGE -> getRange();
                case DATA_ENTRIES -> entries.size();
                case DATA_ALTITUDE -> RADAR_ALTITUDE;
                default -> 0;
            };
        }
        @Override public void set(int index, int value) { }
        @Override public int getCount() { return DATA_COUNT; }
    };

    public RadarEntity(BlockPos pos, BlockState state) {
        this(SatelliteRegistration.RADAR_ENTITY.get(), pos, state);
    }

    protected RadarEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RadarEntity radar) {
        radar.tick();
    }

    /** {@code TileEntityMachineRadarNT.updateEntity}. */
    public void tick() {
        if (this.level == null) return;
        if (this.map == null || this.map.length != MAP_SIZE) this.map = new byte[MAP_SIZE];

        if (this.level.isClientSide) {
            this.prevRotation = this.rotation;
            if (this.power > 0) this.rotation += 5F;
            if (this.rotation >= 360F) {
                this.rotation -= 360F;
                this.prevRotation -= 360F;
            }
            return;
        }

        this.loaded = true;
        // Library.chargeTEFromItems(slots, 9, power, maxPower), then (slots, 0, power, maxPower), in that order.
        this.power = BatterySlots.chargeTEFromItems(this.items, SLOT_BATTERY, this.power, this.getMaxPower());
        this.power = BatterySlots.chargeTEFromItems(this.items, 0, this.power, this.getMaxPower());
        this.jammed = false;
        if (this.level.getGameTime() % 20L == 0L) {
            SatelliteDetector.reportEvent(this.level, SatelliteDetector.DURATION_MEDIUM,
                    SatelliteDetector.BurstIntensity.MEDIUM, this.worldPosition.getX(), this.worldPosition.getZ());
        }
        this.scanTargets();

        if (this.lastPower != this.getRedPower()) {
            this.setChanged();
            this.level.updateNeighborsAt(this.worldPosition, this.getBlockState().getBlock());
        }
        this.lastPower = this.getRedPower();

        /* The original played hbm:block.sonarPing here; the port has no sound for it. */
        if (this.power > 0 && ++this.pingTimer >= MAX_TIMER) this.pingTimer = 0;

        if (this.showMap) this.sampleMap();
        this.pushToLinkedScreen();
        this.commandLinkedTurrets();

        if (this.clearFlag) {
            this.map = new byte[MAP_SIZE];
            this.clearFlag = false;
            this.setChanged();
        }

        this.sendStateToViewers();
    }

    /** {@code allocateTargets()}, with the two original power/altitude gates. */
    public void scanTargets() {
        this.entries.clear();
        if (this.level == null) return;
        if (this.worldPosition.getY() < RADAR_ALTITUDE) return;
        if (this.power < CONSUMPTION) {
            this.power = 0;
            return;
        }
        this.power -= CONSUMPTION;

        int range = this.getRange();
        if (this.level instanceof ServerLevel server) refreshTargets(server);

        double centreX = this.worldPosition.getX() + 0.5D;
        double centreZ = this.worldPosition.getZ() + 0.5D;
        for (Entity entity : TARGETS) {
            if (entity.level() != this.level || entity.isRemoved()) continue;
            if (Math.abs(entity.getX() - centreX) > range) continue;
            if (Math.abs(entity.getZ() - centreZ) > range) continue;
            if (entity.getY() - this.worldPosition.getY() <= RADAR_BUFFER) continue;

            RadarEntry entry = this.toEntry(entity);
            if (entry != null) this.entries.add(entry);
        }
    }

    /** One original converter step: missiles, players, then any {@link RadarDetectable}. */
    @Nullable
    protected RadarEntry toEntry(Entity entity) {
        int x = Mth.floor(entity.getX());
        int y = Mth.floor(entity.getY());
        int z = Mth.floor(entity.getZ());
        int dim = entity.level().dimension().location().hashCode();

        if (entity instanceof MissileEntity missile) {
            if (!this.scanMissiles) return null;
            MissileProfile profile = missile.getProfile();
            int tier = profile.tier().ordinal();
            boolean redstone = !(this.smartMode && missile.getDeltaMovement().y >= 0D);
            return new RadarEntry("radar.target.tier" + tier, tier, x, y, z, dim, entity.getId(), redstone);
        }
        if (entity instanceof Player player) {
            if (!this.scanPlayers) return null;
            return new RadarEntry(player.getDisplayName().getString(), RadarEntry.PLAYER, x, y, z, dim, entity.getId(), true);
        }
        if (entity instanceof RadarDetectable detectable) {
            boolean scan = detectable.radarScan() == RadarDetectable.Scan.SHELL ? this.scanShells : this.scanMissiles;
            if (!scan) return null;
            return new RadarEntry(detectable.radarName(), detectable.radarBlipLevel(), x, y, z, dim, entity.getId(),
                    detectable.radarRedstone(this.smartMode));
        }
        return null;
    }

    /**
     * {@code getRedPower()}: proximity mode maps the horizontal distance onto 15..0 with
     * {@code range * sqrt(2)} as the full scale; tier mode returns {@code blipLevel + 1}.
     */
    public int getRedPower() {
        if (this.entries.isEmpty()) return 0;

        int result = 0;
        if (this.redMode) {
            double maxRange = this.getRange() * Math.sqrt(2D);
            for (RadarEntry entry : this.entries) {
                if (!entry.redstone) continue;
                double dist = Math.sqrt(Math.pow(entry.posX - this.worldPosition.getX(), 2)
                        + Math.pow(entry.posZ - this.worldPosition.getZ(), 2));
                int strength = 15 - (int) Math.floor(dist / maxRange * 15D);
                if (strength > result) result = strength;
            }
        } else {
            for (RadarEntry entry : this.entries) {
                if (!entry.redstone) continue;
                if (entry.blipLevel + 1 > result) result = entry.blipLevel + 1;
            }
        }
        return result;
    }

    /** {@code map[index] = clamp( height, 50, 128 )} for the hundred cells of the current tick. */
    protected void sampleMap() {
        if (!(this.level instanceof ServerLevel)) return;
        int range = this.getRange();
        int chunkLoads = 0;
        long time = this.level.getGameTime();

        for (int i = 0; i < 100; i++) {
            int index = (int) (time % 400L) * 100 + i;
            int iX = (index % MAP_DIM) * range * 2 / MAP_DIM;
            int iZ = index / MAP_DIM * range * 2 / MAP_DIM;
            int x = this.worldPosition.getX() - range + iX;
            int z = this.worldPosition.getZ() - range + iZ;
            int chunkX = x >> 4;
            int chunkZ = z >> 4;

            if (this.level.hasChunk(chunkX, chunkZ)) {
                this.map[index] = (byte) Mth.clamp(this.level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), 50, 128);
            } else if (this.map[index] == 0 && chunkLoads < CHUNK_LOAD_CAP) {
                /* generateChunks = false: the original used WorldUtil.provideChunk, which still loads. */
                this.level.getChunk(chunkX, chunkZ);
                this.map[index] = (byte) Mth.clamp(this.level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), 50, 128);
                if (this.level.hasChunk(chunkX, chunkZ)) chunkLoads++;
            }
        }
    }

    /** {@code slots[8] == radar_linker} -> copy the target list into the linked radar screen. */
    public void pushToLinkedScreen() {
        if (this.level == null) return;
        ItemStack link = this.items.get(SLOT_LINKER);
        BlockPos pos = RadarLinkerItem.getPosition(link);
        if (pos == null || !this.level.hasChunkAt(pos)) return;
        if (this.level.getBlockEntity(pos) instanceof RadarScreenEntity screen) {
            screen.accept(this.entries, this.worldPosition, this.getRange());
        }
    }

    /** {@code TileEntityMachineRadarNT.getNearestEntry}. */
    @Nullable
    public RadarEntry getNearestEntry() {
        if (this.entries.isEmpty()) return null;
        RadarEntry nearestEntry = null;
        double nearestDist = this.getRange() * (double) this.getRange();
        for (RadarEntry entry : this.entries) {
            double dist = Math.sqrt(Math.pow(entry.posX - this.worldPosition.getX(), 2D)
                    + Math.pow(entry.posY - this.worldPosition.getY(), 2D)
                    + Math.pow(entry.posZ - this.worldPosition.getZ(), 2D));
            if (dist <= nearestDist) {
                Entity entity = this.level instanceof ServerLevel server
                        ? server.getEntity(entry.entityID) : null;
                if (entity == null || !entity.isAlive()) continue;
                nearestDist = dist;
                nearestEntry = entry;
            }
        }
        return nearestEntry;
    }

    /**
     * Original radar-to-turret command path: {{@code slots[0..7] == radar_linker}} pointing at a
     * {@code TileEntityTurretRadarCommandBase} receive the nearest radar entry's entity through
     * {@code sendCommandEntity}.
     */
    public void commandLinkedTurrets() {
        if (!(this.level instanceof ServerLevel server)) return;
        RadarEntry nearestEntry = this.getNearestEntry();
        if (nearestEntry == null) return;
        for (int i = 0; i < LINKER_SLOTS; i++) {
            ItemStack slot = this.items.get(i);
            if (!(slot.getItem() instanceof RadarLinkerItem)) continue;
            BlockPos pos = RadarLinkerItem.getPosition(slot);
            if (pos == null || !this.level.hasChunkAt(pos)) continue;
            if (this.level.getBlockEntity(pos) instanceof TurretRadarCommandEntity turret) {
                Entity entity = server.getEntity(nearestEntry.entityID);
                if (entity != null && entity.isAlive()) turret.sendCommandEntity(entity);
            }
        }
    }

    /** Number of ticks between two target-list packets; the original sent every 50 ticks. */
    protected int entryInterval() { return 10; }

    /** Sends the map slice and the target list to players that have the map view open. */
    protected void sendStateToViewers() {
        if (!(this.level instanceof ServerLevel server)) return;
        long time = this.level.getGameTime();
        boolean mapTick = this.showMap && time % 5L == 0L;
        boolean entryTick = time % this.entryInterval() == 0L;
        if (!mapTick && !entryTick) return;

        int index = (int) (time % 400L);
        for (ServerPlayer player : server.getPlayers(candidate -> candidate.containerMenu instanceof RadarViewMenu menu
                && menu.matches(this.worldPosition))) {
            if (mapTick) SatelliteNetwork.sendMapSlice(player, this.worldPosition, index, this.map, index * 100);
            if (entryTick) SatelliteNetwork.sendEntries(player, this.worldPosition, this.entries);
        }
    }

    /** Called by the request message when the map view opens. */
    public void sendFullState(ServerPlayer player) {
        SatelliteNetwork.sendFullMap(player, this.worldPosition, this.map);
        SatelliteNetwork.sendEntries(player, this.worldPosition, this.entries);
    }

    public int getRange() { return RADAR_RANGE; }

    public ContainerData data() { return this.data; }

    /** {@code receiveControl} / the map GUI buttons: 0..6 toggle/clear, 7 switches the view. */
    public boolean handleButton(int id) {
        switch (id) {
            case 0 -> this.scanMissiles = !this.scanMissiles;
            case 1 -> this.scanShells = !this.scanShells;
            case 2 -> this.scanPlayers = !this.scanPlayers;
            case 3 -> this.smartMode = !this.smartMode;
            case 4 -> this.redMode = !this.redMode;
            case 5 -> this.showMap = !this.showMap;
            case 6 -> {
                this.clearFlag = true;
                return true;
            }
            default -> {
                return false;
            }
        }
        this.setChanged();
        return true;
    }

    /** Switches a player from the slot view to the map view. */
    public void openView(ServerPlayer player) {
        NetworkHooks.openScreen(player, new MenuProvider() {
            @Override public Component getDisplayName() { return Component.translatable("container.hbm.radar"); }
            @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player owner) {
                return new RadarViewMenu(id, inventory, RadarEntity.this, RadarEntity.this.data);
            }
        }, this.worldPosition);
    }

    /** Switches a player from the map view back to the slot view. */
    public void openSlots(ServerPlayer player) {
        NetworkHooks.openScreen(player, this, this.worldPosition);
    }

    @Override public Component getDisplayName() { return Component.translatable("container.hbm.radar"); }

    @Override public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RadarMenu(id, inventory, this, this.data);
    }

    /// ENERGY ///

    @Override public long getPower() { return this.power; }
    @Override public void setPower(long power) { this.power = power; }
    @Override public long getMaxPower() { return MAX_POWER; }
    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    /// INVENTORY ///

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

    @Override public boolean stillValid(Player player) {
        if (this.level == null || player.level() != this.level) return false;
        if (this.level.getBlockEntity(this.worldPosition) != this) return false;
        if (player.distanceToSqr(this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 0.5D,
                this.worldPosition.getZ() + 0.5D) <= 64D) return true;

        BlockPos pos = RadarLinkerItem.getPosition(this.items.get(SLOT_LINKER));
        return pos != null && player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 64D
                && this.level.hasChunkAt(pos) && this.level.getBlockEntity(pos) instanceof RadarScreenEntity;
    }

    @Override public void clearContent() { this.items.clear(); this.setChanged(); }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot >= 0 && slot < LINKER_SLOTS) {
            return stack.getItem() instanceof RadarLinkerItem
                    || slot == 0 && BatterySlots.isBatteryItem(stack);
        }
        if (slot == SLOT_LINKER) return stack.getItem() instanceof RadarLinkerItem;
        if (slot == SLOT_BATTERY) return BatterySlots.isBatteryItem(stack);
        return false;
    }

    @Override public int[] getSlotsForFace(Direction side) { return new int[]{SLOT_LINKER, SLOT_BATTERY}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return this.canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return true; }

    /// NBT ///

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        ContainerHelper.loadAllItems(tag, this.items);
        this.power = tag.getLong("power");
        this.scanMissiles = tag.getBoolean("scanMissiles");
        this.scanShells = tag.getBoolean("scanShells");
        this.scanPlayers = tag.getBoolean("scanPlayers");
        this.smartMode = tag.getBoolean("smartMode");
        this.redMode = tag.getBoolean("redMode");
        this.showMap = tag.getBoolean("showMap");
        if (tag.contains("map")) {
            byte[] stored = tag.getByteArray("map");
            if (stored.length == MAP_SIZE) this.map = stored;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, this.items);
        tag.putLong("power", this.power);
        tag.putBoolean("scanMissiles", this.scanMissiles);
        tag.putBoolean("scanShells", this.scanShells);
        tag.putBoolean("scanPlayers", this.scanPlayers);
        tag.putBoolean("smartMode", this.smartMode);
        tag.putBoolean("redMode", this.redMode);
        tag.putBoolean("showMap", this.showMap);
        tag.putByteArray("map", this.map);
    }

    @Override public void onChunkUnloaded() { this.loaded = false; super.onChunkUnloaded(); }
    @Override public void setRemoved() { this.loaded = false; super.setRemoved(); }
    @Override public void reviveCaps() { super.reviveCaps(); this.loaded = true; }

    /// TARGET CACHE ///

    /** Entities the original {@code updateSystem} would have collected, refreshed once per tick. */
    protected static final List<Entity> TARGETS = new ArrayList<>();
    private static long targetsTick = Long.MIN_VALUE;

    /** Rebuilds the detectable entity list of all levels at most once per game tick. */
    public static void refreshTargets(ServerLevel server) {
        long now = server.getGameTime();
        if (now == targetsTick) return;
        targetsTick = now;
        TARGETS.clear();
        for (ServerLevel level : server.getServer().getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof MissileEntity || entity instanceof Player || entity instanceof RadarDetectable) {
                    TARGETS.add(entity);
                }
            }
        }
    }

    /** Game-test hook: forces the next scan to rebuild the list. */
    public static void resetTargetCache() { targetsTick = Long.MIN_VALUE; }

    public static int cachedTargetCount() { return TARGETS.size(); }

    /** The bounding box the original scan covers, exposed for tests and documentation. */
    public AABB scanVolume() {
        int range = this.getRange();
        return new AABB(this.worldPosition.getX() + 0.5D - range, this.worldPosition.getY() + RADAR_BUFFER,
                this.worldPosition.getZ() + 0.5D - range, this.worldPosition.getX() + 0.5D + range,
                this.level == null ? 320 : this.level.getMaxBuildHeight(),
                this.worldPosition.getZ() + 0.5D + range);
    }
}
