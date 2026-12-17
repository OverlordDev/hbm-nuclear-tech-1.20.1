package com.hbm.port.weapon;

import com.hbm.port.item.ammobag.AmmoBags;
import com.hbm.port.item.ammobag.BagInventory;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.items.weapon.sedna.mags.MagazineBelt}: a belt-fed gun draws rounds
 * straight from the player's inventory instead of keeping a loaded count. The original
 * {@code getCapacity} was 0, reloading was impossible ({@code canReload} always false) and the
 * amount was the number of matching rounds in the inventory. That is exactly what this class does.
 *
 * <p>Ammo bags (the infinite one too) count as inventory and a casing bag collects casings; the
 * Trenchmaster no-consume chance is not ported, so one
 * inventory round is one shot. The cached type keeps the original {@code magtype} NBT key (no
 * config index), which is only a fallback when the inventory holds no accepted round.</p>
 */
public class MagazineBelt implements IMagazine {
    public static final String KEY_MAG_TYPE = "magtype";

    /* mutable like the original MagazineBelt.acceptedBullets, assigned by WeaponModCaliber */
    public List<BulletConfig> acceptedBullets = new ArrayList<>();

    public MagazineBelt addConfigs(BulletConfig... configs) {
        for (BulletConfig config : configs) acceptedBullets.add(config);
        return this;
    }

    @Override
    public int getCapacity(ItemStack stack) { return 0; }

    @Override
    public int getAmount(ItemStack stack, Inventory inventory) {
        /* the original returned 1 for a null inventory so EntityAIFireGun could always try */
        if (inventory == null) return 1;
        BulletConfig first = getFirstConfig(stack, inventory);
        int count = 0;
        for (ItemStack slot : inventory.items) {
            if (slot.isEmpty()) continue;
            if (slot.getItem() == first.getAmmoItem()) count += slot.getCount();
            if (AmmoBags.isAmmoBag(slot)) {
                boolean infinite = AmmoBags.isInfinite(slot);
                BagInventory bag = AmmoBags.ammo(slot);
                for (ItemStack inBag : bag.slots) {
                    if (inBag.isEmpty() || inBag.getItem() != first.getAmmoItem()) continue;
                    if (infinite) return 9_999;
                    count += inBag.getCount();
                }
            }
        }
        return count;
    }

    /** Belt magazines have no loaded count to set; the inventory is the magazine. */
    @Override
    public void setAmount(ItemStack stack, int amount) { }

    @Override
    public BulletConfig getType(ItemStack stack, Inventory inventory) {
        BulletConfig config = getFirstConfig(stack, inventory);
        if (getMagType(stack) != config.id) setMagType(stack, config.id);
        return config;
    }

    @Override
    public boolean canReload(ItemStack stack, Inventory inventory) { return false; }

    @Override
    public void reloadAction(ItemStack stack, Inventory inventory) { }

    @Override
    public void useUpAmmo(ItemStack stack, Inventory inventory, int amount) {
        if (inventory == null) return;
        BulletConfig first = getFirstConfig(stack, inventory);
        int remaining = amount;
        for (ItemStack slot : inventory.items) {
            if (slot.isEmpty()) continue;
            if (slot.getItem() == first.getAmmoItem()) {
                int toRemove = Math.min(slot.getCount(), remaining);
                slot.shrink(toRemove);
                remaining -= toRemove;
                AmmoBags.handleCasings(inventory, first, toRemove);
                if (remaining <= 0) return;
            }
            if (AmmoBags.isAmmoBag(slot)) {
                boolean infinite = AmmoBags.isInfinite(slot);
                BagInventory bag = AmmoBags.ammo(slot);
                for (int j = 0; j < bag.getContainerSize(); j++) {
                    ItemStack inBag = bag.getItem(j);
                    if (inBag.isEmpty() || inBag.getItem() != first.getAmmoItem()) continue;
                    int toRemove = Math.min(inBag.getCount(), remaining);
                    remaining -= toRemove;
                    if (!infinite) bag.removeItem(j, toRemove);
                    AmmoBags.handleCasings(inventory, first, toRemove);
                    if (remaining <= 0) return;
                }
            }
        }
    }

    @Override
    public boolean isInfinite(ItemStack stack) { return false; }

    /** First accepted round found in the inventory, else the cached type, else the first accepted. */
    protected BulletConfig getFirstConfig(ItemStack stack, Inventory inventory) {
        if (inventory != null) {
            for (ItemStack slot : inventory.items) {
                if (slot.isEmpty()) continue;
                for (BulletConfig config : acceptedBullets) {
                    if (config.getAmmoItem() == slot.getItem()) return config;
                }
                if (AmmoBags.isAmmoBag(slot)) {
                    for (ItemStack inBag : AmmoBags.ammo(slot).slots) {
                        if (inBag.isEmpty()) continue;
                        for (BulletConfig config : acceptedBullets) {
                            if (config.getAmmoItem() == inBag.getItem()) return config;
                        }
                    }
                }
            }
        }
        int cached = getMagType(stack);
        if (cached >= 0 && cached < BulletConfig.CONFIGS.size()) {
            BulletConfig config = BulletConfig.CONFIGS.get(cached);
            if (acceptedBullets.contains(config)) return config;
        }
        return acceptedBullets.get(0);
    }

    public static int getMagType(ItemStack stack) { return ItemGunBase.getValueInt(stack, KEY_MAG_TYPE); }
    public static void setMagType(ItemStack stack, int value) { ItemGunBase.setValueInt(stack, KEY_MAG_TYPE, value); }
}
