package com.hbm.port.machine.satellite;

/**
 * Port of the parts of {@code api.hbm.entity.IRadarDetectableNT} a radar needs: the display name,
 * the blip level, which scan setting applies and whether the blip drives the redstone output.
 *
 * <p>Ported entities do not implement this yet. The radar recognises the ported
 * {@code MissileEntity} and players directly, exactly like the original converters, and accepts
 * any other entity through this interface. The original legacy {@code IRadarDetectable} variant
 * (target enum, descending-missile redstone) is covered by {@link Scan#MISSILE} and
 * {@link #radarRedstone(boolean)}.</p>
 */
public interface RadarDetectable {
    /** The scan flag that has to be enabled for this entity to show up. */
    enum Scan { MISSILE, SHELL }

    /** Lang key used by the radar GUI. */
    String radarName();

    /** {@code IRadarDetectableNT.getBlipLevel()}: dot type and tier-mode redstone value. */
    int radarBlipLevel();

    /** {@code suppliesRedstone(params)}; {@code smartMode} is the radar's smart-mode flag. */
    boolean radarRedstone(boolean smartMode);

    /** {@code paramsApplicable(params)}: which radar scan setting gates this entity. */
    default Scan radarScan() { return Scan.MISSILE; }
}
