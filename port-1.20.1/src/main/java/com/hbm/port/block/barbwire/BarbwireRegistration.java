package com.hbm.port.block.barbwire;

import com.hbm.port.HbmPort;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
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

import java.util.function.Supplier;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class BarbwireRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static boolean registered;

    public static final RegistryObject<Block> BARBED_WIRE = wire(BarbedWire.Kind.PLAIN);
    public static final RegistryObject<Block> BARBED_WIRE_ACID = wire(BarbedWire.Kind.ACID);
    public static final RegistryObject<Block> BARBED_WIRE_FIRE = wire(BarbedWire.Kind.FIRE);
    public static final RegistryObject<Block> BARBED_WIRE_POISON = wire(BarbedWire.Kind.POISON);
    public static final RegistryObject<Block> BARBED_WIRE_ULTRADEATH = wire(BarbedWire.Kind.ULTRADEATH);
    public static final RegistryObject<Block> BARBED_WIRE_WITHER = wire(BarbedWire.Kind.WITHER);
    public static final RegistryObject<Block> SANDBAGS = block("sandbags", BlockSandbags::new);
    public static final RegistryObject<Block> REBAR = block("rebar", BlockRebar::new);
    public static final RegistryObject<Block> DUNGEON_CHAIN = block("dungeon_chain", BlockChain::new);
    public static final RegistryObject<BlockEntityType<RebarEntity>> REBAR_ENTITY = TYPES.register("rebar",
            () -> BlockEntityType.Builder.of(RebarEntity::new, REBAR.get()).build(null));

    private static RegistryObject<Block> wire(BarbedWire.Kind kind) {
        String suffix = kind == BarbedWire.Kind.PLAIN ? "" : "_" + kind.name().toLowerCase(java.util.Locale.ROOT);
        return block("barbed_wire" + suffix, () -> new BarbedWire(kind));
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register(name, factory);
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    static BlockBehaviour.Properties iron(float hardness, float resistance) {
        // The original iron blocks inherit Block's default stone step sound.
        return BlockBehaviour.Properties.of().strength(hardness, resistance).noOcclusion().requiresCorrectToolForDrops();
    }

    @SubscribeEvent
    public static void construct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        bus.addListener(BarbwireRegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) ITEMS.getEntries().forEach(item -> event.accept(item.get()));
    }
}
