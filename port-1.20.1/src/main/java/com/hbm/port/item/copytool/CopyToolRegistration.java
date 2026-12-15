package com.hbm.port.item.copytool;

import com.hbm.port.HbmPort;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the settings tool ({@code ModItems.settings_tool}, stack size 1, original
 * consumables tab; the port lists it with the other tools).
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: this class self-registers from
 * {@link FMLConstructModEvent} through {@code @Mod.EventBusSubscriber} and also exposes the
 * required {@link #register(IEventBus)} entry point; the {@code registered} guard makes a later
 * explicit merge call harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class CopyToolRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);

    /** {@code ModItems.settings_tool}: {@code setMaxStackSize(1)}. */
    public static final RegistryObject<Item> SETTINGS_TOOL = ITEMS.register("settings_tool",
            () -> new ItemSettingsTool(new Item.Properties().stacksTo(1)));

    private static boolean registered;

    private CopyToolRegistration() { }

    /** Self-registration for this isolated worktree; the merge call is covered by the guard. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        CopyToolNetwork.register();
        modBus.addListener(CopyToolRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(SETTINGS_TOOL);
    }
}
