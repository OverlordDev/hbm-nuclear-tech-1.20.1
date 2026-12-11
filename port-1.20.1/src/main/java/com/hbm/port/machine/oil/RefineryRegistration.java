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
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the oil refinery, its invisible parts, block entities, menu and the
 * {@code hbm:refinery} recipe type.
 *
 * <p>{@link #register(IEventBus)} is called from {@link OilRegistration#register(IEventBus)} so the
 * oil package keeps a single entry point in {@code HbmPort}; calling it again is a no-op.</p>
 */
public final class RefineryRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_refinery}: Material.iron, hardness 5, resistance 20. */
    public static final RegistryObject<Block> MACHINE_REFINERY = BLOCKS.register("machine_refinery",
            () -> new RefineryBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 20.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** The 80 invisible {@code BlockDummyable} shells of the refinery. */
    public static final RegistryObject<Block> MACHINE_REFINERY_PART = BLOCKS.register("machine_refinery_part",
            () -> new RefineryPartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 20.0F).sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> MACHINE_REFINERY_ITEM = ITEMS.register("machine_refinery",
            () -> new BlockItem(MACHINE_REFINERY.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<RefineryEntity>> MACHINE_REFINERY_ENTITY = BLOCK_ENTITIES.register("machine_refinery",
            () -> BlockEntityType.Builder.of(RefineryEntity::new, MACHINE_REFINERY.get()).build(null));
    public static final RegistryObject<BlockEntityType<RefineryPartEntity>> MACHINE_REFINERY_PORT_ENTITY = BLOCK_ENTITIES.register("machine_refinery_port",
            () -> BlockEntityType.Builder.of(RefineryPartEntity::new, MACHINE_REFINERY_PART.get()).build(null));

    public static final RegistryObject<MenuType<RefineryMenu>> MACHINE_REFINERY_MENU = MENUS.register("refinery",
            () -> new MenuType<>(RefineryMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final RegistryObject<RecipeSerializer<RefineryRecipe>> REFINERY_SERIALIZER = RECIPE_SERIALIZERS.register("refinery",
            RefineryRecipe.Serializer::new);
    public static final RegistryObject<RecipeType<RefineryRecipe>> REFINERY_TYPE = RECIPE_TYPES.register("refinery",
            () -> new RecipeType<>() {
                @Override public String toString() { return "hbm:refinery"; }
            });

    private static boolean registered;

    private RefineryRegistration() { }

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
        modBus.addListener(RefineryRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(MACHINE_REFINERY_ITEM);
    }
}
