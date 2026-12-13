package com.hbm.port.machine.satellite;

/**
 * The sixteen values of the original {@code ItemSatellite.EnumSatType}, in ordinal order, with the
 * registry id and the original sprite name each value used.
 *
 * <p>1.7.10 shipped one metadata item {@code satellite}; the port has no metadata items, so every
 * value becomes its own item {@code hbm:satellite_<name>}. The sprite is still the original
 * {@code textures/items/satellite.<name>.png}, written to {@code textures/item/satellite.<name>.png}.</p>
 */
public enum SatelliteType {
    SPY("satellite_spy", "satellite.spy", "NOT_A_SPY_SATELLITE_:)"),
    SCANNER("satellite_scanner", "satellite.scanner", "DEPTH_SCANNER"),
    RADAR("satellite_radar", "satellite.radar", "LEO_RADAR"),
    MINER_ASTRO("satellite_miner_astro", "satellite.miner_astro", "ASTEROID_MINER"),
    MINER_LUNAR("satellite_miner_lunar", "satellite.miner_lunar", "LUNAR_MINER"),
    PRECISION_LASER("satellite_precision_laser", "satellite.precision_laser", "ORBITAL_TATOO_REMOVER"),
    DEATH_RAY("satellite_death_ray", "satellite.death_ray", "ORBITAL_FUN_PLATFORM_:)"),
    XENIUM_RESONATOR("satellite_xenium_resonator", "satellite.xenium_resonator", "XEN_RELAY"),
    RELAY("satellite_relay", "satellite.relay", "DIMENSIONAL_RELAY"),
    DETECTOR("satellite_detector", "satellite.detector", "UWB_EMISSION_DETECTOR"),
    RAY_SCAN("satellite_ray_scan", "satellite.ray_scan", "NB_RAY_SCANNER"),
    SCIENCE("satellite_science", "satellite.science", "SCIENCE_PROBE"),
    SCIENCE_ASSEMBLER("satellite_science_assembler", "satellite.science_assembler", "SCIENCE_PROBE"),
    SCIENCE_SENSOR("satellite_science_sensor", "satellite.science_sensor", "SCIENCE_PROBE"),
    ASAT("satellite_asat", "satellite.asat", "ORBITAL_MISSILE_PLATFORM"),
    ASAT_AMMO("satellite_asat_ammo", "satellite.asat_ammo", "ORBITAL_MISSILE_PLATFORM");

    /** Original {@code EnumSatType.ordinal()}; the launch registry ids 0..13 are the first fourteen. */
    public final int legacyOrdinal;
    private final String id;
    private final String sprite;
    private final String typeName;

    SatelliteType(String id, String sprite, String typeName) {
        this.legacyOrdinal = this.ordinal();
        this.id = id;
        this.sprite = sprite;
        this.typeName = typeName;
    }

    public String id() { return this.id; }

    /** Original sprite path below {@code textures/items/}. */
    public String sprite() { return this.sprite; }

    /** {@code SatelliteBase.getType()} of the satellite this item launches. */
    public String typeName() { return this.typeName; }

    /** {@code item.satellite.<name>} of the original unlocalized name. */
    public String legacyLangKey() { return "item.satellite." + this.id.substring("satellite_".length()); }
}
