package com.hbm.port.weapon;

import com.hbm.port.nuke.NukeExplosion;
import com.hbm.port.nuke.NukeTorex;
import com.hbm.port.radiation.RadiationData;
import com.hbm.port.weapon.grenade.GrenadeExplosion;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * On-impact effects of the eighth weapon slice: the 240mm shells of {@code XFactoryTurret}, the
 * nuclear catapult rounds of {@code XFactoryCatapult} and the Folly nuclear round of
 * {@code XFactoryFolly}.
 *
 * <p>The original lambdas used the 1.7.10 {@code ExplosionVNT}. This port keeps the parts the
 * 1.20.1 slice already owns: {@link GrenadeExplosion} reproduces the standard block ray cast and the
 * {@code EntityProcessorCrossSmooth} damage formula, {@link NukeExplosion} is the ported
 * {@code EntityNukeExplosionMK5} and {@link RadiationData} is the ported
 * {@code ChunkRadiationManager}. The block mutators ({@code BlockMutatorFire},
 * {@code BlockMutatorBalefire}) are reduced to their observable effect: destroyed blocks may catch
 * fire, and the balefire blast leaves one lingering balefire fire instead of the unported balefire
 * block. The {@code muke} particle entity is replaced by the vanilla explosion emitter plus
 * {@link NukeTorex}; the satellite burst report is not ported.</p>
 */
public final class Guns8Impacts {
    /** {@code XFactoryTurret.shell_normal}: {@code Lego.standardExplode(bullet, mop, 10F)}. */
    public static final float SHELL_STANDARD_RADIUS = 10F;
    /** {@code XFactoryTurret.shell_explosive}: {@code new ExplosionVNT(..., 10F)}. */
    public static final float SHELL_EXPLOSIVE_RADIUS = 10F;
    /** {@code XFactoryCatapult.LAMBDA_NUKE_STANDARD}: 10 block entity blast. */
    public static final float NUKE_STANDARD_RADIUS = 10F;
    /** {@code XFactoryCatapult.LAMBDA_NUKE_DEMO}: 15 block demo blast. */
    public static final float NUKE_DEMO_RADIUS = 15F;
    /** {@code XFactoryCatapult.LAMBDA_NUKE_HIGH}: the 35 radius MK5. */
    public static final int NUKE_HIGH_RADIUS = 35;
    /** {@code XFactoryCatapult.LAMBDA_NUKE_TINYTOT} / {@code LAMBDA_NUKE_HIVE}: 5 block blast. */
    public static final float NUKE_SMALL_RADIUS = 5F;
    /** {@code XFactoryCatapult.LAMBDA_NUKE_BALEFIRE}: 10 block balefire blast. */
    public static final float NUKE_BALEFIRE_RADIUS = 10F;
    /** {@code XFactoryCatapult.LAMBDA_SUBMUNITION}: 7.5 block blast. */
    public static final float SUBMUNITION_RADIUS = 7.5F;
    /** {@code XFactoryFolly.LAMBDA_NUKE_IMPACT}: the 100 radius Folly round. */
    public static final int FOLLY_NUKE_RADIUS = 100;

    /** {@code XFactoryCatapult.LAMBDA_NUKE_STANDARD}: blast, 1F radiation, mushroom. */
    public static void nukeStandard(Level level, LivingEntity thrower, Vec3 at, float damage) {
        GrenadeExplosion.explode(level, null, at.x, at.y, at.z, NUKE_STANDARD_RADIUS, 1.5F,
                damage, 2D, 1D);
        incrementRad(level, at.x, at.y, at.z, 1F);
        spawnMush(level, at, false);
    }

    /** {@code XFactoryCatapult.LAMBDA_NUKE_DEMO}: 15 block blast with fire, 1.5F radiation, mushroom. */
    public static void nukeDemo(Level level, LivingEntity thrower, Vec3 at, float damage) {
        GrenadeExplosion.destroyBlocksAndIgnite(level, at.x, at.y, at.z, NUKE_DEMO_RADIUS, 64);
        GrenadeExplosion.explode(level, null, at.x, at.y, at.z, NUKE_DEMO_RADIUS, 1.5F,
                damage, 2D, 1D);
        incrementRad(level, at.x, at.y, at.z, 1.5F);
        spawnMush(level, at, false);
    }

    /** {@code XFactoryCatapult.LAMBDA_NUKE_HIGH}: spawn the 35 radius MK5 and its mushroom. */
    public static void nukeHigh(Level level, Vec3 at) {
        level.addFreshEntity(NukeExplosion.statFac(level, NUKE_HIGH_RADIUS, at.x, at.y, at.z));
        spawnMush(level, at, false);
    }

    /** {@code XFactoryCatapult.LAMBDA_NUKE_TINYTOT}: 5 block blast, 0.25F radiation, tinytot cloud. */
    public static void nukeTinytot(Level level, LivingEntity thrower, Vec3 at, float damage) {
        GrenadeExplosion.explode(level, null, at.x, at.y, at.z, NUKE_SMALL_RADIUS, 1.5F,
                damage, 2D, 1D);
        incrementRad(level, at.x, at.y, at.z, 0.25F);
        spawnMush(level, at, false);
    }

    /** {@code XFactoryCatapult.LAMBDA_NUKE_HIVE}: 5 block blast, no radiation. */
    public static void nukeHive(Level level, LivingEntity thrower, Vec3 at, float damage) {
        GrenadeExplosion.explode(level, null, at.x, at.y, at.z, NUKE_SMALL_RADIUS, 1.5F,
                damage, 1D, 1D);
    }

    /**
     * {@code XFactoryCatapult.LAMBDA_NUKE_BALEFIRE}: the 10 block blast with the balefire block
     * mutator, 1.5F radiation and the balefire mushroom. The unported balefire block is replaced by
     * vanilla fire on the crater floor plus one lingering balefire fire.
     */
    public static void nukeBalefire(Level level, LivingEntity thrower, Vec3 at, float damage) {
        GrenadeExplosion.destroyBlocksAndIgnite(level, at.x, at.y, at.z, NUKE_BALEFIRE_RADIUS, 64);
        GrenadeExplosion.explode(level, null, at.x, at.y, at.z, NUKE_BALEFIRE_RADIUS, 1.5F,
                damage, 2D, 1D);
        incrementRad(level, at.x, at.y, at.z, 1.5F);
        spawnLingeringFire(level, at, LingeringFireEntity.TYPE_BALEFIRE, 10F, 2F, 300);
        spawnMush(level, at, true);
    }

    /** {@code XFactoryTurret.shell_normal}: entity-only standard explosion, no block damage. */
    public static void shellStandard(Level level, LivingEntity thrower, Vec3 at, float damage) {
        GrenadeExplosion.explode(level, thrower, at.x, at.y, at.z, SHELL_STANDARD_RADIUS, 1F,
                damage, 1D, 1D);
    }

    /** {@code XFactoryTurret.shell_explosive}: 10 block blast with a standard block allocator. */
    public static void shellExplosive(Level level, LivingEntity thrower, Vec3 at, float damage) {
        GrenadeExplosion.destroyBlocks(level, at.x, at.y, at.z, SHELL_EXPLOSIVE_RADIUS);
        GrenadeExplosion.explode(level, null, at.x, at.y, at.z, SHELL_EXPLOSIVE_RADIUS, 1F,
                damage, 1D, 1D);
    }

    /** {@code XFactoryCatapult.LAMBDA_SUBMUNITION}: 7.5 block blast with the standard allocator. */
    public static void submunition(Level level, LivingEntity thrower, Vec3 at, float damage) {
        GrenadeExplosion.destroyBlocks(level, at.x, at.y, at.z, SUBMUNITION_RADIUS);
        GrenadeExplosion.explode(level, thrower, at.x, at.y, at.z, SUBMUNITION_RADIUS, 1F,
                damage, 1D, 1D);
    }

    /** {@code XFactoryFolly.LAMBDA_NUKE_IMPACT}: the 100 radius MK5 plus its torex. */
    public static void follyNuke(Level level, Vec3 at) {
        level.addFreshEntity(NukeExplosion.statFac(level, FOLLY_NUKE_RADIUS, at.x, at.y, at.z));
        NukeTorex.statFacStandard(level, at.x, at.y, at.z, FOLLY_NUKE_RADIUS);
    }

    /**
     * {@code XFactoryCatapult.incrementRad(world, x, y, z, mult)}: a 5x5 chunk cross with
     * {@code 50F / (|i| + |j| + 1) * mult} RAD, skipping the four diagonal corners.
     */
    public static void incrementRad(Level level, double posX, double posY, double posZ, float mult) {
        for (int i = -2; i <= 2; i++) {
            for (int j = -2; j <= 2; j++) {
                if (Math.abs(i) + Math.abs(j) < 4) {
                    RadiationData.increment(level, (int) Math.floor(posX + i * 16D),
                            (int) Math.floor(posY), (int) Math.floor(posZ + j * 16D),
                            50F / (Math.abs(i) + Math.abs(j) + 1) * mult);
                }
            }
        }
    }

    /** {@code XFactoryCatapult.spawnMush}: muke sound, explosion emitter and the ported torex. */
    public static void spawnMush(Level level, Vec3 at, boolean balefire) {
        if (level.isClientSide) return;
        level.playSound(null, at.x, at.y + 0.5D, at.z, mukeExplosion(), SoundSource.BLOCKS, 15F, 1F);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 0.5D, at.z, balefire ? 6 : 3,
                    2D, 1D, 2D, 0D);
        }
        NukeTorex.statFacStandard(level, at.x, at.y + 0.5D, at.z, balefire ? 20F : 12F);
    }

    private static void spawnLingeringFire(Level level, Vec3 at, int type, float width, float height,
            int duration) {
        if (level.isClientSide) return;
        LingeringFireEntity fire = new LingeringFireEntity(level).setArea(width, height)
                .setDuration(duration).setType(type);
        fire.setPos(at.x, at.y, at.z);
        level.addFreshEntity(fire);
    }

    private static SoundEvent mukeExplosion() {
        return SoundEvent.createVariableRangeEvent(new ResourceLocation("hbm:weapon.mukeexplosion"));
    }

    private Guns8Impacts() { }
}
