package com.hbm.port.material.zirnox;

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
 * Registration of the ZIRNOX rod family from {@code ModItems} and {@code ItemZirnoxRod}.
 *
 * <p>This class owns the {@link #register(IEventBus)} entry point and also self-registers on
 * {@link FMLConstructModEvent}, because {@code HbmPort} is not part of this change. The call is
 * idempotent, so a later explicit {@code ZirnoxRodRegistration.register(modBus)} is harmless.</p>
 *
 * <p>Stack sizes and containers are the original ones: empty rod 64 with no container, tritium
 * rod 1 with the empty rod as container, every full fuel rod 1 without a container (the original
 * {@code ItemZirnoxRod} sets none), and every depleted rod 64 with the empty rod as container.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ZirnoxRodRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);

    public static final RegistryObject<Item> ROD_ZIRNOX_EMPTY = ITEMS.register(ZirnoxFuels.EMPTY_ROD,
            () -> new Item(new Item.Properties().stacksTo(64)));
    public static final RegistryObject<Item> ROD_ZIRNOX_TRITIUM = ITEMS.register(ZirnoxFuels.TRITIUM_ROD,
            () -> new Item(new Item.Properties().stacksTo(1).craftRemainder(ROD_ZIRNOX_EMPTY.get())));
    public static final Map<String, RegistryObject<Item>> FUEL_RODS = new LinkedHashMap<>();
    public static final Map<String, RegistryObject<Item>> DEPLETED_RODS = new LinkedHashMap<>();
    private static boolean registered;

    static {
        for (ZirnoxFuel fuel : ZirnoxFuels.ALL) {
            FUEL_RODS.put(fuel.item(), ITEMS.register(fuel.item(),
                    () -> new ZirnoxRodItem(new Item.Properties().stacksTo(1), fuel)));
        }
        for (ZirnoxFuel fuel : ZirnoxFuels.ALL) {
            if (fuel.breeding()) continue;
            String name = fuel.outputItem();
            DEPLETED_RODS.put(name, ITEMS.register(name,
                    () -> new Item(new Item.Properties().stacksTo(64).craftRemainder(ROD_ZIRNOX_EMPTY.get()))));
        }
    }

    private ZirnoxRodRegistration() { }

    public static Item item(String name) {
        if (name.equals(ZirnoxFuels.EMPTY_ROD)) return ROD_ZIRNOX_EMPTY.get();
        if (name.equals(ZirnoxFuels.TRITIUM_ROD)) return ROD_ZIRNOX_TRITIUM.get();
        RegistryObject<Item> rod = FUEL_RODS.get(name);
        if (rod == null) rod = DEPLETED_RODS.get(name);
        return rod == null ? null : rod.get();
    }

    /** Registers everything on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(ZirnoxRodRegistration::addCreativeItems);
    }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) ITEMS.getEntries().forEach(event::accept);
    }

    /** Both rod maps, for tests and for the reactor stage. */
    public static Map<String, RegistryObject<Item>> rodItems() {
        Map<String, RegistryObject<Item>> all = new LinkedHashMap<>();
        all.put(ZirnoxFuels.EMPTY_ROD, ROD_ZIRNOX_EMPTY);
        all.put(ZirnoxFuels.TRITIUM_ROD, ROD_ZIRNOX_TRITIUM);
        all.putAll(FUEL_RODS);
        all.putAll(DEPLETED_RODS);
        return Collections.unmodifiableMap(all);
    }
}
