package com.hbm.port.block.reactorleft;

import com.hbm.port.HbmPort;
import java.util.function.Supplier;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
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

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ReactorLeftRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static boolean registered;

    public static final RegistryObject<Block> CONTROLLER = add("machine_controller", () -> new ControllerBlock(props(5, 10)));
    public static final RegistryObject<RbmkLoaderBlock> LOADER = add("rbmk_loader", () -> new RbmkLoaderBlock(props(50, 60)));
    public static final RegistryObject<Block> TANK = add("machine_uf6_tank", () -> new Uf6TankBlock(props(5, 10).noOcclusion()));
    public static final RegistryObject<Block> HEATER = add("fusion_heater", () -> new Block(props(5, 10)));
    public static final RegistryObject<Block> FURNACE = add("machine_rtg_furnace_off", () -> new RtgFurnaceBlock(props(5, 10)
            .lightLevel(state -> state.getValue(RtgFurnaceBlock.LIT) ? 15 : 0)));
    public static final RegistryObject<DestroyedZirnoxBlock> WRECK = add("zirnox_destroyed", () -> new DestroyedZirnoxBlock(props(100, 800).noOcclusion()));
    public static final RegistryObject<BlockEntityType<Uf6TankBlock.Tank>> TANK_ENTITY = ENTITIES.register("machine_uf6_tank",
            () -> BlockEntityType.Builder.of(Uf6TankBlock.Tank::new, TANK.get()).build(null));
    public static final RegistryObject<BlockEntityType<RtgFurnaceEntity>> FURNACE_ENTITY = ENTITIES.register("machine_rtg_furnace_off",
            () -> BlockEntityType.Builder.of(RtgFurnaceEntity::new, FURNACE.get()).build(null));
    public static final RegistryObject<BlockEntityType<DestroyedZirnoxEntity>> WRECK_ENTITY = ENTITIES.register("zirnox_destroyed",
            () -> BlockEntityType.Builder.of(DestroyedZirnoxEntity::new, WRECK.get()).build(null));
    public static final RegistryObject<MenuType<RtgFurnaceMenu>> MENU = MENUS.register("rtg_furnace",
            () -> IForgeMenuType.create((id, inv, buf) -> new RtgFurnaceMenu(id, inv)));

    private static BlockBehaviour.Properties props(float hardness, float resistance) {
        return BlockBehaviour.Properties.of().strength(hardness, resistance).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    private static <T extends Block> RegistryObject<T> add(String name, Supplier<T> factory) {
        RegistryObject<T> block = BLOCKS.register(name, factory);
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
    }

    @SubscribeEvent public static void construct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        bus.addListener(ReactorLeftRegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(LOADER.get());
    }
}
