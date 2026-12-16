package com.hbm.port.machine.turbine;

import com.hbm.port.HbmPort;
import com.hbm.port.client.tesr.Render4BlockItem;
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
 * Registration of the industrial steam turbine ({@code machine_industrial_turbine}) and its
 * invisible shell. {@code HbmPort} is not modified: {@link TurbineModEvents} registers this module
 * from the mod event bus through {@link #register(IEventBus)}.
 */
public final class TurbineRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_industrial_turbine}: Material.iron, hardness 5, resistance 10. */
    public static final RegistryObject<Block> MACHINE_INDUSTRIAL_TURBINE = BLOCKS.register("machine_industrial_turbine",
            () -> new IndustrialTurbineBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()));
    /** Invisible 7 x 3 x 3 shell; no loot and no item of its own. */
    public static final RegistryObject<Block> MACHINE_INDUSTRIAL_TURBINE_PART = BLOCKS.register("machine_industrial_turbine_part",
            () -> new IndustrialTurbinePartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .noOcclusion().noLootTable().requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> MACHINE_INDUSTRIAL_TURBINE_ITEM = ITEMS.register("machine_industrial_turbine",
            () -> new Render4BlockItem(MACHINE_INDUSTRIAL_TURBINE.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<IndustrialTurbineEntity>> MACHINE_INDUSTRIAL_TURBINE_ENTITY = BLOCK_ENTITIES.register("machine_industrial_turbine",
            () -> BlockEntityType.Builder.of(IndustrialTurbineEntity::new, MACHINE_INDUSTRIAL_TURBINE.get()).build(null));
    public static final RegistryObject<BlockEntityType<IndustrialTurbinePortEntity>> MACHINE_INDUSTRIAL_TURBINE_PORT_ENTITY = BLOCK_ENTITIES.register("machine_industrial_turbine_port",
            () -> BlockEntityType.Builder.of(IndustrialTurbinePortEntity::new, MACHINE_INDUSTRIAL_TURBINE_PART.get()).build(null));

    private static boolean registered;

    private TurbineRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(TurbineRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(MACHINE_INDUSTRIAL_TURBINE_ITEM);
    }
}
