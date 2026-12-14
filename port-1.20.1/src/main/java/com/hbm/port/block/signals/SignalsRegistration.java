package com.hbm.port.block.signals;

import com.hbm.port.HbmPort;
import java.util.Locale;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class SignalsRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    static final RegistryObject<MenuType<RadioMenu>> MENU = MENUS.register("radio_torch", () -> IForgeMenuType.create(RadioMenu::new));
    static final SimpleChannel NETWORK = NetworkRegistry.newSimpleChannel(new ResourceLocation(HbmPort.MOD_ID, "radio_torch"),
            () -> "1", "1"::equals, "1"::equals);
    private static boolean registered;

    public enum Kind {
        CONTROLLER, COUNTER, LOGIC, READER, RELAY, RECEIVER, SENDER;

        public final String id = "radio_torch_" + name().toLowerCase(Locale.ROOT);
        public final RegistryObject<RadioTorch> block = BLOCKS.register(id, () -> new RadioTorch(this));
        public final RegistryObject<Item> item = ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
        public final RegistryObject<BlockEntityType<RadioEntity>> type = TYPES.register(id,
                () -> BlockEntityType.Builder.of(RadioEntity::new, block.get()).build(null));
    }

    @SubscribeEvent
    public static void construct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        Kind.values(); // Populate the deferred registers before Forge fires the registry events.
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        MENUS.register(bus);
        bus.addListener(SignalsRegistration::creative);
        NETWORK.messageBuilder(RadioMenu.Edit.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(RadioMenu.Edit::write).decoder(RadioMenu.Edit::new).consumerMainThread(RadioMenu.Edit::apply).add();
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) for (Kind kind : Kind.values()) event.accept(kind.item);
    }
}
