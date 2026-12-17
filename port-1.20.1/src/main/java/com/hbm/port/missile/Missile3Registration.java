package com.hbm.port.missile;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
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
 * Registration of the tier 3 missile stage: the four large conventional missiles, their warhead and
 * thruster components, the three target designators, the silo launch code and key, the damaged
 * doomsday item, the 9 x 9 large launch pad and the 3 x 3 rusted "old" launch pad with their
 * footprint cells, block entities and the rusted pad menu.
 *
 * <p>Called from {@link MissileRegistration#register(IEventBus)}, which the mod class already
 * invokes, so {@code HbmPort} stays untouched. The guard makes a second call harmless.</p>
 *
 * <p>Ids are the original {@code ModItems}/{@code ModBlocks} names, textures are the original
 * 16 x 16 PNGs copied from the 1.7.10 resources, and stack sizes are the original
 * {@code setMaxStackSize(1)} (components keep the default 64).</p>
 */
public final class Missile3Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModItems.missile_burst ... missile_drill}: the four tier 3 rows of {@link Missile3Type}. */
    public static final Map<Missile3Type, RegistryObject<Item>> MISSILE3_ITEMS = new EnumMap<>(Missile3Type.class);
    private static final List<RegistryObject<Item>> CREATIVE_MISSILES = new ArrayList<>();

    static {
        for (Missile3Type type : Missile3Type.values()) {
            RegistryObject<Item> item = ITEMS.register(type.id(), () -> new MissileItem(type));
            MISSILE3_ITEMS.put(type, item);
            CREATIVE_MISSILES.add(item);
        }
    }

    /** {@code ModItems.warhead_*_large}: the original rare debris drops of the tier 3 warheads. */
    public static final RegistryObject<Item> WARHEAD_GENERIC_LARGE = ITEMS.register("warhead_generic_large", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> WARHEAD_INCENDIARY_LARGE = ITEMS.register("warhead_incendiary_large", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> WARHEAD_CLUSTER_LARGE = ITEMS.register("warhead_cluster_large", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> WARHEAD_BUSTER_LARGE = ITEMS.register("warhead_buster_large", () -> new Item(new Item.Properties()));
    /** {@code ModItems.thruster_large}: the third common debris stack of every tier 3 missile. */
    public static final RegistryObject<Item> THRUSTER_LARGE = ITEMS.register("thruster_large", () -> new Item(new Item.Properties()));
    /** {@code ModItems.launch_code} / {@code launch_key}: the rusted pad's two components. */
    public static final RegistryObject<Item> LAUNCH_CODE = ITEMS.register("launch_code", () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> LAUNCH_KEY = ITEMS.register("launch_key", () -> new Item(new Item.Properties().stacksTo(1)));
    /** {@code ModItems.missile_doomsday_rusted}: inert, crate-locked documentation item. */
    public static final RegistryObject<Item> MISSILE_DOOMSDAY_RUSTED = ITEMS.register("missile_doomsday_rusted",
            () -> new MissileItem(MissileItem.MissileTier.TIER4));

    /** {@code ModItems.designator}: Short Range Target Designator, click a block to set the target. */
    public static final RegistryObject<Item> DESIGNATOR = ITEMS.register("designator",
            () -> new DesignatorItem(new Item.Properties().stacksTo(1), 0));
    /** {@code ModItems.designator_range}: Long Range Target Designator, 300 block ray trace. */
    public static final RegistryObject<Item> DESIGNATOR_RANGE = ITEMS.register("designator_range",
            () -> new DesignatorItem(new Item.Properties().stacksTo(1), DesignatorItem.RANGE));
    /** {@code ModItems.designator_manual}: Manual Target Designator with the coordinate screen. */
    public static final RegistryObject<Item> DESIGNATOR_MANUAL = ITEMS.register("designator_manual",
            () -> new DesignatorManualItem(new Item.Properties().stacksTo(1)));

    /** {@code ModBlocks.launch_pad_large}: iron, hardness 5, resistance 10, {@code block_steel}. */
    public static final RegistryObject<Block> LAUNCH_PAD_LARGE = BLOCKS.register("launch_pad_large",
            () -> new LaunchPadLargeBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)));
    public static final RegistryObject<Block> LAUNCH_PAD_LARGE_PART = BLOCKS.register("launch_pad_large_part",
            () -> new PadPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .noOcclusion().noLootTable(), true));
    public static final RegistryObject<Item> LAUNCH_PAD_LARGE_ITEM = ITEMS.register("launch_pad_large",
            () -> new com.hbm.port.client.tesr.Render3BlockItem(LAUNCH_PAD_LARGE.get(), new Item.Properties()));

    /** {@code ModBlocks.launch_pad_rusted}: iron, hardness 5, resistance 10, {@code block_rust}. */
    public static final RegistryObject<Block> LAUNCH_PAD_RUSTED = BLOCKS.register("launch_pad_rusted",
            () -> new LaunchPadRustedBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)));
    public static final RegistryObject<Block> LAUNCH_PAD_RUSTED_PART = BLOCKS.register("launch_pad_rusted_part",
            () -> new PadPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL)
                    .noOcclusion().noLootTable(), false));
    public static final RegistryObject<Item> LAUNCH_PAD_RUSTED_ITEM = ITEMS.register("launch_pad_rusted",
            () -> new BlockItem(LAUNCH_PAD_RUSTED.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<LaunchPadLargeEntity>> LAUNCH_PAD_LARGE_ENTITY = BLOCK_ENTITIES.register("launch_pad_large",
            () -> BlockEntityType.Builder.of(LaunchPadLargeEntity::new, LAUNCH_PAD_LARGE.get()).build(null));
    public static final RegistryObject<BlockEntityType<LaunchPadRustedEntity>> LAUNCH_PAD_RUSTED_ENTITY = BLOCK_ENTITIES.register("launch_pad_rusted",
            () -> BlockEntityType.Builder.of(LaunchPadRustedEntity::new, LAUNCH_PAD_RUSTED.get()).build(null));
    public static final RegistryObject<BlockEntityType<PadPartEntity>> PAD_PART_ENTITY = BLOCK_ENTITIES.register("pad_part",
            () -> BlockEntityType.Builder.of(PadPartEntity::new, LAUNCH_PAD_LARGE_PART.get()).build(null));

    /** The large pad reuses {@code LaunchPadMenu}/{@code LaunchPadScreen}; only the rusted pad needs its own. */
    public static final RegistryObject<MenuType<LaunchPadRustedMenu>> LAUNCH_PAD_RUSTED_MENU = MENUS.register("launch_pad_rusted",
            () -> new MenuType<>(LaunchPadRustedMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private Missile3Registration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(Missile3Registration::addCreativeItems);
    }

    public static Item item(Missile3Type type) { return MISSILE3_ITEMS.get(type).get(); }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            CREATIVE_MISSILES.forEach(event::accept);
            event.accept(DESIGNATOR);
            event.accept(DESIGNATOR_RANGE);
            event.accept(DESIGNATOR_MANUAL);
            event.accept(MISSILE_DOOMSDAY_RUSTED);
        }
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(LAUNCH_PAD_LARGE_ITEM);
            event.accept(LAUNCH_PAD_RUSTED_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(WARHEAD_GENERIC_LARGE);
            event.accept(WARHEAD_INCENDIARY_LARGE);
            event.accept(WARHEAD_CLUSTER_LARGE);
            event.accept(WARHEAD_BUSTER_LARGE);
            event.accept(THRUSTER_LARGE);
            event.accept(LAUNCH_CODE);
            event.accept(LAUNCH_KEY);
        }
    }
}
