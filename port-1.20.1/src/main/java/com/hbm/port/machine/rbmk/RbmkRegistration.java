package com.hbm.port.machine.rbmk;

import com.hbm.port.HbmPort;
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
 * Registration of the stage 1 RBMK core: eight column blocks and their block entities, plus
 * the fuel-rod items. The block ids are the original {@code ModBlocks} names; the column
 * blocks keep the original hardness 3 / resistance 30 iron material and are pickaxe blocks.
 *
 * <p>Stage 2a panels, stage 2b auxiliary columns and stage 3 (automatic control, ReaSim and
 * debris) are registered from here through their own slices; every slice keeps its own
 * deferred registers so a later merge can move the calls without touching this class.</p>
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited by this slice.
 * {@link RbmkRegistrationHook} receives the mod bus during mod construction and calls
 * {@link #register(IEventBus)}; the guard makes a later merge-time call harmless.</p>
 */
public final class RbmkRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);

    public static final RegistryObject<Block> RBMK_BLANK =
            BLOCKS.register("rbmk_blank", () -> new RbmkColumnBlock(metal(), RbmkBlankEntity::new));
    public static final RegistryObject<Block> RBMK_MODERATOR =
            BLOCKS.register("rbmk_moderator", () -> new RbmkColumnBlock(metal(), RbmkModeratorEntity::new));
    public static final RegistryObject<Block> RBMK_ABSORBER =
            BLOCKS.register("rbmk_absorber", () -> new RbmkColumnBlock(metal(), RbmkAbsorberEntity::new));
    public static final RegistryObject<Block> RBMK_REFLECTOR =
            BLOCKS.register("rbmk_reflector", () -> new RbmkColumnBlock(metal(), RbmkReflectorEntity::new));
    public static final RegistryObject<Block> RBMK_ROD =
            BLOCKS.register("rbmk_rod", () -> new RbmkRodBlock(metal(), false));
    public static final RegistryObject<Block> RBMK_ROD_MOD =
            BLOCKS.register("rbmk_rod_mod", () -> new RbmkRodBlock(metal(), true));
    public static final RegistryObject<Block> RBMK_CONTROL =
            BLOCKS.register("rbmk_control", () -> new RbmkControlBlock(metal(), false));
    public static final RegistryObject<Block> RBMK_CONTROL_MOD =
            BLOCKS.register("rbmk_control_mod", () -> new RbmkControlBlock(metal(), true));

    public static final RegistryObject<Item> RBMK_BLANK_ITEM = item("rbmk_blank", RBMK_BLANK);
    public static final RegistryObject<Item> RBMK_MODERATOR_ITEM = item("rbmk_moderator", RBMK_MODERATOR);
    public static final RegistryObject<Item> RBMK_ABSORBER_ITEM = item("rbmk_absorber", RBMK_ABSORBER);
    public static final RegistryObject<Item> RBMK_REFLECTOR_ITEM = item("rbmk_reflector", RBMK_REFLECTOR);
    public static final RegistryObject<Item> RBMK_ROD_ITEM = item("rbmk_rod", RBMK_ROD);
    public static final RegistryObject<Item> RBMK_ROD_MOD_ITEM = item("rbmk_rod_mod", RBMK_ROD_MOD);
    public static final RegistryObject<Item> RBMK_CONTROL_ITEM = item("rbmk_control", RBMK_CONTROL);
    public static final RegistryObject<Item> RBMK_CONTROL_MOD_ITEM = item("rbmk_control_mod", RBMK_CONTROL_MOD);

    public static final RegistryObject<BlockEntityType<RbmkBlankEntity>> RBMK_BLANK_ENTITY =
            BLOCK_ENTITIES.register("rbmk_blank", () -> BlockEntityType.Builder.of(RbmkBlankEntity::new, RBMK_BLANK.get()).build(null));
    public static final RegistryObject<BlockEntityType<RbmkModeratorEntity>> RBMK_MODERATOR_ENTITY =
            BLOCK_ENTITIES.register("rbmk_moderator", () -> BlockEntityType.Builder.of(RbmkModeratorEntity::new, RBMK_MODERATOR.get()).build(null));
    public static final RegistryObject<BlockEntityType<RbmkAbsorberEntity>> RBMK_ABSORBER_ENTITY =
            BLOCK_ENTITIES.register("rbmk_absorber", () -> BlockEntityType.Builder.of(RbmkAbsorberEntity::new, RBMK_ABSORBER.get()).build(null));
    public static final RegistryObject<BlockEntityType<RbmkReflectorEntity>> RBMK_REFLECTOR_ENTITY =
            BLOCK_ENTITIES.register("rbmk_reflector", () -> BlockEntityType.Builder.of(RbmkReflectorEntity::new, RBMK_REFLECTOR.get()).build(null));
    public static final RegistryObject<BlockEntityType<RbmkRodEntity>> RBMK_ROD_ENTITY =
            BLOCK_ENTITIES.register("rbmk_rod", () -> BlockEntityType.Builder.of(RbmkRodEntity::new, RBMK_ROD.get(), RBMK_ROD_MOD.get()).build(null));
    public static final RegistryObject<BlockEntityType<RbmkControlManualEntity>> RBMK_CONTROL_ENTITY =
            BLOCK_ENTITIES.register("rbmk_control", () -> BlockEntityType.Builder.of(RbmkControlManualEntity::new,
                    RBMK_CONTROL.get(), RBMK_CONTROL_MOD.get()).build(null));

    private static boolean registered;

    private RbmkRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        RbmkItems.register(modBus);
        RbmkPanelRegistration.register(modBus);
        RbmkAuxRegistration.register(modBus);
        RbmkStage3Registration.register(modBus);
        modBus.addListener(RbmkRegistration::addCreativeItems);
    }

    private static RegistryObject<Item> item(String name, RegistryObject<Block> block) {
        return ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    private static BlockBehaviour.Properties metal() {
        return BlockBehaviour.Properties.of().strength(3F, 30F).sound(SoundType.METAL).requiresCorrectToolForDrops();
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.FUNCTIONAL_BLOCKS) return;
        event.accept(RBMK_BLANK_ITEM);
        event.accept(RBMK_MODERATOR_ITEM);
        event.accept(RBMK_ABSORBER_ITEM);
        event.accept(RBMK_REFLECTOR_ITEM);
        event.accept(RBMK_ROD_ITEM);
        event.accept(RBMK_ROD_MOD_ITEM);
        event.accept(RBMK_CONTROL_ITEM);
        event.accept(RBMK_CONTROL_MOD_ITEM);
    }
}
