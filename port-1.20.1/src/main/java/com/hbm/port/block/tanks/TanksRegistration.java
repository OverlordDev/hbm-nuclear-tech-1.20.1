package com.hbm.port.block.tanks;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.storage.BarrelEntity;
import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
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
public final class TanksRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TILES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);
    public static final RegistryObject<Block> PLASTIC = block("barrel_plastic", () -> new FluidBarrelBlock(12_000, SoundType.STONE));
    public static final RegistryObject<Block> CORRODED = block("barrel_corroded", () -> new FluidBarrelBlock(16_000, SoundType.METAL));
    public static final RegistryObject<Block> TCALLOY = block("barrel_tcalloy", () -> new FluidBarrelBlock(24_000, SoundType.METAL));
    public static final RegistryObject<Block> MAGNETIC = block("barrel_antimatter", () -> new FluidBarrelBlock(16_000, SoundType.METAL));
    public static final RegistryObject<Block> REFUELER = block("refueler", RefuelerBlock::new);
    public static final RegistryObject<Block> CHLORINE = block("vent_chlorine", () -> new VentBlock(VentBlock.Kind.CHLORINE));
    public static final RegistryObject<Block> CLOUD = block("vent_cloud", () -> new VentBlock(VentBlock.Kind.CLOUD));
    public static final RegistryObject<Block> PINK = block("vent_pink_cloud", () -> new VentBlock(VentBlock.Kind.PINK));
    public static final RegistryObject<Block> SEAL = block("vent_chlorine_seal", () -> new VentBlock(VentBlock.Kind.SEAL));
    static final RegistryObject<Block> GAS = BLOCKS.register("seal_chlorine_gas", ChlorineGasBlock::new);
    static final RegistryObject<BlockEntityType<BarrelEntity>> BARREL = TILES.register("fluid_barrel", () ->
            BlockEntityType.Builder.of(TanksRegistration::barrel, PLASTIC.get(), CORRODED.get(), TCALLOY.get(), MAGNETIC.get()).build(null));
    static final RegistryObject<BlockEntityType<RefuelerEntity>> STATION = TILES.register("refueler", () ->
            BlockEntityType.Builder.of(RefuelerEntity::new, REFUELER.get()).build(null));
    static final RegistryObject<BlockEntityType<VentBlock.VentEntity>> VENT = TILES.register("vent", () ->
            BlockEntityType.Builder.of(VentBlock.VentEntity::new, CHLORINE.get(), CLOUD.get(), PINK.get(), SEAL.get()).build(null));
    static final RegistryObject<EntityType<VentCloud>> FX = ENTITIES.register("vent_cloud", () ->
            EntityType.Builder.<VentCloud>of(VentCloud::new, MobCategory.MISC).sized(.2F, .2F).noSave()
                    .clientTrackingRange((1000 + 15) / 16).build("hbm:vent_cloud"));
    private static boolean registered;

    private TanksRegistration() { }

    private static BarrelEntity barrel(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        return new BarrelEntity(BARREL.get(), pos, state);
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register(name, factory);
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    @SubscribeEvent public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TILES.register(bus);
        ENTITIES.register(bus);
        bus.addListener(TanksRegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            for (RegistryObject<Block> block : BLOCKS.getEntries()) if (block != CORRODED && block != GAS) event.accept(block.get());
        }
    }
}
