package com.hbm.port.item;

import com.hbm.port.HbmPort;
import com.hbm.port.item.ItemStamp.StampType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Port of the stamp items from ModItems; durabilities are taken from the original registrations. */
public final class HbmStamps {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);

    public static final RegistryObject<Item> STAMP_STONE_FLAT = stamp("stamp_stone_flat", 32, StampType.FLAT);
    public static final RegistryObject<Item> STAMP_STONE_PLATE = stamp("stamp_stone_plate", 32, StampType.PLATE);
    public static final RegistryObject<Item> STAMP_IRON_FLAT = stamp("stamp_iron_flat", 64, StampType.FLAT);
    public static final RegistryObject<Item> STAMP_IRON_PLATE = stamp("stamp_iron_plate", 64, StampType.PLATE);
    public static final RegistryObject<Item> STAMP_STEEL_FLAT = stamp("stamp_steel_flat", 192, StampType.FLAT);
    public static final RegistryObject<Item> STAMP_STEEL_PLATE = stamp("stamp_steel_plate", 192, StampType.PLATE);
    public static final RegistryObject<Item> STAMP_TITANIUM_FLAT = stamp("stamp_titanium_flat", 256, StampType.FLAT);
    public static final RegistryObject<Item> STAMP_TITANIUM_PLATE = stamp("stamp_titanium_plate", 256, StampType.PLATE);
    public static final RegistryObject<Item> STAMP_OBSIDIAN_FLAT = stamp("stamp_obsidian_flat", 512, StampType.FLAT);
    public static final RegistryObject<Item> STAMP_OBSIDIAN_PLATE = stamp("stamp_obsidian_plate", 512, StampType.PLATE);

    private HbmStamps() { }

    private static RegistryObject<Item> stamp(String name, int durability, StampType type) {
        return ITEMS.register(name, () -> new ItemStamp(new Item.Properties().stacksTo(1).durability(durability), type));
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener(HbmStamps::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            ITEMS.getEntries().forEach(event::accept);
        }
    }
}
