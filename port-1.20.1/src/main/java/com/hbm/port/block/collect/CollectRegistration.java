package com.hbm.port.block.collect;

import com.hbm.port.HbmPort;
import java.util.EnumMap;
import java.util.function.Consumer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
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
public final class CollectRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final EnumMap<CollectType, RegistryObject<CollectBlock>> TYPES = new EnumMap<>(CollectType.class);
    private static boolean registered;

    static {
        for (CollectType type : CollectType.values()) {
            var block = BLOCKS.register(type.id, () -> new CollectBlock(type));
            TYPES.put(type, block);
            ITEMS.register(type.id, () -> new BlockItem(block.get(), new Item.Properties()) {
                @Override public void initializeClient(Consumer<IClientItemExtensions> consumer) {
                    consumer.accept(CollectClient.items());
                }
            });
        }
    }

    static final RegistryObject<BlockEntityType<CollectBlock.Display>> DISPLAY = ENTITIES.register("collectible",
            () -> BlockEntityType.Builder.of(CollectBlock.Display::new,
                    TYPES.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));

    @SubscribeEvent public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        bus.addListener(CollectRegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) TYPES.forEach((type, block) -> {
            if (type.meta != 0) event.accept(block.get());
        });
    }
}
