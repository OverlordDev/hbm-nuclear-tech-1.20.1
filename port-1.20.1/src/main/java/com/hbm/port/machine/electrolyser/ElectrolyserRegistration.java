package com.hbm.port.machine.electrolyser;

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
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the electrolyser, its invisible parts, block entities, menu and the
 * {@code hbm:electrolyser_fluid} / {@code hbm:electrolyser_metal} recipe types.
 *
 * <p>{@code HbmPort.java} is outside this slice's write scope, so the class is also a mod-bus
 * subscriber. Forge 1.20.1 has no construct-mod event; the automatic subscriber pass loads this
 * class during {@code FMLModContainer.constructMod} (after the {@code @Mod} constructor, before the
 * registry events), and the static initializer attaches the deferred registers there. The
 * {@link #onCommonSetup(FMLCommonSetupEvent)} handler is an idempotent fallback and keeps a
 * subscribed method on the class.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ElectrolyserRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_electrolyser}: Material.iron, hardness 10, resistance 20. */
    public static final RegistryObject<Block> MACHINE_ELECTROLYSER = BLOCKS.register("machine_electrolyser",
            () -> new ElectrolyserBlock(BlockBehaviour.Properties.of()
                    .strength(10.0F, 20.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** The 156 invisible {@code BlockDummyable} shells of the electrolyser. */
    public static final RegistryObject<Block> MACHINE_ELECTROLYSER_PART = BLOCKS.register("machine_electrolyser_part",
            () -> new ElectrolyserPartBlock(BlockBehaviour.Properties.of()
                    .strength(10.0F, 20.0F).sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> MACHINE_ELECTROLYSER_ITEM = ITEMS.register("machine_electrolyser",
            () -> new BlockItem(MACHINE_ELECTROLYSER.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<ElectrolyserEntity>> MACHINE_ELECTROLYSER_ENTITY = BLOCK_ENTITIES.register("machine_electrolyser",
            () -> BlockEntityType.Builder.of(ElectrolyserEntity::new, MACHINE_ELECTROLYSER.get()).build(null));
    public static final RegistryObject<BlockEntityType<ElectrolyserPartEntity>> MACHINE_ELECTROLYSER_PART_ENTITY = BLOCK_ENTITIES.register("machine_electrolyser_part",
            () -> BlockEntityType.Builder.of(ElectrolyserPartEntity::new, MACHINE_ELECTROLYSER_PART.get()).build(null));

    public static final RegistryObject<MenuType<ElectrolyserMenu>> MACHINE_ELECTROLYSER_MENU = MENUS.register("electrolyser",
            () -> new MenuType<>(ElectrolyserMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final RegistryObject<RecipeSerializer<ElectrolyserFluidRecipe>> ELECTROLYSER_FLUID_SERIALIZER = RECIPE_SERIALIZERS.register("electrolyser_fluid",
            ElectrolyserFluidRecipe.Serializer::new);
    public static final RegistryObject<RecipeType<ElectrolyserFluidRecipe>> ELECTROLYSER_FLUID_TYPE = RECIPE_TYPES.register("electrolyser_fluid",
            () -> new RecipeType<>() {
                @Override public String toString() { return "hbm:electrolyser_fluid"; }
            });
    public static final RegistryObject<RecipeSerializer<ElectrolyserMetalRecipe>> ELECTROLYSER_METAL_SERIALIZER = RECIPE_SERIALIZERS.register("electrolyser_metal",
            ElectrolyserMetalRecipe.Serializer::new);
    public static final RegistryObject<RecipeType<ElectrolyserMetalRecipe>> ELECTROLYSER_METAL_TYPE = RECIPE_TYPES.register("electrolyser_metal",
            () -> new RecipeType<>() {
                @Override public String toString() { return "hbm:electrolyser_metal"; }
            });

    private static boolean registered;

    private ElectrolyserRegistration() { }

    static {
        // The automatic subscriber pass loads this class during mod construction, after HbmPort's
        // constructor and before RegisterEvent, so the deferred registers are attached in time.
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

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
        modBus.addListener(ElectrolyserRegistration::addCreativeItems);
    }

    /** Fallback no-op; the static initializer has already attached the registers by this point. */
    @SubscribeEvent
    public static void onCommonSetup(FMLCommonSetupEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(MACHINE_ELECTROLYSER_ITEM);
    }
}
