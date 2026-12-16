package com.hbm.port.explosion;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Client-only sink for {@link CombatNetwork}, kept apart from the message classes so a dedicated
 * server never loads a client class (the callers go through {@code DistExecutor}).
 *
 * <p>Particle substitutions against the 1.7.10 client effects, all documented deviations:
 * {@code hugeexplosion} becomes {@code EXPLOSION_EMITTER}, {@code largeexplode} and
 * {@code explode} become {@code EXPLOSION}, {@code smoke} stays {@code SMOKE}, and the custom
 * {@code ParticleMukeWave}/{@code ParticleMukeFlash} entities become one {@code hbm:muke} (or
 * {@code hbm:muke_bf} when balefire) particle. The muke hurt-time reset (15/15, yaw 0) and the
 * affected-block velocity math are the original formulas.</p>
 */
public final class CombatClientHandler {
    private CombatClientHandler() { }

    /** {@code ExplosionKnockbackPacket.Handler}: add the three floats to the local motion. */
    public static void handleKnockback(CombatNetwork.KnockbackMessage message) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        player.setDeltaMovement(player.getDeltaMovement().add(message.x(), message.y(), message.z()));
    }

    /** {@code ExplosionEffectStandard.performClient}, with 1.20.1 particle types. */
    public static void performAffectedBlocks(CombatNetwork.AffectedBlocksMessage message) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        performAffectedBlocks(level, message.x(), message.y(), message.z(), message.size(), message.blocks());
    }

    static void performAffectedBlocks(Level level, double x, double y, double z, float size,
            java.util.List<BlockPos> blocks) {
        RandomSource rand = level.random;
        if (size >= 2.0F) {
            level.addParticle(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 1.0D, 0.0D, 0.0D);
        } else {
            level.addParticle(ParticleTypes.EXPLOSION, x, y, z, 1.0D, 0.0D, 0.0D);
        }
        for (BlockPos pos : blocks) {
            double oX = pos.getX() + rand.nextFloat();
            double oY = pos.getY() + rand.nextFloat();
            double oZ = pos.getZ() + rand.nextFloat();
            double dX = oX - x;
            double dY = oY - y;
            double dZ = oZ - z;
            double delta = Math.sqrt(dX * dX + dY * dY + dZ * dZ);
            if (delta == 0D) continue;
            dX /= delta;
            dY /= delta;
            dZ /= delta;
            double mod = 0.5D / (delta / (double) size + 0.1D);
            mod *= rand.nextFloat() * rand.nextFloat() + 0.3F;
            dX *= mod;
            dY *= mod;
            dZ *= mod;
            level.addParticle(ParticleTypes.EXPLOSION, (oX + x) / 2.0D, (oY + y) / 2.0D,
                    (oZ + z) / 2.0D, dX, dY, dZ);
            level.addParticle(ParticleTypes.SMOKE, oX, oY, oZ, dX, dY, dZ);
        }
    }

    /** {@code ClientProxy.effectNT} muke branch: wave+flash particles and the hurt-time reset. */
    public static void handleAuxMuke(CombatNetwork.AuxMukeMessage message) {
        ClientLevel level = Minecraft.getInstance().level;
        LocalPlayer player = Minecraft.getInstance().player;
        if (level == null || player == null) return;
        SimpleParticleType type = (SimpleParticleType) ForgeRegistries.PARTICLE_TYPES.getValue(
                new net.minecraft.resources.ResourceLocation("hbm", message.balefire() ? "muke_bf" : "muke"));
        if (type != null) {
            level.addParticle(type, message.x(), message.y(), message.z(), 0D, 0D, 0D);
        }
        // The original also zeroed attackedAtYaw; 1.20.1 has no such field (hurtDuration is the
        // maxHurtTime rename), so only the two timers are reset here.
        player.hurtTime = 15;
        player.hurtDuration = 15;
    }
}
