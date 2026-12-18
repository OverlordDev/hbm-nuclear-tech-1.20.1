package com.hbm.port.entity.glyphid;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.mob.glyphid.EntityGlyphidBombardier}, tier 1 ranged.
 *
 * <p>Values: hitbox 1.75 x 1.0 (the base size), only the base armour break chance
 * {@code (amount * 0.6)^2}, the base scale 1.0, 15 health, speed 1.0 and 2 attack damage. Every
 * 20 ticks it records the target position, and every 60 ticks it lobs the original salvo: five
 * acid bombs, {@code v0 = 1}, gravity 0.04, the low arc for targets within 20 blocks and the high
 * arc beyond, 60 or 20 ticks of prediction, the {@code len < 3} guard, {@code i * 1.0} spread and
 * 5 damage per bomb.</p>
 */
public class EntityGlyphidBombardier extends EntityGlyphid {
    protected Entity lastTarget;
    protected double lastX;
    protected double lastY;
    protected double lastZ;

    public EntityGlyphidBombardier(EntityType<? extends EntityGlyphidBombardier> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, GlyphidStats.getBombardier().health)
                .add(Attributes.MOVEMENT_SPEED, GlyphidStats.getBombardier().movementSpeed())
                .add(Attributes.ATTACK_DAMAGE, GlyphidStats.getBombardier().damage);
    }

    @Override
    public GlyphidStats.StatBundle getStats() {
        return GlyphidStats.getBombardier();
    }

    @Override
    public void tick() {
        super.tick();
        Entity target = getTarget();
        if (this.level().isClientSide || !(target instanceof LivingEntity)) return;

        if (this.tickCount % 20 == 0) {
            this.lastTarget = target;
            this.lastX = target.getX();
            this.lastY = target.getY();
            this.lastZ = target.getZ();
        }

        if (this.tickCount % 60 == 1) {
            fireSalvo(target);
        }
    }

    /** The original salvo: prediction, arc selection, pitch solution and the bomb spread. */
    protected void fireSalvo(Entity target) {
        boolean topAttack = false;

        double velX = target.getX() - this.lastX;
        double velY = target.getY() - this.lastY;
        double velZ = target.getZ() - this.lastZ;
        if (this.lastTarget != target || new Vec3(velX, velY, velZ).length() > 30) velX = velY = velZ = 0D;

        if (distanceTo(target) > 20F) topAttack = true;

        int prediction = topAttack ? 60 : 20;
        Vec3 delta = new Vec3(target.getX() - getX() + velX * prediction,
                (target.getY() + target.getBbHeight() / 2) - (getY() + 1) + velY * prediction,
                target.getZ() - getZ() + velZ * prediction);
        double len = delta.length();
        if (len < 3) return;

        double targetYaw = -Math.atan2(delta.x, delta.z);
        double x = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        double y = delta.y;
        double v0 = getV0();
        double v02 = v0 * v0;
        double g = 0.04D;
        double upperLower = topAttack ? 1 : -1;
        double targetPitch = Math.atan((v02 + Math.sqrt(v02 * v02 - g * (g * x * x + 2 * y * v02)) * upperLower)
                / (g * x));

        if (Double.isNaN(targetPitch)) return;
        Vec3 fireVec = new Vec3(v0, 0D, 0D)
                .zRot((float) -targetPitch)
                .yRot((float) -(targetYaw + Math.PI * 0.5D));

        for (int i = 0; i < getBombCount(); i++) {
            GlyphidAcidBombEntity bomb = new GlyphidAcidBombEntity(
                    GlyphidRegistration.ACID_BOMB.get(), getX(), getY() + 1, getZ(), this.level());
            bomb.setOwner(this);
            bomb.shoot(fireVec.x, fireVec.y, fireVec.z, (float) v0, i * getSpreadMult());
            bomb.damage = getBombDamage();
            this.level().addFreshEntity(bomb);
        }
        swing(net.minecraft.world.InteractionHand.MAIN_HAND);
    }

    public float getBombDamage() {
        return 5F;
    }

    public int getBombCount() {
        return 5;
    }

    public float getSpreadMult() {
        return 1F;
    }

    public double getV0() {
        return 1D;
    }
}
