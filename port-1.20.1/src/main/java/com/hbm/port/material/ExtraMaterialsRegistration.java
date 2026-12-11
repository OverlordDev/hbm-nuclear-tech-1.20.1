package com.hbm.port.material;

import com.hbm.port.HbmPort;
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
 * Niobium, tantalum and bismuth materials from ModItems/ModBlocks/MineralRecipes, plus the gold
 * plate and gold powder from ModItems.
 *
 * <p>The original only has ingot, nugget and powder for niobium and tantalum, so no billet, plate
 * or ore is registered for them; {@code plate_niobium} and friends stay absent on purpose. Bismuth
 * additionally has a billet and a compound plate, exactly like 1.7.10.</p>
 *
 * <p>HbmPort does not call this class yet. It is a {@link Mod.EventBusSubscriber} so Forge loads it
 * while the mod container is built; the static initializer then binds the deferred registers before
 * the registry events fire. {@link #register(IEventBus)} is idempotent, so wiring it into HbmPort
 * later is safe.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ExtraMaterialsRegistration {
    /** ModItems ingots, nuggets, powders, the bismuth billet/plate and the gold plate/powder. */
    public static final String[] ITEM_NAMES = {
            "ingot_niobium", "nugget_niobium", "powder_niobium",
            "ingot_tantalium", "nugget_tantalium", "powder_tantalium",
            "ingot_bismuth", "nugget_bismuth", "powder_bismuth", "billet_bismuth", "plate_bismuth",
            "plate_gold", "powder_gold"};
    /** ModBlocks metal blocks: material iron, metal sound, hardness 5, resistance 50 (bismuth 90). */
    public static final String[] BLOCK_NAMES = {"block_niobium", "block_tantalium", "block_bismuth"};
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static final Map<String, RegistryObject<Block>> BLOCK_MAP = new LinkedHashMap<>();
    private static final Map<String, RegistryObject<Item>> BLOCK_ITEM_MAP = new LinkedHashMap<>();
    private static boolean registered;

    static {
        for (String name : ITEM_NAMES) {
            ITEM_MAP.put(name, ITEMS.register(name, () -> new Item(new Item.Properties())));
        }
        for (String name : BLOCK_NAMES) {
            float resistance = name.equals("block_bismuth") ? 90.0F : 50.0F;
            RegistryObject<Block> block = BLOCKS.register(name, () -> new Block(BlockBehaviour.Properties.of()
                    .strength(5.0F, resistance).sound(SoundType.METAL).requiresCorrectToolForDrops()));
            BLOCK_MAP.put(name, block);
            BLOCK_ITEM_MAP.put(name, ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        }
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    private ExtraMaterialsRegistration() { }

    public static Item item(String name) {
        RegistryObject<Item> item = ITEM_MAP.get(name);
        if (item == null) item = BLOCK_ITEM_MAP.get(name);
        return item == null ? null : item.get();
    }

    public static Block block(String name) {
        RegistryObject<Block> block = BLOCK_MAP.get(name);
        return block == null ? null : block.get();
    }

    /** Registers everything on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        modBus.addListener(ExtraMaterialsRegistration::addCreativeItems);
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) ITEM_MAP.values().forEach(event::accept);
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) BLOCK_ITEM_MAP.values().forEach(event::accept);
    }
}
