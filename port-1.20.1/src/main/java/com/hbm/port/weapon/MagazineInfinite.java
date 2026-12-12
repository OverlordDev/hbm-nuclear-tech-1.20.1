package com.hbm.port.weapon;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.items.weapon.sedna.mags.MagazineInfinite}: a magazine that never runs out
 * and always feeds the same bullet config. The original capacity and reported amount were both
 * {@code 9999}; the N-I-4-N-I arc rifle is the only user. {@link #isInfinite} hides the counter in
 * the tooltip, matching the original {@code HUD_COMPONENT_AMMO_NOCOUNTER} HUD.
 */
public class MagazineInfinite implements IMagazine {
    private final BulletConfig type;

    public MagazineInfinite(BulletConfig type) {
        this.type = type;
    }

    @Override public int getCapacity(ItemStack stack) { return 9999; }
    @Override public int getAmount(ItemStack stack, Inventory inventory) { return 9999; }
    @Override public void setAmount(ItemStack stack, int amount) { }
    @Override public BulletConfig getType(ItemStack stack, Inventory inventory) { return type; }
    @Override public boolean canReload(ItemStack stack, Inventory inventory) { return false; }
    @Override public void reloadAction(ItemStack stack, Inventory inventory) { }
    @Override public void useUpAmmo(ItemStack stack, Inventory inventory, int amount) { }
    @Override public boolean isInfinite(ItemStack stack) { return true; }
}
