package com.hbm.port.block.legacy3;

/** Original {@code IRORInfo}/{@code IRORInteractive} constants and integer parsing. */
final class Legacy3Ror {
    static final String PREFIX_VALUE = "VAL:";
    static final String PREFIX_FUNCTION = "FUN:";
    static final String NAME_SEPARATOR = "!";
    static final String PARAM_SEPARATOR = ":";

    private Legacy3Ror() { }

    static int parseInt(String value) {
        return parseInt(value, Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    static int parseInt(String value, int min, int max) {
        int result;
        try {
            result = Integer.parseInt(value);
        } catch (Exception first) {
            try {
                result = (int) Math.round(Double.parseDouble(value));
            } catch (Exception second) {
                throw new IllegalArgumentException("Parameter in invalid format: " + value);
            }
        }
        if (result < min || result > max) throw new IllegalArgumentException("Parameter out of range: " + value);
        return result;
    }
}
