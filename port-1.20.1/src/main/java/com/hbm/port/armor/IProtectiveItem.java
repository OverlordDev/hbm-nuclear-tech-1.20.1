package com.hbm.port.armor;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Port of {@code com.hbm.items.IProtectiveItem}: a held item that contributes DT/DR. */
public interface IProtectiveItem {
    float[] getCurrentDTDR(ItemStack stack, LivingEntity entity, DamageSource damage, float amount,
            float pierceDT, float pierce);
}
