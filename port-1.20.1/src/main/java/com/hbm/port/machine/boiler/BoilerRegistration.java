package com.hbm.port.machine.boiler;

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
 * Registration of the copper heat boiler ({@code machine_boiler}) and its invisible shell.
 *
 * <p>{@code HbmPort} does not call this module yet (the task keeps the shared mod class untouched);
 * {@link BoilerModEvents} registers it from the mod event bus through
 * {@link #register(IEventBus)}.</p>
 */
public final class BoilerRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_boiler}: Material.iron, hardness 5, resistance 10. */
    public static final RegistryObject<Block> MACHINE_BOILER = BLOCKS.register("machine_boiler",
            () -> new HeatBoilerBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .noOcclusion().requiresCorrectToolForDrops()));
    /** Invisible 3 x 4 x 3 shell; no loot and no item of its own. */
    public static final RegistryObject<Block> MACHINE_BOILER_PART = BLOCKS.register("machine_boiler_part",
            () -> new HeatBoilerPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .noOcclusion().noLootTable().requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> MACHINE_BOILER_ITEM = ITEMS.register("machine_boiler",
            () -> new com.hbm.port.client.tesr.Render3BlockItem(MACHINE_BOILER.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<HeatBoilerEntity>> MACHINE_BOILER_ENTITY = BLOCK_ENTITIES.register("machine_boiler",
            () -> BlockEntityType.Builder.of(HeatBoilerEntity::new, MACHINE_BOILER.get()).build(null));
    public static final RegistryObject<BlockEntityType<HeatBoilerPortEntity>> MACHINE_BOILER_PORT_ENTITY = BLOCK_ENTITIES.register("machine_boiler_port",
            () -> BlockEntityType.Builder.of(HeatBoilerPortEntity::new, MACHINE_BOILER_PART.get()).build(null));

    private static boolean registered;

    private BoilerRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(BoilerRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(MACHINE_BOILER_ITEM);
    }
}
