package com.hbm.port.entity.mob;

import net.minecraft.core.BlockPos;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Sphere conversion plus entity damage for the volatile and gold creepers.
 *
 * <p>The originals fire {@code ExplosionVNT} with {@code BlockAllocatorBulkie(60, 16/32)},
 * {@code BlockMutatorBulkie} mutating every allocated block to slag (volatile) or gold ore
 * (gold), an entity processor with range modifier 0.5 and the standard explosion effects. The
 * port has no public {@code ExplosionVNT} mutator API ({@code MissileEffects.explode} is
 * private), so this helper reproduces the observable result: every block inside the sphere whose
 * explosion resistance does not exceed the bulkie limit 60 becomes the mutator block, and living
 * entities in the sphere take {@code EntityProcessorStandard}-style proportional damage.
 * Grenade-blocking (still-blocked absence) tests assert the conversion, not the VNT damage
 * curve.</p>
 */
final class MobBlast {
    /** {@code BlockAllocatorBulkie} resistance limit of both creepers. */
    static final float MAX_RESISTANCE = 60F;

    private MobBlast() { }

    /** {@code BlockMutatorBulkie(target)} over the bulkie sphere of {@code radius}. */
    static void convertSphere(Level level, double x, double y, double z, int radius, BlockState target) {
        int r = radius;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (dx * dx + dy * dy + dz * dz > r * r) continue;
                    BlockPos pos = BlockPos.containing(x + dx, y + dy, z + dz);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir()) continue;
                    if (state.getExplosionResistance(level, pos, null) > MAX_RESISTANCE) continue;
                    level.setBlock(pos, target, 3);
                }
            }
        }
    }

    /**
     * Proportional sphere damage with the original 0.5 range modifier: full damage at the centre
     * is {@code strength * 8} (the standard processor's cross-smooth centre value), scaled by
     * {@code (1 - distance / (radius * 2 * 0.5))} like {@code EntityProcessorCrossSmooth}.
     */
    static void damageSphere(Level level, Entity source, double x, double y, double z, int radius) {
        double range = radius * 2.0D * 0.5D;
        DamageSource damage = level.damageSources().explosion(source, source);
        AABB box = new AABB(x - radius - 1, y - radius - 1, z - radius - 1,
                x + radius + 1, y + radius + 1, z + radius + 1);
        for (LivingEntity living : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (living == source) continue;
            double dx = living.getX() - x;
            double dy = living.getY() + living.getEyeHeight() - y;
            double dz = living.getZ() - z;
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double scaled = distance / range;
            if (scaled >= 1.0D) continue;
            float amount = (float) ((1.0D - scaled) * radius * 8.0D);
            if (amount > 0) living.hurt(damage, amount);
        }
    }
}
