package com.hbm.port.item.exotic;

import com.hbm.port.HbmPort;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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
 * Registration of the exotic autogen wires and specialty cast/welded plates: the shapes of
 * {@code ModItems.wire_fine}, {@code wire_dense}, {@code plate_cast} and {@code plate_welded}
 * for the materials in {@link ExoticMaterial} that the basic parts/welded slices left out
 * (4 fine wires, 8 dense wires, 15 cast plates, 5 welded plates; 32 items in total).
 *
 * <p>Every item keeps the original stack size of 64, sits in the ingredients tab (the port
 * equivalent of the original parts tab) and follows the existing {@code <shape>_<material>}
 * naming and Forge tags ({@code forge:wires/fine|dense/<mat>}, {@code forge:plates/cast_<mat>},
 * {@code forge:plates/welded/<mat>}). Tinting mirrors {@code ItemAutogen}: generated sprites
 * (all dense wires, zirconium fine wire, every cast and welded plate) are multiplied by the
 * material's {@code moltenColor}, while the shipped fine-wire overrides (carbon, schrabidium,
 * magnetized tungsten) stay white. Basic materials stay in their original registrations; this
 * slice registers only the missing exotic items, so their creative counts do not change.</p>
 *
 * <p>{@code HbmPort} is merge-owned and is not edited: this class self-registers from
 * {@link FMLConstructModEvent} through {@code @Mod.EventBusSubscriber} and also exposes
 * {@link #register(IEventBus)}; the {@code registered} guard makes a second call harmless.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ExoticRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static final List<TintDef> TINTS = new ArrayList<>();
    private static boolean registered;

    private record TintDef(RegistryObject<Item> item, int colour) { }

    static {
        for (ExoticMaterial material : ExoticMaterial.values()) {
            if (material.fine()) register(material.fineId(), material.fineTinted() ? material.moltenColor() : null);
            if (material.dense()) register(material.denseId(), material.moltenColor());
            if (material.cast()) register(material.castId(), material.moltenColor());
            if (material.welded()) register(material.weldedId(), material.moltenColor());
        }
    }

    private ExoticRegistration() { }

    private static void register(String id, Integer tint) {
        RegistryObject<Item> item = ITEMS.register(id, () -> new Item(new Item.Properties()));
        ITEM_MAP.put(id, item);
        if (tint != null) TINTS.add(new TintDef(item, tint));
    }

    /** Self-registration for this isolated worktree; the merge call is covered by the guard. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    /** Registers the exotic items on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(ExoticRegistration::addCreativeItems);
    }

    /** The item for an exotic id, or {@code null} outside this family. */
    public static Item item(String id) {
        RegistryObject<Item> item = ITEM_MAP.get(id);
        return item == null ? null : item.get();
    }

    /** Item colour of the generated sprites, mirroring {@code ItemAutogen.getColorFromItemStack}. */
    public static int tint(ItemStack stack, int layer) {
        if (stack.isEmpty()) return 0xFFFFFF;
        for (TintDef tint : TINTS) {
            if (tint.item().get() == stack.getItem()) return tint.colour();
        }
        return 0xFFFFFF;
    }

    /** The tinted items handed to the client colour handler (override sprites stay white). */
    public static Item[] colourItems() {
        Item[] items = new Item[TINTS.size()];
        for (int i = 0; i < TINTS.size(); i++) items[i] = TINTS.get(i).item().get();
        return items;
    }

    /** All exotic item ids in registration order (material order, then fine/dense/cast/welded). */
    public static List<String> ids() { return List.copyOf(ITEM_MAP.keySet()); }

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
