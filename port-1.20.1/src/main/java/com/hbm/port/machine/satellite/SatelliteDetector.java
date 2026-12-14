package com.hbm.port.machine.satellite;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.saveddata.satellites.SatelliteDetector}: the global list of radiation
 * bursts, the original lifetimes and inaccuracies, and the {@code survey}/{@code count}/
 * {@code gettype}/{@code getposition} commands.
 *
 * <p>1.7.10 keyed the burst dimension by {@code world.provider.dimensionId}; the port stores the
 * 1.20.1 {@link net.minecraft.resources.ResourceKey} of the level, which is the same identity. The
 * static burst list has the original semantics: reporters are the ported nuke explosion (HIGH) and
 * the ported radar scan (MEDIUM), exactly like {@code EntityNukeExplosionMK5} and
 * {@code TileEntityMachineRadarNT}.</p>
 */
public class SatelliteDetector extends SatelliteBase {
    public static final String CMD_SURVEY = "survey";
    public static final String CMD_COUNT = "count";
    public static final String CMD_GETTYPE = "gettype";
    public static final String CMD_GETPOSITION = "getposition";

    public static final int DURATION_LOW = 15 * 20;
    public static final int DURATION_MEDIUM = 20 / 2;
    public static final int DURATION_HIGH = 60 * 20;

    public static final double INACCURACY_LOW = 10_000D;
    public static final double INACCURACY_MEDIUM = 2_500D;
    public static final double INACCURACY_HIGH = 500D;

    /** The original raw {@code new ArrayList()}, shared by every detector satellite. */
    public static final List<RadiationBurst> bursts = new ArrayList<>();

    public final List<RadiationBurst> cachedResults = new ArrayList<>();

    public SatelliteDetector() { super(10, "UWB_EMISSION_DETECTOR"); }

    @Override
    public List<Component> getInfo(Level level) {
        List<Component> info = new ArrayList<>();
        info.add(itemName(SatelliteType.DETECTOR));
        return info;
    }

    @Override
    public void onCommandImpl(Level level, String... command) {
        if (command.length <= 0 || command[0] == null) return;

        if (command[0].equals(CMD_SURVEY)) {
            this.cachedResults.clear();
            for (RadiationBurst burst : bursts) {
                if (level.dimension().equals(burst.dimension)) this.cachedResults.add(burst);
            }
            return;
        }
        if (command[0].equals(CMD_COUNT)) {
            this.tx = "" + this.cachedResults.size();
            return;
        }
        if (command[0].equals(CMD_GETTYPE) && command.length == 2) {
            RadiationBurst burst = this.getBurstFromIndex(command[1]);
            this.tx = burst == null ? "" : burst.intensity.name();
            return;
        }
        if (command[0].equals(CMD_GETPOSITION) && command.length == 2) {
            RadiationBurst burst = this.getBurstFromIndex(command[1]);
            this.tx = burst == null ? "" : burst.x + ";" + burst.z;
        }
    }

    public RadiationBurst getBurstFromIndex(String command) {
        if (this.cachedResults.size() <= 0) return null;
        int index = parseIndex(command, 1, this.cachedResults.size()) - 1;
        return index < 0 ? null : this.cachedResults.get(index);
    }

    /** {@code SatelliteDetector.reportEvent}. */
    public static void reportEvent(Level level, int lifetime, BurstIntensity intensity, double x, double z) {
        bursts.add(new RadiationBurst(level, lifetime, intensity, (int) Math.floor(x), (int) Math.floor(z)));
    }

    /** {@code SatelliteDetector.updateSystem}, run once per server tick and level. */
    public static void updateSystem(Level level) {
        bursts.removeIf(burst -> level.dimension().equals(burst.dimension)
                && level.getGameTime() > burst.expiresOn);
    }

    public static class RadiationBurst {
        public final ResourceKey<Level> dimension;
        public final long expiresOn;
        public final BurstIntensity intensity;
        public final int x;
        public final int z;

        public RadiationBurst(Level level, int lifetime, BurstIntensity intensity, int x, int z) {
            this.dimension = level.dimension();
            this.expiresOn = level.getGameTime() + lifetime;
            this.intensity = intensity;

            double inaccuracy = intensity == BurstIntensity.LOW ? INACCURACY_LOW
                    : intensity == BurstIntensity.MEDIUM ? INACCURACY_MEDIUM : INACCURACY_HIGH;

            this.x = x + (int) (Mth.clamp(level.random.nextGaussian(), -1D, 1D) * inaccuracy);
            this.z = z + (int) (Mth.clamp(level.random.nextGaussian(), -1D, 1D) * inaccuracy);
        }
    }

    public enum BurstIntensity {
        LOW,    // mini nukes, detectable for 15 seconds
        MEDIUM, // particle accelerators and radar, detectable only briefly for half a second
        HIGH    // full sized nukes, show up for a full minute
    }
}
