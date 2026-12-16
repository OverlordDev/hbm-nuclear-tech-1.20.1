package com.hbm.port.block.powergen2;

/**
 * Port of the stateful startup counter in {@code GUIMachineTurbineGas.displayStartup}: every call
 * adds a power of ten (units for eight calls, then tens, and so on) while the turbine counter is
 * below 60 and the display is below 8,888,888, and resets to zero above counter 50. Kept free of
 * client classes so the dedicated-server tests can drive the exact original sequence.
 */
public final class StartupDigits {
    private int numberToDisplay;
    private int digitNumber;
    private int exponent;

    /** Advances one render call; returns the number to display. */
    public int advance(int counter) {
        if (numberToDisplay < 8888888 && counter < 60) {
            digitNumber++;
            if (digitNumber == 9) {
                digitNumber = 1;
                exponent++;
            }
            numberToDisplay += (int) Math.pow(10, exponent);
        }
        if (counter > 50) numberToDisplay = 0;
        return numberToDisplay;
    }

    public int numberToDisplay() { return numberToDisplay; }
    public int digitNumber() { return digitNumber; }
    public int exponent() { return exponent; }

    /**
     * The seven digits of {@code drawPowerMeterDisplay}: index 0 is the most significant digit.
     * Also returns how many leading zero digits to blank out with the "off" sprite (244, 0).
     */
    public static int[] digits(int number) {
        int[] digit = new int[7];
        int n = number;
        for (int i = 6; i >= 0; i--) {
            digit[i] = n % 10;
            n /= 10;
        }
        return digit;
    }

    public static int uselessZeros(int[] digit) {
        int count = 0;
        for (int i = 0; i < 6; i++) {
            if (digit[i] == 0) count++;
            else break;
        }
        return count;
    }
}
