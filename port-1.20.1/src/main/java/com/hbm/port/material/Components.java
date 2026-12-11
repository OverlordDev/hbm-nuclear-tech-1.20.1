package com.hbm.port.material;

import com.hbm.port.HbmPort;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Simple crafting components from ModItems; currently the polymer insulator plate. */
public final class Components {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    public static final RegistryObject<Item> PLATE_POLYMER = ITEMS.register("plate_polymer", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> PLATE_IRON = ITEMS.register("plate_iron", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> TANK_STEEL = ITEMS.register("tank_steel", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> GEAR_LARGE = ITEMS.register("gear_large", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> GEAR_LARGE_STEEL = ITEMS.register("gear_large_steel", () -> new Item(new Item.Properties()));

    private Components() { }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener(Components::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) event.accept(PLATE_POLYMER);
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) event.accept(PLATE_IRON);
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) event.accept(TANK_STEEL);
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) event.accept(GEAR_LARGE);
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) event.accept(GEAR_LARGE_STEEL);
    }
}
