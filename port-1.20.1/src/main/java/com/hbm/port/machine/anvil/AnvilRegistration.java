package com.hbm.port.machine.anvil;

import com.hbm.port.HbmPort;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration entry point for the anvil subsystem. Call this from HbmPort's constructor:
 * {@code AnvilRegistration.register(modBus);}
 */
public final class AnvilRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);

    public static final RegistryObject<Block> ANVIL_IRON = BLOCKS.register("anvil_iron", () -> new AnvilBlock(AnvilBlock.TIER_IRON, properties()));
    public static final RegistryObject<Block> ANVIL_LEAD = BLOCKS.register("anvil_lead", () -> new AnvilBlock(AnvilBlock.TIER_IRON, properties()));
    public static final RegistryObject<Block> ANVIL_STEEL = BLOCKS.register("anvil_steel", () -> new AnvilBlock(AnvilBlock.TIER_STEEL, properties()));

    public static final RegistryObject<Item> ANVIL_IRON_ITEM = ITEMS.register("anvil_iron",
            () -> new AnvilItem((AnvilBlock) ANVIL_IRON.get(), new Item.Properties()));
    public static final RegistryObject<Item> ANVIL_LEAD_ITEM = ITEMS.register("anvil_lead",
            () -> new AnvilItem((AnvilBlock) ANVIL_LEAD.get(), new Item.Properties()));
    public static final RegistryObject<Item> ANVIL_STEEL_ITEM = ITEMS.register("anvil_steel",
            () -> new AnvilItem((AnvilBlock) ANVIL_STEEL.get(), new Item.Properties()));

    public static final RegistryObject<MenuType<AnvilMenu>> ANVIL_MENU = MENUS.register("anvil",
            () -> IForgeMenuType.create(AnvilMenu::new));

    private static boolean registered;

    private AnvilRegistration() { }

    private static BlockBehaviour.Properties properties() {
        // NTMAnvil: hardness 5, resistance 100, anvil step sound, non-opaque renderer.
        // requiresCorrectToolForDrops is omitted because minecraft:mineable/pickaxe is an
        // existing shared tag that this subsystem is not allowed to edit.
        return BlockBehaviour.Properties.of()
                .strength(5.0F, 100.0F)
                .sound(SoundType.ANVIL)
                .noOcclusion();
    }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        MENUS.register(modBus);
        AnvilNetwork.register();
        modBus.addListener(AnvilRegistration::commonSetup);
        modBus.addListener(AnvilRegistration::addCreativeItems);
        modBus.addListener(AnvilRegistration::clientSetup);
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(AnvilRecipes::register);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(ANVIL_IRON_ITEM);
            event.accept(ANVIL_LEAD_ITEM);
            event.accept(ANVIL_STEEL_ITEM);
        }
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> MenuScreens.register(ANVIL_MENU.get(), AnvilScreen::new)));
    }
}
