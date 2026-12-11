package com.hbm.port.block.deco;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Second wave of the concrete, ducrete, asphalt and reinforced building blocks. Hardness, blast
 * resistance, light level, mob spawning and behaviour are copied from the matching ModBlocks
 * entries; nothing is re-registered that already exists (concrete family, basalt, reinforced_stone,
 * concrete_colored and brick_fire from HbmPort).
 *
 * <p>The class registers itself on the mod bus through the automatic MOD-bus subscriber hook, so
 * {@code HbmPort} does not have to be touched; {@link #register(IEventBus)} stays public and
 * idempotent for callers that prefer to invoke it explicitly.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class Deco2Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    /** Blocks shown in the building tab; the original left the lit lamp out of its block tab. */
    private static final List<RegistryObject<Block>> CREATIVE = new ArrayList<>();

    public static final RegistryObject<Block> ASPHALT = register("asphalt", () -> new AsphaltBlock(stone(15.0F, 120.0F)));
    public static final RegistryObject<Block> ASPHALT_LIGHT = register("asphalt_light",
            () -> new AsphaltBlock(stone(15.0F, 120.0F).lightLevel(state -> 15)));

    public static final RegistryObject<Block> REINFORCED_BRICK = register("reinforced_brick", () -> new Block(stone(15.0F, 300.0F)));
    public static final RegistryObject<Block> REINFORCED_GLASS = register("reinforced_glass",
            () -> new NtmGlassBlock(glass(2.0F, 25.0F)));
    public static final RegistryObject<Block> REINFORCED_GLASS_PANE = register("reinforced_glass_pane",
            () -> new NtmGlassPaneBlock(glass(2.0F, 25.0F)));
    public static final RegistryObject<Block> REINFORCED_LIGHT = register("reinforced_light",
            () -> new Block(stone(15.0F, 80.0F).lightLevel(state -> 15)));
    public static final RegistryObject<Block> REINFORCED_SAND = register("reinforced_sand", () -> new Block(stone(15.0F, 40.0F)));
    public static final RegistryObject<Block> REINFORCED_LAMP_OFF = register("reinforced_lamp_off",
            () -> new ReinforcedLampBlock(false, stone(15.0F, 80.0F)));
    public static final RegistryObject<Block> REINFORCED_LAMP_ON = registerNoTab("reinforced_lamp_on",
            () -> new ReinforcedLampBlock(true, stone(15.0F, 80.0F).lightLevel(state -> 15)));
    public static final RegistryObject<Block> REINFORCED_LAMINATE = register("reinforced_laminate",
            () -> new NtmGlassBlock(glass(15.0F, 300.0F)));
    public static final RegistryObject<Block> REINFORCED_LAMINATE_PANE = register("reinforced_laminate_pane",
            () -> new NtmGlassPaneBlock(glass(15.0F, 300.0F)));

    public static final RegistryObject<Block> CONCRETE_ASBESTOS = register("concrete_asbestos", () -> new NoSpawnBlock(stone(15.0F, 150.0F)));
    public static final RegistryObject<Block> CONCRETE_REBAR = register("concrete_rebar", () -> new NoSpawnBlock(stone(50.0F, 240.0F)));
    public static final RegistryObject<Block> CONCRETE_SUPER = register("concrete_super",
            () -> new UberConcreteBlock(stone(150.0F, 1000.0F).randomTicks()));
    public static final RegistryObject<Block> CONCRETE_SUPER_BROKEN = register("concrete_super_broken",
            () -> new FallingBlock(stone(10.0F, 20.0F)));

    public static final RegistryObject<Block> BRICK_CONCRETE_MARKED = register("brick_concrete_marked",
            () -> new WritingBlock(stone(15.0F, 160.0F)));
    public static final RegistryObject<Block> BRICK_OBSIDIAN = register("brick_obsidian", () -> new Block(stone(15.0F, 120.0F)));
    public static final RegistryObject<Block> BRICK_LIGHT = register("brick_light", () -> new Block(stone(5.0F, 20.0F)));
    public static final RegistryObject<Block> BRICK_COMPOUND = register("brick_compound", () -> new Block(stone(15.0F, 400.0F)));

    public static final RegistryObject<Block> DUCRETE_SMOOTH = register("ducrete_smooth", () -> new NoSpawnBlock(stone(20.0F, 500.0F)));
    public static final RegistryObject<Block> DUCRETE = register("ducrete", () -> new NoSpawnBlock(stone(20.0F, 500.0F)));
    public static final RegistryObject<Block> BRICK_DUCRETE = register("brick_ducrete", () -> new NoSpawnBlock(stone(15.0F, 750.0F)));
    public static final RegistryObject<Block> REINFORCED_DUCRETE = register("reinforced_ducrete",
            () -> new NoSpawnBlock(stone(20.0F, 1000.0F)));

    private static boolean registered;

    private Deco2Registration() { }

    @SubscribeEvent
    public static void onConstructMod(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(Deco2Registration::addCreativeItems);
    }

    private static RegistryObject<Block> register(String name, Supplier<Block> block) {
        RegistryObject<Block> result = BLOCKS.register(name, block);
        ITEMS.register(name, () -> new BlockItem(result.get(), new Item.Properties()));
        CREATIVE.add(result);
        return result;
    }

    private static RegistryObject<Block> registerNoTab(String name, Supplier<Block> block) {
        RegistryObject<Block> result = BLOCKS.register(name, block);
        ITEMS.register(name, () -> new BlockItem(result.get(), new Item.Properties()));
        return result;
    }

    /** The original material was always rock, so every block keeps the stone step sound. */
    private static BlockBehaviour.Properties stone(float hardness, float resistance) {
        return BlockBehaviour.Properties.of().strength(hardness, resistance).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    private static BlockBehaviour.Properties glass(float hardness, float resistance) {
        // The original BlockBreakable was not opaque and did not hide the block behind it.
        return stone(hardness, resistance).noOcclusion()
                .isSuffocating((state, level, pos) -> false)
                .isViewBlocking((state, level, pos) -> false);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.BUILDING_BLOCKS) return;
        for (RegistryObject<Block> block : CREATIVE) event.accept(block);
    }
}
