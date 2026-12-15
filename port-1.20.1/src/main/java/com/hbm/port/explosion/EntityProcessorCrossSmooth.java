package com.hbm.port.explosion;

import com.hbm.port.armor.DamageResistanceHandler;
import com.hbm.port.armor.DamageResistanceHandler.DamageClass;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/**
 * {@code EntityProcessorCrossSmooth}: fixed damage falling off linearly with distance, cut off
 * when the density drops below 0.125, half damage to the exploder itself, and armor piercing
 * (DT/DR) fed through {@link DamageResistanceHandler#attackFromNT} with the damage class source
 * of {@code BulletConfig.getDamage}. Classes without a ported damage type fall back documentedly:
 * PHYSICAL to projectile-style generic, ELECTRIC to the ported {@code hbm:electricity} type, and
 * PLASMA/MICROWAVE/SUBATOMIC to the laser type's energy category via the explosion source is not
 * used; only LASER has a dedicated ported type ({@code hbm:laser}), the rest use the explosion
 * source. Self damage is allowed, as in the original constructor.
 */
public class EntityProcessorCrossSmooth extends EntityProcessorCross {
    private static final ResourceKey<DamageType> LASER = ResourceKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation("hbm", "laser"));
    private static final ResourceKey<DamageType> ELECTRICITY = ResourceKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation("hbm", "electricity"));
    private static final ResourceKey<DamageType> IN_FIRE = ResourceKey.create(Registries.DAMAGE_TYPE,
            new ResourceLocation("minecraft", "in_fire"));

    protected float fixedDamage;
    protected float pierceDT = 0;
    protected float pierceDR = 0;
    protected DamageClass clazz = DamageClass.EXPLOSIVE;

    public EntityProcessorCrossSmooth(double nodeDist, float fixedDamage) {
        super(nodeDist);
        this.fixedDamage = fixedDamage;
        this.setAllowSelfDamage();
    }

    public EntityProcessorCrossSmooth setupPiercing(float pierceDT, float pierceDR) {
        this.pierceDT = pierceDT;
        this.pierceDR = pierceDR;
        return this;
    }

    public EntityProcessorCrossSmooth setDamageClass(DamageClass clazz) {
        this.clazz = clazz;
        return this;
    }

    @Override
    public void attackEntity(Entity entity, ExplosionVNT source, float amount) {
        if (!entity.isAlive()) return;
        if (source.exploder == entity) amount *= 0.5F;
        DamageSource dmg = damageSource(source.level, source.exploder, clazz);
        if (!(entity instanceof LivingEntity living)) {
            entity.hurt(dmg, amount);
        } else {
            DamageResistanceHandler.attackFromNT(living, dmg, amount, pierceDT, pierceDR);
        }
    }

    @Override
    public float calculateDamage(double distanceScaled, double density, double knockback, float size) {
        if (density < 0.125) return 0;
        return (float) (fixedDamage * (1D - distanceScaled));
    }

    /** {@code BulletConfig.getDamage(null, shooter, clazz)} mapped to ported damage types. */
    public static DamageSource damageSource(Level level, Entity shooter, DamageClass clazz) {
        LivingEntity living = shooter instanceof LivingEntity entity ? entity : null;
        return switch (clazz) {
            case FIRE -> new DamageSource(holder(level, IN_FIRE), living, living);
            case LASER -> new DamageSource(holder(level, LASER), living, living);
            case ELECTRIC -> new DamageSource(holder(level, ELECTRICITY), living, living);
            case PHYSICAL -> level.damageSources().mobAttack(living == null ? null : living);
            default -> EntityProcessorCross.explosionSource(level, shooter);
        };
    }

    private static net.minecraft.core.Holder<DamageType> holder(Level level, ResourceKey<DamageType> key) {
        return level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key);
    }
}
