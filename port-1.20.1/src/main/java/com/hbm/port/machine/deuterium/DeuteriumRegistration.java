package com.hbm.port.machine.deuterium;

import com.hbm.port.HbmPort;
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
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the deuterium tower, deuterium extractor, plutonium hexafluoride tank and big
 * tank.
 *
 * <p>Values from {@code ModBlocks}: {@code machine_deuterium_extractor} is Material.iron, hardness
 * 5, resistance 10 and its two original textures; {@code machine_deuterium_tower} is Material.iron,
 * hardness 10, resistance 20 and {@code concrete}; {@code machine_puf6_tank} is Material.iron,
 * 5/10; {@code machine_bigasstank} is Material.iron, 5/10 and {@code block_steel}. The invisible
 * shells use the hardness of their own machine (10/20 and 5/10) and carry no loot table.</p>
 *
 * <p>{@code HbmPort} is merge-owned and is not edited in this worktree:
 * {@link DeuteriumAutoRegistration} calls {@link #register(IEventBus)} from
 * {@code FMLConstructModEvent}, and the guard makes a later explicit call harmless.</p>
 */
public final class DeuteriumRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /// BLOCKS ///
    /** {@code ModBlocks.machine_deuterium_extractor}: hardness 5, resistance 10. */
    public static final RegistryObject<Block> MACHINE_DEUTERIUM_EXTRACTOR = BLOCKS.register("machine_deuterium_extractor",
            () -> new DeuteriumExtractorBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** {@code ModBlocks.machine_deuterium_tower}: hardness 10, resistance 20. */
    public static final RegistryObject<Block> MACHINE_DEUTERIUM_TOWER = BLOCKS.register("machine_deuterium_tower",
            () -> new DeuteriumTowerBlock(BlockBehaviour.Properties.of().strength(10.0F, 20.0F)
                    .sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
    /** {@code ModBlocks.machine_puf6_tank}: hardness 5, resistance 10, no drop. */
    public static final RegistryObject<Block> MACHINE_PUF6_TANK = BLOCKS.register("machine_puf6_tank",
            () -> new PuF6TankBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));
    /** {@code ModBlocks.machine_bigasstank}: hardness 5, resistance 10. */
    public static final RegistryObject<Block> MACHINE_BIGASSTANK = BLOCKS.register("machine_bigasstank",
            () -> new BigAssTankBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));

    /** Invisible shell of the 2 x 10 x 3 tower, 10/20 like the core. */
    public static final RegistryObject<Block> DEUTERIUM_TOWER_PART = BLOCKS.register("machine_deuterium_tower_part",
            () -> new DeuteriumPartBlock(BlockBehaviour.Properties.of().strength(10.0F, 20.0F)
                    .sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));
    /** Invisible shell of the 594-cell big tank, 5/10 like the core. */
    public static final RegistryObject<Block> BIGASSTANK_PART = BLOCKS.register("machine_bigasstank_part",
            () -> new DeuteriumPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));

    /// ITEMS ///
    public static final RegistryObject<Item> MACHINE_DEUTERIUM_EXTRACTOR_ITEM = ITEMS.register("machine_deuterium_extractor",
            () -> new BlockItem(MACHINE_DEUTERIUM_EXTRACTOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_DEUTERIUM_TOWER_ITEM = ITEMS.register("machine_deuterium_tower",
            () -> new BlockItem(MACHINE_DEUTERIUM_TOWER.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_PUF6_TANK_ITEM = ITEMS.register("machine_puf6_tank",
            () -> new BlockItem(MACHINE_PUF6_TANK.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_BIGASSTANK_ITEM = ITEMS.register("machine_bigasstank",
            () -> new BlockItem(MACHINE_BIGASSTANK.get(), new Item.Properties()));

    /// BLOCK ENTITIES ///
    public static final RegistryObject<BlockEntityType<DeuteriumExtractorEntity>> DEUTERIUM_EXTRACTOR_ENTITY = BLOCK_ENTITIES.register("machine_deuterium_extractor",
            () -> BlockEntityType.Builder.of(DeuteriumExtractorEntity::new, MACHINE_DEUTERIUM_EXTRACTOR.get()).build(null));
    public static final RegistryObject<BlockEntityType<DeuteriumTowerEntity>> DEUTERIUM_TOWER_ENTITY = BLOCK_ENTITIES.register("machine_deuterium_tower",
            () -> BlockEntityType.Builder.of(DeuteriumTowerEntity::new, MACHINE_DEUTERIUM_TOWER.get()).build(null));
    public static final RegistryObject<BlockEntityType<PuF6TankEntity>> PUF6_TANK_ENTITY = BLOCK_ENTITIES.register("machine_puf6_tank",
            () -> BlockEntityType.Builder.of(PuF6TankEntity::new, MACHINE_PUF6_TANK.get()).build(null));
    public static final RegistryObject<BlockEntityType<BigAssTankEntity>> BIGASSTANK_ENTITY = BLOCK_ENTITIES.register("machine_bigasstank",
            () -> BlockEntityType.Builder.of(BigAssTankEntity::new, MACHINE_BIGASSTANK.get()).build(null));
    public static final RegistryObject<BlockEntityType<DeuteriumPartEntity>> DEUTERIUM_PART_ENTITY = BLOCK_ENTITIES.register("deuterium_part",
            () -> BlockEntityType.Builder.of(DeuteriumPartEntity::new, DEUTERIUM_TOWER_PART.get(), BIGASSTANK_PART.get()).build(null));

    /// MENUS ///
    public static final RegistryObject<MenuType<BigAssTankMenu>> BIGASSTANK_MENU = MENUS.register("bigasstank",
            () -> new MenuType<>(BigAssTankMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private DeuteriumRegistration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(DeuteriumRegistration::addCreativeItems);
        modBus.addListener(DeuteriumRegistration::clientSetup);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(MACHINE_DEUTERIUM_EXTRACTOR_ITEM);
            event.accept(MACHINE_DEUTERIUM_TOWER_ITEM);
            event.accept(MACHINE_PUF6_TANK_ITEM);
            event.accept(MACHINE_BIGASSTANK_ITEM);
        }
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(DeuteriumClientSetup::registerScreens);
    }
}
