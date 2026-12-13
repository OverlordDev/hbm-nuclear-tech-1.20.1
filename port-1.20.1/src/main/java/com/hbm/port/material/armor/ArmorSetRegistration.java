package com.hbm.port.material.armor;

import com.hbm.port.HbmPort;
import com.hbm.port.material.ExtraMaterialsRegistration;
import com.hbm.port.material.hazmat.HazmatRegistration;
import com.hbm.port.material.missing.MissingItemsRegistration;
import com.hbm.port.material.zirc.ZirconiumRegistration;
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
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The remaining 1.7.10 armor sets whose defense, durability, enchantability and repair item can
 * be reproduced from {@code MainRegistry} and {@code ModItemsArmor} without adding a material item
 * that the port does not have.
 *
 * <p>Every set is a plain {@link HbmArmorItem}: it keeps the original item id and the exact
 * {@code ArmorFSB.getArmorTexture} path of every piece, including the unusual ones (bismuth plate
 * {@code starmetal_2}, bismuth legs {@code starmetal_1}, liquidator helmet
 * {@code liquidator_helmet}). Durability is the original material factor times the vanilla 1.7.10
 * per-type factors (helmet 11, chestplate 16, leggings 15, boots 13), enchantability and defense
 * are the original enum values, and toughness and knockback resistance stay zero because 1.7.10
 * armor had neither.</p>
 *
 * <p>Abilities that sat above the material stats are not reproduced: PaA haste and its deliberate
 * missing helmet, security's lack of any FSB extra, bismuth's potion effects and dash, the
 * liquidator's knockback/speed attributes, hazmat blur and gas-mask filters, and the diesel suit's
 * fuel tank, potion effects, reinforced chest, thermal sight and VATS. The armor point, durability,
 * toughness, enchantability and repair values are untouched by those omissions.</p>
 *
 * <p>{@link ArmorRegistration#register(IEventBus)} chains this class because HbmPort must not be
 * edited in this slice; the guard keeps the call idempotent.</p>
 */
public final class ArmorSetRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static final Map<String, HbmArmorMaterial> MATERIALS = new LinkedHashMap<>();
    private static boolean registered;

    /** {@code MainRegistry.aMatPaa}, reuse of the exact numbers already used by the hazmat PaA suit. */
    public static final HbmArmorMaterial PAA = material("paa", 75, 25, defense(3, 8, 6, 3),
            () -> HazmatRegistration.item("plate_paa"));
    /** {@code MainRegistry.aMatSecurity}, repair {@code ModItems.plate_kevlar}. */
    public static final HbmArmorMaterial SECURITY = material("security", 100, 15, defense(3, 8, 6, 3),
            () -> MissingItemsRegistration.item("plate_kevlar"));
    /** {@code MainRegistry.aMatBismuth}, repair {@code ModItems.plate_bismuth}. */
    public static final HbmArmorMaterial BISMUTH = material("bismuth", 100, 100, defense(3, 8, 6, 3),
            () -> ExtraMaterialsRegistration.item("plate_bismuth"));
    /** {@code ModItemsArmor}'s local {@code aMatLiquidator}, repair {@code ModItems.plate_lead}. */
    public static final HbmArmorMaterial LIQUIDATOR = material("liquidator", 750, 10, defense(3, 8, 6, 3),
            () -> HbmPort.PLATE_LEAD.get());
    /** {@code ModItemsArmor}'s local {@code aMatDiesel}, repair {@code ModItems.plate_copper}. */
    public static final HbmArmorMaterial DIESELSUIT = material("dieselsuit", 150, 0, defense(3, 8, 6, 3),
            () -> HbmPort.PLATE_COPPER.get());
    /** {@code MainRegistry.aMatAlloy}; the original never set {@code customCraftingMaterial}. */
    public static final HbmArmorMaterial ALLOY = material("alloy", 40, 12, defense(3, 8, 6, 3), null);
    /** Vanilla 1.7.10 {@code ArmorMaterial.CHAIN}; the original used it without a repair material. */
    public static final HbmArmorMaterial ROBES = material("robes", 15, 12, defense(2, 5, 4, 1), null);
    /** {@code ModItemsArmor}'s local {@code aMatZirconium}, repair {@code ModItems.ingot_zirconium}. */
    public static final HbmArmorMaterial ZIRCONIUM = material("zirconium", 1000, 1000, defense(2, 5, 3, 1),
            () -> ZirconiumRegistration.item("ingot_zirconium"));

    static {
        registerPieces(PAA, List.of(
                piece("paa_plate", ArmorItem.Type.CHESTPLATE, "paa_1"),
                piece("paa_legs", ArmorItem.Type.LEGGINGS, "paa_2"),
                piece("paa_boots", ArmorItem.Type.BOOTS, "paa_1")));
        registerPieces(SECURITY, List.of(
                piece("security_helmet", ArmorItem.Type.HELMET, "security_1"),
                piece("security_plate", ArmorItem.Type.CHESTPLATE, "security_1"),
                piece("security_legs", ArmorItem.Type.LEGGINGS, "security_2"),
                piece("security_boots", ArmorItem.Type.BOOTS, "security_1")));
        registerPieces(BISMUTH, List.of(
                piece("bismuth_helmet", ArmorItem.Type.HELMET, "starmetal_1"),
                piece("bismuth_plate", ArmorItem.Type.CHESTPLATE, "starmetal_2"),
                piece("bismuth_legs", ArmorItem.Type.LEGGINGS, "starmetal_1"),
                piece("bismuth_boots", ArmorItem.Type.BOOTS, "starmetal_1")));
        registerPieces(LIQUIDATOR, List.of(
                piece("liquidator_helmet", ArmorItem.Type.HELMET, "liquidator_helmet"),
                piece("liquidator_plate", ArmorItem.Type.CHESTPLATE, "liquidator_1"),
                piece("liquidator_legs", ArmorItem.Type.LEGGINGS, "liquidator_2"),
                piece("liquidator_boots", ArmorItem.Type.BOOTS, "liquidator_1")));
        registerPieces(DIESELSUIT, List.of(
                piece("dieselsuit_helmet", ArmorItem.Type.HELMET, "starmetal_1"),
                piece("dieselsuit_plate", ArmorItem.Type.CHESTPLATE, "starmetal_1"),
                piece("dieselsuit_legs", ArmorItem.Type.LEGGINGS, "starmetal_2"),
                piece("dieselsuit_boots", ArmorItem.Type.BOOTS, "starmetal_1")));
        registerPieces(ALLOY, List.of(
                piece("alloy_helmet", ArmorItem.Type.HELMET, "alloy_1"),
                piece("alloy_plate", ArmorItem.Type.CHESTPLATE, "alloy_1"),
                piece("alloy_legs", ArmorItem.Type.LEGGINGS, "alloy_2"),
                piece("alloy_boots", ArmorItem.Type.BOOTS, "alloy_1")));
        registerPieces(ROBES, List.of(
                piece("robes_helmet", ArmorItem.Type.HELMET, "robes_1"),
                piece("robes_plate", ArmorItem.Type.CHESTPLATE, "robes_1"),
                piece("robes_legs", ArmorItem.Type.LEGGINGS, "robes_2"),
                piece("robes_boots", ArmorItem.Type.BOOTS, "robes_1")));
        registerPieces(ZIRCONIUM, List.of(
                piece("zirconium_legs", ArmorItem.Type.LEGGINGS, "zirconium_2")));
    }

    private record Piece(String name, ArmorItem.Type type, String texture) { }

    private ArmorSetRegistration() { }

    /** Registers the items on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(ArmorSetRegistration::addCreativeItems);
    }

    private static HbmArmorMaterial material(String name, int durabilityMultiplier, int enchantmentValue,
            Map<ArmorItem.Type, Integer> defense, Supplier<Item> repairItem) {
        HbmArmorMaterial material = new HbmArmorMaterial("hbm_" + name, durabilityMultiplier, defense,
                enchantmentValue, SoundEvents.ARMOR_EQUIP_IRON, repairItem, 0F, 0F);
        MATERIALS.put(name, material);
        return material;
    }

    /** 1.7.10 order is helmet, chestplate, leggings, boots. */
    private static Map<ArmorItem.Type, Integer> defense(int helmet, int chestplate, int leggings, int boots) {
        return Map.of(
                ArmorItem.Type.HELMET, helmet,
                ArmorItem.Type.CHESTPLATE, chestplate,
                ArmorItem.Type.LEGGINGS, leggings,
                ArmorItem.Type.BOOTS, boots);
    }

    private static Piece piece(String name, ArmorItem.Type type, String texture) {
        return new Piece(name, type, texture);
    }

    private static void registerPieces(HbmArmorMaterial material, List<Piece> pieces) {
        for (Piece piece : pieces) {
            String texture = "hbm:textures/armor/" + piece.texture + ".png";
            ITEM_MAP.put(piece.name, ITEMS.register(piece.name,
                    () -> new HbmArmorItem(material, piece.type, texture, new Item.Properties().stacksTo(1))));
        }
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
