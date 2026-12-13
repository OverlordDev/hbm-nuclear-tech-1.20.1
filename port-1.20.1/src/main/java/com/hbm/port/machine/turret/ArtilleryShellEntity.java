package com.hbm.port.machine.turret;

import com.hbm.port.machine.turret.Turret2Ammo.Shell;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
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
 * <p>Not ported: the {@code ForgeChunkManager} ticket (the port does not force chunks for
 * projectiles), the client interpolation and the smoke trail, and the {@code interpFirst} cargo
 * pickup GUI - a cargo shell now drops its payload as an {@code ItemEntity} on block impact
 * instead of sticking forever. Sounds are omitted like the rest of the slice.</p>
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
    /** Port-only guard so a shell outside the loaded area cannot live forever. */
    public static final int MAX_AGE = 12_000;

    private int type;
    private double targetX;
    private double targetY;
    private double targetZ;
    private boolean shouldWhistle;
    private boolean didWhistle;
    private ItemStack cargo = ItemStack.EMPTY;
    public int health = HEALTH;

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

    /** {@code EntityThrowableNT.setThrowableHeading}, inaccuracy is 0 for every turret shot. */    public void setThrowableHeading(double dx, double dy, double dz, float velocity,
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
    protected void defineSynchedData() { }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;
        if (this.tickCount > MAX_AGE) {
            this.discard();
            return;
        }

        Shell shell = this.getShellType();
        if (shell == null) {
            this.discard();
            return;
        }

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

        Entity entityHit = findEntity(from, reach);
        if (entityHit != null) {
            Optional<Vec3> intercept = entityHit.getBoundingBox().inflate(0.3D).clip(from, reach);
            if (intercept.isPresent()) {
                this.setPos(intercept.get());
                this.impactBlockOrEntity(entityHit, intercept.get());
                return;
            }
        }

        if (blockHit != null) {
            this.setPos(blockHit.getLocation());
            this.impactBlockOrEntity(null, blockHit.getLocation());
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
    private void impactBlockOrEntity(@Nullable Entity hit, Vec3 at) {
        Shell shell = this.getShellType();
        if (shell == null) {
            this.discard();
            return;
        }
        switch (shell.impact) {
            case CARGO -> {
                if (hit != null) return;
                this.dropCargo(at);
                this.discard();
            }
            case MINI_NUKE -> {
                Turret2Impacts.miniNuke(this.level(), at.x, at.y, at.z);
                this.discard();
            }
            case NUKE -> {
                Turret2Impacts.nuke(this.level(), at.x, at.y, at.z);
                this.discard();
            }
            case PHOSPHORUS -> {
                Turret2Impacts.phosphorus(this.level(), at.x, at.y, at.z, shell.size, shell.rangeMod);
                Turret2Impacts.igniteAround(this.level(), at.x, at.y, at.z, 12);
                this.discard();
            }
            case CHLORINE, PHOSGENE, MUSTARD -> {
                Turret2Impacts.gas(this.level(), at.x, at.y, at.z);
                this.discard();
            }
            default -> {
                Turret2Impacts.standard(this.level(), at.x, at.y, at.z, shell.size, shell.rangeMod,
                        shell.breaksBlocks);
                this.discard();
            }
        }
    }

    private void dropCargo(Vec3 at) {
        if (this.cargo.isEmpty()) return;
        net.minecraft.world.entity.item.ItemEntity item =
                new net.minecraft.world.entity.item.ItemEntity(this.level(), at.x, at.y, at.z,
                        this.cargo.copy());
        this.level().addFreshEntity(item);
        this.cargo = ItemStack.EMPTY;
    }

    /** {@code EntityThrowableNT}: yaw/pitch follow the velocity with the 0.2 interpolation. */
    private void applyFlightRotation() {        Vec3 motion = this.getDeltaMovement();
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
