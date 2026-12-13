package com.hbm.port.machine.satellite;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.saveddata.satellites.XSatelliteRegistry}: the launch registry that maps
 * the original ids 0..13 to satellite types and satellite items to their type, plus the
 * {@code orbit} entry point (the original called it from the Soyuz rocket's satellite mode).
 *
 * <p>Ids and items are the original table:</p>
 *
 * <pre>
 *  0 SPY                satellite:0 (satellite_spy)   6 MINER_ASTRO        satellite:3
 *  1 SCANNER            satellite:1                    7 MINER_LUNAR       satellite:4
 *  2 RADAR              satellite:2                    8 GERALD            sat_gerald
 *  3 DEATH_RAY          satellite:6                    9 PRECISION_LASER   satellite:5
 *  4 XENIUM_RESONATOR   satellite:7                   10 DETECTOR          satellite:9
 *  5 RELAY              satellite:8                   11 RAY_SCAN          satellite:10
 *                                                     12 SCIENCE           satellite:11
 *                                                     13 ASAT              satellite:13
 * </pre>
 *
 * <p>The legacy items ({@code sat_mapper}, {@code sat_scanner}, {@code sat_radar},
 * {@code sat_laser}, {@code sat_resonator}, {@code sat_miner}, {@code sat_lunar_miner}) launch the
 * same seven types, exactly like the original {@code registerLaunchable(Class, Item)} block.
 * {@code satellite:12} (science assembler), {@code satellite:14} (science sensor) and
 * {@code satellite:15} (ASAT ammo) are parts, not launchable satellites, like the original.</p>
 */
public final class SatelliteRegistry {
    /** {@code TileEntityMachineSatLinker.SAT_ID_RANGE}. */
    public static final int SAT_ID_RANGE = 10_000_000;
    /** {@code SatelliteRadar.MAX_SCAN_RANGE}. */
    public static final int MAX_SCAN_RANGE = 1_000;

    private static final SatelliteType[] ID_TO_TYPE = {
            SatelliteType.SPY, SatelliteType.SCANNER, SatelliteType.RADAR, SatelliteType.DEATH_RAY,
            SatelliteType.XENIUM_RESONATOR, SatelliteType.RELAY, SatelliteType.MINER_ASTRO,
            SatelliteType.MINER_LUNAR, null, SatelliteType.PRECISION_LASER, SatelliteType.DETECTOR,
            SatelliteType.RAY_SCAN, SatelliteType.SCIENCE, SatelliteType.ASAT
    };

    private SatelliteRegistry() { }

    /** {@code XSatelliteRegistry.createFromId}; null for an unknown id. */
    public static SatelliteBase createFromId(int id) {
        if (id < 0 || id >= ID_TO_TYPE.length) return null;
        SatelliteType type = ID_TO_TYPE[id];
        if (type == null) return new SatelliteBase(id, "PAYLOAD_UNKNOWN");
        return new SatelliteBase(id, type.typeName());
    }

    /** {@code XSatelliteRegistry.createFromItem}; null when the stack launches no satellite. */
    public static SatelliteBase createFromItem(ItemStack stack) {
        /* sat_gerald is the original launchable id 8 (SatelliteHorizons, "PAYLOAD_UNKNOWN"). */
        if (stack.is(SatelliteRegistration.SAT_GERALD.get())) return new SatelliteBase(8, "PAYLOAD_UNKNOWN");
        SatelliteType type = typeOf(stack);
        if (type == null) return null;
        return new SatelliteBase(idOf(type), type.typeName());
    }

    /** The type a launchable stack carries, or null for chips and non-satellite items. */
    public static SatelliteType typeOf(ItemStack stack) {
        if (stack.getItem() instanceof SatelliteItem item) return item.type;
        if (stack.is(SatelliteRegistration.SAT_MAPPER.get())) return SatelliteType.SPY;
        if (stack.is(SatelliteRegistration.SAT_SCANNER.get())) return SatelliteType.SCANNER;
        if (stack.is(SatelliteRegistration.SAT_RADAR.get())) return SatelliteType.RADAR;
        if (stack.is(SatelliteRegistration.SAT_LASER.get())) return SatelliteType.DEATH_RAY;
        if (stack.is(SatelliteRegistration.SAT_RESONATOR.get())) return SatelliteType.XENIUM_RESONATOR;
        if (stack.is(SatelliteRegistration.SAT_MINER.get())) return SatelliteType.MINER_ASTRO;
        if (stack.is(SatelliteRegistration.SAT_LUNAR_MINER.get())) return SatelliteType.MINER_LUNAR;
        return null;
    }

    private static int idOf(SatelliteType type) {
        for (int id = 0; id < ID_TO_TYPE.length; id++) if (ID_TO_TYPE[id] == type) return id;
        return -1;
    }

    /**
     * {@code XSatelliteRegistry.orbit}: an existing frequency receives the part instead, a free one
     * launches the satellite and runs {@code onOrbit}.
     */
    public static SatelliteBase orbit(Level level, ItemStack stack, int freq, double x, double y, double z) {
        if (level.isClientSide) return null;
        SatelliteSavedData data = SatelliteSavedData.get(level);
        SatelliteBase existing = data.sats.get(freq);

        if (existing != null) {
            existing.onPartDelivered(level, stack);
            return existing;
        }

        SatelliteBase satellite = createFromItem(stack);
        if (satellite == null) return null;
        data.sats.put(freq, satellite);
        satellite.onOrbit(level, x, y, z);
        data.setDirty();
        return satellite;
    }
}
