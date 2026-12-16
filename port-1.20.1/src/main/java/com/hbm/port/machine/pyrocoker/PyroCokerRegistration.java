package com.hbm.port.machine.pyrocoker;

import com.hbm.port.client.tesr.Render2BlockItem;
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
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the pyrolysis oven and coker slice: both multiblocks and their invisible parts,
 * the block entities, the two menus, the {@code hbm:pyro_oven}/{@code hbm:coker} recipe types and
 * the three {@code coke} items the coker produces.
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited, so {@link PyroCokerAutoRegistration}
 * calls {@link #register(IEventBus)} from {@code FMLConstructModEvent}; the guard makes a second
 * call from {@code HbmPort} harmless.</p>
 */
public final class PyroCokerRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_pyrooven}: Material.iron, hardness 5, resistance 10, block_steel. */
    public static final RegistryObject<Block> MACHINE_PYROOVEN = BLOCKS.register("machine_pyrooven",
            () -> new PyroOvenBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** The 104 invisible {@code BlockDummyable} shells of the pyro oven. */
    public static final RegistryObject<Block> MACHINE_PYROOVEN_PART = BLOCKS.register("machine_pyrooven_part",
            () -> new PyroOvenPartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F).sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));
    /** {@code ModBlocks.machine_coker}: Material.iron, hardness 5, resistance 10, block_steel. */
    public static final RegistryObject<Block> MACHINE_COKER = BLOCKS.register("machine_coker",
            () -> new CokerBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** The 306 invisible {@code BlockDummyable} shells of the coker. */
    public static final RegistryObject<Block> MACHINE_COKER_PART = BLOCKS.register("machine_coker_part",
            () -> new CokerPartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F).sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> MACHINE_PYROOVEN_ITEM = ITEMS.register("machine_pyrooven",
            () -> new Render2BlockItem(MACHINE_PYROOVEN.get(), new Item.Properties()));
    /** {@code ITooltipProvider.addStandardInfo}: the coker carries {@code tile.machine_coker.desc}. */
    public static final RegistryObject<Item> MACHINE_COKER_ITEM = ITEMS.register("machine_coker",
            () -> new CokerItem(MACHINE_COKER.get(), new Item.Properties()));

    /** {@code ModItems.coke} metadata 0: {@code EnumCokeType.COAL}. */
    public static final RegistryObject<Item> COKE_COAL = ITEMS.register("coke_coal",
            () -> new Item(new Item.Properties()));
    /** {@code ModItems.coke} metadata 1: {@code EnumCokeType.LIGNITE}. */
    public static final RegistryObject<Item> COKE_LIGNITE = ITEMS.register("coke_lignite",
            () -> new Item(new Item.Properties()));
    /** {@code ModItems.coke} metadata 2: {@code EnumCokeType.PETROLEUM}, the coker's product. */
    public static final RegistryObject<Item> COKE_PETROLEUM = ITEMS.register("coke_petroleum",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<BlockEntityType<PyroOvenEntity>> MACHINE_PYROOVEN_ENTITY = BLOCK_ENTITIES.register("machine_pyrooven",
            () -> BlockEntityType.Builder.of(PyroOvenEntity::new, MACHINE_PYROOVEN.get()).build(null));
    public static final RegistryObject<BlockEntityType<PyroOvenPartEntity>> MACHINE_PYROOVEN_PORT_ENTITY = BLOCK_ENTITIES.register("machine_pyrooven_port",
            () -> BlockEntityType.Builder.of(PyroOvenPartEntity::new, MACHINE_PYROOVEN_PART.get()).build(null));
    public static final RegistryObject<BlockEntityType<CokerEntity>> MACHINE_COKER_ENTITY = BLOCK_ENTITIES.register("machine_coker",
            () -> BlockEntityType.Builder.of(CokerEntity::new, MACHINE_COKER.get()).build(null));
    public static final RegistryObject<BlockEntityType<CokerPartEntity>> MACHINE_COKER_PORT_ENTITY = BLOCK_ENTITIES.register("machine_coker_port",
            () -> BlockEntityType.Builder.of(CokerPartEntity::new, MACHINE_COKER_PART.get()).build(null));

    public static final RegistryObject<MenuType<PyroOvenMenu>> MACHINE_PYROOVEN_MENU = MENUS.register("pyro_oven",
            () -> new MenuType<>(PyroOvenMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<CokerMenu>> MACHINE_COKER_MENU = MENUS.register("coker",
            () -> new MenuType<>(CokerMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final RegistryObject<RecipeSerializer<PyroOvenRecipe>> PYRO_OVEN_SERIALIZER = RECIPE_SERIALIZERS.register("pyro_oven",
            PyroOvenRecipe.Serializer::new);
    public static final RegistryObject<RecipeType<PyroOvenRecipe>> PYRO_OVEN_TYPE = RECIPE_TYPES.register("pyro_oven",
            () -> new RecipeType<>() {
                @Override public String toString() { return "hbm:pyro_oven"; }
            });
    public static final RegistryObject<RecipeSerializer<CokerRecipe>> COKER_SERIALIZER = RECIPE_SERIALIZERS.register("coker",
            CokerRecipe.Serializer::new);
    public static final RegistryObject<RecipeType<CokerRecipe>> COKER_TYPE = RECIPE_TYPES.register("coker",
            () -> new RecipeType<>() {
                @Override public String toString() { return "hbm:coker"; }
            });

    private static boolean registered;

    private PyroCokerRegistration() { }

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
        modBus.addListener(PyroCokerRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(MACHINE_PYROOVEN_ITEM);
            event.accept(MACHINE_COKER_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(COKE_COAL);
            event.accept(COKE_LIGNITE);
            event.accept(COKE_PETROLEUM);
        }
    }
}
