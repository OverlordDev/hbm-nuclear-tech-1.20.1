package com.hbm.port.block.deco4;

import com.hbm.port.HbmPort;
import com.hbm.port.sound.HbmSounds;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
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
public final class Deco4Registration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static boolean registered;
    static final Map<String, RegistryObject<Block>> PLATES = new LinkedHashMap<>();
    static final SoundType PLATE = new ForgeSoundType(1, 1, () -> HbmSounds.get("block.platemetalPlace"),
            () -> HbmSounds.get("step.platemetal"), () -> HbmSounds.get("block.platemetalPlace"),
            () -> HbmSounds.get("step.platemetal"), () -> HbmSounds.get("step.platemetal"));

    static {
        add("boat", DecoBlock::new);
        add("boxcar", DecoBlock::new);
        for (String suffix : List.of("", "_tile", "_bricks", "_bricks_chiseled", "_chiseled")) {
            add("lightstone" + suffix, () -> new Block(stone()));
        }
        for (String suffix : List.of("", "_bricks")) {
            String name = "stones_double_slab" + suffix;
            RegistryObject<Block> pair = RegistryObject.create(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, name), ForgeRegistries.BLOCKS);
            var single = add("stones_slab" + suffix, () -> new LightstoneSlab(stone(), pair));
            add(name, () -> new LightstoneSlab.Double(stone(), single));
        }
        for (String color : List.of("base", "black", "white", "red", "green", "light_gray", "blue", "purple",
                "cyan", "pink", "lime", "yellow", "light_blue", "magenta", "orange")) {
            PLATES.put(color, add(color.equals("base") ? "platemetal" : "platemetal_" + color, Platemetal::new));
        }
        for (String suffix : List.of("", "_small")) {
            add("vinyl_tile" + suffix, () -> new Block(Properties.of().strength(10, 60).sound(SoundType.GLASS).requiresCorrectToolForDrops()));
        }
        wood("wood_structure", WoodStructure.Kind.ROOF);
        wood("wood_structure_scaffold", WoodStructure.Kind.SCAFFOLD);
        wood("wood_structure_ceiling", WoodStructure.Kind.CEILING);
    }

    public static final RegistryObject<Block> PLATEMETAL = PLATES.get("base");

    static final class Platemetal extends Block {
        Platemetal() { super(Properties.of().strength(5, 10).sound(PLATE).requiresCorrectToolForDrops()); }
    }

    private static Properties stone() { return Properties.of().strength(2, 15).requiresCorrectToolForDrops(); }

    private static void wood(String name, WoodStructure.Kind kind) {
        var block = BLOCKS.register(name, () -> new WoodStructure(kind));
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()) {
            @Override public int getBurnTime(ItemStack stack, RecipeType<?> type) { return 300; }
        });
    }

    private static RegistryObject<Block> add(String name, Supplier<Block> factory) {
        var block = BLOCKS.register(name, factory);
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
        bus.addListener(Deco4Registration::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            for (var block : BLOCKS.getEntries()) if (!(block.get() instanceof LightstoneSlab.Double)) event.accept(block.get());
        }
    }
}
