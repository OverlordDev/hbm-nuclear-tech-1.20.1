package com.hbm.port.block.plants;

import com.hbm.port.HbmPort;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class PlantsRegistration {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Block>> PLANTS = new LinkedHashMap<>();
    private static final ForgeConfigSpec.Builder CONFIG = new ForgeConfigSpec.Builder();
    static final ForgeConfigSpec.BooleanValue MYCELIUM = CONFIG.define("enableMyceliumSpread", false);
    private static boolean registered;

    static {
        for (String suffix : new String[]{"", "_grass", "_flower", "_bigflower", "_fern"}) {
            add("plant_dead" + suffix, () -> new BlockDeadPlant(plant()));
        }
        for (BlockNTMFlower.Stage stage : BlockNTMFlower.Stage.values()) {
            add(stage.id, () -> stage.tall ? new BlockTallPlant(plant().randomTicks(), stage)
                    : new BlockNTMFlower(plant().randomTicks(), stage));
        }
        add("plant_reeds", () -> new BlockReeds(plant()));
        add("vine_phosphor", () -> new BlockHangingVine(plant().strength(0.5F).requiresCorrectToolForDrops()));
        add("mush", () -> new BlockMush(plant().randomTicks().lightLevel(s -> 7)));
        for (String id : new String[]{"mush_block", "mush_block_stem"}) {
            add(id, () -> new BlockMushHuge(base().strength(0.2F).lightLevel(s -> 15)));
        }
        for (String id : new String[]{"plant_item", "plant_item_rope", "plant_item_mustardwillow"}) {
            ITEMS.register(id, () -> new Item(new Item.Properties()));
        }
    }

    private PlantsRegistration() { }

    private static Properties base() {
        return Properties.of().mapColor(MapColor.PLANT).sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY);
    }

    private static Properties plant() {
        return base().strength(0F, 0F).noCollission().noOcclusion();
    }

    private static void add(String id, Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register(id, factory);
        PLANTS.put(id, block);
        ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    public static Block block(String id) {
        return PLANTS.get(id).get();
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
        bus.addListener(PlantsRegistration::creative);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, CONFIG.build(), "hbm-plants.toml");
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        for (RegistryObject<Item> item : ITEMS.getEntries()) {
            String id = item.getId().getPath();
            if (id.startsWith("mush_block")) continue;
            if (event.getTabKey() == (id.startsWith("plant_item") ? CreativeModeTabs.INGREDIENTS : CreativeModeTabs.NATURAL_BLOCKS)) {
                event.accept(item.get());
            }
        }
    }
}
