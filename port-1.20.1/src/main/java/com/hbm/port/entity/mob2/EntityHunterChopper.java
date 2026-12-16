package com.hbm.port.entity.mob2;

import com.hbm.port.radiation.IRadiationImmune;
import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.BulletMK4Entity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.mob.EntityHunterChopper}.
 *
 * <p>Original values kept: 8.25 x 3.0 hitbox, 750 health, fire immunity, 500 XP, 10% damage from
 * everything except explosions/shrapnel/nuclear/blackhole/tau/subatomic, immunity to entity
 * damage sources, death at <= 0.1 health with a 10 block explosion and the crashing descent
 * (0.08 gravity, horizontal boost to 1.8, 5 block explosions 1/20, 15 block crash on ground and
 * {@code combine_scrap} 1-8 / {@code plate_combine_steel} 1-5 drops), the waypoint flight with
 * 0.1 thrust, 0.91 drag, nearest living target within 250 blocks (sneaking radius x0.8), the
 * 120-199 attack counter firing a round every 2 ticks, charge sound at 80, mine salvo after 100
 * ticks (1/15 per tick, 1/3 chance for a cross of four extra mines), and the original
 * {@code entity.chopperCharge}/{@code entity.chopperDrop}/{@code misc.nullCrashing}/
 * {@code misc.nullChopper}/{@code entity.chopperDamage} cues.</p>
 *
 * <p>Substitutions: the chopper's {@code EntityBullet("chopper")} is a ported
 * {@link BulletMK4Entity} (3 + rand(5) damage, speed 3); the empty bf/firework/exhaust particle
 * packets, the {@code weapon.osiprShoot} sound (absent from the original catalog too) and the
 * boss bar are omitted. The trap mine is the mobs2 {@link EntityChopperMine}.</p>
 */
public class EntityHunterChopper extends FlyingMob implements Enemy, IRadiationImmune {
    private static final EntityDataAccessor<Byte> DATA_ATTACKING =
            SynchedEntityData.defineId(EntityHunterChopper.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> DATA_DYING =
            SynchedEntityData.defineId(EntityHunterChopper.class, EntityDataSerializers.BYTE);
    public int courseChangeCooldown;
    public double waypointX;
    public double waypointY;
    public double waypointZ;
    public Entity targetedEntity;
    public int prevAttackCounter;
    public int attackCounter;
    public int mineDropCounter;
    public boolean isDying;

    public EntityHunterChopper(EntityType<? extends EntityHunterChopper> type, Level level) {
        super(type, level);
        this.xpReward = 500;
        this.setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 750.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_ATTACKING, (byte) 0);
        this.entityData.define(DATA_DYING, (byte) 0);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("isDying", this.isDying);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("isDying")) this.isDying = tag.getBoolean("isDying");
    }

    public boolean isAttacking() {
        return this.entityData.get(DATA_ATTACKING) != 0;
    }

    public void setIsDying(boolean dying) {
        this.isDying = dying;
        this.entityData.set(DATA_DYING, (byte) (dying ? 1 : 0));
    }

    public boolean getIsDying() {
        return this.entityData.get(DATA_DYING) == 1;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 25000.0D;
    }

    @Override
    public void travel(Vec3 input) {
        Vec3 motion = this.getDeltaMovement();
        this.move(MoverType.SELF, motion);
        this.setDeltaMovement(motion.scale(0.91D));
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return null;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return null;
    }

    @Override
    protected float getSoundVolume() {
        return 10.0F;
    }

    public boolean getCanSpawnHere() {
        return this.random.nextInt(20) == 0 && super.checkSpawnObstruction(this.level())
                && this.level().getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL;
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return 1;
    }

    private static boolean entityDamageSource(DamageSource source) {
        if (source.is(DamageTypeTags.IS_EXPLOSION)) return false;
        return source.getEntity() != null || source.getDirectEntity() != null;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!Mob2Hooks.chopperResists(source)) amount *= 0.1F;
        if (this.isInvulnerableTo(source) || entityDamageSource(source) || this.getHealth() <= 0.1F
                || this.isDying) {
            return false;
        }
        if (amount >= this.getHealth()) {
            this.initDeath();
            this.setIsDying(true);
            this.setHealth(0.1F);
            return false;
        }
        if (this.random.nextInt(15) == 0) {
            if (!this.level().isClientSide() && !this.isDying) {
                this.level().explode(this, this.getX(), this.getY(), this.getZ(), 5.0F,
                        Level.ExplosionInteraction.MOB);
                this.dropDamageItem();
            }
        }
        return super.hurt(source, amount);
    }

    public void initDeath() {
        boolean wasDying = this.isDying;
        this.isDying = true;
        this.entityData.set(DATA_DYING, (byte) 1);
        this.level().explode(this, this.getX(), this.getY(), this.getZ(), 10.0F,
                Level.ExplosionInteraction.MOB);
        if (!wasDying) {
            HbmSounds.play(this.level(), getX(), getY(), getZ(), "entity.chopperDamage", 10.0F, 1.0F);
        }
    }

    public void dropDamageItem() {
        int i = this.random.nextInt(10);
        dropOne(i < 6 ? "combine_scrap" : "plate_combine_steel", 1);
    }

    public void dropItems() {
        dropOne("combine_scrap", this.random.nextInt(8) + 1);
        dropOne("plate_combine_steel", this.random.nextInt(5) + 1);
    }

    private void dropOne(String id, int count) {
        var item = Mob2Hooks.item(id);
        if (item != null) this.spawnAtLocation(new ItemStack(item, count));
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide()) chopperAiTick();
    }

    /** The original {@code updateEntityActionState}, callable from tests. */
    public void chopperAiTick() {
        if (!this.level().isClientSide() && this.level().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
            this.discard();
            return;
        }
        if (!this.isDying) {
            HbmSounds.play(this.level(), getX(), getY(), getZ(), "misc.nullChopper", 10.0F, 0.5F);
            this.prevAttackCounter = this.attackCounter;
            double d0 = this.waypointX - this.getX();
            double d1 = this.waypointY - this.getY();
            double d2 = this.waypointZ - this.getZ();
            double d3 = d0 * d0 + d1 * d1 + d2 * d2;
            if (d3 < 1.0D || d3 > 3600.0D) {
                if (this.targetedEntity != null) {
                    this.waypointX = this.targetedEntity.getX() + (this.random.nextFloat() * 2.0F - 1.0F) * 16.0F;
                    this.waypointZ = this.targetedEntity.getZ() + (this.random.nextFloat() * 2.0F - 1.0F) * 16.0F;
                } else {
                    this.waypointX = this.getX() + (this.random.nextFloat() * 2.0F - 1.0F) * 16.0F;
                    this.waypointZ = this.getZ() + (this.random.nextFloat() * 2.0F - 1.0F) * 16.0F;
                }
                this.waypointY = this.heightAt(this.waypointX, this.waypointZ) + 10 + this.random.nextInt(15);
            }
            if (this.courseChangeCooldown-- <= 0) {
                this.courseChangeCooldown += this.random.nextInt(5) + 2;
                d3 = Math.sqrt(d3);
                if (this.isCourseTraversable(this.waypointX, this.waypointY, this.waypointZ, d3)) {
                    Vec3 motion = this.getDeltaMovement();
                    double inv = d3 < 1.0E-4D ? 0.0D : 0.1D / d3;
                    this.setDeltaMovement(motion.x + d0 * inv, motion.y + d1 * inv, motion.z + d2 * inv);
                } else {
                    this.waypointX = this.getX() + (this.random.nextFloat() * 2.0F - 1.0F) * 16.0F;
                    this.waypointZ = this.getZ() + (this.random.nextFloat() * 2.0F - 1.0F) * 16.0F;
                    this.waypointY = this.heightAt(this.waypointX, this.waypointZ) + 10 + this.random.nextInt(15);
                }
            }
            if (this.targetedEntity != null && !this.targetedEntity.isAlive()) this.targetedEntity = null;
            if (this.targetedEntity == null || this.attackCounter <= 0) {
                this.targetedEntity = findClosestEntity(250.0D);
            }
            double d4 = 64.0D;
            if (this.targetedEntity != null && this.targetedEntity.distanceToSqr(this) < d4 * d4) {
                double d8 = 2.0D;
                Vec3 vec3 = this.getViewVector(1.0F);
                double xStart = this.getX() + vec3.x * d8;
                double yStart = this.getY() - 0.5D;
                double zStart = this.getZ() + vec3.z * d8;
                double d5 = this.targetedEntity.getX() - xStart;
                double d6 = this.targetedEntity.getBoundingBox().minY + this.targetedEntity.getBbHeight() / 2.0D - yStart;
                double d7 = this.targetedEntity.getZ() - zStart;
                ++this.attackCounter;
                if (this.attackCounter >= 200) this.attackCounter -= 200;
                if (this.attackCounter % 2 == 0 && this.attackCounter >= 120) {
                    Mob2Hooks.tryPlay(this.level(), "weapon.osiprShoot", getX(), getY(), getZ(), 10.0F, 1.0F);
                    Vec3 dir = new Vec3(d5 - 1 + this.random.nextInt(3), d6 - 1 + this.random.nextInt(3),
                            d7 - 1 + this.random.nextInt(3));
                    if (dir.lengthSqr() > 1.0E-6D) dir = dir.normalize();
                    BulletMK4Entity bullet = new BulletMK4Entity(this.level(), this, Mob2Bullets.CHOPPER,
                            3.0F + this.random.nextInt(5), 0.0F, 0D, 0D, 0D);
                    bullet.setPos(xStart, yStart, zStart);
                    bullet.shoot(dir, 3.0F, 0.0F);
                    this.level().addFreshEntity(bullet);
                }
                if (this.attackCounter == 80) {
                    HbmSounds.play(this.level(), getX(), getY(), getZ(), "entity.chopperCharge", 5.0F, 1.0F);
                }
                this.mineDropCounter++;
                if (this.mineDropCounter > 100 && this.random.nextInt(15) == 0) {
                    HbmSounds.play(this.level(), getX(), getY(), getZ(), "entity.chopperDrop", 15.0F, 1.0F);
                    spawnMine(0, -0.3, 0);
                    this.mineDropCounter = 0;
                    if (this.random.nextInt(3) == 0) {
                        spawnMine(1, -0.3, 0);
                        spawnMine(0, -0.3, 1);
                        spawnMine(-1, -0.3, 0);
                        spawnMine(0, -0.3, -1);
                    }
                }
            } else if (this.attackCounter > 0) {
                this.attackCounter = 0;
            }
            if (!this.level().isClientSide()) {
                byte b0 = (byte) (this.attackCounter > 10 ? 1 : 0);
                if (this.entityData.get(DATA_ATTACKING) != b0) this.entityData.set(DATA_ATTACKING, b0);
            }
        } else {
            Vec3 motion = this.getDeltaMovement();
            double my = motion.y - 0.08D;
            double mx = motion.x;
            double mz = motion.z;
            if (Math.sqrt(mx * mx + mz * mz) * 1.2D < 1.8D) {
                mx *= 1.2D;
                mz *= 1.2D;
            }
            this.setDeltaMovement(mx, my, mz);
            if (this.random.nextInt(20) == 0) {
                this.level().explode(this, this.getX(), this.getY(), this.getZ(), 5.0F,
                        Level.ExplosionInteraction.MOB);
            }
            this.setYRot(this.getYRot() + 20.0F);
            if (this.onGround()) {
                this.level().explode(this, this.getX(), this.getY(), this.getZ(), 15.0F,
                        Level.ExplosionInteraction.MOB);
                this.dropItems();
                this.discard();
                return;
            }
            if (this.tickCount % 2 == 0) {
                HbmSounds.play(this.level(), getX(), getY(), getZ(), "misc.nullCrashing", 10.0F, 0.5F);
            }
        }
        updateChopperRotation();
    }

    private void spawnMine(double mx, double my, double mz) {
        EntityChopperMine mine = new EntityChopperMine(Mob2Registration.CHOPPER_MINE.get(), this.level(),
                this.getX(), this.getY() - 0.5D, this.getZ(), mx, my, mz, this);
        this.level().addFreshEntity(mine);
    }

    private int heightAt(double x, double z) {
        return this.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mth.floor(x), Mth.floor(z));
    }

    private Entity findClosestEntity(double radius) {
        double best = -1.0D;
        LivingEntity found = null;
        for (LivingEntity candidate : this.level().getEntitiesOfClass(LivingEntity.class,
                this.getBoundingBox().inflate(radius))) {
            if (candidate == this || candidate instanceof EntityHunterChopper || !candidate.isAlive()) continue;
            if (candidate instanceof Player player && (player.isCreative() || player.isSpectator())) continue;
            double d5 = candidate.distanceToSqr(this);
            double r = candidate.isShiftKeyDown() ? radius * 0.8D : radius;
            if (d5 < r * r && (best == -1.0D || d5 < best)) {
                best = d5;
                found = candidate;
            }
        }
        return found;
    }

    private boolean isCourseTraversable(double x, double y, double z, double length) {
        if (length < 1.0D) return true;
        double dx = (x - this.getX()) / length;
        double dy = (y - this.getY()) / length;
        double dz = (z - this.getZ()) / length;
        AABB box = this.getBoundingBox();
        for (int i = 1; i < length; i++) {
            box = box.move(dx, dy, dz);
            if (this.level().getBlockCollisions(this, box).iterator().hasNext()) return false;
        }
        return true;
    }

    private void updateChopperRotation() {
        Vec3 motion = this.getDeltaMovement();
        double targetYaw;
        if (this.targetedEntity == null) {
            targetYaw = Math.atan2(motion.x, motion.z) * 180.0D / Math.PI;
        } else {
            targetYaw = Math.atan2(this.getX() - this.targetedEntity.getX(),
                    this.getZ() - this.targetedEntity.getZ()) * 180.0D / Math.PI;
        }
        float diff = Mth.wrapDegrees(this.getYRot() - (float) targetYaw);
        if (diff >= 10.0F) this.setYRot(this.getYRot() - 10.0F);
        else if (diff <= -10.0F) this.setYRot(this.getYRot() + 10.0F);
        else this.setYRot((float) targetYaw);
        float horizontal = (float) Math.sqrt(motion.x * motion.x + motion.z * motion.z);
        this.setXRot(Mth.clamp(-(float) (Math.atan2(motion.y, horizontal) * 180.0D / Math.PI), -90.0F, 90.0F));
    }
}
