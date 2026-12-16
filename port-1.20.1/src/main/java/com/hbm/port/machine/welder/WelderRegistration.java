package com.hbm.port.machine.welder;

import com.hbm.port.HbmPort;
import com.hbm.port.material.welded.WeldedPlateRegistration;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import com.hbm.port.client.tesr.Render3BlockItem;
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
 * Registration of the arc welder, its invisible parts, block entities, menu, the welded plates and
 * the {@code hbm:arc_welder} recipe type.
 *
 * <p>HbmPort calls {@link #register(IEventBus)}.</p>
 */
public final class WelderRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_arc_welder}: Material.iron, hardness 5, resistance 30, block_steel. */
    public static final RegistryObject<Block> MACHINE_ARC_WELDER = BLOCKS.register("machine_arc_welder",
            () -> new ArcWelderBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 30.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** The eleven invisible {@code BlockDummyable} shells of the arc welder. */
    public static final RegistryObject<Block> MACHINE_ARC_WELDER_PART = BLOCKS.register("machine_arc_welder_part",
            () -> new ArcWelderPartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 30.0F).sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> MACHINE_ARC_WELDER_ITEM = ITEMS.register("machine_arc_welder",
            () -> new Render3BlockItem(MACHINE_ARC_WELDER.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<ArcWelderEntity>> MACHINE_ARC_WELDER_ENTITY = BLOCK_ENTITIES.register("machine_arc_welder",
            () -> BlockEntityType.Builder.of(ArcWelderEntity::new, MACHINE_ARC_WELDER.get()).build(null));
    public static final RegistryObject<BlockEntityType<ArcWelderPartEntity>> MACHINE_ARC_WELDER_PART_ENTITY = BLOCK_ENTITIES.register("machine_arc_welder_part",
            () -> BlockEntityType.Builder.of(ArcWelderPartEntity::new, MACHINE_ARC_WELDER_PART.get()).build(null));

    public static final RegistryObject<MenuType<ArcWelderMenu>> MACHINE_ARC_WELDER_MENU = MENUS.register("arc_welder",
            () -> new MenuType<>(ArcWelderMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final RegistryObject<RecipeSerializer<ArcWelderRecipe>> ARC_WELDER_SERIALIZER = RECIPE_SERIALIZERS.register("arc_welder",
            ArcWelderRecipe.Serializer::new);
    public static final RegistryObject<RecipeType<ArcWelderRecipe>> ARC_WELDER_TYPE = RECIPE_TYPES.register("arc_welder",
            () -> new RecipeType<>() {
                @Override public String toString() { return "hbm:arc_welder"; }
            });

    private static boolean registered;

    private WelderRegistration() { }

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
        WeldedPlateRegistration.register(modBus);
        modBus.addListener(WelderRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(MACHINE_ARC_WELDER_ITEM);
    }
}
