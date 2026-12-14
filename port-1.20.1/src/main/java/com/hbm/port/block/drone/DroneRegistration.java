package com.hbm.port.block.drone;

import com.hbm.port.HbmPort;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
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
public final class DroneRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    public static final RegistryObject<Item> LINKER = ITEMS.register("drone_linker", DroneLinker::new);
    private static boolean registered;

    public enum Role {
        DOCK("drone_dock", "Dock"), PROVIDER("drone_crate_provider", "Provider"), REQUESTER("drone_crate_requester", "Requester"),
        TRANSPORT("drone_waypoint", null), WAYPOINT("drone_waypoint_request", null);

        public final RegistryObject<Block> block;
        final RegistryObject<BlockEntityType<DroneNode>> entity;
        final RegistryObject<MenuType<DroneMenu>> menu;
        final String title;

        Role(String id, String title) {
            this.title = title;
            block = BLOCKS.register(id, () -> title == null ? new DroneWaypoint(this) : new DroneDock(this));
            ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
            entity = ENTITIES.register(id, () -> BlockEntityType.Builder.<DroneNode>of(this::create, block.get()).build(null));
            menu = title == null ? null : MENUS.register(id, () -> new MenuType<>((n, inv) -> new DroneMenu(n, inv, this), FeatureFlags.DEFAULT_FLAGS));
        }

        DroneNode create(net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
            if (this == TRANSPORT) return new WaypointEntity.Transport(pos, state);
            return this == WAYPOINT ? new WaypointEntity(this, pos, state) : new DockEntity(this, pos, state);
        }
    }

    @SubscribeEvent
    public static void construct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        Role.values();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        bus.addListener(DroneRegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            for (Role role : Role.values()) event.accept(role.block.get());
        }
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(LINKER);
    }
}
