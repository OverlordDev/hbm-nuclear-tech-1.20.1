package com.hbm.port.item.rtty;

import com.hbm.port.api.rtty.RTTYCardEnvironment;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.machine.ItemRTTYCard}: a tier-2 RTTY card (stack size 1) with the
 * original tooltip lines: the localized description, the OC node address stored at
 * {@code oc:data.node.address} in dark gray when present, and {@code Tier 2} in dark gray.
 *
 * <p>OpenComputers is not installed; the original {@code Driver}/{@code Environment} callbacks are
 * ported to {@link RTTYCardEnvironment} and can be obtained through {@link #environment}.</p>
 */
public class RttyCardItem extends Item {
    public static final String KEY_OC_DATA = "oc:data";
    public static final String KEY_NODE = "node";
    public static final String KEY_ADDRESS = "address";
    public static final int TIER = 1; // original Driver.TIER_2 = 1

    public RttyCardItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.hbm.rtty_card.desc"));
        String address = address(stack);
        if (address != null) tooltip.add(Component.literal(address).withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("Tier 2").withStyle(ChatFormatting.DARK_GRAY));
    }

    /** Reads {@code oc:data.node.address}; null when absent or empty like the original check. */
    @Nullable
    public static String address(ItemStack stack) {
        if (stack == null || !stack.hasTag()) return null;
        CompoundTag nbt = stack.getTag();
        if (nbt == null || !nbt.contains(KEY_OC_DATA, net.minecraft.nbt.Tag.TAG_COMPOUND)) return null;
        CompoundTag data = nbt.getCompound(KEY_OC_DATA);
        if (!data.contains(KEY_NODE, net.minecraft.nbt.Tag.TAG_COMPOUND)) return null;
        CompoundTag node = data.getCompound(KEY_NODE);
        if (!node.contains(KEY_ADDRESS)) return null;
        String address = node.getString(KEY_ADDRESS);
        return address.isEmpty() ? null : address;
    }

    /** Builds the ported card environment for a level, using the stored node address when present. */
    public RTTYCardEnvironment environment(ItemStack stack, Level level) {
        String address = address(stack);
        return new RTTYCardEnvironment(level, address == null ? "rtty_card" : address);
    }
}
