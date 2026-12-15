package com.hbm.port.block.door3;

import com.hbm.port.HbmPort;
import com.hbm.port.block.door2.DoorItem;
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
public final class Door3Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    static final RegistryObject<Block> FRAME = BLOCKS.register("seal_frame", () -> new Block(Block.Properties.of().strength(10, 100)));
    static final RegistryObject<SealController> CONTROL = BLOCKS.register("seal_controller", SealController::new);
    static final RegistryObject<SealHatch> HATCH = BLOCKS.register("seal_hatch", SealHatch::new);
    static final RegistryObject<CargoElevator> LIFT = BLOCKS.register("cargo_elevator", CargoElevator::new);
    static final RegistryObject<BlockEntityType<SealHatch.Cell>> CELL = ENTITIES.register("seal_hatch",
            () -> BlockEntityType.Builder.of(SealHatch.Cell::new, HATCH.get()).build(null));
    static final RegistryObject<BlockEntityType<ElevatorEntity>> ELEVATOR = ENTITIES.register("cargo_elevator",
            () -> BlockEntityType.Builder.of(ElevatorEntity::new, LIFT.get()).build(null));
    private static boolean registered;

    private Door3Registration() { }

    @SubscribeEvent public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        for (var block : BLOCKS.getEntries()) ITEMS.register(block.getId().getPath(), () -> block.get() instanceof CargoElevator
                ? new DoorItem(block.get()) : new BlockItem(block.get(), new Item.Properties()));
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        bus.addListener(Door3Registration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.FUNCTIONAL_BLOCKS) return;
        event.accept(FRAME);
        event.accept(CONTROL);
        event.accept(LIFT);
    }
}
