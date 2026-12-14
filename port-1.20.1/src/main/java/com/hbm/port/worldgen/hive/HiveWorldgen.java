package com.hbm.port.worldgen.hive;

import com.hbm.port.HbmPort;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegisterEvent;

/**
 * Registration of {@code hbm:glyphid_hive}, the feature type behind the hive placed feature.
 *
 * <p>The original had no registry entry because {@code HbmWorldGen} called
 * {@code GlyphidHive.generateSmall} directly. 1.20.1 needs a {@code Feature} registered before
 * the configured/placed feature JSON can name it, so this class owns the type. It is a mod-bus
 * {@code @Mod.EventBusSubscriber}, the same wiring {@code PollutionEvents} uses, because
 * {@code HbmPort} is owned by the merge step and must not be edited. The guard makes a second
 * event harmless.</p>
 */
public final class HiveWorldgen {
    public static final ResourceLocation FEATURE_ID =
            new ResourceLocation(HbmPort.MOD_ID, "glyphid_hive");
    public static final GlyphidHiveFeature GLYPHID_HIVE =
            new GlyphidHiveFeature(NoneFeatureConfiguration.CODEC);

    private static boolean registered;

    /** Explicit wiring point for {@code HbmPort}. */
    public static void register(IEventBus modBus) {
        modBus.addListener(HiveWorldgen::onRegister);
    }

    public static void onRegister(RegisterEvent event) {
        if (registered || !event.getRegistryKey().equals(Registries.FEATURE)) return;
        registered = true;
        event.register(Registries.FEATURE, FEATURE_ID, () -> GLYPHID_HIVE);
    }

    private HiveWorldgen() { }
}
