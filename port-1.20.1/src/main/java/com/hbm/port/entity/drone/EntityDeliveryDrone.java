package com.hbm.port.entity.drone;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.item.EntityDeliveryDrone}: the transport drone with 18 cargo
 * slots, one fluid load, the express flag (originally data watcher slot 11) and optional chunk
 * loading.
 *
 * <p>Speed is 0.375 blocks per tick, tripled for express drones. A player hit destroys the
 * drone, drops every cargo stack and the drone item of the matching variant (express adds 2 to
 * the item metadata, chunk loading adds 1, in the original {@code EnumDroneType} order). Loading
 * and unloading themselves live in the ported drone crate, exactly like the original
 * {@code TileEntityDroneCrate} drive loop. The {@code ForgeChunkManager} ticket of the original
 * is replaced by {@code ServerLevel.setChunkForced} over the chunks along the current motion
 * segment with the original 8-block padding, released when the drone is removed.</p>
 */
public class EntityDeliveryDrone extends EntityDroneBase implements Container {
    /** Original data watcher slot 11: 1 marks an express drone. */
    protected static final EntityDataAccessor<Byte> EXPRESS =
            SynchedEntityData.defineId(EntityDeliveryDrone.class, EntityDataSerializers.BYTE);

    /** Original {@code getSizeInventory()}. */
    public static final int SLOTS = 18;

    private final List<ItemStack> slots = new ArrayList<>(SLOTS);
    /** The original {@code public FluidStack fluid}, split into the port fluid type and amount. */
    public HbmFluid fluidType = HbmFluids.NONE;
    public int fluidAmount = 0;
    protected boolean chunkLoading = false;
    private final Set<ChunkPos> forcedChunks = new HashSet<>();

    public EntityDeliveryDrone(EntityType<? extends EntityDeliveryDrone> type, Level level) {
        super(type, level);
        for (int i = 0; i < SLOTS; i++) this.slots.add(ItemStack.EMPTY);
    }

    public EntityDeliveryDrone(Level level) {
        this(DroneEntityRegistration.DELIVERY.get(), level);
    }

    public boolean isExpress() {
        return this.entityData.get(EXPRESS) == 1;
    }

    public void setExpress(boolean express) {
        this.entityData.set(EXPRESS, express ? (byte) 1 : (byte) 0, true);
    }

    public boolean isChunkLoading() {
        return this.chunkLoading;
    }

    /** Original {@code setChunkLoading}: requests the ticket and sets the flag. */
    public void setChunkLoading() {
        this.chunkLoading = true;
        this.loadNeighboringChunks();
    }

    @Override
    public double getSpeed() {
        return this.isExpress() ? 0.375D * 3 : 0.375D;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.isRemoved()) return false;
        if (source.getEntity() instanceof Player && !this.level().isClientSide) {
            this.discard();
            for (ItemStack stack : this.slots) this.dropItem(stack);
            int meta = this.isExpress() ? 2 : 0;
            if (this.chunkLoading) meta += 1;
            this.dropItem(DroneEntityRegistration.droneStack(meta));
        }
        return false;
    }

    @Override
    protected void loadNeighboringChunks() {
        if (this.level().isClientSide || !this.chunkLoading || !(this.level() instanceof ServerLevel server)) return;
        Vec3 motion = this.getDeltaMovement();
        Set<ChunkPos> wanted = chunksAlongSegment(
                (int) Math.floor(this.getX()), (int) Math.floor(this.getZ()),
                (int) Math.floor(this.getX() + motion.x), (int) Math.floor(this.getZ() + motion.z), 8);
        for (ChunkPos chunk : new HashSet<>(this.forcedChunks)) {
            if (!wanted.contains(chunk)) {
                server.setChunkForced(chunk.x, chunk.z, false);
                this.forcedChunks.remove(chunk);
            }
        }
        for (ChunkPos chunk : wanted) {
            if (this.forcedChunks.add(chunk)) server.setChunkForced(chunk.x, chunk.z, true);
        }
    }

    /** Releases every forced chunk, like the original {@code clearChunkLoader}. */
    public void clearChunkLoader() {
        if (this.level() instanceof ServerLevel server) {
            for (ChunkPos chunk : this.forcedChunks) server.setChunkForced(chunk.x, chunk.z, false);
        }
        this.forcedChunks.clear();
    }

    @Override
    public void remove(RemovalReason reason) {
        this.clearChunkLoader();
        super.remove(reason);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(EXPRESS, (byte) 0);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        ListTag list = new ListTag();
        for (int i = 0; i < this.slots.size(); i++) {
            ItemStack stack = this.slots.get(i);
            if (stack.isEmpty()) continue;
            CompoundTag entry = stack.save(new CompoundTag());
            entry.putByte("Slot", (byte) i);
            list.add(entry);
        }
        tag.put("Items", list);
        if (this.fluidType != HbmFluids.NONE && this.fluidAmount > 0) {
            tag.putInt("fluidType", this.fluidType.getId());
            tag.putInt("fluidAmount", this.fluidAmount);
        }
        tag.putByte("load", this.entityData.get(EXPRESS));
        tag.putBoolean("chunkLoading", this.chunkLoading);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        for (int i = 0; i < SLOTS; i++) this.slots.set(i, ItemStack.EMPTY);
        ListTag list = tag.getList("Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            int slot = entry.getByte("Slot") & 255;
            if (slot >= 0 && slot < SLOTS) this.slots.set(slot, ItemStack.of(entry));
        }
        this.fluidType = HbmFluids.NONE;
        this.fluidAmount = 0;
        if (tag.contains("fluidType")) {
            HbmFluid type = HbmFluids.fromId(tag.getInt("fluidType"));
            int amount = tag.getInt("fluidAmount");
            if (type != HbmFluids.NONE && amount > 0) {
                this.fluidType = type;
                this.fluidAmount = amount;
            }
        }
        this.entityData.set(EXPRESS, tag.getByte("load"));
        if (tag.getBoolean("chunkLoading")) this.setChunkLoading();
        else this.chunkLoading = false;
    }

    /// Container (original IInventory with stack limit 64; validity always false) ///

    @Override public int getContainerSize() { return SLOTS; }
    @Override public boolean isEmpty() { return this.slots.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return this.slots.get(slot); }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.slots.set(slot, stack);
        if (!stack.isEmpty() && stack.getCount() > 64) stack.setCount(64);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack stack = this.slots.get(slot);
        if (stack.isEmpty()) return ItemStack.EMPTY;
        if (stack.getCount() <= amount) {
            this.slots.set(slot, ItemStack.EMPTY);
            return stack;
        }
        ItemStack taken = stack.split(amount);
        if (stack.isEmpty()) this.slots.set(slot, ItemStack.EMPTY);
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack stack = this.slots.get(slot);
        this.slots.set(slot, ItemStack.EMPTY);
        return stack;
    }

    @Override public void clearContent() { this.slots.replaceAll(stack -> ItemStack.EMPTY); }
    @Override public void setChanged() { }
    @Override public boolean stillValid(Player player) { return false; }

    /**
     * Port of {@code ChunkShapeHelper.getChunksAlongLineSegment}: Bresenham walk over block
     * coordinates, keeping every chunk whose corner box lies within the padding of the segment.
     */
    static Set<ChunkPos> chunksAlongSegment(int x0, int z0, int x1, int z1, double padding) {
        Set<ChunkPos> out = new HashSet<>();
        Set<ChunkPos> checked = new HashSet<>();
        int dx = Math.abs(x1 - x0), sx = x0 < x1 ? 1 : -1;
        int dz = -Math.abs(z1 - z0), sz = z0 < z1 ? 1 : -1;
        int error = dx + dz;
        int ax = x0, az = z0, bx = x0, bz = z0;
        while (true) {
            ChunkPos chunk = new ChunkPos(bx >> 4, bz >> 4);
            out.add(chunk);
            for (int[] corner : new int[][]{{-1, -1}, {0, -1}, {1, -1}, {-1, 0}, {1, 0}, {-1, 1}, {0, 1}, {1, 1}}) {
                ChunkPos neighbour = new ChunkPos(chunk.x + corner[0], chunk.z + corner[1]);
                if (!checked.add(neighbour) || out.contains(neighbour)) continue;
                if (boxSegmentDistance(ax, az, x1, z1, neighbour.x * 16, neighbour.z * 16) < padding) out.add(neighbour);
            }
            int e2 = 2 * error;
            if (e2 >= dz) {
                if (bx == x1) break;
                error += dz;
                bx += sx;
            }
            if (e2 <= dx) {
                if (bz == z1) break;
                error += dx;
                bz += sz;
            }
        }
        return out;
    }

    private static double boxSegmentDistance(int x0, int z0, int x1, int z1, int px, int pz) {
        double best = Double.MAX_VALUE;
        for (int[] corner : new int[][]{{0, 0}, {0, 16}, {16, 0}, {16, 16}}) {
            best = Math.min(best, pointSegmentDistance(x0, z0, x1, z1, px + corner[0], pz + corner[1]));
        }
        return best;
    }

    private static double pointSegmentDistance(int x0, int z0, int x1, int z1, int px, int pz) {
        int dx = x1 - x0, dz = z1 - z0;
        double t = dx == 0 && dz == 0 ? 0 : ((px - x0) * (double) dx + (pz - z0) * (double) dz) / (dx * dx + dz * dz);
        if (t < 0) return Math.hypot(px - x0, pz - z0);
        if (t > 1) return Math.hypot(px - x1, pz - z1);
        return Math.hypot(px - (x0 + t * dx), pz - (z0 + t * dz));
    }
}
