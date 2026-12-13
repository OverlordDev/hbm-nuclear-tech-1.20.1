package com.hbm.port.block.bomb.nuke;

import com.hbm.port.nuke.NukeExplosion;
import com.hbm.port.nuke.NukeTorex;
import com.hbm.port.weapon.LingeringFireEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * The detonation half of the seven stage-2 warheads: the original {@code explode()} and
 * {@code igniteTestBomb()} bodies, with every radius, position offset, fallout addition and cloud
 * call taken from the 1.7.10 sources.
 *
 * <p>Each method returns the entities it spawned so the contract tests can assert the exact
 * parameters synchronously and discard them before they tick. The blocks ignore the return value.</p>
 */
public final class NukeBomb2Effects {
    private NukeBomb2Effects() { }

    /** {@code NukeFleija.igniteTestBomb(world, x, y, z, BombConfig.fleijaRadius)}. */
    public static List<Entity> fleija(Level level, BlockPos pos) {
        return fleija(level, pos, NukeBomb2Kind.FLEIJA.radius());
    }

    /** {@code NukePrototype.igniteTestBomb}: the same MK3 fleija path and cloud. */
    public static List<Entity> prototype(Level level, BlockPos pos) {
        return fleija(level, pos, NukeBomb2Kind.PROTOTYPE.radius());
    }

    private static List<Entity> fleija(Level level, BlockPos pos, int radius) {
        List<Entity> out = new ArrayList<>();
        playExplode(level, pos.getX(), pos.getY(), pos.getZ());
        out.add(add(level, NukeMK3Explosion.fleija(level, pos.getX() + 0.5D,
                pos.getY() + 0.5D, pos.getZ() + 0.5D, radius)));
        out.add(cloud(level, NukeCloud.CloudType.FLEIJA, pos.getX(), pos.getY(), pos.getZ(), radius));
        return out;
    }

    /** {@code NukeSolinium.igniteTestBomb}: {@code statFacFleija(...).makeSol()} plus its cloud. */
    public static List<Entity> solinium(Level level, BlockPos pos) {
        int radius = NukeBomb2Kind.SOLINIUM.radius();
        List<Entity> out = new ArrayList<>();
        playExplode(level, pos.getX(), pos.getY(), pos.getZ());
        out.add(add(level, NukeMK3Explosion.solinium(level, pos.getX() + 0.5D,
                pos.getY() + 0.5D, pos.getZ() + 0.5D, radius)));
        out.add(cloud(level, NukeCloud.CloudType.SOLINIUM, pos.getX(), pos.getY(), pos.getZ(),
                radius));
        return out;
    }

    /** {@code NukeN2.igniteTestBomb}: MK5 without fallout and the standard cloud. */
    public static List<Entity> n2(Level level, BlockPos pos) {
        int radius = NukeBomb2Kind.N2.radius();
        List<Entity> out = new ArrayList<>();
        playExplode(level, pos.getX(), pos.getY(), pos.getZ());
        out.add(add(level, NukeExplosion.statFacNoRad(level, radius, pos.getX() + 0.5D,
                pos.getY() + 0.5D, pos.getZ() + 0.5D)));
        out.add(NukeTorex.statFacStandard(level, pos.getX() + 0.5D, pos.getY() + 0.5D,
                pos.getZ() + 0.5D, radius));
        return out;
    }

    /** {@code NukeTsar.igniteTestBomb}: MK5 with fallout and the standard cloud. */
    public static List<Entity> tsar(Level level, BlockPos pos, int radius) {
        List<Entity> out = new ArrayList<>();
        playExplode(level, pos.getX(), pos.getY(), pos.getZ());
        out.add(add(level, NukeExplosion.statFac(level, radius, pos.getX() + 0.5D,
                pos.getY() + 0.5D, pos.getZ() + 0.5D)));
        out.add(NukeTorex.statFacStandard(level, pos.getX() + 0.5D, pos.getY() + 0.5D,
                pos.getZ() + 0.5D, radius));
        return out;
    }

    /**
     * {@code TileEntityNukeBalefire.explode()} and the custom antimatter stage:
     * {@code EntityBalefire} with {@code destructionRange} plus {@code EntityNukeTorex.statFacBale}.
     * The unported {@code ModBlocks.balefire} crater marker becomes one balefire lingering fire.
     */
    public static List<Entity> balefire(Level level, double x, double y, double z, int radius) {
        return balefire(level, x, y, z, y, radius);
    }

    /** Balefire blast at {@code y} but the balefire mushroom cloud at {@code torexY}. */
    public static List<Entity> balefire(Level level, double x, double y, double z, double torexY,
            int radius) {
        List<Entity> out = new ArrayList<>();
        out.add(add(level, NukeBalefireExplosion.create(level, x, y, z, radius)));
        out.add(NukeTorex.statFacBale(level, x, torexY, z, radius));
        LingeringFireEntity fire = new LingeringFireEntity(level)
                .setType(LingeringFireEntity.TYPE_BALEFIRE).setArea(16F, 4F).setDuration(6000);
        fire.setPos(x, y, z);
        out.add(add(level, fire));
        return out;
    }

    /**
     * {@code NukeCustom.explodeCustom}: the original stage cascade. {@code x/y/z} are the block
     * centre the caller passed to {@code explodeCustom}, exactly like the 1.7.10 signature; the
     * per-stage {@code +0.5} offsets are kept even where that puts the explosion one block off the
     * block centre.
     */
    public static List<Entity> custom(Level level, double x, double y, double z,
            NukeCustomNuke.Levels levels) {
        List<Entity> out = new ArrayList<>();
        float tnt = levels.tnt();
        float nuke = levels.nuke();
        float hydro = levels.hydro();
        float amat = levels.amat();
        float dirty = Math.min(levels.dirty(), NukeCustomNuke.MAX_DIRTY);
        float schrab = levels.schrab();
        float euph = levels.euph();

        if (euph > 0F) {
            level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS,
                    100_000F, 1F);
            out.add(add(level, NukeMK3Explosion.fleija(level, x, y, z, 150)));
            out.add(cloud(level, NukeCloud.CloudType.RAINBOW, x, y, z, 50));
        } else if (schrab > 0F) {
            schrab += amat / 2F + hydro / 4F + nuke / 8F + tnt / 16F;
            schrab = Math.min(schrab, NukeCustomNuke.MAX_SCHRAB);
            out.add(add(level, NukeMK3Explosion.fleija(level, x + 0.5D, y + 0.5D, z + 0.5D,
                    (int) schrab)));
            out.add(cloud(level, NukeCloud.CloudType.FLEIJA, x + 0.5D, y + 0.5D, z + 0.5D,
                    (int) schrab));
        } else if (amat > 0F) {
            amat += hydro / 2F + nuke / 4F + tnt / 8F;
            amat = Math.min(amat, NukeCustomNuke.MAX_AMAT);
            out.addAll(balefire(level, x + 0.5D, y + 0.5D, z + 0.5D, y + 5D, (int) amat));
        } else if (hydro > 0F) {
            hydro += nuke / 2F + tnt / 4F;
            hydro = Math.min(hydro, NukeCustomNuke.MAX_HYDRO);
            dirty *= 0.25F;
            out.add(add(level, NukeExplosion.statFac(level, (int) hydro, x + 0.5D, y + 0.5D,
                    z + 0.5D).moreFallout((int) dirty)));
            out.add(NukeTorex.statFacStandard(level, x + 0.5D, y + 5D, z + 0.5D, hydro));
        } else if (nuke > 0F) {
            nuke += tnt / 2F;
            nuke = Math.min(nuke, NukeCustomNuke.MAX_NUKE);
            out.add(add(level, NukeExplosion.statFac(level, (int) nuke, x + 0.5D, y + 5D,
                    z + 0.5D).moreFallout((int) dirty)));
            out.add(NukeTorex.statFacStandard(level, x + 0.5D, y + 5D, z + 0.5D, nuke));
        } else if (tnt >= 75F) {
            tnt = Math.min(tnt, NukeCustomNuke.MAX_TNT);
            out.add(add(level, NukeExplosion.statFacNoRad(level, (int) tnt, x + 0.5D, y + 0.5D,
                    z + 0.5D)));
            out.add(NukeTorex.statFacStandard(level, x + 0.5D, y + 5D, z + 0.5D, tnt));
        } else if (tnt > 0F) {
            // ExplosionLarge.explode(world, x, y, z, tnt, true, true, true).
            level.explode(null, x + 0.5D, y + 0.5D, z + 0.5D, tnt, true,
                    Level.ExplosionInteraction.TNT);
        }
        return out;
    }

    /** {@code EntityCloudFleija}/{@code EntityCloudSolinium}/{@code EntityCloudFleijaRainbow}. */
    public static NukeCloud cloud(Level level, NukeCloud.CloudType type, double x, double y,
            double z, int maxAge) {
        NukeCloud cloud = new NukeCloud(NukeBomb2Registration.cloudType(type), level, type, maxAge);
        cloud.setPos(x, y, z);
        level.addFreshEntity(cloud);
        return cloud;
    }

    private static <T extends Entity> T add(Level level, T entity) {
        level.addFreshEntity(entity);
        return entity;
    }

    private static void playExplode(Level level, double x, double y, double z) {
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 1F,
                0.9F + level.random.nextFloat() * 0.1F);
    }
}
