package com.hbm.port.machine.orbusprecass;

import com.hbm.port.client.tesr.Render2BlockItem;
import com.hbm.port.HbmPort;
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
 * Registration of the heavy magnetic storage (Orbus) and the precision assembly machine.
 *
 * <p>Every id, hardness and resistance is the original {@code ModBlocks} value:
 * {@code machine_orbus} uses {@code Material.iron}, hardness 5, resistance 10; {@code machine_precass}
 * uses {@code Material.iron}, hardness 5, resistance 30. Both use the {@code block_steel} texture.
 * {@code broken_item} is the {@code BrokenItem} the precision assembler's chance outputs and its
 * recycling recipes need.</p>
 *
 * <p>The two shell blocks are invisible, have no loot table and no item, exactly like the original
 * dummy cells. {@code register(IEventBus)} is idempotent so both
 * {@link OrbusPrecassAutoRegistration} and a future direct call from {@code HbmPort} can use it.</p>
 */
public final class OrbusPrecassRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    public static final RegistryObject<Block> MACHINE_ORBUS = BLOCKS.register("machine_orbus",
            () -> new OrbusBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .noOcclusion().requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> ORBUS_PART = BLOCKS.register("machine_orbus_part",
            () -> new OrbusPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .noOcclusion().noLootTable().requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> MACHINE_ORBUS_ITEM = ITEMS.register("machine_orbus",
            () -> new Render2BlockItem(MACHINE_ORBUS.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<OrbusEntity>> ORBUS_ENTITY = BLOCK_ENTITIES.register("machine_orbus",
            () -> BlockEntityType.Builder.of(OrbusEntity::new, MACHINE_ORBUS.get()).build(null));
    public static final RegistryObject<BlockEntityType<OrbusPartEntity>> ORBUS_PART_ENTITY = BLOCK_ENTITIES.register("machine_orbus_part",
            () -> BlockEntityType.Builder.of(OrbusPartEntity::new, ORBUS_PART.get()).build(null));
    public static final RegistryObject<MenuType<OrbusMenu>> ORBUS_MENU = MENUS.register("orbus",
            () -> new MenuType<>(OrbusMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final RegistryObject<Block> MACHINE_PRECASS = BLOCKS.register("machine_precass",
            () -> new PrecAssBlock(BlockBehaviour.Properties.of().strength(5.0F, 30.0F).sound(SoundType.METAL)
                    .noOcclusion().requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> PRECASS_PART = BLOCKS.register("machine_precass_part",
            () -> new PrecAssPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 30.0F).sound(SoundType.METAL)
                    .noOcclusion().noLootTable().requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> MACHINE_PRECASS_ITEM = ITEMS.register("machine_precass",
            () -> new Render2BlockItem(MACHINE_PRECASS.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<PrecAssEntity>> PRECASS_ENTITY = BLOCK_ENTITIES.register("machine_precass",
            () -> BlockEntityType.Builder.of(PrecAssEntity::new, MACHINE_PRECASS.get()).build(null));
    public static final RegistryObject<BlockEntityType<PrecAssPartEntity>> PRECASS_PART_ENTITY = BLOCK_ENTITIES.register("machine_precass_part",
            () -> BlockEntityType.Builder.of(PrecAssPartEntity::new, PRECASS_PART.get()).build(null));
    public static final RegistryObject<MenuType<PrecAssMenu>> PRECASS_MENU = MENUS.register("machine_precass",
            () -> new MenuType<>(PrecAssMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static final RegistryObject<Item> BROKEN_ITEM = ITEMS.register("broken_item",
            () -> new BrokenItem(new Item.Properties()));

    private static boolean registered;

    private OrbusPrecassRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(OrbusPrecassRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(MACHINE_ORBUS_ITEM);
            event.accept(MACHINE_PRECASS_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) event.accept(BROKEN_ITEM);
    }
}
