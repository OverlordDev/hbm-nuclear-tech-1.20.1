package com.hbm.port.weapon.mods;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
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
 * Registration of all sixty-five flattened {@code weapon_mod_*} items. The original packed them
 * into four metadata items ({@code weapon_mod_test}, {@code weapon_mod_generic},
 * {@code weapon_mod_special}, {@code weapon_mod_caliber}); the port keeps one plain stack-1 item
 * per enum constant with the original texture, name and tab placement.
 *
 * <p>{@code weapon_mod_test} had no creative tab in the original; generic, special and caliber
 * lived in the original weapon tab, mapped here to {@code CreativeModeTabs.COMBAT}.
 * {@code HbmPort} is merge-owned and not edited: {@link #onConstruct(FMLConstructModEvent)}
 * self-registers this slice through {@code @Mod.EventBusSubscriber}; a later explicit
 * {@code WeaponModRegistration.register(modBus)} call is harmless thanks to the guard.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class WeaponModRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static final List<RegistryObject<Item>> CREATIVE_ITEMS = new ArrayList<>();
    private static final List<String> IDS = new ArrayList<>();
    private static boolean registered;

    static {
        for (EnumModTest type : EnumModTest.values()) register(type.id(), false);
        for (EnumModGeneric type : EnumModGeneric.values()) register(type.id(), true);
        for (EnumModSpecial type : EnumModSpecial.values()) register(type.id(), true);
        for (EnumModCaliber type : EnumModCaliber.values()) register(type.id(), true);
    }

    private WeaponModRegistration() { }

    private static void register(String id, boolean creative) {
        RegistryObject<Item> item = ITEMS.register(id, () -> new Item(new Item.Properties().stacksTo(1)));
        ITEM_MAP.put(id, item);
        IDS.add(id);
        if (creative) CREATIVE_ITEMS.add(item);
    }

    /** Self-registration for this isolated worktree; the merge call is covered by the guard. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(WeaponModRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) CREATIVE_ITEMS.forEach(event::accept);
    }

    public static Item item(String id) {
        RegistryObject<Item> item = ITEM_MAP.get(id);
        return item == null ? null : item.get();
    }

    public static Item item(EnumModTest type) { return item(type.id()); }
    public static Item item(EnumModGeneric type) { return item(type.id()); }
    public static Item item(EnumModSpecial type) { return item(type.id()); }
    public static Item item(EnumModCaliber type) { return item(type.id()); }

    public static List<String> itemIds() { return List.copyOf(IDS); }

    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : CREATIVE_ITEMS) items.add(item.get());
        return items;
    }

    public static List<Item> allItems() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : ITEM_MAP.values()) items.add(item.get());
        return items;
    }
}
