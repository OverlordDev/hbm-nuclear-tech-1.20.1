package com.hbm.port.machine.keyforgemisc;

import com.hbm.port.client.tesr.Render2BlockItem;
import com.hbm.port.HbmPort;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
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
 * Registration of the keyforge/microwave/RTG slice: the locksmith table
 * ({@code machine_keyforge}), the microwave ({@code machine_microwave}), the grey RTG
 * ({@code machine_rtg}) and the two key-pin items the keyforge operates on.
 *
 * <p>All three blocks keep the original {@code ModBlocks} values: material iron, hardness 5,
 * resistance 10, the original block ids and the original {@code tile.*} name keys. The original
 * keyforge and RTG use the default machine tab and the keyforge oddly sits in the consumable tab;
 * the port puts the three machines in the functional-blocks tab and the two key items in the tools
 * tab, because 1.7.10 tabs do not map one-to-one.</p>
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited, so
 * {@link KeyForgeMiscAutoRegistration} calls {@link #register(IEventBus)} from
 * {@code FMLConstructModEvent}; the {@code registered} guard makes a later merge call
 * harmless.</p>
 */
public final class KeyForgeMiscRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_keyforge}: Material.iron, hardness 5, resistance 10. */
    public static final RegistryObject<Block> MACHINE_KEYFORGE = BLOCKS.register("machine_keyforge",
            () -> new KeyForgeBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** {@code ModBlocks.machine_microwave}: Material.iron, hardness 5, resistance 10. */
    public static final RegistryObject<Block> MACHINE_MICROWAVE = BLOCKS.register("machine_microwave",
            () -> new MicrowaveBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** {@code ModBlocks.machine_rtg}: Material.iron, hardness 5, resistance 10. */
    public static final RegistryObject<Block> MACHINE_RTG = BLOCKS.register("machine_rtg",
            () -> new RtgBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> MACHINE_KEYFORGE_ITEM = ITEMS.register("machine_keyforge",
            () -> new BlockItem(MACHINE_KEYFORGE.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_MICROWAVE_ITEM = ITEMS.register("machine_microwave",
            () -> new Render2BlockItem(MACHINE_MICROWAVE.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_RTG_ITEM = ITEMS.register("machine_rtg",
            () -> new com.hbm.port.client.tesr.Render3BlockItem(MACHINE_RTG.get(), new Item.Properties()));

    /** {@code ModItems.key}: stack size 1, the original pin-carrying key. */
    public static final RegistryObject<Item> KEY = ITEMS.register("key",
            () -> new ItemKey(new Item.Properties().stacksTo(1), true));
    /** {@code ModItems.key_fake}: stack size 1, pins can neither be changed nor copied. */
    public static final RegistryObject<Item> KEY_FAKE = ITEMS.register("key_fake",
            () -> new ItemKey(new Item.Properties().stacksTo(1), false));

    public static final RegistryObject<BlockEntityType<KeyForgeEntity>> MACHINE_KEYFORGE_ENTITY = BLOCK_ENTITIES.register("machine_keyforge",
            () -> BlockEntityType.Builder.of(KeyForgeEntity::new, MACHINE_KEYFORGE.get()).build(null));
    public static final RegistryObject<BlockEntityType<MicrowaveEntity>> MACHINE_MICROWAVE_ENTITY = BLOCK_ENTITIES.register("machine_microwave",
            () -> BlockEntityType.Builder.of(MicrowaveEntity::new, MACHINE_MICROWAVE.get()).build(null));
    public static final RegistryObject<BlockEntityType<RtgEntity>> MACHINE_RTG_ENTITY = BLOCK_ENTITIES.register("machine_rtg",
            () -> BlockEntityType.Builder.of(RtgEntity::new, MACHINE_RTG.get()).build(null));

    public static final RegistryObject<MenuType<KeyForgeMenu>> MACHINE_KEYFORGE_MENU = MENUS.register("machine_keyforge",
            () -> new MenuType<>(KeyForgeMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<MicrowaveMenu>> MACHINE_MICROWAVE_MENU = MENUS.register("machine_microwave",
            () -> new MenuType<>(MicrowaveMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<RtgMenu>> MACHINE_RTG_MENU = MENUS.register("machine_rtg",
            () -> new MenuType<>(RtgMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private KeyForgeMiscRegistration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(KeyForgeMiscRegistration::addCreativeItems);
        modBus.addListener(KeyForgeMiscRegistration::clientSetup);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(MACHINE_KEYFORGE_ITEM);
            event.accept(MACHINE_MICROWAVE_ITEM);
            event.accept(MACHINE_RTG_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(KEY);
            event.accept(KEY_FAKE);
        }
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(KeyForgeMiscClient::registerScreens);
    }
}
