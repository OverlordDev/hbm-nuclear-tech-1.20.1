package com.hbm.port.machine.icf;

import com.hbm.port.client.tesr.Render2BlockItem;
import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FT_Heatable;
import com.hbm.port.api.fluid.trait.FT_Heatable.HeatingType;
import java.util.List;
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
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the ICF slice: the six original blocks and their items, five block entities and
 * the reactor menu.
 *
 * <p>Ids and values from {@code ModBlocks}: all six are Material.iron with hardness 5;
 * {@code icf}, {@code icf_component}, {@code icf_controller} and {@code icf_laser_component} have
 * resistance 60, {@code struct_icf_core} and {@code icf_block} have resistance 10. The original
 * 1.7.10 blocks set no step sound, so the default stone sound is kept. {@code struct_icf_core}
 * emits light level 1. No block sets a harvest level, so none requires the correct tool; the
 * slice-local {@code hbm:icfsystem_mineable} tag only adds the pickaxe speed.</p>
 *
 * <p>{@code HbmPort} is owned by the merge step and is not edited: {@link IcfAutoRegistration}
 * calls {@link #register(IEventBus)} from {@code FMLConstructModEvent}, and the guard makes a later
 * explicit merge call harmless. The original {@code icfLaser} machine configuration
 * ({@code capacitorPower}, {@code turboPower}) is not ported as JSON; the two constants live in
 * {@link IcfControllerEntity} with the original values.</p>
 */
public final class IcfRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.icf}: iron, 5 / 60, block_steel. */
    public static final RegistryObject<Block> ICF = BLOCKS.register("icf",
            () -> new IcfReactorBlock(BlockBehaviour.Properties.of().strength(5.0F, 60.0F)
                    .sound(SoundType.STONE).noOcclusion()));
    /** The 407 invisible body cells; no item and no loot. */
    public static final RegistryObject<Block> ICF_PART = BLOCKS.register("icf_part",
            () -> new IcfPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 60.0F)
                    .sound(SoundType.STONE).noOcclusion().noLootTable()));
    /** {@code ModBlocks.icf_component}: iron, 5 / 60, five variants. */
    public static final RegistryObject<Block> ICF_COMPONENT = BLOCKS.register("icf_component",
            () -> new IcfComponentBlock(BlockBehaviour.Properties.of().strength(5.0F, 60.0F)
                    .sound(SoundType.STONE)));
    /** {@code ModBlocks.icf_laser_component}: iron, 5 / 60, six variants. */
    public static final RegistryObject<Block> ICF_LASER_COMPONENT = BLOCKS.register("icf_laser_component",
            () -> new IcfLaserComponentBlock(BlockBehaviour.Properties.of().strength(5.0F, 60.0F)
                    .sound(SoundType.STONE)));
    /** {@code ModBlocks.icf_controller}: iron, 5 / 60, icf_casing/icf_controller. */
    public static final RegistryObject<Block> ICF_CONTROLLER = BLOCKS.register("icf_controller",
            () -> new IcfControllerBlock(BlockBehaviour.Properties.of().strength(5.0F, 60.0F)
                    .sound(SoundType.STONE)));
    /** {@code ModBlocks.struct_icf_core}: iron, 5 / 10, light level 1. */
    public static final RegistryObject<Block> ICF_STRUCT_CORE = BLOCKS.register("struct_icf_core",
            () -> new IcfStructBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.STONE).lightLevel(state -> 1).noOcclusion()));
    /** {@code ModBlocks.icf_block}: iron, 5 / 10, technical, no drops. */
    public static final RegistryObject<Block> ICF_BLOCK = BLOCKS.register("icf_block",
            () -> new IcfBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.STONE).noLootTable()));

    public static final RegistryObject<Item> ICF_ITEM = ITEMS.register("icf",
            () -> new Render2BlockItem(ICF.get(), new Item.Properties()));
    public static final RegistryObject<Item> ICF_CONTROLLER_ITEM = ITEMS.register("icf_controller",
            () -> new BlockItem(ICF_CONTROLLER.get(), new Item.Properties()));
    public static final RegistryObject<Item> ICF_STRUCT_CORE_ITEM = ITEMS.register("struct_icf_core",
            () -> new BlockItem(ICF_STRUCT_CORE.get(), new Item.Properties()));
    public static final RegistryObject<Item> ICF_COMPONENT_ITEM = ITEMS.register("icf_component",
            () -> new IcfVariantItem(ICF_COMPONENT.get(), new Item.Properties(),
                    null, "vessel", "vessel_welded", "structure", "structure_bolted"));
    public static final RegistryObject<Item> ICF_LASER_COMPONENT_ITEM = ITEMS.register("icf_laser_component",
            () -> new IcfVariantItem(ICF_LASER_COMPONENT.get(), new Item.Properties(),
                    "casing", "port", "cell", "emitter", "capacitor", "turbo"));
    public static final RegistryObject<Item> ICF_BLOCK_ITEM = ITEMS.register("icf_block",
            () -> new BlockItem(ICF_BLOCK.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<IcfReactorEntity>> ICF_ENTITY = BLOCK_ENTITIES.register("icf",
            () -> BlockEntityType.Builder.of(IcfReactorEntity::new, ICF.get()).build(null));
    public static final RegistryObject<BlockEntityType<IcfPartEntity>> ICF_PART_ENTITY = BLOCK_ENTITIES.register("icf_part",
            () -> BlockEntityType.Builder.of(IcfPartEntity::new, ICF_PART.get()).build(null));
    public static final RegistryObject<BlockEntityType<IcfControllerEntity>> ICF_CONTROLLER_ENTITY = BLOCK_ENTITIES.register("icf_controller",
            () -> BlockEntityType.Builder.of(IcfControllerEntity::new, ICF_CONTROLLER.get()).build(null));
    public static final RegistryObject<BlockEntityType<IcfBlockEntity>> ICF_BLOCK_ENTITY = BLOCK_ENTITIES.register("icf_block",
            () -> BlockEntityType.Builder.of(IcfBlockEntity::new, ICF_BLOCK.get()).build(null));
    public static final RegistryObject<BlockEntityType<IcfStructEntity>> ICF_STRUCT_ENTITY = BLOCK_ENTITIES.register("struct_icf_core",
            () -> BlockEntityType.Builder.of(IcfStructEntity::new, ICF_STRUCT_CORE.get()).build(null));

    public static final RegistryObject<MenuType<IcfMenu>> ICF_MENU = MENUS.register("icf",
            () -> new MenuType<>(IcfMenu::new, FeatureFlags.DEFAULT_FLAGS));
    /** Read-only controller status menu (the original controller had no GUI; sneak-click opens it). */
    public static final RegistryObject<MenuType<IcfControllerMenu>> ICF_CONTROLLER_MENU = MENUS.register("icf_controller",
            () -> IForgeMenuType.create((id, inventory, buffer) -> new IcfControllerMenu(id, inventory, buffer)));

    /** {@code Fluids.SODIUM.addTraits(new FT_Heatable().setEff(ICF, 3).addStep(400, 1, SODIUM_HOT, 1))}. */
    static {
        HbmFluids.SODIUM.addTrait(new FT_Heatable().setEff(HeatingType.PWR, 2.5D)
                .setEff(HeatingType.ICF, 3.0D).addStep(400, 1, HbmFluids.SODIUM_HOT, 1));
    }

    private static boolean registered;

    private IcfRegistration() { }

    /** Explicit entry point in the port's {@code *Registration} style; safe to call twice. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(IcfRegistration::addCreativeItems);
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    /** The six original blocks, in registration order. */
    public static List<RegistryObject<Block>> blocks() {
        return List.of(ICF, ICF_CONTROLLER, ICF_STRUCT_CORE, ICF_COMPONENT, ICF_LASER_COMPONENT, ICF_BLOCK);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.FUNCTIONAL_BLOCKS) return;
        event.accept(ICF_ITEM);
        event.accept(ICF_CONTROLLER_ITEM);
        event.accept(ICF_STRUCT_CORE_ITEM);
        for (int i = 0; i < 5; i++) event.accept(IcfVariantItem.stack(ICF_COMPONENT_ITEM.get(), i));
        for (int i = 0; i < 6; i++) event.accept(IcfVariantItem.stack(ICF_LASER_COMPONENT_ITEM.get(), i));
    }
}
