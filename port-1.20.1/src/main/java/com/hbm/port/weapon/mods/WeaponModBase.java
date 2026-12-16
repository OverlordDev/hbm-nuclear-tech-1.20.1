package com.hbm.port.weapon.mods;

import net.minecraft.world.item.ItemStack;

/** Port of {@code com.hbm.items.weapon.sedna.mods.WeaponModBase}. */
public abstract class WeaponModBase implements IWeaponMod {

    public static final int PRIORITY_SET = 1_000_000;
    public static final int PRIORITY_MULTIPLICATIVE = 1_000;
    public static final int PRIORITY_ADDITIVE = 500;
    public static final int PRIORITY_MULT_FINAL = -1;

    public String[] slots;
    public int priority = 0;

    public WeaponModBase(int id, String... slots) {
        this.slots = slots;
        WeaponModManager.registerMod(id, this);
    }

    public WeaponModBase setPriority(int priority) { this.priority = priority; return this; }

    @Override public int getModPriority() { return priority; }
    @Override public String[] getSlots() { return slots; }

    @SuppressWarnings("unchecked")
    public <T> T cast(Object arg, T castTo) { return (T) arg; }
}
