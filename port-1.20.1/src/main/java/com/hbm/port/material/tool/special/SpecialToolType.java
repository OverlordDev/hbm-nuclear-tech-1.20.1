package com.hbm.port.material.tool.special;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code api.hbm.block.IToolable.ToolType}.
 *
 * <p>1.7.10 kept one global {@code stacksForDisplay} list per constant so a block could ask
 * {@code ToolType.getType(heldStack)} which tool it was being used with. The ported specialty tools
 * register themselves here the same way; {@link #getType(ItemStack)} returns {@code null} for every
 * stack that is not one of them, exactly like the original map lookup.</p>
 *
 * <p>All six original constants are kept so a future ported block can name them, but this slice only
 * produces {@link #SCREWDRIVER}, {@link #HAND_DRILL} and {@link #TORCH}.</p>
 */
public enum SpecialToolType {
    SCREWDRIVER,
    HAND_DRILL,
    DEFUSER,
    WRENCH,
    TORCH,
    BOLT;

    private static final Map<Item, SpecialToolType> BY_ITEM = new HashMap<>();

    /** {@code ToolType.register(ItemStack)}. */
    public void register(Item item) {
        BY_ITEM.put(item, this);
    }

    /** {@code ToolType.getType(ItemStack)}; {@code null} when the stack is not a specialty tool. */
    public static SpecialToolType getType(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        return BY_ITEM.get(stack.getItem());
    }
}
