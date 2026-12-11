package com.hbm.port.energy;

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
 * Registration of the UNINOS power node network and the red copper cable.
 * HbmPort calls {@link #register(IEventBus)}; the Forge-bus side lives in {@link EnergyNodeEvents}.
 */
public final class EnergyRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.red_cable}: Material.iron, hardness 5, resistance 10, cable_neo texture. */
    public static final RegistryObject<Block> RED_CABLE = BLOCKS.register("red_cable",
            () -> new CableBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL).noOcclusion()));
    public static final RegistryObject<Item> RED_CABLE_ITEM = ITEMS.register("red_cable",
            () -> new BlockItem(RED_CABLE.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<CableEntity>> RED_CABLE_ENTITY = BLOCK_ENTITIES.register("red_cable",
            () -> BlockEntityType.Builder.of(CableEntity::new, RED_CABLE.get()).build(null));

    /** Test scaffolding for {@link PowerNodeGameTests}; no items, no creative tab. */
    public static final RegistryObject<Block> POWER_TEST_PROVIDER = BLOCKS.register("power_test_provider",
            () -> new PowerTestContent.PowerTestBlock(true, BlockBehaviour.Properties.of().strength(1.0F).noLootTable()));
    public static final RegistryObject<Block> POWER_TEST_RECEIVER = BLOCKS.register("power_test_receiver",
            () -> new PowerTestContent.PowerTestBlock(false, BlockBehaviour.Properties.of().strength(1.0F).noLootTable()));
    public static final RegistryObject<BlockEntityType<PowerTestContent.ProviderEntity>> POWER_TEST_PROVIDER_ENTITY = BLOCK_ENTITIES.register("power_test_provider",
            () -> BlockEntityType.Builder.of(PowerTestContent.ProviderEntity::new, POWER_TEST_PROVIDER.get()).build(null));
    public static final RegistryObject<BlockEntityType<PowerTestContent.ReceiverEntity>> POWER_TEST_RECEIVER_ENTITY = BLOCK_ENTITIES.register("power_test_receiver",
            () -> BlockEntityType.Builder.of(PowerTestContent.ReceiverEntity::new, POWER_TEST_RECEIVER.get()).build(null));

    private static boolean registered;

    private EnergyRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(EnergyRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(RED_CABLE_ITEM);
    }
}
