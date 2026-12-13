package com.hbm.port.missile;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * Port of {@code com.hbm.items.tool.ItemDesingatorManual}: right click opens a screen with the two
 * target boxes, the target lives in the same {@code xCoord}/{@code zCoord} NBT.
 *
 * <p>The original opened a client-only GUI from {@code onItemRightClick}. The port does the same
 * through {@link DesignatorScreen#open}, and the entered coordinates travel to the server through
 * {@link DesignatorTargetMessage}, which validates the held item before writing the tag.</p>
 */
public class DesignatorManualItem extends Item implements Designator {
    public DesignatorManualItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DesignatorScreen.open(stack));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override public boolean isReady(ItemStack stack) { return stack.hasTag(); }
    @Override public int targetX(ItemStack stack) { return stack.getOrCreateTag().getInt("xCoord"); }
    @Override public int targetZ(ItemStack stack) { return stack.getOrCreateTag().getInt("zCoord"); }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (stack.hasTag()) {
            tooltip.add(Component.literal("Target Coordinates:"));
            tooltip.add(Component.literal("X: " + stack.getTag().getInt("xCoord")));
            tooltip.add(Component.literal("Z: " + stack.getTag().getInt("zCoord")));
        } else {
            tooltip.add(Component.literal("Please select a target.").withStyle(ChatFormatting.GRAY));
        }
    }
}
