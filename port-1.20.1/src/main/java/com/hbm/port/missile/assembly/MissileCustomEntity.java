package com.hbm.port.missile.assembly;

import com.hbm.port.block.bomb.nuke.NukeBalefireExplosion;
import com.hbm.port.missile.MissileEffects;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.FuelType;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.PartSize;
import com.hbm.port.missile.assembly.ItemCustomMissilePart.WarheadType;
import com.hbm.port.nuke.NukeExplosion;
import com.hbm.port.nuke.NukeTorex;
import javax.annotation.Nullable;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.missile.EntityMissileCustom} (242 lines) on top of the ported
 * {@code EntityMissileBaseNT} flight that {@code com.hbm.port.missile.MissileEntity} already
 * carries.
 *
 * <p>Flight is the original one: spawn at {@code y + 2} upward motion, a horizontal acceleration of
 * {@code 1 / distance} and a vertical deceleration of {@code 2 / distance} taken from the launch
 * table's (scattered) target, a speed multiplier that rises by
 * {@code clamp(ticks / 60 * 0.05, 0, 0.05)} up to 4, the post-apogee sign flip, and the block-only
 * impact trace. The custom missile additionally burns
 * {@code thruster.attributes[1]} fuel per tick out of the {@code fuselage.attributes[1]} tank,
 * exactly like the original {@code onUpdate}; once the tank is empty the original drag branch takes
 * over ({@code motionXZ *= 0.99}, {@code motionY -= 0.05} down to -1.5).</p>
 *
 * <p>The four part registry ids travel in synched entity data with the original field numbers
 * (9 warhead, 10 fuselage, 11 fins, 12 thruster; 1.7.10 used numeric item ids, the port uses
 * {@link BuiltInRegistries#ITEM} ids). The warhead dispatch keeps every original radius and effect
 * that this port has an implementation for; the unported custom warheads are listed in
 * {@code merge/launchtable/NOTES.md}.</p>
 */
public class MissileCustomEntity extends Projectile {
    /** {@code EntityMissileBaseNT.MAX_VELOCITY}: the original hardcoded 4. */
    public static final double MAX_VELOCITY = 4D;
    /** Safety net only: the original had no in-air lifetime. */
    public static final int MAX_LIFE = 2_400;
    /** {@code EntityMissileCustom}: the death explosion of {@code killMissile}. */
    public static final float DEATH_EXPLOSION = 5F;
    /** {@code EntityMissileCustom.onMissileImpact} TURBINE: {@code ExplosionLarge.explode(..., 10, ...)}. */
    public static final float TURBINE_EXPLOSION = 10F;

    private static final EntityDataAccessor<Integer> DATA_WARHEAD =
            SynchedEntityData.defineId(MissileCustomEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FUSELAGE =
            SynchedEntityData.defineId(MissileCustomEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_FINS =
            SynchedEntityData.defineId(MissileCustomEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_THRUSTER =
            SynchedEntityData.defineId(MissileCustomEntity.class, EntityDataSerializers.INT);

    /** {@code EntityMissileCustom.fuel}: the fuselage tank size. */
    public float fuel;
    /** {@code EntityMissileCustom.consumption}: the thruster fuel draw per tick. */
    public float consumption;

    public int startX;
    public int startZ;
    public int targetX;
    public int targetZ;
    public double velocity;
    public double decelY;
    public double accelXZ;
    public int health = 50;
    /** The original {@code ticksExisted}; tracked so manual ticks in the tests fly the same. */
    public int age;

    public MissileCustomEntity(EntityType<? extends MissileCustomEntity> type, Level level) {
        super(type, level);
        this.startX = (int) this.getX();
        this.startZ = (int) this.getZ();
        this.targetX = this.startX;
        this.targetZ = this.startZ;
    }

    /** Original {@code EntityMissileCustom(World, float x, y, z, int a, int b, MissileStruct)}. */
    public MissileCustomEntity(Level level, double x, double y, double z, int targetX, int targetZ,
            MissileStruct template) {
        this(LaunchTableRegistration.MISSILE_CUSTOM_ENTITY.get(), level);
        this.setPos(x, y, z);
        this.startX = (int) x;
        this.startZ = (int) z;
        this.targetX = targetX;
        this.targetZ = targetZ;
        this.setDeltaMovement(0D, 2D, 0D);

        double length = Math.sqrt((double) (targetX - this.startX) * (targetX - this.startX)
                + (double) (targetZ - this.startZ) * (targetZ - this.startZ));
        if (length < 1.0E-4D) {
            /* The original divided by zero here; MissileEntity guards the degenerate vertical shot. */
            this.accelXZ = 0.05D;
            this.decelY = 0.1D;
        } else {
            this.accelXZ = 1D / length;
            this.decelY = 2D / length;
        }
        this.velocity = 0D;

        if (template != null) {
            this.setPart(DATA_WARHEAD, template.warhead);
            this.setPart(DATA_FUSELAGE, template.fuselage);
            this.setPart(DATA_THRUSTER, template.thruster);
            if (template.fins != null) this.setPart(DATA_FINS, template.fins);
            else this.entityData.set(DATA_FINS, 0);
            if (template.fuselage != null && template.fuselage.attributes != null) {
                this.fuel = (Float) template.fuselage.attributes[1];
            }
            if (template.thruster != null && template.thruster.attributes != null) {
                this.consumption = (Float) template.thruster.attributes[1];
            }
        }
    }

    private void setPart(EntityDataAccessor<Integer> key, @Nullable ItemCustomMissilePart part) {
        this.entityData.set(key, part == null ? 0 : BuiltInRegistries.ITEM.getId(part));
    }

    @Nullable
    private static ItemCustomMissilePart part(EntityDataAccessor<Integer> key, SynchedEntityData data) {
        int id = data.get(key);
        if (id <= 0) return null;
        Item item = BuiltInRegistries.ITEM.byId(id);
        return item instanceof ItemCustomMissilePart value ? value : null;
    }

    @Nullable public ItemCustomMissilePart warhead() { return part(DATA_WARHEAD, this.entityData); }
    @Nullable public ItemCustomMissilePart fuselage() { return part(DATA_FUSELAGE, this.entityData); }
    @Nullable public ItemCustomMissilePart fins() { return part(DATA_FINS, this.entityData); }
    @Nullable public ItemCustomMissilePart thruster() { return part(DATA_THRUSTER, this.entityData); }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_WARHEAD, 0);
        this.entityData.define(DATA_FUSELAGE, 0);
        this.entityData.define(DATA_FINS, 0);
        this.entityData.define(DATA_THRUSTER, 0);
    }

    /** Original {@code hasPropulsion}. */
    public boolean hasPropulsion() {
        return this.fuel > 0F;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.spawnContrail();
            return;
        }
        if (this.age > MAX_LIFE) { this.discard(); return; }
        this.age++;

        /* Original onUpdate: the warhead update consumer runs first (none are ported), then the
           server-side fuel draw, then the base-class flight. */
        if (this.hasPropulsion()) this.fuel -= this.consumption;

        double speed = this.velocity;
        Vec3 from = this.position();
        Vec3 to = from.add(this.getDeltaMovement().scale(speed));
        BlockHitResult hit = this.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this));
        if (hit.getType() != HitResult.Type.MISS) {
            this.setPos(hit.getLocation());
            this.onMissileImpact();
            return;
        }
        this.setPos(to);

        if (this.velocity < MAX_VELOCITY) {
            this.velocity += Mth.clamp(this.age / 60D * 0.05D, 0D, 0.05D);
        }
        if (this.velocity > MAX_VELOCITY) this.velocity = MAX_VELOCITY;

        Vec3 motion = this.getDeltaMovement();
        if (this.hasPropulsion()) {
            motion = new Vec3(motion.x, motion.y - this.decelY * this.velocity, motion.z);
            Vec3 heading = new Vec3(this.targetX - this.startX, 0D, this.targetZ - this.startZ);
            if (heading.lengthSqr() > 0D) {
                heading = heading.normalize().scale(this.accelXZ);
                if (motion.y > 0D) motion = motion.add(heading.x * this.velocity, 0D, heading.z * this.velocity);
                if (motion.y < 0D) motion = motion.subtract(heading.x * this.velocity, 0D, heading.z * this.velocity);
            }
        } else {
            motion = new Vec3(motion.x * 0.99D, motion.y, motion.z * 0.99D);
            if (motion.y > -1.5D) motion = new Vec3(motion.x, motion.y - 0.05D, motion.z);
        }
        this.setDeltaMovement(motion);

        this.setYRot((float) (Math.atan2(this.targetX - this.getX(), this.targetZ - this.getZ()) * 180D / Math.PI));
        float horizontal = Mth.sqrt((float) (motion.x * motion.x + motion.z * motion.z));
        this.setXRot((float) (Math.atan2(motion.y, horizontal) * 180D / Math.PI) - 90F);
    }

    /** Original {@code onMissileImpact}; the base {@code onImpact} discards after this returns. */
    public void onMissileImpact() {
        ItemCustomMissilePart warhead = this.warhead();
        if (warhead != null && warhead.attributes != null && warhead.attributes[0] instanceof WarheadType type) {
            impact(type, (Float) warhead.attributes[1]);
        }
        this.discard();
    }

    /**
     * The original warhead switch. Every radius and effect that this port has an implementation for
     * is reproduced; the omissions are documented in {@code merge/launchtable/NOTES.md}.
     */
    public void impact(WarheadType type, float strength) {
        Level level = this.level();
        double x = this.getX(), y = this.getY(), z = this.getZ();
        switch (type) {
            case HE -> MissileEffects.vanilla(level, x, y, z, strength, true);
            case INC -> MissileEffects.vanilla(level, x, y, z, strength, true);
            case BUSTER -> buster(level, x, y, z, strength);
            case NUCLEAR, TX -> {
                level.addFreshEntity(NukeExplosion.statFac(level, (int) strength, x, y, z));
                NukeTorex.statFacStandard(level, x, y, z, strength);
            }
            case BALEFIRE -> {
                level.addFreshEntity(NukeBalefireExplosion.create(level, x, y, z, (int) strength));
                NukeTorex.statFacBale(level, x, y, z, strength);
            }
            case N2 -> {
                level.addFreshEntity(NukeExplosion.statFacNoRad(level, (int) strength, x, y, z));
                NukeTorex.statFacStandard(level, x, y, z, strength);
            }
            case TURBINE -> MissileEffects.vanilla(level, x, y, z, TURBINE_EXPLOSION, true);
            /* CLUSTER has an empty case in the original, SCHRAB and CUSTOM0..9 fall into the
               original default branch, TAINT and CLOUD need unported blocks/entities. */
            default -> { }
        }
    }

    /** {@code ExplosionLarge.buster}: one explosion every two blocks along the flight vector. */
    private void buster(Level level, double x, double y, double z, float strength) {
        Vec3 vector = this.getDeltaMovement();
        if (vector.lengthSqr() < 1.0E-12D) return;
        vector = vector.normalize();
        float depth = strength * 4F;
        for (double i = 0D; i < depth; i += 2D) {
            MissileEffects.vanilla(level, x + vector.x * i, y + vector.y * i, z + vector.z * i, strength, true);
        }
    }

    /** {@code EntityMissileCustom.killMissile}: the 5 block explosion, shrapnel omitted. */
    public void killMissile() {
        if (this.isRemoved()) return;
        this.discard();
        MissileEffects.vanilla(this.level(), this.getX(), this.getY(), this.getZ(), DEATH_EXPLOSION, true);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.isInvulnerableTo(source)) return false;
        if (this.level().isClientSide) return true;
        this.health -= amount;
        if (this.health <= 0F) this.killMissile();
        return true;
    }

    @Override public boolean isPickable() { return true; }

    /** {@code EntityMissileCustom.spawnContrail}: the original per-fuel particle systems are not ported. */
    private void spawnContrail() {
        if (this.tickCount % 2 != 0) return;
        FuelType fuelType = this.fuselage() == null ? null : (FuelType) this.fuselage().attributes[0];
        if (fuelType == FuelType.XENON) return;
        Vec3 motion = this.getDeltaMovement().normalize();
        this.level().addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                this.getX() - motion.x * 0.5D, this.getY() - motion.y * 0.5D, this.getZ() - motion.z * 0.5D,
                -motion.x * 0.05D, -motion.y * 0.05D, -motion.z * 0.05D);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("fuel", this.fuel);
        tag.putFloat("consumption", this.consumption);
        tag.putInt("warhead", this.entityData.get(DATA_WARHEAD));
        tag.putInt("fuselage", this.entityData.get(DATA_FUSELAGE));
        tag.putInt("fins", this.entityData.get(DATA_FINS));
        tag.putInt("thruster", this.entityData.get(DATA_THRUSTER));
        tag.putDouble("moX", this.getDeltaMovement().x);
        tag.putDouble("moY", this.getDeltaMovement().y);
        tag.putDouble("moZ", this.getDeltaMovement().z);
        tag.putDouble("poX", this.getX());
        tag.putDouble("poY", this.getY());
        tag.putDouble("poZ", this.getZ());
        tag.putDouble("decel", this.decelY);
        tag.putDouble("accel", this.accelXZ);
        tag.putInt("tX", this.targetX);
        tag.putInt("tZ", this.targetZ);
        tag.putInt("sX", this.startX);
        tag.putInt("sZ", this.startZ);
        tag.putDouble("veloc", this.velocity);
        tag.putInt("health", this.health);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.fuel = tag.getFloat("fuel");
        this.consumption = tag.getFloat("consumption");
        this.entityData.set(DATA_WARHEAD, tag.getInt("warhead"));
        this.entityData.set(DATA_FUSELAGE, tag.getInt("fuselage"));
        this.entityData.set(DATA_FINS, tag.getInt("fins"));
        this.entityData.set(DATA_THRUSTER, tag.getInt("thruster"));
        this.setDeltaMovement(tag.getDouble("moX"), tag.getDouble("moY"), tag.getDouble("moZ"));
        this.setPos(tag.getDouble("poX"), tag.getDouble("poY"), tag.getDouble("poZ"));
        this.decelY = tag.getDouble("decel");
        this.accelXZ = tag.getDouble("accel");
        this.targetX = tag.getInt("tX");
        this.targetZ = tag.getInt("tZ");
        this.startX = tag.getInt("sX");
        this.startZ = tag.getInt("sZ");
        this.velocity = tag.getDouble("veloc");
        this.health = tag.contains("health") ? tag.getInt("health") : 50;
    }

    /** {@code EntityMissileCustom.getUnlocalizedName}: the original radar blip key for the size. */
    public String radarTargetKey() {
        ItemCustomMissilePart part = this.fuselage();
        if (part == null) return "radar.target.custom";
        PartSize top = part.top;
        PartSize bottom = part.bottom;
        if (top == PartSize.SIZE_10 && bottom == PartSize.SIZE_10) return "radar.target.custom10";
        if (top == PartSize.SIZE_10 && bottom == PartSize.SIZE_15) return "radar.target.custom1015";
        if (top == PartSize.SIZE_15 && bottom == PartSize.SIZE_15) return "radar.target.custom15";
        if (top == PartSize.SIZE_15 && bottom == PartSize.SIZE_20) return "radar.target.custom1520";
        if (top == PartSize.SIZE_20 && bottom == PartSize.SIZE_20) return "radar.target.custom20";
        return "radar.target.custom";
    }

    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return new ClientboundAddEntityPacket(this); }
}
