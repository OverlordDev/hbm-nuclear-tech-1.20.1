package com.hbm.port.block.bomb.multi;

import com.hbm.port.HbmPort;
import java.util.List;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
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
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the multi purpose bomb slice: the {@code bomb_multi} block and its block item,
 * its block entity ({@code tileentity_bombmulti}, the original tile entity id 278), its menu
 * ({@code bomb_multi}) and the chlorine mist entity ({@code entity_chlorine_mist}).
 *
 * <p>Original block values from {@code ModBlocks}: {@code new BombMulti(Material.iron)
 * .setBlockName("bomb_multi").setCreativeTab(MainRegistry.nukeTab).setResistance(200.0F)
 * .setBlockTextureName("hbm:block_steel")} - note that {@code setHardness} was never called, so
 * the hardness is 0.0F while the declared resistance is 200.0F. {@code Material.iron} maps to
 * {@code SoundType.METAL}, pickaxe harvest and {@code noOcclusion()}. The original creative tab
 * {@code MainRegistry.nukeTab} does not exist in the port; the item goes to the vanilla Combat tab
 * like the other bomb slices.</p>
 *
 * <p>Recipes: none. The original {@code CraftingManager.addRecipeAuto} recipe needs
 * {@code wireFine}, {@code circuit} (BASIC), {@code shell} (steel/aluminium), {@code KEY_WHITE}
 * (paint) and {@code fins_quad_titanium}; the shell/paint/fins entries do not exist in this port,
 * so the bomb is creative-only. Original recipe for the future: {@code "AAD", "CHF", "AAD"} with
 * A = fine wire, D = white paint/key, C = basic circuit, H = steel shell, F = quad titanium fins.</p>
 *
 * <p>The component items of the two payload slots are vanilla gunpowder/TNT and the already
 * registered {@code pellet_cluster}, {@code powder_fire}, {@code powder_poison} and
 * {@code pellet_gas} of {@code MissingItems2Registration}; nothing new is registered for them.</p>
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: this class self-registers from
 * {@link FMLConstructModEvent} through {@code @Mod.EventBusSubscriber} and also exposes the
 * required {@link #register(IEventBus)} entry point; the {@code registered} guard makes a later
 * call from the merged {@code HbmPort} harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class BombMultiRegistration {
    public static final String BLOCK_ID = "bomb_multi";
    public static final String BLOCK_ENTITY_ID = "tileentity_bombmulti";
    public static final String MENU_ID = "bomb_multi";
    public static final String MIST_ID = "entity_chlorine_mist";

    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.bomb_multi}: hardness 0.0F, resistance 200.0F, {@code block_steel}. */
    public static final RegistryObject<Block> BOMB_MULTI = BLOCKS.register(BLOCK_ID,
            () -> new BombMultiBlock(BlockBehaviour.Properties.of()
                    .strength(0.0F, 200.0F).sound(SoundType.METAL)
                    .requiresCorrectToolForDrops().noOcclusion()));

    public static final RegistryObject<Item> BOMB_MULTI_ITEM = ITEMS.register(BLOCK_ID,
            () -> new BlockItem(BOMB_MULTI.get(), new Item.Properties()));

    /** {@code TileEntityBombMulti} under its original {@code TileMappings} id. */
    public static final RegistryObject<BlockEntityType<BombMultiEntity>> BOMB_MULTI_ENTITY =
            BLOCK_ENTITIES.register(BLOCK_ENTITY_ID, () -> BlockEntityType.Builder
                    .of(BombMultiEntity::new, BOMB_MULTI.get()).build(null));

    public static final RegistryObject<MenuType<BombMultiMenu>> BOMB_MULTI_MENU = MENUS.register(MENU_ID,
            () -> new MenuType<>(BombMultiMenu::new, FeatureFlags.DEFAULT_FLAGS));

    /** Chlorine branch of {@code EntityMist}; {@code hbm:entity_mist} already belongs to the glyphids. */
    public static final RegistryObject<EntityType<ChlorineMistEntity>> CHLORINE_MIST =
            ENTITY_TYPES.register(MIST_ID, () -> EntityType.Builder
                    .<ChlorineMistEntity>of(ChlorineMistEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(16).updateInterval(3)
                    .build(MIST_ID));

    private static boolean registered;

    private BombMultiRegistration() { }

    /** Self-registration for this isolated worktree; the merge call is covered by the guard. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        ENTITY_TYPES.register(modBus);
        modBus.addListener(BombMultiRegistration::addCreativeItems);
        modBus.addListener(BombMultiRegistration::clientSetup);
    }

    /** The single block item of the slice, in the original nuke-tab slot. */
    public static List<Item> creativeItems() {
        return List.of(BOMB_MULTI_ITEM.get());
    }

    static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.COMBAT) return;
        creativeItems().forEach(event::accept);
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(BombMultiClient::registerScreens);
    }
}
