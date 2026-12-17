package com.hbm.port.item.ammobag;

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

/** The ammo bag, the infinite ammo bag and the casing bag with their menus. */
public final class AmmoBagRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    public static final RegistryObject<Item> AMMO_BAG = ITEMS.register("ammo_bag", () -> new AmmoBagItem(false));
    public static final RegistryObject<Item> AMMO_BAG_INFINITE = ITEMS.register("ammo_bag_infinite", () -> new AmmoBagItem(true));
    public static final RegistryObject<Item> CASING_BAG = ITEMS.register("casing_bag", CasingBagItem::new);
    public static final RegistryObject<MenuType<BagMenu>> AMMO_MENU = MENUS.register("ammo_bag",
            () -> IForgeMenuType.create((id, inv, buf) -> BagMenu.ammoFromNetwork(AmmoBagRegistration.AMMO_MENU.get(), id, inv, buf)));
    public static final RegistryObject<MenuType<BagMenu>> CASING_MENU = MENUS.register("casing_bag",
            () -> IForgeMenuType.create((id, inv, buf) -> BagMenu.casingFromNetwork(AmmoBagRegistration.CASING_MENU.get(), id, inv, buf)));

    private static boolean registered;

    private AmmoBagRegistration() { }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        ITEMS.register(bus);
        MENUS.register(bus);
        bus.addListener(AmmoBagRegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.COMBAT) return;
        event.accept(AMMO_BAG.get());
        event.accept(AMMO_BAG_INFINITE.get());
        event.accept(CASING_BAG.get());
    }

    @Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Client {
        private Client() { }

        @SubscribeEvent
        public static void setup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                MenuScreens.register(AMMO_MENU.get(), BagScreen::new);
                MenuScreens.register(CASING_MENU.get(), BagScreen::new);
            });
        }
    }
}
