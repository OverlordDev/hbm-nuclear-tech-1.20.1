package com.hbm.port.machine.satellite;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Port of the satellite half of {@code com.hbm.itempool.ItemPool} plus
 * {@code com.hbm.itempool.ItemPoolsSatellite}: the two miner cargo pools, their original weights
 * and stack ranges, and the original weighted pick.
 *
 * <p>1.7.10 selected a {@code WeightedRandomChestContent} with {@code WeightedRandom.getRandomItem}
 * and set the stack size to {@code min + rand.nextInt(max - min + 1)}. The port stores item ids
 * instead of {@code Item} objects because the entries are created before the registries freeze,
 * and resolves them at roll time; the selection arithmetic is the original one. The original backup
 * pool (bread, stick, scrap, dust) is kept for the same reason it existed: a missing pool name must
 * still deliver something.</p>
 */
public final class SatelliteCargo {
    public static final String POOL_SAT_MINER = "POOL_SAT_MINER";
    public static final String POOL_SAT_LUNAR = "POOL_SAT_LUNAR";

    private static final Map<String, SatelliteCargo> POOLS = new LinkedHashMap<>();

    public record Entry(ResourceLocation item, int min, int max, int weight) { }

    private final List<Entry> entries;

    private SatelliteCargo(List<Entry> entries) {
        this.entries = List.copyOf(entries);
    }

    public List<Entry> entries() { return this.entries; }

    public int totalWeight() {
        int total = 0;
        for (Entry entry : this.entries) total += entry.weight;
        return total;
    }

    /** {@code ItemPool.getStack}: one weighted entry with the original stack size roll. */
    public ItemStack roll(RandomSource random) {
        int total = this.totalWeight();
        if (total <= 0) return ItemStack.EMPTY;
        int cursor = random.nextInt(total);
        for (Entry entry : this.entries) {
            cursor -= entry.weight;
            if (cursor >= 0) continue;
            Item item = BuiltInRegistries.ITEM.get(entry.item);
            if (item == null || item == Items.AIR) return ItemStack.EMPTY;
            int count = entry.min + random.nextInt(entry.max - entry.min + 1);
            return new ItemStack(item, count);
        }
        return ItemStack.EMPTY;
    }

    /** {@code ItemPool.getPool}, including the original backup pool. */
    public static SatelliteCargo get(String name) {
        SatelliteCargo pool = POOLS.get(name);
        return pool != null ? pool : BACKUP;
    }

    private static Entry entry(String id, int min, int max, int weight) {
        return new Entry(new ResourceLocation(id), min, max, weight);
    }

    private static Entry hbm(String id, int min, int max, int weight) {
        return entry("hbm:" + id, min, max, weight);
    }

    /** {@code ItemPoolsSatellite.POOL_SAT_MINER}. */
    public static final SatelliteCargo MINER = register(POOL_SAT_MINER, List.of(
            hbm("powder_aluminium", 3, 3, 10),
            hbm("powder_iron", 3, 3, 10),
            hbm("powder_titanium", 2, 2, 8),
            hbm("crystal_tungsten", 2, 2, 7),
            hbm("powder_coal", 4, 4, 15),
            hbm("powder_uranium", 2, 2, 5),
            hbm("powder_plutonium", 1, 1, 5),
            hbm("powder_thorium", 2, 2, 7),
            hbm("powder_desh_mix", 3, 3, 5),
            hbm("powder_diamond", 2, 2, 7),
            entry("minecraft:redstone", 5, 5, 15),
            hbm("powder_nitan_mix", 2, 2, 5),
            hbm("powder_power", 2, 2, 5),
            hbm("powder_copper", 5, 5, 15),
            hbm("powder_lead", 3, 3, 10),
            hbm("fluorite", 4, 4, 15),
            hbm("powder_lapis", 4, 4, 10),
            hbm("crystal_aluminium", 1, 1, 5),
            hbm("crystal_gold", 1, 1, 5),
            hbm("crystal_phosphorus", 1, 1, 10),
            hbm("gravel_diamond", 1, 1, 3),
            hbm("crystal_uranium", 1, 1, 3),
            hbm("crystal_plutonium", 1, 1, 3),
            hbm("crystal_trixite", 1, 1, 1),
            hbm("crystal_starmetal", 1, 1, 1),
            hbm("crystal_lithium", 2, 2, 4)));

    /** {@code ItemPoolsSatellite.POOL_SAT_LUNAR}. */
    public static final SatelliteCargo LUNAR = register(POOL_SAT_LUNAR, List.of(
            hbm("moon_turf", 48, 48, 5),
            hbm("moon_turf", 32, 32, 7),
            hbm("moon_turf", 16, 16, 5),
            hbm("powder_lithium", 3, 3, 5),
            hbm("powder_iron", 3, 3, 5),
            hbm("crystal_iron", 1, 1, 1),
            hbm("crystal_lithium", 1, 1, 1)));

    /** {@code ItemPool.backupPool}. */
    public static final SatelliteCargo BACKUP = new SatelliteCargo(List.of(
            entry("minecraft:bread", 1, 3, 10),
            entry("minecraft:stick", 2, 5, 10),
            hbm("scrap", 1, 3, 10),
            hbm("dust", 2, 5, 5)));

    private static SatelliteCargo register(String name, List<Entry> entries) {
        SatelliteCargo cargo = new SatelliteCargo(new ArrayList<>(entries));
        POOLS.put(name, cargo);
        return cargo;
    }

    private SatelliteCargo() { this.entries = List.of(); }
}
