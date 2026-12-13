package com.hbm.port.material.tool;

import com.hbm.port.HbmPort;
import com.hbm.port.item.bobmazon.BobmazonRegistration;
import com.hbm.port.material.tool.ability.IToolAreaAbility;
import com.hbm.port.material.tool.ability.IToolHarvestAbility;
import com.hbm.port.material.tool.ability.IWeaponAbility;
import com.hbm.port.material.tool.special.SpecialToolRegistration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Steel, titanium and cobalt tool sets from {@code ModItems} and {@code MainRegistry}.
 *
 * <p>The three {@link HbmToolMaterial}s carry the original 1.7.10 {@code ToolMaterial} values
 * (harvest level 3; uses 750/1000/750; efficiency 8.0/9.0/9.0; enchantability 10/15/60). The
 * fifteen items are 1.20.1 {@code SwordItem}, {@code PickaxeItem}, {@code AxeItem},
 * {@code ShovelItem} and {@code HoeItem} instances. The attack damage totals are the original
 * {@code ItemSwordAbility}/{@code ItemToolAbility} constructor values; 1.20.1 adds the player's
 * base 1, so the item modifier is the total minus 1. Only swords and pickaxes need the small float
 * subclasses because their 1.20.1 constructors take an {@code int} damage.</p>
 *
 * <p>Attack speed did not exist in 1.7.10. The port uses the vanilla speed of the diamond tool of
 * each class (sword -2.4, pickaxe -2.8, axe -3.0, shovel -3.0, hoe 0.0), matching the original
 * harvest level 3. Hoes keep the vanilla hoe damage total of 1 and the original material stats.</p>
 *
 * <p>The HBM ability lists are applied exactly as {@code ModItems.initializeItem2} declared them:
 * steel picks/shovels RECURSION 0, the steel axe RECURSION 0 + BEHEADER 0, the steel sword STUN 0,
 * the titanium axe BEHEADER 0, and the cobalt tools RECURSION 1 + SILK 0 + LUCK 0 (plus BEHEADER 0
 * on the axe). Titanium sword/pickaxe/shovel, cobalt sword and every hoe had no abilities in the
 * original and have none here. Durability, dig speed, attack damage and enchantability are
 * unchanged.</p>
 *
 * <p>HbmPort calls {@link #register(IEventBus)}, which also registers the ability activation
 * listeners through {@link AbilityRegistration}.</p>
 */
public final class ToolRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static final List<RegistryObject<Item>> SWORDS = new ArrayList<>();
    private static final List<RegistryObject<Item>> TOOLS = new ArrayList<>();
    private static boolean registered;

    /** Vanilla 1.20.1 attack speed of the diamond tool of each class; 1.7.10 had no attack speed. */
    public static final float SWORD_SPEED = -2.4F;
    public static final float PICKAXE_SPEED = -2.8F;
    public static final float AXE_SPEED = -3.0F;
    public static final float SHOVEL_SPEED = -3.0F;
    public static final float HOE_SPEED = 0.0F;

    public static final HbmToolMaterial STEEL = new HbmToolMaterial("steel", 750, 8.0F, 10, 3);
    public static final HbmToolMaterial TITANIUM = new HbmToolMaterial("titanium", 1000, 9.0F, 15, 3);
    public static final HbmToolMaterial COBALT = new HbmToolMaterial("cobalt", 750, 9.0F, 60, 3);

    static {
        sword("steel_sword", STEEL, 6.0F, item -> item.addAbility(IWeaponAbility.STUN, 0));
        pickaxe("steel_pickaxe", STEEL, 4.0F, item -> item.addAbility(IToolAreaAbility.RECURSION, 0));
        axe("steel_axe", STEEL, 5.0F, item -> item
                .addAbility(IToolAreaAbility.RECURSION, 0)
                .addAbility(IWeaponAbility.BEHEADER, 0));
        shovel("steel_shovel", STEEL, 3.0F, item -> item.addAbility(IToolAreaAbility.RECURSION, 0));
        hoe("steel_hoe", STEEL);

        sword("titanium_sword", TITANIUM, 6.5F, null);
        pickaxe("titanium_pickaxe", TITANIUM, 4.5F, null);
        axe("titanium_axe", TITANIUM, 5.5F, item -> item.addAbility(IWeaponAbility.BEHEADER, 0));
        shovel("titanium_shovel", TITANIUM, 3.5F, null);
        hoe("titanium_hoe", TITANIUM);

        sword("cobalt_sword", COBALT, 12.0F, null);
        pickaxe("cobalt_pickaxe", COBALT, 4.0F, item -> item
                .addAbility(IToolAreaAbility.RECURSION, 1)
                .addAbility(IToolHarvestAbility.SILK, 0)
                .addAbility(IToolHarvestAbility.LUCK, 0));
        axe("cobalt_axe", COBALT, 6.0F, item -> item
                .addAbility(IToolAreaAbility.RECURSION, 1)
                .addAbility(IToolHarvestAbility.SILK, 0)
                .addAbility(IToolHarvestAbility.LUCK, 0)
                .addAbility(IWeaponAbility.BEHEADER, 0));
        shovel("cobalt_shovel", COBALT, 3.5F, item -> item
                .addAbility(IToolAreaAbility.RECURSION, 1)
                .addAbility(IToolHarvestAbility.SILK, 0)
                .addAbility(IToolHarvestAbility.LUCK, 0));
        hoe("cobalt_hoe", COBALT);
    }

    private ToolRegistration() { }

    /** Registers the tools and the ability activation listeners on the mod bus. Safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        SpecialToolRegistration.register(modBus);
        // The original ItemCatalog lives in com.hbm.items.tool; the catalog slice is chained here
        // because HbmPort is owned by the merge step.
        BobmazonRegistration.register(modBus);
        modBus.addListener(ToolRegistration::addCreativeItems);
    }

    private static void sword(String name, HbmToolMaterial material, float totalDamage, Consumer<HbmSwordItem> abilities) {
        register(name, () -> {
            HbmSwordItem item = new HbmSwordItem(material, totalDamage - 1F, SWORD_SPEED);
            if (abilities != null) abilities.accept(item);
            return item;
        }, SWORDS);
    }

    private static void pickaxe(String name, HbmToolMaterial material, float totalDamage, Consumer<HbmPickaxeItem> abilities) {
        register(name, () -> {
            HbmPickaxeItem item = new HbmPickaxeItem(material, totalDamage - 1F, PICKAXE_SPEED);
            if (abilities != null) abilities.accept(item);
            return item;
        }, TOOLS);
    }

    private static void axe(String name, HbmToolMaterial material, float totalDamage, Consumer<HbmAxeItem> abilities) {
        register(name, () -> {
            HbmAxeItem item = new HbmAxeItem(material, totalDamage - 1F, AXE_SPEED);
            if (abilities != null) abilities.accept(item);
            return item;
        }, TOOLS);
    }

    private static void shovel(String name, HbmToolMaterial material, float totalDamage, Consumer<HbmShovelItem> abilities) {
        register(name, () -> {
            HbmShovelItem item = new HbmShovelItem(material, totalDamage - 1F, SHOVEL_SPEED);
            if (abilities != null) abilities.accept(item);
            return item;
        }, TOOLS);
    }

    /** Hoes use the original material, have no abilities and keep the vanilla hoe damage total of 1. */
    private static void hoe(String name, HbmToolMaterial material) {
        register(name, () -> new HoeItem(material, 0, HOE_SPEED, new Item.Properties()), TOOLS);
    }

    private static void register(String name, Supplier<Item> factory, List<RegistryObject<Item>> tab) {
        RegistryObject<Item> item = ITEMS.register(name, factory);
        ITEM_MAP.put(name, item);
        tab.add(item);
    }

    public static Item item(String name) {
        RegistryObject<Item> item = ITEM_MAP.get(name);
        return item == null ? null : item.get();
    }

    /** Everything this slice contributes to the creative tabs; the listener and tests read this. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : SWORDS) items.add(item.get());
        for (RegistryObject<Item> item : TOOLS) items.add(item.get());
        return items;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) SWORDS.forEach(event::accept);
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) TOOLS.forEach(event::accept);
    }
}
