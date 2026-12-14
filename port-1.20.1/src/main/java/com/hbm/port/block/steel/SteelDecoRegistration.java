package com.hbm.port.block.steel;

import com.hbm.port.HbmPort;
import com.hbm.port.sound.HbmSounds;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.util.ForgeSoundType;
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
public final class SteelDecoRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final SoundType GRATE = new ForgeSoundType(0.5F, 1F, SoundType.STONE::getBreakSound,
            () -> HbmSounds.get("step.metalBlock"), SoundType.STONE::getPlaceSound,
            SoundType.STONE::getHitSound, SoundType.STONE::getFallSound);
    private static boolean registered;

    public static final RegistryObject<Block> CORNER = add("steel_corner", () -> new DecoBlock(props(15, 15), DecoBlock.Kind.CORNER));
    public static final RegistryObject<Block> WALL = add("steel_wall", () -> new DecoBlock(props(5, 15), DecoBlock.Kind.WALL));
    public static final RegistryObject<Block> ROOF = add("steel_roof", () -> new DecoBlock(props(5, 15), DecoBlock.Kind.ROOF));
    public static final RegistryObject<Block> POLES = add("steel_poles", () -> new DecoBlock(props(5, 15), DecoBlock.Kind.POLES));
    public static final RegistryObject<Block> SCAFFOLD = add("steel_scaffold", SteelDecoRegistration::scaffold);
    public static final RegistryObject<Block> RED = add("steel_scaffold_red", SteelDecoRegistration::scaffold);
    public static final RegistryObject<Block> WHITE = add("steel_scaffold_white", SteelDecoRegistration::scaffold);
    public static final RegistryObject<Block> YELLOW = add("steel_scaffold_yellow", SteelDecoRegistration::scaffold);
    public static final RegistryObject<Block> WIDE = add("steel_grate_wide", () -> new ItemGrateBlock(props(2, 5).sound(GRATE).dynamicShape()));
    public static final RegistryObject<Block> FENCE = add("fence_metal", SteelDecoRegistration::fence);
    public static final RegistryObject<Block> POST = add("fence_metal_post", SteelDecoRegistration::fence);

    private static BlockBehaviour.Properties props(float hardness, float resistance) {
        return BlockBehaviour.Properties.of().strength(hardness, resistance).sound(SoundType.STONE)
                .requiresCorrectToolForDrops().noOcclusion();
    }

    private static Block scaffold() { return new SteelScaffoldBlock(props(5, 15)); }
    private static Block fence() { return new MetalFenceBlock(props(15, 0.25F)); }

    private static RegistryObject<Block> add(String name, Supplier<Block> supplier) {
        RegistryObject<Block> block = BLOCKS.register(name, supplier);
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
        return block;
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
        bus.addListener(SteelDecoRegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) ITEMS.getEntries().forEach(item -> event.accept(item.get()));
    }
}
