package com.hbm.port.item.partsauto;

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
 * The autogen part items still missing from the port: the seven {@code part_generic}
 * variants, the three {@code <material>_mechanism} items and the two remaining shells
 * ({@code shell_weaponsteel}, {@code shell_saturnite}).
 *
 * <p>1.7.10 packed these into three metadata items ({@code ModItems.part_generic},
 * {@code ModItems.part_mechanism}, {@code ModItems.shell}); the port keeps one plain item
 * per variant/material, stack size 64, in the ingredients tab (the closest equivalent of
 * the original parts tab). Generic parts keep their own byte-identical sprites untinted;
 * mechanisms and the new shells share the original greyscale sprites
 * ({@code part_mechanism.png}, {@code shell.png}) tinted with the material
 * {@code moltenColor} through {@link #tint(ItemStack, int)}, mirroring
 * {@code ItemAutogen.getColorFromItemStack} and the shell/pipe slices. The four basic
 * shells ({@code shell_titanium} and friends) already exist in the parts2 slice and are
 * not re-registered; they keep their own tint handler there.</p>
 *
 * <p>Forge tags live in {@code data/forge/tags/items/mechanisms/*.json} (new) and
 * {@code data/forge/tags/items/shells/*.json} (extended with the two new shells).</p>
 *
 * <p>{@code HbmPort} is not edited: this class self-registers from
 * {@link FMLConstructModEvent} and also exposes {@link #register(IEventBus)}; the
 * {@code registered} guard makes a second call harmless. Merge note: add
 * {@code com.hbm.port.item.partsauto.PartsAutoRegistration.register(modBus);} to
 * {@code HbmPort} (the guard makes the automatic call a no-op).</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class PartsAutoRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static final List<TintDef> TINTS = new ArrayList<>();
    private static boolean registered;

    private record TintDef(RegistryObject<Item> item, int colour) { }

    static {
        for (GenericPartType part : GenericPartType.values()) registerPlain(part.id());
        for (MechanismMaterial material : MechanismMaterial.values()) registerTinted(material.id(), material.moltenColor());
        for (AdditionalShellMaterial material : AdditionalShellMaterial.values()) registerTinted(material.id(), material.moltenColor());
    }

    private PartsAutoRegistration() { }

    /** Self-registration for this isolated worktree; the merge call is covered by the guard. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    /** Registers the part items on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(PartsAutoRegistration::addCreativeItems);
    }

    private static void registerPlain(String id) {
        ITEM_MAP.put(id, ITEMS.register(id, () -> new Item(new Item.Properties())));
    }

    private static void registerTinted(String id, int colour) {
        RegistryObject<Item> item = ITEMS.register(id, () -> new Item(new Item.Properties()));
        ITEM_MAP.put(id, item);
        TINTS.add(new TintDef(item, colour));
    }

    /** The item for a part id of this slice, or {@code null} outside it. */
    public static Item item(String id) {
        RegistryObject<Item> item = ITEM_MAP.get(id);
        return item == null ? null : item.get();
    }

    public static Item item(GenericPartType part) { return item(part.id()); }

    public static Item item(MechanismMaterial material) { return item(material.id()); }

    public static Item item(AdditionalShellMaterial material) { return item(material.id()); }

    /** Item colour of the shared mechanism/shell sprites, mirroring {@code ItemAutogen}. */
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
