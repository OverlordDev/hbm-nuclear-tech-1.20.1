package com.hbm.port.machine.storage;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_NoID;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the steel barrel, the fluid identifier and the barrel menu.
 * HbmPort calls {@link #register(IEventBus)}.
 */
public final class BarrelRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    /** {@code ModBlocks.barrel_steel}: Material.iron, hardness 2, resistance 5, metal step sound. */
    public static final RegistryObject<Block> BARREL_STEEL = BLOCKS.register("barrel_steel",
            () -> new BarrelBlock(BlockBehaviour.Properties.of().strength(2.0F, 5.0F).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
    public static final RegistryObject<Item> BARREL_STEEL_ITEM = ITEMS.register("barrel_steel",
            () -> new BlockItem(BARREL_STEEL.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<BarrelEntity>> BARREL_ENTITY = BLOCK_ENTITIES.register("barrel_steel",
            () -> BlockEntityType.Builder.of(BarrelEntity::new, BARREL_STEEL.get()).build(null));
    public static final RegistryObject<MenuType<BarrelMenu>> BARREL_MENU = MENUS.register("barrel",
            () -> new MenuType<>(BarrelMenu::new, FeatureFlags.DEFAULT_FLAGS));
    /** {@code ModItems.fluid_identifier_multi} behaviour under the single identifier's item id. */
    public static final RegistryObject<Item> FLUID_IDENTIFIER = ITEMS.register("fluid_identifier",
            () -> new ItemFluidIdentifier(new Item.Properties()));

    private static boolean registered;

    private BarrelRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(BarrelRegistration::addCreativeItems);
        modBus.addListener(BarrelRegistration::clientSetup);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(BARREL_STEEL_ITEM);
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            for (ItemStack stack : identifierVariants()) event.accept(stack);
        }
    }

    /** {@code ItemFluidIDMulti.getSubItems}: one identifier per fluid with an id, in catalog order. */
    public static java.util.List<ItemStack> identifierVariants() {
        java.util.List<ItemStack> stacks = new java.util.ArrayList<>();
        for (HbmFluid fluid : HbmFluids.all()) {
            if (fluid.isNone() || fluid.hasTrait(FT_NoID.class)) continue;
            stacks.add(ItemFluidIdentifier.create(fluid, HbmFluids.NONE));
        }
        return stacks;
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(BarrelClient::registerScreen);
    }
}
