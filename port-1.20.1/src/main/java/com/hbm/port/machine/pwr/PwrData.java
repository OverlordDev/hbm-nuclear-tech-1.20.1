package com.hbm.port.machine.pwr;

import net.minecraft.world.inventory.ContainerData;

/**
 * Slot table and bit packing for the PWR controller's {@link ContainerData}.
 *
 * <p>The vanilla container-data packet writes every value as a {@code short}, so 64-bit values
 * are split into five 15-bit words, the same scheme as {@code ShortSync}. All other values fit
 * in one word; signed fields are biased by 32768 so the sign survives the unsigned transfer.</p>
 */
final class PwrData {
    static final int CORE_HEAT = 0;
    static final int HULL_HEAT = 5;
    static final int CORE_HEAT_CAPACITY = 10;
    static final int FLUX = 15;
    static final int PROGRESS = 20;
    static final int PROCESS_TIME = 25;
    static final int ROD_LEVEL = 30;
    static final int ROD_TARGET = 35;
    static final int TYPE_LOADED = 40;
    static final int AMOUNT_LOADED = 41;
    static final int ROD_COUNT = 42;
    static final int HEATEX_COUNT = 43;
    static final int CHANNEL_COUNT = 44;
    static final int SOURCE_COUNT = 45;
    static final int HEATSINK_COUNT = 46;
    static final int CONNECTIONS = 47;
    static final int CONNECTIONS_CONTROLLED = 48;
    static final int TANK0_FILL = 49;
    static final int TANK0_TYPE = 51;
    static final int TANK1_FILL = 52;
    static final int TANK1_TYPE = 54;
    static final int ASSEMBLED = 55;
    static final int COUNT = 56;

    private PwrData() { }

    static int word(long value, int index) {
        return (int) ((value >>> (15 * index)) & 0x7FFFL);
    }

    static int signed(int value) {
        return value + 0x8000;
    }

    static int unsign(int value) {
        return value - 0x8000;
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
