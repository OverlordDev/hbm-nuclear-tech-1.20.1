package com.hbm.port.machine.utilmachines;

import com.hbm.port.HbmPort;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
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
 * Registration of the utility-machine slice: the combination oven, the hydraulic fracking tower and
 * the two smokestacks with their invisible shells, the six block entity types and the two menus.
 *
 * <p>Values from {@code ModBlocks}: the combination oven is Material.rock with hardness 5,
 * resistance 10 and the {@code brick_light_alt} texture; the fracking tower is Material.iron with
 * hardness 5, resistance 20 and {@code block_steel}; both stacks are Material.iron with hardness 5,
 * resistance 100 and the {@code brick_fire} / {@code concrete_colored_ext.machine} textures.</p>
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited: {@link UtilMachinesAutoRegistration}
 * calls {@link #register(IEventBus)} from {@code FMLConstructModEvent}, and the guard makes an
 * explicit call from the merge harmless.</p>
 */
public final class UtilMachinesRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.furnace_combination}: Material.rock, hardness 5, resistance 10, brick_light_alt. */
    public static final RegistryObject<Block> FURNACE_COMBINATION = BLOCKS.register("furnace_combination",
            () -> new CombinationOvenBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F).sound(SoundType.STONE).requiresCorrectToolForDrops()));
    /** The seventeen invisible {@code BlockDummyable} shells of the combination oven. */
    public static final RegistryObject<Block> FURNACE_COMBINATION_PART = BLOCKS.register("furnace_combination_part",
            () -> new CombinationOvenPartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F).sound(SoundType.STONE).noOcclusion().noLootTable().requiresCorrectToolForDrops()));
    /** {@code ModBlocks.machine_fracking_tower}: Material.iron, hardness 5, resistance 20, block_steel. */
    public static final RegistryObject<Block> MACHINE_FRACKING_TOWER = BLOCKS.register("machine_fracking_tower",
            () -> new FrackingTowerBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 20.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** The 444 invisible {@code BlockDummyable} shells of the fracking tower. */
    public static final RegistryObject<Block> MACHINE_FRACKING_TOWER_PART = BLOCKS.register("machine_fracking_tower_part",
            () -> new FrackingTowerPartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 20.0F).sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));
    /** {@code ModBlocks.chimney_brick}: Material.iron, hardness 5, resistance 100, brick_fire. */
    public static final RegistryObject<Block> CHIMNEY_BRICK = BLOCKS.register("chimney_brick",
            () -> new ChimneyBrickBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 100.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** The 116 invisible {@code BlockDummyable} shells of the brick smokestack. */
    public static final RegistryObject<Block> CHIMNEY_BRICK_PART = BLOCKS.register("chimney_brick_part",
            () -> new ChimneyPartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 100.0F).sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops(), false));
    /** {@code ModBlocks.chimney_industrial}: Material.iron, hardness 5, resistance 100, concrete machine. */
    public static final RegistryObject<Block> CHIMNEY_INDUSTRIAL = BLOCKS.register("chimney_industrial",
            () -> new ChimneyIndustrialBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 100.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** The 206 invisible {@code BlockDummyable} shells of the industrial smokestack. */
    public static final RegistryObject<Block> CHIMNEY_INDUSTRIAL_PART = BLOCKS.register("chimney_industrial_part",
            () -> new ChimneyPartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 100.0F).sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops(), true));

    public static final RegistryObject<Item> FURNACE_COMBINATION_ITEM = ITEMS.register("furnace_combination",
            () -> new UtilMachineItem(FURNACE_COMBINATION.get(), new Item.Properties(), "block.hbm.furnace_combination.desc"));
    public static final RegistryObject<Item> MACHINE_FRACKING_TOWER_ITEM = ITEMS.register("machine_fracking_tower",
            () -> new BlockItem(MACHINE_FRACKING_TOWER.get(), new Item.Properties()));
    public static final RegistryObject<Item> CHIMNEY_BRICK_ITEM = ITEMS.register("chimney_brick",
            () -> new UtilMachineItem(CHIMNEY_BRICK.get(), new Item.Properties(), "block.hbm.chimney_brick.desc"));
    public static final RegistryObject<Item> CHIMNEY_INDUSTRIAL_ITEM = ITEMS.register("chimney_industrial",
            () -> new UtilMachineItem(CHIMNEY_INDUSTRIAL.get(), new Item.Properties(), "block.hbm.chimney_industrial.desc"));

    public static final RegistryObject<BlockEntityType<CombinationOvenEntity>> FURNACE_COMBINATION_ENTITY = BLOCK_ENTITIES.register("furnace_combination",
            () -> BlockEntityType.Builder.of(CombinationOvenEntity::new, FURNACE_COMBINATION.get()).build(null));
    public static final RegistryObject<BlockEntityType<CombinationOvenPartEntity>> FURNACE_COMBINATION_PART_ENTITY = BLOCK_ENTITIES.register("furnace_combination_part",
            () -> BlockEntityType.Builder.of(CombinationOvenPartEntity::new, FURNACE_COMBINATION_PART.get()).build(null));
    public static final RegistryObject<BlockEntityType<FrackingTowerEntity>> MACHINE_FRACKING_TOWER_ENTITY = BLOCK_ENTITIES.register("machine_fracking_tower",
            () -> BlockEntityType.Builder.of(FrackingTowerEntity::new, MACHINE_FRACKING_TOWER.get()).build(null));
    public static final RegistryObject<BlockEntityType<ChimneyBrickEntity>> CHIMNEY_BRICK_ENTITY = BLOCK_ENTITIES.register("chimney_brick",
            () -> BlockEntityType.Builder.of(ChimneyBrickEntity::new, CHIMNEY_BRICK.get()).build(null));
    public static final RegistryObject<BlockEntityType<ChimneyIndustrialEntity>> CHIMNEY_INDUSTRIAL_ENTITY = BLOCK_ENTITIES.register("chimney_industrial",
            () -> BlockEntityType.Builder.of(ChimneyIndustrialEntity::new, CHIMNEY_INDUSTRIAL.get()).build(null));
    public static final RegistryObject<BlockEntityType<ChimneyPartEntity>> CHIMNEY_PART_ENTITY = BLOCK_ENTITIES.register("chimney_part",
            () -> BlockEntityType.Builder.of(ChimneyPartEntity::new, CHIMNEY_BRICK_PART.get(), CHIMNEY_INDUSTRIAL_PART.get()).build(null));

    public static final RegistryObject<MenuType<CombinationOvenMenu>> FURNACE_COMBINATION_MENU = MENUS.register("furnace_combination",
            () -> new MenuType<>(CombinationOvenMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<FrackingTowerMenu>> MACHINE_FRACKING_TOWER_MENU = MENUS.register("fracking_tower",
            () -> new MenuType<>(FrackingTowerMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private UtilMachinesRegistration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(UtilMachinesRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(FURNACE_COMBINATION_ITEM);
            event.accept(MACHINE_FRACKING_TOWER_ITEM);
            event.accept(CHIMNEY_BRICK_ITEM);
            event.accept(CHIMNEY_INDUSTRIAL_ITEM);
        }
    }

    /** The four core blocks, in registration order. */
    public static List<RegistryObject<Block>> machines() {
        return List.of(FURNACE_COMBINATION, MACHINE_FRACKING_TOWER, CHIMNEY_BRICK, CHIMNEY_INDUSTRIAL);
    }

    public static ResourceLocation id(String path) { return new ResourceLocation(HbmPort.MOD_ID, path); }
}
