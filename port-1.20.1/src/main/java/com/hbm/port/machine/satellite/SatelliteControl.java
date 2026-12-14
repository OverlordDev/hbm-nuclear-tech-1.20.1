package com.hbm.port.machine.satellite;

import javax.annotation.Nullable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Server-authoritative entry point for satellite commands and coordinate actions.
 *
 * <p>1.7.10 delivered commands through the RoR functions of
 * {@code TileEntityMachineSatLink} ({@code tx} / {@code txrx}) and its OpenComputers callbacks, and
 * coordinate clicks through {@code ItemSatDesignator}, {@code ItemSatInterface} and the tracking
 * radar's {@code sat_relay} slot. Only the two item paths are ported as inputs
 * ({@link SatDesignatorItem}, {@link SatelliteCoordsMessage}); the link terminal and the radar relay
 * slot are not part of this slice. This class is the ported replacement: every method refuses to
 * run on the client, resolves the satellite from the orbit registry and marks the saved data dirty
 * exactly like the original terminal did after a command.</p>
 *
 * <p>{@link SatDockEntity#sendCommand(String...)} and
 * {@link SatDockEntity#coordinateAction(Player, int, int, int)} call this API with their chip
 * frequency, so the dock is the ported satellite terminal. The original command strings are kept on
 * each satellite class ({@code fire}, {@code canfire}, {@code survey}, ...).</p>
 */
public final class SatelliteControl {
    private SatelliteControl() { }

    /** The satellite on {@code freq} in this level, or null on the client or an empty frequency. */
    @Nullable
    public static SatelliteBase satellite(Level level, int freq) {
        if (level == null || level.isClientSide) return null;
        return SatelliteSavedData.get(level).getSatFromFreq(freq);
    }

    /** Sends {@code SatelliteBase.onCommand} to the satellite on {@code freq}. */
    public static boolean command(Level level, int freq, String... command) {
        return command(level, satellite(level, freq), command);
    }

    /** Sends {@code SatelliteBase.onCommand} to a resolved satellite. */
    public static boolean command(Level level, SatelliteBase satellite, String... command) {
        if (level == null || level.isClientSide || satellite == null || command == null
                || command.length <= 0) {
            return false;
        }
        satellite.onCommand(level, command);
        SatelliteSavedData.get(level).setDirty();
        return true;
    }

    /** Hands a coordinate click to the satellite on {@code freq} (the designator path). */
    public static boolean coordinateAction(Level level, int freq, Player player, int x, int y, int z) {
        return coordinateAction(level, satellite(level, freq), player, x, y, z);
    }

    /** Hands a coordinate click to a resolved satellite. */
    public static boolean coordinateAction(Level level, SatelliteBase satellite, Player player,
            int x, int y, int z) {
        if (level == null || level.isClientSide || satellite == null) return false;
        satellite.onCoordAction(level, player, x, y, z);
        SatelliteSavedData.get(level).setDirty();
        return true;
    }
}
