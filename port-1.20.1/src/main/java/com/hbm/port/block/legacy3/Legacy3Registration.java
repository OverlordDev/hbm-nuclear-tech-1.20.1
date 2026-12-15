package com.hbm.port.block.legacy3;

import com.hbm.port.HbmPort;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.extensions.IForgeMenuType;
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
 * Registration of the nine legacy3 blocks and their block entities, menus and the geyser shrapnel
 * entity. {@code HbmPort} is not edited: this class self-registers from
 * {@link FMLConstructModEvent} and also exposes the guarded {@link #register(IEventBus)} entry point.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Legacy3Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);

    private static BlockBehaviour.Properties iron(float hardness, float resistance) {
        return BlockBehaviour.Properties.of().strength(hardness, resistance).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    public static final RegistryObject<Block> MACHINE_LPW2 = BLOCKS.register("machine_lpw2",
            () -> new Legacy3MultiblockBlock(iron(5.0F, 100.0F), Legacy3Layout.Kind.LPW2));
    public static final RegistryObject<Block> MACHINE_CHUNGUS = BLOCKS.register("machine_chungus",
            () -> new Legacy3MultiblockBlock(iron(5.0F, 10.0F), Legacy3Layout.Kind.CHUNGUS));
    public static final RegistryObject<Block> MACHINE_SATLINK = BLOCKS.register("machine_satlink",
            () -> new Legacy3MultiblockBlock(iron(5.0F, 10.0F), Legacy3Layout.Kind.SATLINK));
    public static final RegistryObject<Block> MACHINE_TRACKING_RADAR = BLOCKS.register("machine_tracking_radar",
            () -> new Legacy3MultiblockBlock(iron(5.0F, 10.0F), Legacy3Layout.Kind.RADAR));
    public static final RegistryObject<Block> CUSTOM_MACHINE = BLOCKS.register("custom_machine",
            () -> new CustomMachineBlock(iron(5.0F, 10.0F).lightLevel(state -> 15)));
    public static final RegistryObject<Block> CUSTOM_MACHINE_ANCHOR = BLOCKS.register("custom_machine_anchor",
            () -> new CustomMachineAnchorBlock(iron(5.0F, 10.0F)));
    public static final RegistryObject<Block> STRUCTURE_ANCHOR = BLOCKS.register("structure_anchor",
            () -> new Block(iron(2.5F, 10.0F)));
    public static final RegistryObject<Block> GEYSIR_CHLORINE = BLOCKS.register("geysir_chlorine",
            () -> new GeysirBlock(iron(5.0F, 0.0F), false));
    public static final RegistryObject<Block> GEYSIR_NETHER = BLOCKS.register("geysir_nether",
            () -> new GeysirBlock(iron(2.0F, 0.0F).lightLevel(state -> 15), true));
    /** Invisible dummy shell for the four dummyable blocks; no item and no loot. */
    public static final RegistryObject<Block> LEGACY3_PART = BLOCKS.register("legacy3_part",
            () -> new Legacy3PartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.STONE)
                    .noOcclusion().noLootTable().requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> MACHINE_LPW2_ITEM = ITEMS.register("machine_lpw2",
            () -> new BlockItem(MACHINE_LPW2.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_CHUNGUS_ITEM = ITEMS.register("machine_chungus",
            () -> new DescBlockItem(MACHINE_CHUNGUS.get(), new Item.Properties(), "block.hbm.machine_chungus.desc"));
    public static final RegistryObject<Item> MACHINE_SATLINK_ITEM = ITEMS.register("machine_satlink",
            () -> new BlockItem(MACHINE_SATLINK.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_TRACKING_RADAR_ITEM = ITEMS.register("machine_tracking_radar",
            () -> new BlockItem(MACHINE_TRACKING_RADAR.get(), new Item.Properties()));
    public static final RegistryObject<Item> CUSTOM_MACHINE_ITEM = ITEMS.register("custom_machine",
            () -> new CustomMachineItem(CUSTOM_MACHINE.get(), new Item.Properties()));
    public static final RegistryObject<Item> CUSTOM_MACHINE_ANCHOR_ITEM = ITEMS.register("custom_machine_anchor",
            () -> new BlockItem(CUSTOM_MACHINE_ANCHOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> STRUCTURE_ANCHOR_ITEM = ITEMS.register("structure_anchor",
            () -> new BlockItem(STRUCTURE_ANCHOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> GEYSIR_CHLORINE_ITEM = ITEMS.register("geysir_chlorine",
            () -> new BlockItem(GEYSIR_CHLORINE.get(), new Item.Properties()));
    public static final RegistryObject<Item> GEYSIR_NETHER_ITEM = ITEMS.register("geysir_nether",
            () -> new BlockItem(GEYSIR_NETHER.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<Lpw2Entity>> LPW2_ENTITY = BLOCK_ENTITIES.register("machine_lpw2",
            () -> BlockEntityType.Builder.of(Lpw2Entity::new, MACHINE_LPW2.get()).build(null));
    public static final RegistryObject<BlockEntityType<ChungusEntity>> CHUNGUS_ENTITY = BLOCK_ENTITIES.register("machine_chungus",
            () -> BlockEntityType.Builder.of(ChungusEntity::new, MACHINE_CHUNGUS.get()).build(null));
    public static final RegistryObject<BlockEntityType<SatLinkEntity>> SATLINK_ENTITY = BLOCK_ENTITIES.register("machine_satlink",
            () -> BlockEntityType.Builder.of(SatLinkEntity::new, MACHINE_SATLINK.get()).build(null));
    public static final RegistryObject<BlockEntityType<TrackingRadarEntity>> RADAR_ENTITY = BLOCK_ENTITIES.register("machine_tracking_radar",
            () -> BlockEntityType.Builder.of(TrackingRadarEntity::new, MACHINE_TRACKING_RADAR.get()).build(null));
    public static final RegistryObject<BlockEntityType<CustomMachineEntity>> CUSTOM_MACHINE_ENTITY = BLOCK_ENTITIES.register("custom_machine",
            () -> BlockEntityType.Builder.of(CustomMachineEntity::new, CUSTOM_MACHINE.get()).build(null));
    public static final RegistryObject<BlockEntityType<GeysirEntity>> GEYSIR_ENTITY = BLOCK_ENTITIES.register("geysir",
            () -> BlockEntityType.Builder.of(GeysirEntity::new, GEYSIR_CHLORINE.get(), GEYSIR_NETHER.get()).build(null));
    public static final RegistryObject<BlockEntityType<Legacy3PartEntity>> LEGACY3_PART_ENTITY = BLOCK_ENTITIES.register("legacy3_part",
            () -> BlockEntityType.Builder.of(Legacy3PartEntity::new, LEGACY3_PART.get()).build(null));

    public static final RegistryObject<MenuType<TrackingRadarMenu>> RADAR_MENU = MENUS.register("machine_tracking_radar",
            () -> IForgeMenuType.create(TrackingRadarMenu::new));
    public static final RegistryObject<MenuType<CustomMachineMenu>> CUSTOM_MACHINE_MENU = MENUS.register("custom_machine",
            () -> IForgeMenuType.create(CustomMachineMenu::new));

    public static final RegistryObject<EntityType<GeysirShrapnelEntity>> SHRAPNEL_ENTITY = ENTITIES.register("legacy3_shrapnel",
            () -> EntityType.Builder.<GeysirShrapnelEntity>of(GeysirShrapnelEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).fireImmune().clientTrackingRange(4).updateInterval(10).build("legacy3_shrapnel"));

    private static boolean registered;

    private Legacy3Registration() { }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        ENTITIES.register(modBus);
        Legacy3Network.register();
        modBus.addListener(Legacy3Registration::addCreativeItems);
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.FUNCTIONAL_BLOCKS) return;
        event.accept(MACHINE_LPW2_ITEM);
        event.accept(MACHINE_CHUNGUS_ITEM);
        event.accept(MACHINE_SATLINK_ITEM);
        event.accept(MACHINE_TRACKING_RADAR_ITEM);
        event.accept(CUSTOM_MACHINE_ANCHOR_ITEM);
        for (Legacy3CustomMachines.MachineConfiguration config : Legacy3CustomMachines.all()) {
            ItemStack stack = new ItemStack(CUSTOM_MACHINE_ITEM.get());
            stack.getOrCreateTag().putString("machineType", config.unlocalizedName);
            event.accept(stack);
        }
    }
}
