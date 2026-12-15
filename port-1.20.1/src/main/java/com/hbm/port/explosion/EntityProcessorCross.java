package com.hbm.port.explosion;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * {@code EntityProcessorCross} (and the damage formula shared with the standard processor):
 * the search box is {@code size * 2 + 1}, distance is measured to the bounding box, scaled by the
 * doubled size, knockback is {@code (1 - distanceScaled) * density} and damage is
 * {@code (int)((knockback^2 + knockback) / 2 * 8 * size + 1)} with the doubled size.
 *
 * <p>1.20.1 has no {@code World.getBlockDensity}; density is the fraction of the seven cross
 * nodes (centre plus the six {@code nodeDist} axis nodes, as in the original) with an unobstructed
 * line to the entity center, so open air is exactly 1 and a fully walled-in target is 0. The
 * blast-protection knockback reduction and the bullet/grenade knockback exemption of the original
 * have no port equivalent here and are skipped.
 */
public class EntityProcessorCross implements IEntityProcessor {
    protected double nodeDist = 2D;
    protected IEntityRangeMutator range;
    protected ICustomDamageHandler damage;
    protected double knockbackMult = 1D;
    protected boolean allowSelfDamage = false;

    public EntityProcessorCross() {
        this(0);
    }

    public EntityProcessorCross(double nodeDist) {
        this.nodeDist = nodeDist;
    }

    public EntityProcessorCross setAllowSelfDamage() {
        this.allowSelfDamage = true;
        return this;
    }

    public EntityProcessorCross setKnockback(double mult) {
        this.knockbackMult = mult;
        return this;
    }

    public EntityProcessorCross withRangeMod(float mod) {
        range = (explosion, rangeValue) -> rangeValue * mod;
        return this;
    }

    public EntityProcessorCross withDamageMod(ICustomDamageHandler damage) {
        this.damage = damage;
        return this;
    }

    @Override
    public Map<Player, Vec3> process(ExplosionVNT explosion, Level level, double x, double y, double z, float size) {
        Map<Player, Vec3> affectedPlayers = new HashMap<>();
        size *= 2.0F;
        if (range != null) size = range.mutateRange(explosion, size);

        AABB box = new AABB(x - size - 1D, y - size - 1D, z - size - 1D,
                x + size + 1D, y + size + 1D, z + size + 1D);
        List<Entity> list = level.getEntities(allowSelfDamage ? null : explosion.exploder, box, Entity::isAlive);

        Vec3[] nodes;
        if (nodeDist > 0) {
            nodes = new Vec3[7];
            nodes[0] = new Vec3(x, y, z);
            int index = 1;
            for (Direction direction : Direction.values()) {
                nodes[index++] = new Vec3(x + direction.getStepX() * nodeDist,
                        y + direction.getStepY() * nodeDist, z + direction.getStepZ() * nodeDist);
            }
        } else {
            nodes = new Vec3[] {new Vec3(x, y, z)};
        }

        Map<Entity, Float> damageMap = new HashMap<>();
        for (Entity entity : list) {
            double distanceScaled = distanceScaled(entity, x, y, z, size);
            if (distanceScaled > 1D) continue;

            Vec3 delta = new Vec3(entity.getX() - x, entity.getY() + entity.getEyeHeight() - y,
                    entity.getZ() - z);
            double distance = delta.length();
            if (distance == 0D) continue;
            Vec3 direction = delta.scale(1D / distance);
            double density = blockDensity(level, entity, nodes);
            double knockback = (1D - distanceScaled) * density;

            float dmg = calculateDamage(distanceScaled, density, knockback, size);
            damageMap.merge(entity, dmg, Math::max);

            entity.push(direction.x * knockback * knockbackMult,
                    direction.y * knockback * knockbackMult, direction.z * knockback * knockbackMult);
            entity.hurtMarked = true;
            if (entity instanceof Player player) {
                affectedPlayers.put(player, new Vec3(direction.x * knockback * knockbackMult,
                        direction.y * knockback * knockbackMult, direction.z * knockback * knockbackMult));
            }
        }

        for (Map.Entry<Entity, Float> entry : damageMap.entrySet()) {
            Entity entity = entry.getKey();
            attackEntity(entity, explosion, entry.getValue());
            if (damage != null) {
                damage.handleAttack(explosion, entity, distanceScaled(entity, x, y, z, size));
            }
        }
        return affectedPlayers;
    }

    static double distanceScaled(Entity entity, double x, double y, double z, double size) {
        AABB bounds = entity.getBoundingBox();
        double xDist = bounds.minX <= x && bounds.maxX >= x ? 0D
                : Math.min(Math.abs(bounds.minX - x), Math.abs(bounds.maxX - x));
        double yDist = bounds.minY <= y && bounds.maxY >= y ? 0D
                : Math.min(Math.abs(bounds.minY - y), Math.abs(bounds.maxY - y));
        double zDist = bounds.minZ <= z && bounds.maxZ >= z ? 0D
                : Math.min(Math.abs(bounds.minZ - z), Math.abs(bounds.maxZ - z));
        return Math.sqrt(xDist * xDist + yDist * yDist + zDist * zDist) / size;
    }

    /** Fraction of the cross nodes with line of sight to the entity center (1 in open air). */
    static double blockDensity(Level level, Entity entity, Vec3[] nodes) {
        Vec3 to = new Vec3(entity.getX(), entity.getY() + entity.getEyeHeight(), entity.getZ());
        int clear = 0;
        for (Vec3 node : nodes) {
            HitResult hit = level.clip(new ClipContext(node, to, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, entity));
            if (hit.getType() == HitResult.Type.MISS) clear++;
        }
        return (double) clear / nodes.length;
    }

    public static boolean shouldDealKnockback(Entity entity) {
        return true;
    }

    public void attackEntity(Entity entity, ExplosionVNT source, float amount) {
        entity.hurt(explosionSource(source.level, source.exploder), amount);
    }

    /** The original shared formula, with the doubled size. */
    public float calculateDamage(double distanceScaled, double density, double knockback, float size) {
        return (float) ((int) ((knockback * knockback + knockback) / 2D * 8D * size + 1D));
    }

    public static DamageSource explosionSource(Level level, Entity exploder) {
        return level.damageSources().explosion(exploder,
                exploder instanceof LivingEntity living ? living : null);
    }
}
