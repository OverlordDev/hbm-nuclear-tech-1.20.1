package com.hbm.port.block.crane;

import com.hbm.port.HbmPort;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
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
 * Registration of the crane logistics slice.
 *
 * <p>Original {@code ModBlocks} values: every crane block is {@code Material.iron} with hardness
 * 5.0F and resistance 10.0F, so all eight use the port's metal properties. The ids are the original
 * {@code crane_extractor}, {@code crane_inserter}, {@code crane_grabber}, {@code crane_router},
 * {@code crane_boxer}, {@code crane_unboxer}, {@code crane_splitter} and {@code crane_partitioner};
 * the six GUI machines keep the original container keys through the lang fragments. The two
 * original metadata upgrades become six typed items because 1.20 removed item damage subtypes.</p>
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: this class self-registers from
 * {@link FMLConstructModEvent} through {@code @Mod.EventBusSubscriber} and also exposes the
 * required {@link #register(IEventBus)} entry point; the guard makes a second call harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class CraneRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    private static BlockBehaviour.Properties craneProperties() {
        return BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    public static final RegistryObject<Block> CRANE_EXTRACTOR = BLOCKS.register("crane_extractor",
            () -> new CraneExtractorBlock(craneProperties()));
    public static final RegistryObject<Block> CRANE_INSERTER = BLOCKS.register("crane_inserter",
            () -> new CraneInserterBlock(craneProperties()));
    public static final RegistryObject<Block> CRANE_GRABBER = BLOCKS.register("crane_grabber",
            () -> new CraneGrabberBlock(craneProperties()));
    public static final RegistryObject<Block> CRANE_ROUTER = BLOCKS.register("crane_router",
            () -> new CraneRouterBlock(craneProperties()));
    public static final RegistryObject<Block> CRANE_BOXER = BLOCKS.register("crane_boxer",
            () -> new CraneBoxerBlock(craneProperties()));
    public static final RegistryObject<Block> CRANE_UNBOXER = BLOCKS.register("crane_unboxer",
            () -> new CraneUnboxerBlock(craneProperties()));
    public static final RegistryObject<Block> CRANE_SPLITTER = BLOCKS.register("crane_splitter",
            () -> new CraneSplitterBlock(craneProperties()));
    public static final RegistryObject<Block> CRANE_PARTITIONER = BLOCKS.register("crane_partitioner",
            () -> new CranePartitionerBlock(craneProperties()));

    public static final RegistryObject<Item> CRANE_EXTRACTOR_ITEM = ITEMS.register("crane_extractor",
            () -> new CraneBlockItem(CRANE_EXTRACTOR.get(), new Item.Properties(), "block.hbm.crane_extractor.desc"));
    public static final RegistryObject<Item> CRANE_INSERTER_ITEM = ITEMS.register("crane_inserter",
            () -> new CraneBlockItem(CRANE_INSERTER.get(), new Item.Properties(), "block.hbm.crane_inserter.desc"));
    public static final RegistryObject<Item> CRANE_GRABBER_ITEM = ITEMS.register("crane_grabber",
            () -> new CraneBlockItem(CRANE_GRABBER.get(), new Item.Properties(), "block.hbm.crane_grabber.desc"));
    public static final RegistryObject<Item> CRANE_ROUTER_ITEM = ITEMS.register("crane_router",
            () -> new CraneBlockItem(CRANE_ROUTER.get(), new Item.Properties(), "block.hbm.crane_router.desc"));
    public static final RegistryObject<Item> CRANE_BOXER_ITEM = ITEMS.register("crane_boxer",
            () -> new CraneBlockItem(CRANE_BOXER.get(), new Item.Properties(), "block.hbm.crane_boxer.desc"));
    public static final RegistryObject<Item> CRANE_UNBOXER_ITEM = ITEMS.register("crane_unboxer",
            () -> new CraneBlockItem(CRANE_UNBOXER.get(), new Item.Properties(), "block.hbm.crane_unboxer.desc"));
    public static final RegistryObject<Item> CRANE_SPLITTER_ITEM = ITEMS.register("crane_splitter",
            () -> new CraneBlockItem(CRANE_SPLITTER.get(), new Item.Properties(), "block.hbm.crane_splitter.desc"));
    public static final RegistryObject<Item> CRANE_PARTITIONER_ITEM = ITEMS.register("crane_partitioner",
            () -> new CraneBlockItem(CRANE_PARTITIONER.get(), new Item.Properties(), "block.hbm.crane_partitioner.desc"));

    public static final RegistryObject<Item> UPGRADE_STACK_1 = ITEMS.register("upgrade_stack_1",
            () -> new CraneUpgradeItem(CraneUpgradeItem.Kind.STACK, 0));
    public static final RegistryObject<Item> UPGRADE_STACK_2 = ITEMS.register("upgrade_stack_2",
            () -> new CraneUpgradeItem(CraneUpgradeItem.Kind.STACK, 1));
    public static final RegistryObject<Item> UPGRADE_STACK_3 = ITEMS.register("upgrade_stack_3",
            () -> new CraneUpgradeItem(CraneUpgradeItem.Kind.STACK, 2));
    public static final RegistryObject<Item> UPGRADE_EJECTOR_1 = ITEMS.register("upgrade_ejector_1",
            () -> new CraneUpgradeItem(CraneUpgradeItem.Kind.EJECTOR, 0));
    public static final RegistryObject<Item> UPGRADE_EJECTOR_2 = ITEMS.register("upgrade_ejector_2",
            () -> new CraneUpgradeItem(CraneUpgradeItem.Kind.EJECTOR, 1));
    public static final RegistryObject<Item> UPGRADE_EJECTOR_3 = ITEMS.register("upgrade_ejector_3",
            () -> new CraneUpgradeItem(CraneUpgradeItem.Kind.EJECTOR, 2));

    public static final RegistryObject<BlockEntityType<CraneExtractorEntity>> CRANE_EXTRACTOR_ENTITY =
            BLOCK_ENTITIES.register("crane_extractor", () -> BlockEntityType.Builder.of(CraneExtractorEntity::new, CRANE_EXTRACTOR.get()).build(null));
    public static final RegistryObject<BlockEntityType<CraneInserterEntity>> CRANE_INSERTER_ENTITY =
            BLOCK_ENTITIES.register("crane_inserter", () -> BlockEntityType.Builder.of(CraneInserterEntity::new, CRANE_INSERTER.get()).build(null));
    public static final RegistryObject<BlockEntityType<CraneGrabberEntity>> CRANE_GRABBER_ENTITY =
            BLOCK_ENTITIES.register("crane_grabber", () -> BlockEntityType.Builder.of(CraneGrabberEntity::new, CRANE_GRABBER.get()).build(null));
    public static final RegistryObject<BlockEntityType<CraneRouterEntity>> CRANE_ROUTER_ENTITY =
            BLOCK_ENTITIES.register("crane_router", () -> BlockEntityType.Builder.of(CraneRouterEntity::new, CRANE_ROUTER.get()).build(null));
    public static final RegistryObject<BlockEntityType<CraneBoxerEntity>> CRANE_BOXER_ENTITY =
            BLOCK_ENTITIES.register("crane_boxer", () -> BlockEntityType.Builder.of(CraneBoxerEntity::new, CRANE_BOXER.get()).build(null));
    public static final RegistryObject<BlockEntityType<CraneUnboxerEntity>> CRANE_UNBOXER_ENTITY =
            BLOCK_ENTITIES.register("crane_unboxer", () -> BlockEntityType.Builder.of(CraneUnboxerEntity::new, CRANE_UNBOXER.get()).build(null));
    public static final RegistryObject<BlockEntityType<CraneSplitterEntity>> CRANE_SPLITTER_ENTITY =
            BLOCK_ENTITIES.register("crane_splitter", () -> BlockEntityType.Builder.of(CraneSplitterEntity::new, CRANE_SPLITTER.get()).build(null));
    public static final RegistryObject<BlockEntityType<CranePartitionerEntity>> CRANE_PARTITIONER_ENTITY =
            BLOCK_ENTITIES.register("crane_partitioner", () -> BlockEntityType.Builder.of(CranePartitionerEntity::new, CRANE_PARTITIONER.get()).build(null));

    public static final RegistryObject<MenuType<CraneExtractorMenu>> CRANE_EXTRACTOR_MENU = MENUS.register("crane_extractor",
            () -> IForgeMenuType.create(CraneExtractorMenu::new));
    public static final RegistryObject<MenuType<CraneInserterMenu>> CRANE_INSERTER_MENU = MENUS.register("crane_inserter",
            () -> IForgeMenuType.create(CraneInserterMenu::new));
    public static final RegistryObject<MenuType<CraneGrabberMenu>> CRANE_GRABBER_MENU = MENUS.register("crane_grabber",
            () -> IForgeMenuType.create(CraneGrabberMenu::new));
    public static final RegistryObject<MenuType<CraneRouterMenu>> CRANE_ROUTER_MENU = MENUS.register("crane_router",
            () -> IForgeMenuType.create(CraneRouterMenu::new));
    public static final RegistryObject<MenuType<CraneBoxerMenu>> CRANE_BOXER_MENU = MENUS.register("crane_boxer",
            () -> IForgeMenuType.create(CraneBoxerMenu::new));
    public static final RegistryObject<MenuType<CraneUnboxerMenu>> CRANE_UNBOXER_MENU = MENUS.register("crane_unboxer",
            () -> IForgeMenuType.create(CraneUnboxerMenu::new));

    private static boolean registered;

    private CraneRegistration() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(CraneRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.FUNCTIONAL_BLOCKS) return;
        event.accept(CRANE_EXTRACTOR_ITEM);
        event.accept(CRANE_INSERTER_ITEM);
        event.accept(CRANE_GRABBER_ITEM);
        event.accept(CRANE_ROUTER_ITEM);
        event.accept(CRANE_BOXER_ITEM);
        event.accept(CRANE_UNBOXER_ITEM);
        event.accept(CRANE_SPLITTER_ITEM);
        event.accept(CRANE_PARTITIONER_ITEM);
        event.accept(UPGRADE_STACK_1);
        event.accept(UPGRADE_STACK_2);
        event.accept(UPGRADE_STACK_3);
        event.accept(UPGRADE_EJECTOR_1);
        event.accept(UPGRADE_EJECTOR_2);
        event.accept(UPGRADE_EJECTOR_3);
    }
}
