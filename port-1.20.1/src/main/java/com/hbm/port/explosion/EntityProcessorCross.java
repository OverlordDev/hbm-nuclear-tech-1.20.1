package com.hbm.port.explosion;

import com.hbm.port.weapon.grenade.EntityGrenadeUniversal;
import com.hbm.port.weapon.BulletMK4Entity;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.ProtectionEnchantment;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

/**
 * {@code EntityProcessorCross} (and the damage formula shared with the standard processor):
 * the search box is {@code size * 2 + 1}, distance is measured to the bounding box, scaled by the
 * doubled size, knockback is {@code (1 - distanceScaled) * density} and damage is
 * {@code (int)((knockback^2 + knockback) / 2 * 8 * size + 1)} with the doubled size.
 *
 * <p>Density is the 1.7.10 {@code World.getBlockDensity} equivalent: {@link #getBlockDensity}
 * replicates the vanilla seen-percent sampling (the same code 1.20.1 keeps in
 * {@code Explosion}), and the processor takes the maximum over the seven cross nodes (centre
 * plus the six {@code nodeDist} axis nodes) exactly as the original did. The blast-protection
 * factor is {@code ProtectionEnchantment.getExplosionKnockback}, the 1.20.1 name of the
 * original {@code EnchantmentProtection.func_92092_a}; MK4 bullets and grenades are exempt
 * from knockback, and the Forge detonate event fires on the compat explosion before damage.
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

        ForgeEventFactory.onExplosionDetonate(level, explosion.compat, list, size);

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

            double enchKnockback = entity instanceof LivingEntity living
                    ? ProtectionEnchantment.getExplosionKnockbackAfterDampener(living, knockback) : knockback;
            if (shouldDealKnockback(entity)) {
                entity.push(direction.x * enchKnockback * knockbackMult,
                        direction.y * enchKnockback * knockbackMult,
                        direction.z * enchKnockback * knockbackMult);
            }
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

    /** Maximum {@link #getBlockDensity} over the cross nodes, as in the original loop. */
    public static double blockDensity(Level level, Entity entity, Vec3[] nodes) {
        double density = 0D;
        for (Vec3 node : nodes) {
            double d = getBlockDensity(level, node, entity);
            if (d > density) density = d;
        }
        return density;
    }

    /**
     * The 1.7.10 {@code World.getBlockDensity(Vec3, AxisAlignedBB)} algorithm, kept by 1.20.1
     * as the seen-percent sampling inside {@code Explosion}: sample the entity box on a grid of
     * {@code 1 / (size * 2 + 1)} steps (with the vanilla x/z centering offsets) and count the
     * samples whose collision ray to the blast point is unobstructed.
     */
    public static double getBlockDensity(Level level, Vec3 vec, Entity entity) {
        AABB aabb = entity.getBoundingBox();
        double stepX = 1.0D / ((aabb.maxX - aabb.minX) * 2.0D + 1.0D);
        double stepY = 1.0D / ((aabb.maxY - aabb.minY) * 2.0D + 1.0D);
        double stepZ = 1.0D / ((aabb.maxZ - aabb.minZ) * 2.0D + 1.0D);
        double offsetX = (1.0D - Math.floor(1.0D / stepX) * stepX) / 2.0D;
        double offsetZ = (1.0D - Math.floor(1.0D / stepZ) * stepZ) / 2.0D;
        if (stepX < 0.0D || stepY < 0.0D || stepZ < 0.0D) return 0D;
        int seen = 0;
        int total = 0;
        for (double f1 = 0.0D; f1 <= 1.0D; f1 += stepX) {
            for (double f2 = 0.0D; f2 <= 1.0D; f2 += stepY) {
                for (double f3 = 0.0D; f3 <= 1.0D; f3 += stepZ) {
                    double px = Mth.lerp(f1, aabb.minX, aabb.maxX);
                    double py = Mth.lerp(f2, aabb.minY, aabb.maxY);
                    double pz = Mth.lerp(f3, aabb.minZ, aabb.maxZ);
                    Vec3 sample = new Vec3(px + offsetX, py, pz + offsetZ);
                    if (level.clip(new ClipContext(sample, vec, ClipContext.Block.COLLIDER,
                            ClipContext.Fluid.NONE, entity)).getType() == HitResult.Type.MISS) {
                        seen++;
                    }
                    total++;
                }
            }
        }
        return (double) seen / (double) total;
    }

    /** Original exemption: MK4 bullets and grenades are not knocked back by VNT blasts. */
    public static boolean shouldDealKnockback(Entity entity) {
        if (entity instanceof BulletMK4Entity) return false;
        if (entity instanceof EntityGrenadeUniversal) return false;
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
