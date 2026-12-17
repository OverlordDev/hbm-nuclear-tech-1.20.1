package com.hbm.port.creative;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * The nine creative tabs of the original mod ({@code MainRegistry.partsTab} and friends).
 *
 * <p>The port's slices add their items to the vanilla tabs. A late listener on every vanilla tab takes the hbm entries
 * out again and keeps them, and each NTM tab then shows its share, ordered like the original item registration.
 * Which tab an item belongs to comes from {@code assets/hbm/creative_tabs.json}, generated from the original
 * {@code setCreativeTab} calls; items without an entry keep the home their vanilla tab implies.</p>
 */
public final class NtmCreativeTabs {
    /** The original tabs in the order they were created. */
    public enum Tab {
        PARTS("Parts", "tabParts", "ingot_uranium"),
        CONTROL("Control", "tabControl", "pellet_rtg"),
        TEMPLATE("Template", "tabTemplate", "blueprints"),
        BLOCK("Block", "tabBlocks", "ore_uranium"),
        MACHINE("Machine", "tabMachine", "pwr_controller"),
        NUKE("Nuke", "tabNuke", "nuke_man"),
        MISSILE("Missile", "tabMissile", "missile_nuclear"),
        WEAPON("Weapon", "tabWeapon", "gun_greasegun"),
        CONSUMABLE("Consumable", "tabConsumable", "bottle_nuka");

        final String key;
        final String langKey;
        final String icon;

        Tab(String key, String langKey, String icon) {
            this.key = key;
            this.langKey = langKey;
            this.icon = icon;
        }

        public String id() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    private record Entry(ItemStack stack, CreativeModeTab.TabVisibility visibility) { }

    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, HbmPort.MOD_ID);
    private static final Map<Tab, RegistryObject<CreativeModeTab>> REGISTERED = new EnumMap<>(Tab.class);
    private static final Map<Tab, List<Entry>> STASH = new EnumMap<>(Tab.class);
    private static final Map<String, Tab> HOME = new HashMap<>();
    private static final Map<String, Integer> ORDER = new HashMap<>();
    private static boolean registered;

    private static final List<ResourceKey<CreativeModeTab>> VANILLA = List.of(CreativeModeTabs.BUILDING_BLOCKS, CreativeModeTabs.COLORED_BLOCKS,
            CreativeModeTabs.NATURAL_BLOCKS, CreativeModeTabs.FUNCTIONAL_BLOCKS, CreativeModeTabs.REDSTONE_BLOCKS,
            CreativeModeTabs.TOOLS_AND_UTILITIES, CreativeModeTabs.COMBAT, CreativeModeTabs.FOOD_AND_DRINKS,
            CreativeModeTabs.INGREDIENTS, CreativeModeTabs.SPAWN_EGGS);
    private static CreativeModeTab.ItemDisplayParameters collectedFor;

    private NtmCreativeTabs() { }

    /**
     * Gathers the mod's entries without caring in which order the tabs are built: every vanilla category tab gets a
     * private copy of its build event, which the strip listener below turns into the stash.
     */
    private static synchronized void collect(CreativeModeTab.ItemDisplayParameters parameters) {
        if (collectedFor == parameters) return;
        collectedFor = parameters;
        STASH.clear();
        for (ResourceKey<CreativeModeTab> key : VANILLA) {
            CreativeModeTab vanilla = net.minecraft.core.registries.BuiltInRegistries.CREATIVE_MODE_TAB.get(key);
            if (vanilla == null) continue;
            net.minecraftforge.fml.ModLoader.get().postEvent(new BuildCreativeModeTabContentsEvent(vanilla, key, parameters,
                    new net.minecraftforge.common.util.MutableHashedLinkedMap<>()));
        }
    }

    public static synchronized void register(IEventBus bus) {
        if (registered) return;
        registered = true;
        loadMap();
        List<ResourceKey<CreativeModeTab>> after = new ArrayList<>(VANILLA);
        for (Tab tab : Tab.values()) {
            ResourceKey<CreativeModeTab>[] previous = after.toArray(new ResourceKey[0]);
            RegistryObject<CreativeModeTab> object = TABS.register(tab.id(), () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + tab.langKey))
                    .icon(() -> icon(tab))
                    .withTabsBefore(previous)
                    .displayItems((parameters, output) -> {
                        collect(parameters);
                        List<Entry> entries = new ArrayList<>(STASH.getOrDefault(tab, List.of()));
                        entries.sort(Comparator.<Entry>comparingInt(e -> order(e.stack()))
                                .thenComparing(e -> id(e.stack())));
                        for (Entry entry : entries) output.accept(entry.stack(), entry.visibility());
                    })
                    .build());
            REGISTERED.put(tab, object);
            after = new ArrayList<>(List.of(ResourceKey.create(Registries.CREATIVE_MODE_TAB, new ResourceLocation(HbmPort.MOD_ID, tab.id()))));
        }
        TABS.register(bus);
        bus.addListener(EventPriority.LOWEST, NtmCreativeTabs::onBuild);
    }

    public static CreativeModeTab tab(Tab tab) {
        return REGISTERED.get(tab).get();
    }

    private static ItemStack icon(Tab tab) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, tab.icon));
        if (item != null && item != Items.AIR) return new ItemStack(item);
        for (Entry entry : STASH.getOrDefault(tab, List.of())) return entry.stack();
        return new ItemStack(Items.BARRIER);
    }

    private static String id(ItemStack stack) {
        return ForgeRegistries.ITEMS.getKey(stack.getItem()).getPath();
    }

    private static int order(ItemStack stack) {
        return ORDER.getOrDefault(id(stack), Integer.MAX_VALUE);
    }

    /** Where an item lives: the generated table, else the home its vanilla tab implies. */
    public static Tab homeOf(String id, ResourceKey<CreativeModeTab> vanilla) {
        Tab tab = HOME.get(id);
        if (tab != null) return tab;
        if (vanilla == CreativeModeTabs.BUILDING_BLOCKS || vanilla == CreativeModeTabs.NATURAL_BLOCKS
                || vanilla == CreativeModeTabs.COLORED_BLOCKS) return Tab.BLOCK;
        if (vanilla == CreativeModeTabs.FUNCTIONAL_BLOCKS || vanilla == CreativeModeTabs.REDSTONE_BLOCKS) return Tab.MACHINE;
        if (vanilla == CreativeModeTabs.COMBAT) return Tab.WEAPON;
        if (vanilla == CreativeModeTabs.INGREDIENTS) return Tab.PARTS;
        return Tab.CONSUMABLE;
    }

    private static synchronized void onBuild(BuildCreativeModeTabContentsEvent event) {
        ResourceKey<CreativeModeTab> key = event.getTabKey();
        if (key.location().getNamespace().equals(HbmPort.MOD_ID) || key == CreativeModeTabs.SEARCH
                || key == CreativeModeTabs.HOTBAR || key == CreativeModeTabs.OP_BLOCKS || key == CreativeModeTabs.INVENTORY) return;
        List<Entry> taken = new ArrayList<>();
        for (Map.Entry<ItemStack, CreativeModeTab.TabVisibility> entry : event.getEntries()) {
            ResourceLocation item = ForgeRegistries.ITEMS.getKey(entry.getKey().getItem());
            if (item != null && item.getNamespace().equals(HbmPort.MOD_ID)) taken.add(new Entry(entry.getKey().copy(), entry.getValue()));
        }
        for (Entry entry : taken) {
            event.getEntries().remove(entry.stack());
            List<Entry> list = STASH.computeIfAbsent(homeOf(id(entry.stack()), key), t -> new ArrayList<>());
            boolean duplicate = false;
            for (Entry existing : list) {
                if (ItemStack.isSameItemSameTags(existing.stack(), entry.stack())) { duplicate = true; break; }
            }
            if (!duplicate) list.add(entry);
        }
    }

    private static void loadMap() {
        try (InputStream in = NtmCreativeTabs.class.getResourceAsStream("/assets/hbm/creative_tabs.json")) {
            if (in == null) return;
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : root.entrySet()) {
                JsonArray value = entry.getValue().getAsJsonArray();
                String name = value.get(0).getAsString();
                for (Tab tab : Tab.values()) {
                    if (tab.key.equalsIgnoreCase(name)) HOME.put(entry.getKey(), tab);
                }
                ORDER.put(entry.getKey(), value.get(1).getAsInt());
            }
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger(NtmCreativeTabs.class).warn("Could not read the creative tab table", e);
        }
    }
}
