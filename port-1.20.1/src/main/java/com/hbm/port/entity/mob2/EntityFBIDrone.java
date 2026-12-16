package com.hbm.port.entity.mob2;

import com.hbm.port.weapon.grenade.EntityGrenadeUniversal;
import com.hbm.port.weapon.grenade.GrenadeFilling;
import com.hbm.port.weapon.grenade.GrenadeFuze;
import com.hbm.port.weapon.grenade.GrenadeShell;
import com.hbm.port.weapon.grenade.ItemGrenadeUniversal;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.entity.mob.EntityFBIDrone}: a 35 health UFO-base quadcopter that drops
 * FRAG/HE/S7 grenades when its target is within 5 blocks horizontally and at least 3 below it,
 * with a 60 tick cooldown.
 */
public class EntityFBIDrone extends EntityUFOBase {
    private int attackCooldown;
    public int lastAttackCooldown;

    public EntityFBIDrone(EntityType<? extends EntityFBIDrone> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 35.0D);
    }

    public int attackCooldown() { return this.attackCooldown; }

    @Override
    protected int getScanRange() {
        return 100;
    }

    @Override
    protected int targetHeightOffset() {
        return 7 + this.random.nextInt(4);
    }

    @Override
    protected int wanderHeightOffset() {
        return 7 + this.random.nextInt(4);
    }

    @Override
    protected void updateEntityActionState() {
        super.updateEntityActionState();
        if (this.courseChangeCooldown > 0) this.courseChangeCooldown--;
        if (this.scanCooldown > 0) this.scanCooldown--;
        if (!this.level().isClientSide()) {
            if (this.attackCooldown > 0) this.attackCooldown--;
            this.lastAttackCooldown = this.attackCooldown;
            if (this.target != null && this.attackCooldown <= 0) {
                Vec3 vec = new Vec3(this.getX() - this.target.getX(), this.getY() - this.target.getY(),
                        this.getZ() - this.target.getZ());
                if (Math.abs(vec.x) < 5.0D && Math.abs(vec.z) < 5.0D && vec.y > 3.0D) {
                    this.attackCooldown = 60;
                    this.lastAttackCooldown = 60;
                    ItemStack stack = ItemGrenadeUniversal.make(GrenadeShell.FRAG, GrenadeFilling.HE, GrenadeFuze.S7);
                    EntityGrenadeUniversal grenade = new EntityGrenadeUniversal(this.level(), stack);
                    grenade.setThrower(this);
                    grenade.setPos(this.getX(), this.getY(), this.getZ());
                    this.level().addFreshEntity(grenade);
                }
            }
        }
        if (this.courseChangeCooldown > 0) {
            approachPosition(this.target == null ? 0.25D : 0.5D);
        }
    }
}
