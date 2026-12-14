package com.hbm.port.block.lighting;

import com.hbm.port.HbmPort;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class LightingRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static boolean registered;
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    static final RegistryObject<BlockEntityType<BlockLanternBehemoth.Communication>> COMMUNICATION;

    static {
        for (String color : new String[]{"blue", "green"}) {
            String id = "lamp_tritium_" + color;
            add(id + "_off", () -> new TritiumLamp(id + "_on", false));
            add(id + "_on", () -> new TritiumLamp(id + "_off", true));
        }
        add("lantern", () -> new BlockLantern(15));
        RegistryObject<Block> old = add("lantern_behemoth", BlockLanternBehemoth::new);
        COMMUNICATION = ENTITIES.register("lantern_behemoth", () -> BlockEntityType.Builder.of(
                BlockLanternBehemoth.Communication::new, old.get()).build(null));
        add("lamp_demon", DemonLamp::new);
        for (Spotlight.Type type : Spotlight.Type.values()) {
            String id = "spotlight_" + type.id;
            add(id, () -> new Spotlight(id + "_off", true, type));
            add(id + "_off", () -> new Spotlight(id, false, type));
        }
    }

    private static RegistryObject<Block> add(String id, Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register(id, factory);
        ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
    }
}
