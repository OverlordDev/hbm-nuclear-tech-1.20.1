package com.hbm.port.block.bomb.nuke;

import com.hbm.port.client.tesr.Render2BlockItem;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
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
 * Registration of nuclear bomb stage 1: {@code nuke_gadget}, {@code nuke_boy}, {@code nuke_man} and
 * {@code nuke_mike}, their four block entities and menus, and the fourteen component items their
 * arming checks need.
 *
 * <p>Original values from {@code ModBlocks}: {@code Material.iron}, hardness 5, resistance 200,
 * textures {@code theGadget} / {@code lilBoy} / {@code fatMan} / {@code ivyMike}. The 1.7.10
 * texture names contain uppercase letters, which 1.20.1 resource locations reject, so the port
 * textures are {@code the_gadget} / {@code lil_boy} / {@code fat_man} / {@code ivy_mike} (same
 * pixels). The component items are {@code ModItems} entries with their original stack sizes,
 * rarities and textures; {@code mike_deut}'s {@code tank_steel} container item is omitted because
 * that item does not exist in this port.</p>
 *
 * <p>Recipes: the original assembly-machine recipes for the four bombs need {@code sphere_steel},
 * {@code pedestal_steel}, the {@code fins_*} set, the controller circuit and the shell/paint
 * oredict entries, none of which exist in the port, so the bombs and components are creative only
 * (documented in {@code merge/nukebombs/NOTES.md}). The original {@code MainRegistry.nukeTab} does
 * not exist; the items are added to the vanilla Combat tab, like the explosives slice.</p>
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited: {@link NukeBombEvents} calls
 * {@link #register(IEventBus)} from {@code FMLConstructModEvent}, and the guard makes a second call
 * harmless.</p>
 */
public final class NukeBombRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    private static final Map<NukeBombKind, RegistryObject<Block>> BLOCKS_BY_KIND = new EnumMap<>(NukeBombKind.class);
    private static final Map<NukeBombKind, RegistryObject<Item>> ITEMS_BY_KIND = new EnumMap<>(NukeBombKind.class);
    private static final Map<NukeBombKind, RegistryObject<BlockEntityType<NukeBombEntity>>> ENTITIES_BY_KIND = new EnumMap<>(NukeBombKind.class);
    private static final Map<NukeBombKind, RegistryObject<MenuType<NukeBombMenu>>> MENUS_BY_KIND = new EnumMap<>(NukeBombKind.class);

    public static final RegistryObject<Block> NUKE_GADGET = bombBlock(NukeBombKind.GADGET);
    public static final RegistryObject<Block> NUKE_BOY = bombBlock(NukeBombKind.BOY);
    public static final RegistryObject<Block> NUKE_MAN = bombBlock(NukeBombKind.MAN);
    public static final RegistryObject<Block> NUKE_MIKE = bombBlock(NukeBombKind.MIKE);

    public static final RegistryObject<Item> NUKE_GADGET_ITEM = bombItem(NukeBombKind.GADGET, NUKE_GADGET);
    public static final RegistryObject<Item> NUKE_BOY_ITEM = bombItem(NukeBombKind.BOY, NUKE_BOY);
    public static final RegistryObject<Item> NUKE_MAN_ITEM = bombItem(NukeBombKind.MAN, NUKE_MAN);
    public static final RegistryObject<Item> NUKE_MIKE_ITEM = bombItem(NukeBombKind.MIKE, NUKE_MIKE);

    public static final RegistryObject<BlockEntityType<NukeBombEntity>> GADGET_ENTITY = bombEntity(NukeBombKind.GADGET, NUKE_GADGET);
    public static final RegistryObject<BlockEntityType<NukeBombEntity>> BOY_ENTITY = bombEntity(NukeBombKind.BOY, NUKE_BOY);
    public static final RegistryObject<BlockEntityType<NukeBombEntity>> MAN_ENTITY = bombEntity(NukeBombKind.MAN, NUKE_MAN);
    public static final RegistryObject<BlockEntityType<NukeBombEntity>> MIKE_ENTITY = bombEntity(NukeBombKind.MIKE, NUKE_MIKE);

    public static final RegistryObject<MenuType<NukeBombMenu>> MENU_GADGET = bombMenu(NukeBombKind.GADGET);
    public static final RegistryObject<MenuType<NukeBombMenu>> MENU_BOY = bombMenu(NukeBombKind.BOY);
    public static final RegistryObject<MenuType<NukeBombMenu>> MENU_MAN = bombMenu(NukeBombKind.MAN);
    public static final RegistryObject<MenuType<NukeBombMenu>> MENU_MIKE = bombMenu(NukeBombKind.MIKE);

    /* ------------------------------------------------------------------ components */

    /** {@code ModItems.early_explosive_lenses}: stack 64, texture {@code gadget_explosive8}. */
    public static final RegistryObject<Item> EARLY_LENSES = ITEMS.register("early_explosive_lenses",
            () -> new Item(new Item.Properties()));
    /** {@code ModItems.explosive_lenses}: stack 64, texture {@code man_explosive8}. */
    public static final RegistryObject<Item> EXPLOSIVE_LENSES = ITEMS.register("explosive_lenses",
            () -> new Item(new Item.Properties()));
    /** {@code ModItems.gadget_wireing}: stack 1. */
    public static final RegistryObject<Item> GADGET_WIRING = single("gadget_wireing", Rarity.COMMON);
    /** {@code ModItems.gadget_core}: stack 1, uncommon. */
    public static final RegistryObject<Item> GADGET_CORE = single("gadget_core", Rarity.UNCOMMON);
    /** {@code ModItems.boy_igniter}: stack 1. */
    public static final RegistryObject<Item> BOY_IGNITER = single("boy_igniter", Rarity.COMMON);
    /** {@code ModItems.boy_propellant}: stack 1. */
    public static final RegistryObject<Item> BOY_PROPELLANT = single("boy_propellant", Rarity.COMMON);
    /** {@code ModItems.boy_bullet}: stack 1, uncommon. */
    public static final RegistryObject<Item> BOY_BULLET = single("boy_bullet", Rarity.UNCOMMON);
    /** {@code ModItems.boy_target}: stack 1, uncommon. */
    public static final RegistryObject<Item> BOY_TARGET = single("boy_target", Rarity.UNCOMMON);
    /** {@code ModItems.boy_shielding}: stack 1. */
    public static final RegistryObject<Item> BOY_SHIELDING = single("boy_shielding", Rarity.COMMON);
    /** {@code ModItems.man_igniter}: stack 1. */
    public static final RegistryObject<Item> MAN_IGNITER = single("man_igniter", Rarity.COMMON);
    /** {@code ModItems.man_core}: stack 1, uncommon. */
    public static final RegistryObject<Item> MAN_CORE = single("man_core", Rarity.UNCOMMON);
    /** {@code ModItems.mike_core}: stack 1. */
    public static final RegistryObject<Item> MIKE_CORE = single("mike_core", Rarity.COMMON);
    /** {@code ModItems.mike_deut}: stack 1. */
    public static final RegistryObject<Item> MIKE_DEUT = single("mike_deut", Rarity.COMMON);
    /** {@code ModItems.mike_cooling_unit}: stack 1. */
    public static final RegistryObject<Item> MIKE_COOLING_UNIT = single("mike_cooling_unit", Rarity.COMMON);

    private static boolean registered;

    private NukeBombRegistration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(NukeBombRegistration::addCreativeItems);
        modBus.addListener(NukeBombRegistration::clientSetup);
        // Nuclear bomb stage 2 (nuke_custom .. nuke_fstbmb); HbmPort only knows this entry point.
        NukeBomb2Registration.register(modBus);
    }

    private static RegistryObject<Block> bombBlock(NukeBombKind kind) {
        RegistryObject<Block> block = BLOCKS.register(kind.id(), () -> new NukeBombBlock(
                BlockBehaviour.Properties.of().strength(5.0F, 200.0F).sound(SoundType.METAL)
                        .requiresCorrectToolForDrops().noOcclusion(), kind));
        BLOCKS_BY_KIND.put(kind, block);
        return block;
    }

    private static RegistryObject<Item> bombItem(NukeBombKind kind, RegistryObject<Block> block) {
        RegistryObject<Item> item = ITEMS.register(kind.id(), () -> new Render2BlockItem(block.get(), new Item.Properties()));
        ITEMS_BY_KIND.put(kind, item);
        return item;
    }

    private static RegistryObject<BlockEntityType<NukeBombEntity>> bombEntity(NukeBombKind kind,
            RegistryObject<Block> block) {
        RegistryObject<BlockEntityType<NukeBombEntity>> entity = BLOCK_ENTITIES.register(
                "tileentity_" + kind.id(), () -> BlockEntityType.Builder
                        .of(NukeBombEntity::new, block.get()).build(null));
        ENTITIES_BY_KIND.put(kind, entity);
        return entity;
    }

    private static RegistryObject<MenuType<NukeBombMenu>> bombMenu(NukeBombKind kind) {
        RegistryObject<MenuType<NukeBombMenu>> menu = MENUS.register(kind.id(),
                () -> new MenuType<>((id, inventory) -> new NukeBombMenu(id, inventory, kind),
                        FeatureFlags.DEFAULT_FLAGS));
        MENUS_BY_KIND.put(kind, menu);
        return menu;
    }

    private static RegistryObject<Item> single(String id, Rarity rarity) {
        return ITEMS.register(id, () -> new Item(new Item.Properties().stacksTo(1).rarity(rarity)));
    }

    public static Block block(NukeBombKind kind) { return BLOCKS_BY_KIND.get(kind).get(); }
    public static Item item(NukeBombKind kind) { return ITEMS_BY_KIND.get(kind).get(); }
    public static BlockEntityType<NukeBombEntity> entityType(NukeBombKind kind) { return ENTITIES_BY_KIND.get(kind).get(); }
    public static MenuType<NukeBombMenu> menu(NukeBombKind kind) { return MENUS_BY_KIND.get(kind).get(); }

    /** The four bombs and the fourteen components, in the original nuke-tab order. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        items.add(NUKE_GADGET_ITEM.get());
        items.add(NUKE_BOY_ITEM.get());
        items.add(NUKE_MAN_ITEM.get());
        items.add(NUKE_MIKE_ITEM.get());
        items.add(EARLY_LENSES.get());
        items.add(EXPLOSIVE_LENSES.get());
        items.add(GADGET_WIRING.get());
        items.add(GADGET_CORE.get());
        items.add(BOY_SHIELDING.get());
        items.add(BOY_TARGET.get());
        items.add(BOY_BULLET.get());
        items.add(BOY_PROPELLANT.get());
        items.add(BOY_IGNITER.get());
        items.add(MAN_IGNITER.get());
        items.add(MAN_CORE.get());
        items.add(MIKE_CORE.get());
        items.add(MIKE_DEUT.get());
        items.add(MIKE_COOLING_UNIT.get());
        return items;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.COMBAT) return;
        creativeItems().forEach(event::accept);
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(NukeBombClient::registerScreens);
    }
}
