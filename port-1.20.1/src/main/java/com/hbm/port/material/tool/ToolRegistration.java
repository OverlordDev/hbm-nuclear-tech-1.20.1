package com.hbm.port.material.tool;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ShovelItem;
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
 * Steel, titanium and cobalt tool sets from {@code ModItems} and {@code MainRegistry}.
 *
 * <p>The three {@link HbmToolMaterial}s carry the original 1.7.10 {@code ToolMaterial} values
 * (harvest level 3; uses 750/1000/750; efficiency 8.0/9.0/9.0; enchantability 10/15/60). The
 * fifteen items are 1.20.1 {@code SwordItem}, {@code PickaxeItem}, {@code AxeItem},
 * {@code ShovelItem} and {@code HoeItem} instances with no ability layer. The attack damage totals
 * are the original {@code ItemSwordAbility}/{@code ItemToolAbility} constructor values; 1.20.1 adds
 * the player's base 1, so the item modifier is the total minus 1. Only swords and pickaxes need the
 * small float subclasses because their 1.20.1 constructors take an {@code int} damage.</p>
 *
 * <p>Attack speed did not exist in 1.7.10. The port uses the vanilla speed of the diamond tool of
 * each class (sword -2.4, pickaxe -2.8, axe -3.0, shovel -3.0, hoe 0.0), matching the original
 * harvest level 3. Hoes keep the vanilla hoe damage total of 1 and the original material stats.</p>
 *
 * <p>The HBM ability system (RECURSION, BEHEADER, STUN, SILK, LUCK, ...) is not ported, so these
 * tools have no area mining, no beheading, no stun and no built-in silk touch/luck. Vanilla
 * enchantments still work. The original material/per-block dig-speed override is also omitted in
 * favour of the 1.20.1 block tags; see {@code merge/tools/NOTES.md}.</p>
 *
 * <p>HbmPort is outside this slice, so the class attaches itself to the mod bus through
 * {@link Mod.EventBusSubscriber}. {@link #register(IEventBus)} is idempotent in case the central
 * mod class starts calling it too.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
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
        sword("steel_sword", STEEL, 6.0F);
        pickaxe("steel_pickaxe", STEEL, 4.0F);
        axe("steel_axe", STEEL, 5.0F);
        shovel("steel_shovel", STEEL, 3.0F);
        hoe("steel_hoe", STEEL);

        sword("titanium_sword", TITANIUM, 6.5F);
        pickaxe("titanium_pickaxe", TITANIUM, 4.5F);
        axe("titanium_axe", TITANIUM, 5.5F);
        shovel("titanium_shovel", TITANIUM, 3.5F);
        hoe("titanium_hoe", TITANIUM);

        sword("cobalt_sword", COBALT, 12.0F);
        pickaxe("cobalt_pickaxe", COBALT, 4.0F);
        axe("cobalt_axe", COBALT, 6.0F);
        shovel("cobalt_shovel", COBALT, 3.5F);
        hoe("cobalt_hoe", COBALT);
    }

    private ToolRegistration() { }

    /** Registers the tools on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(ToolRegistration::addCreativeItems);
    }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    private static void sword(String name, HbmToolMaterial material, float totalDamage) {
        register(name, () -> new HbmSwordItem(material, totalDamage - 1F, SWORD_SPEED), SWORDS);
    }

    private static void pickaxe(String name, HbmToolMaterial material, float totalDamage) {
        register(name, () -> new HbmPickaxeItem(material, totalDamage - 1F, PICKAXE_SPEED), TOOLS);
    }

    private static void axe(String name, HbmToolMaterial material, float totalDamage) {
        register(name, () -> new AxeItem(material, totalDamage - 1F, AXE_SPEED, new Item.Properties()), TOOLS);
    }

    private static void shovel(String name, HbmToolMaterial material, float totalDamage) {
        register(name, () -> new ShovelItem(material, totalDamage - 1F, SHOVEL_SPEED, new Item.Properties()), TOOLS);
    }

    /** Hoes use the original material and the vanilla hoe damage total of 1. */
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
