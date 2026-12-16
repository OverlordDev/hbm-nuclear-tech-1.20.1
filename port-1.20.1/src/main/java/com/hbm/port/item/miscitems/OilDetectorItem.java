package com.hbm.port.item.miscitems;

import com.hbm.port.machine.oil.OilRegistration;
import com.hbm.port.sound.HbmSounds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Port of {@code ItemOilDetector}: exact vertical scan pattern and the three coloured chat hints. */
public class OilDetectorItem extends Item {
    public OilDetectorItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean oil = false;
        boolean direct = false;
        int x = (int) Math.floor(player.getX());
        int y = (int) Math.floor(player.getY());
        int z = (int) Math.floor(player.getZ());
        for (int i = y + 15; i > 5; i--) if (isOil(level, x, i, z)) direct = true;
        for (int i = y + 15; i > 5; i--) if (isOil(level, x + 5, i, z)) oil = true;
        for (int i = y + 15; i > 5; i--) if (isOil(level, x - 5, i, z)) oil = true;
        for (int i = y + 15; i > 5; i--) if (isOil(level, x, i, z + 5)) oil = true;
        for (int i = y + 15; i > 5; i--) if (isOil(level, x, i, z - 5)) oil = true;
        for (int i = y + 15; i > 10; i--) if (isOil(level, x + 10, i, z)) oil = true;
        for (int i = y + 15; i > 10; i--) if (isOil(level, x - 10, i, z)) oil = true;
        for (int i = y + 15; i > 10; i--) if (isOil(level, x, i, z + 10)) oil = true;
        for (int i = y + 15; i > 10; i--) if (isOil(level, x, i, z - 10)) oil = true;
        for (int i = y + 15; i > 5; i--) if (isOil(level, x + 5, i, z + 5)) oil = true;
        for (int i = y + 15; i > 5; i--) if (isOil(level, x - 5, i, z + 5)) oil = true;
        for (int i = y + 15; i > 5; i--) if (isOil(level, x + 5, i, z - 5)) oil = true;
        for (int i = y + 15; i > 5; i--) if (isOil(level, x - 5, i, z - 5)) oil = true;
        if (direct) oil = true;
        if (!level.isClientSide) {
            String key;
            ChatFormatting color;
            if (direct) {
                key = "item.oil_detector.bullseye";
                color = ChatFormatting.DARK_GREEN;
            } else if (oil) {
                key = "item.oil_detector.detected";
                color = ChatFormatting.GOLD;
            } else {
                key = "item.oil_detector.noOil";
                color = ChatFormatting.RED;
            }
            player.sendSystemMessage(Component.translatable(key).withStyle(color));
        }
        HbmSounds.play(level, player.getX(), player.getY(), player.getZ(), "item.techBleep", 1.0F, 1.0F);
        player.swing(hand, true);
        return InteractionResultHolder.success(stack);
    }

    private static boolean isOil(Level level, int x, int y, int z) {
        return level.getBlockState(new BlockPos(x, y, z)).is(OilRegistration.ORE_OIL.get());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.oil_detector.desc1"));
        tooltip.add(Component.translatable("item.oil_detector.desc2"));
    }
}
