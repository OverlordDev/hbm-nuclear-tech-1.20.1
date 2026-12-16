package com.hbm.port.item.med;

import com.hbm.port.sound.HbmSounds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code syringe_antidote}, {@code syringe_poison} and {@code syringe_awesome} from
 * {@code ItemSimpleConsumable}: instant self-use and hit use effect the target, spend one syringe
 * and return {@code syringe_empty} to the source's inventory. Poison relies on the random
 * self/other source choice: both original sources deal the same bypass-armor 30 damage, so the
 * port merges them into {@code hbm:euthanized} (see {@link MedDamage}). Awesome applies the
 * original ten 50-second effects (1.7.10 {@code field_76434_w} is health boost and
 * {@code field_76444_x} is absorption) plus five seconds of nausea and the {@code radx} marker.
 */
public class SimpleSyringeItem extends Item {
    public enum Kind { ANTIDOTE, POISON, AWESOME }

    private final Kind kind;
    private final List<String> tooltip;

    public SimpleSyringeItem(Kind kind, List<String> tooltip) {
        this(kind, tooltip, new Item.Properties());
    }

    public SimpleSyringeItem(Kind kind, List<String> tooltip, Item.Properties properties) {
        super(properties);
        this.kind = kind;
        this.tooltip = tooltip;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.consume(stack);
        apply(player, player);
        stack.shrink(1);
        MedRegistration.give(player, "syringe_empty");
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!target.level().isClientSide && attacker instanceof Player player) {
            apply(target, player);
            stack.shrink(1);
            MedRegistration.give(player, "syringe_empty");
        }
        return false;
    }

    private void apply(LivingEntity target, LivingEntity source) {
        HbmSounds.play(source.level(), source.getX(), source.getY(), source.getZ(), "item.syringe", 1.0F, 1.0F);
        switch (kind) {
            case ANTIDOTE -> target.removeAllEffects();
            case POISON -> target.hurt(MedDamage.euthanized(target.level(), source), 30F);
            case AWESOME -> {
                target.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 50 * 20, 9));
                target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 50 * 20, 9));
                target.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 50 * 20, 0));
                target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 50 * 20, 24));
                target.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 50 * 20, 9));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 50 * 20, 6));
                target.addEffect(new MobEffectInstance(MobEffects.JUMP, 50 * 20, 9));
                target.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 50 * 20, 9));
                target.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 50 * 20, 4));
                target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 5 * 20, 4));
                target.addEffect(new MobEffectInstance(MedRegistration.radxEffect(), 50 * 20, 9));
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        for (String line : this.tooltip) tooltip.add(Component.literal(line));
    }
}
