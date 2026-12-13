package com.hbm.port.machine.fusion;

import net.minecraft.world.inventory.ContainerData;

/**
 * Slot tables and bit packing for the two fusion menus, the same scheme as {@code PwrData}: the
 * vanilla container-data packet writes every value as a {@code short}, so 64-bit values are split
 * into five 15-bit words.
 */
final class FusionData {
    static final int POWER = 0;
    static final int KLYSTRON_ENERGY = 5;
    static final int PLASMA_ENERGY = 10;
    static final int FUEL_CONSUMPTION = 15;
    static final int TEMPERATURE = 20;
    static final int PROGRESS = 21;
    static final int BONUS = 26;
    static final int RECIPE = 31;
    static final int DID_PROCESS = 32;
    static final int CONNECTIONS = 33;
    static final int TANK0_FILL = 34;
    static final int TANK0_TYPE = 36;
    static final int TANK1_FILL = 37;
    static final int TANK1_TYPE = 39;
    static final int TANK2_FILL = 40;
    static final int TANK2_TYPE = 42;
    static final int TANK3_FILL = 43;
    static final int TANK3_TYPE = 45;
    static final int COOLANT0_FILL = 46;
    static final int COOLANT1_FILL = 48;
    static final int TORUS_COUNT = 50;

    static final int KL_POWER = 0;
    static final int KL_MAX_POWER = 5;
    static final int KL_OUTPUT = 10;
    static final int KL_TARGET = 15;
    static final int KL_AIR_FILL = 20;
    static final int KL_AIR_TYPE = 22;
    static final int KL_CONNECTED = 23;
    static final int KL_POS = 24;
    static final int KLYSTRON_COUNT = 29;

    private FusionData() { }

    static int word(long value, int index) {
        return (int) ((value >>> (15 * index)) & 0x7FFFL);
    }

    static long readLong(ContainerData data, int start) {
        long value = 0L;
        for (int i = 4; i >= 0; i--) value = (value << 15) | (data.get(start + i) & 0x7FFFL);
        return value;
    }

    static double readDouble(ContainerData data, int start) {
        return Double.longBitsToDouble(readLong(data, start));
    }

    static int readInt2(ContainerData data, int start) {
        return (data.get(start) & 0x7FFF) | ((data.get(start + 1) & 0x7FFF) << 15);
    }
}
