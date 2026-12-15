package com.hbm.port.item.copytool;

import com.hbm.port.HbmPort;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the settings tool ({@code ModItems.settings_tool}, stack size 1, original
 * consumables tab; the port lists it with the other tools).
 *
 * <p>{@link HbmPort} calls {@link #register(IEventBus)} on the mod bus.</p>
 */
public final class CopyToolRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);

    /** {@code ModItems.settings_tool}: {@code setMaxStackSize(1)}. */
    public static final RegistryObject<Item> SETTINGS_TOOL = ITEMS.register("settings_tool",
            () -> new ItemSettingsTool(new Item.Properties().stacksTo(1)));

    private static boolean registered;

    private CopyToolRegistration() { }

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
