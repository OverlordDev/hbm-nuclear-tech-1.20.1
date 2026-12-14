package com.hbm.port.block.deco2;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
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
public final class Deco2PropsRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final List<RegistryObject<Block>> TAB = new ArrayList<>();
    private static boolean registered;

    static final RegistryObject<Block> DUSTY = add("filing_cabinet", CabinetBlock::new, true);
    static final RegistryObject<Block> STEEL = add("filing_cabinet_steel", CabinetBlock::new, true);
    static final RegistryObject<Block> SKELETON = add("skeleton_holder", DisplayBlock.Skeleton::new, false);
    static final RegistryObject<Block> PEDESTAL = add("pedestal", DisplayBlock::new, false);
    private static final RegistryObject<Block> BROKEN = add("deco_crt_broken", () -> new PropBlock(PropBlock.Kind.CRT), true);
    static {
        for (String suffix : List.of("", "_steel", "_wood")) {
            add("deco_toaster" + suffix, () -> new PropBlock(PropBlock.Kind.TOASTER), true);
        }
        for (String suffix : List.of("", "_blinking", "_bsod")) {
            add("deco_crt" + suffix, () -> new PropBlock(PropBlock.Kind.CRT), true);
        }
        add("deco_computer", () -> new PropBlock(PropBlock.Kind.COMPUTER), true);
        for (SnowglobeBlock.Type type : SnowglobeBlock.Type.values()) {
            add("snowglobe" + type.suffix, () -> new SnowglobeBlock(type), type != SnowglobeBlock.Type.NONE);
        }
    }

    static final RegistryObject<BlockEntityType<DisplayEntity>> DISPLAY = TYPES.register("skeleton_holder",
            () -> BlockEntityType.Builder.of(DisplayEntity::new, SKELETON.get(), PEDESTAL.get()).build(null));
    static final RegistryObject<BlockEntityType<CabinetEntity>> CABINET = TYPES.register("filing_cabinet",
            () -> BlockEntityType.Builder.of(CabinetEntity::new, DUSTY.get(), STEEL.get()).build(null));
    static final RegistryObject<MenuType<CabinetMenu>> MENU = MENUS.register("filing_cabinet",
            () -> IForgeMenuType.create((id, inv, data) -> new CabinetMenu(id, inv, new SimpleContainer(8))));

    private static RegistryObject<Block> add(String name, Supplier<Block> factory, boolean visible) {
        RegistryObject<Block> block = BLOCKS.register(name, factory);
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        if (visible) TAB.add(block);
        return block;
    }

    public static void breakScreen(Level level, BlockPos pos) {
        var state = level.getBlockState(pos);
        if (!level.isClientSide && state.getBlock() instanceof PropBlock prop && prop.isScreen() && !state.is(BROKEN.get())) {
            var facing = HorizontalDirectionalBlock.FACING;
            level.setBlockAndUpdate(pos, BROKEN.get().defaultBlockState().setValue(facing, state.getValue(facing)));
        }
    }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        TYPES.register(bus);
        MENUS.register(bus);
        bus.addListener(Deco2PropsRegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) TAB.forEach(block -> event.accept(block.get()));
    }
}
