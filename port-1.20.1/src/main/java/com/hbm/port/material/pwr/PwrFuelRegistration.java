package com.hbm.port.material.pwr;

import com.hbm.port.HbmPort;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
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
 * Registration of the PWR fuel family from {@code ModItems}: the fresh {@code pwr_fuel} subtypes,
 * {@code pwr_fuel_hot} and {@code pwr_fuel_depleted}.
 *
 * <p>The 1.7.10 items were metadata items; the port registers one item per subtype
 * ({@code pwr_fuel_meu}, {@code pwr_fuel_hot_meu}, ...) and keeps the original ids, textures,
 * stack size of 64 and lack of a container item.</p>
 *
 * <p>Every item is placed in the tools and utilities tab, the closest equivalent of the original
 * control tab and the same choice as the ZIRNOX rod family.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class PwrFuelRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    public static final Map<String, RegistryObject<Item>> FRESH = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<Item>> HOT = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<Item>> DEPLETED = new LinkedHashMap<>();
    private static boolean registered;

    static {
        for (PwrFuel fuel : PwrFuels.ALL) {
            FRESH.put(fuel.item(), ITEMS.register(fuel.item(),
                    () -> new PwrFuelItem(new Item.Properties(), fuel)));
            HOT.put(fuel.hotItem(), ITEMS.register(fuel.hotItem(),
                    () -> new Item(new Item.Properties())));
            DEPLETED.put(fuel.depletedItem(), ITEMS.register(fuel.depletedItem(),
                    () -> new Item(new Item.Properties())));
        }
    }

    private PwrFuelRegistration() { }

    /**
     * Registers everything on the mod bus. Safe to call more than once, so HbmPort may call it
     * directly once the shared mod class is available for editing.
     */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(PwrFuelRegistration::addCreativeItems);
    }

    /**
     * {@code HbmPort.java} is frozen for this slice, so the required {@link #register(IEventBus)}
     * is invoked from the mod bus at construction time instead. This is the same point at which
     * {@code HbmPort}'s own constructor registers its deferred registers.
     */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static Item fresh(PwrFuel fuel) {
        return item(FRESH, fuel.item());
    }

    public static Item hot(PwrFuel fuel) {
        return item(HOT, fuel.hotItem());
    }

    public static Item depleted(PwrFuel fuel) {
        return item(DEPLETED, fuel.depletedItem());
    }

    /** Any registered PWR fuel item by its full item id. */
    public static Item item(String name) {
        Item item = item(FRESH, name);
        if (item == null) item = item(HOT, name);
        if (item == null) item = item(DEPLETED, name);
        return item;
    }

    private static Item item(Map<String, RegistryObject<Item>> map, String name) {
        RegistryObject<Item> object = map.get(name);
        return object == null ? null : object.get();
    }

    /** All three maps in registration order, for tests and for the reactor stage. */
    public static Map<String, RegistryObject<Item>> allItems() {
        Map<String, RegistryObject<Item>> all = new LinkedHashMap<>();
        all.putAll(FRESH);
        all.putAll(HOT);
        all.putAll(DEPLETED);
        return Collections.unmodifiableMap(all);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            FRESH.values().forEach(event::accept);
            HOT.values().forEach(event::accept);
            DEPLETED.values().forEach(event::accept);
        }
    }
}
