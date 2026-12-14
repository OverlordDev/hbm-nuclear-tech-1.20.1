package com.hbm.port.block.ladders;

import com.hbm.port.HbmPort;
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
public final class LaddersRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    static final RegistryObject<Block> LOOT = BLOCKS.register("deco_loot", BlockLoot::new);
    static final RegistryObject<BlockEntityType<LootPile>> PILE = ENTITIES.register("deco_loot",
            () -> BlockEntityType.Builder.of(LootPile::new, LOOT.get()).build(null));
    private static boolean registered;

    static {
        for (String metal : new String[]{"sturdy", "gold", "copper", "titanium", "steel"}) {
            BLOCKS.register("ladder_" + metal, BlockNTMLadder::new);
        }
        BLOCKS.register("tile_lab", () -> new BlockOutgas(false));
        BLOCKS.register("tile_lab_cracked", () -> new BlockOutgas(false));
        BLOCKS.register("tile_lab_broken", () -> new BlockOutgas(true));
        for (RegistryObject<Block> block : BLOCKS.getEntries()) {
            ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties()));
        }
    }

    private LaddersRegistration() { }

    @SubscribeEvent
    public static void construct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        bus.addListener(LaddersRegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            for (RegistryObject<Block> block : BLOCKS.getEntries()) if (block != LOOT) event.accept(block.get());
        }
    }
}
