package com.hbm.port.entity.glyphid;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.entity.mob.glyphid.EntityGlyphidBlaster}, the tier 2 ranged glyphid.
 *
 * <p>Values: hitbox 2 x 1.125, scale 1.25, 35 health, speed 1.0, 10 attack damage,
 * {@code isArmorBroken = (amount * 0.25)^2}, and the bombardier salvo scaled up to ten bombs of
 * 15 damage each with half the spread and {@code v0 = 1.25}.</p>
 */
public class EntityGlyphidBlaster extends EntityGlyphidBombardier {
    public EntityGlyphidBlaster(EntityType<? extends EntityGlyphidBlaster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, GlyphidStats.getBlaster().health)
                .add(Attributes.MOVEMENT_SPEED, GlyphidStats.getBlaster().movementSpeed())
                .add(Attributes.ATTACK_DAMAGE, GlyphidStats.getBlaster().damage);
    }

    @Override
    public double getGlyphidScale() {
        return 1.25D;
    }

    @Override
    public GlyphidStats.StatBundle getStats() {
        return GlyphidStats.getBlaster();
    }

    @Override
    public boolean isArmorBroken(float amount) {
        return this.random.nextInt(100) <= Math.min(Math.pow(amount * 0.25, 2), 100);
    }

    @Override
    public float getBombDamage() {
        return 15F;
    }

    @Override
    public int getBombCount() {
        return 10;
    }

    @Override
    public float getSpreadMult() {
        return 0.5F;
    }

    @Override
    public double getV0() {
        return 1.25D;
    }
}
