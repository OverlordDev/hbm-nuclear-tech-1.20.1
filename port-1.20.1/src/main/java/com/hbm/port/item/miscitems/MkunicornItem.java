package com.hbm.port.item.miscitems;

import com.hbm.port.sound.HbmSounds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Port of {@code ItemSyringe}'s {@code syringe_mkunicorn} branch: sets three hours of contagion. */
public class MkunicornItem extends Item {
    public MkunicornItem() {
        super(new Item.Properties().stacksTo(64));
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        Level level = target.level();
        if (!level.isClientSide) {
            Contagion.setContagion(target, Contagion.MKU_TICKS);
            HbmSounds.play(level, target.getX(), target.getY(), target.getZ(), "item.syringe", 1.0F, 1.0F);
            if (!stack.isEmpty()) stack.shrink(1);
        }
        // Original ItemSyringe.hitEntity always returns false for this branch.
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("?").withStyle(ChatFormatting.RED));
    }
}
