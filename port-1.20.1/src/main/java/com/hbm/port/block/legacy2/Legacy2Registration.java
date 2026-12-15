package com.hbm.port.block.legacy2;

import com.hbm.port.HbmPort;
import java.util.function.Consumer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the legacy2 slice: the old boiler, both legacy blast furnaces and the blast
 * furnace extension, the two thermo bombs and the blank RBMK/RoR panel.
 *
 * <p>All source values come from {@code ModBlocks}: every block has hardness 5 / resistance 10
 * except the thermo bombs (5 / 200) and the blank panel (3 / 30). No block calls
 * {@code setStepSound} in 1.7.10, so all use the default stone sound. Material.iron and
 * Material.rock both require a pickaxe. The original lit block ids
 * ({@code machine_difurnace_on}, {@code machine_difurnace_rtg_on}) are collapsed into the off
 * ids with a {@code lit} block state property, following the brick furnace precedent; only the
 * seven original off/base ids are registered. {@code HbmPort} is merge-owned and not edited:
 * {@link #onConstruct(FMLConstructModEvent)} self-registers the slice and {@link #register(IEventBus)}
 * stays the explicit merge entry point behind a guard.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Legacy2Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static boolean registered;

    private static BlockBehaviour.Properties props(float hardness, float resistance) {
        return BlockBehaviour.Properties.of().strength(hardness, resistance).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    /** {@code ModBlocks.machine_boiler_off}: MachineBoiler(false), iron, 5 / 10, no tile entity. */
    public static final RegistryObject<Block> MACHINE_BOILER_OFF = BLOCKS.register("machine_boiler_off",
            () -> new LegacyBoilerBlock(props(5.0F, 10.0F)));
    /** {@code ModBlocks.machine_difurnace_off} and {@code _on}: MachineDiFurnace, rock, 5 / 10, light 15 when lit. */
    public static final RegistryObject<Block> MACHINE_DIFURNACE_OFF = BLOCKS.register("machine_difurnace_off",
            () -> new LegacyDiFurnaceBlock(props(5.0F, 10.0F).lightLevel(state -> state.getValue(LegacyDiFurnaceBlock.LIT) ? 15 : 0)));
    /** {@code ModBlocks.machine_difurnace_extension}: MachineDiFurnaceExtension, rock, 5 / 10, non-opaque. */
    public static final RegistryObject<Block> MACHINE_DIFURNACE_EXTENSION = BLOCKS.register("machine_difurnace_extension",
            () -> new LegacyDiFurnaceExtensionBlock(props(5.0F, 10.0F).noOcclusion()));
    /** {@code ModBlocks.machine_difurnace_rtg_off} and {@code _on}: MachineDiFurnaceRTG, iron, 5 / 10, light 15 when lit. */
    public static final RegistryObject<Block> MACHINE_DIFURNACE_RTG_OFF = BLOCKS.register("machine_difurnace_rtg_off",
            () -> new LegacyDiFurnaceRtgBlock(props(5.0F, 10.0F).lightLevel(state -> state.getValue(LegacyDiFurnaceRtgBlock.LIT) ? 15 : 0)));
    /** {@code ModBlocks.therm_endo}: BombThermo, iron, 5 / 200. */
    public static final RegistryObject<Block> THERM_ENDO = BLOCKS.register("therm_endo",
            () -> new LegacyThermoBlock(props(5.0F, 200.0F), LegacyThermoBlock.Kind.ENDO));
    /** {@code ModBlocks.therm_exo}: BombThermo, iron, 5 / 200. */
    public static final RegistryObject<Block> THERM_EXO = BLOCKS.register("therm_exo",
            () -> new LegacyThermoBlock(props(5.0F, 200.0F), LegacyThermoBlock.Kind.EXO));
    /** {@code ModBlocks.rbmk_display_blank}: RBMKMiniPanelBase, iron, 3 / 30, non-opaque 0.75 panel. */
    public static final RegistryObject<Block> RBMK_DISPLAY_BLANK = BLOCKS.register("rbmk_display_blank",
            () -> new LegacyRbmkBlankPanelBlock(props(3.0F, 30.0F).noOcclusion()));

    public static final RegistryObject<Item> MACHINE_BOILER_OFF_ITEM = ITEMS.register("machine_boiler_off",
            () -> new BlockItem(MACHINE_BOILER_OFF.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_DIFURNACE_OFF_ITEM = ITEMS.register("machine_difurnace_off",
            () -> new BlockItem(MACHINE_DIFURNACE_OFF.get(), new Item.Properties()));
    public static final RegistryObject<Item> MACHINE_DIFURNACE_EXTENSION_ITEM = ITEMS.register("machine_difurnace_extension",
            () -> new BlockItem(MACHINE_DIFURNACE_EXTENSION.get(), new Item.Properties()) {
                @Override public void initializeClient(Consumer<IClientItemExtensions> consumer) {
                    consumer.accept(LegacyDiFurnaceExtensionRenderer.extensions());
                }
            });
    public static final RegistryObject<Item> MACHINE_DIFURNACE_RTG_OFF_ITEM = ITEMS.register("machine_difurnace_rtg_off",
            () -> new BlockItem(MACHINE_DIFURNACE_RTG_OFF.get(), new Item.Properties()));
    public static final RegistryObject<Item> THERM_ENDO_ITEM = ITEMS.register("therm_endo",
            () -> new BlockItem(THERM_ENDO.get(), new Item.Properties()));
    public static final RegistryObject<Item> THERM_EXO_ITEM = ITEMS.register("therm_exo",
            () -> new BlockItem(THERM_EXO.get(), new Item.Properties()));
    public static final RegistryObject<Item> RBMK_DISPLAY_BLANK_ITEM = ITEMS.register("rbmk_display_blank",
            () -> new BlockItem(RBMK_DISPLAY_BLANK.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<LegacyDiFurnaceEntity>> DIFURNACE_ENTITY = BLOCK_ENTITIES.register("legacy_difurnace",
            () -> BlockEntityType.Builder.of(LegacyDiFurnaceEntity::new, MACHINE_DIFURNACE_OFF.get()).build(null));
    public static final RegistryObject<BlockEntityType<LegacyDiFurnaceExtensionEntity>> DIFURNACE_EXTENSION_ENTITY = BLOCK_ENTITIES.register("legacy_difurnace_extension",
            () -> BlockEntityType.Builder.of(LegacyDiFurnaceExtensionEntity::new, MACHINE_DIFURNACE_EXTENSION.get()).build(null));
    public static final RegistryObject<BlockEntityType<LegacyDiFurnaceRtgEntity>> DIFURNACE_RTG_ENTITY = BLOCK_ENTITIES.register("legacy_difurnace_rtg",
            () -> BlockEntityType.Builder.of(LegacyDiFurnaceRtgEntity::new, MACHINE_DIFURNACE_RTG_OFF.get()).build(null));

    public static final RegistryObject<MenuType<LegacyDiFurnaceMenu>> DIFURNACE_MENU = MENUS.register("legacy_difurnace",
            () -> IForgeMenuType.create((id, inv, buf) -> new LegacyDiFurnaceMenu(id, inv)));
    public static final RegistryObject<MenuType<LegacyDiFurnaceRtgMenu>> DIFURNACE_RTG_MENU = MENUS.register("legacy_difurnace_rtg",
            () -> IForgeMenuType.create((id, inv, buf) -> new LegacyDiFurnaceRtgMenu(id, inv)));

    private Legacy2Registration() { }

    /** Self-registration for this isolated worktree; a later merge call is absorbed by the guard. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(Legacy2Registration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(THERM_ENDO_ITEM);
            event.accept(THERM_EXO_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(RBMK_DISPLAY_BLANK_ITEM);
        }
    }
}
