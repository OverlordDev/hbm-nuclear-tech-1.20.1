package com.hbm.port.machine.fusion;

import com.hbm.port.HbmPort;
import com.hbm.port.client.tesr.Render4BlockItem;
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
 * Registration of the fusion stage 2 machines: {@code fusion_breeder}, {@code fusion_collector},
 * {@code fusion_boiler}, {@code fusion_mhdt}, {@code fusion_coupler} and
 * {@code fusion_plasma_forge}, their six block entities and the two menus the original has.
 *
 * <p>Values from {@code ModBlocks}: every one of the six is {@code Material.iron} with hardness 5
 * and resistance 60, the original {@code machineTab} entry becomes a functional-blocks entry and
 * the block texture stays {@code block_steel}, which the original only shows because the visible
 * shape comes from a TESR. The port uses a static cube with that texture; the six models,
 * blockstates, item models and loot tables sit next to the stage 1 assets.</p>
 *
 * <p>The original multiblocks are collapsed into one functional block each, the same decision the
 * stage 1 klystron made: the block is the machine, the front face is the side the player faces, and
 * the plasma/klystron node keeps the original height ({@code y + 2}) one cell behind the block, or
 * one cell to each side for the two machines whose original nodes are lateral
 * ({@code fusion_coupler} and {@code fusion_plasma_forge}). See {@link FusionMachineBlock}.</p>
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited; {@link FusionRegistration}
 * forwards the mod bus here, so the merged constructor call stays a single line.</p>
 */
public final class FusionStage2Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    public static final RegistryObject<Block> FUSION_BREEDER = BLOCKS.register("fusion_breeder",
            () -> new FusionMachineBlock(FusionMachineBlock.Machine.BREEDER, metal()));
    public static final RegistryObject<Block> FUSION_COLLECTOR = BLOCKS.register("fusion_collector",
            () -> new FusionMachineBlock(FusionMachineBlock.Machine.COLLECTOR, metal()));
    public static final RegistryObject<Block> FUSION_BOILER = BLOCKS.register("fusion_boiler",
            () -> new FusionMachineBlock(FusionMachineBlock.Machine.BOILER, metal()));
    public static final RegistryObject<Block> FUSION_MHDT = BLOCKS.register("fusion_mhdt",
            () -> new FusionMachineBlock(FusionMachineBlock.Machine.MHDT, metal()));
    public static final RegistryObject<Block> FUSION_COUPLER = BLOCKS.register("fusion_coupler",
            () -> new FusionMachineBlock(FusionMachineBlock.Machine.COUPLER, metal()));
    public static final RegistryObject<Block> FUSION_PLASMA_FORGE = BLOCKS.register("fusion_plasma_forge",
            () -> new FusionMachineBlock(FusionMachineBlock.Machine.PLASMA_FORGE, metal()));

    public static final RegistryObject<Item> FUSION_BREEDER_ITEM = ITEMS.register("fusion_breeder",
            () -> new Render4BlockItem(FUSION_BREEDER.get(), new Item.Properties()));
    public static final RegistryObject<Item> FUSION_COLLECTOR_ITEM = ITEMS.register("fusion_collector",
            () -> new Render4BlockItem(FUSION_COLLECTOR.get(), new Item.Properties()));
    public static final RegistryObject<Item> FUSION_BOILER_ITEM = ITEMS.register("fusion_boiler",
            () -> new Render4BlockItem(FUSION_BOILER.get(), new Item.Properties()));
    public static final RegistryObject<Item> FUSION_MHDT_ITEM = ITEMS.register("fusion_mhdt",
            () -> new Render4BlockItem(FUSION_MHDT.get(), new Item.Properties()));
    public static final RegistryObject<Item> FUSION_COUPLER_ITEM = ITEMS.register("fusion_coupler",
            () -> new Render4BlockItem(FUSION_COUPLER.get(), new Item.Properties()));
    public static final RegistryObject<Item> FUSION_PLASMA_FORGE_ITEM = ITEMS.register("fusion_plasma_forge",
            () -> new com.hbm.port.client.tesr.Render3BlockItem(FUSION_PLASMA_FORGE.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<FusionBreederEntity>> FUSION_BREEDER_ENTITY =
            BLOCK_ENTITIES.register("fusion_breeder", () -> BlockEntityType.Builder.of(FusionBreederEntity::new, FUSION_BREEDER.get()).build(null));
    public static final RegistryObject<BlockEntityType<FusionCollectorEntity>> FUSION_COLLECTOR_ENTITY =
            BLOCK_ENTITIES.register("fusion_collector", () -> BlockEntityType.Builder.of(FusionCollectorEntity::new, FUSION_COLLECTOR.get()).build(null));
    public static final RegistryObject<BlockEntityType<FusionBoilerEntity>> FUSION_BOILER_ENTITY =
            BLOCK_ENTITIES.register("fusion_boiler", () -> BlockEntityType.Builder.of(FusionBoilerEntity::new, FUSION_BOILER.get()).build(null));
    public static final RegistryObject<BlockEntityType<FusionMhdtEntity>> FUSION_MHDT_ENTITY =
            BLOCK_ENTITIES.register("fusion_mhdt", () -> BlockEntityType.Builder.of(FusionMhdtEntity::new, FUSION_MHDT.get()).build(null));
    public static final RegistryObject<BlockEntityType<FusionCouplerEntity>> FUSION_COUPLER_ENTITY =
            BLOCK_ENTITIES.register("fusion_coupler", () -> BlockEntityType.Builder.of(FusionCouplerEntity::new, FUSION_COUPLER.get()).build(null));
    public static final RegistryObject<BlockEntityType<FusionPlasmaForgeEntity>> FUSION_PLASMA_FORGE_ENTITY =
            BLOCK_ENTITIES.register("fusion_plasma_forge", () -> BlockEntityType.Builder.of(FusionPlasmaForgeEntity::new, FUSION_PLASMA_FORGE.get()).build(null));

    public static final RegistryObject<MenuType<FusionBreederMenu>> FUSION_BREEDER_MENU =
            MENUS.register("fusion_breeder", () -> new MenuType<>(FusionBreederMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final RegistryObject<MenuType<FusionPlasmaForgeMenu>> FUSION_PLASMA_FORGE_MENU =
            MENUS.register("fusion_plasma_forge", () -> new MenuType<>(FusionPlasmaForgeMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private FusionStage2Registration() { }

    /** Registers the slice on the mod bus; called from {@link FusionRegistration#register}. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        FusionForgeControlNetwork.register();
        modBus.addListener(FusionStage2Registration::addCreativeItems);
    }

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().strength(5F, 60F).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.FUNCTIONAL_BLOCKS) return;
        event.accept(FUSION_BREEDER_ITEM);
        event.accept(FUSION_COLLECTOR_ITEM);
        event.accept(FUSION_BOILER_ITEM);
        event.accept(FUSION_MHDT_ITEM);
        event.accept(FUSION_COUPLER_ITEM);
        event.accept(FUSION_PLASMA_FORGE_ITEM);
    }
}
