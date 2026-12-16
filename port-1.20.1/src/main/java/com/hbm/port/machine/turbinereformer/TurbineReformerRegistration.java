package com.hbm.port.machine.turbinereformer;

import com.hbm.port.HbmPort;
import com.hbm.port.material.missing2.MissingItems2Registration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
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
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the large steam turbine ({@code machine_large_turbine}) and the catalytic
 * reformer ({@code machine_catalytic_reformer}), their invisible shells, both menus, the reforming
 * recipe type and the {@code catalytic_converter} item the reformer needs.
 *
 * <p>Block values from {@code ModBlocks}: both machines are {@code Material.iron} with hardness 5
 * and resistance 10 and pickaxe mining. The turbine keeps its own
 * {@code machine_large_turbine} texture; the reformer uses {@code block_steel}. The turbine's
 * original creative tab is {@code null} (the class is {@code @Deprecated}) but it is still
 * registered and craftable through the assembly machine, so it is exposed in the functional tab
 * here for reachability.</p>
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited: {@link TurbineReformerAutoRegistration}
 * calls {@link #register(IEventBus)} from {@code FMLConstructModEvent}, and the guard makes an
 * explicit call from the merge harmless.</p>
 */
public final class TurbineReformerRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_large_turbine}: Material.iron, hardness 5, resistance 10. */
    public static final RegistryObject<Block> MACHINE_LARGE_TURBINE = BLOCKS.register("machine_large_turbine",
            () -> new LargeTurbineBlock(machine()));
    /** The 29 invisible {@code BlockDummyable} shells of the large turbine. */
    public static final RegistryObject<Block> MACHINE_LARGE_TURBINE_PART = BLOCKS.register("machine_large_turbine_part",
            () -> new LargeTurbinePartBlock(part()));
    /** {@code ModBlocks.machine_catalytic_reformer}: Material.iron, hardness 5, resistance 10. */
    public static final RegistryObject<Block> MACHINE_CATALYTIC_REFORMER = BLOCKS.register("machine_catalytic_reformer",
            () -> new ReformerBlock(machine()));
    /** The 84 invisible {@code BlockDummyable} shells of the reformer. */
    public static final RegistryObject<Block> MACHINE_CATALYTIC_REFORMER_PART = BLOCKS.register("machine_catalytic_reformer_part",
            () -> new ReformerPartBlock(part()));

    public static final RegistryObject<Item> MACHINE_LARGE_TURBINE_ITEM = ITEMS.register("machine_large_turbine",
            () -> new com.hbm.port.client.tesr.Render3BlockItem(MACHINE_LARGE_TURBINE.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_CATALYTIC_REFORMER_ITEM = ITEMS.register("machine_catalytic_reformer",
            () -> new com.hbm.port.client.tesr.Render3BlockItem(MACHINE_CATALYTIC_REFORMER.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<LargeTurbineEntity>> MACHINE_LARGE_TURBINE_ENTITY = BLOCK_ENTITIES.register("machine_large_turbine",
            () -> BlockEntityType.Builder.of(LargeTurbineEntity::new, MACHINE_LARGE_TURBINE.get()).build(null));
    public static final RegistryObject<BlockEntityType<LargeTurbinePartEntity>> MACHINE_LARGE_TURBINE_PORT_ENTITY = BLOCK_ENTITIES.register("machine_large_turbine_port",
            () -> BlockEntityType.Builder.of(LargeTurbinePartEntity::new, MACHINE_LARGE_TURBINE_PART.get()).build(null));
    public static final RegistryObject<BlockEntityType<ReformerEntity>> MACHINE_CATALYTIC_REFORMER_ENTITY = BLOCK_ENTITIES.register("machine_catalytic_reformer",
            () -> BlockEntityType.Builder.of(ReformerEntity::new, MACHINE_CATALYTIC_REFORMER.get()).build(null));
    public static final RegistryObject<BlockEntityType<ReformerPartEntity>> MACHINE_CATALYTIC_REFORMER_PORT_ENTITY = BLOCK_ENTITIES.register("machine_catalytic_reformer_port",
            () -> BlockEntityType.Builder.of(ReformerPartEntity::new, MACHINE_CATALYTIC_REFORMER_PART.get()).build(null));

    public static final RegistryObject<MenuType<LargeTurbineMenu>> MACHINE_LARGE_TURBINE_MENU = MENUS.register("machine_large_turbine",
            () -> new MenuType<>(LargeTurbineMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<ReformerMenu>> MACHINE_CATALYTIC_REFORMER_MENU = MENUS.register("machine_catalytic_reformer",
            () -> new MenuType<>(ReformerMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final RegistryObject<RecipeSerializer<ReformingRecipe>> REFORMING_SERIALIZER = RECIPE_SERIALIZERS.register("reforming",
            ReformingRecipe.Serializer::new);
    public static final RegistryObject<RecipeType<ReformingRecipe>> REFORMING_TYPE = RECIPE_TYPES.register("reforming",
            () -> new RecipeType<>() {
                @Override public String toString() { return "hbm:reforming"; }
            });

    private static boolean registered;

    private TurbineReformerRegistration() { }

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties part() {
        return BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                .noOcclusion().noLootTable().requiresCorrectToolForDrops();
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
        modBus.addListener(TurbineReformerRegistration::addCreativeItems);
    }

    /**
     * {@code ModItems.catalytic_converter}. The id already exists in the port as a
     * {@code MissingItems2Registration} placeholder with the original stack size of one, so this
     * slice only looks it up instead of registering a second item with the same name. The lookup is
     * lazy because the placeholder is registered by another slice's {@code DeferredRegister}.
     */
    public static Item catalyticConverter() {
        return MissingItems2Registration.item("catalytic_converter");
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(MACHINE_LARGE_TURBINE_ITEM);
            event.accept(MACHINE_CATALYTIC_REFORMER_ITEM);
        }
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }
}
