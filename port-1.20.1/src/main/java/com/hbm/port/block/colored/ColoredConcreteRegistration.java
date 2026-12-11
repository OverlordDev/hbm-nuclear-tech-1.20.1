package com.hbm.port.block.colored;

import com.hbm.port.HbmPort;
import com.hbm.port.block.deco.NoSpawnBlock;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Port of com.hbm.blocks.generic.BlockConcreteColored. The original kept all 16 colors as
 * metadata values of one block with a custom ItemBlock; 1.20.1 needs one block and item per
 * color, so each metadata value becomes {@code concrete_colored_<color>}. The order is the
 * original metadata order: metadata i used the dye name at {@code ~i & 15}, which starts at
 * white and ends at black. Hardness and blast resistance are copied from the ModBlocks entry.
 *
 * <p>The class subscribes itself to the mod bus so the registration is installed without
 * touching {@code HbmPort}; {@link #register(IEventBus)} stays available for the usual explicit
 * call style used by the other port packages.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ColoredConcreteRegistration {
    /** Original metadata order, metadata 0 (white) through metadata 15 (black). */
    public static final String[] COLORS = {
            "white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
            "silver", "cyan", "purple", "blue", "brown", "green", "red", "black"
    };

    /** Original legacy lang key fragment per color order, including the camelCase lightBlue. */
    public static final String[] LANG_KEYS = {
            "white", "orange", "magenta", "lightBlue", "yellow", "lime", "pink", "gray",
            "silver", "cyan", "purple", "blue", "brown", "green", "red", "black"
    };

    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Block>> BLOCKS_BY_COLOR = new LinkedHashMap<>();
    private static boolean registered;

    static {
        for (String color : COLORS) {
            String name = "concrete_colored_" + color;
            RegistryObject<Block> block = BLOCKS.register(name, () -> new NoSpawnBlock(stone(15.0F, 140.0F)));
            ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
            BLOCKS_BY_COLOR.put(color, block);
        }
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    private ColoredConcreteRegistration() { }

    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(ColoredConcreteRegistration::addCreativeItems);
    }

    public static RegistryObject<Block> block(String color) {
        RegistryObject<Block> block = BLOCKS_BY_COLOR.get(color);
        if (block == null) throw new IllegalArgumentException("Unknown colored concrete: " + color);
        return block;
    }

    private static BlockBehaviour.Properties stone(float hardness, float resistance) {
        return BlockBehaviour.Properties.of().strength(hardness, resistance).sound(SoundType.STONE).requiresCorrectToolForDrops();
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.BUILDING_BLOCKS) return;
        for (RegistryObject<Block> block : BLOCKS_BY_COLOR.values()) event.accept(block);
    }
}
