package com.hbm.port.machine;

/**
 * Helpers for syncing ints larger than a short through {@code ContainerData}: the vanilla
 * container data packet writes each value as a short, so large values are split into two
 * 15-bit words and rejoined on the client.
 */
public final class ShortSync {
    private ShortSync() { }

    public static int low(int value) { return value & 0x7FFF; }
    public static int high(int value) { return (value >>> 15) & 0x7FFF; }
    public static int join(int low, int high) { return (low & 0x7FFF) | ((high & 0x7FFF) << 15); }
}
