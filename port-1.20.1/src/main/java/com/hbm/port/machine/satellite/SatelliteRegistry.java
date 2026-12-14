package com.hbm.port.machine.satellite;

import java.util.Map;
import javax.annotation.Nullable;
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
 *
 * <p>Ids 2 and 11 instantiate the plain {@link SatelliteBase}: the 1.7.10 {@code SatelliteRadar}
 * and {@code SatelliteRayScan} command handlers read the radar target cache and the ray-event map,
 * neither of which is part of this slice.</p>
 */
public final class SatelliteRegistry {
    /** {@code TileEntityMachineSatLinker.SAT_ID_RANGE}. */
    public static final int SAT_ID_RANGE = 10_000_000;
    /** {@code SatelliteRadar.MAX_SCAN_RANGE}. */
    public static final int MAX_SCAN_RANGE = 1_000;

    private SatelliteRegistry() { }

    /** {@code XSatelliteRegistry.createFromId}; null for an unknown id. */
    @Nullable
    public static SatelliteBase createFromId(int id) {
        return switch (id) {
            case 0 -> new SatelliteMapper();
            case 1 -> new SatelliteScanner();
            case 2 -> new SatelliteBase(2, "LEO_RADAR");
            case 3 -> new SatelliteDeathRay();
            case 4 -> new SatelliteResonator();
            case 5 -> new SatelliteRelay();
            case 6 -> new SatelliteMiner();
            case 7 -> new SatelliteLunarMiner();
            case 8 -> new SatelliteHorizons();
            case 9 -> new SatellitePrecisionLaser();
            case 10 -> new SatelliteDetector();
            case 11 -> new SatelliteBase(11, "NB_RAY_SCANNER");
            case 12 -> new SatelliteScience();
            case 13 -> new SatelliteASAT();
            default -> null;
        };
    }

    /** {@code XSatelliteRegistry.createFromItem}; null when the stack launches no satellite. */
    @Nullable
    public static SatelliteBase createFromItem(ItemStack stack) {
        /* sat_gerald is the original launchable id 8 (SatelliteHorizons, "PAYLOAD_UNKNOWN"). */
        if (stack.is(SatelliteRegistration.SAT_GERALD.get())) return new SatelliteHorizons();
        SatelliteType type = typeOf(stack);
        return type == null ? null : createFromType(type);
    }

    /** The satellite a type launches, with that type's registry id. */
    @Nullable
    public static SatelliteBase createFromType(SatelliteType type) {
        return createFromId(idOf(type));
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

    /** {@code XSatelliteRegistry.idToClass.inverse()}: the registry id of a type, -1 if none. */
    public static int idOf(SatelliteType type) {
        return switch (type) {
            case SPY -> 0;
            case SCANNER -> 1;
            case RADAR -> 2;
            case DEATH_RAY -> 3;
            case XENIUM_RESONATOR -> 4;
            case RELAY -> 5;
            case MINER_ASTRO -> 6;
            case MINER_LUNAR -> 7;
            case PRECISION_LASER -> 9;
            case DETECTOR -> 10;
            case RAY_SCAN -> 11;
            case SCIENCE -> 12;
            case ASAT -> 13;
            case SCIENCE_ASSEMBLER, SCIENCE_SENSOR, ASAT_AMMO -> -1;
        };
    }

    /**
     * {@code XSatelliteRegistry.getFreqFromTargetId}: the frequency whose satellite reports this
     * positional data, or -1.
     */
    public static int getFreqFromTargetId(Level level, String targetId) {
        if (targetId == null || targetId.isEmpty()) return -1;
        for (Map.Entry<Integer, SatelliteBase> entry : SatelliteSavedData.get(level).sats.entrySet()) {
            if (targetId.equals(entry.getValue().getPositionData())) return entry.getKey();
        }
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
