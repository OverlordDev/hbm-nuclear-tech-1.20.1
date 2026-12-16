package com.hbm.port.item.armorfood;

import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Shared digamma dose access for the ported pills ({@code xanax}, {@code fmn}, {@code five_htp}).
 * It mirrors {@code HbmLivingProps.getDigamma}/{@code setDigamma} exactly as the ported
 * {@code Digamma} helper does: the dose is the {@code hfr_digamma} persistent float and the
 * maximum-health penalty is the persistent modifier with UUID
 * {@code 2a3d8aec-5ab9-4218-9b8b-ca812bdf378b}, amount {@code pow(0.5, digamma) - 1} multiplied
 * onto total health.
 */
final class DigammaSupport {
    static final UUID MODIFIER_ID = UUID.fromString("2a3d8aec-5ab9-4218-9b8b-ca812bdf378b");
    static final String NBT_KEY = "hfr_digamma";

    private DigammaSupport() { }

    static float get(LivingEntity entity) {
        return entity.getPersistentData().getFloat(NBT_KEY);
    }

    static void set(LivingEntity entity, float digamma) {
        if (entity.level().isClientSide) return;
        float dose = Math.max(0F, Math.min(10F, digamma));
        entity.getPersistentData().putFloat(NBT_KEY, dose);
        AttributeInstance health = entity.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.removeModifier(MODIFIER_ID);
            health.addPermanentModifier(new AttributeModifier(MODIFIER_ID, "digamma",
                    (float) Math.pow(0.5D, dose) - 1F, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
        if (entity.getMaxHealth() > 0F && entity.getHealth() > entity.getMaxHealth()) {
            entity.setHealth(entity.getMaxHealth());
        }
    }
}
