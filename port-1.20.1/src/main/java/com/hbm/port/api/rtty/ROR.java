package com.hbm.port.api.rtty;

import java.util.Locale;

/**
 * Port of {@code api.hbm.redstoneoverradio.IRORInteractive} constants and parsing helpers.
 * Command format is {@code name!param:param}; names are lower-cased with {@link Locale#US}.
 */
public final class ROR {
    public static final String PREFIX_VALUE = "VAL:";
    public static final String PREFIX_FUNCTION = "FUN:";
    public static final String NAME_SEPARATOR = "!";
    public static final String PARAM_SEPARATOR = ":";
    public static final String EX_NULL = "Exception: Null Command";
    public static final String EX_NAME = "Exception: Multiple Name Separators";
    public static final String EX_FORMAT = "Exception: Parameter in Invalid Format";

    private ROR() { }

    public static String getCommand(String input) {
        if (input == null || input.isEmpty()) throw new RORFunctionException(EX_NULL);
        String[] parts = input.split(NAME_SEPARATOR);
        if (parts.length <= 0 || parts.length > 2) throw new RORFunctionException(EX_NAME);
        if (parts[0].isEmpty()) throw new RORFunctionException(EX_NULL);
        return parts[0].toLowerCase(Locale.US);
    }

    public static String[] getParams(String input) {
        if (input == null || input.isEmpty()) throw new RORFunctionException(EX_NULL);
        String[] parts = input.split(NAME_SEPARATOR);
        if (parts.length <= 0 || parts.length > 2) throw new RORFunctionException(EX_NAME);
        if (parts.length == 1) return new String[0];
        return parts[1].split(PARAM_SEPARATOR);
    }

    public static int parseInt(String value) {
        return parseInt(value, Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    public static int parseInt(String value, int min, int max) {
        int result;
        try {
            result = Integer.parseInt(value);
        } catch (Exception first) {
            try {
                result = (int) Math.round(Double.parseDouble(value));
            } catch (Exception second) {
                throw new RORFunctionException(EX_FORMAT);
            }
        }
        if (result < min || result > max) throw new RORFunctionException(EX_FORMAT);
        return result;
    }

    public static long parseLong(String value) {
        return parseLong(value, Long.MIN_VALUE, Long.MAX_VALUE);
    }

    public static long parseLong(String value, long min, long max) {
        long result;
        try {
            result = Long.parseLong(value);
        } catch (Exception first) {
            try {
                result = Math.round(Double.parseDouble(value));
            } catch (Exception second) {
                throw new RORFunctionException(EX_FORMAT);
            }
        }
        if (result < min || result > max) throw new RORFunctionException(EX_FORMAT);
        return result;
    }

    public static boolean parseBool(String value) {
        return switch (value.toLowerCase(Locale.US)) {
            case "1", "true", "on" -> true;
            case "0", "false", "off" -> false;
            default -> throw new RORFunctionException(EX_FORMAT);
        };
    }
}
