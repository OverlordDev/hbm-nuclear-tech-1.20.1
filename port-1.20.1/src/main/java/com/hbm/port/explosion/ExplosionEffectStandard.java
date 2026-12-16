package com.hbm.port.explosion;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/**
 * {@code ExplosionEffectStandard}: server-side {@code random.explode} at volume 4.0 with the
 * original pitch envelope, then the compressed affected-block packet (range 250) whose client
 * handler rebuilds the explosion particles, as in the original. The packet carries the compat
 * explosion's affected blocks.
 */
public class ExplosionEffectStandard implements IExplosionSFX {
    @Override
    public void doEffect(ExplosionVNT explosion, Level level, double x, double y, double z, float size) {
        if (level.isClientSide) return;
        float pitch = (1.0F + (level.random.nextFloat() - level.random.nextFloat()) * 0.2F) * 0.7F;
        level.playSound(null, x, y, z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 4.0F, pitch);
        CombatNetwork.sendAffectedBlocks(level, x, y, z, size, explosion.compat.getToBlow());
    }
}
