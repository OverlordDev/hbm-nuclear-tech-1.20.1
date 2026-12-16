package com.hbm.port.radiation;

import com.hbm.port.config.HbmConfig;
import com.hbm.port.entity.mob2.EntityDuck;
import com.hbm.port.entity.mob2.EntityQuackos;
import com.hbm.port.entity.mob2.Mob2Registration;

import com.hbm.port.radiation.RadiationContamination.ContaminationType;
import com.hbm.port.radiation.contamination.Contamination;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Per-tick living entity radiation, the ported part of {@code EntityEffectHandler.onUpdate}.
 *
 * <p>Order is the original one: the 20-tick radEnv to radBuf rotation runs first, then the timed
 * contamination effects, then the sickness thresholds, then the ambient chunk exposure. Because
 * exposure happens last, the buffer always contains the previous second's environment. The nether
 * minimum from {@code RadiationConfig.hellRad} is applied before exposure. Particle, sound and
 * vomiting effects are not ported; only the potion rolls and the lethal threshold are.</p>
 */
public final class EntityRadiationHandler {
    /** {@code EntityEffectHandler.onUpdate} minus the unported systems. */
    public static void tick(LivingEntity entity) {
        if (entity.level().isClientSide) return;

        if (entity.tickCount % 20 == 0) {
            EntityRadiation.setRadBuf(entity, EntityRadiation.getRadEnv(entity));
            EntityRadiation.setRadEnv(entity, 0F);
        }

        Contamination.tick(entity);
        handleRadiationEffect(entity);
        handleRadiationFX(entity);
    }

    /** {@code EntityEffectHandler.handleRadiationEffect} with the duck transformation. */
    private static void handleRadiationEffect(LivingEntity entity) {
        if (entity.isDeadOrDying()) return;
        if (entity instanceof Player player && player.isCreative()) return;

        float entityRad = EntityRadiation.getRadiation(entity);
        if (entityRad >= 200F && entity.level() instanceof ServerLevel server
                && entity.getClass() == EntityDuck.class) {
            EntityQuackos quackos = new EntityQuackos(Mob2Registration.QUACKOS.get(), server);
            quackos.moveTo(entity.getX(), entity.getY(), entity.getZ(), entity.getYRot(), entity.getXRot());
            server.addFreshEntity(quackos);
            entity.discard();
            return;
        }
        if (entityRad < 200F || RadiationContamination.isRadImmune(entity)) return;
        if (entityRad > EntityRadiation.MAX_RADIATION) EntityRadiation.setRadiation(entity, EntityRadiation.MAX_RADIATION);

        RandomSource random = entity.level().random;

        if (entityRad >= 1000F) {
            DamageSource source = RadiationDamageSource.of(entity.level());
            entity.hurt(source, 1000F);
            EntityRadiation.setRadiation(entity, 0F);

            if (entity.getHealth() > 0F && !(entity instanceof Player)) {
                entity.setHealth(0F);
                entity.kill();
            }
        } else if (entityRad >= 800F) {
            if (random.nextInt(300) == 0) entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 5 * 30, 0));
            if (random.nextInt(300) == 0) entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10 * 20, 2));
            if (random.nextInt(300) == 0) entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 10 * 20, 2));
            if (random.nextInt(500) == 0) entity.addEffect(new MobEffectInstance(MobEffects.POISON, 3 * 20, 2));
            if (random.nextInt(700) == 0) entity.addEffect(new MobEffectInstance(MobEffects.WITHER, 3 * 20, 1));
        } else if (entityRad >= 600F) {
            if (random.nextInt(300) == 0) entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 5 * 30, 0));
            if (random.nextInt(300) == 0) entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 10 * 20, 2));
            if (random.nextInt(300) == 0) entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 10 * 20, 2));
            if (random.nextInt(500) == 0) entity.addEffect(new MobEffectInstance(MobEffects.POISON, 3 * 20, 1));
        } else if (entityRad >= 400F) {
            if (random.nextInt(300) == 0) entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 5 * 30, 0));
            if (random.nextInt(500) == 0) entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5 * 20, 0));
            if (random.nextInt(300) == 0) entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 5 * 20, 1));
        } else if (entityRad >= 200F) {
            if (random.nextInt(300) == 0) entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 5 * 20, 0));
            if (random.nextInt(500) == 0) entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 5 * 20, 0));
        }
    }

    /** {@code EntityEffectHandler.handleRadiationFX} without vomit/sweat/particles. */
    private static void handleRadiationFX(LivingEntity entity) {
        if (RadiationContamination.isRadImmune(entity)) return;

        Level level = entity.level();
        int x = Mth.floor(entity.getX());
        int y = Mth.floor(entity.getY());
        int z = Mth.floor(entity.getZ());
        float rad = RadiationData.get(level, x, y, z);

        if (level.dimension() == Level.NETHER && HbmConfig.hellRad() > 0D
                && rad < HbmConfig.hellRad()) {
            rad = (float) HbmConfig.hellRad();
        }

        if (rad > 0F) RadiationContamination.contaminate(entity, ContaminationType.CREATIVE, rad / 20F);
    }

    private EntityRadiationHandler() { }
}
