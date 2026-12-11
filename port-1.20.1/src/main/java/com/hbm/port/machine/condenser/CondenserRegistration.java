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
 * Registration of the steam condenser ({@code machine_condenser}).
 *
 * <p>{@code HbmPort} does not call this module yet (the task keeps the shared mod class untouched);
 * {@link CondenserModEvents} registers it from the mod event bus through
 * {@link #register(IEventBus)}. The guard makes a later explicit integration call harmless.</p>
 */
public final class CondenserRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_condenser}: Material.iron, hardness 5, resistance 10. */
    public static final RegistryObject<Block> MACHINE_CONDENSER = BLOCKS.register("machine_condenser",
            () -> new CondenserBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> MACHINE_CONDENSER_ITEM = ITEMS.register("machine_condenser",
            () -> new BlockItem(MACHINE_CONDENSER.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<CondenserEntity>> MACHINE_CONDENSER_ENTITY = BLOCK_ENTITIES.register("machine_condenser",
            () -> BlockEntityType.Builder.of(CondenserEntity::new, MACHINE_CONDENSER.get()).build(null));

    private static boolean registered;

    private CondenserRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(CondenserRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(MACHINE_CONDENSER_ITEM);
    }
}
