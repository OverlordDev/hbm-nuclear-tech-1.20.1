package com.hbm.port.machine.rbmk;

import com.hbm.port.client.tesr.Render2BlockItem;
import com.hbm.port.HbmPort;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the ten stage 2a control/monitoring panels. All blocks keep the original
 * {@code ModBlocks} ids, iron material, hardness 3 and resistance 30. The console and crane
 * console were multiblocks in 1.7.10; they are single blocks here so no dummyable shell is
 * registered. Called from {@link RbmkRegistration#register(IEventBus)}; the guard keeps a second
 * call harmless.
 */
public final class RbmkPanelRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    public static final RegistryObject<Block> RBMK_CONSOLE = block(RbmkPanelKind.CONSOLE);
    public static final RegistryObject<Block> RBMK_CRANE_CONSOLE = block(RbmkPanelKind.CRANE);
    public static final RegistryObject<Block> RBMK_DISPLAY = block(RbmkPanelKind.DISPLAY);
    public static final RegistryObject<Block> RBMK_GRAPH = block(RbmkPanelKind.GRAPH);
    public static final RegistryObject<Block> RBMK_GAUGE = block(RbmkPanelKind.GAUGE);
    public static final RegistryObject<Block> RBMK_INDICATOR = block(RbmkPanelKind.INDICATOR);
    public static final RegistryObject<Block> RBMK_NUMITRON = block(RbmkPanelKind.NUMITRON);
    public static final RegistryObject<Block> RBMK_LEVER = block(RbmkPanelKind.LEVER);
    public static final RegistryObject<Block> RBMK_KEYPAD = block(RbmkPanelKind.KEYPAD);
    public static final RegistryObject<Block> RBMK_TERMINAL = block(RbmkPanelKind.TERMINAL);

    public static final RegistryObject<Item> RBMK_CONSOLE_ITEM = item(RbmkPanelKind.CONSOLE, RBMK_CONSOLE);
    public static final RegistryObject<Item> RBMK_CRANE_CONSOLE_ITEM = item(RbmkPanelKind.CRANE, RBMK_CRANE_CONSOLE);
    public static final RegistryObject<Item> RBMK_DISPLAY_ITEM = item(RbmkPanelKind.DISPLAY, RBMK_DISPLAY);
    public static final RegistryObject<Item> RBMK_GRAPH_ITEM = item(RbmkPanelKind.GRAPH, RBMK_GRAPH);
    public static final RegistryObject<Item> RBMK_GAUGE_ITEM = item(RbmkPanelKind.GAUGE, RBMK_GAUGE);
    public static final RegistryObject<Item> RBMK_INDICATOR_ITEM = item(RbmkPanelKind.INDICATOR, RBMK_INDICATOR);
    public static final RegistryObject<Item> RBMK_NUMITRON_ITEM = item(RbmkPanelKind.NUMITRON, RBMK_NUMITRON);
    public static final RegistryObject<Item> RBMK_LEVER_ITEM = item(RbmkPanelKind.LEVER, RBMK_LEVER);
    public static final RegistryObject<Item> RBMK_KEYPAD_ITEM = item(RbmkPanelKind.KEYPAD, RBMK_KEYPAD);
    public static final RegistryObject<Item> RBMK_TERMINAL_ITEM = item(RbmkPanelKind.TERMINAL, RBMK_TERMINAL);

    public static final RegistryObject<BlockEntityType<RbmkConsoleEntity>> RBMK_CONSOLE_ENTITY = BLOCK_ENTITIES.register(
            "rbmk_console", () -> BlockEntityType.Builder.of(RbmkConsoleEntity::new, RBMK_CONSOLE.get()).build(null));
    public static final RegistryObject<BlockEntityType<RbmkCraneConsoleEntity>> RBMK_CRANE_CONSOLE_ENTITY = BLOCK_ENTITIES.register(
            "rbmk_crane_console", () -> BlockEntityType.Builder.of(RbmkCraneConsoleEntity::new, RBMK_CRANE_CONSOLE.get()).build(null));
    public static final RegistryObject<BlockEntityType<RbmkDisplayEntity>> RBMK_DISPLAY_ENTITY = BLOCK_ENTITIES.register(
            "rbmk_display", () -> BlockEntityType.Builder.of(RbmkDisplayEntity::new, RBMK_DISPLAY.get()).build(null));
    public static final RegistryObject<BlockEntityType<RbmkGraphEntity>> RBMK_GRAPH_ENTITY = BLOCK_ENTITIES.register(
            "rbmk_graph", () -> BlockEntityType.Builder.of(RbmkGraphEntity::new, RBMK_GRAPH.get()).build(null));
    public static final RegistryObject<BlockEntityType<RbmkGaugeEntity>> RBMK_GAUGE_ENTITY = BLOCK_ENTITIES.register(
            "rbmk_gauge", () -> BlockEntityType.Builder.of(RbmkGaugeEntity::new, RBMK_GAUGE.get()).build(null));
    public static final RegistryObject<BlockEntityType<RbmkIndicatorEntity>> RBMK_INDICATOR_ENTITY = BLOCK_ENTITIES.register(
            "rbmk_indicator", () -> BlockEntityType.Builder.of(RbmkIndicatorEntity::new, RBMK_INDICATOR.get()).build(null));
    public static final RegistryObject<BlockEntityType<RbmkNumitronEntity>> RBMK_NUMITRON_ENTITY = BLOCK_ENTITIES.register(
            "rbmk_numitron", () -> BlockEntityType.Builder.of(RbmkNumitronEntity::new, RBMK_NUMITRON.get()).build(null));
    public static final RegistryObject<BlockEntityType<RbmkLeverEntity>> RBMK_LEVER_ENTITY = BLOCK_ENTITIES.register(
            "rbmk_lever", () -> BlockEntityType.Builder.of(RbmkLeverEntity::new, RBMK_LEVER.get()).build(null));
    public static final RegistryObject<BlockEntityType<RbmkKeyPadEntity>> RBMK_KEYPAD_ENTITY = BLOCK_ENTITIES.register(
            "rbmk_key_pad", () -> BlockEntityType.Builder.of(RbmkKeyPadEntity::new, RBMK_KEYPAD.get()).build(null));
    public static final RegistryObject<BlockEntityType<RbmkTerminalEntity>> RBMK_TERMINAL_ENTITY = BLOCK_ENTITIES.register(
            "rbmk_terminal", () -> BlockEntityType.Builder.of(RbmkTerminalEntity::new, RBMK_TERMINAL.get()).build(null));

    public static final RegistryObject<MenuType<RbmkPanelMenu>> RBMK_PANEL_MENU = MENUS.register("rbmk_panel",
            () -> IForgeMenuType.create(RbmkPanelMenu::new));

    private static boolean registered;

    private RbmkPanelRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        RbmkPanelNetwork.register();
        modBus.addListener(RbmkPanelRegistration::addCreativeItems);
    }

    private static RegistryObject<Block> block(RbmkPanelKind kind) {
        return BLOCKS.register(kind.id, () -> new RbmkPanelBlock(BlockBehaviour.Properties.of()
                .strength(3F, 30F).sound(SoundType.METAL).requiresCorrectToolForDrops(), kind));
    }

    private static RegistryObject<Item> item(RbmkPanelKind kind, RegistryObject<Block> block) {
        return ITEMS.register(kind.id, () -> new Render2BlockItem(block.get(), new Item.Properties()));
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.FUNCTIONAL_BLOCKS) return;
        event.accept(RBMK_CONSOLE_ITEM);
        event.accept(RBMK_CRANE_CONSOLE_ITEM);
        event.accept(RBMK_DISPLAY_ITEM);
        event.accept(RBMK_GRAPH_ITEM);
        event.accept(RBMK_GAUGE_ITEM);
        event.accept(RBMK_INDICATOR_ITEM);
        event.accept(RBMK_NUMITRON_ITEM);
        event.accept(RBMK_LEVER_ITEM);
        event.accept(RBMK_KEYPAD_ITEM);
        event.accept(RBMK_TERMINAL_ITEM);
    }
}
