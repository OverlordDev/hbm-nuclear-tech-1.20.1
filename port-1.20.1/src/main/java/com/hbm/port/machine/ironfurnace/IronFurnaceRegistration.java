package com.hbm.port.machine.ironfurnace;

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
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the iron furnace module.
 *
 * <p>The class also self-installs from its static initializer through {@code @Mod.EventBusSubscriber}
 * so the module is complete without editing {@code HbmPort}; the explicit
 * {@code IronFurnaceRegistration.register(modBus)} call in the mod constructor stays the supported
 * integration point and is a no-op when the static install already ran.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class IronFurnaceRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    public static final RegistryObject<Block> IRON_FURNACE = BLOCKS.register("furnace_iron",
            () -> new IronFurnaceBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).noOcclusion()));
    public static final RegistryObject<Block> IRON_FURNACE_PART = BLOCKS.register("furnace_iron_part",
            () -> new IronFurnacePartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).noOcclusion().noLootTable()));
    public static final RegistryObject<Item> IRON_FURNACE_ITEM = ITEMS.register("furnace_iron",
            () -> new IronFurnaceItem(IRON_FURNACE.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<IronFurnaceEntity>> IRON_FURNACE_ENTITY = BLOCK_ENTITIES.register("furnace_iron",
            () -> BlockEntityType.Builder.of(IronFurnaceEntity::new, IRON_FURNACE.get()).build(null));
    public static final RegistryObject<MenuType<IronFurnaceMenu>> IRON_FURNACE_MENU = MENUS.register("furnace_iron",
            () -> new MenuType<>(IronFurnaceMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private IronFurnaceRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(IronFurnaceRegistration::addCreative);
        modBus.addListener(IronFurnaceRegistration::clientSetup);
    }

    private static void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(IRON_FURNACE_ITEM);
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(IronFurnaceClient::registerScreen);
    }

    static {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }
}
