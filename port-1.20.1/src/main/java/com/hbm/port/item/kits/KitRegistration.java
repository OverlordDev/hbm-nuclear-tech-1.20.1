package com.hbm.port.item.kits;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.kits.StatueBlock;
import com.hbm.port.block.kits.StatueEntity;
import com.hbm.port.missile.MissileItem;
import com.hbm.port.missile.MissileItem.MissileTier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the kits slice: the twenty {@code ItemStarterKit} kits, {@code kit_custom},
 * the jetpack family and nine flattened parts, {@code wings_limp}/{@code wings_murk}, the two
 * launcher structure cores, the {@code spawn_chopper}/{@code spawn_ufo} spawn items (wired to the
 * real mobs2 entities by {@code ItemSpawnMob}),
 * {@code book_of_}, {@code mese_pickaxe}, {@code ntm_dirt}, {@code survey_scanner},
 * {@code inf_water(_mk2)}, {@code watch}, {@code weapon_pipe_lead}, {@code crucible}, the
 * euphemium armor set, the five inert micro missiles used by the missile kit, and the hidden
 * {@code statue_elb_f} block (registered under the original Java field name because the 1.7.10
 * {@code #undef} id is not a legal 1.20.1 resource location).
 *
 * <p>{@link HbmPort} calls the guarded {@link #register(IEventBus)} on the mod bus.</p>
 */
public final class KitRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    public static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static final List<RegistryObject<Item>> CREATIVE_TOOLS = new ArrayList<>();
    private static final List<RegistryObject<Item>> CREATIVE_COMBAT = new ArrayList<>();
    private static final List<RegistryObject<Block>> CREATIVE_BLOCKS = new ArrayList<>();

    public static final RegistryObject<Item> KIT_CUSTOM = register("kit_custom",
            () -> new KitCustomItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> BOOK_OF = register("book_of_", BookItem::new);

    public static final RegistryObject<Block> STRUCT_LAUNCHER_CORE = block("struct_launcher_core",
            () -> new Block(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()), true);
    public static final RegistryObject<Block> STRUCT_LAUNCHER_CORE_LARGE = block("struct_launcher_core_large",
            () -> new Block(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()), true);
    public static final RegistryObject<Block> NTM_DIRT = block("ntm_dirt",
            () -> new Block(BlockBehaviour.Properties.of().strength(0.5F).sound(SoundType.GRAVEL)), false);
    public static final RegistryObject<Block> STATUE = block("statue_elb_f",
            () -> new StatueBlock(BlockBehaviour.Properties.of().strength(-1.0F, 3_600_000.0F)
                    .sound(SoundType.METAL).noOcclusion()), false);

    public static final RegistryObject<BlockEntityType<StatueEntity>> STATUE_ENTITY = BLOCK_ENTITIES.register(
            "statue_elb_f", () -> BlockEntityType.Builder.of(StatueEntity::new, STATUE.get()).build(null));
    public static final RegistryObject<MenuType<BookMenu>> BOOK_MENU = MENUS.register("book_of_",
            () -> IForgeMenuType.create(BookMenu::new));

    static {
        for (StarterKitItem.Kind kind : StarterKitItem.Kind.values()) {
            RegistryObject<Item> item = register(kind.id(),
                    () -> new StarterKitItem(kind, new Item.Properties().stacksTo(1)));
            CREATIVE_TOOLS.add(item);
        }
        register("jetpack_tank", JetpackTankItem::new);
        CREATIVE_TOOLS.add(ITEM_MAP.get("jetpack_tank"));
        for (JetpackItem.Kind kind : JetpackItem.Kind.values()) {
            RegistryObject<Item> item = register(kind.id, () -> new JetpackItem(kind));
            CREATIVE_COMBAT.add(item);
        }
        RegistryObject<Item> modular = register("jetpack_modular", ModularJetpackItem::new);
        CREATIVE_COMBAT.add(modular);
        for (JetpackPartType part : JetpackPartType.values()) {
            RegistryObject<Item> item = register(part.id, () -> new JetpackPartItem(part));
            CREATIVE_COMBAT.add(item);
        }
        CREATIVE_COMBAT.add(register("wings_limp", () -> new WingsItem(false)));
        CREATIVE_COMBAT.add(register("wings_murk", () -> new WingsItem(true)));

        register("mese_pickaxe", MesePickaxeItem::new);
        CREATIVE_TOOLS.add(register("survey_scanner", SurveyScannerItem::new));
        CREATIVE_TOOLS.add(register("inf_water", () -> new InfiniteFluidItem(HbmFluids.WATER, 50, 1,
                new Item.Properties().stacksTo(1))));
        CREATIVE_TOOLS.add(register("inf_water_mk2", () -> new InfiniteFluidItem(HbmFluids.WATER, 500, 1,
                new Item.Properties().stacksTo(1))));
        CREATIVE_TOOLS.add(register("fluid_barrel_infinite", () -> new InfiniteFluidItem(null, 1_000_000_000, 1, true,
                new Item.Properties().stacksTo(1))));
        register("watch", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
        register("weapon_pipe_lead", PipeLeadItem::new);
        CREATIVE_COMBAT.add(register("crucible", CrucibleSwordItem::new));

        register("euphemium_helmet", () -> new EuphemiumArmorItem(net.minecraft.world.item.ArmorItem.Type.HELMET));
        register("euphemium_plate", () -> new EuphemiumArmorItem(net.minecraft.world.item.ArmorItem.Type.CHESTPLATE));
        register("euphemium_legs", () -> new EuphemiumArmorItem(net.minecraft.world.item.ArmorItem.Type.LEGGINGS));
        register("euphemium_boots", () -> new EuphemiumArmorItem(net.minecraft.world.item.ArmorItem.Type.BOOTS));

        CREATIVE_COMBAT.add(register("missile_taint", () -> new MissileItem(com.hbm.port.missile.MissileSpecialType.TAINT)));
        CREATIVE_COMBAT.add(register("missile_micro", () -> new MissileItem(com.hbm.port.missile.MissileSpecialType.MICRONUCLEAR)));
        CREATIVE_COMBAT.add(register("missile_bhole", () -> new MissileItem(com.hbm.port.missile.MissileSpecialType.BLACKHOLE)));
        CREATIVE_COMBAT.add(register("missile_schrabidium", () -> new MissileItem(com.hbm.port.missile.MissileSpecialType.SCHRABIDIUM)));
        CREATIVE_COMBAT.add(register("missile_emp", () -> new MissileItem(com.hbm.port.missile.MissileSpecialType.EMP)));
        CREATIVE_TOOLS.add(register("spawn_chopper", () -> new com.hbm.port.entity.mob2.ItemSpawnMob(
                com.hbm.port.entity.mob2.ItemSpawnMob.Kind.CHOPPER)));
        CREATIVE_TOOLS.add(register("spawn_ufo", () -> new com.hbm.port.entity.mob2.ItemSpawnMob(
                com.hbm.port.entity.mob2.ItemSpawnMob.Kind.UFO)));
    }

    private static boolean registered;

    private KitRegistration() { }

    private static RegistryObject<Item> register(String id, Supplier<Item> factory) {
        RegistryObject<Item> object = ITEMS.register(id, factory);
        ITEM_MAP.put(id, object);
        return object;
    }

    private static RegistryObject<Block> block(String id, Supplier<Block> factory, boolean creative) {
        RegistryObject<Block> block = BLOCKS.register(id, factory);
        ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
        if (creative) CREATIVE_BLOCKS.add(block);
        return block;
    }

    public static synchronized void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(KitRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            for (RegistryObject<Item> item : CREATIVE_TOOLS) if (item.get() != null) event.accept(item);
        } else if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            for (RegistryObject<Item> item : CREATIVE_COMBAT) if (item.get() != null) event.accept(item);
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            for (RegistryObject<Block> block : CREATIVE_BLOCKS) event.accept(block.get());
        }
    }

    /** The item for a kits id, falling back to the shared registry for existing port items. */
    public static Item item(String id) {
        RegistryObject<Item> object = ITEM_MAP.get(id);
        if (object != null) return object.get();
        return BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, id));
    }

    public static List<String> ids() {
        return List.copyOf(ITEM_MAP.keySet());
    }

    public static List<Item> creativeTools() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : CREATIVE_TOOLS) items.add(item.get());
        return items;
    }

    public static List<Item> creativeCombat() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : CREATIVE_COMBAT) items.add(item.get());
        return items;
    }
}
