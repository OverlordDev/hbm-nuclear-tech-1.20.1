package com.hbm.port.item.med;

import com.hbm.port.radiation.RadiationRegistration;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ModItems.med_bag} from {@code ItemSyringe.onItemRightClick}: instant use, sets
 * health to the maximum, removes blindness, nausea, mining fatigue, hunger, slowness, poison,
 * weakness and wither plus the radiation effect, and consumes one item with no container return.
 * The potion-sickness gate is skipped like in the medical slice.
 */
public class MedBagItem extends Item {
    public MedBagItem() {
        super(new Item.Properties());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            player.setHealth(player.getMaxHealth());
            for (MobEffect effect : new MobEffect[]{
                    MobEffects.BLINDNESS, MobEffects.CONFUSION, MobEffects.DIG_SLOWDOWN,
                    MobEffects.HUNGER, MobEffects.MOVEMENT_SLOWDOWN, MobEffects.POISON,
                    MobEffects.WEAKNESS, MobEffects.WITHER, RadiationRegistration.RADIATION_EFFECT.get()}) {
                player.removeEffect(effect);
            }
            stack.shrink(1);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Full heal, regardless of max health"));
        tooltip.add(Component.literal("Removes negative effects"));
    }
}
