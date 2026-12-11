package com.hbm.port.machine.diesel;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.container.ContainerRegistration;
import com.hbm.port.fluid.container.FluidContainer;
import com.hbm.port.fluid.container.FluidContainerItem;
import com.hbm.port.fluid.container.FluidContainerRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the diesel generator, its block entity and its GUI menu.
 * Values from {@code ModBlocks.machine_diesel}: Material.iron, hardness 5, resistance 10,
 * {@code block_steel} texture, mineable with a pickaxe.
 *
 * <p>{@code HbmPort} is deliberately not edited. This class is its own {@code Mod.EventBusSubscriber}
 * and calls {@link #register(IEventBus)} from {@link #onConstruct(FMLConstructModEvent)}, which
 * runs before the registry events. The guard makes a later explicit integration call harmless.</p>
 *
 * <p>The original DIESEL {@code CD_Canister(0xFF2C2C)} has no per-fluid item in this port; its
 * generic {@code canister_full} item is registered as a DIESEL container in common setup, after
 * {@link FluidContainerRegistry#init()} has built the automatic tank/lead tank/barrel entries.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class DieselRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.machine_diesel}: Material.iron, hardness 5, resistance 10, block_steel. */
    public static final RegistryObject<Block> MACHINE_DIESEL = BLOCKS.register("machine_diesel",
            () -> new DieselBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> MACHINE_DIESEL_ITEM = ITEMS.register("machine_diesel",
            () -> new BlockItem(MACHINE_DIESEL.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<DieselEntity>> MACHINE_DIESEL_ENTITY = BLOCK_ENTITIES.register("machine_diesel",
            () -> BlockEntityType.Builder.of(DieselEntity::new, MACHINE_DIESEL.get()).build(null));
    public static final RegistryObject<MenuType<DieselMenu>> MACHINE_DIESEL_MENU = MENUS.register("machine_diesel",
            () -> new MenuType<>(DieselMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static boolean registered;

    private DieselRegistration() { }

    /** {@code HbmPort} does not call this module; the mod event subscriber above does. */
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
        modBus.addListener(DieselRegistration::addCreativeItems);
        modBus.addListener(DieselRegistration::commonSetup);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(MACHINE_DIESEL_ITEM);
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES && ContainerRegistration.FLUID_CANISTER_FULL != null) {
            event.accept(FluidContainerItem.create(ContainerRegistration.FLUID_CANISTER_FULL, HbmFluids.DIESEL),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        }
    }

    /** Registers the DIESEL canister once the generic container item exists. */
    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            if (ContainerRegistration.FLUID_CANISTER_FULL == null) return;
            FluidContainerRegistry.register(new FluidContainer(
                    FluidContainerItem.create(ContainerRegistration.FLUID_CANISTER_FULL, HbmFluids.DIESEL),
                    new ItemStack(ContainerRegistration.FLUID_CANISTER_EMPTY),
                    HbmFluids.DIESEL,
                    ContainerRegistration.CANISTER_CAPACITY));
        });
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }
}
