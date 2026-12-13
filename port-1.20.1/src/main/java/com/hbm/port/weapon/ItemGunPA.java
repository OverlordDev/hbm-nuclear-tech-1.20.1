package com.hbm.port.weapon;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Minimal port of {@code XFactoryPA.ItemGunPA}: the power-armor melee and ranged controllers. The
 * original item only forwarded its primary/secondary inputs to the equipped power armor through
 * {@code IPAWeaponsProvider}; the power armor itself is not part of this slice, so the controllers
 * keep their exact configs and do nothing when used. {@code addInformation} was empty in the
 * original, which is why the generic quality line is suppressed here as well.
 */
public class ItemGunPA extends ItemGunBase {
    public ItemGunPA(Properties properties, WeaponQuality quality, GunConfig... configs) {
        super(properties, configs);
        this.quality = quality;
        this.qualityTooltip = false;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return InteractionResultHolder.pass(player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) { }
}
