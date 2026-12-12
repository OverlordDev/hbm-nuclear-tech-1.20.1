package com.hbm.port.material.zirc;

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
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Zirconium materials from {@code ModItems}/{@code ModBlocks}: ingot, nugget, billet, powder and
 * the metal block.
 *
 * <p>1.7.10 registers the four items as plain {@code Item}s; only the nugget uses
 * {@code ItemCustomLore}, which adds no behaviour, so every item is a default {@code Item} here.
 * {@code block_zirconium} is a {@code BlockBeaconable(Material.iron)} with hardness 5.0,
 * resistance 30.0 and the metal step sound, so the port uses the metal sound and the pickaxe and
 * beacon tags.</p>
 *
 * <p>There is no {@code ore_depth_zirconium} and no {@code plate_zirconium}: the port has no
 * depth-rock ore block and the original has no zirconium plate, so neither is registered.</p>
 *
 * <p>HbmPort calls {@link #register(IEventBus)}; the class also self-registers on
 * {@link FMLConstructModEvent} so the material is usable without touching HbmPort. The call is
 * idempotent.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ZirconiumRegistration {
    /** ModItems ingot, nugget, billet and powder. */
    public static final String[] ITEM_NAMES = {
            "ingot_zirconium", "nugget_zirconium", "billet_zirconium", "powder_zirconium"};
    /** ModBlocks block_zirconium: material iron, metal sound, hardness 5, resistance 30. */
    public static final String[] BLOCK_NAMES = {"block_zirconium"};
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
            RegistryObject<Block> block = BLOCKS.register(name, () -> new Block(BlockBehaviour.Properties.of()
                    .strength(5.0F, 30.0F).sound(SoundType.METAL).requiresCorrectToolForDrops()));
            BLOCK_MAP.put(name, block);
            BLOCK_ITEM_MAP.put(name, ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties())));
        }
    }

    private ZirconiumRegistration() { }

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
        modBus.addListener(ZirconiumRegistration::addCreativeItems);
    }

    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) ITEM_MAP.values().forEach(event::accept);
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) BLOCK_ITEM_MAP.values().forEach(event::accept);
    }
}
