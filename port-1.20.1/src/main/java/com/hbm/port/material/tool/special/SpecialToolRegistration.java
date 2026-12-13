package com.hbm.port.material.tool.special;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registration of the seven specialty tool items from {@code ModItems.initializeItem()}.
 *
 * <p>Ids, textures and original values:</p>
 * <table>
 *   <tr><th>id</th><th>class</th><th>durability</th></tr>
 *   <tr><td>{@code screwdriver}</td><td>{@code ItemTooling(SCREWDRIVER, 100)}</td><td>100</td></tr>
 *   <tr><td>{@code screwdriver_desh}</td><td>{@code ItemTooling(SCREWDRIVER, 0)}</td><td>0</td></tr>
 *   <tr><td>{@code hand_drill}</td><td>{@code ItemTooling(HAND_DRILL, 100)}</td><td>100</td></tr>
 *   <tr><td>{@code hand_drill_desh}</td><td>{@code ItemTooling(HAND_DRILL, 0)}</td><td>0</td></tr>
 *   <tr><td>{@code blowtorch}</td><td>{@code ItemBlowtorch}</td><td>none, 4,000 mB gas</td></tr>
 *   <tr><td>{@code acetylene_torch}</td><td>{@code ItemBlowtorch} (welding torch)</td><td>none, 8,000 + 16,000 mB</td></tr>
 *   <tr><td>{@code chainsaw}</td><td>{@code ItemChainsaw}</td><td>1 nominal, 5,000 mB fuel</td></tr>
 * </table>
 *
 * <p>{@code ToolRegistration.register} chains into this class, so HbmPort does not have to be
 * edited (the same merge point the other sub-slices use). The two test-only blocks are registered on
 * the same bus; they have no item form and no creative entry.</p>
 */
public final class SpecialToolRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static final Map<String, RegistryObject<Block>> BLOCK_MAP = new LinkedHashMap<>();
    private static boolean registered;

    static {
        tool("screwdriver", SpecialToolType.SCREWDRIVER, 100);
        tool("screwdriver_desh", SpecialToolType.SCREWDRIVER, 0);
        tool("hand_drill", SpecialToolType.HAND_DRILL, 100);
        tool("hand_drill_desh", SpecialToolType.HAND_DRILL, 0);
        ITEM_MAP.put("blowtorch", ITEMS.register("blowtorch", () -> torch(new BlowtorchItem(false))));
        ITEM_MAP.put("acetylene_torch", ITEMS.register("acetylene_torch", () -> torch(new BlowtorchItem(true))));
        ITEM_MAP.put("chainsaw", ITEMS.register("chainsaw", ChainsawItem::new));

        block("special_tool_test_drillable", () -> new SpecialToolTestContent.DrillableBlock(
                BlockBehaviour.Properties.of().strength(1.0F).noLootTable()));
        block("special_tool_test_repairable", () -> new SpecialToolTestContent.RepairableBlock(
                BlockBehaviour.Properties.of().strength(1.0F).noLootTable()));
    }

    private SpecialToolRegistration() { }

    private static void tool(String name, SpecialToolType type, int durability) {
        ITEM_MAP.put(name, ITEMS.register(name, () -> {
            SpecialToolItem item = new SpecialToolItem(type, durability);
            type.register(item);
            return item;
        }));
    }

    private static void block(String name, Supplier<Block> factory) {
        BLOCK_MAP.put(name, BLOCKS.register(name, factory));
    }

    /** {@code ItemBlowtorch}'s constructor: {@code ToolType.TORCH.register(new ItemStack(this))}. */
    private static BlowtorchItem torch(BlowtorchItem item) {
        SpecialToolType.TORCH.register(item);
        return item;
    }

    /** Registers the items, the test blocks and the creative-tab listener on the mod bus. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        BLOCKS.register(modBus);
        modBus.addListener(SpecialToolRegistration::addCreativeItems);
    }

    public static Item item(String name) {
        RegistryObject<Item> item = ITEM_MAP.get(name);
        return item == null ? null : item.get();
    }

    public static Block block(String name) {
        RegistryObject<Block> block = BLOCK_MAP.get(name);
        return block == null ? null : block.get();
    }

    /** Everything this slice contributes to the creative tabs. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : ITEM_MAP.values()) items.add(item.get());
        return items;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            for (RegistryObject<Item> item : ITEM_MAP.values()) event.accept(item);
        }
    }
}
