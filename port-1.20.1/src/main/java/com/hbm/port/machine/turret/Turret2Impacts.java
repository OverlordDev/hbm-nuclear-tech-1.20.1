package com.hbm.port.machine.turret;

import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.block.bomb.multi.BombMultiRegistration;
import com.hbm.port.block.bomb.multi.ChlorineMistEntity;
import com.hbm.port.entity.mob.EntityPhosgeneMist;
import com.hbm.port.entity.mob.MobRegistration;
import com.hbm.port.nuke.NukeConfig;
import com.hbm.port.nuke.NukeEffects;
import com.hbm.port.nuke.NukeExplosion;
import com.hbm.port.nuke.NukeTorex;
import com.hbm.port.pollution.PollutionHandler;
import com.hbm.port.weapon.BulletMK4Entity;
import com.hbm.port.weapon.LingeringFireEntity;
import com.hbm.port.weapon.grenade.EntityGrenadeUniversal;
import com.hbm.port.weapon.grenade.GrenadeExplosion;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Impact effects of the 16" shells and the HIMARS pods.
 *
 * <p>The original {@code ItemAmmoArty.standardExplosion} installed an
 * {@code EntityProcessorCross(7.5D).withRangeMod(rangeMod)} on an {@code ExplosionVNT} of
 * {@code size}, so its entity damage is <b>not</b> the smooth curve the grenade helper reproduces:
 * the 1.7.10 processor doubles the size, multiplies it by the range modifier, takes the block density
 * at seven nodes ({@code nodeDist} 7.5), and deals
 * {@code (int)((knockback^2 + knockback) / 2 * 8 * size + 1)} with
 * {@code knockback = (1 - distanceScaled) * density}. {@link #standard} keeps that formula verbatim
 * and approximates {@code World.getBlockDensity} with a visibility ray per node, the same
 * approximation the ported grenade explosion uses.</p>
 *
 * <p>The turrets2 slice adds the gas-shell clouds ({@link #gasShell}: chlorine, phosgene and the
 * new {@code hbm:entity_mustard_mist}), the phosphorus lingering fire/ignition/entity burn and
 * the exact {@code ExplosionChaos.igniteAllBlocks} loop. Not ported:
 * {@code ExplosionLarge.spawnShrapnels} (no shrapnel pellet entity) and
 * {@code BlockMutatorDebris(block_slag)} (no ported slag block), so block destruction uses the
 * standard allocator without debris. The original {@code standardExplosion} had its
 * {@code setSFX} call commented out, so the standard shells spawn no explosion sound or particle
 * here either; the gas shells keep their vanilla {@code createExplosion}.</p>
 */
public final class Turret2Impacts {

    /** {@code EntityProcessorCross(7.5D)} node distance used by every shell of this slice. */
    public static final double ARTY_NODE_DIST = 7.5D;

    /** The exact {@code EntityProcessorCross.calculateDamage}. */
    public static float crossDamage(float size, float rangeMod, double distanceScaled,
            double density) {
        double diameter = size * 2D * rangeMod;
        double knockback = (1D - distanceScaled) * density;
        return (float) ((int) ((knockback * knockback + knockback) / 2D * 8D * diameter + 1D));
    }

    /** {@code ItemAmmoArty.standardExplosion} / {@code ItemAmmoHIMARS.standardExplosion}. */
    public static void standard(Level level, double x, double y, double z, float size,
            float rangeMod, boolean breaksBlocks) {
        if (level.isClientSide) return;
        if (breaksBlocks) GrenadeExplosion.destroyBlocks(level, x, y, z, size);

        double diameter = size * 2D * rangeMod;
        AABB box = new AABB(x - diameter - 1D, y - diameter - 1D, z - diameter - 1D,
                x + diameter + 1D, y + diameter + 1D, z + diameter + 1D);
        List<Entity> entities = level.getEntities((Entity) null, box, Entity::isAlive);
        for (Entity entity : entities) {
            if (exempt(entity)) continue;
            double xDist = entity.getBoundingBox().minX <= x && entity.getBoundingBox().maxX >= x ? 0D
                    : Math.min(Math.abs(entity.getBoundingBox().minX - x),
                            Math.abs(entity.getBoundingBox().maxX - x));
            double yDist = entity.getBoundingBox().minY <= y && entity.getBoundingBox().maxY >= y ? 0D
                    : Math.min(Math.abs(entity.getBoundingBox().minY - y),
                            Math.abs(entity.getBoundingBox().maxY - y));
            double zDist = entity.getBoundingBox().minZ <= z && entity.getBoundingBox().maxZ >= z ? 0D
                    : Math.min(Math.abs(entity.getBoundingBox().minZ - z),
                            Math.abs(entity.getBoundingBox().maxZ - z));
            double distanceScaled = Math.sqrt(xDist * xDist + yDist * yDist + zDist * zDist) / diameter;
            if (distanceScaled > 1D) continue;

            Vec3 delta = new Vec3(entity.getX() - x, entity.getY() + entity.getEyeHeight() - y,
                    entity.getZ() - z);
            double distance = delta.length();
            if (distance == 0D) continue;

            double density = density(level, entity, x, y, z);
            float dealt = crossDamage(size, rangeMod, distanceScaled, density);
            entity.hurt(level.damageSources().explosion(null, null), dealt);

            double knockback = (1D - distanceScaled) * density;
            Vec3 direction = delta.normalize();
            entity.push(direction.x * knockback, direction.y * knockback, direction.z * knockback);
            entity.hurtMarked = true;
        }
    }

    /** The {@code LAMBDA_STANDARD_EXPLODE} family: blast plus the original lingering fire. */
    public static void phosphorus(Level level, double x, double y, double z, float size,
            float rangeMod) {
        phosphorus(level, x, y, z, x, y, z, size, rangeMod, 12, 15D, null);
    }

    /**
     * {@code ItemAmmoArty.PHOSPHORUS} / {@code ItemAmmoHIMARS.SMALL_WP}: standard explosion at
     * {@code hitVec - vec}, block fire at the raw hit block (radius 12 for shells, 17 for pods?
     * the original passes 12 and 20), a 15/30 block entity fire radius, the lingering phosphorus
     * fire and fire on every entity in range.
     */
    public static void phosphorus(Level level, double explosionX, double explosionY,
            double explosionZ, double hitX, double hitY, double hitZ, float size, float rangeMod,
            int igniteRadius, double fireRadius, @Nullable Entity excluded) {
        standard(level, explosionX, explosionY, explosionZ, size, rangeMod, false);
        if (level.isClientSide) return;
        LingeringFireEntity fire = new LingeringFireEntity(level).setArea(6F, 2F).setDuration(600)
                .setType(LingeringFireEntity.TYPE_PHOSPHORUS);
        fire.setPos(hitX, hitY, hitZ);
        level.addFreshEntity(fire);
        igniteAllBlocks(level, (int) hitX, (int) hitY, (int) hitZ, igniteRadius);
        AABB area = new AABB(hitX - fireRadius, hitY - fireRadius, hitZ - fireRadius,
                hitX + fireRadius, hitY + fireRadius, hitZ + fireRadius);
        for (Entity entity : level.getEntities(excluded, area, candidate -> candidate != excluded)) {
            entity.setSecondsOnFire(5);
        }
    }

    /** {@code ExplosionNukeSmall.PARAMS_MEDIUM}: 20 block blast, 55 kill radius, radiation 3. */
    public static void miniNuke(Level level, double x, double y, double z) {
        if (level.isClientSide) return;
        GrenadeExplosion.destroyBlocks(level, x, y, z, 20F);
        NukeEffects.dealDamage(level, x, y, z, 55D);
        com.hbm.port.weapon.Guns8Impacts.incrementRad(level, x, y, z, 1F);
    }

    /** {@code EntityNukeExplosionMK5.statFac(world, BombConfig.missileRadius, x, y, z)}. */
    public static void nuke(Level level, double x, double y, double z) {
        if (level.isClientSide) return;
        level.addFreshEntity(NukeExplosion.statFac(level, NukeConfig.MISSILE_RADIUS, x, y, z));
        NukeTorex.statFacStandard(level, x, y, z, NukeConfig.MISSILE_RADIUS);
    }

    /** {@code world.createExplosion(shell, x, y, z, 5F, false)} of the three gas shells. */
    public static void gas(Level level, double x, double y, double z) {
        if (level.isClientSide) return;
        level.explode(null, x, y, z, 5F, Level.ExplosionInteraction.NONE);
    }

    /**
     * Complete gas-shell impact of {@code ItemAmmoArty.CHLORINE/PHOSGENE/MUSTARD}: the 5 block
     * non-destructive explosion at {@code hitVec - vec}, the {@code EntityMist} clouds with their
     * original positions/areas/types and the {@code PollutionHandler} increments at the block hit.
     */
    public static void gasShell(Level level, double hitX, double hitY, double hitZ, Vec3 direction,
            Turret2Ammo.Impact impact, BlockPos blockPos) {
        if (level.isClientSide) return;
        double x = hitX - direction.x;
        double y = hitY - direction.y;
        double z = hitZ - direction.z;
        level.explode(null, x, y, z, 5F, Level.ExplosionInteraction.NONE);
        switch (impact) {
            case CHLORINE -> {
                ChlorineMistEntity mist = new ChlorineMistEntity(
                        BombMultiRegistration.CHLORINE_MIST.get(), level);
                mist.setArea(15F, 7.5F);
                mist.setPos(x, y - 3D, z);
                level.addFreshEntity(mist);
                PollutionHandler.incrementPollution(level, blockPos.getX(), blockPos.getY(),
                        blockPos.getZ(), PollutionType.HEAVYMETAL, 5F);
            }
            case PHOSGENE -> {
                for (int i = 0; i < 3; i++) {
                    EntityPhosgeneMist mist = new EntityPhosgeneMist(
                            MobRegistration.PHOSGENE_MIST.get(), level);
                    mist.setArea(15F, 10F);
                    double mx = x;
                    double mz = z;
                    if (i > 0) {
                        mx += level.random.nextGaussian() * 15D;
                        mz += level.random.nextGaussian() * 15D;
                    }
                    mist.setPos(mx, y - 5D, mz);
                    level.addFreshEntity(mist);
                }
                PollutionHandler.incrementPollution(level, blockPos.getX(), blockPos.getY(),
                        blockPos.getZ(), PollutionType.HEAVYMETAL, 10F);
                PollutionHandler.incrementPollution(level, blockPos.getX(), blockPos.getY(),
                        blockPos.getZ(), PollutionType.POISON, 15F);
            }
            case MUSTARD -> {
                for (int i = 0; i < 5; i++) {
                    MustardGasMistEntity mist = new MustardGasMistEntity(
                            Turret2Registration.MUSTARD_MIST.get(), level);
                    mist.setArea(20F, 10F);
                    double mx = x;
                    double mz = z;
                    if (i > 0) {
                        mx += level.random.nextGaussian() * 25D;
                        mz += level.random.nextGaussian() * 25D;
                    }
                    mist.setPos(mx, y - 5D, mz);
                    level.addFreshEntity(mist);
                }
                PollutionHandler.incrementPollution(level, blockPos.getX(), blockPos.getY(),
                        blockPos.getZ(), PollutionType.HEAVYMETAL, 15F);
                PollutionHandler.incrementPollution(level, blockPos.getX(), blockPos.getY(),
                        blockPos.getZ(), PollutionType.POISON, 30F);
            }
            default -> { }
        }
    }

    /**
     * {@code ExplosionChaos.igniteAllBlocks}: fire in the sphere {@code r^2 / 2} where the block
     * above the scanned position is air or a snow layer and the scanned block itself is not air.
     */
    public static void igniteAllBlocks(Level level, int x, int y, int z, int bound) {
        if (level.isClientSide) return;
        int r = bound;
        int r2 = r * r;
        int r22 = r2 / 2;
        for (int xx = -r; xx < r; xx++) {
            int blockX = xx + x;
            int xx2 = xx * xx;
            for (int yy = -r; yy < r; yy++) {
                int blockY = yy + y;
                int yy2 = xx2 + yy * yy;
                for (int zz = -r; zz < r; zz++) {
                    int blockZ = zz + z;
                    int zz2 = yy2 + zz * zz;
                    if (zz2 < r22) {
                        BlockPos below = new BlockPos(blockX, blockY, blockZ);
                        BlockPos above = below.above();
                        BlockState aboveState = level.getBlockState(above);
                        if ((aboveState.isAir() || aboveState.is(Blocks.SNOW))
                                && !level.getBlockState(below).isAir()) {
                            level.setBlockAndUpdate(above, Blocks.FIRE.defaultBlockState());
                        }
                    }
                }
            }
        }
    }

    /** {@code standardMush}: the RBMMK mushroom particle of the thermobaric pods. */
    public static void mushroom(Level level, double x, double y, double z, float scale) {
        if (level.isClientSide || scale <= 0F) return;
        NukeTorex.statFacStandard(level, x, y + 0.5D, z, scale);
    }

    /** {@code ItemAmmoArty.standardCluster}: split one shell into {@code amount} children. */
    public static void cluster(Level level, ArtilleryShellEntity shell, int clusterType, int amount,
            double splitHeight, double deviation) {
        if (!shell.getWhistle() || shell.getDeltaMovement().y > 0D) return;
        if (shell.getTargetHeight() + splitHeight < shell.getY()) return;
        if (level.isClientSide) return;

        double x = shell.getX();
        double y = shell.getY();
        double z = shell.getZ();
        Vec3 motion = shell.getDeltaMovement();
        double[] target = shell.getTarget();
        boolean whistle = shell.getWhistle() && !shell.didWhistle();
        shell.discard();

        for (int i = 0; i < amount; i++) {
            ArtilleryShellEntity child = new ArtilleryShellEntity(level);
            child.setType(clusterType);
            child.setPos(x, y, z);
            child.setDeltaMovement(i == 0 ? motion.x : motion.x + level.random.nextGaussian() * deviation,
                    motion.y,
                    i == 0 ? motion.z : motion.z + level.random.nextGaussian() * deviation);
            child.setTarget(target[0], target[1], target[2]);
            child.setWhistle(whistle);
            level.addFreshEntity(child);
        }
    }

    /**
     * {@code World.getBlockDensity} at the seven {@code EntityProcessorCross} nodes, reduced to the
     * port's binary visibility test. The maximum over the nodes is returned, matching the original
     * "best of seven" rule.
     */
    private static double density(Level level, Entity entity, double x, double y, double z) {
        Vec3 to = new Vec3(entity.getX(), entity.getY() + entity.getEyeHeight(), entity.getZ());
        if (!blocked(level, new Vec3(x, y, z), to)) return 1D;
        for (Direction dir : Direction.values()) {
            Vec3 node = new Vec3(x + dir.getStepX() * ARTY_NODE_DIST,
                    y + dir.getStepY() * ARTY_NODE_DIST, z + dir.getStepZ() * ARTY_NODE_DIST);
            if (!blocked(level, node, to)) return 1D;
        }
        return 0D;
    }

    private static boolean blocked(Level level, Vec3 from, Vec3 to) {
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, null)).getType() != HitResult.Type.MISS;
    }

    /** {@code EntityProcessorCross.shouldDealKnockback} plus the creative player exemption. */
    private static boolean exempt(Entity entity) {
        if (entity instanceof BulletMK4Entity || entity instanceof EntityGrenadeUniversal
                || entity instanceof ArtilleryShellEntity || entity instanceof ArtilleryRocketEntity) {
            return true;
        }
        return entity instanceof Player player && player.isCreative();
    }

    /** The fire a phosphorus round leaves on the blocks adjacent to the impact. */
    public static void igniteAround(Level level, double x, double y, double z, int radius) {
        if (level.isClientSide) return;
        BlockPos origin = BlockPos.containing(x, y, z);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    if (!level.getBlockState(pos).isAir()) continue;
                    for (Direction direction : Direction.values()) {
                        BlockPos neighbour = pos.relative(direction);
                        BlockState state = level.getBlockState(neighbour);
                        if (state.isFlammable(level, neighbour, direction.getOpposite())) {
                            level.setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.FIRE
                                    .defaultBlockState());
                            break;
                        }
                    }
                }
            }
        }
    }

    private Turret2Impacts() { }
}
