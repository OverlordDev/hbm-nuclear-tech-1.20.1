package com.hbm.port.machine.battery;

/**
 * 16-bit word packing for {@code ContainerData}. 1.20.1 sends every data slot as a short, so a
 * 64-bit HE value is split into four words and recombined with an explicit {@code 0xFFFF} mask
 * (the client stores the words sign-extended).
 */
public final class BatterySync {
    public static final int WORDS = 4;

    private BatterySync() { }

    public static int word(long value, int index) {
        return (int) ((value >>> (index * 16)) & 0xFFFFL);
    }

    public static long join(int w0, int w1, int w2, int w3) {
        return (w0 & 0xFFFFL) | ((w1 & 0xFFFFL) << 16) | ((w2 & 0xFFFFL) << 32) | ((w3 & 0xFFFFL) << 48);
    }
}
