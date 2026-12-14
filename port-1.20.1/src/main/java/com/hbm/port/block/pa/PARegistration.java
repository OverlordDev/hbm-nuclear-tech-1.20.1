package com.hbm.port.block.pa;

import java.util.Locale;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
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

@Mod.EventBusSubscriber(modid = "hbm", bus = Mod.EventBusSubscriber.Bus.MOD)
public final class PARegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, "hbm");
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "hbm");
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "hbm");
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, "hbm");
    static final RegistryObject<PAPart> PART = BLOCKS.register("pa_part", PAPart::new);
    static final RegistryObject<BlockEntityType<PAPort>> PORT = ENTITIES.register("pa_port",
            () -> BlockEntityType.Builder.of(PAPort::new, PART.get()).build(null));
    static final RegistryObject<MenuType<PAMenu>> MENU = MENUS.register("pa", () -> IForgeMenuType.create(PAMenu::new));
    private static boolean registered;

    public enum Kind {
        SOURCE(4, 1, 5, 10_000_000, 100_000), DETECTOR(4, 2, 5, 1_000_000, 100_000),
        DIPOLE(1, 1, 2, 2_500_000, 100_000), QUADRUPOLE(1, 1, 2, 2_500_000, 100_000),
        RFC(4, 1, 1, 1_000_000, 250_000), BEAMLINE(1, 0, 0, 0, 0);

        public final int length, radius, slots, capacity, usage;
        public final RegistryObject<PABlock> block;
        public final RegistryObject<BlockEntityType<PAEntity>> entity;

        Kind(int length, int radius, int slots, int capacity, int usage) {
            this.length = length;
            this.radius = radius;
            this.slots = slots;
            this.capacity = capacity;
            this.usage = usage;
            String id = "pa_" + name().toLowerCase(Locale.ROOT);
            block = BLOCKS.register(id, () -> new PABlock(this));
            ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()) {
                @Override public BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
                    if (radius == 0) return context;
                    var core = context.getClickedPos().above(radius);
                    if (!context.getLevel().getBlockState(core).canBeReplaced(context)) return null;
                    return BlockPlaceContext.at(context, core, context.getClickedFace());
                }
            });
            entity = ENTITIES.register(id, () -> BlockEntityType.Builder.of(PAEntity::new, block.get()).build(null));
        }
    }

    public enum Coil {
        GOLD(0, 2200, 15), NIOBIUM(1500, 8400, 21), BSCCO(7500, 15000, 27), CHLOROPHYTE(14500, 75000, 51);
        public final int min, max, distance;
        public final RegistryObject<Item> item;

        Coil(int min, int max, int distance) {
            this.min = min;
            this.max = max;
            this.distance = distance;
            item = ITEMS.register("pa_coil_" + name().toLowerCase(Locale.ROOT), () -> new Item(new Item.Properties().stacksTo(1)));
        }
    }

    @SubscribeEvent public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        Kind.values();
        Coil.values();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        bus.addListener(PARegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) ITEMS.getEntries().forEach(event::accept);
    }
}
