package com.hbm.port.item.armorfood;

import com.hbm.port.api.rtty.RTTYSystem;
import com.hbm.port.explosion.EntityProcessorCrossSmooth;
import com.hbm.port.explosion.ExplosionEffectWeapon;
import com.hbm.port.explosion.ExplosionVNT;
import com.hbm.port.explosion.PlayerProcessorStandard;
import com.hbm.port.overlay.InformHud;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * Port of {@code ItemRTTYPager} ({@code rtty_pager}): stack 1. Use on the client opens the
 * 184x42 channel screen ({@code gui_rtty_pager.png}); the server tick listens on the stored
 * channel with {@code RTTYSystem.listen} and, when the channel timestamp is fresh
 * ({@code >= gameTime - 1}), either triggers the original {@code selfdestruct} explosion
 * ({@code ExplosionVNT(..., 5)} with {@code EntityProcessorCrossSmooth(1, 50)} pierced at
 * 5/0.5, standard player processor and the weapon FX) and consumes the pager, or sends the
 * original gold/yellow {@code [ channel (ticksExisted % 1000) ] signal} inform message on
 * dynamic slot {@code 1000 + slot} for 5000 ms. Tooltip is the original channel status pair.
 */
public class RttyPagerItem extends Item {
    public RttyPagerItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            String initial = RttyDesignatorItem.channel(stack);
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> RttyClientHooks.open(true, initial));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player player)) return;
        if (!RttyDesignatorItem.hasChannel(stack)) return;
        String channelFreq = RttyDesignatorItem.channel(stack);
        RTTYSystem.RTTYChannel channel = RTTYSystem.listen(level, channelFreq);
        if (channel == null || channel.timeStamp < level.getGameTime() - 1L) return;
        int alive = player.tickCount % 1000;
        String text = ChatFormatting.GOLD + "[ " + channelFreq + " (" + alive + ") ] "
                + ChatFormatting.YELLOW + channel.signal;
        if ("selfdestruct".equals(String.valueOf(channel.signal))) {
            ExplosionVNT explosion = new ExplosionVNT(level, player.getX(),
                    player.getY() + player.getBbHeight() / 2D, player.getZ(), 5F, null);
            explosion.setEntityProcessor(new EntityProcessorCrossSmooth(1, 50).setupPiercing(5F, 0.5F));
            explosion.setPlayerProcessor(new PlayerProcessorStandard());
            explosion.setSFX(new ExplosionEffectWeapon(10, 2.5F, 1F));
            explosion.explode();
            stack.shrink(1);
            return;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            InformHud.send(serverPlayer, Component.literal(text), 1000 + slot, 5000);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        if (!RttyDesignatorItem.hasChannel(stack) || RttyDesignatorItem.channel(stack).isEmpty()) {
            lines.add(Component.literal("No channel set!").withStyle(ChatFormatting.RED));
        } else {
            lines.add(Component.literal("Channel: " + RttyDesignatorItem.channel(stack))
                    .withStyle(ChatFormatting.YELLOW));
        }
    }
}
