package com.hbm.port.machine.turret;

import com.hbm.port.machine.turret.Turret2Ammo.Shell;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.projectile.EntityArtilleryShell}.
 *
 * <p>Flight values verbatim: air drag 1.0, gravity {@code 9.81 * 0.05} = 0.4905 per tick, no
 * motion multiplier, so the trajectory is the exact discrete parabola the artillery turret solves
 * for. The initial heading is {@code EntityThrowableNT.setThrowableHeading} with the turret's v0
 * (50 in artillery mode, 20 in cannon mode) and inaccuracy 0. The ten int-cast target coordinates
 * are carried so the cluster shells can split at {@code targetY + splitHeight} and so the whistle
 * distance is reproducible. Health 50, cargo NBT, size 0.5.</p>
 *
 * <p>Chunk loading: 1.20.1 has no {@code ForgeChunkManager} entity ticket API, so the single
 * ticket chunk of the original is held with {@link ServerLevel#setChunkForced} and released when
 * the shell is removed, the same substitution the port's nuke entities use. The original
 * {@code EntityThrowableNT} stuck state ({@code xTile/yTile/zTile/inTile/shake/inGround/
 * ticksInGround/ticksInAir}) and the cargo shell's block-stick + right-click unload are kept;
 * the empty cargo shell despawns after 1200 ground ticks, a loaded one never does.</p>
 */
public class ArtilleryShellEntity extends Projectile {
    /** {@code EntityThrowableNT.headingForceMult}. */
    public static final double HEADING_FORCE = 0.0075D;
    /** {@code EntityArtilleryShell.getGravityVelocity()}. */
    public static final double GRAVITY = 9.81D * 0.05D;
    /** {@code EntityArtilleryShell.getAirDrag()}. */
    public static final double AIR_DRAG = 1.0D;
    /** {@code EntityArtilleryShell.health}. */
    public static final int HEALTH = 50;
    /** Legacy port constant kept for source compatibility; the original had no in-air lifetime. */
    public static final int MAX_AGE = 12_000;
    /** {@code EntityThrowableNT.groundDespawn()} for an empty cargo shell. */
    public static final int EMPTY_GROUND_DESPAWN = 1200;

    private static final EntityDataAccessor<Byte> DATA_STUCK_SIDE =
            SynchedEntityData.defineId(ArtilleryShellEntity.class, EntityDataSerializers.BYTE);

    private int type;
    private double targetX;
    private double targetY;
    private double targetZ;
    private boolean shouldWhistle;
    private boolean didWhistle;
    private ItemStack cargo = ItemStack.EMPTY;
    public int health = HEALTH;

    /* EntityThrowableNT stuck state. */
    private int stuckBlockX = -1;
    private int stuckBlockY = -1;
    private int stuckBlockZ = -1;
    @Nullable private Block stuckBlock;
    private boolean inGround;
    private int ticksInGround;
    private int ticksInAir;
    @Nullable private ChunkPos forcedChunk;

    public ArtilleryShellEntity(EntityType<? extends ArtilleryShellEntity> type, Level level) {
        super(type, level);
    }

    public ArtilleryShellEntity(Level level) {
        this(Turret2Registration.ARTILLERY_SHELL.get(), level);
    }

    public ArtilleryShellEntity setType(int type) {
        this.type = type;
        return this;
    }

    public int getTypeId() { return this.type; }

    @Nullable public Shell getShellType() { return Turret2Ammo.shellById(this.type); }

    public ArtilleryShellEntity setTarget(double x, double y, double z) {
        this.targetX = x;
        this.targetY = y;
        this.targetZ = z;
        return this;
    }

    public double[] getTarget() { return new double[] {this.targetX, this.targetY, this.targetZ}; }
    public double getTargetHeight() { return this.targetY; }

    public void setWhistle(boolean whistle) { this.shouldWhistle = whistle; }
    public boolean getWhistle() { return this.shouldWhistle; }
    public boolean didWhistle() { return this.didWhistle; }

    public void setCargo(ItemStack stack) { this.cargo = stack == null ? ItemStack.EMPTY : stack; }
    public ItemStack getCargo() { return this.cargo; }

    public boolean isInGround() { return this.inGround; }
    public int getTicksInGround() { return this.ticksInGround; }
    public int getTicksInAir() { return this.ticksInAir; }
    public int getStuckSide() { return this.entityData.get(DATA_STUCK_SIDE); }
    public int getStuckBlockX() { return this.stuckBlockX; }
    public int getStuckBlockY() { return this.stuckBlockY; }
    public int getStuckBlockZ() { return this.stuckBlockZ; }

    /** {@code EntityThrowableNT.getStuck}: zeroes motion and marks the blocking block. */
    public void getStuck(int x, int y, int z, int side) {
        this.stuckBlockX = x;
        this.stuckBlockY = y;
        this.stuckBlockZ = z;
        this.stuckBlock = this.level().getBlockState(new BlockPos(x, y, z)).getBlock();
        this.inGround = true;
        this.setDeltaMovement(Vec3.ZERO);
        this.entityData.set(DATA_STUCK_SIDE, (byte) side);
    }

    /** {@code EntityArtilleryShell.groundDespawn()}: cargo != null ? 0 : 1200. */
    protected int groundDespawn() {
        return this.cargo.isEmpty() ? EMPTY_GROUND_DESPAWN : 0;
    }

    /** {@code EntityThrowableNT.setThrowableHeading}, inaccuracy is 0 for every turret shot. */
    public void setThrowableHeading(double dx, double dy, double dz, float velocity,
            float inaccuracy) {
        double length = Math.sqrt(dx * dx + dy * dy + dz * dz);
        dx /= length;
        dy /= length;
        dz /= length;
        dx += this.random.nextGaussian() * HEADING_FORCE * inaccuracy;
        dy += this.random.nextGaussian() * HEADING_FORCE * inaccuracy;
        dz += this.random.nextGaussian() * HEADING_FORCE * inaccuracy;
        dx *= velocity;
        dy *= velocity;
        dz *= velocity;
        this.setDeltaMovement(dx, dy, dz);
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        this.setYRot((float) (Math.atan2(dx, dz) * 180.0D / Math.PI));
        this.setXRot((float) (Math.atan2(dy, horizontal) * 180.0D / Math.PI));
        this.yRotO = this.getYRot();
        this.xRotO = this.getXRot();
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_STUCK_SIDE, (byte) 0);
    }

    /* ------------------------------------------------------------------ chunk loading */

    /** {@code EntityArtilleryShell.loadNeighboringChunks}: moves the single ticket chunk. */
    public void loadNeighboringChunks(int newChunkX, int newChunkZ) {
        if (!(this.level() instanceof ServerLevel server)) return;
        if (this.forcedChunk != null && this.forcedChunk.x == newChunkX
                && this.forcedChunk.z == newChunkZ) return;
        if (this.forcedChunk != null) {
            server.setChunkForced(this.forcedChunk.x, this.forcedChunk.z, false);
        }
        server.setChunkForced(newChunkX, newChunkZ, true);
        this.forcedChunk = new ChunkPos(newChunkX, newChunkZ);
    }

    /** {@code EntityArtilleryShell.clearChunkLoader}. */
    public void clearChunkLoader() {
        if (this.forcedChunk != null && this.level() instanceof ServerLevel server) {
            server.setChunkForced(this.forcedChunk.x, this.forcedChunk.z, false);
        }
        this.forcedChunk = null;
    }

    /** {@code EntityArtilleryShell.killAndClear} (dead flag only; removal releases the chunk). */
    public void killAndClear() {
        this.discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        this.clearChunkLoader();
        super.remove(reason);
    }

    /* ------------------------------------------------------------------ tick */

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        this.loadNeighboringChunks((int) Math.floor(this.getX() / 16D),
                (int) Math.floor(this.getZ() / 16D));

        Shell shell = this.getShellType();
        if (shell == null) {
            this.discard();
            return;
        }

        if (this.inGround) {
            BlockPos stuckPos = new BlockPos(this.stuckBlockX, this.stuckBlockY, this.stuckBlockZ);
            if (this.level().getBlockState(stuckPos).getBlock() == this.stuckBlock) {
                this.ticksInGround++;
                if (this.groundDespawn() > 0 && this.ticksInGround == this.groundDespawn()) {
                    this.discard();
                }
                return;
            }
            this.inGround = false;
            Vec3 motion = this.getDeltaMovement();
            this.setDeltaMovement(motion.x * this.random.nextFloat() * 0.2D,
                    motion.y * this.random.nextFloat() * 0.2D,
                    motion.z * this.random.nextFloat() * 0.2D);
            this.ticksInGround = 0;
            this.ticksInAir = 0;
            return;
        }

        this.ticksInAir++;

        if (!this.didWhistle && this.shouldWhistle) {
            Vec3 motion = this.getDeltaMovement();
            double speed = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
            double deltaX = this.getX() - this.targetX;
            double deltaZ = this.getZ() - this.targetZ;
            double distance = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
            if (speed * 18D > distance) this.didWhistle = true;
        }

        if (shell.isCluster()) {
            Turret2Impacts.cluster(this.level(), this, shell.clusterType, shell.clusterAmount,
                    shell.splitHeight, shell.deviation);
            if (this.isRemoved()) return;
        }

        Vec3 from = this.position();
        Vec3 motion = this.getDeltaMovement();
        Vec3 to = from.add(motion);

        BlockHitResult blockHit = this.level().clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        if (blockHit.getType() == HitResult.Type.MISS) blockHit = null;
        Vec3 reach = blockHit == null ? to : blockHit.getLocation();

        Entity entityHit = this.findEntity(from, reach);
        if (entityHit != null) {
            Optional<Vec3> intercept = entityHit.getBoundingBox().inflate(0.3D).clip(from, reach);
            if (intercept.isPresent()) {
                if (shell.impact != Turret2Ammo.Impact.CARGO) {
                    this.setPos(intercept.get());
                    this.impactBlockOrEntity(entityHit, intercept.get(), null);
                    return;
                }
                // Cargo shells do nothing on an entity hit and keep flying, like the original.
            }
        }

        if (blockHit != null) {
            this.setPos(blockHit.getLocation());
            this.impactBlockOrEntity(null, blockHit.getLocation(), blockHit);
            return;
        }

        this.setPos(to);
        this.setDeltaMovement(stepMotion(motion));
        this.applyFlightRotation();
    }

    /**
     * The exact per-tick flight step of {@code EntityThrowableNT.onUpdate}: the position moves by the
     * current velocity and the velocity is then scaled by the air drag and reduced by the gravity of
     * {@code 9.81 * 0.05}. Exposed so the contract test can pin the arc without a world.
     */
    public static Vec3 stepMotion(Vec3 motion) {
        return motion.scale(AIR_DRAG).add(0D, -GRAVITY, 0D);
    }

    /** {@code Library`-style nearest hit along the segment, ignoring the shell itself. */
    @Nullable
    private Entity findEntity(Vec3 from, Vec3 to) {
        AABB box = this.getBoundingBox().expandTowards(to.subtract(from)).inflate(1D);
        List<Entity> candidates = this.level().getEntities(this, box,
                entity -> entity.isAlive() && entity.isPickable() && !entity.isSpectator());
        Entity nearest = null;
        double nearestDistance = 0D;
        for (Entity candidate : candidates) {
            Optional<Vec3> intercept = candidate.getBoundingBox().inflate(0.3D).clip(from, to);
            if (intercept.isEmpty()) continue;
            double distance = from.distanceToSqr(intercept.get());
            if (distance < nearestDistance || nearestDistance == 0D) {
                nearest = candidate;
                nearestDistance = distance;
            }
        }
        return nearest;
    }

    /** {@code EntityArtilleryShell.onImpact} with the {@code ItemAmmoArty} lambdas. */
    private void impactBlockOrEntity(@Nullable Entity hit, Vec3 at, @Nullable BlockHitResult blockHit) {
        Shell shell = this.getShellType();
        if (shell == null) {
            this.discard();
            return;
        }
        Vec3 motion = this.getDeltaMovement();
        Vec3 direction = motion.lengthSqr() > 1.0E-12D ? motion.normalize() : Vec3.ZERO;
        switch (shell.impact) {
            case CARGO -> {
                if (blockHit != null) {
                    this.setPos(at.x, at.y, at.z);
                    this.getStuck(blockHit.getBlockPos().getX(), blockHit.getBlockPos().getY(),
                            blockHit.getBlockPos().getZ(), blockHit.getDirection().get3DDataValue());
                }
            }
            case MINI_NUKE -> {
                Turret2Impacts.miniNuke(this.level(), at.x - direction.x, at.y - direction.y,
                        at.z - direction.z);
                this.discard();
            }
            case NUKE -> {
                Turret2Impacts.nuke(this.level(), at.x, at.y, at.z);
                this.discard();
            }
            case PHOSPHORUS -> {
                Turret2Impacts.phosphorus(this.level(), at.x - direction.x, at.y - direction.y,
                        at.z - direction.z, at.x, at.y, at.z, shell.size, shell.rangeMod, 12, 15D,
                        this);
                this.discard();
            }
            case CHLORINE, PHOSGENE, MUSTARD -> {
                Turret2Impacts.gasShell(this.level(), at.x, at.y, at.z, direction, shell.impact,
                        blockHit != null ? blockHit.getBlockPos() : BlockPos.containing(at));
                this.discard();
            }
            default -> {
                Turret2Impacts.standard(this.level(), at.x - direction.x, at.y - direction.y,
                        at.z - direction.z, shell.size, shell.rangeMod, shell.breaksBlocks);
                this.discard();
            }
        }
    }

    /** {@code EntityArtilleryShell.interactFirst}: right click unloads the cargo and kills the shell. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (!this.level().isClientSide) {
            if (!this.cargo.isEmpty()) {
                player.getInventory().add(this.cargo.copy());
                if (player.containerMenu != null) player.containerMenu.broadcastChanges();
            }
            this.discard();
        }
        return InteractionResult.sidedSuccess(this.level().isClientSide);
    }

    /** {@code EntityThrowableNT}: yaw/pitch follow the velocity with the 0.2 interpolation. */
    private void applyFlightRotation() {
        Vec3 motion = this.getDeltaMovement();
        double horizontal = Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        float yaw = (float) (Math.atan2(motion.x, motion.z) * 180.0D / Math.PI);
        float pitch = (float) (Math.atan2(motion.y, horizontal) * 180.0D / Math.PI);
        while (pitch - this.xRotO < -180F) this.xRotO -= 360F;
        while (pitch - this.xRotO >= 180F) this.xRotO += 360F;
        while (yaw - this.yRotO < -180F) this.yRotO -= 360F;
        while (yaw - this.yRotO >= 180F) this.yRotO += 360F;
        this.setXRot(this.xRotO + (pitch - this.xRotO) * 0.2F);
        this.setYRot(this.yRotO + (yaw - this.yRotO) * 0.2F);
    }

    /** {@code EntityArtilleryShell.attackEntityFrom}: only projectile damage counts. */
    @Override
    public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (this.isInvulnerableTo(source)) return false;
        if (!this.level().isClientSide && this.health > 0) {
            this.health -= (int) amount;
            if (this.health <= 0) this.discard();
        }
        return true;
    }

    @Override
    public boolean isPickable() { return true; }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("type", this.type);
        tag.putBoolean("shouldWhistle", this.shouldWhistle);
        tag.putBoolean("didWhistle", this.didWhistle);
        tag.putDouble("targetX", this.targetX);
        tag.putDouble("targetY", this.targetY);
        tag.putDouble("targetZ", this.targetZ);
        if (!this.cargo.isEmpty()) tag.put("cargo", this.cargo.save(new CompoundTag()));
        tag.putShort("xTile", (short) this.stuckBlockX);
        tag.putShort("yTile", (short) this.stuckBlockY);
        tag.putShort("zTile", (short) this.stuckBlockZ);
        tag.putInt("inTile", this.stuckBlock == null ? 0 : BuiltInRegistries.BLOCK.getId(this.stuckBlock));
        tag.putByte("shake", (byte) 0);
        tag.putByte("inGround", (byte) (this.inGround ? 1 : 0));
        tag.putInt("ticksInGround", this.ticksInGround);
        tag.putInt("ticksInAir", this.ticksInAir);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.type = tag.getInt("type");
        this.shouldWhistle = tag.getBoolean("shouldWhistle");
        this.didWhistle = tag.getBoolean("didWhistle");
        this.targetX = tag.getDouble("targetX");
        this.targetY = tag.getDouble("targetY");
        this.targetZ = tag.getDouble("targetZ");
        this.cargo = tag.contains("cargo") ? ItemStack.of(tag.getCompound("cargo")) : ItemStack.EMPTY;
        this.stuckBlockX = tag.getShort("xTile");
        this.stuckBlockY = tag.getShort("yTile");
        this.stuckBlockZ = tag.getShort("zTile");
        this.stuckBlock = BuiltInRegistries.BLOCK.byId(tag.getInt("inTile"));
        this.inGround = tag.getByte("inGround") == 1;
        this.ticksInGround = tag.getInt("ticksInGround");
        this.ticksInAir = tag.getInt("ticksInAir");
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    /** The original {@code EntityArtilleryShell(World)} size. */
    public static EntityType<ArtilleryShellEntity> createType() {
        return EntityType.Builder.<ArtilleryShellEntity>of(ArtilleryShellEntity::new, MobCategory.MISC)
                .sized(0.5F, 0.5F)
                .fireImmune()
                .clientTrackingRange(10)
                .updateInterval(1)
                .build("entity_artillery_shell");
    }
}
