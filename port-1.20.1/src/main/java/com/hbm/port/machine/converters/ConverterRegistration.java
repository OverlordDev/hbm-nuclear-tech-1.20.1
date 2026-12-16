package com.hbm.port.machine.converters;

import com.hbm.port.client.tesr.Render2BlockItem;
import com.hbm.port.HbmPort;
import com.hbm.port.machine.utilmachines.UtilMachineItem;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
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
 * Registration of the converter slice: the two HE/RF converters, the drainage pipe, the combinator
 * funnel, the oil-spill layer and their block entities plus the funnel menu.
 *
 * <p>Block values from {@code ModBlocks}: both converters and the drain are {@code Material.iron}
 * with hardness 5 and resistance 10; the funnel is {@code Material.iron} with hardness 10 and
 * resistance 20. The oil-spill layer keeps the original hardness 0.1, snow step sound and no drop,
 * but is a support block of the drain and therefore has no item.</p>
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited: {@link ConverterAutoRegistration}
 * calls {@link #register(IEventBus)} from {@code FMLConstructModEvent}, and the {@code registered}
 * guard makes an explicit call from the merge harmless.</p>
 */
public final class ConverterRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_converter_he_rf}: Material.iron, hardness 5, resistance 10. */
    public static final RegistryObject<Block> MACHINE_CONVERTER_HE_RF = BLOCKS.register("machine_converter_he_rf",
            () -> new ConverterHeRfBlock(machine(5.0F, 10.0F)));
    /** {@code ModBlocks.machine_converter_rf_he}: Material.iron, hardness 5, resistance 10. */
    public static final RegistryObject<Block> MACHINE_CONVERTER_RF_HE = BLOCKS.register("machine_converter_rf_he",
            () -> new ConverterRfHeBlock(machine(5.0F, 10.0F)));
    /** {@code ModBlocks.machine_drain}: Material.iron, hardness 5, resistance 10, concrete texture. */
    public static final RegistryObject<Block> MACHINE_DRAIN = BLOCKS.register("machine_drain",
            () -> new MachineDrainBlock(machine(5.0F, 10.0F)));
    /** The two invisible {@code BlockDummyable} shells behind the drain core; no item, no loot. */
    public static final RegistryObject<Block> MACHINE_DRAIN_PART = BLOCKS.register("machine_drain_part",
            () -> new MachineDrainPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));
    /** {@code ModBlocks.machine_funnel}: Material.iron, hardness 10, resistance 20. */
    public static final RegistryObject<Block> MACHINE_FUNNEL = BLOCKS.register("machine_funnel",
            () -> new MachineFunnelBlock(machine(10.0F, 20.0F)));
    /** {@code ModBlocks.oil_spill}: Material.ground, hardness 0.1, snow sound, no item, no drop. */
    public static final RegistryObject<Block> OIL_SPILL = BLOCKS.register("oil_spill",
            () -> new OilSpillBlock(BlockBehaviour.Properties.of().destroyTime(0.1F).sound(SoundType.SNOW)
                    .noOcclusion().replaceable().noLootTable()));

    public static final RegistryObject<Item> MACHINE_CONVERTER_HE_RF_ITEM = ITEMS.register("machine_converter_he_rf",
            () -> new BlockItem(MACHINE_CONVERTER_HE_RF.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_CONVERTER_RF_HE_ITEM = ITEMS.register("machine_converter_rf_he",
            () -> new BlockItem(MACHINE_CONVERTER_RF_HE.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_DRAIN_ITEM = ITEMS.register("machine_drain",
            () -> new Render2BlockItem(MACHINE_DRAIN.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_FUNNEL_ITEM = ITEMS.register("machine_funnel",
            () -> new UtilMachineItem(MACHINE_FUNNEL.get(), new Item.Properties(), "block.hbm.machine_funnel.desc"));

    public static final RegistryObject<BlockEntityType<ConverterHeRfEntity>> MACHINE_CONVERTER_HE_RF_ENTITY =
            BLOCK_ENTITIES.register("machine_converter_he_rf",
                    () -> BlockEntityType.Builder.of(ConverterHeRfEntity::new, MACHINE_CONVERTER_HE_RF.get()).build(null));
    public static final RegistryObject<BlockEntityType<ConverterRfHeEntity>> MACHINE_CONVERTER_RF_HE_ENTITY =
            BLOCK_ENTITIES.register("machine_converter_rf_he",
                    () -> BlockEntityType.Builder.of(ConverterRfHeEntity::new, MACHINE_CONVERTER_RF_HE.get()).build(null));
    public static final RegistryObject<BlockEntityType<MachineDrainEntity>> MACHINE_DRAIN_ENTITY =
            BLOCK_ENTITIES.register("machine_drain",
                    () -> BlockEntityType.Builder.of(MachineDrainEntity::new, MACHINE_DRAIN.get()).build(null));
    public static final RegistryObject<BlockEntityType<MachineFunnelEntity>> MACHINE_FUNNEL_ENTITY =
            BLOCK_ENTITIES.register("machine_funnel",
                    () -> BlockEntityType.Builder.of(MachineFunnelEntity::new, MACHINE_FUNNEL.get()).build(null));

    public static final RegistryObject<MenuType<MachineFunnelMenu>> MACHINE_FUNNEL_MENU = MENUS.register("machine_funnel",
            () -> new MenuType<>(MachineFunnelMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private ConverterRegistration() { }

    private static BlockBehaviour.Properties machine(float destroyTime, float resistance) {
        return BlockBehaviour.Properties.of().strength(destroyTime, resistance)
                .sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(ConverterRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(MACHINE_CONVERTER_HE_RF_ITEM);
            event.accept(MACHINE_CONVERTER_RF_HE_ITEM);
            event.accept(MACHINE_DRAIN_ITEM);
            event.accept(MACHINE_FUNNEL_ITEM);
        }
    }

    /** The four machines, in registration order; oil_spill is a support block, not a machine. */
    public static List<RegistryObject<Block>> machines() {
        return List.of(MACHINE_CONVERTER_HE_RF, MACHINE_CONVERTER_RF_HE, MACHINE_DRAIN, MACHINE_FUNNEL);
    }

    public static ResourceLocation id(String path) { return new ResourceLocation(HbmPort.MOD_ID, path); }
}
