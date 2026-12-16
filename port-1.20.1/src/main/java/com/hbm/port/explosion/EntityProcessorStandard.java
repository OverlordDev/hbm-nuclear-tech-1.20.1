package com.hbm.port.explosion;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.ProtectionEnchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.ForgeEventFactory;

/**
 * {@code EntityProcessorStandard} (deprecated in the original in favour of the cross processors,
 * but still the one the nuclear glyphid and {@code makeStandard}/{@code makeAmat} use): single
 * centre node density (the exact {@code getBlockDensity} sampling of the cross processor),
 * damage applied inline per entity, blast-protection knockback factor, and the Forge detonate
 * event on the compat explosion.
 */
public class EntityProcessorStandard implements IEntityProcessor {
    protected IEntityRangeMutator range;
    protected ICustomDamageHandler damage;
    protected boolean allowSelfDamage = false;

    public EntityProcessorStandard withRangeMod(float mod) {
        range = (explosion, rangeValue) -> rangeValue * mod;
        return this;
    }

    public EntityProcessorStandard withDamageMod(ICustomDamageHandler damage) {
        this.damage = damage;
        return this;
    }

    public EntityProcessorStandard allowSelfDamage() {
        this.allowSelfDamage = true;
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
        Vec3[] nodes = {new Vec3(x, y, z)};

        for (Entity entity : list) {
            // The standard processor scales by the distance to the entity position, not its box.
            double distanceScaled = entity.position().distanceTo(new Vec3(x, y, z)) / size;
            if (distanceScaled > 1D) continue;

            Vec3 delta = new Vec3(entity.getX() - x, entity.getY() + entity.getEyeHeight() - y,
                    entity.getZ() - z);
            double distance = delta.length();
            if (distance == 0D) continue;
            Vec3 direction = delta.scale(1D / distance);
            double density = EntityProcessorCross.blockDensity(level, entity, nodes);
            double knockback = (1D - distanceScaled) * density;

            entity.hurt(EntityProcessorCross.explosionSource(level, explosion.exploder),
                    calculateDamage(distanceScaled, density, knockback, size));
            double enchKnockback = entity instanceof LivingEntity living
                    ? ProtectionEnchantment.getExplosionKnockbackAfterDampener(living, knockback) : knockback;
            entity.push(direction.x * enchKnockback, direction.y * enchKnockback,
                    direction.z * enchKnockback);
            entity.hurtMarked = true;

            if (entity instanceof Player player) {
                affectedPlayers.put(player, new Vec3(direction.x * knockback,
                        direction.y * knockback, direction.z * knockback));
            }
            if (damage != null) damage.handleAttack(explosion, entity, distanceScaled);
        }
        return affectedPlayers;
    }

    public float calculateDamage(double distanceScaled, double density, double knockback, float size) {
        return (float) ((int) ((knockback * knockback + knockback) / 2D * 8D * size + 1D));
    }
}
