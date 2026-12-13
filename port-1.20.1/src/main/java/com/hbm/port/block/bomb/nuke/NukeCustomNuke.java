package com.hbm.port.block.bomb.nuke;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Port of {@code TileEntityNukeCustom}'s component table and level maths.
 *
 * <p>The original kept a {@code HashMap<ComparableStack, CustomNukeEntry>} filled by
 * {@code registerBombItems()}, using the item plus damage value as the key and
 * {@code ComparableStack.makeSingular()} so stack size did not matter. 1.20.1 has no item damage
 * subtypes in this port, so the key is the item itself. Every entry keeps the original type, value
 * and ADD/MULT mode; entries whose item does not exist in this port are absent, which is the same
 * observable behaviour as an item that cannot be inserted ({@code NukeBomb2Registration} documents
 * the missing ones).</p>
 *
 * <p>The original arithmetic is reproduced verbatim, including its quirks: a MULT entry multiplies
 * by {@code value * stackSize} (not raised to a power) and is applied once per occupied slot;
 * {@code nuke} is zeroed below TNT 16, {@code hydro} below nuclear 100, {@code amat} and
 * {@code schrab} below nuclear 50, and {@code euph} requires a non-zero schrabidium level. The
 * {@code get*Adj()} helpers add the lower stages at the original divisors and cap at the original
 * maximum.</p>
 */
public final class NukeCustomNuke {
    public static final int MAX_TNT = 150;
    public static final int MAX_NUKE = 200;
    public static final int MAX_HYDRO = 350;
    public static final int MAX_AMAT = 350;
    public static final int MAX_SCHRAB = 250;
    public static final float MAX_DIRTY = 100F;
    /** {@code TileEntityNukeBalefire.explode()}: its explosion is always 250. */
    public static final int BALEFIRE_RADIUS = 250;

    /** {@code TileEntityNukeCustom.EnumBombType}; the names are the original {@code toString()}. */
    public enum Stage {
        TNT("TNT"), NUKE("Nuclear"), HYDRO("Hydrogen"), AMAT("Antimatter"), DIRTY("Salted"),
        SCHRAB("Schrabidium"), EUPH("Anti Mass");

        private final String name;
        Stage(String name) { this.name = name; }
        @Override public String toString() { return this.name; }
    }

    /** {@code CustomNukeEntry}. */
    public record Entry(Stage type, float value, boolean mult) {
        public Entry(Stage type, float value) { this(type, value, false); }
    }

    /** The seven original fields, as the tile entity exposed them. */
    public record Levels(float tnt, float nuke, float hydro, float amat, float dirty, float schrab,
            float euph) {
        public static final Levels EMPTY = new Levels(0F, 0F, 0F, 0F, 0F, 0F, 0F);

        public int nukeAdj() { return nuke == 0F ? 0 : (int) Math.min(nuke + tnt / 2F, MAX_NUKE); }
        public int hydroAdj() {
            return hydro == 0F ? 0 : (int) Math.min(hydro + nuke / 2F + tnt / 4F, MAX_HYDRO);
        }
        public int amatAdj() {
            return amat == 0F ? 0
                    : (int) Math.min(amat + hydro / 2F + nuke / 4F + tnt / 8F, MAX_AMAT);
        }
        public int schrabAdj() {
            return schrab == 0F ? 0 : (int) Math.min(
                    schrab + amat / 2F + hydro / 4F + nuke / 8F + tnt / 16F, MAX_SCHRAB);
        }
        public int dirtyCap() { return (int) Math.min(dirty, MAX_DIRTY); }
    }

    private static volatile Map<Item, Entry> entries;

    private NukeCustomNuke() { }

    /** The original {@code entries}; built lazily because item registration runs after class load. */
    public static Map<Item, Entry> entries() {
        Map<Item, Entry> map = entries;
        if (map == null) {
            synchronized (NukeCustomNuke.class) {
                map = entries;
                if (map == null) {
                    map = build();
                    entries = map;
                }
            }
        }
        return map;
    }

    private static Map<Item, Entry> build() {
        Map<Item, Entry> map = new LinkedHashMap<>();
        add(map, Items.GUNPOWDER, Stage.TNT, 0.8F);
        add(map, Items.TNT, Stage.TNT, 4F);
        add(map, "det_cord", Stage.TNT, 1.5F);
        add(map, "ingot_semtex", Stage.TNT, 8F);
        add(map, "det_charge", Stage.TNT, 15F);
        add(map, "red_barrel", Stage.TNT, 2.5F);
        add(map, "pink_barrel", Stage.TNT, 4F);
        add(map, "custom_tnt", Stage.TNT, 10F);

        add(map, "ingot_u233", Stage.NUKE, 15F);
        add(map, "ingot_u235", Stage.NUKE, 15F);
        add(map, "ingot_pu239", Stage.NUKE, 25F);
        add(map, "ingot_pu241", Stage.NUKE, 25F);
        add(map, "ingot_neptunium", Stage.NUKE, 30F);
        add(map, "nugget_u233", Stage.NUKE, 1.5F);
        add(map, "nugget_u235", Stage.NUKE, 1.5F);
        add(map, "nugget_pu239", Stage.NUKE, 2.5F);
        add(map, "nugget_pu241", Stage.NUKE, 2.5F);
        add(map, "nugget_neptunium", Stage.NUKE, 3.0F);
        add(map, "powder_neptunium", Stage.NUKE, 30F);
        add(map, "custom_nuke", Stage.NUKE, 30F);

        add(map, "cell_deuterium", Stage.HYDRO, 20F);
        add(map, "cell_tritium", Stage.HYDRO, 30F);
        add(map, "lithium", Stage.HYDRO, 20F);
        add(map, "custom_hydro", Stage.HYDRO, 30F);

        add(map, "cell_antimatter", Stage.AMAT, 5F);
        add(map, "custom_amat", Stage.AMAT, 15F);
        add(map, "egg_balefire_shard", Stage.AMAT, 15F);
        add(map, "egg_balefire", Stage.AMAT, 150F);

        add(map, "ingot_tungsten", Stage.DIRTY, 1F);
        add(map, "custom_dirty", Stage.DIRTY, 10F);

        add(map, "ingot_schrabidium", Stage.SCHRAB, 5F);
        add(map, "block_schrabidium", Stage.SCHRAB, 50F);
        add(map, "nugget_schrabidium", Stage.SCHRAB, 0.5F);
        add(map, "powder_schrabidium", Stage.SCHRAB, 5F);
        add(map, "cell_sas3", Stage.SCHRAB, 7.5F);
        add(map, "cell_anti_schrabidium", Stage.SCHRAB, 15F);
        add(map, "custom_schrab", Stage.SCHRAB, 15F);

        add(map, "nugget_euphemium", Stage.EUPH, 1F);
        add(map, "ingot_euphemium", Stage.EUPH, 1F);

        add(map, Items.REDSTONE, Stage.TNT, 1.05F, true);
        add(map, Items.REDSTONE_BLOCK, Stage.TNT, 1.5F, true);

        add(map, "ingot_uranium", Stage.NUKE, 1.05F, true);
        add(map, "ingot_plutonium", Stage.NUKE, 1.15F, true);
        add(map, "ingot_u238", Stage.NUKE, 1.1F, true);
        add(map, "ingot_pu238", Stage.NUKE, 1.15F, true);
        add(map, "nugget_uranium", Stage.NUKE, 1.005F, true);
        add(map, "nugget_plutonium", Stage.NUKE, 1.15F, true);
        add(map, "nugget_u238", Stage.NUKE, 1.01F, true);
        add(map, "nugget_pu238", Stage.NUKE, 1.015F, true);
        add(map, "powder_uranium", Stage.NUKE, 1.05F, true);
        add(map, "powder_plutonium", Stage.NUKE, 1.15F, true);

        add(map, "ingot_pu240", Stage.DIRTY, 1.05F, true);
        add(map, "nuclear_waste", Stage.DIRTY, 1.025F, true);
        add(map, "block_waste", Stage.DIRTY, 1.25F, true);
        add(map, "yellow_barrel", Stage.DIRTY, 1.2F, true);
        return Map.copyOf(map);
    }

    private static void add(Map<Item, Entry> map, Item item, Stage type, float value) {
        if (item != null && item != Items.AIR) map.put(item, new Entry(type, value));
    }

    private static void add(Map<Item, Entry> map, Item item, Stage type, float value, boolean mult) {
        if (item != null && item != Items.AIR) map.put(item, new Entry(type, value, mult));
    }

    private static void add(Map<Item, Entry> map, String id, Stage type, float value) {
        add(map, item(id), type, value);
    }

    private static void add(Map<Item, Entry> map, String id, Stage type, float value, boolean mult) {
        add(map, item(id), type, value, mult);
    }

    /** {@code BuiltInRegistries.ITEM.get}; missing entries resolve to air and are skipped. */
    public static Item item(String id) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", id));
    }

    /** {@code updateEntity}'s loop over the 27 slots. */
    public static Levels compute(Container container) {
        Map<Item, Entry> table = entries();
        float tnt = 0F, tntMod = 1F;
        float nuke = 0F, nukeMod = 1F;
        float hydro = 0F, hydroMod = 1F;
        float amat = 0F, amatMod = 1F;
        float dirty = 0F, dirtyMod = 1F;
        float schrab = 0F, schrabMod = 1F;
        float euph = 0F;

        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) continue;
            Entry entry = table.get(stack.getItem());
            if (entry == null) continue;
            float amount = entry.value() * stack.getCount();
            if (entry.mult()) {
                switch (entry.type()) {
                    case TNT -> tntMod *= amount;
                    case NUKE -> nukeMod *= amount;
                    case HYDRO -> hydroMod *= amount;
                    case AMAT -> amatMod *= amount;
                    case DIRTY -> dirtyMod *= amount;
                    case SCHRAB -> schrabMod *= amount;
                    case EUPH -> { }
                }
            } else {
                switch (entry.type()) {
                    case TNT -> tnt += amount;
                    case NUKE -> nuke += amount;
                    case HYDRO -> hydro += amount;
                    case AMAT -> amat += amount;
                    case DIRTY -> dirty += amount;
                    case SCHRAB -> schrab += amount;
                    case EUPH -> euph += amount;
                }
            }
        }

        tnt *= tntMod;
        nuke *= nukeMod;
        hydro *= hydroMod;
        amat *= amatMod;
        dirty *= dirtyMod;
        schrab *= schrabMod;

        if (tnt < 16F) nuke = 0F;
        if (nuke < 100F) hydro = 0F;
        if (nuke < 50F) amat = 0F;
        if (nuke < 50F) schrab = 0F;
        if (schrab == 0F) euph = 0F;
        return new Levels(tnt, nuke, hydro, amat, dirty, schrab, euph);
    }
}
