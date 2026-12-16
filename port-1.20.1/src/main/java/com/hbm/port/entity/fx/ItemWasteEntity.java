package com.hbm.port.entity.fx;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Port of {@code EntityItemWaste}: indestructible item entity (never hurtable, immune to damage). */
public class ItemWasteEntity extends ItemEntity {
    public ItemWasteEntity(EntityType<? extends ItemWasteEntity> type, Level level) {
        super(type, level);
    }

    public ItemWasteEntity(Level level, double x, double y, double z, ItemStack stack) {
        this(FxEntityRegistration.ITEM_WASTE.get(), level);
        this.setPos(x, y, z);
        this.setItem(stack);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return true;
    }
}
