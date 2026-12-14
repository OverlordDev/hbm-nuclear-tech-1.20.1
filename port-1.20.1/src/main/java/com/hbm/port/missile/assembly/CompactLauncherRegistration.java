package com.hbm.port.missile.assembly;

import com.hbm.port.HbmPort;
import com.hbm.port.material.missing2.MissingItems2Registration;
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
 * Registration of the compact missile launcher slice: the 3 x 3 launcher, its eight footprint
 * cells, the block entity and the menu.
 *
 * <p>Ids are the original ones: {@code ModBlocks.compact_launcher} is {@code compact_launcher}; the
 * two original dummy blocks are one {@code compact_launcher_part} because the port stores the
 * footprint index in the block state instead of a dummy tile entity. The cells have no item and no
 * loot, exactly like the original dummies, whose {@code getItemDropped} returned null and whose
 * creative tab was null.</p>
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: {@link #register(IEventBus)} is called from
 * {@link MissileAssemblyRegistration#register(IEventBus)}. The guard keeps a second call
 * harmless.</p>
 */
public final class CompactLauncherRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.compact_launcher}: iron material, hardness 5, resistance 10. */
    public static final RegistryObject<Block> COMPACT_LAUNCHER = BLOCKS.register("compact_launcher",
            () -> new CompactLauncherBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()));
    /** The eight footprint cells; no item, no loot, both original dummy textures were {@code block_steel}. */
    public static final RegistryObject<Block> COMPACT_LAUNCHER_PART = BLOCKS.register("compact_launcher_part",
            () -> new CompactLauncherPartBlock(BlockBehaviour.Properties.of()
                    .strength(5.0F, 10.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .noLootTable()));
    public static final RegistryObject<Item> COMPACT_LAUNCHER_ITEM = ITEMS.register("compact_launcher",
            () -> new BlockItem(COMPACT_LAUNCHER.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<CompactLauncherEntity>> COMPACT_LAUNCHER_ENTITY = BLOCK_ENTITIES.register("compact_launcher",
            () -> BlockEntityType.Builder.of(CompactLauncherEntity::new, COMPACT_LAUNCHER.get()).build(null));
    public static final RegistryObject<MenuType<CompactLauncherMenu>> COMPACT_LAUNCHER_MENU = MENUS.register("compact_launcher",
            () -> new MenuType<>(CompactLauncherMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private CompactLauncherRegistration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(CompactLauncherRegistration::addCreativeItems);
        modBus.addListener(CompactLauncherRegistration::clientSetup);
    }

    /** {@code ModItems.rocket_fuel}: the solid fuel item of slot 4, already registered elsewhere. */
    public static Item rocketFuel() {
        return MissingItems2Registration.item("rocket_fuel");
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(COMPACT_LAUNCHER_ITEM);
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(CompactLauncherClient::registerScreen);
    }
}
