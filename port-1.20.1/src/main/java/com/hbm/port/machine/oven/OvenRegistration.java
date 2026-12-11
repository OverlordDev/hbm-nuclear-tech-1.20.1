package com.hbm.port.machine.oven;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.ashpit.AshpitEntity;
import com.hbm.port.machine.ashpit.AshpitMenu;
import com.hbm.port.machine.firebox.HeaterOvenEntity;
import com.hbm.port.machine.firebox.HeaterOvenMenu;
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
 * Registration of the heater oven, the ash pit, their shared dummy part and the two ash items.
 * HbmPort cannot be edited by this feature, so the class subscribes itself to the construct
 * event and registers on the mod bus there. {@link #register(IEventBus)} is idempotent and can
 * still be called from HbmPort by the integrator.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class OvenRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    public static final RegistryObject<Block> HEATER_OVEN = BLOCKS.register("heater_oven",
            () -> new HeaterOvenBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).noOcclusion()));
    public static final RegistryObject<Block> ASHPIT = BLOCKS.register("machine_ashpit",
            () -> new AshpitBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).noOcclusion()));
    public static final RegistryObject<Block> OVEN_PART = BLOCKS.register("machine_oven_part",
            () -> new OvenPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).noOcclusion().noLootTable()));
    public static final RegistryObject<Item> HEATER_OVEN_ITEM = ITEMS.register("heater_oven",
            () -> new OvenBlockItem(HEATER_OVEN.get(), new Item.Properties()));
    public static final RegistryObject<Item> ASHPIT_ITEM = ITEMS.register("machine_ashpit",
            () -> new OvenBlockItem(ASHPIT.get(), new Item.Properties()));
    public static final RegistryObject<Item> ASH_FLY = ITEMS.register("ash_fly", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ASH_SOOT = ITEMS.register("ash_soot", () -> new Item(new Item.Properties()));
    public static final RegistryObject<BlockEntityType<HeaterOvenEntity>> HEATER_OVEN_ENTITY = BLOCK_ENTITIES.register("heater_oven",
            () -> BlockEntityType.Builder.of(HeaterOvenEntity::new, HEATER_OVEN.get()).build(null));
    public static final RegistryObject<BlockEntityType<AshpitEntity>> ASHPIT_ENTITY = BLOCK_ENTITIES.register("machine_ashpit",
            () -> BlockEntityType.Builder.of(AshpitEntity::new, ASHPIT.get()).build(null));
    public static final RegistryObject<MenuType<HeaterOvenMenu>> HEATER_OVEN_MENU = MENUS.register("heater_oven",
            () -> new MenuType<>(HeaterOvenMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<AshpitMenu>> ASHPIT_MENU = MENUS.register("machine_ashpit",
            () -> new MenuType<>(AshpitMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private OvenRegistration() { }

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
        modBus.addListener(OvenRegistration::addCreativeItems);
        modBus.addListener(OvenRegistration::clientSetup);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(HEATER_OVEN_ITEM);
            event.accept(ASHPIT_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ASH_FLY);
            event.accept(ASH_SOOT);
        }
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(OvenClient::registerScreens);
    }
}
