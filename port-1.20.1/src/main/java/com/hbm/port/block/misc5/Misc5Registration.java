package com.hbm.port.block.misc5;

import com.hbm.port.HbmPort;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** The fan and the spikes block. */
public final class Misc5Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);

    public static final RegistryObject<Block> FAN = BLOCKS.register("fan", FanBlock::new);
    public static final RegistryObject<Block> SPIKES = BLOCKS.register("spikes", SpikesBlock::new);
    public static final RegistryObject<BlockEntityType<FanEntity>> FAN_ENTITY = ENTITIES.register("fan",
            () -> BlockEntityType.Builder.of(FanEntity::new, FAN.get()).build(null));

    private static boolean registered;

    static {
        ITEMS.register("fan", () -> new BlockItem(FAN.get(), new Item.Properties()));
        ITEMS.register("spikes", () -> new BlockItem(SPIKES.get(), new Item.Properties()));
    }

    private Misc5Registration() { }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        bus.addListener(Misc5Registration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(FAN.get());
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) event.accept(SPIKES.get());
    }
}
