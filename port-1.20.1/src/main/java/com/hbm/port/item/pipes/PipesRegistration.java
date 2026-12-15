package com.hbm.port.item.pipes;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
 * The autogen pipe items of {@code ModItems.pipe} ({@code MaterialShapes.PIPE}).
 *
 * <p>1.7.10 packed all seven materials into one metadata item sharing {@code pipe.png},
 * remapped from white/{@code 0x505050} to the material's solid colours and then tinted
 * with its molten colour. The port follows its {@code <shape>_<material>} convention
 * (here {@code pipes_<material>}, after the existing {@code pipes_steel}): one plain
 * item per missing material, sharing the byte-identical original {@code pipe.png}
 * sprite with the material's {@code moltenColor} tint, as the welded plate slice does.
 * Steel is not re-registered; its deprecated {@code pipes_steel} item keeps its own
 * sprite and stays untinted here. Items sit in the ingredients tab, the port's closest
 * equivalent of the original parts tab.</p>
 *
 * <p>{@code HbmPort} is not edited: this class self-registers from
 * {@link FMLConstructModEvent} and also exposes {@link #register(IEventBus)}; the
 * {@code registered} guard makes a second call harmless. Forge tags live in
 * {@code data/forge/tags/items/pipes/*.json}.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class PipesRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static final List<TintDef> TINTS = new ArrayList<>();
    private static boolean registered;

    private record TintDef(RegistryObject<Item> item, int colour) { }

    static {
        for (PipeMaterial material : PipeMaterial.values()) {
            if (!material.registeredHere()) continue;
            RegistryObject<Item> item = ITEMS.register(material.id(), () -> new Item(new Item.Properties()));
            ITEM_MAP.put(material.id(), item);
            TINTS.add(new TintDef(item, material.moltenColor()));
        }
    }

    private PipesRegistration() { }

    /** Self-registration for this isolated worktree; the merge call is covered by the guard. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    /** Registers the pipe items on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(PipesRegistration::addCreativeItems);
    }

    /** The item for a pipe id, or {@code null} outside this family. Steel resolves to the existing item. */
    public static Item item(String id) {
        RegistryObject<Item> item = ITEM_MAP.get(id);
        if (item != null) return item.get();
        if (PipeMaterial.STEEL.id().equals(id)) {
            return BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, id));
        }
        return null;
    }

    public static Item item(PipeMaterial material) { return item(material.id()); }

    /** Item colour of the shared pipe sprite, mirroring {@code ItemAutogen}. */
    public static int tint(ItemStack stack, int layer) {
        if (stack.isEmpty()) return 0xFFFFFF;
        for (TintDef tint : TINTS) {
            if (tint.item().get() == stack.getItem()) return tint.colour();
        }
        return 0xFFFFFF;
    }

    public static Item[] colourItems() {
        Item[] items = new Item[TINTS.size()];
        for (int i = 0; i < TINTS.size(); i++) items[i] = TINTS.get(i).item().get();
        return items;
    }

    /** Everything this slice contributes to the creative screen; the game tests read this. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : ITEM_MAP.values()) items.add(item.get());
        return items;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) creativeItems().forEach(event::accept);
    }
}
