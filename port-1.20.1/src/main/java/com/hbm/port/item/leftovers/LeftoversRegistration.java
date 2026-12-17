package com.hbm.port.item.leftovers;

import com.hbm.port.HbmPort;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The last loose items of the original item list: meltdown tool, reactor sensor and the rigged star blaster cell. */
public final class LeftoversRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);

    public static final RegistryObject<Item> MELTDOWN_TOOL = ITEMS.register("meltdown_tool", MeltdownToolItem::new);
    public static final RegistryObject<Item> REACTOR_SENSOR = ITEMS.register("reactor_sensor", ReactorSensorItem::new);
    /** Plain item: the original only ever checks for it in the inventory (hazard system, not ported). */
    public static final RegistryObject<Item> REACHER = ITEMS.register("reacher", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> WEAPONIZED_STARBLASTER_CELL = ITEMS.register("weaponized_starblaster_cell", WeaponizedCellItem::new);

    private static boolean registered;

    private LeftoversRegistration() { }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        ITEMS.register(bus);
        bus.addListener(LeftoversRegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(MELTDOWN_TOOL.get());
            event.accept(REACTOR_SENSOR.get());
            event.accept(REACHER.get());
        }
        if (event.getTabKey() == CreativeModeTabs.COMBAT) event.accept(WEAPONIZED_STARBLASTER_CELL.get());
    }
}
