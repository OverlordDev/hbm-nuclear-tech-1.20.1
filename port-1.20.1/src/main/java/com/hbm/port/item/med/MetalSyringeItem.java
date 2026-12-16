package com.hbm.port.item.med;

import com.hbm.port.sound.HbmSounds;
import java.util.List;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of the four {@code syringe_metal_*} entries of {@code ItemSyringe}: instant self-use and
 * {@code hitEntity} use on another living entity heal and/or apply the configured effects, spend
 * one syringe and return {@code syringe_metal_empty} — as the hand stack when the held stack runs
 * out on self-use, into the attacker's inventory otherwise. The original returned {@code false}
 * from {@code hitEntity}; {@code hurtEnemy} keeps that. Potion-sickness gates are skipped like in
 * the medical slice.
 */
public class MetalSyringeItem extends Item {
    /** One original effect application: effect supplier, duration ticks, 0-based amplifier. */
    public record Spec(Supplier<MobEffect> effect, int duration, int amplifier) { }

    private final float heal;
    private final List<Spec> effects;
    private final List<String> tooltip;

    public MetalSyringeItem(float heal, List<Spec> effects, List<String> tooltip) {
        super(new Item.Properties());
        this.heal = heal;
        this.effects = effects;
        this.tooltip = tooltip;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.consume(stack);
        HbmSounds.playAt(player, "item.syringe", 1.0F, 1.0F);
        apply(player, player);
        stack.shrink(1);
        if (stack.isEmpty()) {
            return InteractionResultHolder.consume(new ItemStack(MedRegistration.existingItem("syringe_metal_empty")));
        }
        MedRegistration.give(player, "syringe_metal_empty");
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!target.level().isClientSide && attacker instanceof Player player) {
            HbmSounds.play(target.level(), target.getX(), target.getY(), target.getZ(), "item.syringe", 1.0F, 1.0F);
            apply(target, player);
            stack.shrink(1);
            MedRegistration.give(player, "syringe_metal_empty");
        }
        return false;
    }

    private void apply(LivingEntity target, LivingEntity source) {
        if (heal > 0F) target.heal(heal);
        for (Spec spec : effects) {
            target.addEffect(new MobEffectInstance(spec.effect().get(), spec.duration(), spec.amplifier()));
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        for (String line : this.tooltip) tooltip.add(Component.literal(line));
    }
}
