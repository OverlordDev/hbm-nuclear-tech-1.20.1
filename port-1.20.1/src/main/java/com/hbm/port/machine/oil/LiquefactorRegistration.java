package com.hbm.port.machine.oil;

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
 * Registration of the industrial liquefaction machine, the industrial solidification machine, their
 * invisible parts, block entities, menus and the {@code hbm:liquefactor}/{@code hbm:solidifier}
 * recipe types.
 *
 * <p>{@code HbmPort} is owned by the integration branch and is not edited by this slice, so this
 * class wires itself into the mod bus as an automatic event subscriber: Forge loads the class
 * during mod construction, the static initializer registers the deferred registers before the
 * registry events fire, and {@link #register(IEventBus)} stays available as the explicit entry
 * point used by the other port modules.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class LiquefactorRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, HbmPort.MOD_ID);

    /** {@code MachineLiquefactor}: Material.iron, hardness 10, resistance 20, steel-machine texture. */
    public static final RegistryObject<Block> MACHINE_LIQUEFACTOR = BLOCKS.register("machine_liquefactor",
            () -> new LiquefactorBlock(BlockBehaviour.Properties.of()
                    .strength(10.0F, 20.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** The 35 invisible {@code BlockDummyable} shells of the liquefactor. */
    public static final RegistryObject<Block> MACHINE_LIQUEFACTOR_PART = BLOCKS.register("machine_liquefactor_part",
            () -> new LiquefactorPartBlock(BlockBehaviour.Properties.of()
                    .strength(10.0F, 20.0F).sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));
    /** {@code MachineSolidifier}: Material.iron, hardness 10, resistance 20, steel-machine texture. */
    public static final RegistryObject<Block> MACHINE_SOLIDIFIER = BLOCKS.register("machine_solidifier",
            () -> new SolidifierBlock(BlockBehaviour.Properties.of()
                    .strength(10.0F, 20.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** The 35 invisible {@code BlockDummyable} shells of the solidifier. */
    public static final RegistryObject<Block> MACHINE_SOLIDIFIER_PART = BLOCKS.register("machine_solidifier_part",
            () -> new SolidifierPartBlock(BlockBehaviour.Properties.of()
                    .strength(10.0F, 20.0F).sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> MACHINE_LIQUEFACTOR_ITEM = ITEMS.register("machine_liquefactor",
            () -> new BlockItem(MACHINE_LIQUEFACTOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_SOLIDIFIER_ITEM = ITEMS.register("machine_solidifier",
            () -> new BlockItem(MACHINE_SOLIDIFIER.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<LiquefactorEntity>> MACHINE_LIQUEFACTOR_ENTITY = BLOCK_ENTITIES.register("machine_liquefactor",
            () -> BlockEntityType.Builder.of(LiquefactorEntity::new, MACHINE_LIQUEFACTOR.get()).build(null));
    public static final RegistryObject<BlockEntityType<LiquefactorPartEntity>> MACHINE_LIQUEFACTOR_PORT_ENTITY = BLOCK_ENTITIES.register("machine_liquefactor_port",
            () -> BlockEntityType.Builder.of(LiquefactorPartEntity::new, MACHINE_LIQUEFACTOR_PART.get()).build(null));
    public static final RegistryObject<BlockEntityType<SolidifierEntity>> MACHINE_SOLIDIFIER_ENTITY = BLOCK_ENTITIES.register("machine_solidifier",
            () -> BlockEntityType.Builder.of(SolidifierEntity::new, MACHINE_SOLIDIFIER.get()).build(null));
    public static final RegistryObject<BlockEntityType<SolidifierPartEntity>> MACHINE_SOLIDIFIER_PORT_ENTITY = BLOCK_ENTITIES.register("machine_solidifier_port",
            () -> BlockEntityType.Builder.of(SolidifierPartEntity::new, MACHINE_SOLIDIFIER_PART.get()).build(null));

    public static final RegistryObject<MenuType<LiquefactorMenu>> MACHINE_LIQUEFACTOR_MENU = MENUS.register("liquefactor",
            () -> new MenuType<>(LiquefactorMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<SolidifierMenu>> MACHINE_SOLIDIFIER_MENU = MENUS.register("solidifier",
            () -> new MenuType<>(SolidifierMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final RegistryObject<RecipeSerializer<LiquefactionRecipe>> LIQUEFACTOR_SERIALIZER = RECIPE_SERIALIZERS.register("liquefactor",
            LiquefactionRecipe.Serializer::new);
    public static final RegistryObject<RecipeType<LiquefactionRecipe>> LIQUEFACTOR_TYPE = RECIPE_TYPES.register("liquefactor",
            () -> new RecipeType<>() {
                @Override public String toString() { return "hbm:liquefactor"; }
            });
    public static final RegistryObject<RecipeSerializer<SolidificationRecipe>> SOLIDIFIER_SERIALIZER = RECIPE_SERIALIZERS.register("solidifier",
            SolidificationRecipe.Serializer::new);
    public static final RegistryObject<RecipeType<SolidificationRecipe>> SOLIDIFIER_TYPE = RECIPE_TYPES.register("solidifier",
            () -> new RecipeType<>() {
                @Override public String toString() { return "hbm:solidifier"; }
            });

    private static boolean registered;

    static {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    private LiquefactorRegistration() { }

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
        modBus.addListener(LiquefactorRegistration::addCreativeItems);
    }

    /** Automatic subscriber hook; the static initializer already registered the buses. */
    @SubscribeEvent
    public static void onConstructMod(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(MACHINE_LIQUEFACTOR_ITEM);
            event.accept(MACHINE_SOLIDIFIER_ITEM);
        }
    }
}
