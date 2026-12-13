package com.hbm.port.missile.assembly;

import com.hbm.port.HbmPort;
import com.hbm.port.material.missing2.MissingItems2Registration;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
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
 * Registration of the custom missile launch table slice: the 9 x 9 table, its 80 deck cells, the
 * table block entity and menu, and the custom missile entity.
 *
 * <p>Ids are the original ones: {@code ModBlocks.launch_table} is {@code launch_table} and the
 * original entity mapping is {@code entity_custom_missile}
 * ({@code addEntity(EntityMissileCustom.class, "entity_custom_missile", 1000)}). The two original
 * dummy blocks are one {@code launch_table_part} because the port stores the deck index in the
 * block state instead of a dummy tile entity. The deck cells have no item and no loot, exactly like
 * the original dummies, whose {@code getItemDropped} returned null and whose creative tab was
 * null.</p>
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: {@link #register(IEventBus)} is called from
 * {@link MissileAssemblyRegistration#register(IEventBus)}, which already self-registers from
 * {@code FMLConstructModEvent} in this isolated worktree. The guard keeps a second call
 * harmless.</p>
 */
public final class LaunchTableRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.launch_table}: iron material, hardness 5, resistance 10, launch_table texture. */
    public static final RegistryObject<Block> LAUNCH_TABLE = BLOCKS.register("launch_table",
            () -> new LaunchTableBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()));
    /** The 80 deck cells; no item, no loot, both original dummy textures were {@code block_steel}. */
    public static final RegistryObject<Block> LAUNCH_TABLE_PART = BLOCKS.register("launch_table_part",
            () -> new LaunchTablePartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .noLootTable()));
    public static final RegistryObject<Item> LAUNCH_TABLE_ITEM = ITEMS.register("launch_table",
            () -> new BlockItem(LAUNCH_TABLE.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<LaunchTableEntity>> LAUNCH_TABLE_ENTITY = BLOCK_ENTITIES.register("launch_table",
            () -> BlockEntityType.Builder.of(LaunchTableEntity::new, LAUNCH_TABLE.get()).build(null));
    public static final RegistryObject<MenuType<LaunchTableMenu>> LAUNCH_TABLE_MENU = MENUS.register("launch_table",
            () -> new MenuType<>(LaunchTableMenu::new, FeatureFlags.DEFAULT_FLAGS));

    /** {@code EntityMappings.entity_custom_missile}, 1.5 x 1.5 like the original {@code setSize}. */
    public static final RegistryObject<EntityType<MissileCustomEntity>> MISSILE_CUSTOM_ENTITY = ENTITY_TYPES.register("entity_custom_missile",
            () -> EntityType.Builder.<MissileCustomEntity>of(MissileCustomEntity::new, MobCategory.MISC)
                    .sized(1.5F, 1.5F).clientTrackingRange(10).updateInterval(1)
                    .build("entity_custom_missile"));

    private static boolean registered;

    private LaunchTableRegistration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        ENTITY_TYPES.register(modBus);
        modBus.addListener(LaunchTableRegistration::addCreativeItems);
        modBus.addListener(LaunchTableRegistration::clientSetup);
    }

    /** {@code ModItems.rocket_fuel}: the solid fuel item of slot 4, already registered elsewhere. */
    public static Item rocketFuel() {
        return MissingItems2Registration.item("rocket_fuel");
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(LAUNCH_TABLE_ITEM);
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(LaunchTableClient::registerScreen);
    }
}
