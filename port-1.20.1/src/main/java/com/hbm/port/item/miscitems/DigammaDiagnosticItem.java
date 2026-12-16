package com.hbm.port.item.miscitems;

import com.hbm.port.block.rad2.Digamma;
import com.hbm.port.sound.HbmSounds;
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

/** Port of {@code ItemDigammaDiagnostic}: right-click plays techBoop and prints four digamma lines. */
public class DigammaDiagnosticItem extends Item {
    public DigammaDiagnosticItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            HbmSounds.play(level, player.getX(), player.getY(), player.getZ(), "item.techBoop", 1.0F, 1.0F);
            printDiagnosticData(player);
        }
        return InteractionResultHolder.success(stack);
    }

    /** {@code ContaminationUtil.printDiagnosticData}. */
    public static void printDiagnosticData(Player player) {
        double digamma = ((int) (Digamma.get(player) * 100D)) / 100D;
        double halflife = ((int) ((1D - Math.pow(0.5D, digamma)) * 10000D)) / 100D;
        player.sendSystemMessage(Component.literal("===== Ϝ ")
                .append(Component.translatable("digamma.title"))
                .append(Component.literal(" Ϝ =====")).withStyle(ChatFormatting.DARK_PURPLE));
        player.sendSystemMessage(Component.translatable("digamma.playerDigamma")
                .append(Component.literal(" " + digamma + " DRX").withStyle(ChatFormatting.RED))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        player.sendSystemMessage(Component.translatable("digamma.playerHealth")
                .append(Component.literal(" " + halflife + "%").withStyle(ChatFormatting.RED))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        player.sendSystemMessage(Component.translatable("digamma.playerRes")
                .append(Component.literal(" N/A").withStyle(ChatFormatting.BLUE))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, java.util.List<Component> tooltip,
            TooltipFlag flag) {
    }
}
