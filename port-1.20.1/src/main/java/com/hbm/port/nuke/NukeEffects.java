package com.hbm.port.nuke;

import com.hbm.port.weapon.B92BeamEntity;
import com.hbm.port.weapon.BeamBulletEntity;
import com.hbm.port.weapon.BulletMK4Entity;
import com.hbm.port.weapon.grenade.EntityGrenadeUniversal;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Ocelot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of the blast half of {@code com.hbm.explosion.ExplosionNukeGeneric} that the MK5 explosion
 * calls every tick: {@code dealDamage(world, x, y, z, length * 2)}.
 *
 * <p>The original formula is kept verbatim: everything within {@code radius} whose line of sight
 * to the blast center is clear takes {@code 250 * (radius - distance) / radius} damage, catches
 * fire for 5 seconds and is pushed 0.2 blocks along the normalized offset. Exemptions are the
 * original ones that exist in the port: ocelots, the ported bullet/beam projectiles, the universal
 * grenade and creative players.</p>
 *
 * <p>1.20.1 substitutions: the original {@code ModDamageSource.nuclearBlast} has no data-driven
 * damage type in this port slice, so the vanilla explosion source is used; the original
 * {@code EntityDamageUtil.attackEntityFromNT} armor/IFrame pipeline is replaced by
 * {@link Entity#hurt}; {@code setFire(5)} becomes {@link Entity#setSecondsOnFire(int)} (1.20.1
 * counts seconds, not ticks - 5 seconds is the original 5 second burn).</p>
 */
public final class NukeEffects {
    /** {@code ExplosionNukeGeneric.dealDamage(world, x, y, z, radius, 250F)}. */
    public static void dealDamage(Level level, double x, double y, double z, double radius) {
        dealDamage(level, x, y, z, radius, NukeConfig.BLAST_MAX_DAMAGE);
    }

    public static void dealDamage(Level level, double x, double y, double z, double radius, float maxDamage) {
        AABB box = new AABB(x - radius, y - radius, z - radius, x + radius, y + radius, z + radius);
        List<Entity> entities = level.getEntities((Entity) null, box, Entity::isAlive);

        for (Entity entity : entities) {
            double dist = Math.sqrt(entity.distanceToSqr(x, y, z));
            if (dist > radius) continue;

            double entX = entity.getX();
            double entY = entity.getY() + entity.getEyeHeight();
            double entZ = entity.getZ();

            if (isExplosionExempt(entity) || isObstructed(level, x, y, z, entX, entY, entZ)) continue;

            boolean doKnockback = true;
            double damage = maxDamage * (radius - dist) / radius;
            if (entity instanceof LivingEntity living) {
                doKnockback = living.hurt(level.damageSources().explosion(null, null), (float) damage);
            } else {
                entity.hurt(level.damageSources().explosion(null, null), (float) damage);
            }

            entity.setSecondsOnFire(5);

            if (doKnockback) {
                Vec3 knock = new Vec3(entX - x, entY - y, entZ - z);
                knock = knock.normalize();
                entity.push(knock.x * 0.2D, knock.y * 0.2D, knock.z * 0.2D);
                entity.hurtMarked = true;
            }
        }
    }

    /** {@code ExplosionNukeGeneric.isExplosionExempt} restricted to the ported entity classes. */
    private static boolean isExplosionExempt(Entity entity) {
        if (entity instanceof Ocelot
                || entity instanceof B92BeamEntity
                || entity instanceof BeamBulletEntity
                || entity instanceof BulletMK4Entity
                || entity instanceof EntityGrenadeUniversal) {
            return true;
        }
        return entity instanceof Player player && player.isCreative();
    }

    /** {@code Library.isObstructed}: a block ray from the center to the entity's eyes. */
    private static boolean isObstructed(Level level, double x, double y, double z,
            double a, double b, double c) {
        HitResult hit = level.clip(new ClipContext(new Vec3(x, y, z), new Vec3(a, b, c),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, null));
        return hit.getType() != HitResult.Type.MISS;
    }

    /**
     * The blast damage table of {@code dealDamage}: {@code maxDamage * (radius - dist) / radius}.
     * Exposed so the port's contract tests can pin the original 250F curve.
     */
    public static float damageAt(double radius, double distance) {
        return (float) (NukeConfig.BLAST_MAX_DAMAGE * (radius - distance) / radius);
    }

    /** {@code EntityNukeExplosionMK5.radiate}: {@code 2_500_000F / (ticksExisted * 5 + 1)}. */
    public static float radiationAt(int ticksExisted) {
        return NukeConfig.BLAST_RADIATION / (ticksExisted * 5F + 1F);
    }

    private NukeEffects() { }
}
