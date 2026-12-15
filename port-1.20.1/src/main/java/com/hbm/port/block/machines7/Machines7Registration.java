package com.hbm.port.block.machines7;

import java.util.EnumMap;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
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

@Mod.EventBusSubscriber(modid = "hbm", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Machines7Registration {
    enum Kind {
        PRESS("machine_conveyor_press", 1), SIREN("machine_siren", 1), DRUM("machine_storage_drum", 24),
        COMPUTER("machine_supercomputer", 8), TAPE("machine_tape_drive", 12), INSERTER("piston_inserter", 1);
        final String id;
        final int slots;
        Kind(String id, int slots) { this.id = id; this.slots = slots; }
        Block block() { return MACHINES.get(this).get(); }
    }

    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "hbm");
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "hbm");
    private static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "hbm");
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, "hbm");
    private static final EnumMap<Kind, RegistryObject<Block>> MACHINES = new EnumMap<>(Kind.class);
    static {
        for (Kind k : Kind.values()) {
            MACHINES.put(k, BLOCKS.register(k.id, () -> k == Kind.PRESS ? new ConveyorPress() : new MachineBlock(k)));
            ITEMS.register(k.id, () -> new BlockItem(k.block(), new Item.Properties()) {
                @Override public void initializeClient(Consumer<IClientItemExtensions> consumer) {
                    if (k != Kind.SIREN) consumer.accept(MachineRenderer.extensions());
                }
            });
        }
        for (Media m : Media.values()) m.item = ITEMS.register(m.name().toLowerCase(Locale.ROOT),
                () -> new Media.Drive(m));
        for (Track t : Track.values()) t.item = ITEMS.register("siren_track_" + t.name().toLowerCase(Locale.ROOT),
                () -> new Track.Cassette(t));
    }
    static final RegistryObject<BlockEntityType<MachineEntity>> ENTITY = TYPES.register("machines7", () ->
            BlockEntityType.Builder.of(MachineEntity::new, MACHINES.values().stream().map(RegistryObject::get).toArray(Block[]::new)).build(null));
    static final RegistryObject<BlockEntityType<Part>> PART = TYPES.register("machines7_part", () ->
            BlockEntityType.Builder.of(Part::new, Kind.COMPUTER.block(), Kind.PRESS.block()).build(null));
    static final RegistryObject<MenuType<MachineMenu>> MENU = MENUS.register("machines7", () -> IForgeMenuType.create(MachineMenu::new));
    private static boolean registered;

    @SubscribeEvent public static void construct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        MENUS.register(bus);
        bus.addListener(Machines7Registration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            for (Kind k : Kind.values()) if (k != Kind.INSERTER) event.accept(k.block());
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            for (Track t : Track.values()) event.accept(t.item.get());
            for (Media m : Media.values()) event.accept(m.item.get());
        }
    }
}
