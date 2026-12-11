package com.hbm.port.material.parts2;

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
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Second batch of the 1.7.10 autogen parts: bolts, cast plates, shells, the gold wires, the gold coils and
 * the four simple machine parts {@code crt_display}, {@code centrifuge_element}, {@code turbine_titanium}
 * and the titanium turbine blade.
 *
 * <p>The 1.7.10 mod packed these shapes into a handful of metadata items ({@code ModItems.bolt},
 * {@code plate_cast}, {@code shell}, {@code wire_fine}, {@code wire_dense}); the port keeps the existing
 * {@code <shape>_<material>} convention and registers one plain item per material and shape. Every item
 * keeps the original stack size of 64 and sits in the ingredients tab, the closest equivalent of the
 * original parts tab.</p>
 *
 * <p>Tint values mirror {@code ItemAutogen.getColorFromItemStack}: a generated sprite is multiplied by the
 * material's {@code moltenColor}, while a shipped override sprite stays white. {@code wire_fine_gold} uses
 * the original {@code wire_gold} override and is untinted; {@code wire_dense_gold} keeps the port's baked
 * remap sprite and the gold {@code moltenColor}, exactly like the other dense wires. The bolts, cast plates
 * and shells use one shared grey sprite plus the material tint, as specified for this slice.</p>
 *
 * <p>{@link #register(IEventBus)} stays idempotent because the integrator's {@code HbmPort} wiring is
 * applied on top of {@link Parts2Bootstrap}.</p>
 */
public final class Parts2Registration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static final List<TintDef> TINTS = new ArrayList<>();
    /** {@code Mats.MAT_GOLD.moltenColor}. */
    private static final int GOLD_MOLTEN = 0xE8D754;
    private static final String[] COMPONENTS = {
            "coil_gold", "coil_gold_torus", "crt_display", "centrifuge_element", "turbine_titanium"};
    private static boolean registered;

    private record TintDef(RegistryObject<Item> item, int colour) { }

    static {
        for (BoltMaterial material : BoltMaterial.values()) registerTinted(material.id(), material.moltenColor());
        for (CastPlateMaterial material : CastPlateMaterial.values()) registerTinted(material.id(), material.moltenColor());
        for (ShellMaterial material : ShellMaterial.values()) registerTinted(material.id(), material.moltenColor());
        register("wire_fine_gold"); // original wire_gold override texture, ItemAutogen leaves overrides white
        registerTinted("wire_dense_gold", GOLD_MOLTEN);
        for (String name : COMPONENTS) register(name);
    }

    private Parts2Registration() { }

    /** Registers the slice on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(Parts2Registration::addCreativeItems);
    }

    private static void register(String name) {
        ITEM_MAP.put(name, ITEMS.register(name, () -> new Item(new Item.Properties())));
    }

    private static void registerTinted(String name, int colour) {
        RegistryObject<Item> item = ITEMS.register(name, () -> new Item(new Item.Properties()));
        ITEM_MAP.put(name, item);
        TINTS.add(new TintDef(item, colour));
    }

    public static Item item(String name) {
        RegistryObject<Item> item = ITEM_MAP.get(name);
        return item == null ? null : item.get();
    }

    /** Item colour of the shared sprites, mirroring the original {@code ItemAutogen} tint. */
    public static int tint(ItemStack stack, int layer) {
        if (stack.isEmpty()) return 0xFFFFFF;
        for (TintDef tint : TINTS) {
            if (tint.item().get() == stack.getItem()) return tint.colour();
        }
        return 0xFFFFFF;
    }

    public static Item[] colourItems() {
        Item[] items = new Item[ITEM_MAP.size()];
        int index = 0;
        for (RegistryObject<Item> item : ITEM_MAP.values()) items[index++] = item.get();
        return items;
    }

    /** Everything this slice contributes to the creative screen. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : ITEM_MAP.values()) items.add(item.get());
        return items;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) creativeItems().forEach(event::accept);
    }
}
