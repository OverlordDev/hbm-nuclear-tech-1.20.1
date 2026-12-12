package com.hbm.port.machine.oreproc;

import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.items.machine.ItemArcElectrode}: one item with four damage subtypes,
 * exactly like the original metadata item. Durability is stored in the {@code durability} NBT tag;
 * the subtypes keep the original maximums of 10 (graphite), 100 (lanthanium), 500 (desh) and 1500
 * (saturnite). The burnt variant is a separate item, as in 1.7.10.
 */
public class ArcElectrodeItem extends Item {
    public static final int GRAPHITE = 0;
    public static final int LANTHANIUM = 1;
    public static final int DESH = 2;
    public static final int SATURNITE = 3;
    public static final int[] MAX_DURABILITY = {10, 100, 500, 1500};
    public static final String NBT_DURABILITY = "durability";

    public ArcElectrodeItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    /** {@code ItemArcElectrode.getDurability}. */
    public static int getDurability(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt(NBT_DURABILITY) : 0;
    }

    /** {@code ItemArcElectrode.damage}: one point per operation, true once depleted. */
    public static boolean damage(ItemStack stack) {
        int durability = getDurability(stack) + 1;
        stack.getOrCreateTag().putInt(NBT_DURABILITY, durability);
        return durability >= getMaxDurability(stack);
    }

    /** {@code ItemArcElectrode.getMaxDurability}. */
    public static int getMaxDurability(ItemStack stack) {
        int meta = Math.max(0, Math.min(stack.getDamageValue(), MAX_DURABILITY.length - 1));
        return MAX_DURABILITY[meta];
    }

    @Override public boolean isBarVisible(ItemStack stack) {
        return getDurability(stack) > 0;
    }

    @Override public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * (1.0F - (float) getDurability(stack) / (float) getMaxDurability(stack)));
    }

    @Override public int getBarColor(ItemStack stack) {
        float ratio = 1.0F - (float) getDurability(stack) / (float) getMaxDurability(stack);
        return Mth.hsvToRgb(Math.max(0.0F, ratio) / 3.0F, 1.0F, 1.0F);
    }
}
