package com.hbm.port.machine.shredder;

import com.hbm.port.HbmPort;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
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
 * Registration of the shredder module. HbmPort predates this module and is intentionally not
 * edited, so the class also auto-subscribes to the mod bus and attaches its deferred registers
 * from {@link FMLConstructModEvent}; the public {@link #register(IEventBus)} entry point is kept
 * for the integration step, and the guard prevents double registration.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ShredderRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_shredder}: Material.iron, hardness 5, resistance 10. */
    public static final RegistryObject<Block> SHREDDER = BLOCKS.register("machine_shredder",
            () -> new ShredderBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> SHREDDER_ITEM = ITEMS.register("machine_shredder",
            () -> new BlockItem(SHREDDER.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<ShredderEntity>> SHREDDER_ENTITY = BLOCK_ENTITIES.register("machine_shredder",
            () -> BlockEntityType.Builder.of(ShredderEntity::new, SHREDDER.get()).build(null));
    public static final RegistryObject<MenuType<ShredderMenu>> SHREDDER_MENU = MENUS.register("machine_shredder",
            () -> new MenuType<>(ShredderMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<RecipeSerializer<ShredderRecipe>> SHREDDER_SERIALIZER = RECIPE_SERIALIZERS.register("shredder",
            ShredderRecipe.Serializer::new);
    public static final RegistryObject<RecipeType<ShredderRecipe>> SHREDDER_TYPE = RECIPE_TYPES.register("shredder",
            () -> new RecipeType<>() {
                @Override public String toString() { return "hbm:shredder"; }
            });

    /** {@code ModItems.blades_steel}: ItemBlades(400), max stack 1. */
    public static final RegistryObject<Item> BLADES_STEEL = ITEMS.register("blades_steel",
            () -> new ItemBlades(new Item.Properties().stacksTo(1), 400));
    /** {@code ModItems.blades_titanium}: ItemBlades(500), max stack 1. */
    public static final RegistryObject<Item> BLADES_TITANIUM = ITEMS.register("blades_titanium",
            () -> new ItemBlades(new Item.Properties().stacksTo(1), 500));

    private static boolean registered;

    private ShredderRegistration() { }

    @SubscribeEvent
    public static void construct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        RECIPE_TYPES.register(modBus);
        modBus.addListener(ShredderRegistration::addCreativeItems);
        modBus.addListener(ShredderRegistration::clientSetup);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(SHREDDER_ITEM);
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(BLADES_STEEL);
            event.accept(BLADES_TITANIUM);
        }
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(ShredderClient::registerScreen);
    }
}
