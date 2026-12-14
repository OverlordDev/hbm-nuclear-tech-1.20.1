package com.hbm.port.material.medical;

import com.hbm.port.sound.HbmSounds;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of the radaway, radaway_strong and radaway_flush entries from
 * {@code ItemSimpleConsumable.init()}. The original was an instant right-click consumable: on the
 * server it called {@code doRadaway}, which played {@code hbm:item.radaway}, decremented the
 * stack, returned an empty IV bag and applied {@code HbmPotion.radaway} for the item's duration
 * at amplifier 0.
 *
 * <p>{@code HbmPotion.performEffect} removed one RAD per tick for as long as the effect lasted,
 * so the reduction is gradual here as well. The empty IV bag container is not ported.</p>
 */
public class RadAwayItem extends Item {
    private final int duration;

    public RadAwayItem(int duration) {
        super(new Item.Properties());
        this.duration = duration;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            HbmSounds.playAt(player, "item.radaway", 1F, 1F);
            addOrExtend(player, MedicalRegistration.RADAWAY_EFFECT.get(), duration, 0);
            stack.shrink(1);
        }
        return InteractionResultHolder.consume(stack);
    }

    /** {@code ItemSimpleConsumable.addPotionEffect}: an active effect has its duration added. */
    private static void addOrExtend(LivingEntity entity, MobEffect effect, int duration, int amplifier) {
        MobEffectInstance active = entity.getEffect(effect);
        int total = active == null ? duration : active.getDuration() + duration;
        entity.addEffect(new MobEffectInstance(effect, total, amplifier));
    }
}
