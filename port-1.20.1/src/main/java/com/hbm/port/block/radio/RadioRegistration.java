package com.hbm.port.block.radio;

import com.hbm.port.HbmPort;
import java.util.function.Consumer;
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
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the signals/computing radio slice: broadcaster_pc, radio_autocal,
 * radio_telex, radiobox, radiorec, tape_recorder, oc_cable_paintable, logic_block,
 * logic_block_invis and the two hidden dummy blocks of the original BlockDummyable machines.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class RadioRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    static final SimpleChannel NETWORK = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(HbmPort.MOD_ID, "radio_computing"), () -> "1", "1"::equals, "1"::equals);

    public static final RegistryObject<Block> BROADCASTER = BLOCKS.register("broadcaster_pc",
            () -> new BroadcasterBlock(BlockBehaviour.Properties.of().strength(5.0F, 15.0F).sound(SoundType.STONE)
                    .requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> AUTOCAL = BLOCKS.register("radio_autocal",
            () -> new RadioAutocalBlock(BlockBehaviour.Properties.of().strength(3.0F, 10.0F).sound(SoundType.STONE)
                    .requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> AUTOCAL_PART = BLOCKS.register("radio_autocal_part",
            () -> new RadioAutocalBlock.Part(BlockBehaviour.Properties.of().strength(3.0F, 10.0F).sound(SoundType.STONE)
                    .requiresCorrectToolForDrops().noOcclusion().noLootTable()));
    public static final RegistryObject<Block> TELEX = BLOCKS.register("radio_telex",
            () -> new RadioTelexBlock(BlockBehaviour.Properties.of().strength(3.0F, 10.0F).sound(SoundType.STONE).noOcclusion()));
    public static final RegistryObject<Block> TELEX_PART = BLOCKS.register("radio_telex_part",
            () -> new RadioTelexBlock.Part(BlockBehaviour.Properties.of().strength(3.0F, 10.0F).sound(SoundType.STONE)
                    .noOcclusion().noLootTable()));
    public static final RegistryObject<Block> RADIOBOX = BLOCKS.register("radiobox",
            () -> new RadioboxBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.STONE)
                    .requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> RADIOREC = BLOCKS.register("radiorec",
            () -> new RadioRecBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.STONE)
                    .requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> TAPE_RECORDER = BLOCKS.register("tape_recorder",
            () -> new TapeRecorderBlock(BlockBehaviour.Properties.of().strength(5.0F, 15.0F).sound(SoundType.STONE)
                    .requiresCorrectToolForDrops().noOcclusion()));
    public static final RegistryObject<Block> OC_CABLE = BLOCKS.register("oc_cable_paintable",
            () -> new OcCableBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.STONE)
                    .requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> LOGIC = BLOCKS.register("logic_block", () -> new LogicBlock(LogicBlock.properties()));
    public static final RegistryObject<Block> LOGIC_INVIS = BLOCKS.register("logic_block_invis",
            () -> new LogicBlockInvis(LogicBlock.properties().noOcclusion()));

    public static final RegistryObject<Item> BROADCASTER_ITEM = berItem("broadcaster_pc", BROADCASTER);
    public static final RegistryObject<Item> AUTOCAL_ITEM = berItem("radio_autocal", AUTOCAL);
    public static final RegistryObject<Item> TELEX_ITEM = berItem("radio_telex", TELEX);
    public static final RegistryObject<Item> RADIOBOX_ITEM = berItem("radiobox", RADIOBOX);
    public static final RegistryObject<Item> RADIOREC_ITEM = berItem("radiorec", RADIOREC);
    public static final RegistryObject<Item> TAPE_RECORDER_ITEM = berItem("tape_recorder", TAPE_RECORDER);
    public static final RegistryObject<Item> OC_CABLE_ITEM = berItem("oc_cable_paintable", OC_CABLE);
    public static final RegistryObject<Item> LOGIC_ITEM = ITEMS.register("logic_block",
            () -> new BlockItem(LOGIC.get(), new Item.Properties()));
    public static final RegistryObject<Item> LOGIC_INVIS_ITEM = ITEMS.register("logic_block_invis",
            () -> new BlockItem(LOGIC_INVIS.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<BroadcasterEntity>> BROADCASTER_ENTITY = TYPES.register("broadcaster_pc",
            () -> BlockEntityType.Builder.of(BroadcasterEntity::new, BROADCASTER.get()).build(null));
    public static final RegistryObject<BlockEntityType<RadioAutocalEntity>> AUTOCAL_ENTITY = TYPES.register("radio_autocal",
            () -> BlockEntityType.Builder.of(RadioAutocalEntity::new, AUTOCAL.get()).build(null));
    public static final RegistryObject<BlockEntityType<RadioTelexEntity>> TELEX_ENTITY = TYPES.register("radio_telex",
            () -> BlockEntityType.Builder.of(RadioTelexEntity::new, TELEX.get()).build(null));
    public static final RegistryObject<BlockEntityType<RadioboxEntity>> RADIOBOX_ENTITY = TYPES.register("radiobox",
            () -> BlockEntityType.Builder.of(RadioboxEntity::new, RADIOBOX.get()).build(null));
    public static final RegistryObject<BlockEntityType<RadioRecEntity>> RADIOREC_ENTITY = TYPES.register("radiorec",
            () -> BlockEntityType.Builder.of(RadioRecEntity::new, RADIOREC.get()).build(null));
    public static final RegistryObject<BlockEntityType<TapeRecorderEntity>> TAPE_RECORDER_ENTITY = TYPES.register("tape_recorder",
            () -> BlockEntityType.Builder.of(TapeRecorderEntity::new, TAPE_RECORDER.get()).build(null));
    public static final RegistryObject<BlockEntityType<OcCableEntity>> OC_CABLE_ENTITY = TYPES.register("oc_cable_paintable",
            () -> BlockEntityType.Builder.of(OcCableEntity::new, OC_CABLE.get()).build(null));
    public static final RegistryObject<BlockEntityType<LogicBlock.TileEntityLogicBlock>> LOGIC_ENTITY = TYPES.register("logic_block",
            () -> BlockEntityType.Builder.of(LogicBlock.TileEntityLogicBlock::new, LOGIC.get(), LOGIC_INVIS.get()).build(null));

    public static final RegistryObject<MenuType<AutocalMenu>> AUTOCAL_MENU = MENUS.register("radio_autocal",
            () -> IForgeMenuType.create(AutocalMenu::new));
    public static final RegistryObject<MenuType<TelexMenu>> TELEX_MENU = MENUS.register("radio_telex",
            () -> IForgeMenuType.create(TelexMenu::new));
    public static final RegistryObject<MenuType<RadioRecMenu>> RADIOREC_MENU = MENUS.register("radiorec",
            () -> IForgeMenuType.create(RadioRecMenu::new));
    private static boolean registered;

    private RadioRegistration() { }

    private static RegistryObject<Item> berItem(String id, RegistryObject<Block> block) {
        return ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()) {
            @Override public void initializeClient(Consumer<IClientItemExtensions> consumer) {
                consumer.accept(RadioRenderer.extensions());
            }
        });
    }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        MENUS.register(bus);
        bus.addListener(RadioRegistration::creative);
        NETWORK.messageBuilder(RadioNetwork.Edit.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(RadioNetwork.Edit::write).decoder(RadioNetwork.Edit::new)
                .consumerMainThread(RadioNetwork.Edit::apply).add();
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.FUNCTIONAL_BLOCKS) return;
        event.accept(BROADCASTER_ITEM);
        event.accept(AUTOCAL_ITEM);
        event.accept(TELEX_ITEM);
        event.accept(RADIOBOX_ITEM);
        event.accept(RADIOREC_ITEM);
        event.accept(TAPE_RECORDER_ITEM);
        event.accept(OC_CABLE_ITEM);
        event.accept(LOGIC_ITEM);
        event.accept(LOGIC_INVIS_ITEM);
    }
}
