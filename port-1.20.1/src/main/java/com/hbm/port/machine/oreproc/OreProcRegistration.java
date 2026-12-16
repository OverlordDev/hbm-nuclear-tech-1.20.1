package com.hbm.port.machine.oreproc;

import com.hbm.port.HbmPort;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import com.hbm.port.client.tesr.Render3BlockItem;
import com.hbm.port.client.tesr.Render4BlockItem;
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
 * Registration of the ore-processing slice: the crystallizer and the large electric arc furnace,
 * their invisible shells, the two block entities, the menus, the {@code hbm:crystallizer} and
 * {@code hbm:arc_furnace} recipe types and the arc electrode items.
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited by this slice, so
 * {@link OreProcBootstrap} self-registers the module from the mod construction event.
 * {@link #register(IEventBus)} is idempotent, so the later explicit merge call is a no-op.</p>
 */
public final class OreProcRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_crystallizer}: Material.iron, hardness 5, resistance 10. */
    public static final RegistryObject<Block> MACHINE_CRYSTALLIZER = BLOCKS.register("machine_crystallizer",
            () -> new CrystallizerBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .noOcclusion().requiresCorrectToolForDrops()));
    /** Invisible 3 x 6 x 3 shell; no loot and no item of its own. */
    public static final RegistryObject<Block> MACHINE_CRYSTALLIZER_PART = BLOCKS.register("machine_crystallizer_part",
            () -> new CrystallizerPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .noOcclusion().noLootTable().requiresCorrectToolForDrops()));

    /** {@code ModBlocks.machine_arc_furnace}: Material.iron, hardness 5, resistance 10. */
    public static final RegistryObject<Block> MACHINE_ARC_FURNACE = BLOCKS.register("machine_arc_furnace",
            () -> new ArcFurnaceBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .noOcclusion().requiresCorrectToolForDrops()));
    /** Invisible 5 x 5 x 5 body plus rear annex; no loot and no item of its own. */
    public static final RegistryObject<Block> MACHINE_ARC_FURNACE_PART = BLOCKS.register("machine_arc_furnace_part",
            () -> new ArcFurnacePartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .noOcclusion().noLootTable().requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> MACHINE_CRYSTALLIZER_ITEM = ITEMS.register("machine_crystallizer",
            () -> new Render4BlockItem(MACHINE_CRYSTALLIZER.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_ARC_FURNACE_ITEM = ITEMS.register("machine_arc_furnace",
            () -> new Render3BlockItem(MACHINE_ARC_FURNACE.get(), new Item.Properties()));

    /** {@code ModItems.arc_electrode}: four metadata subtypes, stack size 1. */
    public static final RegistryObject<Item> ARC_ELECTRODE = ITEMS.register("arc_electrode",
            () -> new ArcElectrodeItem(new Item.Properties()));
    /** {@code ModItems.arc_electrode_burnt}: the depleted variant, one item with the same subtypes. */
    public static final RegistryObject<Item> ARC_ELECTRODE_BURNT = ITEMS.register("arc_electrode_burnt",
            () -> new Item(new Item.Properties()));

    public static final RegistryObject<BlockEntityType<CrystallizerEntity>> MACHINE_CRYSTALLIZER_ENTITY = BLOCK_ENTITIES.register("machine_crystallizer",
            () -> BlockEntityType.Builder.of(CrystallizerEntity::new, MACHINE_CRYSTALLIZER.get()).build(null));
    public static final RegistryObject<BlockEntityType<ArcFurnaceEntity>> MACHINE_ARC_FURNACE_ENTITY = BLOCK_ENTITIES.register("machine_arc_furnace",
            () -> BlockEntityType.Builder.of(ArcFurnaceEntity::new, MACHINE_ARC_FURNACE.get()).build(null));

    public static final RegistryObject<MenuType<CrystallizerMenu>> CRYSTALLIZER_MENU = MENUS.register("crystallizer",
            () -> new MenuType<>(CrystallizerMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<ArcFurnaceMenu>> ARC_FURNACE_MENU = MENUS.register("arc_furnace",
            () -> new MenuType<>(ArcFurnaceMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final RegistryObject<RecipeSerializer<CrystallizerRecipe>> CRYSTALLIZER_SERIALIZER = RECIPE_SERIALIZERS.register("crystallizer",
            CrystallizerRecipe.Serializer::new);
    public static final RegistryObject<RecipeType<CrystallizerRecipe>> CRYSTALLIZER_TYPE = RECIPE_TYPES.register("crystallizer",
            () -> new RecipeType<>() {
                @Override public String toString() { return "hbm:crystallizer"; }
            });
    public static final RegistryObject<RecipeSerializer<ArcFurnaceRecipe>> ARC_FURNACE_SERIALIZER = RECIPE_SERIALIZERS.register("arc_furnace",
            ArcFurnaceRecipe.Serializer::new);
    public static final RegistryObject<RecipeType<ArcFurnaceRecipe>> ARC_FURNACE_TYPE = RECIPE_TYPES.register("arc_furnace",
            () -> new RecipeType<>() {
                @Override public String toString() { return "hbm:arc_furnace"; }
            });

    private static boolean registered;

    private OreProcRegistration() { }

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
        modBus.addListener(OreProcRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(MACHINE_CRYSTALLIZER_ITEM);
            event.accept(MACHINE_ARC_FURNACE_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ARC_ELECTRODE);
            event.accept(ARC_ELECTRODE_BURNT);
        }
    }
}
