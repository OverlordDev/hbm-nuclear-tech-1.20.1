package com.hbm.port.material.armor;

import com.hbm.port.HbmPort;
import com.hbm.port.material.CobaltMaterials;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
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
 * Steel, titanium and cobalt armor from {@code ModItemsArmor}/{@code MainRegistry}.
 *
 * <p>Three {@link HbmArmorMaterial}s carry the original durability factor, defense per slot,
 * enchantability and repair ingot; the twelve {@link HbmArmorItem}s keep the original item and
 * armor layer textures and stack to one. The original sets were plain {@code ArmorFSB} pieces
 * with no configured effects, overlay, step sound or full-set bonus, so no FSB machinery is
 * ported (the omitted extra surface is documented in {@link HbmArmorItem}).</p>
 *
 * <p>HbmPort is not part of this slice, so the class attaches itself to the mod bus through
 * {@link Mod.EventBusSubscriber}. {@link #register(IEventBus)} stays idempotent in case the
 * central mod class starts calling it too.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ArmorRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static final Map<String, HbmArmorMaterial> MATERIALS = new LinkedHashMap<>();
    private static boolean registered;

    public static final HbmArmorMaterial STEEL = material("steel", 30, 5, () -> HbmPort.INGOT_STEEL.get());
    public static final HbmArmorMaterial TITANIUM = material("titanium", 25, 9, () -> HbmPort.INGOT_TITANIUM.get());
    public static final HbmArmorMaterial COBALT = material("cobalt", 70, 60,
            () -> CobaltMaterials.item("ingot_cobalt"));

    static {
        registerSet("steel", STEEL);
        registerSet("titanium", TITANIUM);
        registerSet("cobalt", COBALT);
    }

    private ArmorRegistration() { }

    /** Registers the armor on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(ArmorRegistration::addCreativeItems);
    }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    private static HbmArmorMaterial material(String name, int durabilityMultiplier, int enchantmentValue,
            Supplier<Item> repairItem) {
        HbmArmorMaterial material = new HbmArmorMaterial("hbm_" + name, durabilityMultiplier,
                defense(3, 8, 6, 3), enchantmentValue, SoundEvents.ARMOR_EQUIP_IRON, repairItem, 0F, 0F);
        MATERIALS.put(name, material);
        return material;
    }

    /** 1.7.10 order is helmet, chestplate, leggings, boots; 1.20.1 takes the same values per type. */
    private static Map<ArmorItem.Type, Integer> defense(int helmet, int chestplate, int leggings, int boots) {
        return Map.of(
                ArmorItem.Type.HELMET, helmet,
                ArmorItem.Type.CHESTPLATE, chestplate,
                ArmorItem.Type.LEGGINGS, leggings,
                ArmorItem.Type.BOOTS, boots);
    }

    private static void registerSet(String materialName, HbmArmorMaterial material) {
        String outer = "hbm:textures/armor/" + materialName + "_1.png";
        String inner = "hbm:textures/armor/" + materialName + "_2.png";
        registerPiece(materialName + "_helmet", material, ArmorItem.Type.HELMET, outer, inner);
        registerPiece(materialName + "_plate", material, ArmorItem.Type.CHESTPLATE, outer, inner);
        registerPiece(materialName + "_legs", material, ArmorItem.Type.LEGGINGS, outer, inner);
        registerPiece(materialName + "_boots", material, ArmorItem.Type.BOOTS, outer, inner);
    }

    private static void registerPiece(String name, HbmArmorMaterial material, ArmorItem.Type type, String outer,
            String inner) {
        ITEM_MAP.put(name, ITEMS.register(name,
                () -> new HbmArmorItem(material, type, outer, inner, new Item.Properties().stacksTo(1))));
    }

    public static Item item(String name) {
        RegistryObject<Item> item = ITEM_MAP.get(name);
        return item == null ? null : item.get();
    }

    public static HbmArmorMaterial material(String name) {
        return MATERIALS.get(name);
    }

    /** Everything this slice contributes to the combat tab; the listener and the game tests read this. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : ITEM_MAP.values()) items.add(item.get());
        return items;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) creativeItems().forEach(event::accept);
    }
}
