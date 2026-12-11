package com.hbm.port.machine.storage;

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
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the steel barrel, the fluid identifier and the barrel menu.
 *
 * <p>{@code HbmPort} cannot be edited in this stage, so the class registers itself through the
 * Forge automatic event subscriber scan: {@code AutomaticEventSubscriber} loads this class during
 * mod construction, the static initialiser attaches the deferred registers to the mod bus before
 * the registry events fire, and the same class supplies the client screen hook. Calling
 * {@link #register(IEventBus)} a second time (for example from a future HbmPort) is a no-op.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class BarrelRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.barrel_steel}: Material.iron, hardness 2, resistance 5, metal step sound. */
    public static final RegistryObject<Block> BARREL_STEEL = BLOCKS.register("barrel_steel",
            () -> new BarrelBlock(BlockBehaviour.Properties.of().strength(2.0F, 5.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> BARREL_STEEL_ITEM = ITEMS.register("barrel_steel",
            () -> new BlockItem(BARREL_STEEL.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<BarrelEntity>> BARREL_ENTITY = BLOCK_ENTITIES.register("barrel_steel",
            () -> BlockEntityType.Builder.of(BarrelEntity::new, BARREL_STEEL.get()).build(null));
    public static final RegistryObject<MenuType<BarrelMenu>> BARREL_MENU = MENUS.register("barrel",
            () -> new MenuType<>(BarrelMenu::new, FeatureFlags.DEFAULT_FLAGS));
    /** {@code ModItems.fluid_identifier_multi} behaviour under the single identifier's item id. */
    public static final RegistryObject<Item> FLUID_IDENTIFIER = ITEMS.register("fluid_identifier",
            () -> new ItemFluidIdentifier(new Item.Properties()));

    private static boolean registered;

    static {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    private BarrelRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(BarrelRegistration::addCreativeItems);
        modBus.addListener(BarrelRegistration::clientSetup);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(BARREL_STEEL_ITEM);
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(FLUID_IDENTIFIER);
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(BarrelClient::registerScreen);
    }
}
