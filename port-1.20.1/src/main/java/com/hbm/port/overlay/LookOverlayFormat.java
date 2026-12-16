package com.hbm.port.overlay;

import java.util.Locale;

/**
 * Exact formatting helpers copied from the original {@code ILookOverlay} print hooks and
 * {@code BobMathUtil}. Every method reproduces the original arithmetic and string shape;
 * the {@code millis} overloads exist only so tests can pin the blink phase deterministically.
 */
public final class LookOverlayFormat {
    // EnumChatFormatting codes as they appear in the original line strings.
    public static final String GREEN = "\u00a7a";
    public static final String RED = "\u00a7c";
    public static final String YELLOW = "\u00a7e";
    public static final String GOLD = "\u00a76";
    public static final String AQUA = "\u00a7b";
    public static final String GRAY = "\u00a77";
    public static final String DARK_RED = "\u00a74";
    public static final String WHITE = "\u00a7f";
    public static final String RESET = "\u00a7r";

    private LookOverlayFormat() { }

    /** A line split by the original {@code &[color&]} prefix; colour defaults to white. */
    public record ColoredLine(int color, String text) { }

    /**
     * The parse inside {@code ILookOverlay.printGeneric}: a line starting with {@code &[]}
     * takes the decimal integer between {@code &[} and the last {@code &]} as its colour.
     */
    public static ColoredLine parseColorPrefix(String line) {
        if (line != null && line.startsWith("&[")) {
            int end = line.lastIndexOf("&]");
            int color = Integer.parseInt(line.substring(2, end));
            return new ColoredLine(color, line.substring(end + 2));
        }
        return new ColoredLine(0xFFFFFF, line);
    }

    public static String colorPrefix(int color, String text) {
        return "&[" + color + "&]" + text;
    }

    /** {@code BobMathUtil.format}: US thousand-grouped integer. */
    public static String format(long amount) {
        return String.format(Locale.US, "%,d", amount);
    }

    /** {@code BobMathUtil.getShortNumber}, copied verbatim (k/M/G/T/P/E, two-decimal rounding). */
    public static String shortNumber(long value) {
        double result;
        String suffix = "";
        long abs = Math.abs(value);
        if (abs >= Math.pow(10, 18)) {
            result = value / Math.pow(10, 18);
            suffix = "E";
        } else if (abs >= Math.pow(10, 15)) {
            result = value / Math.pow(10, 15);
            suffix = "P";
        } else if (abs >= Math.pow(10, 12)) {
            result = value / Math.pow(10, 12);
            suffix = "T";
        } else if (abs >= Math.pow(10, 9)) {
            result = value / Math.pow(10, 9);
            suffix = "G";
        } else if (abs >= Math.pow(10, 6)) {
            result = value / Math.pow(10, 6);
            suffix = "M";
        } else if (abs >= Math.pow(10, 3)) {
            result = value / Math.pow(10, 3);
            suffix = "k";
        } else {
            return Long.toString(value);
        }
        if (result <= -100.0) {
            result = Math.round(result * 10.0) / 10.0;
        } else {
            result = Math.round(result * 100.0) / 100.0;
        }
        return result + suffix;
    }

    /** {@code BobMathUtil.getBlink}: true for the first half of every second. */
    public static boolean blink(long millis) {
        return millis % 1000 < 500;
    }

    public static boolean blink() {
        return blink(System.currentTimeMillis());
    }

    /** The blinking warning colour used by the overspeed/altitude hooks. */
    public static int blinkColor(long millis) {
        return blink(millis) ? 0xff0000 : 0xffff00;
    }

    public static String blinkLine(String text) {
        return blinkLine(text, System.currentTimeMillis());
    }

    public static String blinkLine(String text, long millis) {
        return colorPrefix(blinkColor(millis), text);
    }

    /**
     * The red-to-green charge colour of the battery, socket and mass-storage hooks:
     * {@code ((int)(0xFF - 0xFF * percent)) << 16 | ((int)(0xFF * percent) << 8)}.
     */
    public static int percentColor(double percent) {
        return ((int) (0xFF - 0xFF * percent)) << 16 | ((int) (0xFF * percent) << 8);
    }

    /** The charge-percent line: floored hundredths printed as a Java double with a {@code %}. */
    public static String percentLine(double percent) {
        int charge = (int) Math.floor(percent * 10_000D);
        return colorPrefix(percentColor(percent), (charge / 100D) + "%");
    }

    /**
     * The stirling/sawmill heat-percent line: same percent text, but an over-100% heat
     * forces pure red before the colour is computed.
     */
    public static String heatPercentLine(long heat, long maxHeat) {
        double percent = (double) heat / (double) maxHeat;
        int charge = (int) Math.floor(percent * 10_000D);
        int color = percentColor(percent);
        if (percent > 1D) color = 0xff0000;
        return colorPrefix(color, (charge / 100D) + "%");
    }

    /** Tank line with plain integers: {@code -> Name: fill/maxmB} (input green, output red). */
    public static String tankLine(boolean input, String fluidName, long fill, long maxFill) {
        return (input ? GREEN : RED) + (input ? "-> " : "<- ") + RESET + fluidName + ": " + fill + "/" + maxFill + "mB";
    }

    /** Tank line with grouped integers and spaces: {@code -> Name: fill / maxmB} (boilers, pumps). */
    public static String tankLineFormatted(boolean input, String fluidName, long fill, long maxFill) {
        return (input ? GREEN : RED) + (input ? "-> " : "<- ") + RESET + fluidName + ": "
                + format(fill) + " / " + format(maxFill) + "mB";
    }

    /** {@code "1.5k / 2MHE"} style power line from the battery and condenser hooks. */
    public static String powerLine(long power, long maxPower) {
        return shortNumber(power) + " / " + shortNumber(maxPower) + "HE";
    }

    /** Heat line with a space before the unit, as in {@code "%,d TU"}. */
    public static String heatLine(long heat) {
        return format(heat) + " TU";
    }

    /** Heat line without the space, as in the heat-boiler hooks: {@code "%,dTU"}. */
    public static String heatLineNoSpace(long heat) {
        return format(heat) + "TU";
    }

    /**
     * The 25-cell progress bar of the sawmill hook. The limiter uses the original integer
     * arithmetic {@code progress * 26 / processingTime}; the colour resets at the limiter.
     */
    public static String progressBar(int progress, int processingTime) {
        if (processingTime <= 0) processingTime = 1;
        int limiter = progress * 26 / processingTime;
        StringBuilder bar = new StringBuilder(GREEN).append("[ ");
        for (int i = 0; i < 25; i++) {
            if (i == limiter) bar.append(RESET);
            bar.append('\u258f');
        }
        bar.append(GREEN).append(" ]");
        return bar.toString();
    }
}
