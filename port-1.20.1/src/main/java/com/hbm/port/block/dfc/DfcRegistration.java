package com.hbm.port.block.dfc;

import com.hbm.port.HbmPort;
import java.util.LinkedHashMap;
import java.util.Map;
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
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class DfcRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    public static final RegistryObject<MenuType<DfcMenu>> MENU = MENUS.register("dfc", () -> IForgeMenuType.create(
            (id, inv, buf) -> new DfcMenu(id, inv, buf.readEnum(Role.class), null)));
    static final Map<String, RegistryObject<Item>> PARTS = new LinkedHashMap<>();
    private static boolean registered;

    public enum Role {
        CORE("core", 3), EMITTER("emitter", 0), INJECTOR("injector", 4), RECEIVER("receiver", 0), STABILIZER("stabilizer", 1);

        public final String name;
        final int slots;
        public final RegistryObject<Block> block;
        public final RegistryObject<BlockEntityType<DfcEntity>> type;

        Role(String name, int slots) {
            this.name = name;
            this.slots = slots;
            String id = "dfc_" + name;
            block = BLOCKS.register(id, () -> name.equals("core") ? new DfcBlock(this) : new DfcBlock.Component(this));
            ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
            type = TYPES.register(id, () -> BlockEntityType.Builder.of(
                    (pos, state) -> DfcEntity.create(this, pos, state), block.get()).build(null));
        }
    }

    @SubscribeEvent
    public static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            for (Role role : Role.values()) event.accept(role.block.get());
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            PARTS.forEach((name, item) -> {
                if (!name.equals("ams_core_thingy")) event.accept(item.get());
            });
        }
    }

    @SubscribeEvent
    public static void construct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        Role.values();
        DfcCore.COLORS.keySet().forEach(DfcRegistration::part);
        DfcCore.CORES.keySet().forEach(DfcRegistration::part);
        part("ams_lens");
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        MENUS.register(bus);
    }

    private static void part(String id) {
        PARTS.put(id, ITEMS.register(id, () -> new Item(new Item.Properties().stacksTo(1))));
    }
}
