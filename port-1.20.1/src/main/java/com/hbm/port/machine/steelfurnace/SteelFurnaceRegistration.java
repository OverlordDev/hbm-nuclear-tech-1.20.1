package com.hbm.port.machine.steelfurnace;

import com.hbm.port.HbmPort;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the steel furnace module plus the steel beam and grate it is built from;
 * HbmPort calls {@link #register(IEventBus)}.
 */
public final class SteelFurnaceRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    public static final RegistryObject<Block> STEEL_FURNACE = BLOCKS.register("furnace_steel",
            () -> new SteelFurnaceBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).noOcclusion()));
    public static final RegistryObject<Block> STEEL_FURNACE_PART = BLOCKS.register("furnace_steel_part",
            () -> new SteelFurnacePartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).noOcclusion().noLootTable()));
    public static final RegistryObject<Item> STEEL_FURNACE_ITEM = ITEMS.register("furnace_steel",
            () -> new SteelFurnaceItem(STEEL_FURNACE.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<SteelFurnaceEntity>> STEEL_FURNACE_ENTITY = BLOCK_ENTITIES.register("furnace_steel",
            () -> BlockEntityType.Builder.of(SteelFurnaceEntity::new, STEEL_FURNACE.get()).build(null));
    public static final RegistryObject<MenuType<SteelFurnaceMenu>> STEEL_FURNACE_MENU = MENUS.register("furnace_steel",
            () -> new MenuType<>(SteelFurnaceMenu::new, FeatureFlags.DEFAULT_FLAGS));

    /** DecoBlock.setBlockBoundsBasedOnState: the beam is a two-pixel post, 7..9 on both axes. */
    private static final net.minecraft.world.phys.shapes.VoxelShape BEAM_SHAPE = Block.box(7, 0, 7, 9, 16, 9);
    public static final RegistryObject<Block> STEEL_BEAM = BLOCKS.register("steel_beam",
            () -> new Block(BlockBehaviour.Properties.of().strength(5.0F, 15.0F).noOcclusion()) {
                @Override public net.minecraft.world.phys.shapes.VoxelShape getShape(net.minecraft.world.level.block.state.BlockState state,
                        net.minecraft.world.level.BlockGetter level, net.minecraft.core.BlockPos pos,
                        net.minecraft.world.phys.shapes.CollisionContext context) {
                    return BEAM_SHAPE;
                }
            });
    public static final RegistryObject<Item> STEEL_BEAM_ITEM = ITEMS.register("steel_beam",
            () -> new BlockItem(STEEL_BEAM.get(), new Item.Properties()));
    public static final RegistryObject<Block> STEEL_GRATE = BLOCKS.register("steel_grate",
            () -> new Block(BlockBehaviour.Properties.of().strength(2.0F, 5.0F).noOcclusion()));
    public static final RegistryObject<Item> STEEL_GRATE_ITEM = ITEMS.register("steel_grate",
            () -> new BlockItem(STEEL_GRATE.get(), new Item.Properties()));

    private static boolean registered;

    private SteelFurnaceRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(SteelFurnaceRegistration::addCreativeItems);
        modBus.addListener(SteelFurnaceRegistration::clientSetup);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(STEEL_FURNACE_ITEM);
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(STEEL_BEAM_ITEM);
            event.accept(STEEL_GRATE_ITEM);
        }
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(SteelFurnaceClient::registerScreen);
    }
}
