package com.hbm.port.fluid;

import com.hbm.port.HbmPort;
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
 * Registration of the universal fluid duct, the typed duct item and the game-test scaffolding.
 *
 * <p>The deferred registers are wired from {@link FluidNodeEvents}' static initialiser because
 * stage 1 must not touch {@code HbmPort}; {@link #register(IEventBus)} is idempotent, so the merge
 * can later move the call into {@code HbmPort} without changing anything else.</p>
 */
public final class FluidRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.fluid_duct_neo}: Material.iron, hardness 5, resistance 10. */
    public static final RegistryObject<Block> FLUID_DUCT = BLOCKS.register("fluid_duct_neo",
            () -> new FluidDuctBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
    /** {@code ModItems.fluid_duct}: the typed item, no crafting recipe in stage 1. */
    public static final RegistryObject<Item> FLUID_DUCT_ITEM = ITEMS.register("fluid_duct",
            () -> new FluidDuctItem(FLUID_DUCT.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<FluidDuctEntity>> FLUID_DUCT_ENTITY = BLOCK_ENTITIES.register("fluid_duct_neo",
            () -> BlockEntityType.Builder.of(FluidDuctEntity::new, FLUID_DUCT.get()).build(null));

    /** Test scaffolding for {@link FluidDuctGameTests}; no items, no creative tab, no loot. */
    public static final RegistryObject<Block> FLUID_TEST_PROVIDER = BLOCKS.register("fluid_test_provider",
            () -> new FluidTestContent.FluidTestBlock(true, BlockBehaviour.Properties.of().strength(1.0F).noLootTable()));
    public static final RegistryObject<Block> FLUID_TEST_RECEIVER = BLOCKS.register("fluid_test_receiver",
            () -> new FluidTestContent.FluidTestBlock(false, BlockBehaviour.Properties.of().strength(1.0F).noLootTable()));
    public static final RegistryObject<BlockEntityType<FluidTestContent.ProviderEntity>> FLUID_TEST_PROVIDER_ENTITY = BLOCK_ENTITIES.register("fluid_test_provider",
            () -> BlockEntityType.Builder.of(FluidTestContent.ProviderEntity::new, FLUID_TEST_PROVIDER.get()).build(null));
    public static final RegistryObject<BlockEntityType<FluidTestContent.ReceiverEntity>> FLUID_TEST_RECEIVER_ENTITY = BLOCK_ENTITIES.register("fluid_test_receiver",
            () -> BlockEntityType.Builder.of(FluidTestContent.ReceiverEntity::new, FLUID_TEST_RECEIVER.get()).build(null));

    private static boolean registered;

    private FluidRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(FluidRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(FLUID_DUCT_ITEM);
    }
}
