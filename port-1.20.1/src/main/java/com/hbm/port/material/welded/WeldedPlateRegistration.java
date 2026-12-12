package com.hbm.port.material.welded;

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
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The six welded plate items of {@code ModItems.plate_welded}. They follow the port's
 * {@code <shape>_<material>} naming, keep the default stack size of 64, sit in the ingredients tab
 * and share the original {@code plate_welded.png} sprite with a per-material {@code moltenColor}
 * tint.
 *
 * <p>HbmPort does not know this slice; {@link com.hbm.port.machine.welder.WelderRegistration}
 * forwards the mod bus here, so both halves use one entry point.</p>
 */
public final class WeldedPlateRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static final List<TintDef> TINTS = new ArrayList<>();
    private static boolean registered;

    private record TintDef(RegistryObject<Item> item, int colour) { }

    static {
        for (WeldedPlateMaterial material : WeldedPlateMaterial.values()) {
            RegistryObject<Item> item = ITEMS.register(material.id(), () -> new Item(new Item.Properties()));
            ITEM_MAP.put(material.id(), item);
            TINTS.add(new TintDef(item, material.moltenColor()));
        }
    }

    private WeldedPlateRegistration() { }

    /** Registers the welded plates on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(WeldedPlateRegistration::addCreativeItems);
    }

    public static Item item(String id) {
        RegistryObject<Item> item = ITEM_MAP.get(id);
        return item == null ? null : item.get();
    }

    public static Item item(WeldedPlateMaterial material) { return item(material.id()); }

    /** Item colour of the shared welded plate sprite, mirroring {@code ItemAutogen}. */
    public static int tint(ItemStack stack, int layer) {
        if (stack.isEmpty()) return 0xFFFFFF;
        for (TintDef tint : TINTS) {
            if (tint.item().get() == stack.getItem()) return tint.colour();
        }
        return 0xFFFFFF;
    }

    public static Item[] colourItems() {
        Item[] items = new Item[TINTS.size()];
        for (int i = 0; i < TINTS.size(); i++) items[i] = TINTS.get(i).item().get();
        return items;
    }

    /** Everything this slice contributes to the creative screen; the game tests read this. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : ITEM_MAP.values()) items.add(item.get());
        return items;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) creativeItems().forEach(event::accept);
    }
}
