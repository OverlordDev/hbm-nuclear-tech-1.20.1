package com.hbm.port.material.tool.advanced;

import com.hbm.port.HbmPort;
import com.hbm.port.material.missing2.MissingItems2Registration;
import com.hbm.port.material.tool.HbmAxeItem;
import com.hbm.port.material.tool.HbmPickaxeItem;
import com.hbm.port.material.tool.HbmShovelItem;
import com.hbm.port.material.tool.HbmSwordItem;
import com.hbm.port.material.tool.ability.AbilityItems;
import com.hbm.port.material.tool.ability.IAbilityTool;
import com.hbm.port.material.tool.ability.IToolAreaAbility;
import com.hbm.port.material.tool.ability.IToolHarvestAbility;
import com.hbm.port.material.tool.ability.IWeaponAbility;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

/**
 * The CMB and desh tool sets from {@code ModItems.initializeItem2}, originally registered between
 * lines 3931 and 4007.
 *
 * <p>Material values are the original {@code MainRegistry.tMatCMB} (level 3, 8500 uses, efficiency
 * 40.0, enchantability 100) and {@code tMatDesh} (level 2, 0 uses, efficiency 7.5, enchantability
 * 10). The damage values are the original {@code ItemSwordAbility}/{@code ItemToolAbility}
 * constructor arguments; 1.20.1 adds the player's base 1, so the item modifier is the total minus
 * one. The desh pickaxe, axe and shovel also keep the original {@code movement = -0.05} modifier.
 * The desh material has 0 uses, which is unbreakable in both versions.</p>
 *
 * <p>Ability lists are exactly the original ones: CMB sword STUN 0 + VAMPIRE 0; CMB pickaxe/shovel
 * RECURSION 2 + SMELTER 0 + SILK 0 + LUCK 2; CMB axe the same plus BEHEADER 0; desh sword STUN 0;
 * desh pickaxe/shovel HAMMER 0 + HAMMER_FLAT 0 + RECURSION 0 + SILK 0 + LUCK 1; desh axe the same
 * plus BEHEADER 0. Both hoes have no abilities.</p>
 *
 * <p>{@code HbmPort} is owned by the merge step, so this class subscribes itself to the mod bus with
 * {@link Mod.EventBusSubscriber}; {@link #register(IEventBus)} is the usual explicit entry point and
 * both paths are idempotent, which makes a later merge wiring safe. Items are created inside the
 * registry event, because 1.20.1 Forge creates an intrusive holder in the item constructor and the
 * registry is frozen outside that event.</p>
 */
public final class AdvancedToolRegistration {
    /** Vanilla 1.20.1 attack speed of the diamond tool of each class; 1.7.10 had no attack speed. */
    public static final float SWORD_SPEED = -2.4F;
    public static final float PICKAXE_SPEED = -2.8F;
    public static final float AXE_SPEED = -3.0F;
    public static final float SHOVEL_SPEED = -3.0F;
    public static final float HOE_SPEED = 0.0F;

    /** Original {@code MainRegistry.tMatCMB} repair item: {@code ingot_combine_steel}. */
    public static final AdvancedToolMaterial CMB = new AdvancedToolMaterial("cmb", 8500, 40.0F, 100, 3,
            () -> MissingItems2Registration.item("ingot_combine_steel"));
    /** Original {@code MainRegistry.tMatDesh} repair item: {@code ingot_desh}. */
    public static final AdvancedToolMaterial DESH = new AdvancedToolMaterial("desh", 0, 7.5F, 10, 2,
            () -> MissingItems2Registration.item("ingot_desh"));

    /** Original {@code matDecCobalt} ({@code HBM_COBALT2}), repaired with {@code ingot_cobalt}. */
    public static final AdvancedToolMaterial COBALT_DECORATED = new AdvancedToolMaterial("cobalt_decorated", 2500,
            15.0F, 75, 3, ingot("ingot_cobalt"));
    /** Original {@code matStarmetal} ({@code HBM_STARMETAL}), repaired with {@code ingot_starmetal}. */
    public static final AdvancedToolMaterial STARMETAL = new AdvancedToolMaterial("starmetal", 3000, 20.0F, 100, 3,
            ingot("ingot_starmetal"));
    /** Original {@code tMatSchrab} ({@code SCHRABIDIUM}), repaired with {@code ingot_schrabidium}. */
    public static final AdvancedToolMaterial SCHRABIDIUM = new AdvancedToolMaterial("schrabidium", 10000, 50.0F, 200,
            3, ingot("ingot_schrabidium"));
    /** Original {@code matDwarf} (level 2, efficiency 4); {@code setMaxDamage(250)} replaced its 0 uses. */
    public static final AdvancedToolMaterial DWARVEN = new AdvancedToolMaterial("dwarven", 250, 4.0F, 10, 2,
            ingot("ingot_copper"));
    /** Steel material of the smashing hammer, whose {@code setMaxDamage(2500)} replaced the 750 uses. */
    public static final AdvancedToolMaterial HAMMER_STEEL = new AdvancedToolMaterial("hammer_steel", 2500, 8.0F, 10,
            3, ingot("ingot_steel"));

    private static final Map<String, Supplier<Item>> FACTORIES = new LinkedHashMap<>();
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();
    private static final List<String> SWORDS = new ArrayList<>();
    private static final List<String> TOOLS = new ArrayList<>();
    private static boolean busRegistered;
    private static boolean itemsRegistered;
    private static boolean combatAdded;
    private static boolean toolsAdded;

    static {
        sword("cmb_sword", CMB, 35.0F, 0.0D, item -> item
                .addAbility(IWeaponAbility.STUN, 0)
                .addAbility(IWeaponAbility.VAMPIRE, 0));
        pickaxe("cmb_pickaxe", CMB, 10.0F, 0.0D, item -> item
                .addAbility(IToolAreaAbility.RECURSION, 2)
                .addAbility(IToolHarvestAbility.SMELTER, 0)
                .addAbility(IToolHarvestAbility.SILK, 0)
                .addAbility(IToolHarvestAbility.LUCK, 2));
        axe("cmb_axe", CMB, 30.0F, 0.0D, item -> item
                .addAbility(IToolAreaAbility.RECURSION, 2)
                .addAbility(IToolHarvestAbility.SMELTER, 0)
                .addAbility(IToolHarvestAbility.SILK, 0)
                .addAbility(IToolHarvestAbility.LUCK, 2)
                .addAbility(IWeaponAbility.BEHEADER, 0));
        shovel("cmb_shovel", CMB, 8.0F, 0.0D, item -> item
                .addAbility(IToolAreaAbility.RECURSION, 2)
                .addAbility(IToolHarvestAbility.SMELTER, 0)
                .addAbility(IToolHarvestAbility.SILK, 0)
                .addAbility(IToolHarvestAbility.LUCK, 2));
        hoe("cmb_hoe", CMB);

        sword("desh_sword", DESH, 12.5F, 0.0D, item -> item.addAbility(IWeaponAbility.STUN, 0));
        pickaxe("desh_pickaxe", DESH, 5.0F, -0.05D, item -> item
                .addAbility(IToolAreaAbility.HAMMER, 0)
                .addAbility(IToolAreaAbility.HAMMER_FLAT, 0)
                .addAbility(IToolAreaAbility.RECURSION, 0)
                .addAbility(IToolHarvestAbility.SILK, 0)
                .addAbility(IToolHarvestAbility.LUCK, 1));
        axe("desh_axe", DESH, 7.5F, -0.05D, item -> item
                .addAbility(IToolAreaAbility.HAMMER, 0)
                .addAbility(IToolAreaAbility.HAMMER_FLAT, 0)
                .addAbility(IToolAreaAbility.RECURSION, 0)
                .addAbility(IToolHarvestAbility.SILK, 0)
                .addAbility(IToolHarvestAbility.LUCK, 1)
                .addAbility(IWeaponAbility.BEHEADER, 0));
        shovel("desh_shovel", DESH, 4.0F, -0.05D, item -> item
                .addAbility(IToolAreaAbility.HAMMER, 0)
                .addAbility(IToolAreaAbility.HAMMER_FLAT, 0)
                .addAbility(IToolAreaAbility.RECURSION, 0)
                .addAbility(IToolHarvestAbility.SILK, 0)
                .addAbility(IToolHarvestAbility.LUCK, 1));
        hoe("desh_hoe", DESH);

        sword("cobalt_decorated_sword", COBALT_DECORATED, 15.0F, 0.0D, item -> item
                .addAbility(IWeaponAbility.BOBBLE, 0));
        pickaxe("cobalt_decorated_pickaxe", COBALT_DECORATED, 6.0F, 0.0D, item -> decorated(item));
        axe("cobalt_decorated_axe", COBALT_DECORATED, 8.0F, 0.0D, item -> {
            decorated(item);
            item.addAbility(IWeaponAbility.BEHEADER, 0);
        });
        shovel("cobalt_decorated_shovel", COBALT_DECORATED, 5.0F, 0.0D, item -> decorated(item));
        hoe("cobalt_decorated_hoe", COBALT_DECORATED);

        sword("starmetal_sword", STARMETAL, 25.0F, 0.0D, item -> item
                .addAbility(IWeaponAbility.BEHEADER, 0)
                .addAbility(IWeaponAbility.STUN, 1)
                .addAbility(IWeaponAbility.BOBBLE, 0));
        pickaxe("starmetal_pickaxe", STARMETAL, 8.0F, 0.0D, item -> starmetal(item));
        axe("starmetal_axe", STARMETAL, 12.0F, 0.0D, item -> {
            starmetal(item);
            item.addAbility(IWeaponAbility.BEHEADER, 0);
        });
        shovel("starmetal_shovel", STARMETAL, 7.0F, 0.0D, item -> starmetal(item));
        hoe("starmetal_hoe", STARMETAL);

        sword("schrabidium_sword", SCHRABIDIUM, 75.0F, 0.0D, item -> item
                .addAbility(IWeaponAbility.RADIATION, 1)
                .addAbility(IWeaponAbility.VAMPIRE, 0));
        pickaxe("schrabidium_pickaxe", SCHRABIDIUM, 20.0F, 0.0D, item -> schrabidium(item));
        axe("schrabidium_axe", SCHRABIDIUM, 25.0F, 0.0D, item -> {
            schrabidium(item);
            item.addAbility(IWeaponAbility.BEHEADER, 0);
        });
        shovel("schrabidium_shovel", SCHRABIDIUM, 15.0F, 0.0D, item -> schrabidium(item));
        hoe("schrabidium_hoe", SCHRABIDIUM);

        FACTORIES.put("blades_desh", () -> new Item(new Item.Properties()));
        TOOLS.add("blades_desh");

        miner("dwarven_pickaxe", DWARVEN, 5.0F, -0.1D, item -> item
                .addAbility(IToolAreaAbility.HAMMER, 0)
                .addAbility(IToolAreaAbility.HAMMER_FLAT, 0));
        miner("smashing_hammer", HAMMER_STEEL, 12.0F, -0.1D, item -> item
                .addAbility(IToolHarvestAbility.SHREDDER, 0));
    }

    private AdvancedToolRegistration() { }

    /** Explicit wiring point for the merge step. Safe to call after or before the automatic one. */
    public static void register(IEventBus modBus) {
        if (busRegistered) return;
        busRegistered = true;
        modBus.addListener(AdvancedToolRegistration::onRegister);
        modBus.addListener(AdvancedToolRegistration::addCreativeItems);
    }

    public static void onRegister(RegisterEvent event) {
        if (!event.getRegistryKey().equals(Registries.ITEM) || itemsRegistered) return;
        itemsRegistered = true;
        for (Map.Entry<String, Supplier<Item>> entry : FACTORIES.entrySet()) {
            Item item = entry.getValue().get();
            ITEMS.put(entry.getKey(), item);
            event.register(Registries.ITEM, new ResourceLocation(HbmPort.MOD_ID, entry.getKey()), () -> item);
        }
    }

    public static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT && !combatAdded) {
            combatAdded = true;
            items(SWORDS).forEach(event::accept);
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES && !toolsAdded) {
            toolsAdded = true;
            items(TOOLS).forEach(event::accept);
        }
    }

    /** The shared ability list of the cobalt decorated pickaxe, axe and shovel. */
    private static void decorated(IAbilityTool tool) {
        AbilityItems.addAbility(tool, IToolAreaAbility.RECURSION, 1);
        AbilityItems.addAbility(tool, IToolAreaAbility.HAMMER, 0);
        AbilityItems.addAbility(tool, IToolAreaAbility.HAMMER_FLAT, 0);
        AbilityItems.addAbility(tool, IToolHarvestAbility.SILK, 0);
        AbilityItems.addAbility(tool, IToolHarvestAbility.LUCK, 2);
    }

    /** The shared ability list of the starmetal pickaxe, axe and shovel. */
    private static void starmetal(IAbilityTool tool) {
        AbilityItems.addAbility(tool, IToolAreaAbility.RECURSION, 3);
        AbilityItems.addAbility(tool, IToolAreaAbility.HAMMER, 1);
        AbilityItems.addAbility(tool, IToolAreaAbility.HAMMER_FLAT, 1);
        AbilityItems.addAbility(tool, IToolHarvestAbility.SILK, 0);
        AbilityItems.addAbility(tool, IToolHarvestAbility.LUCK, 4);
        AbilityItems.addAbility(tool, IWeaponAbility.STUN, 1);
    }

    /** The shared ability list of the schrabidium pickaxe, axe and shovel. */
    private static void schrabidium(IAbilityTool tool) {
        AbilityItems.addAbility(tool, IWeaponAbility.RADIATION, 0);
        AbilityItems.addAbility(tool, IToolAreaAbility.HAMMER, 1);
        AbilityItems.addAbility(tool, IToolAreaAbility.HAMMER_FLAT, 1);
        AbilityItems.addAbility(tool, IToolAreaAbility.RECURSION, 6);
        AbilityItems.addAbility(tool, IToolHarvestAbility.SILK, 0);
        AbilityItems.addAbility(tool, IToolHarvestAbility.LUCK, 4);
        AbilityItems.addAbility(tool, IToolHarvestAbility.SMELTER, 0);
        AbilityItems.addAbility(tool, IToolHarvestAbility.SHREDDER, 0);
    }

    private static Supplier<Item> ingot(String name) {
        return () -> ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, name));
    }

    private static void miner(String name, AdvancedToolMaterial material, float totalDamage, double movement,
            Consumer<HbmPickaxeItem> abilities) {
        FACTORIES.put(name, () -> {
            HbmPickaxeItem item = new MinerPickaxeItem(material, totalDamage - 1F, PICKAXE_SPEED, movement);
            abilities.accept(item);
            return item;
        });
        TOOLS.add(name);
    }

    private static void sword(String name, AdvancedToolMaterial material, float totalDamage, double movement,
            Consumer<HbmSwordItem> abilities) {
        FACTORIES.put(name, () -> {
            HbmSwordItem item = new AdvancedSwordItem(material, totalDamage - 1F, SWORD_SPEED, movement);
            abilities.accept(item);
            return item;
        });
        SWORDS.add(name);
    }

    private static void pickaxe(String name, AdvancedToolMaterial material, float totalDamage, double movement,
            Consumer<HbmPickaxeItem> abilities) {
        FACTORIES.put(name, () -> {
            HbmPickaxeItem item = new AdvancedPickaxeItem(material, totalDamage - 1F, PICKAXE_SPEED, movement);
            abilities.accept(item);
            return item;
        });
        TOOLS.add(name);
    }

    private static void axe(String name, AdvancedToolMaterial material, float totalDamage, double movement,
            Consumer<HbmAxeItem> abilities) {
        FACTORIES.put(name, () -> {
            HbmAxeItem item = new AdvancedAxeItem(material, totalDamage - 1F, AXE_SPEED, movement);
            abilities.accept(item);
            return item;
        });
        TOOLS.add(name);
    }

    private static void shovel(String name, AdvancedToolMaterial material, float totalDamage, double movement,
            Consumer<HbmShovelItem> abilities) {
        FACTORIES.put(name, () -> {
            HbmShovelItem item = new AdvancedShovelItem(material, totalDamage - 1F, SHOVEL_SPEED, movement);
            abilities.accept(item);
            return item;
        });
        TOOLS.add(name);
    }

    private static void hoe(String name, AdvancedToolMaterial material) {
        FACTORIES.put(name, () -> new HoeItem(material, 0, HOE_SPEED, new Item.Properties().stacksTo(1)));
        TOOLS.add(name);
    }

    public static Item item(String name) {
        return ITEMS.get(name);
    }

    /** Everything this slice contributes to the creative tabs. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>(items(SWORDS));
        items.addAll(items(TOOLS));
        return items;
    }

    private static List<Item> items(List<String> names) {
        List<Item> items = new ArrayList<>(names.size());
        for (String name : names) {
            Item item = ITEMS.get(name);
            if (item != null) items.add(item);
        }
        return items;
    }
}
