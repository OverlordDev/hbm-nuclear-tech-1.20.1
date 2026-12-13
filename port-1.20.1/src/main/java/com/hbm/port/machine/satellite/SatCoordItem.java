package com.hbm.port.machine.satellite;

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
 * Port of {@code com.hbm.items.tool.ItemSatInterface} as {@code sat_coord}: right click opens the
 * coordinate screen, whose X/Y/Z fields are sent to the server by
 * {@link SatelliteCoordsMessage} and handed to the satellite's original {@code onCoordAction}.
 *
 * <p>The original kept a {@code connected} tag on the held stack, refreshed every tick; the screen
 * in this port simply checks the orbit registry when the item is used, so the tag is not needed.</p>
 */
public class SatCoordItem extends Item implements SatChip {
    public SatCoordItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> SatCoordScreen.open(stack));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("satchip.frequency").append(Component.literal(": " + this.getFreq(stack)))
                .withStyle(ChatFormatting.AQUA));
    }
}
