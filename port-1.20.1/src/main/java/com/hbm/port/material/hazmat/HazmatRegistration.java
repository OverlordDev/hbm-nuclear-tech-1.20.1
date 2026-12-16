package com.hbm.port.material.hazmat;

import com.hbm.port.HbmPort;
import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import com.hbm.port.material.armor.HbmArmorMaterial;
import com.hbm.port.material.armor.mask.MaskFilterItem;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Hazmat cloths, the PaA plate, the gas mask pair and the hazmat, red, grey and PaA suits from
 * {@code ModItems}/{@code ModItemsArmor} and {@code MainRegistry}.
 *
 * <p>The four armour materials keep the original 1.7.10 numbers: 60 durability factor with
 * {2, 5, 4, 1} defense and enchantment 5 for the three cloth suits, 75 with {3, 8, 6, 3} and
 * enchantment 25 for PaA. Repair items are the original cloths and {@code plate_paa}. The
 * material is {@link HbmArmorMaterial}, the same port used by steel/titanium/cobalt, so the
 * per-type durability factors stay identical to the old {@code maxDamageArray}.</p>
 *
 * <p>1.7.10 registered the radiation protection separately in {@code HazmatRegistry}: full-set
 * coefficients 0.6 (hazmat), 1.0 (red), 2.0 (grey) and 1.7 (PaA), multiplied by the registry's
 * helmet 0.2, chest 0.4, legs 0.3 and boots 0.1 shares; the gas mask is a flat 0.07. Both the
 * per-item {@link HazmatProtection#getRadiationResistance()} and
 * {@link #getRadiationResistance(ItemStack)} carry those values; the radiation slice sums the
 * four worn pieces into the original {@code 10^-resistance} contamination multiplier.</p>
 *
 * <p>HbmPort must not be edited in this slice, so {@code ArmorRegistration.register} calls
 * {@link #register(IEventBus)} the same way {@code WelderRegistration} chains
 * {@code WeldedPlateRegistration}.</p>
 */
public final class HazmatRegistration {
    /** {@code HazmatRegistry.hazYellow}, full-set coefficient. */
    public static final double HAZMAT_RESISTANCE = 0.6D;
    /** {@code HazmatRegistry.hazRed}. */
    public static final double RED_RESISTANCE = 1.0D;
    /** {@code HazmatRegistry.hazGray}. */
    public static final double GREY_RESISTANCE = 2.0D;
    /** {@code HazmatRegistry.paa}. */
    public static final double PAA_RESISTANCE = 1.7D;
    /** {@code HazmatRegistry.registerHazmat(ModItems.gas_mask, 0.07)}. */
    public static final double GAS_MASK_RESISTANCE = 0.07D;

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static final Map<String, HbmArmorMaterial> MATERIALS = new LinkedHashMap<>();
    private static boolean registered;

    public static final HbmArmorMaterial HAZMAT = material("hazmat", 60, 5, defense(2, 5, 4, 1),
            () -> item("hazmat_cloth"));
    public static final HbmArmorMaterial HAZMAT_RED = material("hazmat_red", 60, 5, defense(2, 5, 4, 1),
            () -> item("hazmat_cloth_red"));
    public static final HbmArmorMaterial HAZMAT_GREY = material("hazmat_grey", 60, 5, defense(2, 5, 4, 1),
            () -> item("hazmat_cloth_grey"));
    public static final HbmArmorMaterial PAA = material("paa", 75, 25, defense(3, 8, 6, 3),
            () -> item("plate_paa"));

    private static final String HAZMAT_OUTER = "hbm:textures/armor/hazmat_1.png";
    private static final String HAZMAT_INNER = "hbm:textures/armor/hazmat_2.png";
    private static final String RED_OUTER = "hbm:textures/armor/hazmat_1_red.png";
    private static final String RED_INNER = "hbm:textures/armor/hazmat_2_red.png";
    private static final String GREY_OUTER = "hbm:textures/armor/hazmat_1_grey.png";
    private static final String GREY_INNER = "hbm:textures/armor/hazmat_2_grey.png";
    private static final String PAA_OUTER = "hbm:textures/armor/hazmat_paa_1.png";
    private static final String PAA_INNER = "hbm:textures/armor/hazmat_paa_2.png";

    static {
        ITEM_MAP.put("hazmat_cloth", ITEMS.register("hazmat_cloth", () -> new Item(new Item.Properties())));
        ITEM_MAP.put("hazmat_cloth_red", ITEMS.register("hazmat_cloth_red", () -> new Item(new Item.Properties())));
        ITEM_MAP.put("hazmat_cloth_grey", ITEMS.register("hazmat_cloth_grey", () -> new Item(new Item.Properties())));
        ITEM_MAP.put("plate_paa", ITEMS.register("plate_paa",
                () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON))));
        ITEM_MAP.put("gas_mask", ITEMS.register("gas_mask", () -> new HazmatGasMaskItem(GAS_MASK_RESISTANCE)));
        ITEM_MAP.put("gas_mask_filter", ITEMS.register("gas_mask_filter",
                () -> new MaskFilterItem(Set.of(HazardClass.PARTICLE_COARSE, HazardClass.PARTICLE_FINE,
                        HazardClass.GAS_LUNG, HazardClass.GAS_BLISTERING, HazardClass.BACTERIA))));

        set(new String[]{"hazmat_helmet", "hazmat_plate", "hazmat_legs", "hazmat_boots"},
                HAZMAT, HAZMAT_OUTER, HAZMAT_INNER, HAZMAT_RESISTANCE, Set.of(HazardClass.SAND));
        set(new String[]{"hazmat_helmet_red", "hazmat_plate_red", "hazmat_legs_red", "hazmat_boots_red"},
                HAZMAT_RED, RED_OUTER, RED_INNER, RED_RESISTANCE, Set.of(HazardClass.SAND));
        set(new String[]{"hazmat_helmet_grey", "hazmat_plate_grey", "hazmat_legs_grey", "hazmat_boots_grey"},
                HAZMAT_GREY, GREY_OUTER, GREY_INNER, GREY_RESISTANCE, Set.of(HazardClass.SAND));
        set(new String[]{"hazmat_paa_helmet", "hazmat_paa_plate", "hazmat_paa_legs", "hazmat_paa_boots"},
                PAA, PAA_OUTER, PAA_INNER, PAA_RESISTANCE, Set.of(HazardClass.LIGHT, HazardClass.SAND));
    }

    private HazmatRegistration() { }

    /** Registers the items on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(HazmatRegistration::addCreativeItems);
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

    private static void set(String[] names, HbmArmorMaterial material, String outer, String inner,
            double fullSetResistance, Set<HazardClass> helmetHazards) {
        piece(names[0], material, ArmorItem.Type.HELMET, outer, inner, fullSetResistance, helmetHazards);
        piece(names[1], material, ArmorItem.Type.CHESTPLATE, outer, inner, fullSetResistance, helmetHazards);
        piece(names[2], material, ArmorItem.Type.LEGGINGS, outer, inner, fullSetResistance, helmetHazards);
        piece(names[3], material, ArmorItem.Type.BOOTS, outer, inner, fullSetResistance, helmetHazards);
    }

    private static void piece(String name, HbmArmorMaterial material, ArmorItem.Type type, String outer,
            String inner, double fullSetResistance, Set<HazardClass> helmetHazards) {
        ITEM_MAP.put(name, ITEMS.register(name,
                () -> new HazmatArmorItem(material, type, outer, inner, fullSetResistance, helmetHazards)));
    }

    public static Item item(String name) {
        RegistryObject<Item> item = ITEM_MAP.get(name);
        return item == null ? null : item.get();
    }

    public static HbmArmorMaterial material(String name) {
        return MATERIALS.get(name);
    }

    /** The per-piece radiation value, or zero for anything that is not hazmat gear. */
    public static double getRadiationResistance(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0D;
        if (stack.getItem() instanceof HazmatProtection protection) return protection.getRadiationResistance();
        if (com.hbm.port.armor.ArmorModHandler.hasMods(stack)) {
            net.minecraft.world.item.ItemStack cladding =
                    com.hbm.port.armor.ArmorModHandler.pryMod(stack, com.hbm.port.armor.ArmorModHandler.cladding);
            if (cladding != null && cladding.getItem() instanceof com.hbm.port.item.miscitems.RadCladdingItem rad) {
                return rad.rad;
            }
        }
        return 0D;
    }

    /** Everything this slice contributes; the two creative listeners and the game tests read this. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : ITEM_MAP.values()) items.add(item.get());
        return items;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            for (String name : new String[]{
                    "hazmat_helmet", "hazmat_plate", "hazmat_legs", "hazmat_boots",
                    "hazmat_helmet_red", "hazmat_plate_red", "hazmat_legs_red", "hazmat_boots_red",
                    "hazmat_helmet_grey", "hazmat_plate_grey", "hazmat_legs_grey", "hazmat_boots_grey",
                    "hazmat_paa_helmet", "hazmat_paa_plate", "hazmat_paa_legs", "hazmat_paa_boots",
                    "gas_mask", "gas_mask_filter"}) {
                event.accept(item(name));
            }
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            for (String name : new String[]{"hazmat_cloth", "hazmat_cloth_red", "hazmat_cloth_grey", "plate_paa"}) {
                event.accept(item(name));
            }
        }
    }
}
