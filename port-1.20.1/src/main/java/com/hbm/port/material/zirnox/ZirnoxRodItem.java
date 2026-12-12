package com.hbm.port.material.zirnox;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code ItemZirnoxRod}: one item per {@code EnumZirnoxType}, stack size 1, with the
 * original {@code life} counter in NBT and the original depletion bar
 * ({@code life / maxLife}). The reactor that increments the counter is not part of this stage,
 * so the helpers are static and public for it to call.
 */
public class ZirnoxRodItem extends Item {
    public static final String LIFE_TAG = "life";
    private final ZirnoxFuel fuel;

    public ZirnoxRodItem(Properties properties, ZirnoxFuel fuel) {
        super(properties);
        this.fuel = fuel;
    }

    public ZirnoxFuel fuel() {
        return fuel;
    }

    @Override public boolean isBarVisible(ItemStack stack) { return getLifeTime(stack) > 0; }

    @Override public int getBarWidth(ItemStack stack) {
        double depletion = (double) Math.min(getLifeTime(stack), fuel.maxLife()) / (double) fuel.maxLife();
        return 13 - (int) Math.round(13.0D * depletion);
    }

    public static int getLifeTime(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getInt(LIFE_TAG);
    }

    public static void setLifeTime(ItemStack stack, int time) {
        stack.getOrCreateTag().putInt(LIFE_TAG, time);
    }

    public static void incrementLifeTime(ItemStack stack) {
        setLifeTime(stack, getLifeTime(stack) + 1);
    }
}
