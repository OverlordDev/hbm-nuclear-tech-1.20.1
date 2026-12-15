package com.hbm.port.block.powergen2;

import com.hbm.port.HbmPort;
import java.util.EnumMap;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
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
public final class Powergen2Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    static final EnumMap<Machine, RegistryObject<MachineBlock>> CORES = new EnumMap<>(Machine.class);
    static {
        for (Machine kind : Machine.values()) {
            var block = BLOCKS.register(kind.id, () -> new MachineBlock(kind));
            CORES.put(kind, block);
            ITEMS.register(kind.id, () -> new BlockItem(block.get(), new Item.Properties()));
        }
    }
    static final RegistryObject<MachinePart> PART = BLOCKS.register("powergen2_part", MachinePart::new);
    static final RegistryObject<BlockEntityType<MachinePart.Proxy>> PROXY = TYPES.register("powergen2_part",
            () -> BlockEntityType.Builder.of(MachinePart.Proxy::new, PART.get()).build(null));
    static final RegistryObject<BlockEntityType<Engine>> ENGINE = TYPES.register("powergen2_engine",
            () -> BlockEntityType.Builder.of(Engine::new, Machine.STEAM.block(), Machine.STIRLING.block(), Machine.STEEL.block(), Machine.CREATIVE.block()).build(null));
    static final RegistryObject<BlockEntityType<GasTurbine>> GAS = TYPES.register(Machine.GAS.id,
            () -> BlockEntityType.Builder.of(GasTurbine::new, Machine.GAS.block()).build(null));
    static final RegistryObject<BlockEntityType<HeatExchanger>> HEATER = TYPES.register(Machine.HEATER.id,
            () -> BlockEntityType.Builder.of(HeatExchanger::new, Machine.HEATER.block()).build(null));
    static final RegistryObject<MenuType<MachineMenu>> GAS_MENU = menu(Machine.GAS);
    static final RegistryObject<MenuType<MachineMenu>> HEATER_MENU = menu(Machine.HEATER);
    private static boolean registered;

    private static RegistryObject<MenuType<MachineMenu>> menu(Machine kind) {
        return MENUS.register(kind.id, () -> new MenuType<>((id, inv) -> new MachineMenu(id, inv, kind), FeatureFlags.DEFAULT_FLAGS));
    }

    @SubscribeEvent public static void construct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        MENUS.register(bus);
        bus.addListener(Powergen2Registration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) CORES.values().forEach(block -> event.accept(block.get()));
    }
}
