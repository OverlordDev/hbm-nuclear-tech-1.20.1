package com.hbm.port.block.door2;

import com.hbm.port.HbmPort;
import java.util.EnumMap;
import java.util.Map;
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
public final class Door2Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final Map<DoorType, RegistryObject<GenericDoorBlock>> DOORS = new EnumMap<>(DoorType.class);
    static {
        for (DoorType type : DoorType.values()) {
            var block = BLOCKS.register(type.id(), () -> new GenericDoorBlock(type));
            DOORS.put(type, block);
            ITEMS.register(type.id(), () -> new DoorItem(block.get()));
        }
    }
    static final RegistryObject<BlockEntityType<GenericDoorEntity>> ENTITY = ENTITIES.register("generic_door",
            () -> BlockEntityType.Builder.of(GenericDoorEntity::new, DOORS.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));
    private static boolean registered;

    private Door2Registration() { }

    @SubscribeEvent public static void construct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        bus.addListener(Door2Registration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) DOORS.values().forEach(event::accept);
    }
}
