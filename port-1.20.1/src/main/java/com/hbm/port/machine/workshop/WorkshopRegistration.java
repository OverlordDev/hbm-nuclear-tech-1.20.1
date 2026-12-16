package com.hbm.port.machine.workshop;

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
 * Registration of the two workshop machines, their invisible parts, block entities, menus and the
 * {@code hbm:soldering} / {@code hbm:rotary_furnace} recipe types.
 *
 * <p>The original blocks are {@code Material.iron}, hardness 5, resistance 30 (soldering station)
 * and 10 (rotary furnace). {@code requiresCorrectToolForDrops} is omitted because
 * {@code minecraft:mineable/pickaxe} is a shared tag this slice is not allowed to edit; the two
 * ids are listed in {@code merge/workshops/pickaxe_entries.json} for the merge.</p>
 *
 * <p>{@link WorkshopBootstrap} calls {@link #register(IEventBus)} from the mod construction event;
 * HbmPort itself is not edited.</p>
 */
public final class WorkshopRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, HbmPort.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_soldering_station}: Material.iron, hardness 5, resistance 30, block_steel. */
    public static final RegistryObject<Block> SOLDERING_STATION = BLOCKS.register("machine_soldering_station",
            () -> new SolderingStationBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 30.0F).sound(SoundType.METAL)));
    /** The three invisible {@code BlockDummyable} shells of the soldering station. */
    public static final RegistryObject<Block> SOLDERING_STATION_PART = BLOCKS.register("machine_soldering_station_part",
            () -> new SolderingStationPartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 30.0F).sound(SoundType.METAL).noOcclusion().noLootTable()));
    /** {@code ModBlocks.machine_rotary_furnace}: Material.iron, hardness 5, resistance 10, brick_fire. */
    public static final RegistryObject<Block> ROTARY_FURNACE = BLOCKS.register("machine_rotary_furnace",
            () -> new RotaryFurnaceBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F).sound(SoundType.METAL)));
    /** The 74 invisible {@code BlockDummyable} shells of the rotary furnace. */
    public static final RegistryObject<Block> ROTARY_FURNACE_PART = BLOCKS.register("machine_rotary_furnace_part",
            () -> new RotaryFurnacePartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F).sound(SoundType.METAL).noOcclusion().noLootTable()));

    public static final RegistryObject<Item> SOLDERING_STATION_ITEM = ITEMS.register("machine_soldering_station",
            () -> new BlockItem(SOLDERING_STATION.get(), new Item.Properties()));
    public static final RegistryObject<Item> ROTARY_FURNACE_ITEM = ITEMS.register("machine_rotary_furnace",
            () -> new com.hbm.port.client.tesr.Render4BlockItem(ROTARY_FURNACE.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<SolderingStationEntity>> SOLDERING_STATION_ENTITY = BLOCK_ENTITIES.register("machine_soldering_station",
            () -> BlockEntityType.Builder.of(SolderingStationEntity::new, SOLDERING_STATION.get()).build(null));
    public static final RegistryObject<BlockEntityType<SolderingStationPartEntity>> SOLDERING_STATION_PART_ENTITY = BLOCK_ENTITIES.register("machine_soldering_station_part",
            () -> BlockEntityType.Builder.of(SolderingStationPartEntity::new, SOLDERING_STATION_PART.get()).build(null));
    public static final RegistryObject<BlockEntityType<RotaryFurnaceEntity>> ROTARY_FURNACE_ENTITY = BLOCK_ENTITIES.register("machine_rotary_furnace",
            () -> BlockEntityType.Builder.of(RotaryFurnaceEntity::new, ROTARY_FURNACE.get()).build(null));
    public static final RegistryObject<BlockEntityType<RotaryFurnacePartEntity>> ROTARY_FURNACE_PART_ENTITY = BLOCK_ENTITIES.register("machine_rotary_furnace_part",
            () -> BlockEntityType.Builder.of(RotaryFurnacePartEntity::new, ROTARY_FURNACE_PART.get()).build(null));

    public static final RegistryObject<MenuType<SolderingStationMenu>> SOLDERING_STATION_MENU = MENUS.register("soldering_station",
            () -> new MenuType<>(SolderingStationMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<RotaryFurnaceMenu>> ROTARY_FURNACE_MENU = MENUS.register("rotary_furnace",
            () -> new MenuType<>(RotaryFurnaceMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final RegistryObject<RecipeSerializer<SolderingRecipe>> SOLDERING_SERIALIZER = RECIPE_SERIALIZERS.register("soldering",
            SolderingRecipe.Serializer::new);
    public static final RegistryObject<RecipeType<SolderingRecipe>> SOLDERING_TYPE = RECIPE_TYPES.register("soldering",
            () -> new RecipeType<>() {
                @Override public String toString() { return "hbm:soldering"; }
            });
    public static final RegistryObject<RecipeSerializer<RotaryFurnaceRecipe>> ROTARY_FURNACE_SERIALIZER = RECIPE_SERIALIZERS.register("rotary_furnace",
            RotaryFurnaceRecipe.Serializer::new);
    public static final RegistryObject<RecipeType<RotaryFurnaceRecipe>> ROTARY_FURNACE_TYPE = RECIPE_TYPES.register("rotary_furnace",
            () -> new RecipeType<>() {
                @Override public String toString() { return "hbm:rotary_furnace"; }
            });

    private static boolean registered;

    private WorkshopRegistration() { }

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
        modBus.addListener(WorkshopRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(SOLDERING_STATION_ITEM);
            event.accept(ROTARY_FURNACE_ITEM);
        }
    }
}
