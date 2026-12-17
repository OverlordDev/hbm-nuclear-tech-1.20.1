package com.hbm.port.item.rebar;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The rebar placer item and its menu. */
public final class RebarPlacerRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    public static final RegistryObject<Item> REBAR_PLACER = ITEMS.register("rebar_placer", RebarPlacerItem::new);
    public static final RegistryObject<MenuType<RebarPlacerMenu>> MENU = MENUS.register("rebar_placer",
            () -> IForgeMenuType.create((id, inv, buf) -> RebarPlacerMenu.fromNetwork(RebarPlacerRegistration.MENU.get(), id, inv, buf)));
    private static boolean registered;

    private RebarPlacerRegistration() { }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        ITEMS.register(bus);
        MENUS.register(bus);
        bus.addListener(RebarPlacerRegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(REBAR_PLACER.get());
    }

    @Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Client {
        private Client() { }

        @SubscribeEvent
        public static void setup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> MenuScreens.register(RebarPlacerRegistration.MENU.get(), RebarPlacerScreen::new));
        }
    }
}
