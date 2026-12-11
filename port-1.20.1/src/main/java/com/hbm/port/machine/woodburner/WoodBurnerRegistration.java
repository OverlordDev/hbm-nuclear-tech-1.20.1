package com.hbm.port.machine.woodburner;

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
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the wood-burning generator. HbmPort cannot be edited by this feature, so the
 * class subscribes itself to the construct event and registers on the mod bus there.
 * {@link #register(IEventBus)} is idempotent and can still be called from HbmPort by the
 * integrator.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class WoodBurnerRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    public static final RegistryObject<Block> WOOD_BURNER = BLOCKS.register("machine_wood_burner",
            () -> new WoodBurnerBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).noOcclusion()));
    public static final RegistryObject<Block> WOOD_BURNER_PART = BLOCKS.register("machine_wood_burner_part",
            () -> new WoodBurnerPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).noOcclusion().noLootTable()));
    public static final RegistryObject<Item> WOOD_BURNER_ITEM = ITEMS.register("machine_wood_burner",
            () -> new WoodBurnerItem(WOOD_BURNER.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<WoodBurnerEntity>> WOOD_BURNER_ENTITY = BLOCK_ENTITIES.register("machine_wood_burner",
            () -> BlockEntityType.Builder.of(WoodBurnerEntity::new, WOOD_BURNER.get()).build(null));
    public static final RegistryObject<BlockEntityType<WoodBurnerPartEntity>> WOOD_BURNER_PART_ENTITY = BLOCK_ENTITIES.register("machine_wood_burner_part",
            () -> BlockEntityType.Builder.of(WoodBurnerPartEntity::new, WOOD_BURNER_PART.get()).build(null));
    public static final RegistryObject<MenuType<WoodBurnerMenu>> WOOD_BURNER_MENU = MENUS.register("machine_wood_burner",
            () -> new MenuType<>(WoodBurnerMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private WoodBurnerRegistration() { }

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
        modBus.addListener(WoodBurnerRegistration::addCreativeItems);
        modBus.addListener(WoodBurnerRegistration::clientSetup);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(WOOD_BURNER_ITEM);
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(WoodBurnerClient::registerScreen);
    }
}
