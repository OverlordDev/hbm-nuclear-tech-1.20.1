package com.hbm.port.machine.flare;

import com.hbm.port.HbmPort;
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
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the flare stack, its invisible parts, its two block entity types and the GUI
 * menu. Values from {@code ModBlocks.machine_flare}: Material.iron, hardness 5, resistance 100,
 * {@code block_steel} texture, mineable with a pickaxe.
 *
 * <p>{@code HbmPort} is intentionally not edited by this slice. The class is therefore also a mod
 * bus subscriber and registers itself from {@link FMLConstructModEvent}, which fires after mod
 * construction and before the registry events. {@link #register(IEventBus)} stays the explicit
 * entry point used by the integration commit; the {@code registered} guard makes both paths safe
 * and idempotent.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class FlareRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_flare}: Material.iron, hardness 5, resistance 100, block_steel. */
    public static final RegistryObject<Block> MACHINE_FLARE = BLOCKS.register("machine_flare",
            () -> new FlareBlock(BlockBehaviour.Properties.of().strength(5.0F, 100.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** Invisible 3 x 12 x 3 shell; no loot and no item of its own. */
    public static final RegistryObject<Block> MACHINE_FLARE_PART = BLOCKS.register("machine_flare_part",
            () -> new FlarePartBlock(BlockBehaviour.Properties.of().strength(5.0F, 100.0F)
                    .sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> MACHINE_FLARE_ITEM = ITEMS.register("machine_flare",
            () -> new BlockItem(MACHINE_FLARE.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<FlareEntity>> MACHINE_FLARE_ENTITY = BLOCK_ENTITIES.register("machine_flare",
            () -> BlockEntityType.Builder.of(FlareEntity::new, MACHINE_FLARE.get()).build(null));
    public static final RegistryObject<BlockEntityType<FlarePartEntity>> MACHINE_FLARE_PORT_ENTITY = BLOCK_ENTITIES.register("machine_flare_part",
            () -> BlockEntityType.Builder.of(FlarePartEntity::new, MACHINE_FLARE_PART.get()).build(null));
    public static final RegistryObject<MenuType<FlareMenu>> MACHINE_FLARE_MENU = MENUS.register("machine_flare",
            () -> new MenuType<>(FlareMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private FlareRegistration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
    }

    /** Self-registration while {@code HbmPort} stays untouched; see the class javadoc. */
    @SubscribeEvent
    public static void onConstructMod(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    @SubscribeEvent
    public static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(MACHINE_FLARE_ITEM);
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }
}
