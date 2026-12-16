package com.hbm.port.item.armorfood;

import com.hbm.port.HbmPort;
import com.hbm.port.item.loot2.DrinkItem;
import com.hbm.port.material.armor.ArmorAbilities;
import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import com.hbm.port.material.armor.ArmorSetRegistration;
import com.hbm.port.material.armor.HbmArmorItem;
import com.hbm.port.material.armor.HbmArmorMaterial;
import com.hbm.port.material.armor.mask.PlainMaskItem;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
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
 * The remaining original armor sets, armor pieces, armor mods, consumables, meds, food,
 * crayons, pages and RTTY handheld items from {@code ModItems}/{@code ModItemsArmor}.
 *
 * <p>Armor sets carry the exact original material values: schrabidium 100 factor / 50 enchant
 * / ingot_schrabidium repair with Haste III, Strength III, Jump Boost II and Speed III; starmetal
 * 150 / 100 / ingot_starmetal with no effects; CMB 60 / 50 / ingot_combine_steel with Speed III,
 * Haste III and Strength V; DNT 3 / 0 / ingot_dineutronium with defense 1/1/1/1 and no effects.
 * The separate full-set {@code HazmatRegistry} coefficients are on {@link HazmatArmorItem}:
 * schrabidium 3.0, starmetal 1.0, CMB 1.3; schrabidium's helmet carries the original eight
 * hazard classes. Item ids, textures, models, lang fragments, recipes and creative tabs are
 * listed in {@code merge/armorfood1/NOTES.md}.</p>
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: this class self-registers from
 * {@link FMLConstructModEvent} through {@code @Mod.EventBusSubscriber} and also exposes the
 * guarded {@link #register(IEventBus)} entry point for the merge call.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ArmorFoodRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static boolean registered;

    private static final HazardClass[] FULL_PACKAGE = {
            HazardClass.PARTICLE_COARSE, HazardClass.PARTICLE_FINE, HazardClass.GAS_LUNG,
            HazardClass.BACTERIA, HazardClass.GAS_BLISTERING, HazardClass.GAS_MONOXIDE,
            HazardClass.LIGHT, HazardClass.SAND};

    /** {@code MainRegistry.aMatSchrab}: 100 factor, {3,8,6,3}, enchant 50, repair ingot_schrabidium. */
    public static final HbmArmorMaterial SCHRABIDIUM_MATERIAL = material("schrabidium", 100, 50, 3, 8, 6, 3,
            () -> registryItem("hbm:ingot_schrabidium"));
    /** {@code MainRegistry.aMatStarmetal}: 150 factor, {3,8,6,3}, enchant 100, repair ingot_starmetal. */
    public static final HbmArmorMaterial STARMETAL_MATERIAL = material("starmetal", 150, 100, 3, 8, 6, 3,
            () -> registryItem("hbm:ingot_starmetal"));
    /** {@code MainRegistry.aMatCMB}: 60 factor, {3,8,6,3}, enchant 50, repair ingot_combine_steel. */
    public static final HbmArmorMaterial CMB_MATERIAL = material("cmb", 60, 50, 3, 8, 6, 3,
            () -> registryItem("hbm:ingot_combine_steel"));
    /** {@code aMatDNT}: 3 factor, {1,1,1,1}, enchant 0, repair ingot_dineutronium. */
    public static final HbmArmorMaterial DNT_MATERIAL = material("dnt", 3, 0, 1, 1, 1, 1,
            () -> registryItem("hbm:ingot_dineutronium"));
    /** Vanilla 1.7.10 {@code ArmorMaterial.IRON} used by goggles, ash glasses and Mask of Infamy. */
    public static final HbmArmorMaterial IRON_MATERIAL = new HbmArmorMaterial("hbm_iron", 15,
            defense(2, 6, 5, 2), 9, SoundEvents.ARMOR_EQUIP_IRON, () -> Items.IRON_INGOT, 0F, 0F);

    /** Schrabidium full-set effects shared by all four pieces (chest copy drives the tick). */
    public static final ArmorAbilities SCHRABIDIUM_ABILITIES = ArmorAbilities.builder()
            .addEffect(MobEffects.DIG_SPEED, 20, 2)
            .addEffect(MobEffects.DAMAGE_BOOST, 20, 2)
            .addEffect(MobEffects.JUMP, 20, 1)
            .addEffect(MobEffects.MOVEMENT_SPEED, 20, 2)
            .build();
    /** Schrabidium helmet additionally carries the original eight ArmorRegistry hazard classes. */
    public static final ArmorAbilities SCHRABIDIUM_HELMET_ABILITIES = ArmorAbilities.builder()
            .addEffect(MobEffects.DIG_SPEED, 20, 2)
            .addEffect(MobEffects.DAMAGE_BOOST, 20, 2)
            .addEffect(MobEffects.JUMP, 20, 1)
            .addEffect(MobEffects.MOVEMENT_SPEED, 20, 2)
            .setHazardClass(FULL_PACKAGE)
            .build();
    public static final ArmorAbilities STARMETAL_ABILITIES = ArmorAbilities.NONE;
    /** CMB: Speed III 20/2, Haste III 20/2, Strength V 20/4. */
    public static final ArmorAbilities CMB_ABILITIES = ArmorAbilities.builder()
            .addEffect(MobEffects.MOVEMENT_SPEED, 20, 2)
            .addEffect(MobEffects.DIG_SPEED, 20, 2)
            .addEffect(MobEffects.DAMAGE_BOOST, 20, 4)
            .build();
    public static final ArmorAbilities DNT_ABILITIES = ArmorAbilities.NONE;

    /** {@code HazmatRegistry} full-set coefficients. */
    public static final double SCHRABIDIUM_HAZMAT = 3.0D;
    public static final double STARMETAL_HAZMAT = 1.0D;
    public static final double CMB_HAZMAT = 1.3D;

    private static final String[] CRAYON_ORDER = {"black", "red", "green", "brown", "blue", "purple", "cyan",
            "silver", "gray", "pink", "lime", "yellow", "lightblue", "magenta", "orange", "white"};
    private static final int[] CRAYON_DYE_COLORS = {1973019, 11743532, 3887386, 5320730, 2437522, 8073150,
            2651799, 11250603, 4408131, 14188952, 4312372, 14602026, 6719955, 12801229, 15435844, 15790320};
    public static final Map<String, Integer> CRAYON_COLORS;

    static {
        Map<String, Integer> colors = new LinkedHashMap<>();
        for (int i = 0; i < CRAYON_ORDER.length; i++) colors.put("crayon_" + CRAYON_ORDER[i], CRAYON_DYE_COLORS[i]);
        CRAYON_COLORS = Collections.unmodifiableMap(colors);

        /* Armor sets. */
        registerSet("schrabidium", SCHRABIDIUM_MATERIAL, SCHRABIDIUM_HAZMAT);
        registerSet("starmetal", STARMETAL_MATERIAL, STARMETAL_HAZMAT);
        registerSet("cmb", CMB_MATERIAL, CMB_HAZMAT);
        registerSet("dnt", DNT_MATERIAL, 0D);
        /* Armor pieces. */
        register("goggles", () -> new PlainMaskItem(IRON_MATERIAL, "hbm:textures/models/Goggles.png",
                Set.of(HazardClass.LIGHT, HazardClass.SAND)));
        register("ashglasses", () -> new PlainMaskItem(IRON_MATERIAL, "hbm:textures/models/Goggles.png",
                Set.of(HazardClass.LIGHT, HazardClass.SAND)));
        register("mask_of_infamy", () -> new PlainMaskItem(IRON_MATERIAL,
                "hbm:textures/armor/MaskOfInfamy.png", Set.of()));
        register("nossy_hat", NossyHatItem::new);
        register("no9", No9ArmorItem::new);
        /* Armor mods. */
        register("armor_polish", ArmorPolishItem::new);
        register("bandaid", BandaidItem::new);
        register("wd40", Wd40Item::new);
        register("back_tesla", BackTeslaItem::new);
        register("ballistic_gauntlet", BallisticGauntletItem::new);
        register("shackles", ShacklesItem::new);
        register("night_vision", NightVisionItem::new);
        register("armor_battery", () -> new ArmorBatteryItem(1.25D));
        register("armor_battery_mk2", () -> new ArmorBatteryItem(1.5D));
        register("armor_battery_mk3", () -> new ArmorBatteryItem(2.0D));
        register("bottled_cloud", BottledCloudItem::new);
        register("defuser_gold", DefuserGoldItem::new);
        /* Drinks and meds. */
        registerDrink(new DrinkItem.Spec("bottle_cherry", "bottle_empty", "cap_nuka", true, 6F, 5F,
                List.of(fx(MobEffects.MOVEMENT_SPEED, 30, 0), fx(MobEffects.JUMP, 30, 2)),
                List.of("Now with severe radiation poisoning in every seventh bottle!")));
        registerDrink(new DrinkItem.Spec("bottle2_korl", "bottle2_empty", "cap_korl", true, 6F, 0F,
                List.of(fx(MobEffects.MOVEMENT_SPEED, 30, 1), fx(MobEffects.DIG_SPEED, 30, 2),
                        fx(MobEffects.DAMAGE_BOOST, 30, 2)),
                List.of("Contains actual orange juice!")));
        registerDrink(new DrinkItem.Spec("bottle2_fritz", "bottle2_empty", "cap_fritz", true, 6F, 0F,
                List.of(fx(MobEffects.MOVEMENT_SPEED, 30, 1), fx(MobEffects.DAMAGE_RESISTANCE, 30, 2),
                        fx(MobEffects.JUMP, 30, 2)),
                List.of("moremore caffeine")));
        registerDrink(new DrinkItem.Spec("can_mug", "can_empty", "ring_pull", false, 0F, 0F,
                List.of(fx(MobEffects.DAMAGE_RESISTANCE, 180, 2), fx(MobEffects.REGENERATION, 60, 2)),
                List.of()));
        registerDrink(new DrinkItem.Spec("coffee", null, null, false, 10F, 0F,
                List.of(fx(MobEffects.MOVEMENT_SPEED, 60, 2)), List.of()));
        registerDrink(new DrinkItem.Spec("coffee_radium", null, null, false, 10F, 500F,
                List.of(fx(MobEffects.MOVEMENT_SPEED, 60, 2)), List.of()));
        register("med_schizophrenia", MedSchizophreniaItem::new);
        register("xanax", XanaxItem::new);
        register("fmn", FmnItem::new);
        register("five_htp", FiveHtpItem::new);
        register("plan_c", PlanCItem::new);
        register("battery_potatos", BatteryPotatosItem::new);
        /* Food and special consumables. */
        register("chocolate_milk", ChocolateMilkItem::new);
        register("bomb_waffle", BombWaffleItem::new);
        register("peas", PeasItem::new);
        register("pancake", PancakeItem::new);
        register("bdcl", BdclItem::new);
        register("flask_infusion_shield", FlaskItem::new);
        for (int tier = 0; tier < 3; tier++) {
            final int t = tier;
            String suffix = tier == 0 ? "" : "_" + tier;
            register("apple_lead" + suffix, () -> new AppleItem(true, t));
            register("apple_schrabidium" + suffix, () -> new AppleItem(false, t));
            register("tem_flakes" + suffix, () -> new TemFlakesItem(t));
        }
        register("marshmallow", () -> new Item(new Item.Properties().stacksTo(1)));
        register("marshmallow_roasted", () -> new Item(new Item.Properties().stacksTo(1)));
        for (String color : CRAYON_ORDER) {
            register("crayon_" + color, () -> new Item(new Item.Properties().stacksTo(64)
                    .food(new FoodProperties.Builder().nutrition(3).saturationMod(0.6F).alwaysEat().build())));
        }
        for (int i = 1; i <= 8; i++) {
            register("page_of_" + i, () -> new Item(new Item.Properties().stacksTo(1)));
        }
        register("rtty_designator", RttyDesignatorItem::new);
        register("rtty_pager", RttyPagerItem::new);
    }

    private ArmorFoodRegistration() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    /** Explicit entry point; guarded so HbmPort or a merge call can invoke it again safely. */
    public static synchronized void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        ArmorFoodNetwork.register();
        modBus.addListener(ArmorFoodRegistration::addCreativeItems);
    }

    private static void register(String id, Supplier<Item> supplier) {
        ITEM_MAP.put(id, ITEMS.register(id, supplier));
    }

    private static void registerDrink(DrinkItem.Spec spec) {
        register(spec.id(), () -> new DrinkItem(spec));
    }

    private static DrinkItem.Effect fx(MobEffect effect, int seconds, int amplifier) {
        return new DrinkItem.Effect(effect, seconds * 20, amplifier);
    }

    private static HbmArmorMaterial material(String name, int factor, int enchant, int helmet, int chest,
            int legs, int boots, Supplier<Item> repair) {
        return new HbmArmorMaterial("hbm_" + name, factor, defense(helmet, chest, legs, boots), enchant,
                SoundEvents.ARMOR_EQUIP_IRON, repair, 0F, 0F);
    }

    private static Map<ArmorItem.Type, Integer> defense(int helmet, int chestplate, int leggings, int boots) {
        return Map.of(ArmorItem.Type.HELMET, helmet, ArmorItem.Type.CHESTPLATE, chestplate,
                ArmorItem.Type.LEGGINGS, leggings, ArmorItem.Type.BOOTS, boots);
    }

    private static Item registryItem(String id) {
        ResourceLocation key = new ResourceLocation(id);
        Item item = BuiltInRegistries.ITEM.get(key);
        return item == null ? Items.AIR : item;
    }

    private static void registerSet(String prefix, HbmArmorMaterial material, double hazmat) {
        ArmorItem.Type[] types = {ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE,
                ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS};
        String[] pieces = {"helmet", "plate", "legs", "boots"};
        String outer = "hbm:textures/armor/" + prefix + "_1.png";
        String inner = "hbm:textures/armor/" + prefix + "_2.png";
        for (int i = 0; i < types.length; i++) {
            final ArmorItem.Type type = types[i];
            final String id = prefix + "_" + pieces[i];
            ArmorAbilities abilities = ArmorAbilities.NONE;
            if (prefix.equals("schrabidium")) {
                abilities = type == ArmorItem.Type.HELMET ? SCHRABIDIUM_HELMET_ABILITIES : SCHRABIDIUM_ABILITIES;
            } else if (prefix.equals("cmb")) {
                abilities = CMB_ABILITIES;
            }
            final ArmorAbilities chosen = abilities;
            if (hazmat > 0D) {
                register(id, () -> new HazmatArmorItem(material, type, outer, inner, chosen, hazmat));
            } else {
                register(id, () -> new HbmArmorItem(material, type, outer, inner, chosen,
                        new Item.Properties().stacksTo(1)));
            }
        }
    }

    /** The registered item for an id of this slice, or {@code null} outside it. */
    public static Item item(String id) {
        RegistryObject<Item> object = ITEM_MAP.get(id);
        return object == null ? null : object.get();
    }

    /** All ids registered by this slice, in registration order. */
    public static List<String> ids() {
        return List.copyOf(ITEM_MAP.keySet());
    }

    private static final List<String> COMBAT_IDS = List.of(
            "schrabidium_helmet", "schrabidium_plate", "schrabidium_legs", "schrabidium_boots",
            "starmetal_helmet", "starmetal_plate", "starmetal_legs", "starmetal_boots",
            "cmb_helmet", "cmb_plate", "cmb_legs", "cmb_boots",
            "dnt_helmet", "dnt_plate", "dnt_legs", "dnt_boots",
            "goggles", "ashglasses", "mask_of_infamy", "nossy_hat", "no9",
            "armor_polish", "bandaid", "wd40", "back_tesla", "ballistic_gauntlet", "shackles",
            "night_vision", "armor_battery", "armor_battery_mk2", "armor_battery_mk3",
            "bottled_cloud", "defuser_gold");

    private static final List<String> FOOD_IDS = List.of(
            "bottle_cherry", "bottle2_korl", "bottle2_fritz", "can_mug", "coffee", "coffee_radium",
            "med_schizophrenia", "xanax", "fmn", "five_htp", "plan_c",
            "chocolate_milk", "bomb_waffle", "peas", "pancake", "bdcl", "flask_infusion_shield",
            "apple_lead", "apple_lead_1", "apple_lead_2",
            "apple_schrabidium", "apple_schrabidium_1", "apple_schrabidium_2",
            "tem_flakes", "tem_flakes_1", "tem_flakes_2", "marshmallow", "marshmallow_roasted");

    private static final List<String> TOOL_IDS = List.of("battery_potatos", "rtty_designator", "rtty_pager");

    private static List<String> ingredientIds() {
        return List.copyOf(CRAYON_COLORS.keySet());
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) accept(event, COMBAT_IDS);
        else if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) accept(event, FOOD_IDS);
        else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) accept(event, TOOL_IDS);
        else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) accept(event, ingredientIds());
    }

    private static void accept(BuildCreativeModeTabContentsEvent event, List<String> ids) {
        for (String id : ids) {
            RegistryObject<Item> object = ITEM_MAP.get(id);
            if (object != null) event.accept(object);
        }
    }

    /** Visible ids per creative tab, for the game tests. */
    public static List<Item> creativeItems(String tab) {
        List<String> ids = switch (tab) {
            case "combat" -> COMBAT_IDS;
            case "food" -> FOOD_IDS;
            case "tools" -> TOOL_IDS;
            case "ingredients" -> ingredientIds();
            default -> List.of();
        };
        List<Item> items = new ArrayList<>();
        for (String id : ids) items.add(item(id));
        return items;
    }
}
