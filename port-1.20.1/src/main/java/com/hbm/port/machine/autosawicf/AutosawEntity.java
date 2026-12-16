package com.hbm.port.machine.autosawicf;

import com.hbm.port.api.copy.IFluidCopiable;
import com.hbm.port.api.tile.IPortManaged;
import com.hbm.port.api.tile.PortDef;
import com.hbm.port.tileport.MachinePorts;
import com.hbm.port.tileport.TilePortShapes;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.IFluidStandardReceiver;
import com.hbm.port.fluid.HbmFluidTank;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.IPlantable;

/**
 * Port of {@code com.hbm.tileentity.machine.TileEntityMachineAutosaw}: the 100 mB fuel tank, the
 * 1 mB-per-second burn, the 360 degree search sweep, the 5 degree cutting wedge, the arm extension
 * and the 0-1 BFS tree felling with replanting.
 *
 * <p>All distances are the original constants: search and cut radius 2..9 blocks, felling BFS
 * radius 19 blocks horizontally, 32 blocks upwards, 16 blocks down for the trunk base. The tree
 * walk keeps the original 18-connectivity (six faces plus twelve edges with exactly one zero
 * coordinate difference), the vertical-first deque order and the hit-column early exit, so the same
 * blocks are assigned to the hit trunk.</p>
 *
 * <p>Not ported, all documented in {@code merge/autosawicf/NOTES.md}: the {@code TilePort} fluid
 * ports (replaced by the ordinary typed fluid receiver), the {@code AuxParticlePacketNT} redstone
 * burst and the {@code mob.zombie.woodbreak} sound on a mob hit, the client yaw/pitch interpolation
 * (the entity has no renderer), the audio loop and {@code shouldIgnore} (no {@code plant_tall}). The
 * saw blade is a fixed part of the original OBJ model with no item and no durability, so there is
 * no blade wear to transfer; the fuel is the only consumable.</p>
 */
public class AutosawEntity extends BlockEntity implements IFluidStandardReceiver, IFluidCopiable, IPortManaged {
    /** The model reaches outside the core cell; box as in the 1.7.10 tile entity. */
    @Override
    public net.minecraft.world.phys.AABB getRenderBoundingBox() {
        return new net.minecraft.world.phys.AABB(worldPosition.getX() - 12, worldPosition.getY(), worldPosition.getZ() - 12,
                worldPosition.getX() + 13, worldPosition.getY() + 10, worldPosition.getZ() + 13);
    }

    public static final int MIN_DIST = 2;
    public static final int MAX_DIST = 9;
    public static final int FELL_HORIZONTAL_RANGE = 10;
    public static final int FELL_BFS_RADIUS = MAX_DIST + FELL_HORIZONTAL_RANGE;
    public static final int FELL_VERTICAL_RANGE = 32;
    public static final int FELL_MAX_BASE_DEPTH = FELL_VERTICAL_RANGE / 2;
    /** {@code new FluidTank(Fluids.WOODOIL, 100)}. */
    public static final int TANK_CAPACITY = 100;
    /** One mB per second of running time, the original {@code tank.setFill(fill - 1)} every 20 ticks. */
    public static final int FUEL_INTERVAL = 20;
    public static final int CUT_DAMAGE = 100;

    /** {@code TileEntityMachineAutosaw.acceptedFuels}. */
    public static final Set<HbmFluid> acceptedFuels = new LinkedHashSet<>(List.of(
            HbmFluids.WOODOIL, HbmFluids.ETHANOL, HbmFluids.FISHOIL, HbmFluids.HEAVYOIL, HbmFluids.COALCREOSOTE));

    /** 18-connectivity: 6 face-adjacent + 12 edge-adjacent (exactly one coord diff is 0). */
    private static final int[][] EIGHTEEN_DIRS = {
        {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1},
        {1, 1, 0}, {1, -1, 0}, {-1, 1, 0}, {-1, -1, 0},
        {1, 0, 1}, {1, 0, -1}, {-1, 0, 1}, {-1, 0, -1},
        {0, 1, 1}, {0, 1, -1}, {0, -1, 1}, {0, -1, -1}
    };

    public final HbmFluidTank tank = new HbmFluidTank(HbmFluids.WOODOIL, TANK_CAPACITY);

    public boolean isOn;
    public boolean isSuspended;
    private int forceSkip;
    public float syncYaw;
    public float rotationYaw;
    public float prevRotationYaw;
    public float syncPitch;
    public float rotationPitch;
    public float prevRotationPitch;

    /** 0: searching, 1: extending, 2: retracting. */
    private int state = 0;

    private int turnProgress;
    public float spin;
    public float lastSpin;
    private boolean loaded = true;

    public AutosawEntity(BlockPos pos, BlockState state) { super(AutosawIcfRegistration.MACHINE_AUTOSAW_ENTITY.get(), pos, state); }

    public static void serverTick(Level level, BlockPos pos, BlockState state, AutosawEntity saw) { saw.tick(); }

    /** {@code setupFluidPorts(getPorts())} group; {@code getPorts()} is {@code TilePortShapes.around}. */
    public final MachinePorts ports = new MachinePorts(this);
    private PortDef[] cachedPorts;

    public PortDef[] getPorts() {
        if (this.cachedPorts == null) this.cachedPorts = TilePortShapes.around(this.worldPosition);
        return this.cachedPorts;
    }

    /** {@code TileEntityMachineAutosaw.updateEntity}, server side. */
    public void tick() {
        if (this.level == null || this.level.isClientSide) return;
        this.loaded = true;

        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            this.ports.setupFluidPorts(getPorts());
            this.ports.updatePortFIFO(serverLevel);
        }

        if (!this.isSuspended && this.level.getGameTime() % FUEL_INTERVAL == 0) {
            this.burnFuel();
        }

        if (this.isOn && !this.isSuspended) {
            Vec3 pivot = new Vec3(this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 1.75D, this.worldPosition.getZ() + 0.5D);
            Vec3 upperArm = rotateY(rotateX(new Vec3(0, 0, -4), Math.toRadians(80D - this.rotationPitch)), -Math.toRadians(this.rotationYaw));
            Vec3 lowerArm = rotateY(rotateX(new Vec3(0, 0, -4), -Math.toRadians(80D - this.rotationPitch)), -Math.toRadians(this.rotationYaw));
            Vec3 armTip = rotateY(new Vec3(0, 0, -2), -Math.toRadians(this.rotationYaw));

            double cX = pivot.x + upperArm.x + lowerArm.x + armTip.x;
            double cY = pivot.y;
            double cZ = pivot.z + upperArm.z + lowerArm.z + armTip.z;

            this.attackEntities(cX, cY, cZ);

            if (this.state == 0) {
                this.rotationYaw += 1;
                if (this.rotationYaw >= 360) this.rotationYaw -= 360;

                if (this.forceSkip > 0) {
                    this.forceSkip--;
                } else {
                    this.searchTarget();
                }
            }

            int hitY = (int) Math.floor(cY);
            int hitX0 = (int) Math.floor(cX - 0.5D);
            int hitZ0 = (int) Math.floor(cZ - 0.5D);
            int hitX1 = (int) Math.floor(cX + 0.5D);
            int hitZ1 = (int) Math.floor(cZ + 0.5D);

            this.tryInteract(hitX0, hitY, hitZ0);
            this.tryInteract(hitX1, hitY, hitZ0);
            this.tryInteract(hitX0, hitY, hitZ1);
            this.tryInteract(hitX1, hitY, hitZ1);

            if (this.state == 1) {
                this.rotationPitch += 2;
                if (this.rotationPitch > 80) {
                    this.rotationPitch = 80;
                    this.state = 2;
                }
            }

            if (this.state == 2) {
                this.rotationPitch -= 2;
                if (this.rotationPitch <= 0) {
                    this.rotationPitch = 0;
                    this.state = 0;
                }
            }
        }

        if (this.level.getGameTime() % 100 == 0) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), 2);
        }
    }

    /**
     * The 20-tick fuel block of the original: one mB of the accepted fluid keeps {@code isOn} set
     * for the next second, an empty tank clears it.
     */
    public void burnFuel() {
        if (this.tank.getFill() > 0) {
            this.tank.setFill(this.tank.getFill() - 1);
            this.isOn = true;
        } else {
            this.isOn = false;
        }
        this.setChanged();
    }

    /** The 5 degree wedge of the original scan: the first wood/leaves/plant block sets {@code state = 1}. */
    private void searchTarget() {
        final double cutAngle = Math.toRadians(5);
        double rotationYawRads = Math.toRadians((this.rotationYaw + 270) % 360);

        for (int dx = -MAX_DIST; dx <= MAX_DIST; dx++) {
            for (int dz = -MAX_DIST; dz <= MAX_DIST; dz++) {
                int sqrDst = dx * dx + dz * dz;
                if (sqrDst <= MIN_DIST * MIN_DIST || sqrDst > MAX_DIST * MAX_DIST) continue;

                double angle = Math.atan2(dz, dx);
                double relAngle = Math.abs(angle - rotationYawRads);
                relAngle = Math.abs((relAngle + Math.PI) % (2 * Math.PI) - Math.PI);
                if (relAngle > cutAngle) continue;

                int x = this.worldPosition.getX() + dx;
                int y = this.worldPosition.getY() + 1;
                int z = this.worldPosition.getZ() + dz;

                BlockState target = this.level.getBlockState(new BlockPos(x, y, z));
                if (!isWood(target) && !isLeaves(target) && !isPlant(target)) continue;
                if (shouldIgnore(target)) continue;

                this.state = 1;
                return;
            }
        }
    }

    /** The original {@code e.attackEntityFrom(ModDamageSource.turbofan, 100)} box around the arm tip. */
    private void attackEntities(double cX, double cY, double cZ) {
        AABB box = new AABB(cX - 1, cY - 0.25, cZ - 1, cX + 1, cY + 0.25, cZ + 1);
        List<LivingEntity> affected = this.level.getEntitiesOfClass(LivingEntity.class, box);
        if (affected.isEmpty()) return;
        DamageSource source = BlenderDamageType.of(this.level);
        for (LivingEntity entity : affected) {
            if (entity.isAlive()) entity.hurt(source, CUT_DAMAGE);
        }
    }

    /** {@code TileEntityMachineAutosaw.shouldIgnore}: the original only excluded immature willows. */
    public static boolean shouldIgnore(BlockState state) {
        return false;
    }

    protected void tryInteract(int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        BlockState target = this.level.getBlockState(pos);

        if (!shouldIgnore(target)) {
            if (isLeaves(target) || isPlant(target)) {
                cutCrop(pos);
            } else if (isWood(target)) {
                fellTree(x, y, z);
                if (this.state == 1) this.state = 2;
            }
        }

        // Return when hitting a wall
        if (this.state == 1 && this.level.getBlockState(pos).isCollisionShapeFullBlock(this.level, pos)) {
            this.state = 2;
            this.forceSkip = 5;
        }
    }

    /** {@code TileEntityMachineAutosaw.cutCrop}: block-break effect, drops, then air. */
    protected void cutCrop(BlockPos pos) {
        BlockState target = this.level.getBlockState(pos);
        this.level.levelEvent(2001, pos, Block.getId(target));

        if (this.level instanceof ServerLevel serverLevel) {
            for (ItemStack drop : Block.getDrops(target, serverLevel, pos, null)) {
                float delta = 0.7F;
                double dx = (this.level.random.nextFloat() * delta) + (1.0F - delta) * 0.5D;
                double dy = (this.level.random.nextFloat() * delta) + (1.0F - delta) * 0.5D;
                double dz = (this.level.random.nextFloat() * delta) + (1.0F - delta) * 0.5D;
                ItemEntity entityItem = new ItemEntity(this.level, pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz, drop);
                entityItem.setPickUpDelay(10);
                this.level.addFreshEntity(entityItem);
            }
        }

        this.level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
    }

    /** {@code TileEntityMachineAutosaw.fellTree}: trunk scan, 0-1 BFS, cut everything of the hit column. */
    protected void fellTree(int hitX, int hitY, int hitZ) {
        int sawY = hitY;
        BlockPos hitCol = new BlockPos(hitX, -1, hitZ);

        // Step A: Scan working area for trunks (column -> trunk base pos)
        Map<BlockPos, BlockPos> trunks = new HashMap<>();

        for (int dx = -MAX_DIST; dx <= MAX_DIST; dx++) {
            for (int dz = -MAX_DIST; dz <= MAX_DIST; dz++) {
                if (dx * dx + dz * dz > MAX_DIST * MAX_DIST) continue;

                int colX = this.worldPosition.getX() + dx;
                int colZ = this.worldPosition.getZ() + dz;

                if (!isWood(this.level.getBlockState(new BlockPos(colX, sawY, colZ)))) continue;

                int baseY = sawY;
                while (sawY - baseY < FELL_MAX_BASE_DEPTH
                        && isWood(this.level.getBlockState(new BlockPos(colX, baseY - 1, colZ)))) {
                    baseY--;
                }

                if (!canSupportSapling(this.level, new BlockPos(colX, baseY - 1, colZ))) continue;

                trunks.put(new BlockPos(colX, -1, colZ), new BlockPos(colX, baseY, colZ));
            }
        }

        // Always include the hit position's trunk
        if (!trunks.containsKey(hitCol)) {
            int baseY = hitY;
            while (sawY - baseY < FELL_MAX_BASE_DEPTH
                    && isWood(this.level.getBlockState(new BlockPos(hitX, baseY - 1, hitZ)))) {
                baseY--;
            }
            trunks.put(hitCol, new BlockPos(hitX, baseY, hitZ));
        }

        // Step B: 0-1 BFS from all trunks; vertical neighbours cost 0, horizontal ones cost 1
        Map<BlockPos, BlockPos> blockOwner = new HashMap<>();
        ArrayDeque<BlockPos[]> deque = new ArrayDeque<>();
        int hitColCount = 1;

        int minY = Math.max(this.level.getMinBuildHeight(), sawY - FELL_MAX_BASE_DEPTH);
        int maxY = Math.min(this.level.getMaxBuildHeight() - 1, sawY + FELL_VERTICAL_RANGE);

        for (Map.Entry<BlockPos, BlockPos> trunk : trunks.entrySet()) {
            deque.addFirst(new BlockPos[] {trunk.getValue(), trunk.getKey()});
        }

        while (!deque.isEmpty()) {
            BlockPos[] pair = deque.pollFirst();
            BlockPos current = pair[0];
            BlockPos currentCol = pair[1];

            if (blockOwner.containsKey(current)) {
                if (currentCol.equals(hitCol)) {
                    hitColCount--;
                    if (hitColCount == 0) break;
                }
                continue;
            }
            blockOwner.put(current, currentCol);

            for (int[] dir : EIGHTEEN_DIRS) {
                int neighborX = current.getX() + dir[0];
                int neighborY = current.getY() + dir[1];
                int neighborZ = current.getZ() + dir[2];

                int neighborDx = neighborX - this.worldPosition.getX();
                int neighborDz = neighborZ - this.worldPosition.getZ();
                if (neighborDx * neighborDx + neighborDz * neighborDz > FELL_BFS_RADIUS * FELL_BFS_RADIUS) continue;
                if (neighborY < minY || neighborY > maxY) continue;

                BlockPos neighborPos = new BlockPos(neighborX, neighborY, neighborZ);
                if (blockOwner.containsKey(neighborPos)) continue;

                BlockState neighbor = this.level.getBlockState(neighborPos);
                if (!isWood(neighbor) && !isLeaves(neighbor)) continue;

                boolean hasHorizontal = dir[0] != 0 || dir[2] != 0;
                BlockPos[] entry = new BlockPos[] {neighborPos, currentCol};
                if (!hasHorizontal) {
                    deque.addFirst(entry);
                } else {
                    deque.addLast(entry);
                }
                if (currentCol.equals(hitCol)) hitColCount++;
            }

            if (currentCol.equals(hitCol)) {
                hitColCount--;
                if (hitColCount == 0) break;
            }
        }

        // Step C: Cut blocks assigned to the hit trunk
        for (Map.Entry<BlockPos, BlockPos> entry : blockOwner.entrySet()) {
            if (!entry.getValue().equals(hitCol)) continue;

            BlockPos pos = entry.getKey();
            BlockState target = this.level.getBlockState(pos);

            if (isWood(target) && this.isWithinWorkingArea(pos.getX(), pos.getZ())
                    && canSupportSapling(this.level, pos.below())) {
                Block sapling = saplingFor(target);
                this.level.destroyBlock(pos, true);
                this.level.setBlock(pos, sapling.defaultBlockState(), 3);
            } else {
                this.level.destroyBlock(pos, true);
            }
        }
    }

    private boolean isWithinWorkingArea(int x, int z) {
        int dx = x - this.worldPosition.getX();
        int dz = z - this.worldPosition.getZ();
        int distSq = dx * dx + dz * dz;
        return distSq > MIN_DIST * MIN_DIST && distSq <= MAX_DIST * MAX_DIST;
    }

    /** {@code canSupportSapling}: the block below must sustain a vanilla sapling. */
    private static boolean canSupportSapling(Level level, BlockPos pos) {
        return level.getBlockState(pos).canSustainPlant(level, pos, Direction.UP, (IPlantable) Blocks.OAK_SAPLING);
    }

    /**
     * The 1.7.10 {@code Blocks.log}/{@code Blocks.log2} metadata mapping: {@code meta & 3} for the
     * first four species, {@code (meta & 3) + 4} for the second two, oak for anything else.
     */
    private static Block saplingFor(BlockState state) {
        Block block = state.getBlock();
        if (block == Blocks.OAK_LOG || block == Blocks.STRIPPED_OAK_LOG) return Blocks.OAK_SAPLING;
        if (block == Blocks.SPRUCE_LOG || block == Blocks.STRIPPED_SPRUCE_LOG) return Blocks.SPRUCE_SAPLING;
        if (block == Blocks.BIRCH_LOG || block == Blocks.STRIPPED_BIRCH_LOG) return Blocks.BIRCH_SAPLING;
        if (block == Blocks.JUNGLE_LOG || block == Blocks.STRIPPED_JUNGLE_LOG) return Blocks.JUNGLE_SAPLING;
        if (block == Blocks.ACACIA_LOG || block == Blocks.STRIPPED_ACACIA_LOG) return Blocks.ACACIA_SAPLING;
        if (block == Blocks.DARK_OAK_LOG || block == Blocks.STRIPPED_DARK_OAK_LOG) return Blocks.DARK_OAK_SAPLING;
        return Blocks.OAK_SAPLING;
    }

    /** 1.7.10 {@code Material.wood}: logs and planks are the two families the saw meets. */
    public static boolean isWood(BlockState state) {
        return state.is(BlockTags.LOGS) || state.is(BlockTags.PLANKS);
    }

    /** 1.7.10 {@code Material.leaves} plus the {@code BlockLeaves} instanceof test of the BFS. */
    public static boolean isLeaves(BlockState state) {
        return state.is(BlockTags.LEAVES) || state.getBlock() instanceof LeavesBlock;
    }

    /** 1.7.10 {@code Material.plants}: every {@code BlockBush} subclass plus sugar cane. */
    public static boolean isPlant(BlockState state) {
        return state.getBlock() instanceof BushBlock || state.is(Blocks.SUGAR_CANE);
    }

    /** {@code Vec3.createVectorHelper(0,0,-4).rotateAroundX(angle)} of the original arm chain. */
    private static Vec3 rotateX(Vec3 vec, double angle) {
        float cos = (float) Math.cos(angle);
        float sin = (float) Math.sin(angle);
        double y = vec.y * cos + vec.z * sin;
        double z = vec.z * cos - vec.y * sin;
        return new Vec3(vec.x, y, z);
    }

    /** {@code Vec3.rotateAroundY(angle)} of the original arm chain. */
    private static Vec3 rotateY(Vec3 vec, double angle) {
        float cos = (float) Math.cos(angle);
        float sin = (float) Math.sin(angle);
        double x = vec.x * cos + vec.z * sin;
        double z = vec.z * cos - vec.x * sin;
        return new Vec3(x, vec.y, z);
    }

    /// FLUID NETWORK ///

    @Override public HbmFluidTank[] getAllTanks() { return new HbmFluidTank[] {this.tank}; }
    @Override public HbmFluidTank[] getReceivingTanks() { return new HbmFluidTank[] {this.tank}; }
    @Override public boolean canConnect(HbmFluid type, @Nullable Direction side) { return type == this.tank.getTankType(); }

    @Override public boolean isLoaded() { return this.loaded && !this.isRemoved() && this.level != null; }

    @Override public void onChunkUnloaded() {
        this.loaded = false;
        super.onChunkUnloaded();
    }

    @Override public void setRemoved() {
        this.loaded = false;
        destroyPorts();
        super.setRemoved();
    }

    private void destroyPorts() {
        if (this.level instanceof net.minecraft.server.level.ServerLevel serverLevel) this.ports.destroyAllPorts(serverLevel);
    }

    /// NBT ///

    @Override public void load(CompoundTag tag) {
        super.load(tag);
        this.isOn = tag.getBoolean("isOn");
        this.isSuspended = tag.getBoolean("isSuspended");
        this.forceSkip = tag.getInt("skip");
        this.rotationYaw = tag.getFloat("yaw");
        this.rotationPitch = tag.getFloat("pitch");
        this.state = tag.getInt("state");
        this.tank.readFromNBT(tag, "t");
        if (this.level != null && this.level.isClientSide) {
            this.syncYaw = this.rotationYaw;
            this.syncPitch = this.rotationPitch;
            this.turnProgress = 3;
        }
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("isOn", this.isOn);
        tag.putBoolean("isSuspended", this.isSuspended);
        tag.putInt("skip", this.forceSkip);
        tag.putFloat("yaw", this.rotationYaw);
        tag.putFloat("pitch", this.rotationPitch);
        tag.putInt("state", this.state);
        this.tank.writeToNBT(tag, "t");
    }

    @Override public CompoundTag getUpdateTag() { return this.saveWithoutMetadata(); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }

    /** The state index, for the game tests. */
    public int state() { return this.state; }

    /** The client-side interpolation counter of the original, kept for the sync round-trip. */
    public int turnProgress() { return this.turnProgress; }

    /** Unused list of the original trunk scan, kept for the data audit. */
    static List<int[]> directions() {
        List<int[]> copy = new ArrayList<>();
        for (int[] dir : EIGHTEEN_DIRS) copy.add(dir.clone());
        return copy;
    }
}
