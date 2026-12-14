package com.hbm.port.machine.excavator;

import com.hbm.port.HbmPort;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.gui.screens.MenuScreens;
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
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the excavator slice: the original {@code machine_excavator} core, its invisible
 * shells, the {@code barricade} walling block, the ten drill-bit subtypes, the block entities and
 * the menu.
 *
 * <p>Original block values from {@code ModBlocks}: {@code machine_excavator} is hardness 5 /
 * resistance 100 with the {@code block_steel} texture and {@code Material.iron}, {@code barricade}
 * is {@code BlockNoDrop(Material.sand)} with hardness 1 / resistance 2.5 and drops nothing, and the
 * drill bits are {@code ModItems.drillbit} with max stack 1. All ten drill types are registered even
 * where the original assembly recipe could not be ported, so the machine stays usable in creative
 * exactly as documented in {@code merge/excavator/NOTES.md}.</p>
 */
public final class ExcavatorRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_excavator}: hardness 5, resistance 100, {@code block_steel}. */
    public static final RegistryObject<Block> MACHINE_EXCAVATOR = BLOCKS.register("machine_excavator",
            () -> new ExcavatorBlock(BlockBehaviour.Properties.of().strength(5.0F, 100.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops()));
    /** The 261 original dummy cells; invisible, no loot, same hardness as the core. */
    public static final RegistryObject<Block> MACHINE_EXCAVATOR_PART = BLOCKS.register("machine_excavator_part",
            () -> new ExcavatorPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 100.0F)
                    .sound(SoundType.METAL).noOcclusion().noLootTable().requiresCorrectToolForDrops()));
    /** {@code ModBlocks.barricade}: BlockNoDrop(Material.sand), hardness 1, resistance 2.5. */
    public static final RegistryObject<Block> BARRICADE = BLOCKS.register("barricade",
            () -> new BarricadeBlock(BlockBehaviour.Properties.of().strength(1.0F, 2.5F)
                    .sound(SoundType.SAND).noLootTable()));

    public static final RegistryObject<Item> MACHINE_EXCAVATOR_ITEM = ITEMS.register("machine_excavator",
            () -> new BlockItem(MACHINE_EXCAVATOR.get(), new Item.Properties()));
    /** Creative tab {@code null} in the original: only the excavator places it. */
    public static final RegistryObject<Item> BARRICADE_ITEM = ITEMS.register("barricade",
            () -> new BlockItem(BARRICADE.get(), new Item.Properties()));

    /** One item per original {@code EnumDrillType} damage value, ids matching the textures. */
    public static final Map<DrillType, RegistryObject<Item>> DRILLBITS = new LinkedHashMap<>();
    static {
        for (DrillType type : DrillType.values()) {
            DRILLBITS.put(type, ITEMS.register("drillbit_" + type.id,
                    () -> new ItemDrillbit(new Item.Properties(), type)));
        }
    }

    public static final RegistryObject<BlockEntityType<ExcavatorEntity>> MACHINE_EXCAVATOR_ENTITY =
            BLOCK_ENTITIES.register("machine_excavator",
                    () -> BlockEntityType.Builder.of(ExcavatorEntity::new, MACHINE_EXCAVATOR.get()).build(null));
    public static final RegistryObject<BlockEntityType<ExcavatorPartEntity>> MACHINE_EXCAVATOR_PORT_ENTITY =
            BLOCK_ENTITIES.register("machine_excavator_port",
                    () -> BlockEntityType.Builder.of(ExcavatorPartEntity::new, MACHINE_EXCAVATOR_PART.get()).build(null));

    public static final RegistryObject<MenuType<ExcavatorMenu>> MACHINE_EXCAVATOR_MENU = MENUS.register("machine_excavator",
            () -> new MenuType<>(ExcavatorMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private ExcavatorRegistration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(ExcavatorRegistration::addCreativeItems);
        modBus.addListener(ExcavatorRegistration::clientSetup);
    }

    /** The registered drill bit of the given original type, or {@code null} before registration. */
    public static Item drillbit(DrillType type) {
        RegistryObject<Item> item = DRILLBITS.get(type);
        return item == null ? null : item.get();
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(MACHINE_EXCAVATOR_ITEM);
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) DRILLBITS.values().forEach(event::accept);
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(MACHINE_EXCAVATOR_MENU.get(), ExcavatorScreen::new));
    }

    /**
     * This worktree's {@code HbmPort} is merge-owned and does not call the slice yet, so the class
     * registers itself from {@code FMLConstructModEvent}, which fires during mod construction and
     * before the registry events. The {@code registered} guard makes a later explicit
     * {@code HbmPort} call a no-op.
     */
    @Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    static final class AutoRegistration {
        private AutoRegistration() { }

        @SubscribeEvent public static void onConstruct(FMLConstructModEvent event) {
            register(FMLJavaModLoadingContext.get().getModEventBus());
        }
    }
}
