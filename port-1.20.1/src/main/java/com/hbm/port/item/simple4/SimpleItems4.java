package com.hbm.port.item.simple4;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.item.kits.InfiniteFluidItem;
import com.hbm.port.item.loot2.HotItem;
import com.hbm.port.sound.HbmSounds;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.RecordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.Nullable;

/**
 * Fourth batch of small survival items of the original {@code ModItems}:
 * <ul>
 *   <li>{@code chlorine_pinwheel} ({@code ItemInfiniteFluid(CHLORINE, 1, 2)}), the centrepiece of the
 *       {@code vent_chlorine_seal} recipe;</li>
 *   <li>{@code ingot_steel_dusted} ({@code ItemHotDusted(200)}): the original uses the damage value 0..9 as the
 *       number of times the ingot was forged, the port flattens it into {@code ingot_steel_dusted} and
 *       {@code ingot_steel_dusted_1..9}, each hot for {@code 200 - 10 * forged} ticks;</li>
 *   <li>the three {@code ItemModRecord} discs {@code record_lc/ss/vc};</li>
 *   <li>{@code chemistry_set} (100 uses) and {@code chemistry_set_boron} ({@code ItemCraftingDegradation}), which
 *       stay in the crafting grid and lose one durability per craft;</li>
 *   <li>{@code containment_box} ({@code ItemLeadBox}, see {@link ContainmentBox}).</li>
 * </ul>
 */
public final class SimpleItems4 {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, HbmPort.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, HbmPort.MOD_ID);
    private static final Map<String, RegistryObject<Item>> ITEM_MAP = new LinkedHashMap<>();
    private static boolean registered;

    public static final int DUSTED_BASE_HEAT = 200;
    public static final int DUSTED_LEVELS = 10;

    public static final RegistryObject<MenuType<ContainmentBox.Menu>> CONTAINMENT_MENU =
            MENUS.register("containment_box", () -> IForgeMenuType.create(ContainmentBox.Menu::new));

    static {
        add("chlorine_pinwheel", () -> new InfiniteFluidItem(HbmFluids.CHLORINE, 1, 2, new Item.Properties()));
        for (int forged = 0; forged < DUSTED_LEVELS; forged++) {
            add(dustedId(forged), dusted(forged));
        }
        add("chemistry_set", () -> new ChemistrySetItem(100));
        add("chemistry_set_boron", () -> new ChemistrySetItem(0));
        add("containment_box", ContainmentBox.Box::new);
        // 1.20.1 jukebox lengths: the real length of each ogg in ticks.
        add("record_lc", () -> record(13, () -> HbmSounds.get("music.recordLambdaCore"), 104.54D));
        add("record_ss", () -> record(14, () -> HbmSounds.get("music.recordSectorSweep"), 166.50D));
        add("record_vc", () -> record(15, () -> HbmSounds.get("music.recordVortalCombat"), 194.72D));
    }

    private SimpleItems4() { }

    private static RecordItem record(int comparator, Supplier<SoundEvent> sound, double seconds) {
        return new HbmRecordItem(comparator, sound, (int) (seconds * 20));
    }

    /** {@code ItemModRecord}: every disc is just called after the vanilla disc, the tooltip names the track. */
    public static final class HbmRecordItem extends RecordItem {
        public HbmRecordItem(int comparator, Supplier<SoundEvent> sound, int lengthTicks) {
            super(comparator, sound, new Item.Properties().stacksTo(1).rarity(Rarity.RARE), lengthTicks);
        }

        @Override
        public Component getName(ItemStack stack) {
            return Component.translatable("item.minecraft.music_disc_11");
        }
    }

    private static Supplier<Item> dusted(int forged) {
        return () -> new DustedSteelItem(forged);
    }

    public static String dustedId(int forged) {
        return forged == 0 ? "ingot_steel_dusted" : "ingot_steel_dusted_" + forged;
    }

    private static void add(String id, Supplier<Item> factory) {
        ITEM_MAP.put(id, ITEMS.register(id, factory));
    }

    public static synchronized void register(IEventBus modBus) {
        if (registered) return;
        registered = true;
        ITEMS.register(modBus);
        MENUS.register(modBus);
        modBus.addListener(SimpleItems4::addCreativeItems);
    }

    @Nullable
    public static Item item(String id) {
        RegistryObject<Item> object = ITEM_MAP.get(id);
        return object == null ? null : object.get();
    }

    public static List<String> ids() {
        return List.copyOf(ITEM_MAP.keySet());
    }

    private static void addCreativeItems(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ITEM_MAP.get("chlorine_pinwheel"));
            event.accept(ITEM_MAP.get("ingot_steel_dusted"));
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            for (String id : List.of("chemistry_set", "chemistry_set_boron", "containment_box", "record_lc", "record_ss",
                    "record_vc")) {
                event.accept(ITEM_MAP.get(id));
            }
        }
    }

    /** {@code ItemHotDusted}: a hot ingot whose heat window shrinks by 10 ticks per forging. */
    public static final class DustedSteelItem extends HotItem {
        private final int forged;

        public DustedSteelItem(int forged) {
            super(DUSTED_BASE_HEAT - forged * 10);
            this.forged = forged;
        }

        public int forged() {
            return this.forged;
        }

        @Override
        public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
            tooltip.add(Component.translatable("item.hbm.hot_dusted.forged", this.forged));
        }
    }

    /**
     * {@code ItemCraftingDegradation}: stays in the grid after a craft. The wooden original adds one damage per
     * craft and never breaks the stack; the port removes the set after its last use. The boron set (durability 0)
     * comes back unchanged.
     */
    public static final class ChemistrySetItem extends Item {
        private final int uses;

        public ChemistrySetItem(int uses) {
            super(uses > 0 ? new Item.Properties().stacksTo(1).durability(uses) : new Item.Properties().stacksTo(1));
            this.uses = uses;
        }

        @Override
        public boolean hasCraftingRemainingItem(ItemStack stack) {
            return true;
        }

        @Override
        public ItemStack getCraftingRemainingItem(ItemStack stack) {
            ItemStack copy = stack.copy();
            if (this.uses <= 0) return copy;
            copy.setDamageValue(copy.getDamageValue() + 1);
            return copy.getDamageValue() >= this.uses ? ItemStack.EMPTY : copy;
        }

        @Override
        public boolean isRepairable(ItemStack stack) {
            return false;
        }
    }
}
