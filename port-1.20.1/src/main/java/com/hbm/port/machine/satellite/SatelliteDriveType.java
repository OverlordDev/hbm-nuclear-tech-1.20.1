package com.hbm.port.machine.satellite;

/**
 * The eleven values of {@code com.hbm.items.machine.ItemDrive.EnumDriveType}, in ordinal order.
 *
 * <p>1.7.10 stored the science satellite's data exchange as a nullable pair of these enum values
 * and wrote their ordinals to the satellite NBT ({@code driveInput} / {@code driveOutput}). The
 * drive <em>items</em> are not ported, but the data model is: {@link SatelliteBase#hasData} and
 * {@link SatelliteBase#produceData} keep the original semantics, so {@code SatelliteScience}
 * produces the same flight-data and orbit-data states. The enum is ported instead of dropping the
 * fields because the ordinals are part of the original satellite NBT contract.</p>
 */
public enum SatelliteDriveType {
    FLASH_EMPTY,
    DISK_EMPTY,
    FLASH_BROKEN,
    DISK_BROKEN,

    FLASH_FLIGHTSIM,
    FLASH_PARTICLESIM,

    DISK_FLIGHTDATA,
    DISK_FLIGHTDATA_PROCESSED,
    DISK_ORBITDATA,
    DISK_ORBITDATA_PROCESSED,

    KLAUS;

    /** {@code EnumUtil.grabEnumSafely}: null for an out-of-range ordinal. */
    public static SatelliteDriveType byOrdinal(int ordinal) {
        SatelliteDriveType[] values = values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : null;
    }
}
