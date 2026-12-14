package com.hbm.port.block.watz;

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
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class WatzRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().strength(5, 10).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    public static final RegistryObject<Block> WATZ = BLOCKS.register("watz", WatzBlock::new);
    public static final RegistryObject<Block> COOLER = BLOCKS.register("watz_cooler", () -> new Block(metal()));
    public static final RegistryObject<Block> ELEMENT = BLOCKS.register("watz_element", () -> new Block(metal()));
    public static final RegistryObject<Block> END = BLOCKS.register("watz_end", StabilityBlock::new);
    public static final RegistryObject<Block> PUMP = BLOCKS.register("watz_pump", WatzPump::new);
    public static final RegistryObject<Block> STRUCT = BLOCKS.register("struct_watz_core", WatzStructure::new);
    public static final RegistryObject<BlockEntityType<WatzEntity>> CORE = ENTITIES.register("watz",
            () -> BlockEntityType.Builder.of(WatzEntity::new, WATZ.get()).build(null));
    public static final RegistryObject<BlockEntityType<WatzPort>> PORT = ENTITIES.register("watz_port",
            () -> BlockEntityType.Builder.of(WatzPort::new, WATZ.get()).build(null));
    public static final RegistryObject<BlockEntityType<WatzStructure.Checker>> CHECKER = ENTITIES.register("struct_watz_core",
            () -> BlockEntityType.Builder.of(WatzStructure.Checker::new, STRUCT.get()).build(null));
    public static final RegistryObject<MenuType<WatzMenu>> MENU = MENUS.register("watz", () -> new MenuType<>(WatzMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<Item> BOLT = ITEMS.register("bolt_dura_steel", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> TOOL = ITEMS.register("boltgun", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> BOLTED = ITEMS.register("watz_end_bolted", StabilityBlock.RivetedItem::new);
    private static boolean registered;

    @SubscribeEvent
    public static void construct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        for (RegistryObject<Block> block : BLOCKS.getEntries()) {
            ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties()));
        }
        for (WatzPellet.Type type : WatzPellet.Type.values()) {
            type.fresh = ITEMS.register("watz_pellet_" + type.getSerializedName(), () -> new WatzPellet(type, false));
            type.spent = ITEMS.register("watz_pellet_depleted_" + type.getSerializedName(), () -> new WatzPellet(type, true));
        }
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        bus.addListener(WatzRegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) ITEMS.getEntries().forEach(event::accept);
    }
}
