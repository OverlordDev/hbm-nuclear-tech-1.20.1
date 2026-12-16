package com.hbm.port.item.loot2;

import com.hbm.port.HbmPort;
import com.hbm.port.item.ItemStamp;
import com.hbm.port.item.ItemStamp.StampType;
import com.hbm.port.material.armor.ArmorAbilities;
import com.hbm.port.material.armor.HbmArmorMaterial;
import com.hbm.port.weapon.EnumAmmo;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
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
 * Items that blocked the pile loot pools, crate loot and Bobmazon skipped offers
 * ({@code loot2} slice). Originals: {@code ModItems}/{@code ModItemsArmor} plus
 * {@code ItemEnergy}, {@code ItemWrench}, {@code ItemPill}, {@code ItemCanteen},
 * {@code ArmorTaurun}, {@code ItemAmmoContainer}, {@code ItemHot}, {@code ItemRepairKit},
 * {@code ItemMatch}, {@code ItemMS}, {@code ItemConserve} and {@code ItemLootCrate}.
 *
 * <p>Metadata items are flattened following the port's existing conventions:
 * {@code ModItems.casing} becomes seven {@code casing_*} items, {@code ammo_container}
 * metas 0/1 become {@code ammo_container}/{@code ammo_container_alt}, and
 * {@code ammo_standard} {@code G40_HE} joins {@link EnumAmmo}. The existing
 * {@code powder_ash} variants stay untouched ({@code ash_wood/coal/misc/fly/soot/fullerene});
 * the garbage pool maps its meta 0 entry to {@code ash_wood}.</p>
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: this class self-registers from
 * {@link FMLConstructModEvent} through {@code @Mod.EventBusSubscriber} and also exposes
 * {@link #register(IEventBus)} for the merge step; the guard makes a second call harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Loot2Registration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static boolean registered;

    /**
     * {@code ArmorTaurun}/{@code aMatTaurun}: original internal material name HBM_TRENCH,
     * durability factor 150, defense {3, 8, 6, 3}, enchantability 10, iron plate repair.
     * (The Trenchmaster material has the same original name with enchantability 0.)
     */
    public static final HbmArmorMaterial TAURUN_MATERIAL = new HbmArmorMaterial("hbm_trench", 150,
            Map.of(ArmorItem.Type.HELMET, 3, ArmorItem.Type.CHESTPLATE, 8, ArmorItem.Type.LEGGINGS, 6,
                    ArmorItem.Type.BOOTS, 3),
            10, SoundEvents.ARMOR_EQUIP_IRON, () -> existing("plate_iron"), 0F, 0F);

    /** Helmet's cloned {@code ArmorFSB} values: damage boost 20/0, step 1, rad resist 0.125, FULL_PACKAGE. */
    public static final ArmorAbilities TAURUN_ABILITIES = ArmorAbilities.builder()
            .addEffect(MobEffects.DAMAGE_BOOST, 20, 0)
            .setStepSize(1)
            .setRadResist(0.125D)
            .setHazardClass(ArmorAbilities.HazardClass.PARTICLE_COARSE, ArmorAbilities.HazardClass.PARTICLE_FINE,
                    ArmorAbilities.HazardClass.GAS_LUNG, ArmorAbilities.HazardClass.BACTERIA,
                    ArmorAbilities.HazardClass.GAS_BLISTERING, ArmorAbilities.HazardClass.GAS_MONOXIDE,
                    ArmorAbilities.HazardClass.LIGHT, ArmorAbilities.HazardClass.SAND)
            .build();

    static {
        /* Consumables / drinks. */
        drink(DrinkItem.BOTTLE_NUKA);
        drink(DrinkItem.BOTTLE_QUANTUM);
        drink(DrinkItem.BOTTLE_SPARKLE);
        drink(DrinkItem.BOTTLE_RAD);
        drink(DrinkItem.CAN_SMART);
        drink(DrinkItem.CAN_CREATURE);
        drink(DrinkItem.CAN_REDBOMB);
        drink(DrinkItem.CAN_MRSUGAR);
        drink(DrinkItem.CAN_OVERCHARGE);
        drink(DrinkItem.CAN_LUNA);
        drink(DrinkItem.CAN_BEPIS);
        drink(DrinkItem.CAN_BREEN);
        register("bottle_opener", BottleOpenerItem::new);
        register("canteen_vodka", CanteenItem::new);
        register("siox", SioxItem::new);
        register("canned_bhole", () -> new CannedItem(CannedItem.Type.BHOLE));
        register("canned_fist", () -> new CannedItem(CannedItem.Type.FIST));
        register("canned_recursion", () -> new CannedItem(CannedItem.Type.RECURSION));

        /* Tools / material / repair. */
        register("wrench", WrenchItem::new);
        register("matchstick", MatchstickItem::new);
        register("gun_kit_1", () -> new RepairKitItem(9, "item.spray"));
        register("gun_kit_2", () -> new RepairKitItem(99, "item.repair"));
        register("ingot_chainsteel", () -> new HotItem(100));
        register("mysteryshovel", MysteryShovelItem::new);

        /* Ammo container (flattened metas 0/1), casings (flattened EnumCasingType), G40_HE. */
        register("ammo_container", () -> new AmmoContainerItem(false));
        register("ammo_container_alt", () -> new AmmoContainerItem(true));
        for (String casing : new String[]{"casing_small", "casing_large", "casing_small_steel",
                "casing_large_steel", "casing_shotshell", "casing_buckshot", "casing_buckshot_advanced"}) {
            register(casing, () -> new Item(new Item.Properties()));
        }
        ITEM_MAP.put("ammo_g40_he", ITEMS.register("ammo_g40_he", () -> EnumAmmo.G40_HE.asItem()));

        /* Ammo stamps: the C9/C50 stamps are the ingredients of the casing press recipes
         * (1000 uses; desh versions unbreakable durability 0), C357/C44 complete the family. */
        register("stamp_357", () -> new ItemStamp(new Item.Properties().stacksTo(1).durability(1000), StampType.C357));
        register("stamp_44", () -> new ItemStamp(new Item.Properties().stacksTo(1).durability(1000), StampType.C44));
        register("stamp_9", () -> new ItemStamp(new Item.Properties().stacksTo(1).durability(1000), StampType.C9));
        register("stamp_50", () -> new ItemStamp(new Item.Properties().stacksTo(1).durability(1000), StampType.C50));
        register("stamp_desh_357", () -> new ItemStamp(new Item.Properties().stacksTo(1), StampType.C357));
        register("stamp_desh_44", () -> new ItemStamp(new Item.Properties().stacksTo(1), StampType.C44));
        register("stamp_desh_9", () -> new ItemStamp(new Item.Properties().stacksTo(1), StampType.C9));
        register("stamp_desh_50", () -> new ItemStamp(new Item.Properties().stacksTo(1), StampType.C50));

        /* Loot crates. */
        for (LootCrateItem.Kind kind : LootCrateItem.Kind.values()) {
            String id = switch (kind) {
                case LOOT_10 -> "loot_10";
                case LOOT_15 -> "loot_15";
                case LOOT_MISC -> "loot_misc";
            };
            register(id, () -> new LootCrateItem(kind));
        }

        /* Taurun armor set. */
        register("taurun_helmet", () -> new TaurunArmorItem(TAURUN_MATERIAL, ArmorItem.Type.HELMET,
                "hbm:textures/armor/starmetal_1.png", TAURUN_ABILITIES, new Item.Properties().stacksTo(1)));
        register("taurun_plate", () -> new TaurunArmorItem(TAURUN_MATERIAL, ArmorItem.Type.CHESTPLATE,
                "hbm:textures/armor/starmetal_1.png", TAURUN_ABILITIES, new Item.Properties().stacksTo(1)));
        register("taurun_legs", () -> new TaurunArmorItem(TAURUN_MATERIAL, ArmorItem.Type.LEGGINGS,
                "hbm:textures/armor/starmetal_2.png", TAURUN_ABILITIES, new Item.Properties().stacksTo(1)));
        register("taurun_boots", () -> new TaurunArmorItem(TAURUN_MATERIAL, ArmorItem.Type.BOOTS,
                "hbm:textures/armor/starmetal_1.png", TAURUN_ABILITIES, new Item.Properties().stacksTo(1)));
    }

    private Loot2Registration() { }

    private static void register(String id, java.util.function.Supplier<Item> supplier) {
        ITEM_MAP.put(id, ITEMS.register(id, supplier));
    }

    private static void drink(DrinkItem.Spec spec) {
        ITEM_MAP.put(spec.id(), ITEMS.register(spec.id(), () -> new DrinkItem(spec)));
    }

    static Item existing(String path) {
        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, path));
        return item == null ? Items.AIR : item;
    }

    /** Self-registration for this isolated worktree; the merge call is covered by the guard. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    /** Registers the slice on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(Loot2Registration::addCreativeItems);
    }

    /** The item for a loot2 id, or {@code null} outside the slice. */
    public static Item item(String id) {
        RegistryObject<Item> object = ITEM_MAP.get(id);
        return object == null ? null : object.get();
    }

    /** All ids registered by this slice, in registration order. */
    public static List<String> ids() {
        return List.copyOf(ITEM_MAP.keySet());
    }

    /** All items in creative-tab order; tests read this. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        for (String id : ITEM_MAP.keySet()) {
            if (id.equals("mysteryshovel")) continue;
            items.add(ITEM_MAP.get(id).get());
        }
        return items;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            for (String id : foodIds()) event.accept(ITEM_MAP.get(id));
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            for (String id : ingredientIds()) event.accept(ITEM_MAP.get(id));
        } else if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            for (String id : combatIds()) event.accept(ITEM_MAP.get(id));
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            for (String id : toolIds()) event.accept(ITEM_MAP.get(id));
        }
    }

    private static List<String> foodIds() {
        return List.of("bottle_nuka", "bottle_quantum", "bottle_sparkle", "bottle_rad", "bottle_opener",
                "canteen_vodka", "siox", "canned_bhole", "canned_fist", "canned_recursion",
                "gun_kit_1", "gun_kit_2", "can_smart", "can_creature", "can_redbomb", "can_mrsugar",
                "can_overcharge", "can_luna", "can_bepis", "can_breen");
    }

    private static List<String> ingredientIds() {
        return List.of("wrench", "ingot_chainsteel", "casing_small", "casing_large", "casing_small_steel",
                "casing_large_steel", "casing_shotshell", "casing_buckshot", "casing_buckshot_advanced");
    }

    private static List<String> combatIds() {
        return List.of("ammo_container", "ammo_container_alt", "ammo_g40_he", "taurun_helmet", "taurun_plate",
                "taurun_legs", "taurun_boots");
    }

    private static List<String> toolIds() {
        return List.of("matchstick", "loot_10", "loot_15", "loot_misc", "stamp_357", "stamp_44", "stamp_9",
                "stamp_50", "stamp_desh_357", "stamp_desh_44", "stamp_desh_9", "stamp_desh_50");
    }
}
