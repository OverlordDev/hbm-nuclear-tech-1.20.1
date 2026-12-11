package com.hbm.port.machine.oil;

import com.hbm.port.HbmPort;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLModContainer;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the oil pumpjack, its invisible parts, the three oil deposit blocks, the
 * extraction pipe and the OIL/GAS producing cluster.
 *
 * <p>The task keeps {@code HbmPort} untouched, so this module subscribes itself to the mod event
 * bus instead of being called from the shared mod constructor. The static initialiser runs when
 * Forge loads the {@code @EventBusSubscriber} class during mod construction, which is before the
 * registry events; {@link #register(IEventBus)} stays available (and idempotent) for the future
 * central wiring.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class OilRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.ore_oil}: Material.rock, hardness 5, resistance 10, drops {@code oil_tar}. */
    public static final RegistryObject<Block> ORE_OIL = BLOCKS.register("ore_oil",
            () -> new OilDepositBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.STONE).requiresCorrectToolForDrops()));
    /** {@code ModBlocks.ore_oil_empty}: a plain stone-like block that drops itself. */
    public static final RegistryObject<Block> ORE_OIL_EMPTY = BLOCKS.register("ore_oil_empty",
            () -> new Block(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.STONE).requiresCorrectToolForDrops()));
    /** {@code ModBlocks.ore_oil_sand}: Material.sand, hardness 0.5, resistance 1, falls. */
    public static final RegistryObject<Block> ORE_OIL_SAND = BLOCKS.register("ore_oil_sand",
            () -> new FallingBlock(BlockBehaviour.Properties.of().strength(0.5F, 1.0F).sound(SoundType.SAND)));
    /** {@code ModBlocks.oil_pipe}: placed by the drill, no item and no drop. */
    public static final RegistryObject<Block> OIL_PIPE = BLOCKS.register("oil_pipe",
            () -> new Block(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL).noLootTable()));
    /** {@code ModBlocks.machine_pumpjack}: Material.iron, hardness 5, resistance 20. */
    public static final RegistryObject<Block> MACHINE_PUMPJACK = BLOCKS.register("machine_pumpjack",
            () -> new PumpjackBlock(BlockBehaviour.Properties.of().strength(5.0F, 20.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** Invisible dummy blocks of the 3D frame; only the four ports carry a block entity. */
    public static final RegistryObject<Block> MACHINE_PUMPJACK_PART = BLOCKS.register("machine_pumpjack_part",
            () -> new PumpjackPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 20.0F)
                    .sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));

    /** {@code ModItems.oil_tar}, crude subtype (metadata 0 in the original). */
    public static final RegistryObject<Item> OIL_TAR = ITEMS.register("oil_tar",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ORE_OIL_ITEM = ITEMS.register("ore_oil",
            () -> new BlockItem(ORE_OIL.get(), new Item.Properties()));
    public static final RegistryObject<Item> ORE_OIL_EMPTY_ITEM = ITEMS.register("ore_oil_empty",
            () -> new BlockItem(ORE_OIL_EMPTY.get(), new Item.Properties()));
    public static final RegistryObject<Item> ORE_OIL_SAND_ITEM = ITEMS.register("ore_oil_sand",
            () -> new BlockItem(ORE_OIL_SAND.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_PUMPJACK_ITEM = ITEMS.register("machine_pumpjack",
            () -> new BlockItem(MACHINE_PUMPJACK.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<PumpjackEntity>> MACHINE_PUMPJACK_ENTITY = BLOCK_ENTITIES.register("machine_pumpjack",
            () -> BlockEntityType.Builder.of(PumpjackEntity::new, MACHINE_PUMPJACK.get()).build(null));
    public static final RegistryObject<BlockEntityType<PumpjackPartEntity>> MACHINE_PUMPJACK_PORT_ENTITY = BLOCK_ENTITIES.register("machine_pumpjack_port",
            () -> BlockEntityType.Builder.of(PumpjackPartEntity::new, MACHINE_PUMPJACK_PART.get()).build(null));
    public static final RegistryObject<MenuType<PumpjackMenu>> MACHINE_PUMPJACK_MENU = MENUS.register("pumpjack",
            () -> new MenuType<>(PumpjackMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private OilRegistration() { }

    static {
        ModList.get().getModContainerById(HbmPort.MOD_ID)
                .filter(FMLModContainer.class::isInstance)
                .map(FMLModContainer.class::cast)
                .ifPresent(container -> register(container.getEventBus()));
    }

    /** Forge loads this subscriber during construction, before the registry events run. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        ModList.get().getModContainerById(HbmPort.MOD_ID)
                .filter(FMLModContainer.class::isInstance)
                .map(FMLModContainer.class::cast)
                .ifPresent(container -> register(container.getEventBus()));
    }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(OilRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            event.accept(ORE_OIL_ITEM);
            event.accept(ORE_OIL_EMPTY_ITEM);
            event.accept(ORE_OIL_SAND_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(MACHINE_PUMPJACK_ITEM);
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) event.accept(OIL_TAR);
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }
}
