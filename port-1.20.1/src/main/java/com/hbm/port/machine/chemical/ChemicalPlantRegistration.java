package com.hbm.port.machine.chemical;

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
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the chemical plant, its invisible parts, block entities, menu and the
 * {@code hbm:chemical_plant} recipe type.
 *
 * <p>{@link #register(IEventBus)} is the port's usual explicit entry point. Because this slice
 * must not touch {@code HbmPort.java}, the class also subscribes itself to the mod bus and calls
 * that entry point on {@link FMLConstructModEvent}; the idempotence guard makes the eventual
 * explicit integration call harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ChemicalPlantRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_chemical_plant}: Material.iron, hardness 5, resistance 30, block_steel texture. */
    public static final RegistryObject<Block> MACHINE_CHEMICAL_PLANT = BLOCKS.register("machine_chemical_plant",
            () -> new ChemicalPlantBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 30.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** The 26 invisible {@code BlockDummyable} shells of the chemical plant. */
    public static final RegistryObject<Block> MACHINE_CHEMICAL_PLANT_PART = BLOCKS.register("machine_chemical_plant_part",
            () -> new ChemicalPlantPartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 30.0F).sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> MACHINE_CHEMICAL_PLANT_ITEM = ITEMS.register("machine_chemical_plant",
            () -> new BlockItem(MACHINE_CHEMICAL_PLANT.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<ChemicalPlantEntity>> MACHINE_CHEMICAL_PLANT_ENTITY = BLOCK_ENTITIES.register("machine_chemical_plant",
            () -> BlockEntityType.Builder.of(ChemicalPlantEntity::new, MACHINE_CHEMICAL_PLANT.get()).build(null));
    public static final RegistryObject<BlockEntityType<ChemicalPlantPartEntity>> MACHINE_CHEMICAL_PLANT_PART_ENTITY = BLOCK_ENTITIES.register("machine_chemical_plant_part",
            () -> BlockEntityType.Builder.of(ChemicalPlantPartEntity::new, MACHINE_CHEMICAL_PLANT_PART.get()).build(null));

    public static final RegistryObject<MenuType<ChemicalPlantMenu>> MACHINE_CHEMICAL_PLANT_MENU = MENUS.register("chemical_plant",
            () -> new MenuType<>(ChemicalPlantMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final RegistryObject<RecipeSerializer<ChemicalPlantRecipe>> CHEMICAL_PLANT_SERIALIZER = RECIPE_SERIALIZERS.register("chemical_plant",
            ChemicalPlantRecipe.Serializer::new);
    public static final RegistryObject<RecipeType<ChemicalPlantRecipe>> CHEMICAL_PLANT_TYPE = RECIPE_TYPES.register("chemical_plant",
            () -> new RecipeType<>() {
                @Override public String toString() { return "hbm:chemical_plant"; }
            });

    private static boolean registered;

    private ChemicalPlantRegistration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        RECIPE_TYPES.register(modBus);
        modBus.addListener(ChemicalPlantRegistration::addCreativeItems);
    }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(MACHINE_CHEMICAL_PLANT_ITEM);
    }
}
