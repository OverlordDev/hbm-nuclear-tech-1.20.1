package com.hbm.port.block.stones;

import com.hbm.port.HbmPort;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class StonesRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static boolean registered;

    static {
        add("stone_biome", BiomeStone::new);
        add("stone_biome_woodland", BiomeStone::new);
        add("stone_keyhole", Keyhole::new);
        add("stone_keyhole_meta", Keyhole.Brick::new);
        add("stone_porous", () -> new Rock(1.5F, 30));
        for (String suffix : List.of("", "_asbestos", "_hematite", "_malachite", "_limestone", "_bauxite")) {
            add("stone_resource" + suffix, () -> new ResourceStone(suffix));
        }
        for (String suffix : List.of("", "_asbestos", "_ice", "_snow", "_glyphid1", "_glyphid2", "_glyphid3")) {
            add("stalactite" + suffix, () -> new Formation(true));
            add("stalagmite" + suffix, () -> new Formation(false));
        }
        for (String suffix : List.of("", "_lead", "_uranium", "_polonium", "_quartz")) add("sand_mix" + suffix, MixedSand::new);
        add("sand_boron_layer", BoronLayer::new);
        for (String id : List.of("chunk_malachite", "item_secret_selenium_steel", "item_secret_controller", "item_secret_canister")) {
            ITEMS.register(id, () -> new Item(new Item.Properties()));
        }
        ITEMS.register("clay_tablet", () -> new Item(new Item.Properties().stacksTo(1)));
        ITEMS.register("blueprint_folder_secret", () -> new Item(new Item.Properties().stacksTo(1)));
    }

    private StonesRegistration() { }

    static ResourceLocation id(String path) { return new ResourceLocation(HbmPort.MOD_ID, path); }
    static Block block(String path) { return ForgeRegistries.BLOCKS.getValue(id(path)); }
    static Item item(String path) { return ForgeRegistries.ITEMS.getValue(id(path)); }

    private static void add(String path, Supplier<Block> factory) {
        var block = BLOCKS.register(path, factory);
        ITEMS.register(path, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    public static void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(StonesRegistration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            BLOCKS.getEntries().stream().filter(b -> !b.getId().getPath().startsWith("stone_keyhole"))
                    .forEach(b -> event.accept(b.get().asItem()));
        }
    }

    private static final class MixedSand extends FallingBlock {
        MixedSand() { super(Properties.of().strength(0.5F, 0).sound(SoundType.SAND)); }
    }
}

class Rock extends Block {
    Rock(float hardness, float resistance) { this(Properties.of().strength(hardness, resistance)); }
    Rock(Properties properties) { super(properties.sound(SoundType.STONE).requiresCorrectToolForDrops()); }

    @Override public boolean canHarvestBlock(BlockState state, BlockGetter level, BlockPos pos, Player player) {
        return player.getMainHandItem().canPerformAction(ToolActions.PICKAXE_DIG);
    }
}
