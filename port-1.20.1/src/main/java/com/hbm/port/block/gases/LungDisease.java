package com.hbm.port.block.gases;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import com.hbm.port.pollution.PollutionHandler;
import com.hbm.port.sound.HbmSounds;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Per-tick recovery and symptoms from {@code EntityEffectHandler.handleLungDisease}. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class LungDisease {
    private LungDisease() { }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        tick(event.getEntity());
    }

    public static void tick(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return;
        if (entity instanceof Player player && player.isCreative()) {
            GasExposure.setBlackLung(entity, 0);
            GasExposure.setAsbestos(entity, 0);
            return;
        }

        int coal = GasExposure.getBlackLung(entity);
        if (coal > 0 && coal < GasExposure.MAX_BLACKLUNG * 0.5D) {
            GasExposure.setBlackLung(entity, coal - 1);
        }
        double blacklung = Math.min(GasExposure.getBlackLung(entity), GasExposure.MAX_BLACKLUNG)
                / (double) GasExposure.MAX_BLACKLUNG;
        double asbestos = Math.min(GasExposure.getAsbestos(entity), GasExposure.MAX_ASBESTOS)
                / (double) GasExposure.MAX_ASBESTOS;
        double soot = 0;
        if (entity instanceof Player && !GasProtection.hasProtection(entity, HazardClass.PARTICLE_COARSE)) {
            soot = PollutionHandler.getPollution(level, Mth.floor(entity.getX()), Mth.floor(entity.getEyeY()),
                    Mth.floor(entity.getZ()), PollutionType.SOOT);
        }
        if (blacklung <= 0.25D && asbestos <= 0.25D && soot <= 30) return;

        double disease = 1D - (1D - blacklung) * (1D - asbestos);
        if (disease > 0.75D) entity.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 2));
        if (disease > 0.95D) entity.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));

        double total = 1D - (1D - blacklung) * (1D - asbestos) * (1D - Math.min(soot / 100D, 1D));
        int frequency = Math.max((int) (1000 - 950 * total), 20);
        if (level.getGameTime() % frequency != entity.getId() % frequency) return;

        HbmSounds.play(level, entity.getX(), entity.getY(), entity.getZ(), "player.cough", 1F, 1F);
        if (asbestos > 0.75D || blacklung > 0.75D) {
            coughParticles(level, entity, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.REDSTONE_BLOCK.defaultBlockState()),
                    5, 0.2D, 0.2D);
        }
        if (blacklung > 0.5D) {
            coughParticles(level, entity, ParticleTypes.SMOKE, blacklung > 0.8D ? 50 : 10, 0.1D, 0.05D);
        }
    }

    /** The original vomit packet used redstone-block dust for blood and smoke for coal. */
    private static void coughParticles(ServerLevel level, LivingEntity entity, ParticleOptions particle,
            int count, double spread, double speed) {
        Vec3 look = entity.getLookAngle();
        for (int i = 0; i < count; i++) {
            level.sendParticles(particle, entity.getX(), entity.getEyeY(), entity.getZ(), 0,
                    (look.x + entity.getRandom().nextGaussian() * spread) * speed,
                    (look.y + entity.getRandom().nextGaussian() * spread) * speed,
                    (look.z + entity.getRandom().nextGaussian() * spread) * speed, 1D);
        }
    }
}
