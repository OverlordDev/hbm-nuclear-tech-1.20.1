package com.hbm.port.machine.assemblyfactory;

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
 * Registration of the assembly factory slice.
 *
 * <p>The factory runs the port's existing {@code hbm:assembly} recipes, so no new recipe type or
 * serializer is registered: the original factory and assembly machine share
 * {@code AssemblyMachineRecipes} as well. {@code HbmPort} is owned by the merge step and is not
 * edited; {@link AssemblyFactoryAutoRegistration} wires this class from
 * {@code FMLConstructModEvent}, and {@link #register(IEventBus)} stays the explicit entry point the
 * merge can call (the guard makes a second call harmless).</p>
 */
public final class AssemblyFactoryRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_assembly_factory}: Material.iron, hardness 5, resistance 30, block_steel. */
    public static final RegistryObject<Block> MACHINE_ASSEMBLY_FACTORY = BLOCKS.register("machine_assembly_factory",
            () -> new AssemblyFactoryBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 30.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** The 74 invisible {@code BlockDummyable} shells of the assembly factory. */
    public static final RegistryObject<Block> MACHINE_ASSEMBLY_FACTORY_PART = BLOCKS.register("machine_assembly_factory_part",
            () -> new AssemblyFactoryPartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 30.0F).sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> MACHINE_ASSEMBLY_FACTORY_ITEM = ITEMS.register("machine_assembly_factory",
            () -> new BlockItem(MACHINE_ASSEMBLY_FACTORY.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<AssemblyFactoryEntity>> MACHINE_ASSEMBLY_FACTORY_ENTITY = BLOCK_ENTITIES.register("machine_assembly_factory",
            () -> BlockEntityType.Builder.of(AssemblyFactoryEntity::new, MACHINE_ASSEMBLY_FACTORY.get()).build(null));
    public static final RegistryObject<BlockEntityType<AssemblyFactoryPartEntity>> MACHINE_ASSEMBLY_FACTORY_PART_ENTITY = BLOCK_ENTITIES.register("machine_assembly_factory_part",
            () -> BlockEntityType.Builder.of(AssemblyFactoryPartEntity::new, MACHINE_ASSEMBLY_FACTORY_PART.get()).build(null));

    public static final RegistryObject<MenuType<AssemblyFactoryMenu>> MACHINE_ASSEMBLY_FACTORY_MENU = MENUS.register("assembly_factory",
            () -> new MenuType<>(AssemblyFactoryMenu::new, FeatureFlags.DEFAULT_FLAGS));

    /** The factory recipe type, the port's stand-in for the shared original {@code AssemblyMachineRecipes} table. */
    public static final RegistryObject<RecipeSerializer<AssemblyFactoryRecipe>> FACTORY_SERIALIZER = RECIPE_SERIALIZERS.register("assembly_factory",
            AssemblyFactoryRecipe.Serializer::new);
    public static final RegistryObject<RecipeType<AssemblyFactoryRecipe>> FACTORY_TYPE = RECIPE_TYPES.register("assembly_factory",
            () -> new RecipeType<>() {
                @Override public String toString() { return "hbm:assembly_factory"; }
            });

    private static boolean registered;

    private AssemblyFactoryRegistration() { }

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
        modBus.addListener(AssemblyFactoryRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(MACHINE_ASSEMBLY_FACTORY_ITEM);
    }
}
