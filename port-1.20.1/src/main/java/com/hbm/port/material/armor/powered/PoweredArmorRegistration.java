package com.hbm.port.material.armor.powered;

import com.hbm.port.HbmPort;
import com.hbm.port.material.armor.ArmorAbilities;
import com.hbm.port.material.armor.ArmorRegistration;
import com.hbm.port.material.armor.HbmArmorMaterial;
import com.hbm.port.material.missing2.MissingItems2Registration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The 1.7.10 {@code ArmorFSBPowered} family of {@code ModItemsArmor}, at the original ids, values
 * and textures: T-51b, Steel Ranger (AJR), AJR Power Armor (AJRO), Remnants (RPA),
 * NCR Ranger (NCRPA), Lunar Cybernetic (BJ) including the winged {@code bj_plate_jetpack}, M1TTY
 * environment suit, HEV Mark IV, Fau and DNT Nano Suit, plus the steam suit ({@code ArmorDesh})
 * and the {@code hev_battery} charger.
 *
 * <p>Every electric set keeps the constructor values exactly:
 * {@code maxPower / chargeRate / consumption / drain}. The steamsuit is the one non-electric
 * member; it is {@link DeshArmorItem} with the original {@code 64_000 / 500 / 50 / 1} steam tank.
 * Armor materials are the original {@code 150} durability factor, {@code {3, 8, 6, 3}} defense,
 * enchantment 0 (environment suit 10) and the original armor plating repair item.</p>
 *
 * <p>No original recipe is ported: every powered armor recipe needs an ingredient outside this
 * port (gas mask M65, starmetal armor/block, red/black keys, chainsteel, singularities,
 * polonium, ancient scrap), so the electric sets are creative-only. The four steam suit recipes
 * use only registered items and are ported as JSON; see {@code merge/poweredarmor/NOTES.md}.</p>
 *
 * <p>{@link ArmorRegistration#register(IEventBus)} chains this class because HbmPort must not be
 * edited in this slice; the guard keeps the call idempotent.</p>
 */
public final class PoweredArmorRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static final Map<String, PoweredArmorSet> SETS = new LinkedHashMap<>();
    private static boolean registered;

    private static final ArmorAbilities.HazardClass[] FULL_PACKAGE = {
            ArmorAbilities.HazardClass.PARTICLE_COARSE, ArmorAbilities.HazardClass.PARTICLE_FINE,
            ArmorAbilities.HazardClass.GAS_LUNG, ArmorAbilities.HazardClass.BACTERIA,
            ArmorAbilities.HazardClass.GAS_BLISTERING, ArmorAbilities.HazardClass.GAS_MONOXIDE,
            ArmorAbilities.HazardClass.LIGHT, ArmorAbilities.HazardClass.SAND};
    private static final ArmorAbilities.HazardClass[] FULL_NO_LIGHT = {
            ArmorAbilities.HazardClass.PARTICLE_COARSE, ArmorAbilities.HazardClass.PARTICLE_FINE,
            ArmorAbilities.HazardClass.GAS_LUNG, ArmorAbilities.HazardClass.BACTERIA,
            ArmorAbilities.HazardClass.GAS_BLISTERING, ArmorAbilities.HazardClass.GAS_MONOXIDE,
            ArmorAbilities.HazardClass.SAND};

    public static final HbmArmorMaterial T51_MATERIAL = material("t51", 0,
            () -> MissingItems2Registration.item("plate_armor_titanium"));
    public static final HbmArmorMaterial AJR_MATERIAL = material("ajr", 0,
            () -> MissingItems2Registration.item("plate_armor_ajr"));
    public static final HbmArmorMaterial BJ_MATERIAL = material("bj", 0,
            () -> MissingItems2Registration.item("plate_armor_lunar"));
    public static final HbmArmorMaterial ENV_MATERIAL = material("envsuit", 10,
            () -> MissingItems2Registration.item("plate_armor_hev"));
    public static final HbmArmorMaterial HEV_MATERIAL = material("hev", 0,
            () -> MissingItems2Registration.item("plate_armor_hev"));
    public static final HbmArmorMaterial FAU_MATERIAL = material("fau", 0,
            () -> MissingItems2Registration.item("plate_armor_fau"));
    public static final HbmArmorMaterial DNS_MATERIAL = material("dns", 0,
            () -> MissingItems2Registration.item("plate_armor_dnt"));
    public static final HbmArmorMaterial DESH_MATERIAL = material("desh", 0,
            () -> MissingItems2Registration.item("ingot_desh"));

    public static final PoweredArmorSet T51 = set("t51", T51_MATERIAL, 1_000_000L, 10_000L, 1_000L, 5L,
            packageSet(ArmorAbilities.builder()
                    .addEffect(MobEffects.DAMAGE_BOOST, 20, 0)
                    .setHasHardLanding(true)
                    .setRadResist(1.0D)
                    .setStep("hbm:step.metal").setJump("hbm:step.iron_jump").setFall("hbm:step.iron_land"),
                    FULL_NO_LIGHT), PoweredArmorSet.Behavior.STANDARD, 0D);
    public static final PoweredArmorSet AJR = set("ajr", AJR_MATERIAL, 2_500_000L, 10_000L, 2_000L, 25L,
            packageSet(ArmorAbilities.builder()
                    .addEffect(MobEffects.JUMP, 20, 0)
                    .addEffect(MobEffects.DAMAGE_BOOST, 20, 0)
                    .setHasHardLanding(true)
                    .setRadResist(1.3D)
                    .setStep("hbm:step.metal").setJump("hbm:step.iron_jump").setFall("hbm:step.iron_land"),
                    FULL_PACKAGE), PoweredArmorSet.Behavior.STANDARD, 0D);
    public static final PoweredArmorSet AJRO = set("ajro", AJR_MATERIAL, 2_500_000L, 10_000L, 2_000L, 25L,
            packageSet(ArmorAbilities.builder()
                    .addEffect(MobEffects.JUMP, 20, 0)
                    .addEffect(MobEffects.DAMAGE_BOOST, 20, 0)
                    .setHasHardLanding(true)
                    .setRadResist(1.3D)
                    .setStep("hbm:step.metal").setJump("hbm:step.iron_jump").setFall("hbm:step.iron_land"),
                    FULL_PACKAGE), PoweredArmorSet.Behavior.STANDARD, 0D);
    public static final PoweredArmorSet RPA = set("rpa", AJR_MATERIAL, 2_500_000L, 10_000L, 2_000L, 25L,
            packageSet(ArmorAbilities.builder()
                    .addEffect(MobEffects.DAMAGE_BOOST, 20, 3)
                    .setHasHardLanding(true)
                    .setRadResist(2.0D)
                    .setStep("hbm:step.powered").setJump("hbm:step.powered").setFall("hbm:step.powered"),
                    FULL_PACKAGE), PoweredArmorSet.Behavior.STANDARD, 0D);
    public static final PoweredArmorSet NCRPA = set("ncrpa", AJR_MATERIAL, 2_500_000L, 10_000L, 2_000L, 25L,
            packageSet(ArmorAbilities.builder()
                    .addEffect(MobEffects.DAMAGE_BOOST, 20, 3)
                    .setHasHardLanding(true)
                    .setReinforcedChest()
                    .setRadResist(1.7D)
                    .setStep("hbm:step.powered").setJump("hbm:step.powered").setFall("hbm:step.powered"),
                    FULL_PACKAGE), PoweredArmorSet.Behavior.NCRPA, 0.1D);
    public static final PoweredArmorSet BJ = set("bj", BJ_MATERIAL, 10_000_000L, 10_000L, 1_000L, 100L,
            ArmorAbilities.builder()
                    .addEffect(MobEffects.MOVEMENT_SPEED, 20, 1)
                    .addEffect(MobEffects.JUMP, 20, 0)
                    .addEffect(MobEffects.SATURATION, 20, 0)
                    .setHasHardLanding(true)
                    .setRadResist(1.0D)
                    .setStep("hbm:step.metal").setJump("hbm:step.iron_jump").setFall("hbm:step.iron_land")
                    .build(), PoweredArmorSet.Behavior.BJ, 0D);
    public static final PoweredArmorSet ENV = set("envsuit", ENV_MATERIAL, 100_000L, 1_000L, 250L, 0L,
            packageSet(ArmorAbilities.builder()
                    .addEffect(MobEffects.MOVEMENT_SPEED, 20, 1)
                    .addEffect(MobEffects.JUMP, 20, 0)
                    .setReinforcedChest()
                    .setRadResist(1.0D),
                    FULL_PACKAGE), PoweredArmorSet.Behavior.ENVSUIT, 0.1D);
    public static final PoweredArmorSet HEV = set("hev", HEV_MATERIAL, 1_000_000L, 10_000L, 2_500L, 0L,
            packageSet(ArmorAbilities.builder()
                    .addEffect(MobEffects.MOVEMENT_SPEED, 20, 1)
                    .addEffect(MobEffects.JUMP, 20, 0)
                    .setRadResist(2.3D),
                    FULL_PACKAGE), PoweredArmorSet.Behavior.STANDARD, 0D);
    public static final PoweredArmorSet FAU = set("fau", FAU_MATERIAL, 10_000_000L, 10_000L, 2_500L, 0L,
            packageSet(ArmorAbilities.builder()
                    .addEffect(MobEffects.JUMP, 20, 1)
                    .setHasHardLanding(true)
                    .setRadResist(4.0D)
                    .setStep("hbm:step.metal").setJump("hbm:step.iron_jump").setFall("hbm:step.iron_land"),
                    FULL_PACKAGE), PoweredArmorSet.Behavior.STANDARD, 0D);
    public static final PoweredArmorSet DNS = set("dns", DNS_MATERIAL, 1_000_000_000L, 1_000_000L, 100_000L, 115L,
            packageSet(ArmorAbilities.builder()
                    .addEffect(MobEffects.DAMAGE_BOOST, 20, 9)
                    .addEffect(MobEffects.DIG_SPEED, 20, 7)
                    .addEffect(MobEffects.JUMP, 20, 2)
                    .setHasHardLanding(true)
                    .setRadResist(5.0D)
                    .setStep("hbm:step.metal").setJump("hbm:step.iron_jump").setFall("hbm:step.iron_land"),
                    FULL_PACKAGE), PoweredArmorSet.Behavior.DNT, 0.25D);

    /** {@code ArmorDesh}: steam, not HE. */
    private static final FuelSpec DESH_TANK = new FuelSpec(64_000, 500, 50, 1);
    private static final ArmorAbilities DESH_ABILITIES = packageSet(ArmorAbilities.builder()
            .addEffect(MobEffects.DIG_SPEED, 20, 4)
            .setHasHardLanding(true)
            .setRadResist(1.3D), FULL_PACKAGE);

    static {
        registerSet(T51, Textures.same("armor"), PoweredArmorItem.FlightMode.NONE);
        registerSet(AJR, Textures.of("ajr"), PoweredArmorItem.FlightMode.NONE);
        registerSet(AJRO, Textures.of("ajro"), PoweredArmorItem.FlightMode.NONE);
        registerSet(RPA, Textures.of("rpa"), PoweredArmorItem.FlightMode.NONE);
        registerSet(NCRPA, Textures.of("rpa"), PoweredArmorItem.FlightMode.NONE);
        registerSet(BJ, Textures.of("bj"), PoweredArmorItem.FlightMode.NONE);
        registerItem("bj_plate_jetpack", BJ, ArmorItem.Type.CHESTPLATE, "bj_plate_jetpack",
                PoweredArmorItem.FlightMode.BJ_JETPACK);
        registerSet(ENV, Textures.of("envsuit"), PoweredArmorItem.FlightMode.NONE);
        registerSet(HEV, Textures.of("hev"), PoweredArmorItem.FlightMode.NONE);
        registerSet(FAU, Textures.of("fau"), PoweredArmorItem.FlightMode.NONE);
        registerSet(DNS, Textures.of("dns"), PoweredArmorItem.FlightMode.DNT_GLIDER);
        registerSteamsuit();
        ITEM_MAP.put("hev_battery", ITEMS.register("hev_battery",
                () -> new HevBatteryItem(new Item.Properties().stacksTo(4))));
        ITEM_MAP.put("fusion_core", ITEMS.register("fusion_core",
                () -> new HevBatteryItem(HevBatteryItem.FUSION_CORE_CHARGE, new Item.Properties().stacksTo(1))));
    }

    private record Textures(String helmet, String plate, String legs, String boots) {
        static Textures of(String prefix) {
            return new Textures(prefix + "_helmet", prefix + "_plate", prefix + "_legs", prefix + "_boots");
        }

        static Textures same(String name) {
            return new Textures(name, name, name, name);
        }
    }

    private record FuelSpec(int maxFuel, int fillRate, int consumption, int drain) { }

    private PoweredArmorRegistration() { }

    /** Registers the items and the jetpack channel on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        PoweredArmorNetwork.register();
        modBus.addListener(PoweredArmorRegistration::addCreativeItems);
    }

    private static HbmArmorMaterial material(String name, int enchantment, Supplier<Item> repairItem) {
        return new HbmArmorMaterial("hbm_" + name, 150, defense(3, 8, 6, 3), enchantment,
                SoundEvents.ARMOR_EQUIP_IRON, repairItem, 0F, 0F);
    }

    private static Map<ArmorItem.Type, Integer> defense(int helmet, int chestplate, int leggings, int boots) {
        return Map.of(
                ArmorItem.Type.HELMET, helmet,
                ArmorItem.Type.CHESTPLATE, chestplate,
                ArmorItem.Type.LEGGINGS, leggings,
                ArmorItem.Type.BOOTS, boots);
    }

    private static ArmorAbilities packageSet(ArmorAbilities.Builder builder,
            ArmorAbilities.HazardClass[] classes) {
        return builder.setHazardClass(classes).build();
    }

    private static PoweredArmorSet set(String id, HbmArmorMaterial material, long maxPower, long chargeRate,
            long consumption, long drain, ArmorAbilities abilities, PoweredArmorSet.Behavior behavior,
            double sprintSpeed) {
        PoweredArmorSet set = new PoweredArmorSet(id, material, maxPower, chargeRate, consumption, drain,
                abilities, behavior, sprintSpeed);
        SETS.put(id, set);
        return set;
    }

    private static void registerSet(PoweredArmorSet set, Textures textures, PoweredArmorItem.FlightMode plateFlight) {
        registerItem(set.id() + "_helmet", set, ArmorItem.Type.HELMET, textures.helmet(),
                PoweredArmorItem.FlightMode.NONE);
        registerItem(set.id() + "_plate", set, ArmorItem.Type.CHESTPLATE, textures.plate(), plateFlight);
        registerItem(set.id() + "_legs", set, ArmorItem.Type.LEGGINGS, textures.legs(),
                PoweredArmorItem.FlightMode.NONE);
        registerItem(set.id() + "_boots", set, ArmorItem.Type.BOOTS, textures.boots(),
                PoweredArmorItem.FlightMode.NONE);
    }

    private static void registerItem(String id, PoweredArmorSet set, ArmorItem.Type type, String texture,
            PoweredArmorItem.FlightMode flight) {
        String outer = "hbm:textures/armor/starmetal_1.png";
        String inner = "hbm:textures/armor/starmetal_2.png";
        ITEM_MAP.put(id, ITEMS.register(id,
                () -> new PoweredArmorItem(set, type, outer, inner, flight, new Item.Properties().stacksTo(1))));
    }

    private static void registerSteamsuit() {
        String outer = "hbm:textures/armor/starmetal_1.png";
        String inner = "hbm:textures/armor/starmetal_2.png";
        ITEM_MAP.put("steamsuit_helmet", ITEMS.register("steamsuit_helmet",
                () -> new DeshArmorItem(DESH_MATERIAL, ArmorItem.Type.HELMET, outer, inner, DESH_ABILITIES,
                        DESH_TANK.maxFuel, DESH_TANK.fillRate, DESH_TANK.consumption, DESH_TANK.drain)));
        ITEM_MAP.put("steamsuit_plate", ITEMS.register("steamsuit_plate",
                () -> new DeshArmorItem(DESH_MATERIAL, ArmorItem.Type.CHESTPLATE, outer, inner, DESH_ABILITIES,
                        DESH_TANK.maxFuel, DESH_TANK.fillRate, DESH_TANK.consumption, DESH_TANK.drain)));
        ITEM_MAP.put("steamsuit_legs", ITEMS.register("steamsuit_legs",
                () -> new DeshArmorItem(DESH_MATERIAL, ArmorItem.Type.LEGGINGS, outer, inner, DESH_ABILITIES,
                        DESH_TANK.maxFuel, DESH_TANK.fillRate, DESH_TANK.consumption, DESH_TANK.drain)));
        ITEM_MAP.put("steamsuit_boots", ITEMS.register("steamsuit_boots",
                () -> new DeshArmorItem(DESH_MATERIAL, ArmorItem.Type.BOOTS, outer, inner, DESH_ABILITIES,
                        DESH_TANK.maxFuel, DESH_TANK.fillRate, DESH_TANK.consumption, DESH_TANK.drain)));
    }

    public static Item item(String name) {
        RegistryObject<Item> item = ITEM_MAP.get(name);
        return item == null ? null : item.get();
    }

    public static PoweredArmorSet set(String id) {
        return SETS.get(id);
    }

    public static HbmArmorMaterial material(String id) {
        return switch (id) {
            case "t51" -> T51_MATERIAL;
            case "ajr", "ajro", "rpa", "ncrpa" -> AJR_MATERIAL;
            case "bj" -> BJ_MATERIAL;
            case "envsuit" -> ENV_MATERIAL;
            case "hev" -> HEV_MATERIAL;
            case "fau" -> FAU_MATERIAL;
            case "dns" -> DNS_MATERIAL;
            case "desh" -> DESH_MATERIAL;
            default -> null;
        };
    }

    /** Every item this slice contributes to the combat tab; the listener and the tests read this. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : ITEM_MAP.values()) items.add(item.get());
        return items;
    }

    public static List<String> itemIds() {
        return List.copyOf(ITEM_MAP.keySet());
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) creativeItems().forEach(event::accept);
    }
}
