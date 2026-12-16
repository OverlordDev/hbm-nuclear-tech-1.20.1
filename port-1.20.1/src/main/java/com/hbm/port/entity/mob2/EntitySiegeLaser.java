package com.hbm.port.entity.mob2;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Port of {@code com.hbm.entity.projectile.EntitySiegeLaser}.
 *
 * <p>Original values kept: gravity 0, 60 tick lifetime, synced ARGB colour (default 0xffffff),
 * damage 2, explosive 0, breakChance 0, non-incendiary, the indirect {@code laser} damage source
 * when a thrower exists (direct otherwise), ignition for 3 seconds on a successful entity hit,
 * explosion with the incendiary flag and no block damage when explosive &gt; 0, fire placement on
 * a replaceable neighbour block when incendiary without explosive, the breakChance roll with no
 * drops, and the NBT round trip of damage/explosive/breakChance/incendiary/color.</p>
 */
public class EntitySiegeLaser extends ThrowableProjectile {
    private static final EntityDataAccessor<Integer> DATA_COLOR =
            SynchedEntityData.defineId(EntitySiegeLaser.class, EntityDataSerializers.INT);
    private float damage = 2.0F;
    private float explosive = 0.0F;
    private float breakChance = 0.0F;
    private boolean incendiary = false;

    public EntitySiegeLaser(EntityType<? extends EntitySiegeLaser> type, Level level) {
        super(type, level);
    }

    public EntitySiegeLaser(EntityType<? extends EntitySiegeLaser> type, Level level, LivingEntity owner) {
        super(type, owner, level);
    }

    public EntitySiegeLaser(EntityType<? extends EntitySiegeLaser> type, Level level, double x, double y, double z) {
        super(type, x, y, z, level);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_COLOR, 0xffffff);
    }

    public EntitySiegeLaser setDamage(float damage) {
        this.damage = damage;
        return this;
    }

    public EntitySiegeLaser setExplosive(float explosive) {
        this.explosive = explosive;
        return this;
    }

    public EntitySiegeLaser setBreakChance(float breakChance) {
        this.breakChance = breakChance;
        return this;
    }

    public EntitySiegeLaser setIncendiary() {
        this.incendiary = true;
        return this;
    }

    public EntitySiegeLaser setColor(int color) {
        this.entityData.set(DATA_COLOR, color);
        return this;
    }

    public int getColor() {
        return this.entityData.get(DATA_COLOR);
    }

    public float damage() {
        return this.damage;
    }

    public float explosive() {
        return this.explosive;
    }

    public float breakChance() {
        return this.breakChance;
    }

    public boolean incendiary() {
        return this.incendiary;
    }

    @Override
    protected float getGravity() {
        return 0.0F;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.tickCount > 60) this.discard();
    }

    private DamageSource laserSource() {
        Entity owner = this.getOwner();
        if (owner != null) return Mob2Hooks.source(this.level(), Mob2Hooks.LASER, this, owner);
        return Mob2Hooks.source(this.level(), Mob2Hooks.LASER);
    }

    @Override
    protected void onHit(HitResult result) {
        if (this.level().isClientSide()) {
            this.discard();
            return;
        }
        if (result instanceof EntityHitResult entityHit) {
            Entity hit = entityHit.getEntity();
            if (hit.hurt(laserSource(), this.damage)) {
                this.discard();
                if (this.incendiary) hit.setSecondsOnFire(3);
                if (this.explosive > 0.0F) {
                    var vec = entityHit.getLocation();
                    this.level().explode(this, vec.x, vec.y, vec.z, this.explosive, this.incendiary,
                            Level.ExplosionInteraction.NONE);
                }
            }
        } else if (result instanceof BlockHitResult blockHit) {
            BlockPos pos = blockHit.getBlockPos();
            var vec = blockHit.getLocation();
            if (this.explosive > 0.0F) {
                this.level().explode(this, vec.x, vec.y, vec.z, this.explosive, this.incendiary,
                        Level.ExplosionInteraction.NONE);
            } else if (this.incendiary) {
                BlockPos firePos = pos.relative(blockHit.getDirection());
                var state = this.level().getBlockState(firePos);
                if (state.canBeReplaced()) {
                    this.level().setBlock(firePos, BaseFireBlock.getState(this.level(), firePos), 3);
                }
            }
            if (this.random.nextFloat() < this.breakChance) {
                this.level().destroyBlock(pos, false);
            }
            this.discard();
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("damage", this.damage);
        tag.putFloat("explosive", this.explosive);
        tag.putFloat("breakChance", this.breakChance);
        tag.putBoolean("incendiary", this.incendiary);
        tag.putInt("color", this.getColor());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.damage = tag.getFloat("damage");
        this.explosive = tag.getFloat("explosive");
        this.breakChance = tag.getFloat("breakChance");
        this.incendiary = tag.getBoolean("incendiary");
        this.setColor(tag.getInt("color"));
    }
}
