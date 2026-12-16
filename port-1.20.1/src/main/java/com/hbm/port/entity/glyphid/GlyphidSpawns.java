package com.hbm.port.entity.glyphid;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.config.HbmConfig;
import com.hbm.port.pollution.PollutionHandler;

/**
 * Port of {@code PollutionHandler.rampantScoutPopulator}: in rampant mode a heavily polluted
 * chunk that can see the sky may spawn a scout plus a digger escort.
 *
 * <p>Original numbers: 1 in {@code rampantScoutSpawnChance} (1400) per spawn attempt, soot of at
 * least {@code rampantScoutSpawnThresh} (13), overworld only, sky visible, scout light rule and
 * both bodies must pass {@code getCanSpawnHere}. Everything is gated behind
 * {@code MobConfig.rampantNaturalScoutSpawn} (effective value from {@code HbmConfig}, so rampant
 * mode's forced-on sub-flag applies), which defaults to false.</p>
 *
 * <p>Substitutions: the 1.20.1 event carries a mob category, so the handler only runs for
 * {@code MONSTER} attempts; the original ran on every potential-spawn pass. The
 * {@code getCanSpawnHere} body checks become {@link net.minecraft.world.entity.Mob#checkSpawnRules}
 * which contains the same difficulty, collision and liquid tests.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GlyphidSpawns {
    @SubscribeEvent
    public static void rampantScoutPopulator(LevelEvent.PotentialSpawns event) {
        if (!HbmConfig.rampantNaturalScoutSpawn()) return;
        if (event.isCanceled() || event.getMobCategory() != MobCategory.MONSTER) return;

        ServerLevel level = event.getLevel() instanceof ServerLevel server ? server : null;
        if (level == null) return;
        if (level.dimension() != Level.OVERWORLD || !level.canSeeSky(event.getPos())) return;
        if (level.random.nextInt(HbmConfig.rampantScoutSpawnChance()) != 0) return;

        double soot = PollutionHandler.getPollution(level, event.getPos().getX(),
                event.getPos().getY(), event.getPos().getZ(), PollutionType.SOOT);
        if (soot < HbmConfig.rampantScoutSpawnThresh()) return;

        EntityGlyphidScout scout = GlyphidRegistration.GLYPHID_SCOUT.get().create(level);
        EntityGlyphidDigger digger = GlyphidRegistration.GLYPHID_DIGGER.get().create(level);
        if (scout == null || digger == null) return;

        scout.moveTo(event.getPos().getX() + 0.5D, event.getPos().getY(), event.getPos().getZ() + 0.5D,
                level.random.nextFloat() * 360.0F, 0.0F);
        digger.moveTo(scout.getX(), scout.getY(), scout.getZ(), level.random.nextFloat() * 360.0F, 0.0F);
        if (scout.checkSpawnRules(level, MobSpawnType.NATURAL)) level.addFreshEntity(scout);
        if (digger.checkSpawnRules(level, MobSpawnType.NATURAL)) level.addFreshEntity(digger);
    }

    private GlyphidSpawns() { }
}
