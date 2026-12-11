package com.hbm.port.machine.storage;

import com.hbm.port.HbmPort;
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
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the machine fluid tank and its invisible shell. {@link HbmPort} predates this
 * module and must not be edited, so the class auto-subscribes to the mod bus and attaches its
 * deferred registers from {@link FMLConstructModEvent}; that event runs after all mods are
 * constructed and before the registry events, which is early enough for the registers to work.
 * The public {@link #register(IEventBus)} entry point is kept for callers that want to wire it
 * manually.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class TankRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_fluidtank}: Material.iron, hardness 5, resistance 20. */
    public static final RegistryObject<Block> MACHINE_FLUIDTANK = BLOCKS.register("machine_fluidtank",
            () -> new MachineFluidTankBlock(BlockBehaviour.Properties.of().strength(5.0F, 20.0F).sound(SoundType.METAL)
                    .noOcclusion().requiresCorrectToolForDrops()));
    /** Invisible 5 x 3 x 3 shell; no loot and no item of its own. */
    public static final RegistryObject<Block> MACHINE_FLUIDTANK_PART = BLOCKS.register("machine_fluidtank_part",
            () -> new MachineFluidTankPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 20.0F).sound(SoundType.METAL)
                    .noOcclusion().noLootTable().requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> MACHINE_FLUIDTANK_ITEM = ITEMS.register("machine_fluidtank",
            () -> new BlockItem(MACHINE_FLUIDTANK.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<MachineFluidTankEntity>> MACHINE_FLUIDTANK_ENTITY = BLOCK_ENTITIES.register("machine_fluidtank",
            () -> BlockEntityType.Builder.of(MachineFluidTankEntity::new, MACHINE_FLUIDTANK.get()).build(null));
    public static final RegistryObject<BlockEntityType<MachineFluidTankPartEntity>> MACHINE_FLUIDTANK_PART_ENTITY = BLOCK_ENTITIES.register("machine_fluidtank_part",
            () -> BlockEntityType.Builder.of(MachineFluidTankPartEntity::new, MACHINE_FLUIDTANK_PART.get()).build(null));
    public static final RegistryObject<MenuType<MachineFluidTankMenu>> MACHINE_FLUIDTANK_MENU = MENUS.register("machine_fluidtank",
            () -> new MenuType<>(MachineFluidTankMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private TankRegistration() { }

    @SubscribeEvent public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(TankRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(MACHINE_FLUIDTANK_ITEM);
    }
}
