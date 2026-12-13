package com.hbm.port.weapon.grenade;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Entity damage of the 1.7.10 {@code ExplosionVNT} with
 * {@code EntityProcessorCrossSmooth}, used by every grenade filling. This is a deliberate subset:
 *
 * <ul>
 *   <li>the entity list is gathered in a cube of {@code range * 2} like
 *       {@code EntityProcessorCross};</li>
 *   <li>distance is measured to the entity's bounding box on each axis, then scaled by the doubled
 *       range;</li>
 *   <li>damage is the smooth {@code fixedDamage * (1 - distanceScaled)} of
 *       {@code EntityProcessorCrossSmooth}, with the original half damage for the thrower;</li>
 *   <li>the original block-density test is approximated by a line-of-sight test from the explosion
 *       centre and the six {@code nodeDist} nodes to the entity; a fully blocked target takes no
 *       damage, exactly like the original {@code density < 0.125} early out.</li>
 * </ul>
 *
 * <p>The 1.7.10 explosion did not destroy blocks unless a filling explicitly installed a block
 * allocator, so this helper destroys none. {@link #destroyBlocks} reproduces the standard
 * {@code BlockAllocatorStandard} ray casting for the demolition filling only.</p>
 */
public final class GrenadeExplosion {

    public static void explode(Level level, LivingEntity thrower, double x, double y, double z,
            float range, float damage) {
        explode(level, thrower, x, y, z, range, 1F, damage, 1D, 1D);
    }

    /** {@code EntityProcessorCrossSmooth(1, damage)}. */
    public static void explode(Level level, LivingEntity thrower, double x, double y, double z,
            float range, float rangeMod, float damage, double nodeDist, double knockbackMult) {
        if (level.isClientSide) return;
        double size = range * 2D * rangeMod;
        AABB box = new AABB(x - size - 1D, y - size - 1D, z - size - 1D,
                x + size + 1D, y + size + 1D, z + size + 1D);
        List<Entity> entities = level.getEntities((Entity) null, box, Entity::isAlive);
        for (Entity entity : entities) {
            double xDist = entity.getBoundingBox().minX <= x && entity.getBoundingBox().maxX >= x ? 0D
                    : Math.min(Math.abs(entity.getBoundingBox().minX - x), Math.abs(entity.getBoundingBox().maxX - x));
            double yDist = entity.getBoundingBox().minY <= y && entity.getBoundingBox().maxY >= y ? 0D
                    : Math.min(Math.abs(entity.getBoundingBox().minY - y), Math.abs(entity.getBoundingBox().maxY - y));
            double zDist = entity.getBoundingBox().minZ <= z && entity.getBoundingBox().maxZ >= z ? 0D
                    : Math.min(Math.abs(entity.getBoundingBox().minZ - z), Math.abs(entity.getBoundingBox().maxZ - z));
            double distanceScaled = Math.sqrt(xDist * xDist + yDist * yDist + zDist * zDist) / size;
            if (distanceScaled > 1D) continue;

            Vec3 delta = new Vec3(entity.getX() - x,
                    entity.getY() + entity.getEyeHeight() - y, entity.getZ() - z);
            double distance = delta.length();
            if (distance == 0D) continue;

            double density = density(level, entity, x, y, z, nodeDist);
            if (density < 0.125D) continue;
            double knockback = (1D - distanceScaled) * density;
            float dealt = (float) (damage * (1D - distanceScaled));
            if (entity == thrower) dealt *= 0.5F;

            entity.hurt(level.damageSources().explosion(null, thrower), dealt);
            if (!(entity instanceof GrenadePelletEntity)) {
                Vec3 direction = delta.normalize();
                entity.push(direction.x * knockback * knockbackMult,
                        direction.y * knockback * knockbackMult,
                        direction.z * knockback * knockbackMult);
                entity.hurtMarked = true;
            }
        }
        effects(level, x, y, z, range);
    }

    /** {@code EntityProcessorCrossSmooth(0.5, damage).setKnockback(0.25)} from {@code Lego.tinyExplode}. */
    public static void tinyExplode(Level level, LivingEntity thrower, double x, double y, double z,
            float range, float damage) {
        explode(level, thrower, x, y, z, range, 1F, damage, 0.5D, 0.25D);
    }

    private static double density(Level level, Entity entity, double x, double y, double z, double nodeDist) {
        Vec3 to = new Vec3(entity.getX(), entity.getY() + entity.getEyeHeight(), entity.getZ());
        if (!blocked(level, new Vec3(x, y, z), to)) return 1D;
        Vec3[] nodes = {
                new Vec3(x, y - nodeDist, z), new Vec3(x, y + nodeDist, z),
                new Vec3(x, y, z - nodeDist), new Vec3(x, y, z + nodeDist),
                new Vec3(x - nodeDist, y, z), new Vec3(x + nodeDist, y, z)};
        for (Vec3 node : nodes) if (!blocked(level, node, to)) return 1D;
        return 0D;
    }

    private static boolean blocked(Level level, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, null)).getType() != HitResult.Type.MISS;
    }

    private static void effects(Level level, double x, double y, double z, float range) {
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS,
                Math.min(4F, range), 1F);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 1, 0D, 0D, 0D, 0D);
        }
    }

    /**
     * {@code BlockAllocatorStandard(16)} + {@code BlockProcessorStandard}: sixteen rays per axis,
     * vanilla step size 0.3, block resistance eating {@code (resistance + 0.3) * 0.3} power, drops at
     * the original {@code 1 / size} chance.
     */
    public static void destroyBlocks(Level level, double x, double y, double z, float size) {
        destroyBlocks(level, x, y, z, size, 16, false);
    }

    /** {@code BlockAllocatorStandard(resolution)}; the 240mm demo/balefire shells used 64. */
    public static void destroyBlocks(Level level, double x, double y, double z, float size, int resolution) {
        destroyBlocks(level, x, y, z, size, resolution, false);
    }

    /** The same ray cast plus {@code BlockMutatorFire.mutatePost}: a third of the open floor catches fire. */
    public static void destroyBlocksAndIgnite(Level level, double x, double y, double z, float size,
            int resolution) {
        destroyBlocks(level, x, y, z, size, resolution, true);
    }

    private static void destroyBlocks(Level level, double x, double y, double z, float size, int resolution,
            boolean ignite) {
        if (level.isClientSide) return;
        Set<BlockPos> affected = new HashSet<>();
        for (int i = 0; i < resolution; i++) {
            for (int j = 0; j < resolution; j++) {
                for (int k = 0; k < resolution; k++) {
                    if (i != 0 && i != resolution - 1 && j != 0 && j != resolution - 1
                            && k != 0 && k != resolution - 1) continue;
                    double d0 = (float) i / (resolution - 1F) * 2F - 1F;
                    double d1 = (float) j / (resolution - 1F) * 2F - 1F;
                    double d2 = (float) k / (resolution - 1F) * 2F - 1F;
                    double length = Math.sqrt(d0 * d0 + d1 * d1 + d2 * d2);
                    if (length == 0D) continue;
                    d0 /= length;
                    d1 /= length;
                    d2 /= length;
                    float power = size * (0.7F + level.random.nextFloat() * 0.6F);
                    double currentX = x;
                    double currentY = y;
                    double currentZ = z;
                    while (power > 0F) {
                        BlockPos pos = BlockPos.containing(currentX, currentY, currentZ);
                        if (!level.isInWorldBounds(pos)) break;
                        BlockState state = level.getBlockState(pos);
                        if (!state.isAir()) {
                            power -= (state.getExplosionResistance(level, pos, null) + 0.3F) * 0.3F;
                            if (power > 0F) affected.add(pos.immutable());
                        }
                        currentX += d0 * 0.3D;
                        currentY += d1 * 0.3D;
                        currentZ += d2 * 0.3D;
                        power -= 0.3F * 0.75F;
                    }
                }
            }
        }
        float dropChance = 1F / size;
        for (BlockPos pos : affected) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            if (level.random.nextFloat() < dropChance) {
                Block.dropResources(state, level, pos, level.getBlockEntity(pos));
            }
            level.destroyBlock(pos, false);
        }
        if (!ignite) return;
        for (BlockPos pos : affected) {
            if (!level.getBlockState(pos).isAir()) continue;
            if (!level.getBlockState(pos.below()).isSolidRender(level, pos.below())) continue;
            if (level.random.nextInt(3) == 0) {
                level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
            }
        }
    }

    private GrenadeExplosion() { }
}
