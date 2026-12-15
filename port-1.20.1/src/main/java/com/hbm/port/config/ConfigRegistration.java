package com.hbm.port.config;

import com.hbm.port.HbmPort;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Registration of the central {@code hbm.toml} SERVER config ({@link HbmConfig}) and of the
 * dynamic machine config ({@link MachineDynConfig}).
 *
 * <p>{@code HbmPort} is merge-owned and is not edited by this slice: {@link #onConstruct}
 * self-registers from {@link FMLConstructModEvent} through {@code @Mod.EventBusSubscriber},
 * and the merge step may instead (or additionally, harmlessly) call
 * {@link #registerConfig()} or {@link #register(IEventBus)} from the {@code HbmPort}
 * constructor. The {@code registered} guard makes every later call a no-op, because
 * {@code ModLoadingContext.registerConfig} may only run once per spec.
 *
 * <p>Merge calls needed (see {@code merge/config1/NOTES.md}): in the {@code HbmPort}
 * constructor, {@code ConfigRegistration.registerConfig();} early, before other registrations
 * that read config values at construction time would also work, but is not required in this
 * worktree because of the self-registration above. No other event listeners are needed: the
 * {@link ModConfigEvent} sync listener below is attached by {@link #register(IEventBus)} and
 * by the subscriber scan.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ConfigRegistration {
    private static boolean registered;

    private ConfigRegistration() { }

    /** Self-registration for this isolated worktree; the merge call is covered by the guard. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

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
