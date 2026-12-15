package com.hbm.port.world.loot;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code com.hbm.itempool.ItemPool}: a named weighted table of
 * {@code WeightedRandomChestContent} entries.
 *
 * <p>One roll consumes the RNG exactly like the original: {@code WeightedRandom} draws
 * {@code rand.nextInt(totalWeight)} and walks the entries in order, then
 * {@link #getStack} sets the count to
 * {@code min + rand.nextInt(max - min + 1)}. Entries whose item does not exist in the port
 * (metadata-only originals, unported items) resolve to nothing and drop out of the roll,
 * renormalising the remaining weights; an unknown or fully unresolvable pool falls back to
 * the original backup pool (bread, stick, scrap, dust). Definitions stay inspectable via
 * {@link #definition(String)} so the original weights are testable even for skipped
 * entries.</p>
 */
public final class LootPool {
    /** One weighted entry: port item id (or a custom stack supplier), count range, weight. */
    public record Entry(String itemId, Supplier<ItemStack> custom, int min, int max, int weight) {
        public Entry(String itemId, int min, int max, int weight) {
            this(itemId, null, min, max, weight);
        }

        public Entry(Supplier<ItemStack> custom, int min, int max, int weight) {
            this(null, custom, min, max, weight);
        }
    }

    private static final Map<String, List<Entry>> POOLS = new LinkedHashMap<>();

    static {
        LootPoolsPile.init(POOLS);
    }

    private LootPool() { }

    static void define(String name, List<Entry> entries) {
        POOLS.put(name, List.copyOf(entries));
    }

    /** The original entry list for a pool (empty for unknown names, which roll the backup). */
    public static List<Entry> definition(String name) {
        return POOLS.getOrDefault(name, List.of());
    }

    /** Every pool name defined by this slice, in definition order. */
    public static List<String> poolNames() {
        return List.copyOf(POOLS.keySet());
    }

    /** {@code ItemPool.getPool}: the named pool, or the backup entries when it is missing. */
    public static List<Entry> getPool(String name) {
        List<Entry> entries = POOLS.get(name);
        return entries != null ? entries : backupPoolEntries();
    }

    private static List<Entry> backupPoolEntries() {
        return List.of(
                new Entry("minecraft:bread", 1, 3, 10),
                new Entry("minecraft:stick", 2, 5, 10),
                new Entry("hbm:scrap", 1, 3, 10),
                new Entry("hbm:dust", 2, 5, 5));
    }

    /** {@code ItemPool.getStack(String, Random)}. */
    public static ItemStack getStack(String pool, RandomSource rand) {
        return getStack(getPool(pool), rand);
    }

    /** {@code ItemPool.getStack(WeightedRandomChestContent[], Random)}. */
    public static ItemStack getStack(List<Entry> entries, RandomSource rand) {
        List<Entry> resolved = resolve(entries);
        if (resolved.isEmpty()) resolved = resolve(backupPoolEntries());
        int total = 0;
        for (Entry entry : resolved) total += entry.weight();
        int roll = rand.nextInt(total);
        Entry picked = resolved.get(resolved.size() - 1);
        for (Entry entry : resolved) {
            if (roll < entry.weight()) {
                picked = entry;
                break;
            }
            roll -= entry.weight();
        }
        ItemStack stack = template(picked).copy();
        stack.setCount(picked.min() + rand.nextInt(picked.max() - picked.min() + 1));
        return stack;
    }

    /**
     * {@code WeightedRandomChestContent.generateChestContents}: rolls {@code count} stacks
     * into a container, merging into a matching stack or the first empty slot. Stacks that
     * find no room are lost, like the original's bounded slot search.
     */
    public static void fillContainer(Container inventory, String pool, RandomSource rand, int count) {
        for (int i = 0; i < count; i++) {
            ItemStack stack = getStack(pool, rand);
            if (stack.isEmpty()) continue;
            insert(inventory, stack);
        }
    }

    private static void insert(Container inventory, ItemStack stack) {
        for (int i = 0; i < inventory.getContainerSize() && !stack.isEmpty(); i++) {
            ItemStack present = inventory.getItem(i);
            if (present.isEmpty() || !ItemStack.isSameItemSameTags(present, stack)
                    || present.getCount() >= present.getMaxStackSize()) continue;
            int moved = Math.min(stack.getCount(), present.getMaxStackSize() - present.getCount());
            present.grow(moved);
            stack.shrink(moved);
            inventory.setItem(i, present);
        }
        for (int i = 0; i < inventory.getContainerSize() && !stack.isEmpty(); i++) {
            if (!inventory.getItem(i).isEmpty()) continue;
            inventory.setItem(i, stack.copy());
            stack.setCount(0);
        }
    }

    /** Entries whose item exists in the port right now (cached after the first roll). */
    static List<Entry> resolve(List<Entry> entries) {
        List<Entry> resolved = new ArrayList<>();
        for (Entry entry : entries) {
            if (template(entry) != null) resolved.add(entry);
        }
        return resolved;
    }

    /** The count-1 template stack for an entry, or {@code null} when its item is absent. */
    static ItemStack template(Entry entry) {
        if (entry.custom() != null) return entry.custom().get();
        if (entry.itemId() == null) return null;
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(entry.itemId()));
        if (item == null || item == Items.AIR) return null;
        return new ItemStack(item);
    }
}
