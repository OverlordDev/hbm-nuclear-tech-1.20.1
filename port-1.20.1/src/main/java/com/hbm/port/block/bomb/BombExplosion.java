package com.hbm.port.block.bomb;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The 1.7.10 {@code ExplosionNT} / {@code ExplosionVNT} block and entity maths used by the
 * conventional explosives, without the attributes this slice does not need.
 *
 * <p>Block allocation is {@code BlockAllocatorStandard}: 16 (or 32/64) rays per axis, vanilla step
 * 0.3, block resistance eating {@code (resistance + 0.3) * 0.3} power. {@link Allocator#WATER} is
 * {@code BlockAllocatorWater}: liquids neither eat power nor get destroyed. Drops are the original
 * {@code 1 / size} chance ({@link DropMode#NORMAL}), always ({@link DropMode#ALL}) or never
 * ({@link DropMode#NONE}); the {@code Fortune III} mutator of the Semtex mining charge is applied
 * through a fake pickaxe.</p>
 *
 * <p>Entity damage is {@code ExplosionNT}'s vanilla formula
 * {@code (int)((knockback^2 + knockback) / 2 * 8 * size + 1)} over a {@code size * 2} box, and
 * {@link #hurtSmooth} is {@code EntityProcessorCrossSmooth}'s
 * {@code fixedDamage * (1 - distanceScaled)} with the original 0.125 density cut-off. The port
 * approximates 1.7.10 {@code getBlockDensity} with a line-of-sight test from the centre and the six
 * nodes, like the ported grenade explosion.</p>
 */
public final class BombExplosion {
    public enum DropMode { NONE, NORMAL, ALL }
    public enum Allocator { STANDARD, WATER }

    /** {@code ExplosionNT.explode()} with the standard drop chance and vanilla entity damage. */
    public static void standard(Level level, @Nullable Entity source, double x, double y, double z,
            float size, int resolution, DropMode drops, boolean damageEntities, boolean fire, int fortune) {
        blast(level, source, x, y, z, size, resolution, drops, damageEntities, fire, fortune, Allocator.STANDARD);
    }

    public static void blast(Level level, @Nullable Entity source, double x, double y, double z,
            float size, int resolution, DropMode drops, boolean damageEntities, boolean fire, int fortune,
            Allocator allocator) {
        if (level.isClientSide) return;
        double doubledSize = size * 2D;
        double boxSize = doubledSize + 1D;
        AABB box = new AABB(x - boxSize, y - boxSize, z - boxSize, x + boxSize, y + boxSize, z + boxSize);
        List<Entity> entities = level.getEntities(source, box, Entity::isAlive);
        Map<Entity, Float> damage = new HashMap<>();
        if (damageEntities) {
            for (Entity entity : entities) {
                double xDist = entity.getBoundingBox().minX <= x && entity.getBoundingBox().maxX >= x ? 0D
                        : Math.min(Math.abs(entity.getBoundingBox().minX - x), Math.abs(entity.getBoundingBox().maxX - x));
                double yDist = entity.getBoundingBox().minY <= y && entity.getBoundingBox().maxY >= y ? 0D
                        : Math.min(Math.abs(entity.getBoundingBox().minY - y), Math.abs(entity.getBoundingBox().maxY - y));
                double zDist = entity.getBoundingBox().minZ <= z && entity.getBoundingBox().maxZ >= z ? 0D
                        : Math.min(Math.abs(entity.getBoundingBox().minZ - z), Math.abs(entity.getBoundingBox().maxZ - z));
                double distanceScaled = Math.sqrt(xDist * xDist + yDist * yDist + zDist * zDist) / doubledSize;
                if (distanceScaled > 1D) continue;
                Vec3 delta = new Vec3(entity.getX() - x,
                        entity.getY() + entity.getEyeHeight() - y, entity.getZ() - z);
                double distance = delta.length();
                if (distance == 0D) continue;
                double density = density(level, entity.getBoundingBox(), x, y, z);
                double knockback = (1D - distanceScaled) * density;
                float dealt = (float) ((int) ((knockback * knockback + knockback) / 2D * 8D * doubledSize + 1D));
                damage.put(entity, dealt);
                Vec3 direction = delta.scale(1D / distance);
                entity.push(direction.x * knockback, direction.y * knockback, direction.z * knockback);
                entity.hurtMarked = true;
            }
        }

        for (Map.Entry<Entity, Float> entry : damage.entrySet()) {
            Entity entity = entry.getKey();
            entity.hurt(level.damageSources().explosion(source,
                    source instanceof LivingEntity living ? living : null), entry.getValue());
        }

        Set<BlockPos> affected = allocate(level, x, y, z, size, resolution, allocator);
        for (BlockPos pos : affected) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            boolean explosive = state.getBlock() instanceof ExplosiveBlock;
            if (explosive) ((ExplosiveBlock) state.getBlock()).onBlownUp(level, pos, state);
            if (!explosive && drops != DropMode.NONE
                    && drops(level, size, drops)) {
                Block.dropResources(state, level, pos, level.getBlockEntity(pos), source, tool(fortune));
            }
            level.removeBlock(pos, false);
        }
        if (fire) {
            for (BlockPos pos : affected) {
                if (!level.getBlockState(pos).isAir()) continue;
                BlockPos below = pos.below();
                if (!level.getBlockState(below).isFaceSturdy(level, below, net.minecraft.core.Direction.UP)) continue;
                if (level.random.nextInt(3) == 0) {
                    level.setBlockAndUpdate(pos, BaseFireBlock.getState(level, pos));
                }
            }
        }

        effects(level, x, y, z, size);
    }

    /**
     * {@code EntityProcessorCrossSmooth(fixedDamage)} used by the five landmines; the box is
     * {@code size * 2 * rangeMod} and self damage is allowed, exactly like the original.
     */
    public static void hurtSmooth(Level level, @Nullable Entity source, double x, double y, double z,
            float size, float rangeMod, float fixedDamage, double nodeDist) {
        if (level.isClientSide) return;
        double boxSize = size * 2D * rangeMod;
        AABB box = new AABB(x - boxSize - 1D, y - boxSize - 1D, z - boxSize - 1D,
                x + boxSize + 1D, y + boxSize + 1D, z + boxSize + 1D);
        for (Entity entity : level.getEntities(source, box, Entity::isAlive)) {
            double xDist = entity.getBoundingBox().minX <= x && entity.getBoundingBox().maxX >= x ? 0D
                    : Math.min(Math.abs(entity.getBoundingBox().minX - x), Math.abs(entity.getBoundingBox().maxX - x));
            double yDist = entity.getBoundingBox().minY <= y && entity.getBoundingBox().maxY >= y ? 0D
                    : Math.min(Math.abs(entity.getBoundingBox().minY - y), Math.abs(entity.getBoundingBox().maxY - y));
            double zDist = entity.getBoundingBox().minZ <= z && entity.getBoundingBox().maxZ >= z ? 0D
                    : Math.min(Math.abs(entity.getBoundingBox().minZ - z), Math.abs(entity.getBoundingBox().maxZ - z));
            double distanceScaled = Math.sqrt(xDist * xDist + yDist * yDist + zDist * zDist) / boxSize;
            if (distanceScaled > 1D) continue;
            Vec3 delta = new Vec3(entity.getX() - x, entity.getY() + entity.getEyeHeight() - y,
                    entity.getZ() - z);
            double distance = delta.length();
            if (distance == 0D) continue;
            double density = density(level, entity.getBoundingBox(), x, y, z, nodeDist);
            if (density < 0.125D) continue;
            double knockback = (1D - distanceScaled) * density;
            float dealt = (float) (fixedDamage * (1D - distanceScaled));
            Vec3 direction = delta.scale(1D / distance);
            entity.push(direction.x * knockback, direction.y * knockback, direction.z * knockback);
            entity.hurtMarked = true;
            entity.hurt(level.damageSources().explosion(source,
                    source instanceof LivingEntity living ? living : null), dealt);
        }
    }

    /** {@code BlockAllocatorStandard} / {@code BlockAllocatorWater}. */
    public static Set<BlockPos> allocate(Level level, double x, double y, double z, float size,
            int resolution, Allocator allocator) {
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
                        boolean liquid = !state.getFluidState().isEmpty();
                        if (!state.isAir() && !(allocator == Allocator.WATER && liquid)) {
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
        return affected;
    }

    private static boolean drops(Level level, float size, DropMode mode) {
        if (mode == DropMode.ALL) return true;
        double chance = mode == DropMode.NORMAL ? 1D / size : 0D;
        return level.random.nextDouble() < chance;
    }

    private static ItemStack tool(int fortune) {
        ItemStack stack = new ItemStack(Items.IRON_PICKAXE);
        if (fortune > 0) stack.enchant(Enchantments.BLOCK_FORTUNE, fortune);
        return stack;
    }

    /** {@code getBlockDensity}: line of sight from the centre plus six nodes. */
    private static double density(Level level, AABB box, double x, double y, double z) {
        return density(level, box, x, y, z, 2D);
    }

    private static double density(Level level, AABB box, double x, double y, double z, double nodeDist) {
        Vec3 to = new Vec3((box.minX + box.maxX) / 2D, (box.minY + box.maxY) / 2D,
                (box.minZ + box.maxZ) / 2D);
        if (!blocked(level, new Vec3(x, y, z), to)) return 1D;
        Vec3[] nodes = {
                new Vec3(x, y - nodeDist, z), new Vec3(x, y + nodeDist, z),
                new Vec3(x, y, z - nodeDist), new Vec3(x, y, z + nodeDist),
                new Vec3(x - nodeDist, y, z), new Vec3(x + nodeDist, y, z)};
        for (Vec3 node : nodes) if (!blocked(level, node, to)) return 1D;
        return 0D;
    }

    private static boolean blocked(Level level, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                null)).getType() != HitResult.Type.MISS;
    }

    /** {@code ExplosionEffect*}: one generic explosion sound and particle. */
    public static void effects(Level level, double x, double y, double z, float size) {
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS,
                Math.min(4F, size), 1F);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 1, 0D, 0D, 0D, 0D);
        }
    }

    private BombExplosion() { }
}
