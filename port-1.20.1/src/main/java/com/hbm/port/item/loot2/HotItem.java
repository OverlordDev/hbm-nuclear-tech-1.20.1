package com.hbm.port.item.loot2;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.special.ItemHot}: an item whose stack carries a transient
 * {@code heat} tag that ticks down by one per inventory tick on the server. The original
 * {@code static int heat} was shared between instances because only one ItemHot item was ever
 * created; the port stores the value per item so tests and future ItemHot variants stay sane.
 * {@code ingot_chainsteel} is {@code ItemHot(100)}.
 */
public class HotItem extends Item {
    public static final String TAG_HEAT = "heat";

    private final int maxHeat;

    public HotItem(int maxHeat) {
        super(new Item.Properties());
        this.maxHeat = maxHeat;
    }

    public int maxHeat() {
        return maxHeat;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !stack.hasTag()) return;
        int heat = stack.getTag().getInt(TAG_HEAT);
        if (heat > 0) {
            stack.getTag().putInt(TAG_HEAT, heat - 1);
        } else {
            stack.setTag(null);
        }
    }

    /** Original {@code ItemHot.heatUp(stack)}: sets the heat tag to the item's max heat. */
    public static ItemStack heatUp(ItemStack stack) {
        if (!(stack.getItem() instanceof HotItem hot)) return stack;
        stack.getOrCreateTag().putInt(TAG_HEAT, hot.maxHeat);
        return stack;
    }

    public static ItemStack heatUp(ItemStack stack, double fraction) {
        if (!(stack.getItem() instanceof HotItem hot)) return stack;
        stack.getOrCreateTag().putInt(TAG_HEAT, (int) (fraction * hot.maxHeat));
        return stack;
    }

    public static double getHeat(ItemStack stack) {
        if (!(stack.getItem() instanceof HotItem hot) || !stack.hasTag()) return 0D;
        return (double) stack.getTag().getInt(TAG_HEAT) / (double) hot.maxHeat;
    }

    public static int getMaxHeat(ItemStack stack) {
        return stack.getItem() instanceof HotItem hot ? hot.maxHeat : 0;
    }
}
