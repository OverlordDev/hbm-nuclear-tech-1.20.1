package com.hbm.port.machine.zirnox;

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
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the ZIRNOX reactor ({@code machine_zirnox}) and its invisible shell.
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited by this slice, so
 * {@link ZirnoxModEvents} registers this module from the mod bus through
 * {@link #register(IEventBus)} right after mod construction, before the registry events. The guard
 * makes a later duplicate call a no-op.</p>
 */
public final class ZirnoxRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.reactor_zirnox}: Material.iron, hardness 5, resistance 100, block_steel. */
    public static final RegistryObject<Block> MACHINE_ZIRNOX = BLOCKS.register("machine_zirnox",
            () -> new ZirnoxBlock(BlockBehaviour.Properties.of().strength(5.0F, 100.0F).sound(SoundType.METAL)
                    .noOcclusion().requiresCorrectToolForDrops()));
    /** Invisible 5 x 5 x 5 shell; no loot and no item of its own. */
    public static final RegistryObject<Block> MACHINE_ZIRNOX_PART = BLOCKS.register("machine_zirnox_part",
            () -> new ZirnoxPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 100.0F).sound(SoundType.METAL)
                    .noOcclusion().noLootTable().requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> MACHINE_ZIRNOX_ITEM = ITEMS.register("machine_zirnox",
            () -> new BlockItem(MACHINE_ZIRNOX.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<ZirnoxEntity>> MACHINE_ZIRNOX_ENTITY = BLOCK_ENTITIES.register("machine_zirnox",
            () -> BlockEntityType.Builder.of(ZirnoxEntity::new, MACHINE_ZIRNOX.get()).build(null));
    public static final RegistryObject<BlockEntityType<ZirnoxPortEntity>> MACHINE_ZIRNOX_PORT_ENTITY = BLOCK_ENTITIES.register("machine_zirnox_port",
            () -> BlockEntityType.Builder.of(ZirnoxPortEntity::new, MACHINE_ZIRNOX_PART.get()).build(null));

    public static final RegistryObject<MenuType<ZirnoxMenu>> MACHINE_ZIRNOX_MENU = MENUS.register("zirnox",
            () -> new MenuType<>(ZirnoxMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private ZirnoxRegistration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(ZirnoxRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(MACHINE_ZIRNOX_ITEM);
    }
}
