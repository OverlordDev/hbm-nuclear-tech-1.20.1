package com.hbm.port.material.armor.mask;

import com.hbm.port.HbmPort;
import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import com.hbm.port.material.armor.HbmArmorMaterial;
import com.hbm.port.material.missing2.MissingItems2Registration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The mask helmets and filters missing from the port: the {@code ArmorGasMask} variants
 * {@code gas_mask_m65} (rad 0.095, SAND), {@code gas_mask_mono} (half mask, blacklist
 * GAS_LUNG/GAS_BLISTERING/BACTERIA) and {@code gas_mask_olde} (no registry entries at all beyond
 * the blistering blacklist), the rag masks on {@code HBM_RAGS} (150, {1,1,1,1}, 0, repair
 * {@code rag} which is not ported yet, so no repair item), {@code asbestos_helmet} on
 * {@code HBM_ASBESTOS} (20, {1,4,3,1}, 5, repair {@code asbestos_cloth}, SAND+LIGHT, rad 0) and
 * the four {@code ItemFilter} variants. All gas masks keep the original vanilla-iron stats.
 *
 * <p>Already registered elsewhere and upgraded in place: {@code gas_mask} and
 * {@code gas_mask_filter} ({@code HazmatRegistration}) and the four {@code ArmorHazmatMask}
 * helmets gain the filter slot here. There is no {@code hazmat_mask} or {@code asbestos_mask}
 * item id in the original; {@code attachment_mask} is an armor mod, not a helmet, and stays
 * unported with {@code ArmorModHandler}.</p>
 *
 * <p>HbmPort must not be edited in this slice, so {@code ArmorRegistration.register} calls
 * {@link #register(IEventBus)}; the guard keeps a later direct call harmless.</p>
 */
public final class MaskRegistration {
    /** {@code HazmatRegistry.registerHazmat(ModItems.gas_mask_m65, 0.095)}. */
    public static final double M65_RESISTANCE = 0.095D;

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static final Map<String, HbmArmorMaterial> MATERIALS = new LinkedHashMap<>();
    private static boolean registered;

    /** {@code MainRegistry.aMatAsbestos}, repair {@code ModItems.asbestos_cloth}. */
    public static final HbmArmorMaterial ASBESTOS = material("asbestos", 20, 5, defense(1, 4, 3, 1),
            () -> MissingItems2Registration.item("asbestos_cloth"));
    /** {@code ModItemsArmor}'s {@code HBM_RAGS}; its {@code rag} repair item is not ported yet. */
    public static final HbmArmorMaterial RAGS = material("rags", 150, 0, defense(1, 1, 1, 1),
            () -> com.hbm.port.item.miscitems.MiscItemsRegistration.item("rag"));

    private static final Set<HazardClass> BLISTERING_BLACKLIST = Set.of(HazardClass.GAS_BLISTERING);

    static {
        gasMask("gas_mask_m65", M65_RESISTANCE, Set.of(HazardClass.SAND), BLISTERING_BLACKLIST);
        gasMask("gas_mask_olde", 0D, Set.of(), BLISTERING_BLACKLIST);
        gasMask("gas_mask_mono", 0D, Set.of(), Set.of(
                HazardClass.GAS_LUNG, HazardClass.GAS_BLISTERING, HazardClass.BACTERIA));
        plain("mask_rag", RAGS, "rag_damp", Set.of(HazardClass.PARTICLE_COARSE));
        plain("mask_piss", RAGS, "rag_piss", Set.of(HazardClass.PARTICLE_COARSE, HazardClass.GAS_LUNG));
        plain("asbestos_helmet", ASBESTOS, "asbestos_1", Set.of(HazardClass.SAND, HazardClass.LIGHT));
        filter("gas_mask_filter_mono", Set.of(HazardClass.PARTICLE_COARSE, HazardClass.GAS_MONOXIDE));
        filter("gas_mask_filter_combo", Set.of(HazardClass.PARTICLE_COARSE, HazardClass.PARTICLE_FINE,
                HazardClass.GAS_LUNG, HazardClass.GAS_BLISTERING, HazardClass.BACTERIA, HazardClass.GAS_MONOXIDE));
        filter("gas_mask_filter_rag", Set.of(HazardClass.PARTICLE_COARSE));
        filter("gas_mask_filter_piss", Set.of(HazardClass.PARTICLE_COARSE, HazardClass.GAS_LUNG));
    }

    private MaskRegistration() { }

    /** Registers the items on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(MaskRegistration::addCreativeItems);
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

    private static void gasMask(String name, double rad, Set<HazardClass> base, Set<HazardClass> blacklist) {
        ITEM_MAP.put(name, ITEMS.register(name,
                () -> new GasMaskArmorItem(ArmorMaterials.IRON, rad, base, blacklist)));
    }

    private static void plain(String name, HbmArmorMaterial material, String texture, Set<HazardClass> hazards) {
        ITEM_MAP.put(name, ITEMS.register(name,
                () -> new PlainMaskItem(material, "hbm:textures/armor/" + texture + ".png", hazards)));
    }

    private static void filter(String name, Set<HazardClass> hazards) {
        ITEM_MAP.put(name, ITEMS.register(name, () -> new MaskFilterItem(hazards)));
    }

    public static Item item(String name) {
        RegistryObject<Item> item = ITEM_MAP.get(name);
        return item == null ? null : item.get();
    }

    public static HbmArmorMaterial material(String name) {
        return MATERIALS.get(name);
    }

    /** Everything this slice contributes; the creative listener and the game tests read this. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : ITEM_MAP.values()) items.add(item.get());
        return items;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) creativeItems().forEach(event::accept);
    }
}
