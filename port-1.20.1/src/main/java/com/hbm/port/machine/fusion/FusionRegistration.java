package com.hbm.port.machine.fusion;

import com.hbm.port.HbmPort;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the fusion slice: {@code fusion_component}, {@code fusion_torus},
 * {@code fusion_klystron}, {@code fusion_klystron_creative}, {@code fusion_hatch},
 * {@code struct_torus_core}, the hidden vessel part, the five block entities, the two menus and the
 * {@code pellet_charged} fusion output item.
 *
 * <p>Values from {@code ModBlocks}: every fusion block is {@code Material.iron} with hardness 5,
 * resistance 30 for the component, 60 for the torus and klystrons and 10 for the hatch and the
 * structure core; the core has {@code setLightLevel(1F)} and the hatch keeps the original
 * {@code creativeTab(null)} (item registered, not listed).</p>
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited, so the nested
 * {@link AutoWire} mod-bus subscriber calls {@link #register(IEventBus)} during mod construction,
 * before the registry events; a later explicit call from {@code HbmPort} is a no-op.</p>
 */
public final class FusionRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    public static final RegistryObject<Block> FUSION_COMPONENT = BLOCKS.register("fusion_component",
            () -> new FusionComponentBlock(metal(5F, 30F).noLootTable()));
    public static final RegistryObject<Block> FUSION_TORUS = BLOCKS.register("fusion_torus",
            () -> new FusionTorusBlock(metal(5F, 60F)));
    public static final RegistryObject<Block> FUSION_TORUS_PART = BLOCKS.register("fusion_torus_part",
            () -> new FusionTorusPartBlock(metal(5F, 60F).noOcclusion().noLootTable()));
    public static final RegistryObject<Block> FUSION_KLYSTRON = BLOCKS.register("fusion_klystron",
            () -> new FusionKlystronBlock(metal(5F, 60F), false));
    public static final RegistryObject<Block> FUSION_KLYSTRON_CREATIVE = BLOCKS.register("fusion_klystron_creative",
            () -> new FusionKlystronBlock(metal(5F, 60F), true));
    public static final RegistryObject<Block> FUSION_HATCH = BLOCKS.register("fusion_hatch",
            () -> new FusionHatchBlock(metal(5F, 10F)));
    public static final RegistryObject<Block> STRUCT_TORUS_CORE = BLOCKS.register("struct_torus_core",
            () -> new FusionStructCoreBlock(metal(5F, 10F).lightLevel(state -> 15)));

    public static final RegistryObject<Item> FUSION_COMPONENT_ITEM = ITEMS.register("fusion_component",
            () -> new FusionComponentItem(FUSION_COMPONENT.get(), new Item.Properties()));
    public static final RegistryObject<Item> FUSION_TORUS_ITEM = ITEMS.register("fusion_torus",
            () -> new net.minecraft.world.item.BlockItem(FUSION_TORUS.get(), new Item.Properties()));
    public static final RegistryObject<Item> FUSION_KLYSTRON_ITEM = ITEMS.register("fusion_klystron",
            () -> new net.minecraft.world.item.BlockItem(FUSION_KLYSTRON.get(), new Item.Properties()));
    public static final RegistryObject<Item> FUSION_KLYSTRON_CREATIVE_ITEM = ITEMS.register("fusion_klystron_creative",
            () -> new net.minecraft.world.item.BlockItem(FUSION_KLYSTRON_CREATIVE.get(), new Item.Properties()));
    public static final RegistryObject<Item> FUSION_HATCH_ITEM = ITEMS.register("fusion_hatch",
            () -> new net.minecraft.world.item.BlockItem(FUSION_HATCH.get(), new Item.Properties()));
    public static final RegistryObject<Item> STRUCT_TORUS_CORE_ITEM = ITEMS.register("struct_torus_core",
            () -> new net.minecraft.world.item.BlockItem(STRUCT_TORUS_CORE.get(), new Item.Properties()));
    /** {@code ModItems.pellet_charged}, the output of {@code fus.do} and {@code fus.th4}. */
    public static final RegistryObject<Item> PELLET_CHARGED = ITEMS.register("pellet_charged", () -> new Item(new Item.Properties()));

    public static final RegistryObject<BlockEntityType<FusionTorusEntity>> FUSION_TORUS_ENTITY =
            BLOCK_ENTITIES.register("fusion_torus", () -> BlockEntityType.Builder.of(FusionTorusEntity::new, FUSION_TORUS.get()).build(null));
    public static final RegistryObject<BlockEntityType<FusionTorusPortEntity>> FUSION_TORUS_PORT_ENTITY =
            BLOCK_ENTITIES.register("fusion_torus_port", () -> BlockEntityType.Builder.of(FusionTorusPortEntity::new, FUSION_TORUS_PART.get()).build(null));
    public static final RegistryObject<BlockEntityType<FusionKlystronEntity>> FUSION_KLYSTRON_ENTITY =
            BLOCK_ENTITIES.register("fusion_klystron", () -> BlockEntityType.Builder.of(FusionKlystronEntity::new, FUSION_KLYSTRON.get()).build(null));
    public static final RegistryObject<BlockEntityType<FusionKlystronCreativeEntity>> FUSION_KLYSTRON_CREATIVE_ENTITY =
            BLOCK_ENTITIES.register("fusion_klystron_creative", () -> BlockEntityType.Builder.of(FusionKlystronCreativeEntity::new, FUSION_KLYSTRON_CREATIVE.get()).build(null));
    public static final RegistryObject<BlockEntityType<FusionStructCoreEntity>> STRUCT_TORUS_CORE_ENTITY =
            BLOCK_ENTITIES.register("struct_torus_core", () -> BlockEntityType.Builder.of(FusionStructCoreEntity::new, STRUCT_TORUS_CORE.get()).build(null));

    public static final RegistryObject<MenuType<FusionTorusMenu>> FUSION_TORUS_MENU =
            MENUS.register("fusion_torus", () -> new MenuType<>(FusionTorusMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<FusionKlystronMenu>> FUSION_KLYSTRON_MENU =
            MENUS.register("fusion_klystron", () -> new MenuType<>(FusionKlystronMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private FusionRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        FusionControlNetwork.register();
        modBus.addListener(FusionRegistration::addCreativeItems);
    }

    private static BlockBehaviour.Properties metal(float hardness, float resistance) {
        return BlockBehaviour.Properties.of().strength(hardness, resistance).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    public static ItemStack pelletCharged() {
        return new ItemStack(PELLET_CHARGED.get());
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            for (int variant = 0; variant < 4; variant++) event.accept(FusionComponentItem.createStack(variant, 1));
            event.accept(FUSION_TORUS_ITEM);
            event.accept(FUSION_KLYSTRON_ITEM);
            event.accept(FUSION_KLYSTRON_CREATIVE_ITEM);
            event.accept(STRUCT_TORUS_CORE_ITEM);
        }
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(PELLET_CHARGED);
        }
    }

    /** Slice-local wiring so the module works before the merge step edits {@code HbmPort}. */
    @Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class AutoWire {
        static {
            FusionRegistration.register(FMLJavaModLoadingContext.get().getModEventBus());
        }

        private AutoWire() { }
    }
}
