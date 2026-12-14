package com.hbm.port.machine.battery;

/**
 * {@code com.hbm.util.BobMathUtil.getShortNumber}: the compact HE number used by every battery
 * tooltip and by the battery GUIs (k, M, G, T, P, E suffixes).
 */
public final class BatteryFormat {
    private BatteryFormat() { }

    public static String shortNumber(long value) {
        double result;
        String suffix;
        long absolute = Math.abs(value);
        if (absolute >= 1.0E18D) { result = value / 1.0E18D; suffix = "E"; }
        else if (absolute >= 1.0E15D) { result = value / 1.0E15D; suffix = "P"; }
        else if (absolute >= 1.0E12D) { result = value / 1.0E12D; suffix = "T"; }
        else if (absolute >= 1.0E9D) { result = value / 1.0E9D; suffix = "G"; }
        else if (absolute >= 1.0E6D) { result = value / 1.0E6D; suffix = "M"; }
        else if (absolute >= 1.0E3D) { result = value / 1.0E3D; suffix = "k"; }
        else return Long.toString(value);
        result = result <= -100.0D ? Math.round(result * 10.0D) / 10.0D : Math.round(result * 100.0D) / 100.0D;
        return result + suffix;
    }
}
