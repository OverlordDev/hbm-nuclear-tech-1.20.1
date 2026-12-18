package com.hbm.port.radiation;

import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/** Per-item radiation assigned by commands, recipes, or integrations; values are RAD/s per item. */
public final class ItemRadiation {
    /** Original {@code HazardTransformerRadiationNBT.RAD_KEY}. */
    public static final String NBT_KEY = "hfrHazRadiation";

    private ItemRadiation() { }

    public static float get(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.hasTag()
                || !stack.getTag().contains(NBT_KEY, Tag.TAG_ANY_NUMERIC)) return 0F;
        float radiation = stack.getTag().getFloat(NBT_KEY);
        return Float.isFinite(radiation) && radiation > 0F ? radiation : 0F;
    }

    /** Assigns additional radiation without changing the item's intrinsic hazard or other NBT. Zero clears it. */
    public static void set(ItemStack stack, float radiation) {
        if (!Float.isFinite(radiation) || radiation < 0F) {
            throw new IllegalArgumentException("Item radiation must be finite and non-negative");
        }
        if (stack == null || stack.isEmpty()) return;
        if (radiation == 0F) {
            stack.removeTagKey(NBT_KEY);
        } else {
            stack.getOrCreateTag().putFloat(NBT_KEY, radiation);
        }
    }
}
