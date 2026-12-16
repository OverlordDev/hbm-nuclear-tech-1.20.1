package com.hbm.port.item;

import com.hbm.port.HbmPort;
import com.hbm.port.item.ItemStamp.StampType;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Port of the stamp items from ModItems; durabilities and texture names are taken from the original
 * registrations. The burner press uses the FLAT, PLATE, WIRE and CIRCUIT families; every original
 * material tier (stone, iron, steel, titanium, obsidian, desh) now has all four stamps. Desh uses
 * the original durability 0, which is unbreakable in both 1.7.10 and 1.20.1. The C357/C44/C9/C50
 * ammo stamps are registered by the loot2 slice; the printing stamps stay unported because their
 * machine/output is missing.
 */
public final class HbmStamps {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static final List<StampSpec> SPECS = new ArrayList<>();

    /** Original registration values: item id, {@code setMaxDamage} value and {@link StampType}. */
    public record StampSpec(String id, int durability, StampType type) { }

    public static final RegistryObject<Item> STAMP_STONE_FLAT = stamp("stamp_stone_flat", 32, StampType.FLAT);
    public static final RegistryObject<Item> STAMP_STONE_PLATE = stamp("stamp_stone_plate", 32, StampType.PLATE);
    public static final RegistryObject<Item> STAMP_STONE_WIRE = stamp("stamp_stone_wire", 32, StampType.WIRE);
    public static final RegistryObject<Item> STAMP_STONE_CIRCUIT = stamp("stamp_stone_circuit", 32, StampType.CIRCUIT);
    public static final RegistryObject<Item> STAMP_IRON_FLAT = stamp("stamp_iron_flat", 64, StampType.FLAT);
    public static final RegistryObject<Item> STAMP_IRON_PLATE = stamp("stamp_iron_plate", 64, StampType.PLATE);
    public static final RegistryObject<Item> STAMP_IRON_WIRE = stamp("stamp_iron_wire", 64, StampType.WIRE);
    public static final RegistryObject<Item> STAMP_IRON_CIRCUIT = stamp("stamp_iron_circuit", 64, StampType.CIRCUIT);
    public static final RegistryObject<Item> STAMP_STEEL_FLAT = stamp("stamp_steel_flat", 192, StampType.FLAT);
    public static final RegistryObject<Item> STAMP_STEEL_PLATE = stamp("stamp_steel_plate", 192, StampType.PLATE);
    public static final RegistryObject<Item> STAMP_STEEL_WIRE = stamp("stamp_steel_wire", 192, StampType.WIRE);
    public static final RegistryObject<Item> STAMP_STEEL_CIRCUIT = stamp("stamp_steel_circuit", 192, StampType.CIRCUIT);
    public static final RegistryObject<Item> STAMP_TITANIUM_FLAT = stamp("stamp_titanium_flat", 256, StampType.FLAT);
    public static final RegistryObject<Item> STAMP_TITANIUM_PLATE = stamp("stamp_titanium_plate", 256, StampType.PLATE);
    public static final RegistryObject<Item> STAMP_TITANIUM_WIRE = stamp("stamp_titanium_wire", 256, StampType.WIRE);
    public static final RegistryObject<Item> STAMP_TITANIUM_CIRCUIT = stamp("stamp_titanium_circuit", 256, StampType.CIRCUIT);
    public static final RegistryObject<Item> STAMP_OBSIDIAN_FLAT = stamp("stamp_obsidian_flat", 512, StampType.FLAT);
    public static final RegistryObject<Item> STAMP_OBSIDIAN_PLATE = stamp("stamp_obsidian_plate", 512, StampType.PLATE);
    public static final RegistryObject<Item> STAMP_OBSIDIAN_WIRE = stamp("stamp_obsidian_wire", 512, StampType.WIRE);
    public static final RegistryObject<Item> STAMP_OBSIDIAN_CIRCUIT = stamp("stamp_obsidian_circuit", 512, StampType.CIRCUIT);
    public static final RegistryObject<Item> STAMP_DESH_FLAT = stamp("stamp_desh_flat", 0, StampType.FLAT);
    public static final RegistryObject<Item> STAMP_DESH_PLATE = stamp("stamp_desh_plate", 0, StampType.PLATE);
    public static final RegistryObject<Item> STAMP_DESH_WIRE = stamp("stamp_desh_wire", 0, StampType.WIRE);
    public static final RegistryObject<Item> STAMP_DESH_CIRCUIT = stamp("stamp_desh_circuit", 0, StampType.CIRCUIT);

    private HbmStamps() { }

    private static RegistryObject<Item> stamp(String name, int durability, StampType type) {
        RegistryObject<Item> item = ITEMS.register(name,
                () -> new ItemStamp(new Item.Properties().stacksTo(1).durability(durability), type));
        SPECS.add(new StampSpec(name, durability, type));
        ITEM_MAP.put(name, item);
        return item;
    }

    public static Item item(String id) {
        RegistryObject<Item> item = ITEM_MAP.get(id);
        return item == null ? null : item.get();
    }

    /** The original registration table, used by the stamp game test. */
    public static List<StampSpec> specs() {
        return List.copyOf(SPECS);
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
