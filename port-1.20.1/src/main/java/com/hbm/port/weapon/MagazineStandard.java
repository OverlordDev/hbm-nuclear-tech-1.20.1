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
 * one item per reload cycle. Each ammo item contributes the bullet config's original
 * {@code ammoReloadCount} rounds (1 for every conventional round, 500 for the flamethrower fuels,
 * so one fuel item fills the whole tank). The ammo bag, infinite ammo bag, casing bag, Trenchmaster
 * no-consume chance and the casing eject of the original are not ported.</p>
 */
public class MagazineStandard implements IMagazine {
    public static final String KEY_MAG_COUNT = "magcount";
    public static final String KEY_MAG_TYPE = "magtype";
    public static final String KEY_MAG_PREV = "magprev";
    public static final String KEY_MAG_AFTER = "magafter";

    public int index;
    public int capacity;
    /** {@code true} for {@code MagazineSingleReload}, {@code false} for {@code MagazineFullReload}. */
    public final boolean incremental;
    /* mutable like the original MagazineSingleTypeBase fields, so the weapon-mod dummies can copy state */
    public List<BulletConfig> acceptedBullets = new ArrayList<>();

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

    /** The accepted configs in original addConfigs order (read by exact-config tests). */
    public List<BulletConfig> acceptedConfigs() {
        return List.copyOf(acceptedBullets);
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
        if (incremental) {
            loadOneItem(stack, inventory);
            return;
        }
        while (getAmount(stack, inventory) < capacity) {
            if (!loadOneItem(stack, inventory)) return;
        }
    }

    /** Loads one ammo item, adding the config's original {@code ammoReloadCount} rounds. */
    protected boolean loadOneItem(ItemStack stack, Inventory inventory) {
        int slot = findAmmoSlot(stack, inventory);
        if (slot < 0) return false;
        int amount = getAmount(stack, inventory);
        BulletConfig config = amount == 0 ? findConfigInSlot(inventory.getItem(slot)) : getType(stack, inventory);
        if (config == null) return false;
        if (amount == 0) setType(stack, config);
        setAmount(stack, Math.min(capacity, amount + Math.max(1, config.ammoReloadCount)));
        inventory.removeItem(slot, 1);
        return true;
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
