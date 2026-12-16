package com.hbm.port.config;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;

/**
 * Registration of the central {@code hbm.toml} SERVER config ({@link HbmConfig}) and of the
 * dynamic machine config ({@link MachineDynConfig}).
 *
 * <p>{@link HbmPort} calls {@link #register(IEventBus)} from its constructor; the
 * {@code registered} guard makes every later call a no-op, because
 * {@code ModLoadingContext.registerConfig} may only run once per spec. The
 * {@link ModConfigEvent} sync listener is attached by {@link #register(IEventBus)}.</p>
 */
public final class ConfigRegistration {
    private static boolean registered;

    private ConfigRegistration() { }

    /** Merge entry point taking the mod bus (attaches the config-load sync listener). */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        if (modBus != null) modBus.addListener(ConfigRegistration::onConfig);
        registerConfigInternal();
    }

    /** Merge entry point without a bus: registers the config and initializes the machine config. */
    public static void registerConfig() {
        if (registered) return;
        registered = true;
        registerConfigInternal();
    }

    private static void registerConfigInternal() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, HbmConfig.SPEC, "hbm.toml");
        MachineDynConfig.initialize();
    }

    /** Whether {@link #registerConfig()} / {@link #register(IEventBus)} has run. */
    public static boolean isRegistered() {
        return registered;
    }

    private static void onConfig(ModConfigEvent event) {
        if (event instanceof ModConfigEvent.Unloading) return;
        if (!"hbm.toml".equals(event.getConfig().getFileName())) return;
        HbmConfig.syncToolAbilityConfig();
    }
}
