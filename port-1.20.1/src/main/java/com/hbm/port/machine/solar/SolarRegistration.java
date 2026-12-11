package com.hbm.port.machine.solar;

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

/**
 * Registration of the solar tower boiler ({@code machine_solar_boiler}) and the heliostat mirror
 * ({@code solar_mirror}).
 *
 * <p>The original registers both blocks in {@code ModBlocks} with {@code Material.iron}, hardness
 * 5 and resistance 10. The boiler is a 3 x 3 x 3 dummyable with placement offset 1; its top-centre
 * dummy carries the {@code TileEntityProxyCombo(false, false, true)} of the upper fluid port. The
 * mirror is a single non-opaque block whose moving panel is driven by the block entity target.</p>
 *
 * <p>{@code HbmPort} is not touched by this slice. Forge injects this class as an automatic mod
 * event subscriber during mod construction and {@link FMLConstructModEvent} is posted right after
 * that, still before any {@code RegisterEvent}, so the deferred registers are attached to the mod
 * bus in time. {@link #register(IEventBus)} is idempotent and can also be called explicitly later
 * without registering anything twice.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class SolarRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_solar_boiler}: Material.iron, hardness 5, resistance 10. */
    public static final RegistryObject<Block> MACHINE_SOLAR_BOILER = BLOCKS.register("machine_solar_boiler",
            () -> new SolarBoilerBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .noOcclusion().requiresCorrectToolForDrops()));
    /** Invisible 3 x 3 x 3 shell; only the top-centre dummy is a fluid proxy. No loot of its own. */
    public static final RegistryObject<Block> MACHINE_SOLAR_BOILER_PART = BLOCKS.register("machine_solar_boiler_part",
            () -> new SolarBoilerPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .noOcclusion().noLootTable().requiresCorrectToolForDrops()));
    /** {@code ModBlocks.solar_mirror}: Material.iron, hardness 5, resistance 10. */
    public static final RegistryObject<Block> SOLAR_MIRROR = BLOCKS.register("solar_mirror",
            () -> new SolarMirrorBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .noOcclusion().requiresCorrectToolForDrops()));

    public static final RegistryObject<Item> MACHINE_SOLAR_BOILER_ITEM = ITEMS.register("machine_solar_boiler",
            () -> new BlockItem(MACHINE_SOLAR_BOILER.get(), new Item.Properties()));
    public static final RegistryObject<Item> SOLAR_MIRROR_ITEM = ITEMS.register("solar_mirror",
            () -> new BlockItem(SOLAR_MIRROR.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<SolarBoilerEntity>> MACHINE_SOLAR_BOILER_ENTITY = BLOCK_ENTITIES.register("machine_solar_boiler",
            () -> BlockEntityType.Builder.of(SolarBoilerEntity::new, MACHINE_SOLAR_BOILER.get()).build(null));
    public static final RegistryObject<BlockEntityType<SolarBoilerPortEntity>> MACHINE_SOLAR_BOILER_PORT_ENTITY = BLOCK_ENTITIES.register("machine_solar_boiler_port",
            () -> BlockEntityType.Builder.of(SolarBoilerPortEntity::new, MACHINE_SOLAR_BOILER_PART.get()).build(null));
    public static final RegistryObject<BlockEntityType<SolarMirrorEntity>> SOLAR_MIRROR_ENTITY = BLOCK_ENTITIES.register("solar_mirror",
            () -> BlockEntityType.Builder.of(SolarMirrorEntity::new, SOLAR_MIRROR.get()).build(null));

    private static boolean registered;

    private SolarRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(SolarRegistration::addCreativeItems);
    }

    /** Attaches the registers before the registry events, without requiring a HbmPort edit. */
    @SubscribeEvent public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(MACHINE_SOLAR_BOILER_ITEM);
            event.accept(SOLAR_MIRROR_ITEM);
        }
    }
}
