package com.hbm.port.machine.turret;

import com.hbm.port.nuke.NukeConfig;
import com.hbm.port.nuke.NukeEffects;
import com.hbm.port.nuke.NukeExplosion;
import com.hbm.port.nuke.NukeTorex;
import com.hbm.port.weapon.BulletMK4Entity;
import com.hbm.port.weapon.LingeringFireEntity;
import com.hbm.port.weapon.grenade.EntityGrenadeUniversal;
import com.hbm.port.weapon.grenade.GrenadeExplosion;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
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
 * <p>Not ported, documented in {@code merge/turret2/NOTES.md}: {@code EntityMist} (chlorine,
 * phosgene, mustard gas) and {@code ExplosionLarge.spawnShrapnels} do not exist in the port, so the
 * gas shells keep their exact 5 block non-destructive blast and drop the mist, and the phosphorus
 * and thermobaric rounds keep their blast, ignition, lingering fire and mushroom but drop the
 * shrapnel pellet entity. {@code BlockMutatorDebris(block_slag)} has no ported slag block, so block
 * destruction uses the standard allocator without debris. The original
 * {@code standardExplosion} had its {@code setSFX} call commented out, so the standard shells spawn
 * no explosion sound or particle here either; the gas shells keep their vanilla
 * {@code createExplosion}.</p>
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
        standard(level, x, y, z, size, rangeMod, false);
        if (level.isClientSide) return;
        LingeringFireEntity fire = new LingeringFireEntity(level).setArea(6F, 2F).setDuration(600)
                .setType(LingeringFireEntity.TYPE_PHOSPHORUS);
        fire.setPos(x, y, z);
        level.addFreshEntity(fire);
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
