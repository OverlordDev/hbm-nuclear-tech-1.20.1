package com.hbm.port.weapon.sedna2;

import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.GunConfig;
import com.hbm.port.weapon.ItemGunBase;
import com.hbm.port.weapon.ItemGunStandard;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.items.weapon.sedna.impl.ItemGunCounter}: the corrupted Henry Counter.
 * Its display name is the literal score stored under the original {@code stattrack} NBT key, and
 * {@link #tickUp(ItemStack, LivingEntity)} increments that score (the original {@code IStatTrack}
 * hook). Returns {@code "0"} for a fresh stack, matching the original display name.
 */
public class ItemGunCounter extends ItemGunStandard {
    public static final String KEY_STATTRACK = "stattrack";

    public ItemGunCounter(Properties properties, WeaponQuality quality, BulletConfig defaultAmmo,
            int defaultAmmoAmount, GunConfig... configs) {
        super(properties, quality, defaultAmmo, defaultAmmoAmount, configs);
    }

    /** Original {@code getItemStackDisplayName}: the score itself, or {@code "0"} with no tag. */
    @Override
    public Component getName(ItemStack stack) {
        int score = stack.hasTag() ? getScore(stack) : 0;
        return Component.literal(Integer.toString(score));
    }

    /** Original {@code IStatTrack.tickUp}: {@code setScore(getScore + 1)}. */
    public void tickUp(ItemStack stack, LivingEntity target) {
        setScore(stack, getScore(stack) + 1);
    }

    public static int getScore(ItemStack stack) { return ItemGunBase.getValueInt(stack, KEY_STATTRACK); }
    public static void setScore(ItemStack stack, int value) { ItemGunBase.setValueInt(stack, KEY_STATTRACK, value); }
}
