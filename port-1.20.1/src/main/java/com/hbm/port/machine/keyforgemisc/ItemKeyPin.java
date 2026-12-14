package com.hbm.port.machine.keyforgemisc;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.tool.ItemKeyPin}: the pin-carrying key base of the locksmith
 * table.
 *
 * <p>The original keeps the four-digit pin code in the {@code pins} integer tag, creates the tag
 * on the first read and reports {@code Pin configuration: N} or {@code Pins not set!} in the
 * tooltip. {@code ItemKey.canTransfer()} is the original {@code this != ModItems.key_fake} identity
 * check; the port carries the same flag as an item property because the fake key is registered by
 * this slice next to the real one. The pills tooltip line of {@code key_fake} is kept.</p>
 */
public class ItemKeyPin extends Item {
    private static final String TAG_PINS = "pins";
    private final boolean transferable;

    public ItemKeyPin(Properties properties, boolean transferable) {
        super(properties);
        this.transferable = transferable;
    }

    /** {@code ItemKeyPin.getPins}: the original {@code pins} integer tag, created on first read. */
    public static int getPins(ItemStack stack) {
        if (!stack.hasTag()) {
            stack.getOrCreateTag();
            return 0;
        }
        return stack.getTag().getInt(TAG_PINS);
    }

    /** {@code ItemKeyPin.setPins}. */
    public static void setPins(ItemStack stack, int pins) {
        stack.getOrCreateTag().putInt(TAG_PINS, pins);
    }

    /** {@code ItemKeyPin.canTransfer()}: false for the fake key only. */
    public boolean canTransfer() {
        return this.transferable;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int pins = getPins(stack);
        tooltip.add(Component.literal(pins != 0 ? "Pin configuration: " + pins : "Pins not set!"));
        if (!this.canTransfer()) {
            tooltip.add(Component.literal(""));
            tooltip.add(Component.literal("Pins can neither be changed, nor copied."));
        }
    }
}
