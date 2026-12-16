package com.hbm.port.machine.turret;

import com.hbm.port.weapon.CasingEjector;
import com.hbm.port.weapon.SpentCasing;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Client side stand-in for the original {@code SpentCasing} particle renderer and
 * {@code CasingCreator}: the exact casing payload is received from {@link TurretNetwork} and
 * emitted as vanilla crit/smoke particles with the same initial motion and variance. The custom
 * textured casing particle of 1.7.10 is not ported.
 */
final class TurretCasingClient {
    private TurretCasingClient() { }

    static void spawn(TurretCasings.Spawn spawn) {
        Minecraft minecraft = Minecraft.getInstance();
        Level level = minecraft.level;
        if (level == null) return;
        if (spawn.kind() == TurretCasings.KIND_CASING) {
            CasingEjector ejector = CasingEjector.fromId(spawn.ejectorId());
            Vec3 motion = ejector == null ? Vec3.ZERO : ejector.getMotion();
            float pitch = spawn.pitch();
            float yaw = spawn.yaw();
            float pitchFactor = ejector == null ? 0F : ejector.getPitchFactor();
            float yawFactor = ejector == null ? 0F : ejector.getYawFactor();
            double mx = motion.x + level.random.nextGaussian() * yawFactor;
            double my = motion.y + level.random.nextGaussian() * pitchFactor;
            double mz = motion.z + level.random.nextGaussian() * yawFactor;
            Vec3 rotated = new Vec3(mx, my, mz)
                    .xRot(pitch + (float) level.random.nextGaussian() * pitchFactor)
                    .yRot(-(yaw + (float) level.random.nextGaussian() * pitchFactor));
            level.addParticle(ParticleTypes.CRIT, spawn.x(), spawn.y(), spawn.z(),
                    rotated.x, rotated.y, rotated.z);
            if (ejector != null) {
                Vec3 offset = new Vec3(ejector.getOffset().x, ejector.getOffset().y,
                        ejector.getOffset().z).xRot(pitch).yRot(-yaw);
                level.addParticle(ParticleTypes.SMOKE, spawn.x() + offset.x,
                        spawn.y() + offset.y, spawn.z() + offset.z, 0D, 0.02D, 0D);
            }
            SpentCasing casing = SpentCasing.fromName(spawn.name());
            if (casing != null && casing.getType() != null && spawn.crouched()) {
                level.addParticle(ParticleTypes.POOF, spawn.x(), spawn.y(), spawn.z(), 0D, 0D, 0D);
            }
        } else {
            Vec3 motion = new Vec3(spawn.sideMotion(), spawn.heightMotion(), spawn.frontMotion())
                    .xRot((float) Math.toRadians(-spawn.pitch()))
                    .yRot((float) Math.toRadians(-spawn.yaw()));
            double variance = spawn.motionVariance();
            double mx = motion.x + level.random.nextGaussian() * variance;
            double my = motion.y + level.random.nextGaussian() * variance;
            double mz = motion.z + level.random.nextGaussian() * variance;
            level.addParticle(ParticleTypes.CRIT, spawn.x(), spawn.y(), spawn.z(), mx, my, mz);
            if (spawn.smoking()) {
                level.addParticle(ParticleTypes.SMOKE, spawn.x(), spawn.y(), spawn.z(),
                        mx * 0.25D, Math.max(0.02D, spawn.smokeLift() * 0.1D), mz * 0.25D);
            }
        }
    }
}
