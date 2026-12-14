package com.hbm.port.block.matblocks2;

import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import com.hbm.port.material.armor.HbmArmorItem;
import com.hbm.port.material.armor.mask.MaskProtection;
import com.hbm.port.radiation.source.HazardRegistry;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** OreDictManager.DictFrame and the explicit schrabidium fuel hazard use the same block multiplier. */
final class HazardStorageItem extends BlockItem {
    enum Effect { HOT, HYDROACTIVE, BLINDING }

    private final Effect effect;
    private final int strength;

    HazardStorageItem(Block block, Properties properties, Effect effect, int base) {
        super(block, properties);
        this.effect = effect;
        this.strength = (int) (base * HazardRegistry.BLOCK);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || stack.isEmpty() || !(entity instanceof LivingEntity living)) return;
        switch (effect) {
            case HOT -> {
                if (!living.isInWaterOrRain()) living.setSecondsOnFire(strength);
            }
            case BLINDING -> {
                ItemStack helmet = living.getItemBySlot(EquipmentSlot.HEAD);
                if (MaskProtection.hasProtection(helmet, HazardClass.LIGHT)) return;
                if (helmet.getItem() instanceof HbmArmorItem armor && armor.getAbilities().hazardClasses().contains(HazardClass.LIGHT)) return;
                living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, strength));
            }
            case HYDROACTIVE -> {
                if (!living.isInWaterOrRain()) return;
                stack.setCount(0);
                level.explode(null, living.getX(), living.getEyeY(), living.getZ(), strength, false, Level.ExplosionInteraction.BLOCK);
            }
        }
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (effect != Effect.HYDROACTIVE || entity.level().isClientSide || entity.isRemoved()) return false;
        if (!entity.isInWaterOrRain() && !entity.level().isWaterAt(entity.blockPosition())) return false;
        entity.discard();
        entity.level().explode(null, entity.getX(), entity.getY(0.5), entity.getZ(), strength, false, Level.ExplosionInteraction.BLOCK);
        return true;
    }
}
