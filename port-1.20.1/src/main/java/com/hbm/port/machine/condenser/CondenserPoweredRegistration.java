package com.hbm.port.machine.condenser;

import com.hbm.port.HbmPort;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the high-power steam condenser ({@code machine_condenser_powered}) and its
 * invisible shell. {@code HbmPort} is not modified: {@link CondenserPoweredModEvents} registers
 * this module from the mod event bus through {@link #register(IEventBus)}.
 */
public final class CondenserPoweredRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_condenser_powered}: Material.iron, hardness 5, resistance 10. */
    public static final RegistryObject<Block> MACHINE_CONDENSER_POWERED = BLOCKS.register("machine_condenser_powered",
            () -> new CondenserPoweredBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()));
    /** Invisible 7 x 3 x 3 shell; no loot and no item of its own. */
    public static final RegistryObject<Block> MACHINE_CONDENSER_POWERED_PART = BLOCKS.register("machine_condenser_powered_part",
            () -> new CondenserPoweredPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .noOcclusion().noLootTable().requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> MACHINE_CONDENSER_POWERED_ITEM = ITEMS.register("machine_condenser_powered",
            () -> new BlockItem(MACHINE_CONDENSER_POWERED.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<CondenserPoweredEntity>> MACHINE_CONDENSER_POWERED_ENTITY = BLOCK_ENTITIES.register("machine_condenser_powered",
            () -> BlockEntityType.Builder.of(CondenserPoweredEntity::new, MACHINE_CONDENSER_POWERED.get()).build(null));
    public static final RegistryObject<BlockEntityType<CondenserPoweredPortEntity>> MACHINE_CONDENSER_POWERED_PORT_ENTITY = BLOCK_ENTITIES.register("machine_condenser_powered_port",
            () -> BlockEntityType.Builder.of(CondenserPoweredPortEntity::new, MACHINE_CONDENSER_POWERED_PART.get()).build(null));

    private static boolean registered;

    private CondenserPoweredRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(CondenserPoweredRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(MACHINE_CONDENSER_POWERED_ITEM);
    }
}
