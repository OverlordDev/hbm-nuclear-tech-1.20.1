package com.hbm.port.block.conveyor;

import com.hbm.port.HbmPort;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the conveyor slice: the six {@code ModBlocks} conveyor ids and the
 * {@code entity_c_item} / {@code entity_c_package} moving entities.
 *
 * <p>Original values: all six blocks are {@code Material.iron} with
 * {@code setHardness(2.0F).setResistance(2.0F)}, the {@code conveyor}/{@code conveyor_express}/
 * {@code conveyor_double}/{@code conveyor_triple} textures of the same name and the
 * {@code conveyor} texture for both the chute and the lift; no harvest level, no explicit step
 * sound. The entity id is {@code entity_c_item} ({@code EntityMappings.addEntity(...,
 * 1000)}).</p>
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: this class self-registers from
 * {@link FMLConstructModEvent} through {@code @Mod.EventBusSubscriber} and also exposes the
 * required {@link #register(IEventBus)} entry point; the guard makes a second call harmless.</p>
 */
public final class ConveyorRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);

    public static final RegistryObject<Block> CONVEYOR = belt("conveyor", ConveyorKind.REGULAR);
    public static final RegistryObject<Block> CONVEYOR_EXPRESS = belt("conveyor_express", ConveyorKind.EXPRESS);
    public static final RegistryObject<Block> CONVEYOR_DOUBLE = belt("conveyor_double", ConveyorKind.DOUBLE);
    public static final RegistryObject<Block> CONVEYOR_TRIPLE = belt("conveyor_triple", ConveyorKind.TRIPLE);

    /** {@code ModBlocks.conveyor_chute}: iron, 2 / 2, {@code conveyor} texture, full cube collision. */
    public static final RegistryObject<Block> CONVEYOR_CHUTE = BLOCKS.register("conveyor_chute",
            () -> new ConveyorChuteBlock(BlockBehaviour.Properties.of()
                    .strength(2.0F, 2.0F).sound(SoundType.STONE).noOcclusion()));
    /** {@code ModBlocks.conveyor_lift}: iron, 2 / 2, {@code conveyor} texture, neighbour-dependent box. */
    public static final RegistryObject<Block> CONVEYOR_LIFT = BLOCKS.register("conveyor_lift",
            () -> new ConveyorLiftBlock(BlockBehaviour.Properties.of()
                    .strength(2.0F, 2.0F).sound(SoundType.STONE).noOcclusion().dynamicShape()));

    public static final RegistryObject<Item> CONVEYOR_ITEM = infoItem("conveyor", CONVEYOR);
    public static final RegistryObject<Item> CONVEYOR_EXPRESS_ITEM = infoItem("conveyor_express", CONVEYOR_EXPRESS);
    public static final RegistryObject<Item> CONVEYOR_DOUBLE_ITEM = infoItem("conveyor_double", CONVEYOR_DOUBLE);
    public static final RegistryObject<Item> CONVEYOR_TRIPLE_ITEM = infoItem("conveyor_triple", CONVEYOR_TRIPLE);
    public static final RegistryObject<Item> CONVEYOR_CHUTE_ITEM = infoItem("conveyor_chute", CONVEYOR_CHUTE);
    public static final RegistryObject<Item> CONVEYOR_LIFT_ITEM = infoItem("conveyor_lift", CONVEYOR_LIFT);

    /** {@code entity_c_item}; 0.375 cube, the original tracking range of 1000 blocks rounded to 64 chunks. */
    public static final RegistryObject<EntityType<EntityMovingItem>> MOVING_ITEM =
            ENTITIES.register("entity_c_item", () -> EntityType.Builder.<EntityMovingItem>of(
                    EntityMovingItem::new, MobCategory.MISC)
                    .sized(0.375F, 0.375F).clientTrackingRange(64).updateInterval(1)
                    .build("entity_c_item"));

    /** {@code entity_c_package}; 0.5 cube, the original tracking range of 1000 blocks rounded to 64 chunks. */
    public static final RegistryObject<EntityType<EntityMovingPackage>> MOVING_PACKAGE =
            ENTITIES.register("entity_c_package", () -> EntityType.Builder.<EntityMovingPackage>of(
                    EntityMovingPackage::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(64).updateInterval(1)
                    .build("entity_c_package"));

    /**
     * Slice-local test block for the {@link IEnterableBlock} hand-off. It accepts items from its
     * {@code FACING} side and inserts them into the container behind it with the original
     * {@code CraneInserter.addToInventory} algorithm, so the insertion path can be tested before
     * the crane slice exists. No item, no loot table, never part of the creative tabs.
     */
    public static final RegistryObject<Block> TEST_ENTERABLE = BLOCKS.register("conveyor_test_enterable",
            () -> new ConveyorTestEnterableBlock(BlockBehaviour.Properties.of()
                    .strength(1.0F).noLootTable()));

    private static boolean registered;

    private ConveyorRegistration() { }


    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener(ConveyorRegistration::addCreativeItems);
    }

    private static RegistryObject<Block> belt(String id, ConveyorKind kind) {
        return BLOCKS.register(id, () -> new ConveyorBeltBlock(BlockBehaviour.Properties.of()
                .strength(2.0F, 2.0F).sound(SoundType.STONE).noOcclusion(), kind));
    }

    private static RegistryObject<Item> infoItem(String id, RegistryObject<Block> block) {
        return ITEMS.register(id, () -> new ConveyorInfoItem(block.get(),
                new Item.Properties(), "block.hbm." + id + ".desc"));
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.FUNCTIONAL_BLOCKS) return;
        event.accept(CONVEYOR_ITEM);
        event.accept(CONVEYOR_EXPRESS_ITEM);
        event.accept(CONVEYOR_DOUBLE_ITEM);
        event.accept(CONVEYOR_TRIPLE_ITEM);
        event.accept(CONVEYOR_CHUTE_ITEM);
        event.accept(CONVEYOR_LIFT_ITEM);
    }
}
