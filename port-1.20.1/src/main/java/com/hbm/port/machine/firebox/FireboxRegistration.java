package com.hbm.port.machine.firebox;

import com.hbm.port.HbmPort;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Registration of the firebox module; HbmPort calls {@link #register(IEventBus)}. */
public final class FireboxRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    public static final RegistryObject<Block> FIREBOX = BLOCKS.register("heater_firebox",
            () -> new FireboxBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).noOcclusion()));
    public static final RegistryObject<Block> FIREBOX_PART = BLOCKS.register("heater_firebox_part",
            () -> new FireboxPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).noOcclusion().noLootTable()));
    public static final RegistryObject<Item> FIREBOX_ITEM = ITEMS.register("heater_firebox",
            () -> new FireboxItem(FIREBOX.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<FireboxEntity>> FIREBOX_ENTITY = BLOCK_ENTITIES.register("heater_firebox",
            () -> BlockEntityType.Builder.of(FireboxEntity::new, FIREBOX.get()).build(null));
    public static final RegistryObject<MenuType<FireboxMenu>> FIREBOX_MENU = MENUS.register("heater_firebox",
            () -> new MenuType<>(FireboxMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private FireboxRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(FireboxRegistration::addCreativeItems);
        modBus.addListener(FireboxRegistration::clientSetup);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(FIREBOX_ITEM);
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(FireboxClient::registerScreen);
    }
}
