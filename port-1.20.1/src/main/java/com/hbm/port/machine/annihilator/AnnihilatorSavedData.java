package com.hbm.port.machine.annihilator;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Port of {@code com.hbm.saveddata.AnnihilatorSavedData}: the per-pool {@link BigInteger} counters
 * that the annihilator fills by voiding items and fluids.
 *
 * <p>The key space is the original one: a bare {@link Item} for the wildcard entry, a
 * {@link StackKey} for item + damage, an {@link HbmFluid} for fluids and the forge tag id as a
 * {@link String} for the ore-dictionary entries (1.20.1 has no ore dictionary, so the item's
 * {@code getTags()} ids take its place). The serialized form is the original compound list:
 * {@code type} 0 item, 1 stack, 2 fluid, 3 tag, plus the {@code amount} byte array.</p>
 *
 * <p>1.7.10 used {@code perWorldStorage}; the port uses the level's {@link SavedData} storage, which
 * is also per dimension. The data name is namespaced because 1.20.1 shares the data directory
 * between mods.</p>
 */
public class AnnihilatorSavedData extends SavedData {
    public static final String DATA_NAME = "hbm_annihilator";
    private static final AnnihilatorSavedData CLIENT = new AnnihilatorSavedData();

    public final Map<String, Pool> pools = new HashMap<>();

    public static AnnihilatorSavedData get(Level level) {
        if (level instanceof ServerLevel server) {
            return server.getDataStorage().computeIfAbsent(AnnihilatorSavedData::load, AnnihilatorSavedData::new, DATA_NAME);
        }
        return CLIENT;
    }

    public Pool grabPool(String pool) {
        Pool instance = pools.get(pool);
        if (instance == null) {
            instance = new Pool();
            pools.put(pool, instance);
        }
        return instance;
    }

    /** For fluids. */
    public ItemStack pushToPool(String pool, HbmFluid type, long amount, boolean alwaysPayOut) {
        Pool instance = grabPool(pool);
        ItemStack payout = instance.increment(type, amount, alwaysPayOut);
        setDirty();
        return payout;
    }

    /** For items (type + damage as well as only type), including the tag entries. */
    public ItemStack pushToPool(String pool, ItemStack stack, boolean alwaysPayOut) {
        Pool instance = grabPool(pool);
        ItemStack itemPayout = instance.increment(stack.getItem(), stack.getCount(), alwaysPayOut);
        ItemStack compPayout = instance.increment(new StackKey(stack.getItem(), stack.getDamageValue()), stack.getCount(), alwaysPayOut);
        ItemStack dictPayout = ItemStack.EMPTY;

        for (String tag : stack.getTags().map(key -> key.location().toString()).toList()) {
            if (tag == null || tag.isEmpty()) continue;
            ItemStack payout = instance.increment(tag, stack.getCount(), alwaysPayOut);
            if (!payout.isEmpty()) dictPayout = payout;
        }

        setDirty();
        if (!dictPayout.isEmpty()) return dictPayout;
        if (!compPayout.isEmpty()) return compPayout;
        return itemPayout;
    }

    /** {@code Item} + damage, the original {@code ComparableStack} identity. */
    public record StackKey(Item item, int damage) { }

    public static class Pool {
        public final Map<Object, BigInteger> items = new HashMap<>();

        /** {@code AnnihilatorPool.increment}: counts the key and returns a milestone payout, if any. */
        public ItemStack increment(Object type, long amount, boolean alwaysPayOut) {
            ItemStack payout = ItemStack.EMPTY;
            BigInteger counter = items.get(type);
            if (counter == null) {
                counter = BigInteger.valueOf(amount);
                payout = AnnihilatorMilestones.highestPayout(type, BigInteger.ZERO, counter);
            } else {
                BigInteger previous = counter;
                counter = counter.add(BigInteger.valueOf(amount));
                payout = AnnihilatorMilestones.highestPayout(type, alwaysPayOut ? null : previous, counter);
            }
            items.put(type, counter);
            return payout;
        }

        public BigInteger count(Object type) {
            BigInteger value = items.get(type);
            return value == null ? BigInteger.ZERO : value;
        }

        public void serialize(ListTag list) {
            for (Map.Entry<Object, BigInteger> entry : items.entrySet()) {
                CompoundTag compound = new CompoundTag();
                serializeKey(compound, entry.getKey());
                compound.putByteArray("amount", entry.getValue().toByteArray());
                list.add(compound);
            }
        }

        public void deserialize(ListTag list) {
            try {
                for (int i = 0; i < list.size(); i++) {
                    CompoundTag compound = list.getCompound(i);
                    Object key = deserializeKey(compound);
                    if (key != null) items.put(key, new BigInteger(compound.getByteArray("amount")));
                }
            } catch (RuntimeException ignored) {
                // The original swallowed corrupt pool data the same way.
            }
        }

        private static void serializeKey(CompoundTag tag, Object key) {
            if (key instanceof Item item) {
                tag.putByte("key", (byte) 0);
                tag.putString("item", BuiltInRegistries.ITEM.getKey(item).toString());
            } else if (key instanceof StackKey stack) {
                tag.putByte("key", (byte) 1);
                tag.putString("item", BuiltInRegistries.ITEM.getKey(stack.item()).toString());
                tag.putShort("meta", (short) stack.damage());
            } else if (key instanceof HbmFluid fluid) {
                tag.putByte("key", (byte) 2);
                tag.putString("fluid", fluid.getName());
            } else if (key instanceof String dict) {
                tag.putByte("key", (byte) 3);
                tag.putString("dict", dict);
            }
        }

        private static Object deserializeKey(CompoundTag tag) {
            try {
                byte key = tag.getByte("key");
                if (key == 0) return BuiltInRegistries.ITEM.getOptional(new ResourceLocation(tag.getString("item"))).orElse(null);
                if (key == 1) {
                    Item item = BuiltInRegistries.ITEM.getOptional(new ResourceLocation(tag.getString("item"))).orElse(null);
                    return item == null ? null : new StackKey(item, tag.getShort("meta"));
                }
                if (key == 2) return HbmFluids.fromName(tag.getString("fluid"));
                if (key == 3) return tag.getString("dict");
            } catch (RuntimeException ignored) {
                // Same defensive swallow as the original.
            }
            return null;
        }
    }

    @Override public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (Map.Entry<String, Pool> entry : pools.entrySet()) {
            CompoundTag pool = new CompoundTag();
            ListTag entries = new ListTag();
            entry.getValue().serialize(entries);
            pool.putString("poolname", entry.getKey());
            pool.put("pool", entries);
            list.add(pool);
        }
        tag.put("pools", list);
        return tag;
    }

    public static AnnihilatorSavedData load(CompoundTag tag) {
        AnnihilatorSavedData data = new AnnihilatorSavedData();
        ListTag list = tag.getList("pools", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag compound = list.getCompound(i);
            Pool pool = new Pool();
            pool.deserialize(compound.getList("pool", Tag.TAG_COMPOUND));
            data.pools.put(compound.getString("poolname"), pool);
        }
        return data;
    }
}
