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
 * Port of {@code ModItems.syringe_taint} from {@code ItemSyringe}: instant self-use and hit use
 * apply taint for 60 seconds and nausea for five seconds, spend one syringe and return both
 * {@code syringe_metal_empty} and {@code bottle2_empty} to the source's inventory. The original
 * added the empties outside its server check; the port is server-only.
 */
public class TaintSyringeItem extends Item {
    public TaintSyringeItem() {
        super(new Item.Properties());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.consume(stack);
        HbmSounds.playAt(player, "item.syringe", 1.0F, 1.0F);
        apply(player);
        stack.shrink(1);
        giveEmpties(player);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!target.level().isClientSide && attacker instanceof Player player) {
            HbmSounds.play(target.level(), target.getX(), target.getY(), target.getZ(), "item.syringe", 1.0F, 1.0F);
            apply(target);
            stack.shrink(1);
            giveEmpties(player);
        }
        return false;
    }

    private void apply(LivingEntity target) {
        target.addEffect(new MobEffectInstance(MedRegistration.TAINT_EFFECT.get(), 60 * 20, 0));
        target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 5 * 20, 0));
    }

    private static void giveEmpties(Player player) {
        MedRegistration.give(player, "syringe_metal_empty");
        MedRegistration.give(player, "bottle2_empty");
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Tainted I for 60 seconds"));
        tooltip.add(Component.literal("Nausea I for 5 seconds"));
        tooltip.add(Component.literal("Cloud damage + taint = tainted heart effect"));
    }
}
