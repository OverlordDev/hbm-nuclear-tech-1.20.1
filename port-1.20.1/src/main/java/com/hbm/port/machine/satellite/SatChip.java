package com.hbm.port.machine.satellite;

import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.items.ISatChip}: every satellite, ID chip and linker item carries a
 * frequency in the {@code freq} integer tag, exactly like the original default methods.
 */
public interface SatChip {
    /** {@code ISatChip.getFreq}: the tag is created lazily and an absent tag reads as 0. */
    default int getFreq(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getInt("freq");
    }

    default void setFreq(ItemStack stack, int freq) {
        stack.getOrCreateTag().putInt("freq", freq);
    }

    /** {@code ISatChip.getFreqS}: 0 for a null stack or a stack that is not a satellite chip. */
    static int frequency(@Nullable ItemStack stack) {
        return stack != null && stack.getItem() instanceof SatChip chip ? chip.getFreq(stack) : 0;
    }

    static void setFrequency(@Nullable ItemStack stack, int freq) {
        if (stack != null && stack.getItem() instanceof SatChip chip) chip.setFreq(stack, freq);
    }
}
