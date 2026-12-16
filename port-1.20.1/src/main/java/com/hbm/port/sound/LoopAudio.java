package com.hbm.port.sound;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Server-driven equivalent of the original client {@code getLoopedSound} loops.
 *
 * <p>The original machines created a looping client sound while active and stopped it when
 * inactive ({@code TileEntityLoadedBase} plus per-machine client branches). A dedicated server
 * cannot run that client instance, so the port replays the same event from the server at the
 * clip's own length: the first active tick plays immediately, later plays are spaced by
 * {@code intervalTicks} (clip duration in ticks divided by pitch). {@code range} is the original
 * attenuation radius; the vanilla server broadcast has no separate range parameter, so it is
 * recorded here for tests and documentation while volume/pitch are broadcast exactly.</p>
 */
public final class LoopAudio {
    /** Original loop parameters: legacy key, steady volume, pitch, range and replay interval. */
    public record Spec(String key, float volume, float pitch, float range, int intervalTicks) {}

    public static final Spec PUREX = new Spec("block.chemicalPlant", 1F, 0.75F, 15F, 550);
    public static final Spec CHEMPLANT = new Spec("block.chemicalPlant", 1F, 1F, 15F, 413);
    public static final Spec PYRO = new Spec("block.pyroOperate", 1F, 1F, 15F, 55);
    public static final Spec COMBUSTION = new Spec("block.igeneratorOperate", 1F, 1F, 10F, 160);
    public static final Spec TURBOFAN = new Spec("block.turbofanOperate", 1F, 1F, 50F, 129);
    public static final Spec BOILER = new Spec("block.boiler", 1F, 1F, 10F, 172);
    public static final Spec MOTOR = new Spec("block.motor", 0.5F, 0.75F, 15F, 39);
    public static final Spec ENGINE = new Spec("block.engine", 1F, 1F, 10F, 60);
    public static final Spec ELECTRIC_HUM = new Spec("block.electricHum", 1F, 1F, 7.5F, 100);

    private boolean playing;
    private long nextPlayTick;

    public boolean isPlaying() { return playing; }

    public void stop() { playing = false; }

    /** Fluid valve/switch pitch envelope: 1.0 opening/on, 0.85 closing/off. */
    public static float valvePitch(boolean on) { return on ? 1.0F : 0.85F; }

    /** Turbofan volume/pitch from momentum 0..100 and the afterburner level. */
    public static float turbofanVolume(int momentum) { return momentum / 50F; }
    public static float turbofanPitch(int momentum, int afterburner) {
        return momentum / 200F + 0.5F + afterburner * 0.16F;
    }
    public static int turbofanInterval(int momentum, int afterburner) {
        return Math.max(20, Math.round(129F / turbofanPitch(momentum, afterburner)));
    }

    /**
     * Advances the loop for one server tick at a block position.
     *
     * @return {@code true} when a broadcast was played on this tick
     */
    public boolean tick(Level level, BlockPos pos, boolean active, Spec spec) {
        return tick(level, pos, active, spec.key(), spec.volume(), spec.pitch(), spec.intervalTicks());
    }

    /**
     * Advances the loop for one server tick with explicit key/volume/pitch (dynamic machines).
     *
     * @return {@code true} when a broadcast was played on this tick
     */
    public boolean tick(Level level, BlockPos pos, boolean active, String key,
            float volume, float pitch, int intervalTicks) {
        return tick(level, pos.getX(), pos.getY(), pos.getZ(), active, key, volume, pitch, intervalTicks);
    }

    public boolean tick(Level level, double x, double y, double z, boolean active, String key,
            float volume, float pitch, int intervalTicks) {
        if (level == null || level.isClientSide || !active) {
            playing = false;
            return false;
        }
        long now = level.getGameTime();
        if (playing && now < nextPlayTick) return false;
        playing = true;
        nextPlayTick = now + Math.max(1, intervalTicks);
        HbmSounds.play(level, x, y, z, key, volume, pitch);
        return true;
    }
}
