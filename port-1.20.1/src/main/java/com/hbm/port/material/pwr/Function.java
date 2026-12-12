package com.hbm.port.material.pwr;

import java.util.Locale;
import net.minecraft.ChatFormatting;

/**
 * Port of {@code com.hbm.util.function.Function}: the reactivity function of a PWR fuel rod.
 *
 * <p>The 1.7.10 class stores a divisor and an offset which are applied to the neutron flux
 * before the actual curve; {@link #getX(double)} is {@code x / div + off}. The labels are
 * copied verbatim, including the US number formatting (for example {@code 2,500.0}).</p>
 */
public abstract class Function {
    protected double div = 1D;
    protected double off = 0D;

    /** The original German pronunciation of f(x), "F von X", tee hee. */
    public abstract double effonix(double x);
    public abstract String getLabelForFuel();
    public abstract String getDangerFromFuel();

    public Function withDiv(double div) { this.div = div; return this; }
    public Function withOff(double off) { this.off = off; return this; }

    public double getX(double x) { return x / div + off; }
    public String getXName() { return getXName(true); }
    public String getXName(boolean brackets) {
        String x = "x";
        boolean mod = false;
        if (div != 1D) x += " / " + String.format(Locale.US, "%,.1f", div);
        if (off != 0D) x += " + " + String.format(Locale.US, "%,.1f", off);
        if (mod && brackets) x = "(" + x + ")";
        return x;
    }

    /** Divisor applied before the curve, exposed for the reactor and the tests. */
    public double div() { return div; }
    /** Offset applied after the divisor, exposed for the reactor and the tests. */
    public double off() { return off; }

    public static abstract class FunctionSingleArg extends Function {
        protected double level;

        public FunctionSingleArg(double level) { this.level = level; }

        /** Curve coefficient, exposed for the reactor and the tests. */
        public double level() { return level; }
    }

    /**
     * {@code Math.log10(getX(x)) * level}. The constructor sets the offset to one, exactly like
     * the original, so a zero flux yields zero rather than negative infinity.
     */
    public static class FunctionLogarithmic extends FunctionSingleArg {
        public FunctionLogarithmic(double level) { super(level); this.withOff(1D); }

        @Override public double effonix(double x) { return Math.log10(getX(x)) * level; }

        @Override public String getLabelForFuel() {
            return "log10(" + getXName(false) + ") * " + String.format(Locale.US, "%,.1f", this.level);
        }

        @Override public String getDangerFromFuel() {
            return ChatFormatting.YELLOW + "MEDIUM / LOGARITHMIC";
        }
    }

    /**
     * {@code BobMathUtil.squirt(getX(x)) * level}. {@code squirt} is not plain {@code sqrt}:
     * the original adds and subtracts {@code 1 / (x + 2)} so the curve starts exactly at zero.
     */
    public static class FunctionSqrt extends FunctionSingleArg {
        public FunctionSqrt(double level) { super(level); }

        @Override public double effonix(double x) { return squirt(getX(x)) * this.level; }

        @Override public String getLabelForFuel() {
            return "sqrt(" + getXName(false) + ") * " + String.format(Locale.US, "%,.3f", this.level);
        }

        @Override public String getDangerFromFuel() {
            return ChatFormatting.YELLOW + "MEDIUM / SQUARE ROOT";
        }

        /** {@code BobMathUtil.squirt}. */
        public static double squirt(double x) {
            return Math.sqrt(x + 1D / ((x + 2D) * (x + 2D))) - 1D / (x + 2D);
        }
    }
}
