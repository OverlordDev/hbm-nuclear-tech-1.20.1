package com.hbm.port.item.exp;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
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
 * Registration of the expensive-mode items, singularities, orbital assembly parts, legendary
 * parts, the blueprint folder and the fortune upgrades (24 items) that blocked the assembly,
 * precision-assembler, plasma-forge, soldering and crafting recipes ported by the exp1 slice.
 *
 * <p>The originals are the metadata items {@code ModItems.item_expensive}
 * ({@code ItemEnums.EnumExpensiveType}), {@code ModItems.singularity}
 * ({@code ItemSingularity.EnumSingularityType}), {@code ModItems.orbital_assembly}
 * ({@code ItemOrbitalAssembly.EnumOrbitalAssembly}), {@code ModItems.parts_legendary}
 * ({@code ItemEnums.EnumLegendaryType}), {@code ModItems.blueprint_folder} (subtypes 0/1/2) and
 * {@code ModItems.upgrade_fortune_1/2/3} ({@code ItemMachineUpgrade} with
 * {@code UpgradeType.FORTUNE}). The port flattens every subtype to its own item id, following
 * the partsauto/exotic precedent. {@code blueprint_folder} subtype 1 already exists in the port
 * as {@code blueprint_folder_discover} (geology slice) and subtype 2 as
 * {@code blueprint_folder_secret} (stones slice), so only subtype 0 is registered here.</p>
 *
 * <p>Self-registration for this isolated worktree runs from {@link FMLConstructModEvent};
 * {@link HbmPort} can also call {@link #register(IEventBus)} and the guard makes it a no-op.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ExpRegistration {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static boolean registered;

    private ExpRegistration() { }

    static {
        // EnumExpensiveType order; stack 64 (ItemEnumMulti default), red tooltip line.
        for (String variant : List.of("steel_plating", "heavy_frame", "circuit", "lead_plating",
                "ferro_plating", "computer", "bronze_tubes", "plastic", "gold_dust",
                "degenerate_matter", "cmb_tubes")) {
            register("item_expensive_" + variant, () -> new ExpensiveItem(new Item.Properties()));
        }
        // EnumSingularityType order; stack 1 with nuclear_waste remainder.
        for (String variant : List.of("proto", "standard", "bhole", "spark")) {
            register("singularity_" + variant, () -> new SingularityItem(new Item.Properties().stacksTo(1)));
        }
        // EnumOrbitalAssembly order; stack 64, shared orbital_assembly sprite.
        for (String variant : List.of("crystal_circuit", "singularity")) {
            register("orbital_assembly_" + variant, () -> new Item(new Item.Properties()));
        }
        // EnumLegendaryType order; stack 64, one shared lang name in the original.
        for (int tier = 1; tier <= 3; tier++) {
            String id = "parts_legendary_tier" + tier;
            register(id, () -> new Item(new Item.Properties()));
        }
        // ItemBlueprintFolder subtype 0; stack 1. Subtypes 1/2 already exist port-side.
        register("blueprint_folder", () -> new Item(new Item.Properties().stacksTo(1)));
        // ItemMachineUpgrade(FORTUNE, tier); stack 1.
        for (int tier = 1; tier <= 3; tier++) {
            int t = tier;
            register("upgrade_fortune_" + tier, () -> new MachineUpgradeItem(
                    new Item.Properties().stacksTo(1), MachineUpgradeItem.UpgradeType.FORTUNE, t));
        }
    }

    private static void register(String id, java.util.function.Supplier<? extends Item> supplier) {
        ITEM_MAP.put(id, ITEMS.register(id, supplier));
    }

    /** Self-registration for this isolated worktree; the merge call is covered by the guard. */
    @SubscribeEvent
    public static void onConstruct(FMLConstructModEvent event) {
        register(FMLJavaModLoadingContext.get().getModEventBus());
    }

    /** Registers the exp1 items on the mod bus. Safe to call more than once. */
    public static void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        modBus.addListener(ExpRegistration::addCreativeItems);
    }

    /** The item for an exp1 id, or {@code null} outside this family. */
    public static Item item(String id) {
        RegistryObject<Item> item = ITEM_MAP.get(id);
        return item == null ? null : item.get();
    }

    /** All exp1 item ids in registration order. */
    public static List<String> ids() {
        return List.copyOf(ITEM_MAP.keySet());
    }

    /** Everything this slice contributes to the creative screen, in registration order. */
    public static List<Item> creativeItems() {
        List<Item> items = new ArrayList<>();
        for (RegistryObject<Item> item : ITEM_MAP.values()) items.add(item.get());
        return items;
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) creativeItems().forEach(event::accept);
    }
}
