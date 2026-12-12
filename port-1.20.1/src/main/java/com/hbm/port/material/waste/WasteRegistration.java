package com.hbm.port.material.waste;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the nuclear waste items from {@code ModItems}.
 *
 * <p>1.7.10 stored each waste family in one metadata item:
 * {@code nuclear_waste_long(+_tiny,_depleted,_depleted_tiny)} with the five
 * {@link WasteLongClass} values and {@code nuclear_waste_short(+_tiny,_depleted,_depleted_tiny)}
 * with the eight {@link WasteShortClass} values, plus the three plain items
 * {@code nuclear_waste}, {@code nuclear_waste_tiny} and {@code billet_nuclear_waste}, plus the nine
 * {@code ItemDepletedFuel} wastes whose metadata 1 was the still-hot variant. The port registers one
 * item per value, so metadata 0 keeps the original id and metadata 1 becomes {@code <id>_hot}.</p>
 *
 * <p>HbmPort calls {@link #register(IEventBus)}; until that merge lands the call is chained from
 * {@code NuclearMaterials.register(IEventBus)}. The guard below keeps a double call harmless.</p>
 */
public final class WasteRegistration {
    public static final String NUCLEAR_WASTE = "nuclear_waste";
    public static final String NUCLEAR_WASTE_TINY = "nuclear_waste_tiny";
    public static final String BILLET_NUCLEAR_WASTE = "billet_nuclear_waste";

    /** The nine {@code ItemDepletedFuel} wastes, in {@code ModItems} declaration order. */
    public static final String[] DEPLETED_FUEL = {
            "waste_natural_uranium", "waste_uranium", "waste_thorium", "waste_mox", "waste_plutonium",
            "waste_u233", "waste_u235", "waste_schrabidium", "waste_zfb_mox"};

    /** Suffix appended to a depleted fuel id for the original metadata 1 (hot, needs cooling). */
    public static final String HOT_SUFFIX = "_hot";

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ALL = new LinkedHashMap<>();

    public static final Map<String, RegistryObject<Item>> BASE = new LinkedHashMap<>();
    public static final Map<WasteLongClass, RegistryObject<Item>> LONG = new EnumMap<>(WasteLongClass.class);
    public static final Map<WasteLongClass, RegistryObject<Item>> LONG_TINY = new EnumMap<>(WasteLongClass.class);
    public static final Map<WasteLongClass, RegistryObject<Item>> LONG_DEPLETED = new EnumMap<>(WasteLongClass.class);
    public static final Map<WasteLongClass, RegistryObject<Item>> LONG_DEPLETED_TINY = new EnumMap<>(WasteLongClass.class);
    public static final Map<WasteShortClass, RegistryObject<Item>> SHORT = new EnumMap<>(WasteShortClass.class);
    public static final Map<WasteShortClass, RegistryObject<Item>> SHORT_TINY = new EnumMap<>(WasteShortClass.class);
    public static final Map<WasteShortClass, RegistryObject<Item>> SHORT_DEPLETED = new EnumMap<>(WasteShortClass.class);
    public static final Map<WasteShortClass, RegistryObject<Item>> SHORT_DEPLETED_TINY = new EnumMap<>(WasteShortClass.class);
    /** Cold ({@code ItemDepletedFuel} metadata 0) wastes, keyed by their base id. */
    public static final Map<String, RegistryObject<Item>> DEPLETED_FUEL_COLD = new LinkedHashMap<>();
    /** Hot ({@code ItemDepletedFuel} metadata 1) wastes, keyed by their base id. */
    public static final Map<String, RegistryObject<Item>> DEPLETED_FUEL_HOT = new LinkedHashMap<>();

    static {
        BASE.put(NUCLEAR_WASTE, add(NUCLEAR_WASTE, () -> new NuclearWasteItem(new Item.Properties().stacksTo(64))));
        BASE.put(NUCLEAR_WASTE_TINY, add(NUCLEAR_WASTE_TINY, () -> new NuclearWasteItem(new Item.Properties().stacksTo(64))));
        BASE.put(BILLET_NUCLEAR_WASTE, add(BILLET_NUCLEAR_WASTE, () -> new Item(new Item.Properties().stacksTo(64))));

        for (WasteLongClass type : WasteLongClass.values()) {
            LONG.put(type, add("nuclear_waste_long_" + type.id(),
                    () -> new WasteLongItem(new Item.Properties().stacksTo(64), type)));
            LONG_TINY.put(type, add("nuclear_waste_long_tiny_" + type.id(),
                    () -> new WasteLongItem(new Item.Properties().stacksTo(64), type)));
            LONG_DEPLETED.put(type, add("nuclear_waste_long_depleted_" + type.id(),
                    () -> new WasteLongItem(new Item.Properties().stacksTo(64), type)));
            LONG_DEPLETED_TINY.put(type, add("nuclear_waste_long_depleted_tiny_" + type.id(),
                    () -> new WasteLongItem(new Item.Properties().stacksTo(64), type)));
        }
        for (WasteShortClass type : WasteShortClass.values()) {
            SHORT.put(type, add("nuclear_waste_short_" + type.id(),
                    () -> new WasteShortItem(new Item.Properties().stacksTo(64), type)));
            SHORT_TINY.put(type, add("nuclear_waste_short_tiny_" + type.id(),
                    () -> new WasteShortItem(new Item.Properties().stacksTo(64), type)));
            SHORT_DEPLETED.put(type, add("nuclear_waste_short_depleted_" + type.id(),
                    () -> new WasteShortItem(new Item.Properties().stacksTo(64), type)));
            SHORT_DEPLETED_TINY.put(type, add("nuclear_waste_short_depleted_tiny_" + type.id(),
                    () -> new WasteShortItem(new Item.Properties().stacksTo(64), type)));
        }
        for (String waste : DEPLETED_FUEL) {
            DEPLETED_FUEL_COLD.put(waste, add(waste,
                    () -> new DepletedFuelItem(new Item.Properties().stacksTo(64), false)));
            DEPLETED_FUEL_HOT.put(waste, add(waste + HOT_SUFFIX,
                    () -> new DepletedFuelItem(new Item.Properties().stacksTo(64), true)));
        }
    }

    private static boolean registered;

    private WasteRegistration() { }

    private static RegistryObject<Item> add(String name, Supplier<Item> supplier) {
        RegistryObject<Item> object = ITEMS.register(name, supplier);
        ALL.put(name, object);
        return object;
    }

    /** Registers every waste item on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(WasteRegistration::addCreativeItems);
    }

    public static Item item(String name) {
        RegistryObject<Item> object = ALL.get(name);
        return object == null ? null : object.get();
    }

    public static Item longWaste(WasteLongClass type) { return LONG.get(type).get(); }
    public static Item longWasteTiny(WasteLongClass type) { return LONG_TINY.get(type).get(); }
    public static Item longWasteDepleted(WasteLongClass type) { return LONG_DEPLETED.get(type).get(); }
    public static Item longWasteDepletedTiny(WasteLongClass type) { return LONG_DEPLETED_TINY.get(type).get(); }
    public static Item shortWaste(WasteShortClass type) { return SHORT.get(type).get(); }
    public static Item shortWasteTiny(WasteShortClass type) { return SHORT_TINY.get(type).get(); }
    public static Item shortWasteDepleted(WasteShortClass type) { return SHORT_DEPLETED.get(type).get(); }
    public static Item shortWasteDepletedTiny(WasteShortClass type) { return SHORT_DEPLETED_TINY.get(type).get(); }

    public static Item depletedFuel(String base) { return DEPLETED_FUEL_COLD.get(base).get(); }
    public static Item depletedFuelHot(String base) { return DEPLETED_FUEL_HOT.get(base).get(); }

    /** Every registered waste item, in registration order. */
    public static Map<String, RegistryObject<Item>> allItems() {
        return Collections.unmodifiableMap(ALL);
    }

    /** The nine hot variants, for the original metadata 1 item colour. */
    public static Item[] hotItems() {
        return DEPLETED_FUEL_HOT.values().stream().map(RegistryObject::get).toArray(Item[]::new);
    }

    /** The 73 item ids of this slice: 52 class items, 3 plain items and 18 depleted-fuel values. */
    public static List<String> itemIds() {
        return Collections.unmodifiableList(new ArrayList<>(ALL.keySet()));
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) ITEMS.getEntries().forEach(event::accept);
    }
}
