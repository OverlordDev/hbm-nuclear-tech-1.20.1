package com.hbm.port.block.power3;

import com.hbm.port.HbmPort;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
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
public final class Power3Registration {
    static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    public static final RegistryObject<Block> BUS = BLOCKS.register("capacitor_bus", Capacitor.Bus::new);
    public static final RegistryObject<Block> COPPER = capacitor("copper", 1_000_000L);
    public static final RegistryObject<Block> GOLD = capacitor("gold", 5_000_000L);
    public static final RegistryObject<Block> NIOBIUM = capacitor("niobium", 25_000_000L);
    public static final RegistryObject<Block> TANTALIUM = capacitor("tantalium", 150_000_000L);
    public static final RegistryObject<Block> SCHRABIDATE = capacitor("schrabidate", 50_000_000_000L);
    public static final RegistryObject<Block> CHARGER = BLOCKS.register("charger", Charger::new);
    public static final RegistryObject<Block> TESLA = BLOCKS.register("tesla", Tesla::new);
    public static final RegistryObject<Block> METEOR = BLOCKS.register("meteor_battery", () ->
            new Block(Properties.of().strength(15, 360).sound(SoundType.STONE).requiresCorrectToolForDrops()) {
                @Override public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> lines, TooltipFlag flag) {
                    lines.add(Component.literal("Provides infinite charge to tesla coils"));
                }
            });
    static final RegistryObject<BlockEntityType<Capacitor.Connector>> CONNECTOR = TYPES.register("capacitor_bus", () ->
            BlockEntityType.Builder.of(Capacitor.Connector::new, BUS.get()).build(null));
    static final RegistryObject<BlockEntityType<Charger.Station>> STATION = TYPES.register("charger", () ->
            BlockEntityType.Builder.of(Charger.Station::new, CHARGER.get()).build(null));
    static final RegistryObject<BlockEntityType<Tesla.Coil>> COIL = TYPES.register("tesla", () ->
            BlockEntityType.Builder.of(Tesla.Coil::new, TESLA.get()).build(null));
    private static boolean registered;

    private static RegistryObject<Block> capacitor(String tier, long nominal) {
        return BLOCKS.register("capacitor_" + tier, () -> new Capacitor(nominal));
    }

    static Properties properties() {
        return Properties.of().strength(5, 10).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    @SubscribeEvent public static void construct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.getEntries().forEach(b -> ITEMS.register(b.getId().getPath(), () -> new BlockItem(b.get(), new Item.Properties())));
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        bus.addListener(Power3Registration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            for (var entry : List.of(COPPER, CHARGER, METEOR, TESLA)) event.accept(entry.get());
        }
    }
}
