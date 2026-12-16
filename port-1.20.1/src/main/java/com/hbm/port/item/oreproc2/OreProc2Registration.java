package com.hbm.port.item.oreproc2;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The plain items the remaining ore-processing recipes were blocked on:
 * {@code ingot_euphemium} and {@code nugget_euphemium} (1.7.10
 * {@code ItemCustomLore} at epic rarity, parts tab), {@code ingot_schraranium}
 * ({@code ItemSchraranium}; only its LBSM nikonium display swap is dropped, LBSM
 * defaults off), {@code ingot_u238m2} ({@code ItemUnstable(350, 200)} with a null
 * creative tab; the held-timer nuke explosion and the meta display names are not
 * ported), {@code schrabidium_hammer} ({@code WeaponSpecial} on the schrabidium
 * hammer material, stack 1, no creative tab; the weapon stats are not ported),
 * {@code nuclear_waste_vitrified} ({@code ItemNuclearWaste}; the custom
 * dropped-entity lifespan is not ported, as with the port's other waste items)
 * and {@code ash_fullerene} (the {@code FULLERENE} variant of
 * {@code ModItems.powder_ash}, flattened like the port's other ash items; its
 * texture is the original {@code powder_ash.fullerene.png}). All other stack
 * sizes are the original default of 64.
 *
 * <p>{@link HbmPort} calls {@link #register(IEventBus)} on the mod bus.</p>
 */
public final class OreProc2Registration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static boolean registered;

    static {
        registerPlain("ingot_euphemium", new Item.Properties().rarity(Rarity.EPIC));
        registerPlain("nugget_euphemium", new Item.Properties().rarity(Rarity.EPIC));
        registerPlain("ingot_schraranium", new Item.Properties());
        registerPlain("ingot_u238m2", new Item.Properties());
        registerPlain("schrabidium_hammer", new Item.Properties().stacksTo(1));
        registerPlain("nuclear_waste_vitrified", new Item.Properties());
        registerPlain("ash_fullerene", new Item.Properties());
    }

    private OreProc2Registration() { }

    private static void registerPlain(String id, Item.Properties properties) {
        ITEM_MAP.put(id, ITEMS.register(id, () -> new Item(properties)));
    }

    /** Registers the oreproc2 items on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(OreProc2Registration::addCreativeItems);
    }

    /** The item for an oreproc2 id, falling back to a plain registry lookup. */
    public static Item item(String id) {
        RegistryObject<Item> item = ITEM_MAP.get(id);
        if (item != null) return item.get();
        return BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, id));
    }

    /** All seven item ids registered by this slice, in registration order. */
    public static List<String> ids() { return List.copyOf(ITEM_MAP.keySet()); }

    /** Everything this slice puts in a creative tab, in registration order. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        for (Map.Entry<String, RegistryObject<Item>> entry : ITEM_MAP.entrySet()) {
            if (!entry.getKey().equals("ingot_u238m2") && !entry.getKey().equals("schrabidium_hammer")) {
                items.add(entry.getValue().get());
            }
        }
        return items;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) creativeItems().forEach(event::accept);
    }
}
