package com.hbm.port.item.miscitems;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.material.armor.ArmorAbilities;
import com.hbm.port.material.armor.HbmArmorItem;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.extensions.IForgeMenuType;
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
 * Registration for the miscitems1 slice. HbmPort is merge-owned and not edited, so this class
 * self-registers on {@link FMLConstructModEvent} through {@code @Mod.EventBusSubscriber} and also
 * exposes a guarded {@link #register(IEventBus)} entry point. Every original metadata variant is
 * flattened to {@code <base>_<suffix>} ids; ids that already exist elsewhere in the port
 * ({@code rag_damp}, {@code rag_piss}, {@code demon_core_closed}, {@code particle_empty},
 * {@code cladding_iron}, {@code circuit_star}) are looked up rather than re-registered.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class MiscItemsRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static final Map<String, String> GROUPS = new LinkedHashMap<>();

    public static final RegistryObject<MenuType<ToolboxMenu>> TOOLBOX_MENU =
            MENUS.register("toolbox", () -> IForgeMenuType.create(ToolboxMenu::new));

    public static final int[] BRIQUETTE_FUEL = {2000, 1600, 400, 1200};
    public static final String[] BRIQUETTE_NAMES = {"coal", "lignite", "wood", "peat"};
    public static final double[] CLADDING_RAD = {0.025, 0.005, 0.1, 0.2, 0.5};
    public static final String[] RAD_CLADDING_NAMES = {"paint", "rubber", "lead", "desh", "ghiorsium"};
    public static final String[] INSERT_NAMES = {"kevlar", "sapi", "esapi", "xsapi", "steel", "du", "polonium",
            "ghiorsium", "era", "yharonite", "doxium"};
    public static final int[] INSERT_DURABILITY = {1500, 1750, 2000, 2500, 1000, 1500, 500, 2000, 25, 9999, 9999};
    public static final float[][] INSERT_STATS = {
            {1F, 0.9F, 1F, 1F}, {1F, 0.85F, 1F, 1F}, {0.95F, 0.8F, 1F, 1F}, {0.9F, 0.75F, 1F, 1F},
            {1F, 0.95F, 0.75F, 0.95F}, {0.9F, 0.85F, 0.5F, 0.9F}, {0.9F, 1F, 0.95F, 0.9F},
            {0.8F, 0.75F, 0.35F, 0.9F}, {0.5F, 1F, 0.25F, 1F}, {0.01F, 1F, 1F, 1F}, {5F, 1F, 1F, 1F}};
    public static final String[] UPGRADE_NAMES = {"smelter", "shredder", "centrifuge", "crystallizer",
            "nullifier", "screm", "5g"};
    public static final String[] TOOL_NAMES = {"toolbox", "detonator_deadman", "oil_detector", "digamma_diagnostic",
            "ore_density_scanner", "survey_scanner", "power_net_tool", "analysis_tool"};

    private static final ArmorAbilities GLASSES_ABILITIES = ArmorAbilities.builder()
            .setHazardClass(ArmorAbilities.HazardClass.LIGHT, ArmorAbilities.HazardClass.SAND).build();

    static {
        // Briquettes (EnumBriquetteType): burn times 2000 / 1600 / 400 / 1200.
        for (int i = 0; i < BRIQUETTE_NAMES.length; i++) {
            final int burn = BRIQUETTE_FUEL[i];
            reg("briquette_" + BRIQUETTE_NAMES[i], () -> new BurnItem(burn, new Item.Properties()), "ingredients");
        }
        // Plastic scrap and StarControl circuit pieces/components (all 24 ScrapType variants).
        for (PlasticScrapType type : PlasticScrapType.values()) {
            reg(type.scrapId(), () -> new Item(new Item.Properties()), "none");
            reg(type.pieceId(), () -> new Item(new Item.Properties()), "none");
        }
        for (CircuitComponentType type : CircuitComponentType.values()) {
            reg(type.itemId(), () -> new Item(new Item.Properties()), "none");
        }
        for (ChemicalDyeType type : ChemicalDyeType.values()) {
            reg(type.itemId(), () -> new Item(new Item.Properties()), "ingredients");
        }
        reg("ingot_meteorite", () -> new com.hbm.port.item.loot2.HotItem(200), "ingredients");
        reg("ingot_meteorite_forged", () -> new com.hbm.port.item.loot2.HotItem(200), "ingredients");
        reg("blade_meteorite", () -> new com.hbm.port.item.loot2.HotItem(200), "ingredients");
        reg("rag", () -> new RagItem(new Item.Properties()), "ingredients");
        reg("demon_core_open", () -> new DemonCoreItem(new Item.Properties()), "ingredients");
        reg("particle_digamma", DigammaParticleItem::new, "ingredients");
        reg("crystal_xen", () -> new CrystalXenItem(new Item.Properties().stacksTo(1)), "ingredients");
        reg("crystal_horn", () -> new LoreItem(new Item.Properties()), "ingredients");
        reg("crystal_charred", () -> new LoreItem(new Item.Properties()), "ingredients");
        reg("syringe_mkunicorn", MkunicornItem::new, "none");
        reg("gas_tester", SensorItem::new, "combat");
        reg("cigarette", CigaretteItem::new, "food");
        for (int i = 0; i < RAD_CLADDING_NAMES.length; i++) {
            final double rad = CLADDING_RAD[i];
            reg("cladding_" + RAD_CLADDING_NAMES[i], () -> new RadCladdingItem(rad), "combat");
        }
        reg("cladding_obsidian", ObsidianCladdingItem::new, "combat");
        for (int i = 0; i < INSERT_NAMES.length; i++) {
            final int durability = INSERT_DURABILITY[i];
            final float[] stats = INSERT_STATS[i];
            reg("insert_" + INSERT_NAMES[i],
                    () -> new InsertItem(durability, stats[0], stats[1], stats[2], stats[3]), "combat");
        }
        for (String name : UPGRADE_NAMES) {
            reg("upgrade_" + name, () -> new MachineUpgradeItem(new Item.Properties().stacksTo(1),
                    MachineUpgradeItem.UpgradeType.SPECIAL, 0), "ingredients");
        }
        reg("stick_dynamite_fishing", FishingDynamiteItem::new, "combat");
        reg("toolbox", ToolboxItem::new, "tools");
        reg("detonator_deadman", DeadmanDetonatorItem::new, "tools");
        reg("oil_detector", OilDetectorItem::new, "tools");
        reg("digamma_diagnostic", DigammaDiagnosticItem::new, "tools");
        reg("ore_density_scanner", OreDensityScannerItem::new, "tools");
        reg("survey_scanner", SurveyScannerItem::new, "tools");
        reg("power_net_tool", PowerNetToolItem::new, "tools");
        reg("analysis_tool", AnalysisToolItem::new, "tools");
        reg("wings_limp", WingsLimpItem::new, "combat");
        reg("goggles", () -> new HbmArmorItem(ArmorMaterials.IRON, ArmorItem.Type.HELMET,
                "hbm:textures/armor/goggles.png", GLASSES_ABILITIES, new Item.Properties().stacksTo(1)), "combat");
        reg("ashglasses", () -> new HbmArmorItem(ArmorMaterials.IRON, ArmorItem.Type.HELMET,
                "minecraft:textures/models/armor/iron_layer_1.png", GLASSES_ABILITIES, new Item.Properties().stacksTo(1)),
                "combat");
        for (int i = 0; i < MeteoriteSwordItem.NAMES.length; i++) {
            final float damage = MeteoriteSwordItem.ATTACK_DAMAGE[i];
            reg(MeteoriteSwordItem.NAMES[i], () -> new MeteoriteSwordItem(damage), "combat");
        }
    }

    private MiscItemsRegistration() { }

    private static RegistryObject<Item> reg(String name, Supplier<Item> supplier, String group) {
        RegistryObject<Item> ro = ITEMS.register(name, supplier);
        ITEM_MAP.put(name, ro);
        GROUPS.put(name, group);
        return ro;
    }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    private static boolean registered;

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(MiscItemsRegistration::addCreativeItems);
    }

    public static Item item(String path) {
        RegistryObject<Item> ro = ITEM_MAP.get(path);
        return ro != null ? ro.get() : existing(path);
    }

    /** Any already-registered HBM item (including other slices), resolved at call time. */
    public static Item existing(String path) {
        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, path));
        return item == Items.AIR ? null : item;
    }

    public static boolean isMiscItem(String path) { return ITEM_MAP.containsKey(path); }

    public static Map<String, RegistryObject<Item>> items() { return ITEM_MAP; }

    /** Everything this slice registers, in registration order. */
    public static java.util.List<Item> registeredItems() {
        java.util.List<Item> items = new java.util.ArrayList<>();
        for (RegistryObject<Item> ro : ITEM_MAP.values()) items.add(ro.get());
        return items;
    }

    public static ItemStack stack(String path) {
        Item item = item(path);
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        String wanted;
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) wanted = "ingredients";
        else if (event.getTabKey() == CreativeModeTabs.COMBAT) wanted = "combat";
        else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) wanted = "tools";
        else if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) wanted = "food";
        else return;
        for (Map.Entry<String, RegistryObject<Item>> entry : ITEM_MAP.entrySet()) {
            if (wanted.equals(GROUPS.get(entry.getKey()))) event.accept(entry.getValue());
        }
    }
}
