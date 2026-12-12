package com.hbm.port.weapon;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code MagazineFullReload} / {@code MagazineSingleReload} on top of the ported
 * {@code MagazineSingleTypeBase}. It keeps the original NBT keys ({@code magcount<i>},
 * {@code magtype<i>}, {@code magprev<i>}, {@code magafter<i>}) and the original single-type rule:
 * a partially filled magazine only accepts its current type, an empty one picks the first accepted
 * type found in the inventory.
 *
 * <p>The full variant loads as many rounds as one reload action can fit, the single variant loads
 * one round per reload cycle. The ammo bag, infinite ammo bag, casing bag, Trenchmaster no-consume
 * chance and the casing eject of the original are not ported; one ammo item is one round.</p>
 */
public class MagazineStandard implements IMagazine {
    public static final String KEY_MAG_COUNT = "magcount";
    public static final String KEY_MAG_TYPE = "magtype";
    public static final String KEY_MAG_PREV = "magprev";
    public static final String KEY_MAG_AFTER = "magafter";

    public final int index;
    public final int capacity;
    /** {@code true} for {@code MagazineSingleReload}, {@code false} for {@code MagazineFullReload}. */
    public final boolean incremental;
    protected final List<BulletConfig> acceptedBullets = new ArrayList<>();

    public MagazineStandard(int index, int capacity, boolean incremental) {
        this.index = index;
        this.capacity = capacity;
        this.incremental = incremental;
    }

    public static MagazineStandard full(int index, int capacity) { return new MagazineStandard(index, capacity, false); }
    public static MagazineStandard single(int index, int capacity) { return new MagazineStandard(index, capacity, true); }

    public MagazineStandard addConfigs(BulletConfig... configs) {
        for (BulletConfig config : configs) acceptedBullets.add(config);
        return this;
    }

    @Override
    public int getCapacity(ItemStack stack) { return capacity; }

    @Override
    public int getAmount(ItemStack stack, Inventory inventory) { return getMagCount(stack, index); }

    @Override
    public void setAmount(ItemStack stack, int amount) {
        setMagCount(stack, index, Math.max(0, Math.min(capacity, amount)));
    }

    @Override
    public BulletConfig getType(ItemStack stack, Inventory inventory) {
        int type = getMagType(stack, index);
        if (type >= 0 && type < BulletConfig.CONFIGS.size()) {
            BulletConfig config = BulletConfig.CONFIGS.get(type);
            if (acceptedBullets.contains(config)) return config;
        }
        return acceptedBullets.isEmpty() ? null : acceptedBullets.get(0);
    }

    public void setType(ItemStack stack, BulletConfig type) {
        int id = BulletConfig.CONFIGS.indexOf(type);
        if (id >= 0) setMagType(stack, index, id);
    }

    @Override
    public boolean canReload(ItemStack stack, Inventory inventory) {
        if (getAmount(stack, inventory) >= capacity) return false;
        if (inventory == null) return true;
        return findAmmoSlot(stack, inventory) >= 0;
    }

    @Override
    public void reloadAction(ItemStack stack, Inventory inventory) {
        if (inventory == null) {
            if (acceptedBullets.isEmpty()) return;
            setType(stack, getType(stack, null));
            setAmount(stack, capacity);
            return;
        }
        int rounds = incremental ? 1 : capacity - getAmount(stack, inventory);
        for (int i = 0; i < rounds; i++) {
            int slot = findAmmoSlot(stack, inventory);
            if (slot < 0) return;
            BulletConfig config = getAmount(stack, inventory) == 0
                    ? findConfigInSlot(inventory.getItem(slot)) : getType(stack, inventory);
            if (config == null) return;
            if (getAmount(stack, inventory) == 0) setType(stack, config);
            setAmount(stack, getAmount(stack, inventory) + 1);
            inventory.removeItem(slot, 1);
        }
    }

    @Override
    public void useUpAmmo(ItemStack stack, Inventory inventory, int amount) {
        setAmount(stack, getAmount(stack, inventory) - amount);
    }

    @Override
    public boolean isInfinite(ItemStack stack) { return false; }

    /** Slot of a round the magazine would accept, or -1. Partially loaded mags only take their type. */
    protected int findAmmoSlot(ItemStack stack, Inventory inventory) {
        if (inventory == null) return -1;
        boolean empty = getAmount(stack, inventory) == 0;
        BulletConfig current = empty ? null : getType(stack, inventory);
        /* 1.7.10 scanned the 36 main inventory slots; armor and offhand did not exist. */
        for (int i = 0; i < inventory.items.size(); i++) {
            ItemStack slot = inventory.items.get(i);
            if (slot.isEmpty()) continue;
            BulletConfig config = findConfigInSlot(slot);
            if (config != null && (!empty ? config == current : acceptedBullets.contains(config))) return i;
        }
        return -1;
    }

    protected BulletConfig findConfigInSlot(ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (BulletConfig config : acceptedBullets) {
            if (config.getAmmoItem() != null && stack.getItem() == config.getAmmoItem()) return config;
        }
        return null;
    }

    public static int getMagType(ItemStack stack, int index) {
        return ItemGunBase.getValueInt(stack, KEY_MAG_TYPE + index);
    }

    public static void setMagType(ItemStack stack, int index, int value) {
        ItemGunBase.setValueInt(stack, KEY_MAG_TYPE + index, value);
    }

    public static int getMagCount(ItemStack stack, int index) {
        return ItemGunBase.getValueInt(stack, KEY_MAG_COUNT + index);
    }

    public static void setMagCount(ItemStack stack, int index, int value) {
        ItemGunBase.setValueInt(stack, KEY_MAG_COUNT + index, Math.max(0, value));
    }
}
