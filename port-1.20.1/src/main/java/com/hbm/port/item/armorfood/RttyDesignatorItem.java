package com.hbm.port.item.armorfood;

import com.hbm.port.api.rtty.ROR;
import com.hbm.port.api.rtty.RTTYSystem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * Port of {@code ItemRTTYDesignator} ({@code rtty_designator}): stack 1. Sneak-use on the
 * client opens the 184x42 channel screen ({@code gui_rtty_designator.png}); a non-sneaking
 * server use with a channel set casts a 300-block block ray (the original
 * {@code Library.rayTrace(player, 300, 1)}) and broadcasts the adjacent block coordinates
 * {@code x:y:z} on the channel through the ported {@code RTTYSystem}, using the original
 * {@code IRORInteractive.PARAM_SEPARATOR}. Tooltip lines are the original red "No channel set!"
 * or yellow "Channel: ...". The original recipe needs the unported {@code rangefinder}, so no
 * crafting recipe is added.
 */
public class RttyDesignatorItem extends Item {
    public static final String KEY_CHANNEL = "chan";

    public RttyDesignatorItem() {
        super(new Item.Properties().stacksTo(1));
    }

    public static boolean hasChannel(ItemStack stack) {
        return stack.hasTag() && stack.getTag().contains(KEY_CHANNEL);
    }

    public static String channel(ItemStack stack) {
        return hasChannel(stack) ? stack.getTag().getString(KEY_CHANNEL) : "";
    }

    public static void setChannel(ItemStack stack, String channel) {
        stack.getOrCreateTag().putString(KEY_CHANNEL, channel == null ? "" : channel);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (level.isClientSide) {
                String initial = channel(stack);
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> RttyClientHooks.open(false, initial));
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (!level.isClientSide && hasChannel(stack)) {
            Vec3 start = player.getEyePosition(1F);
            Vec3 end = start.add(player.getViewVector(1F).scale(300D));
            BlockHitResult hit = level.clip(new ClipContext(start, end,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
            if (hit.getType() == HitResult.Type.BLOCK) {
                var target = hit.getBlockPos().relative(hit.getDirection());
                String coords = target.getX() + ROR.PARAM_SEPARATOR + target.getY()
                        + ROR.PARAM_SEPARATOR + target.getZ();
                RTTYSystem.broadcast(level, channel(stack), coords);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        if (!hasChannel(stack) || channel(stack).isEmpty()) {
            lines.add(Component.literal("No channel set!").withStyle(ChatFormatting.RED));
        } else {
            lines.add(Component.literal("Channel: " + channel(stack)).withStyle(ChatFormatting.YELLOW));
        }
    }
}
