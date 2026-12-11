package com.hbm.port.machine.press;

import com.hbm.port.HbmPort;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Own registration for the burner press; HbmPort itself is intentionally not touched. */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class PressRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    public static final RegistryObject<Block> PRESS = BLOCKS.register("machine_press",
            () -> new PressBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL).noOcclusion()));
    public static final RegistryObject<Block> PRESS_PART = BLOCKS.register("machine_press_part",
            () -> new PressPartBlock(BlockBehaviour.Properties.of().strength(5.0F, 10.0F).sound(SoundType.METAL).noOcclusion()));
    public static final RegistryObject<Item> PRESS_ITEM = ITEMS.register("machine_press",
            () -> new PressItem(PRESS.get(), new Item.Properties()));
    public static final RegistryObject<BlockEntityType<PressEntity>> PRESS_ENTITY = BLOCK_ENTITIES.register("press",
            () -> BlockEntityType.Builder.of(PressEntity::new, PRESS.get()).build(null));
    public static final RegistryObject<BlockEntityType<PressPartEntity>> PRESS_PART_ENTITY = BLOCK_ENTITIES.register("press_part",
            () -> BlockEntityType.Builder.of(PressPartEntity::new, PRESS_PART.get()).build(null));
    public static final RegistryObject<MenuType<PressMenu>> PRESS_MENU = MENUS.register("press",
            () -> IForgeMenuType.create(PressMenu::new));

    private static boolean registered;

    private PressRegistration() { }

    @SubscribeEvent public static void construct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(PressRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(PRESS_ITEM);
    }
}
