package com.hbm.port.energy.wiring;

import com.hbm.port.HbmPort;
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
public final class WiringRegistration {
    static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    public static final RegistryObject<Block> TRANSFORMER = BLOCKS.register("machine_transformer", () -> new Block(properties()));
    public static final RegistryObject<Block> SUBSTATION = wire("substation", 20, 2, 1, 5);
    public static final RegistryObject<Block> CONNECTOR = wire("red_connector", 10, 0, 0, 1);
    public static final RegistryObject<Block> SUPER = wire("red_connector_super", 100, 0, 0, 1);
    public static final RegistryObject<Block> PYLON = wire("red_pylon", 25, 0, 0, 5);
    public static final RegistryObject<Block> STEEL = wire("red_pylon_steel", 25, 0, 0, 5);
    public static final RegistryObject<Block> SEPARATOR = wire("network_separator", 0, 1, 0, 2);
    public static final RegistryObject<Block> SWITCH = BLOCKS.register("cable_switch", () -> new ControlBlock(properties()));
    public static final RegistryObject<Block> DETECTOR = BLOCKS.register("cable_detector", () -> new ControlBlock(properties()));
    public static final RegistryObject<Block> DIODE = BLOCKS.register("cable_diode", () -> new ControlBlock(properties().noOcclusion()));
    public static final RegistryObject<Item> DRUM = ITEMS.register("wiring_red_copper", CableDrum::new);
    static final RegistryObject<BlockEntityType<ControlBlock.ControlEntity>> CONTROL = TYPES.register("wiring_control",
            () -> BlockEntityType.Builder.of(ControlBlock.ControlEntity::new, SWITCH.get(), DETECTOR.get(), DIODE.get()).build(null));
    static final RegistryObject<BlockEntityType<WiringEntity>> WIRE = TYPES.register("wiring",
            () -> BlockEntityType.Builder.of(WiringEntity::new, SUBSTATION.get(), CONNECTOR.get(), SUPER.get(),
                    PYLON.get(), STEEL.get(), SEPARATOR.get()).build(null));
    private static boolean registered;

    private static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of().strength(5, 10).sound(SoundType.METAL);
    }

    private static RegistryObject<Block> wire(String name, int range, int width, int depth, int height) {
        return BLOCKS.register(name, () -> new WiringBlock(properties().noOcclusion(), range, width, depth, height));
    }

    @SubscribeEvent
    public static void construct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.getEntries().forEach(b -> ITEMS.register(b.getId().getPath(), () -> new BlockItem(b.get(), new Item.Properties())));
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        SeparatorConfig.register();
        bus.addListener(WiringRegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            BLOCKS.getEntries().forEach(b -> { if (b != DIODE) event.accept(b.get()); });
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) event.accept(DRUM);
    }
}
