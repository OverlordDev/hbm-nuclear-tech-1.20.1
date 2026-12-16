package com.hbm.port.block.bomb.nuke;

import com.hbm.port.client.tesr.Render2BlockItem;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.reactorlegacy.BreedingRodItem;
import com.hbm.port.material.missing2.MissingItems2Registration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of nuclear bomb stage 2: {@code nuke_custom}, {@code nuke_fleija}, {@code nuke_tsar},
 * {@code nuke_prototype}, {@code nuke_solinium}, {@code nuke_n2} and {@code nuke_fstbmb}, their
 * block entities and menus, the component items the arming checks need, and the four effect entity
 * types plus the falling custom bomb.
 *
 * <p>Original block values from {@code ModBlocks}: {@code Material.iron}, hardness 5, resistance
 * 200; texture paths {@code custom}, {@code fleija}, {@code tsarBomba} (ported as
 * {@code tsar_bomba}), {@code prototype}, {@code nuke_solinium}, {@code nuke_n2},
 * {@code nuke_fstbmb}. Recipes: every original assembly-machine recipe needs unported ingredients
 * (explosive lens sets, steel shells, circuits, Schrabidium plates), so the bombs and their
 * components are creative only, like stage 1. {@code explosive_lenses}/{@code man_core} are stage-1
 * items and are reused rather than registered twice; {@code cell_sas3} comes from the missing-items
 * slice.</p>
 *
 * <p>The 1.7.10 {@code rod_quad} item used item damage for its breeding-rod variants. The port has
 * no damage subtypes, so the three variants the prototype needs are separate items named after the
 * original {@code BreedingRodType} constants; {@code NukeBomb2Logic} documents the mapping.</p>
 */
public final class NukeBomb2Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, HbmPort.MOD_ID);

    private static final Map<NukeBomb2Kind, RegistryObject<Block>> BLOCKS_BY_KIND = new EnumMap<>(NukeBomb2Kind.class);
    private static final Map<NukeBomb2Kind, RegistryObject<Item>> ITEMS_BY_KIND = new EnumMap<>(NukeBomb2Kind.class);
    private static final Map<NukeBomb2Kind, RegistryObject<BlockEntityType<NukeBomb2Entity>>> ENTITIES_BY_KIND = new EnumMap<>(NukeBomb2Kind.class);
    private static final Map<NukeBomb2Kind, RegistryObject<MenuType<NukeBomb2Menu>>> MENUS_BY_KIND = new EnumMap<>(NukeBomb2Kind.class);

    public static final RegistryObject<Block> NUKE_CUSTOM = bombBlock(NukeBomb2Kind.CUSTOM);
    public static final RegistryObject<Block> NUKE_FLEIJA = bombBlock(NukeBomb2Kind.FLEIJA);
    public static final RegistryObject<Block> NUKE_TSAR = bombBlock(NukeBomb2Kind.TSAR);
    public static final RegistryObject<Block> NUKE_PROTOTYPE = bombBlock(NukeBomb2Kind.PROTOTYPE);
    public static final RegistryObject<Block> NUKE_SOLINIUM = bombBlock(NukeBomb2Kind.SOLINIUM);
    public static final RegistryObject<Block> NUKE_N2 = bombBlock(NukeBomb2Kind.N2);
    public static final RegistryObject<Block> NUKE_FSTBMB = bombBlock(NukeBomb2Kind.BALEFIRE);

    public static final RegistryObject<Item> NUKE_CUSTOM_ITEM = bombItem(NukeBomb2Kind.CUSTOM, NUKE_CUSTOM);
    public static final RegistryObject<Item> NUKE_FLEIJA_ITEM = bombItem(NukeBomb2Kind.FLEIJA, NUKE_FLEIJA);
    public static final RegistryObject<Item> NUKE_TSAR_ITEM = bombItem(NukeBomb2Kind.TSAR, NUKE_TSAR);
    /** {@code ItemPrototypeBlock}: the original block item with its three tooltip lines. */
    public static final RegistryObject<Item> NUKE_PROTOTYPE_ITEM = prototypeItem();
    public static final RegistryObject<Item> NUKE_SOLINIUM_ITEM = bombItem(NukeBomb2Kind.SOLINIUM, NUKE_SOLINIUM);
    public static final RegistryObject<Item> NUKE_N2_ITEM = bombItem(NukeBomb2Kind.N2, NUKE_N2);
    public static final RegistryObject<Item> NUKE_FSTBMB_ITEM = bombItem(NukeBomb2Kind.BALEFIRE, NUKE_FSTBMB);

    public static final RegistryObject<BlockEntityType<NukeBomb2Entity>> CUSTOM_ENTITY = bombEntity(NukeBomb2Kind.CUSTOM, NUKE_CUSTOM);
    public static final RegistryObject<BlockEntityType<NukeBomb2Entity>> FLEIJA_ENTITY = bombEntity(NukeBomb2Kind.FLEIJA, NUKE_FLEIJA);
    public static final RegistryObject<BlockEntityType<NukeBomb2Entity>> TSAR_ENTITY = bombEntity(NukeBomb2Kind.TSAR, NUKE_TSAR);
    public static final RegistryObject<BlockEntityType<NukeBomb2Entity>> PROTOTYPE_ENTITY = bombEntity(NukeBomb2Kind.PROTOTYPE, NUKE_PROTOTYPE);
    public static final RegistryObject<BlockEntityType<NukeBomb2Entity>> SOLINIUM_ENTITY = bombEntity(NukeBomb2Kind.SOLINIUM, NUKE_SOLINIUM);
    public static final RegistryObject<BlockEntityType<NukeBomb2Entity>> N2_ENTITY = bombEntity(NukeBomb2Kind.N2, NUKE_N2);
    public static final RegistryObject<BlockEntityType<NukeBomb2Entity>> BALEFIRE_ENTITY = bombEntity(NukeBomb2Kind.BALEFIRE, NUKE_FSTBMB);

    public static final RegistryObject<MenuType<NukeBomb2Menu>> MENU_CUSTOM = bombMenu(NukeBomb2Kind.CUSTOM);
    public static final RegistryObject<MenuType<NukeBomb2Menu>> MENU_FLEIJA = bombMenu(NukeBomb2Kind.FLEIJA);
    public static final RegistryObject<MenuType<NukeBomb2Menu>> MENU_TSAR = bombMenu(NukeBomb2Kind.TSAR);
    public static final RegistryObject<MenuType<NukeBomb2Menu>> MENU_PROTOTYPE = bombMenu(NukeBomb2Kind.PROTOTYPE);
    public static final RegistryObject<MenuType<NukeBomb2Menu>> MENU_SOLINIUM = bombMenu(NukeBomb2Kind.SOLINIUM);
    public static final RegistryObject<MenuType<NukeBomb2Menu>> MENU_N2 = bombMenu(NukeBomb2Kind.N2);
    public static final RegistryObject<MenuType<NukeBomb2Menu>> MENU_BALEFIRE = bombMenu(NukeBomb2Kind.BALEFIRE);

    /* ------------------------------------------------------------------ components */

    /** {@code ModItems.tsar_core}: stack 1. */
    public static final RegistryObject<Item> TSAR_CORE = single("tsar_core");
    /** {@code ModItems.fleija_igniter}: stack 1. */
    public static final RegistryObject<Item> FLEIJA_IGNITER = part("fleija_igniter", NukeBomb2Kind.FLEIJA, Rarity.COMMON);
    /** {@code ModItems.fleija_propellant}: stack 1, rare. */
    public static final RegistryObject<Item> FLEIJA_PROPELLANT = part("fleija_propellant", NukeBomb2Kind.FLEIJA, Rarity.RARE);
    /** {@code ModItems.fleija_core}: stack 1. */
    public static final RegistryObject<Item> FLEIJA_CORE = part("fleija_core", NukeBomb2Kind.FLEIJA, Rarity.COMMON);
    /** {@code ModItems.solinium_igniter}: stack 1. */
    public static final RegistryObject<Item> SOLINIUM_IGNITER = part("solinium_igniter", NukeBomb2Kind.SOLINIUM, Rarity.COMMON);
    /** {@code ModItems.solinium_propellant}: stack 1. */
    public static final RegistryObject<Item> SOLINIUM_PROPELLANT = part("solinium_propellant", NukeBomb2Kind.SOLINIUM, Rarity.COMMON);
    /** {@code ModItems.solinium_core}: stack 1. */
    public static final RegistryObject<Item> SOLINIUM_CORE = part("solinium_core", NukeBomb2Kind.SOLINIUM, Rarity.COMMON);
    /** {@code ModItems.n2_charge}: stack 1. */
    public static final RegistryObject<Item> N2_CHARGE = part("n2_charge", NukeBomb2Kind.N2, Rarity.COMMON);
    /** {@code ModItems.egg_balefire}: stack 1. */
    public static final RegistryObject<Item> EGG_BALEFIRE = single("egg_balefire");
    /** {@code ModItems.egg_balefire_shard}: stack 16. */
    public static final RegistryObject<Item> EGG_BALEFIRE_SHARD = ITEMS.register("egg_balefire_shard",
            () -> new Item(new Item.Properties().stacksTo(16)));
    /** {@code ModItems.battery_spark}: stack 1. */
    public static final RegistryObject<Item> BATTERY_SPARK = single("battery_spark");
    /** {@code ModItems.battery_trixite}: stack 1. */
    public static final RegistryObject<Item> BATTERY_TRIXITE = single("battery_trixite");
    /** {@code ModItems.igniter}: stack 1, the prototype's hand trigger. */
    public static final RegistryObject<Item> IGNITER = ITEMS.register("igniter",
            () -> new NukeLoreItem(new Item.Properties().stacksTo(1)));
    /** {@code ModItems.rod_quad} variant {@code BreedingRodType.LEAD}: stack 64, empty quad rod remainder. */
    public static final RegistryObject<Item> ROD_QUAD_LEAD = breedingRodQuad("rod_quad_lead", BreedingRodItem.Type.LEAD);
    /** {@code ModItems.rod_quad} variant {@code BreedingRodType.URANIUM}: stack 64, empty quad rod remainder. */
    public static final RegistryObject<Item> ROD_QUAD_URANIUM = breedingRodQuad("rod_quad_uranium", BreedingRodItem.Type.URANIUM);
    /** {@code ModItems.rod_quad} variant {@code BreedingRodType.NP237}: stack 64, empty quad rod remainder. */
    public static final RegistryObject<Item> ROD_QUAD_NP237 = breedingRodQuad("rod_quad_np237", BreedingRodItem.Type.NP237);

    /** {@code ModItems.custom_tnt}: stack 1. */
    public static final RegistryObject<Item> CUSTOM_TNT = single("custom_tnt");
    /** {@code ModItems.custom_nuke}: stack 1. */
    public static final RegistryObject<Item> CUSTOM_NUKE = single("custom_nuke");
    /** {@code ModItems.custom_hydro}: stack 1. */
    public static final RegistryObject<Item> CUSTOM_HYDRO = single("custom_hydro");
    /** {@code ModItems.custom_amat}: stack 1. */
    public static final RegistryObject<Item> CUSTOM_AMAT = single("custom_amat");
    /** {@code ModItems.custom_dirty}: stack 1. */
    public static final RegistryObject<Item> CUSTOM_DIRTY = single("custom_dirty");
    /** {@code ModItems.custom_schrab}: stack 1. */
    public static final RegistryObject<Item> CUSTOM_SCHRAB = single("custom_schrab");
    /** {@code ModItems.custom_fall}: stack 1, drop-on-activation upgrade. */
    public static final RegistryObject<Item> CUSTOM_FALL = ITEMS.register("custom_fall",
            () -> new NukeLoreItem(new Item.Properties().stacksTo(1)));

    /* ------------------------------------------------------------------ effect entities */

    /** {@code EntityMappings.entity_nuke_mk3}. */
    public static final RegistryObject<EntityType<NukeMK3Explosion>> MK3_EXPLOSION =
            ENTITY_TYPES.register("entity_nuke_mk3", () -> EntityType.Builder
                    .<NukeMK3Explosion>of(NukeMK3Explosion::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(64).updateInterval(1)
                    .build("entity_nuke_mk3"));
    /** {@code EntityMappings.entity_balefire}. */
    public static final RegistryObject<EntityType<NukeBalefireExplosion>> BALEFIRE_EXPLOSION =
            ENTITY_TYPES.register("entity_balefire", () -> EntityType.Builder
                    .<NukeBalefireExplosion>of(NukeBalefireExplosion::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(64).updateInterval(1)
                    .build("entity_balefire"));
    /** {@code EntityMappings.entity_falling_bomb}. */
    public static final RegistryObject<EntityType<NukeFallingBomb>> FALLING_BOMB =
            ENTITY_TYPES.register("entity_falling_bomb", () -> EntityType.Builder
                    .<NukeFallingBomb>of(NukeFallingBomb::new, MobCategory.MISC)
                    .sized(0.98F, 0.98F).clientTrackingRange(16).updateInterval(1)
                    .build("entity_falling_bomb"));
    /** {@code EntityMappings.entity_cloud_fleija}. */
    public static final RegistryObject<EntityType<NukeCloud>> CLOUD_FLEIJA =
            cloudType("entity_cloud_fleija");
    /** 1.7.10 registered the solinium cloud under the rainbow id; 1.20.1 needs a unique name. */
    public static final RegistryObject<EntityType<NukeCloud>> CLOUD_SOLINIUM =
            cloudType("entity_cloud_solinium");
    /** {@code EntityMappings.entity_cloud_rainbow}. */
    public static final RegistryObject<EntityType<NukeCloud>> CLOUD_RAINBOW =
            cloudType("entity_cloud_rainbow");

    /** {@code hbm:weapon.fstbmbPing}; lowercased for the 1.20.1 sound registry. */
    public static final SoundEvent FSTBMB_PING =
            SoundEvent.createVariableRangeEvent(new ResourceLocation("hbm", "weapon.fstbmb_ping"));
    /** {@code hbm:weapon.fstbmbStart}; lowercased for the 1.20.1 sound registry. */
    public static final SoundEvent FSTBMB_START =
            SoundEvent.createVariableRangeEvent(new ResourceLocation("hbm", "weapon.fstbmb_start"));

    static {
        SOUNDS.register("weapon.fstbmb_ping", () -> FSTBMB_PING);
        SOUNDS.register("weapon.fstbmb_start", () -> FSTBMB_START);
    }

    private static boolean registered;

    private NukeBomb2Registration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        ENTITY_TYPES.register(modBus);
        SOUNDS.register(modBus);
        modBus.addListener(NukeBomb2Registration::addCreativeItems);
        modBus.addListener(NukeBomb2Registration::clientSetup);
    }

    private static RegistryObject<Block> bombBlock(NukeBomb2Kind kind) {
        RegistryObject<Block> block = BLOCKS.register(kind.id(), () -> new NukeBomb2Block(
                BlockBehaviour.Properties.of().strength(5.0F, 200.0F).sound(SoundType.METAL)
                        .requiresCorrectToolForDrops().noOcclusion(), kind));
        BLOCKS_BY_KIND.put(kind, block);
        return block;
    }

    private static RegistryObject<Item> bombItem(NukeBomb2Kind kind, RegistryObject<Block> block) {
        RegistryObject<Item> item = ITEMS.register(kind.id(),
                () -> new Render2BlockItem(block.get(), new Item.Properties()));
        ITEMS_BY_KIND.put(kind, item);
        return item;
    }

    private static RegistryObject<Item> prototypeItem() {
        RegistryObject<Item> item = ITEMS.register(NukeBomb2Kind.PROTOTYPE.id(),
                () -> new NukePrototypeItem(NUKE_PROTOTYPE.get(), new Item.Properties()));
        ITEMS_BY_KIND.put(NukeBomb2Kind.PROTOTYPE, item);
        return item;
    }

    private static RegistryObject<BlockEntityType<NukeBomb2Entity>> bombEntity(NukeBomb2Kind kind,
            RegistryObject<Block> block) {
        RegistryObject<BlockEntityType<NukeBomb2Entity>> entity = BLOCK_ENTITIES.register(
                "tileentity_" + kind.id(), () -> BlockEntityType.Builder
                        .of(NukeBomb2Entity::new, block.get()).build(null));
        ENTITIES_BY_KIND.put(kind, entity);
        return entity;
    }

    private static RegistryObject<MenuType<NukeBomb2Menu>> bombMenu(NukeBomb2Kind kind) {
        RegistryObject<MenuType<NukeBomb2Menu>> menu = MENUS.register(kind.id(),
                () -> new MenuType<>((id, inventory) -> new NukeBomb2Menu(id, inventory, kind),
                        FeatureFlags.DEFAULT_FLAGS));
        MENUS_BY_KIND.put(kind, menu);
        return menu;
    }

    private static RegistryObject<EntityType<NukeCloud>> cloudType(String id) {
        return ENTITY_TYPES.register(id, () -> EntityType.Builder
                .<NukeCloud>of(NukeCloud::new, MobCategory.MISC)
                .sized(20.0F, 40.0F).clientTrackingRange(64).updateInterval(10).build(id));
    }

    private static RegistryObject<Item> single(String id) {
        return single(id, Rarity.COMMON);
    }

    private static RegistryObject<Item> single(String id, Rarity rarity) {
        return ITEMS.register(id, () -> new Item(new Item.Properties().stacksTo(1).rarity(rarity)));
    }

    /** {@code ModItems.rod_quad} variant shared with the prototype bomb and the breeder family. */
    private static RegistryObject<Item> breedingRodQuad(String id, BreedingRodItem.Type type) {
        return ITEMS.register(id, () -> {
            Item.Properties properties = new Item.Properties().stacksTo(64);
            Item empty = MissingItems2Registration.item("rod_quad_empty");
            if (empty != null) properties.craftRemainder(empty);
            return new BreedingRodItem(properties, type, BreedingRodItem.Size.QUAD);
        });
    }

    private static RegistryObject<Item> part(String id, NukeBomb2Kind bomb, Rarity rarity) {
        return ITEMS.register(id, () -> new NukeBombPartItem(
                new Item.Properties().stacksTo(1).rarity(rarity), bomb));
    }

    public static Block block(NukeBomb2Kind kind) { return BLOCKS_BY_KIND.get(kind).get(); }
    public static Item item(NukeBomb2Kind kind) { return ITEMS_BY_KIND.get(kind).get(); }
    public static BlockEntityType<NukeBomb2Entity> entityType(NukeBomb2Kind kind) { return ENTITIES_BY_KIND.get(kind).get(); }
    public static MenuType<NukeBomb2Menu> menu(NukeBomb2Kind kind) { return MENUS_BY_KIND.get(kind).get(); }

    public static EntityType<NukeCloud> cloudType(NukeCloud.CloudType type) {
        return switch (type) {
            case FLEIJA -> CLOUD_FLEIJA.get();
            case SOLINIUM -> CLOUD_SOLINIUM.get();
            case RAINBOW -> CLOUD_RAINBOW.get();
        };
    }

    /** {@code ModItems.cell_sas3}, registered by the missing-items slice. */
    public static Item cellSas3() { return MissingItems2Registration.item("cell_sas3"); }

    /** The seven bombs and their components, in the original nuke-tab order. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        items.add(NUKE_CUSTOM_ITEM.get());
        items.add(NUKE_FLEIJA_ITEM.get());
        items.add(NUKE_TSAR_ITEM.get());
        items.add(NUKE_PROTOTYPE_ITEM.get());
        items.add(NUKE_SOLINIUM_ITEM.get());
        items.add(NUKE_N2_ITEM.get());
        items.add(NUKE_FSTBMB_ITEM.get());
        items.add(TSAR_CORE.get());
        items.add(FLEIJA_IGNITER.get());
        items.add(FLEIJA_PROPELLANT.get());
        items.add(FLEIJA_CORE.get());
        items.add(SOLINIUM_IGNITER.get());
        items.add(SOLINIUM_PROPELLANT.get());
        items.add(SOLINIUM_CORE.get());
        items.add(N2_CHARGE.get());
        items.add(EGG_BALEFIRE.get());
        items.add(EGG_BALEFIRE_SHARD.get());
        items.add(BATTERY_SPARK.get());
        items.add(BATTERY_TRIXITE.get());
        items.add(IGNITER.get());
        items.add(ROD_QUAD_LEAD.get());
        items.add(ROD_QUAD_URANIUM.get());
        items.add(ROD_QUAD_NP237.get());
        items.add(CUSTOM_TNT.get());
        items.add(CUSTOM_NUKE.get());
        items.add(CUSTOM_HYDRO.get());
        items.add(CUSTOM_AMAT.get());
        items.add(CUSTOM_DIRTY.get());
        items.add(CUSTOM_SCHRAB.get());
        items.add(CUSTOM_FALL.get());
        return items;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) creativeItems().forEach(event::accept);
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(NukeBomb2Client::registerScreens);
    }
}
