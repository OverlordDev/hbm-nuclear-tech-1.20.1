package com.hbm.port.weapon.grenade;

import com.hbm.port.radiation.RadiationData;
import com.hbm.port.weapon.LingeringFireEntity;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The thirteen filling lambdas of {@code ItemGrenadeFilling}, reduced to what the port can express:
 * vanilla entity damage and fire, the ported pellet projectile, the ported lingering fire and the
 * ported chunk radiation. Numeric values (ranges, damage, pellet counts, fire area and duration,
 * radiation pattern) are copied from the original lambdas.
 */
final class GrenadeEffects {

    /* ------------------------------------------------------------------ fillings */

    static void powder(EntityGrenadeUniversal grenade) {
        GrenadeExplosion.explode(level(grenade), grenade.getThrower(), grenade.getX(), grenade.getY(),
                grenade.getZ(), 5F, 10F);
    }

    static void he(EntityGrenadeUniversal grenade) {
        GrenadeExplosion.explode(level(grenade), grenade.getThrower(), grenade.getX(), grenade.getY(),
                grenade.getZ(), 7.5F, 25F);
    }

    static void demo(EntityGrenadeUniversal grenade) {
        GrenadeExplosion.explode(level(grenade), grenade.getThrower(), grenade.getX(), grenade.getY(),
                grenade.getZ(), 5F, 10F);
        GrenadeExplosion.destroyBlocks(level(grenade), grenade.getX(), grenade.getY(), grenade.getZ(), 5F);
    }

    static void incendiary(EntityGrenadeUniversal grenade) {
        Level level = level(grenade);
        GrenadeExplosion.explode(level, grenade.getThrower(), grenade.getX(), grenade.getY(),
                grenade.getZ(), 3F, 10F);
        LingeringFireEntity fire = new LingeringFireEntity(level).setArea(6F, 2F).setDuration(200)
                .setType(LingeringFireEntity.TYPE_DIESEL);
        fire.setPos(grenade.getX(), grenade.getY(), grenade.getZ());
        level.addFreshEntity(fire);
        ignite(level, grenade.getX(), grenade.getY(), grenade.getZ(), 2);
    }

    static void whitePhosphorus(EntityGrenadeUniversal grenade) {
        Level level = level(grenade);
        GrenadeExplosion.explode(level, grenade.getThrower(), grenade.getX(), grenade.getY(),
                grenade.getZ(), 3F, 10F);
        LingeringFireEntity fire = new LingeringFireEntity(level).setArea(6F, 2F).setDuration(600)
                .setType(LingeringFireEntity.TYPE_PHOSPHORUS);
        fire.setPos(grenade.getX(), grenade.getY(), grenade.getZ());
        level.addFreshEntity(fire);
        ignite(level, grenade.getX(), grenade.getY(), grenade.getZ(), 3);
        if (level instanceof ServerLevel server) {
            for (int i = 0; i < 3; i++) {
                server.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                        grenade.getX() + grenade.random().nextGaussian() * 4D, grenade.getY(),
                        grenade.getZ() + grenade.random().nextGaussian() * 4D, 1, 0D, 0D, 0D, 0D);
            }
        }
    }

    static void cluster(EntityGrenadeUniversal grenade) {
        GrenadeExplosion.explode(level(grenade), grenade.getThrower(), grenade.getX(), grenade.getY(),
                grenade.getZ(), 7.5F, 15F);
        int frags = 30;
        if (grenade.getShell() == GrenadeShell.FRAG) frags *= 1.25;
        for (int i = 0; i < frags; i++) {
            double yaw = grenade.random().nextDouble() * 2D * Math.PI;
            double pitch = (grenade.random().nextDouble() * 0.5D + 0.5D) * Math.PI;
            spawnPellet(grenade, yaw, pitch, 15F, 100, 0.04D, 1.5F, 1.5D, 0.5D, 0.75D);
        }
    }

    static void clusterHeavy(EntityGrenadeUniversal grenade) {
        GrenadeExplosion.explode(level(grenade), grenade.getThrower(), grenade.getX(), grenade.getY(),
                grenade.getZ(), 7.5F, 15F);
        for (int i = 0; i < 15; i++) {
            double yaw = grenade.random().nextDouble() * 2D * Math.PI;
            double pitch = (grenade.random().nextDouble() * 0.5D + 0.5D) * Math.PI;
            spawnPellet(grenade, yaw, pitch, 30F, 100, 0.04D, 5F, 1.5D, 0.5D, 1.25D);
        }
    }

    static void emp(EntityGrenadeUniversal grenade) {
        /* The original also called ExplosionNukeGeneric.empBlast; no ported machine uses it. */
        GrenadeExplosion.explode(level(grenade), grenade.getThrower(), grenade.getX(), grenade.getY(),
                grenade.getZ(), 3F, 15F);
    }

    static void plasma(EntityGrenadeUniversal grenade) {
        GrenadeExplosion.explode(level(grenade), grenade.getThrower(), grenade.getX(), grenade.getY(),
                grenade.getZ(), 5F, 50F);
    }

    static void laser(EntityGrenadeUniversal grenade) {
        Level level = level(grenade);
        GrenadeExplosion.tinyExplode(level, grenade.getThrower(), grenade.getX(), grenade.getY(),
                grenade.getZ(), 2F, 5F);
        double x = grenade.getX();
        double y = grenade.getY() + 0.125D;
        double z = grenade.getZ();
        double range = 15D;
        List<LivingEntity> targets = new ArrayList<>(level.getEntitiesOfClass(LivingEntity.class,
                new AABB(x, y, z, x, y, z).inflate(range)));
        Collections.shuffle(targets, new Random(grenade.random().nextLong()));
        for (LivingEntity target : targets) {
            if (target == grenade.getThrower()) continue;
            Vec3 delta = new Vec3(target.getX() - x, target.getY() + target.getBbHeight() / 2D - y,
                    target.getZ() - z);
            if (delta.length() > range) continue;
            Vec3 eye = new Vec3(target.getX(), target.getY() + target.getBbHeight() / 2D, target.getZ());
            HitResult hit = level.clip(new ClipContext(new Vec3(x, y, z), eye,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, grenade));
            if (hit.getType() != HitResult.Type.MISS) continue;
            target.hurt(level.damageSources().indirectMagic(grenade, grenade.getThrower()), 30F);
        }
    }

    static void nuclear(EntityGrenadeUniversal grenade) {
        Level level = level(grenade);
        GrenadeExplosion.explode(level, grenade.getThrower(), grenade.getX(), grenade.getY(),
                grenade.getZ(), 10F, 1.5F, 100F, 2D, 1D);
        incrementRad(level, grenade.getX(), grenade.getY(), grenade.getZ(), 1F);
        level.playSound(null, grenade.getX(), grenade.getY(), grenade.getZ(),
                SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 15F,
                0.9F + level.random.nextFloat() * 0.1F);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                    grenade.getX(), grenade.getY() + 0.5D, grenade.getZ(), 1, 0D, 0D, 0D, 0D);
        }
    }

    /* ------------------------------------------------------------------ shared helpers */

    /** {@code ItemGrenadeFilling.standardFragmentation}: 25 frags, 1.5x on a FRAG shell. */
    static void standardFragmentation(EntityGrenadeUniversal grenade, float frags) {
        if (grenade.getShell() == GrenadeShell.FRAG) frags *= 1.5F;
        int count = (int) Math.ceil(frags);
        for (int i = 0; i < count; i++) {
            double yaw = grenade.random().nextDouble() * 2D * Math.PI;
            double pitch = (grenade.random().nextDouble() - 0.5D) * 2D * Math.PI;
            spawnPellet(grenade, yaw, pitch, 10F, 3, 0D, 0F, 10D, 1D, 1D);
        }
    }

    /** {@code ItemGrenadeExtra.EXTRA_TRIPLEX}. */
    static void triplex(EntityGrenadeUniversal grenade) {
        ItemStack frag = ItemGrenadeUniversal.make(grenade.getShell(), grenade.getFilling(), GrenadeFuze.S3);
        Vec3 vec = new Vec3(0.25D, 0D, 0D).yRot((float) Math.toRadians(
                grenade.random().nextDouble() * 360D));
        for (int i = 0; i < 3; i++) {
            EntityGrenadeUniversal triplet = new EntityGrenadeUniversal(level(grenade), frag);
            triplet.setTrail(EntityGrenadeUniversal.TRAIL_TRIPLET);
            triplet.setPos(grenade.getX(), grenade.getY(), grenade.getZ());
            triplet.setThrower(grenade.getThrower());
            triplet.setDeltaMovement(vec.x, 0.75D, vec.z);
            level(grenade).addFreshEntity(triplet);
            vec = vec.yRot((float) Math.toRadians(120D));
        }
    }

    private static void spawnPellet(EntityGrenadeUniversal grenade, double yaw, double pitch,
            float damage, int life, double gravity, float explosionRadius, double velocity,
            double horizontalScale, double verticalScale) {
        double motionX = -Math.sin(yaw) * Math.cos(pitch) * horizontalScale;
        double motionY = Math.sin(pitch) * verticalScale;
        double motionZ = Math.cos(yaw) * Math.cos(pitch) * horizontalScale;
        GrenadePelletEntity pellet = new GrenadePelletEntity(level(grenade), grenade.getThrower(),
                damage, life, gravity, explosionRadius, velocity, motionX, motionY, motionZ);
        pellet.setPos(grenade.getX(), grenade.getY() + 0.05D, grenade.getZ());
        level(grenade).addFreshEntity(pellet);
    }

    /** The original {@code incrementRad}: a 5x5 chunk diamond, 50 RAD/s divided by the taxicab distance. */
    static void incrementRad(Level level, double x, double y, double z, float mult) {
        for (int i = -2; i <= 2; i++) {
            for (int j = -2; j <= 2; j++) {
                if (Math.abs(i) + Math.abs(j) >= 4) continue;
                RadiationData.increment(level, (int) Math.floor(x + i * 16D), (int) Math.floor(y),
                        (int) Math.floor(z + j * 16D), 50F / (Math.abs(i) + Math.abs(j) + 1) * mult);
            }
        }
    }

    /** The original fire-setting loop: air blocks with a flammable neighbour become fire. */
    static void ignite(Level level, double x, double y, double z, int radius) {
        BlockPos origin = BlockPos.containing(x, y, z);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    BlockState state = level.getBlockState(pos);
                    if (!state.isAir()) continue;
                    for (Direction direction : Direction.values()) {
                        BlockPos neighbour = pos.relative(direction);
                        if (level.getBlockState(neighbour).isFlammable(level, neighbour, direction.getOpposite())) {
                            level.setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
                            break;
                        }
                    }
                }
            }
        }
    }

    private static Level level(EntityGrenadeUniversal grenade) { return grenade.level(); }

    private GrenadeEffects() { }
}
