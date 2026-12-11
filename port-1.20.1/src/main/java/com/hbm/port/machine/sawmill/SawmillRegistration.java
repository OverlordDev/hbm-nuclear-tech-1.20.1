package com.hbm.port.machine.sawmill;

import com.hbm.port.HbmPort;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the sawmill, its invisible dummy part and the sawdust/sawblade items.
 * HbmPort calls {@link #register(IEventBus)}.
 */
public final class SawmillRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);

    public static final RegistryObject<Block> SAWMILL = BLOCKS.register("machine_sawmill",
            () -> new SawmillBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).noOcclusion()));
    public static final RegistryObject<Block> SAWMILL_PART = BLOCKS.register("machine_sawmill_part",
            () -> new SawmillPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).noOcclusion().noLootTable()));
    public static final RegistryObject<Item> SAWMILL_ITEM = ITEMS.register("machine_sawmill",
            () -> new SawmillItem(SAWMILL.get(), new Item.Properties()));
    public static final RegistryObject<Item> POWDER_SAWDUST = ITEMS.register("powder_sawdust", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SAWBLADE = ITEMS.register("sawblade", () -> new Item(new Item.Properties()));
    public static final RegistryObject<BlockEntityType<SawmillEntity>> SAWMILL_ENTITY = BLOCK_ENTITIES.register("machine_sawmill",
            () -> BlockEntityType.Builder.of(SawmillEntity::new, SAWMILL.get()).build(null));
    public static final RegistryObject<BlockEntityType<SawmillPortEntity>> SAWMILL_PORT_ENTITY = BLOCK_ENTITIES.register("machine_sawmill_port",
            () -> BlockEntityType.Builder.of(SawmillPortEntity::new, SAWMILL_PART.get()).build(null));

    private static boolean registered;

    private SawmillRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(SawmillRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(SAWMILL_ITEM);
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(POWDER_SAWDUST);
            event.accept(SAWBLADE);
        }
    }
}
