package com.hbm.port.material.parts;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
 * Basic parts chain from 1.7.10: fine and dense wires, copper/tungsten coils, the ring coil and the motor.
 *
 * <p>1.7.10 kept wires in two metadata items; the port follows the existing {@code <shape>_<material>}
 * naming and registers one item per material and shape. All items sit in the ingredients tab, the closest
 * equivalent of the original parts tab, and keep the default stack size of 64.</p>
 *
 * <p>The class subscribes to the mod bus so the chain works without editing {@link HbmPort}; adding a
 * {@code PartsRegistration.register(modBus)} call there later is safe because registration is idempotent.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class PartsRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static final List<WireDef> WIRES = new ArrayList<>();
    private static final String[] COMPONENTS = {"coil_copper", "coil_copper_torus", "coil_tungsten", "motor"};
    private static boolean registered;

    private record WireDef(RegistryObject<Item> item, WireMaterial material, boolean tinted) { }

    static {
        for (WireMaterial material : WireMaterial.values()) {
            if (material.fineTexture() != null) registerWire("wire_fine_" + material.itemName(), material, material.fineTinted());
            if (material.denseTexture() != null) registerWire("wire_dense_" + material.itemName(), material, material.denseTinted());
        }
        for (String name : COMPONENTS) ITEM_MAP.put(name, ITEMS.register(name, () -> new Item(new Item.Properties())));
    }

    private PartsRegistration() { }

    /** Registers the parts chain on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(PartsRegistration::addCreativeItems);
    }

    /** Loads the chain when the mod is constructed; {@link FMLJavaModLoadingContext} is bound to this mod here. */
    @SubscribeEvent
    public static void onConstructMod(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    private static void registerWire(String name, WireMaterial material, boolean tinted) {
        RegistryObject<Item> item = ITEMS.register(name, () -> new Item(new Item.Properties()));
        WIRES.add(new WireDef(item, material, tinted));
        ITEM_MAP.put(name, item);
    }

    public static Item item(String name) {
        RegistryObject<Item> item = ITEM_MAP.get(name);
        return item == null ? null : item.get();
    }

    /**
     * Layer colour of a wire item, mirroring {@code ItemAutogen.getColorFromItemStack}: {@code moltenColor}
     * for the generated grey sprites and plain white for the shipped per-material overrides.
     */
    public static int tint(ItemStack stack, int layer) {
        if (stack.isEmpty()) return 0xFFFFFF;
        for (WireDef wire : WIRES) {
            if (wire.item().get() == stack.getItem()) return wire.tinted() ? wire.material().moltenColor() : 0xFFFFFF;
        }
        return 0xFFFFFF;
    }

    public static Item[] wireItems() {
        Item[] items = new Item[WIRES.size()];
        for (int i = 0; i < WIRES.size(); i++) items[i] = WIRES.get(i).item().get();
        return items;
    }

    /** Everything this slice contributes to the creative screen; the listener and the game tests read this. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        for (WireDef wire : WIRES) items.add(wire.item().get());
        for (String name : COMPONENTS) items.add(item(name));
        return items;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) creativeItems().forEach(event::accept);
    }
}
