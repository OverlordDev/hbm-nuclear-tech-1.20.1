package com.hbm.port.item.miscitems;

import com.hbm.port.block.gases.GasExposure;
import com.hbm.port.radiation.EntityRadiation;
import com.hbm.port.sound.HbmSounds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** Port of {@code ItemCigarette} for {@code cigarette}: 30 ticks of bow-style use, 16 per stack. */
public class CigaretteItem extends Item {
    public static final int USE_DURATION = 30;

    public CigaretteItem() {
        super(new Item.Properties().stacksTo(16));
    }

    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }
    @Override public int getUseDuration(ItemStack stack) { return USE_DURATION; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player) {
            // Original onEaten decremented unconditionally, even in creative mode.
            if (!stack.isEmpty()) stack.shrink(1);
            if (!level.isClientSide) {
                // Original onEaten: 2000 black lung, 2000 asbestos and 100 RAD.
                EntityRadiation.incrementRadiation(player, 100F);
                GasExposure.incrementBlackLung(player, 2000);
                GasExposure.incrementAsbestos(player, 2000);
                HbmSounds.play(level, player.getX(), player.getY(), player.getZ(), "player.cough", 1.0F, 1.0F);
            }
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("✓ Asbestos filter").withStyle(ChatFormatting.RED));
        tooltip.add(Component.literal("✓ High in tar").withStyle(ChatFormatting.RED));
        tooltip.add(Component.literal("✓ Tobacco contains 100% Polonium-210").withStyle(ChatFormatting.RED));
        tooltip.add(Component.literal("✓ Yum").withStyle(ChatFormatting.RED));
    }
}
