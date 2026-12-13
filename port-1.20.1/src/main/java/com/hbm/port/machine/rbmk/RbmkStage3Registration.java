package com.hbm.port.machine.rbmk;

import com.hbm.port.HbmPort;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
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
 * Registration of the stage 3 RBMK blocks: automatic control, the four ReaSim columns, the four
 * debris shells and the debris entity. Every id is the original {@code ModBlocks} name.
 *
 * <p>Hardness/resistance follow the originals: control and fuel columns are 3/30 iron blocks
 * (pickaxe), the debris shells are 50/600 with no harvest-level requirement because the 1.7.10
 * {@code Block(Material.iron)} had none. No recipes are registered: the original ingredients
 * (advanced circuit, CRT display, motor, steel shell, zirconium and resistant-alloy ingots) are
 * not all present in the port, so the whole stage is creative-only.</p>
 *
 * <p>Called from {@link RbmkRegistration#register(IEventBus)}; the guard keeps a second call
 * harmless.</p>
 */
public final class RbmkStage3Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.rbmk_control_auto}: automatic control, no power. */
    public static final RegistryObject<Block> RBMK_CONTROL_AUTO = BLOCKS.register("rbmk_control_auto",
            () -> new RbmkControlAutoBlock(column(), false));
    /** {@code ModBlocks.rbmk_control_reasim}: manual control, 5,000 HE per movement tick. */
    public static final RegistryObject<Block> RBMK_CONTROL_REASIM = BLOCKS.register("rbmk_control_reasim",
            () -> new RbmkReaSimControlBlock(column()));
    /** {@code ModBlocks.rbmk_control_reasim_auto}: automatic control, 5,000 HE per movement tick. */
    public static final RegistryObject<Block> RBMK_CONTROL_REASIM_AUTO = BLOCKS.register("rbmk_control_reasim_auto",
            () -> new RbmkControlAutoBlock(column(), true));
    /** {@code ModBlocks.rbmk_rod_reasim}: ReaSim fuel channel. */
    public static final RegistryObject<Block> RBMK_ROD_REASIM = BLOCKS.register("rbmk_rod_reasim",
            () -> new RbmkRodBlock(column(), false, true));
    /** {@code ModBlocks.rbmk_rod_reasim_mod}: moderated ReaSim fuel channel. */
    public static final RegistryObject<Block> RBMK_ROD_REASIM_MOD = BLOCKS.register("rbmk_rod_reasim_mod",
            () -> new RbmkRodBlock(column(), true, true));

    /** {@code ModBlocks.pribris}: RBMK debris. */
    public static final RegistryObject<Block> PRIBRIS = BLOCKS.register("pribris",
            () -> new RbmkDebrisBlock(debris()));
    /** {@code ModBlocks.pribris_burning}: flaming debris. */
    public static final RegistryObject<Block> PRIBRIS_BURNING = BLOCKS.register("pribris_burning",
            () -> new RbmkBurningDebrisBlock(debris()));
    /** {@code ModBlocks.pribris_radiating}: smoldering debris. */
    public static final RegistryObject<Block> PRIBRIS_RADIATING = BLOCKS.register("pribris_radiating",
            () -> new RbmkRadiatingDebrisBlock(debris()));
    /** {@code ModBlocks.pribris_digamma}: blackened debris. */
    public static final RegistryObject<Block> PRIBRIS_DIGAMMA = BLOCKS.register("pribris_digamma",
            () -> new RbmkDigammaDebrisBlock(debris()));

    public static final RegistryObject<Item> RBMK_CONTROL_AUTO_ITEM = item("rbmk_control_auto", RBMK_CONTROL_AUTO);
    public static final RegistryObject<Item> RBMK_CONTROL_REASIM_ITEM = item("rbmk_control_reasim", RBMK_CONTROL_REASIM);
    public static final RegistryObject<Item> RBMK_CONTROL_REASIM_AUTO_ITEM = item("rbmk_control_reasim_auto", RBMK_CONTROL_REASIM_AUTO);
    public static final RegistryObject<Item> RBMK_ROD_REASIM_ITEM = item("rbmk_rod_reasim", RBMK_ROD_REASIM);
    public static final RegistryObject<Item> RBMK_ROD_REASIM_MOD_ITEM = item("rbmk_rod_reasim_mod", RBMK_ROD_REASIM_MOD);
    public static final RegistryObject<Item> PRIBRIS_ITEM = item("pribris", PRIBRIS);
    public static final RegistryObject<Item> PRIBRIS_BURNING_ITEM = item("pribris_burning", PRIBRIS_BURNING);
    public static final RegistryObject<Item> PRIBRIS_RADIATING_ITEM = item("pribris_radiating", PRIBRIS_RADIATING);
    public static final RegistryObject<Item> PRIBRIS_DIGAMMA_ITEM = item("pribris_digamma", PRIBRIS_DIGAMMA);

    public static final RegistryObject<BlockEntityType<RbmkControlAutoEntity>> RBMK_CONTROL_AUTO_ENTITY =
            BLOCK_ENTITIES.register("rbmk_control_auto", () -> BlockEntityType.Builder.of(RbmkControlAutoEntity::new,
                    RBMK_CONTROL_AUTO.get(), RBMK_CONTROL_REASIM_AUTO.get()).build(null));
    public static final RegistryObject<BlockEntityType<RbmkControlManualEntity>> RBMK_CONTROL_REASIM_ENTITY =
            BLOCK_ENTITIES.register("rbmk_control_reasim", () -> BlockEntityType.Builder.of(
                    RbmkStage3Registration::createReaSimControl, RBMK_CONTROL_REASIM.get()).build(null));
    public static final RegistryObject<BlockEntityType<RbmkRodReaSimEntity>> RBMK_ROD_REASIM_ENTITY =
            BLOCK_ENTITIES.register("rbmk_rod_reasim", () -> BlockEntityType.Builder.of(RbmkRodReaSimEntity::new,
                    RBMK_ROD_REASIM.get(), RBMK_ROD_REASIM_MOD.get()).build(null));

    public static final RegistryObject<MenuType<RbmkControlMenu>> RBMK_CONTROL_MENU = MENUS.register("rbmk_control",
            () -> IForgeMenuType.create(RbmkControlMenu::new));

    public static final RegistryObject<EntityType<RbmkDebrisEntity>> RBMK_DEBRIS_ENTITY =
            ENTITIES.register("rbmk_debris", () -> EntityType.Builder.<RbmkDebrisEntity>of(
                    (type, level) -> new RbmkDebrisEntity(type, level), MobCategory.MISC)
                    .sized(1F, 1F).clientTrackingRange(10).updateInterval(3).build("rbmk_debris"));

    private static boolean registered;

    private RbmkStage3Registration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        ENTITIES.register(modBus);
        RbmkControlAutoNetwork.register();
        modBus.addListener(RbmkStage3Registration::addCreativeItems);
    }

    private static RegistryObject<Item> item(String name, RegistryObject<Block> block) {
        return ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    private static RbmkControlManualEntity createReaSimControl(net.minecraft.core.BlockPos pos,
            net.minecraft.world.level.block.state.BlockState state) {
        return new RbmkControlManualEntity(RBMK_CONTROL_REASIM_ENTITY.get(), pos, state);
    }

    private static BlockBehaviour.Properties column() {
        return BlockBehaviour.Properties.of().strength(3F, 30F).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties debris() {
        return BlockBehaviour.Properties.of().strength(50F, 600F).sound(SoundType.METAL).noOcclusion();
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.FUNCTIONAL_BLOCKS) return;
        event.accept(RBMK_CONTROL_AUTO_ITEM);
        event.accept(RBMK_CONTROL_REASIM_ITEM);
        event.accept(RBMK_CONTROL_REASIM_AUTO_ITEM);
        event.accept(RBMK_ROD_REASIM_ITEM);
        event.accept(RBMK_ROD_REASIM_MOD_ITEM);
        event.accept(PRIBRIS_ITEM);
        event.accept(PRIBRIS_BURNING_ITEM);
        event.accept(PRIBRIS_RADIATING_ITEM);
        event.accept(PRIBRIS_DIGAMMA_ITEM);
    }
}
