package com.hbm.port.machine.rbmk;

import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.tileentity.machine.rbmk.RBMKDials}.
 *
 * <p>The original stores every dial as a world game rule and caches the parsed values in a
 * per-world map. Stage 1 of the port keeps the same keys, defaults and effective ranges, but
 * stores them in one static {@link Config} instead of game rules. Every getter keeps the
 * original signature by accepting (and ignoring) the level, so the reactor code reads like the
 * original. The setters are the test and integration surface; {@link Config#reset()} restores
 * the complete default table.</p>
 *
 * <p>The one non-obvious default is the column height: the original game rule defaults to 4
 * and is cached as {@code clamp(value, 2, 16) - 1}, i.e. the effective {@link #getColumnHeight}
 * is 3 (four blocks including the core). Both values are exposed: {@link RBMKKeys#KEY_COLUMN_HEIGHT}
 * keeps the original rule default of 4, while {@link Config#columnHeight} starts at 3.</p>
 */
public final class RBMKDials {
    /** The original dial keys and their game-rule defaults. */
    public enum RBMKKeys {
        KEY_SAVE_DIALS("dialSaveDials", true),
        KEY_PASSIVE_COOLING("dialPassiveCooling", 2.5),
        KEY_PASSIVE_COOLING_INNER("dialPassiveCoolingInner", 0.1),
        KEY_COLUMN_HEAT_FLOW("dialColumnHeatFlow", 0.2),
        KEY_FUEL_DIFFUSION_MOD("dialDiffusionMod", 1.0),
        KEY_HEAT_PROVISION("dialHeatProvision", 0.2),
        KEY_COLUMN_HEIGHT("dialColumnHeight", 4),
        KEY_PERMANENT_SCRAP("dialEnablePermaScrap", true),
        KEY_BOILER_HEAT_CONSUMPTION("dialBoilerHeatConsumption", 0.1),
        KEY_CONTROL_SPEED_MOD("dialControlSpeed", 1.0),
        KEY_REACTIVITY_MOD("dialReactivityMod", 1.0),
        KEY_OUTGASSER_MOD("dialOutgasserSpeedMod", 1.0),
        KEY_SURGE_MOD("dialControlSurgeMod", 1.0),
        KEY_FLUX_RANGE("dialFluxRange", 5),
        KEY_REASIM_RANGE("dialReasimRange", 10),
        KEY_REASIM_BOILERS("dialReasimBoilers", false),
        KEY_REASIM_BOILER_SPEED("dialReasimBoilerSpeed", 0.05),
        KEY_DISABLE_MELTDOWNS("dialDisableMeltdowns", false),
        KEY_ENABLE_MELTDOWN_OVERPRESSURE("dialEnableMeltdownOverpressure", false),
        KEY_MODERATOR_EFFICIENCY("dialModeratorEfficiency", 1.0),
        KEY_ABSORBER_EFFICIENCY("dialAbsorberEfficiency", 1.0),
        KEY_REFLECTOR_EFFICIENCY("dialReflectorEfficiency", 1.0),
        KEY_DISABLE_DEPLETION("dialDisableDepletion", false),
        KEY_DISABLE_XENON("dialDisableXenon", false),
        KEY_ABSORBER_HEAT_CONVERSION("dialAbsorberHeatConversion", 0.05);

        public final String keyString;
        public final Object defValue;

        RBMKKeys(String key, Object def) {
            this.keyString = key;
            this.defValue = def;
        }
    }

    /** The complete dial table with the original effective defaults. */
    public static final class Config {
        public boolean saveDials = true;
        public double passiveCooling = 2.5D;
        public double passiveCoolingInner = 0.1D;
        public double columnHeatFlow = 0.2D;
        public double fuelDiffusionMod = 1.0D;
        public double heatProvision = 0.2D;
        /** Effective value of {@code dialColumnHeight - 1}; the rule default is 4. */
        public int columnHeight = 3;
        public boolean permaScrap = true;
        public double boilerHeatConsumption = 0.1D;
        public double controlSpeed = 1.0D;
        public double reactivityMod = 1.0D;
        public double outgasserMod = 1.0D;
        public double surgeMod = 1.0D;
        public int fluxRange = 5;
        public int reasimRange = 10;
        public boolean reasimBoilers = false;
        public double reasimBoilerSpeed = 0.05D;
        public boolean disableMeltdowns = false;
        public boolean enableMeltdownOverpressure = false;
        public double moderatorEfficiency = 1.0D;
        public double absorberEfficiency = 1.0D;
        public double reflectorEfficiency = 1.0D;
        public boolean disableDepletion = false;
        public boolean disableXenon = false;
        public double absorberHeatConversion = 0.05D;

        public void reset() {
            Config d = new Config();
            copyFrom(d);
        }

        public void copyFrom(Config other) {
            this.saveDials = other.saveDials;
            this.passiveCooling = other.passiveCooling;
            this.passiveCoolingInner = other.passiveCoolingInner;
            this.columnHeatFlow = other.columnHeatFlow;
            this.fuelDiffusionMod = other.fuelDiffusionMod;
            this.heatProvision = other.heatProvision;
            this.columnHeight = other.columnHeight;
            this.permaScrap = other.permaScrap;
            this.boilerHeatConsumption = other.boilerHeatConsumption;
            this.controlSpeed = other.controlSpeed;
            this.reactivityMod = other.reactivityMod;
            this.outgasserMod = other.outgasserMod;
            this.surgeMod = other.surgeMod;
            this.fluxRange = other.fluxRange;
            this.reasimRange = other.reasimRange;
            this.reasimBoilers = other.reasimBoilers;
            this.reasimBoilerSpeed = other.reasimBoilerSpeed;
            this.disableMeltdowns = other.disableMeltdowns;
            this.enableMeltdownOverpressure = other.enableMeltdownOverpressure;
            this.moderatorEfficiency = other.moderatorEfficiency;
            this.absorberEfficiency = other.absorberEfficiency;
            this.reflectorEfficiency = other.reflectorEfficiency;
            this.disableDepletion = other.disableDepletion;
            this.disableXenon = other.disableXenon;
            this.absorberHeatConversion = other.absorberHeatConversion;
        }
    }

    /** The static dial table. Tests and integration code may replace or mutate it. */
    public static Config config = new Config();

    private RBMKDials() { }

    public static double getPassiveCooling(Level level) { return config.passiveCooling; }
    public static double getPassiveCoolingInner(Level level) { return config.passiveCoolingInner; }
    public static double getColumnHeatFlow(Level level) { return config.columnHeatFlow; }
    public static double getFuelDiffusionMod(Level level) { return config.fuelDiffusionMod; }
    public static double getFuelHeatProvision(Level level) { return config.heatProvision; }
    public static int getColumnHeight(Level level) { return config.columnHeight; }
    public static boolean getPermaScrap(Level level) { return config.permaScrap; }
    public static double getBoilerHeatConsumption(Level level) { return config.boilerHeatConsumption; }
    public static double getControlSpeed(Level level) { return config.controlSpeed; }
    public static double getReactivityMod(Level level) { return config.reactivityMod; }
    public static double getOutgasserMod(Level level) { return config.outgasserMod; }
    public static double getSurgeMod(Level level) { return config.surgeMod; }
    public static int getFluxRange(Level level) { return config.fluxRange; }
    public static int getReaSimRange(Level level) { return config.reasimRange; }
    public static boolean getReasimBoilers(Level level) { return config.reasimBoilers; }
    public static double getReaSimBoilerSpeed(Level level) { return config.reasimBoilerSpeed; }
    public static boolean getMeltdownsDisabled(Level level) { return config.disableMeltdowns; }
    public static boolean getOverpressure(Level level) { return config.enableMeltdownOverpressure; }
    public static double getModeratorEfficiency(Level level) { return config.moderatorEfficiency; }
    public static double getAbsorberEfficiency(Level level) { return config.absorberEfficiency; }
    public static double getAbsorberHeatConversion(Level level) { return config.absorberHeatConversion; }
    public static double getReflectorEfficiency(Level level) { return config.reflectorEfficiency; }
    public static boolean getDepletion(Level level) { return !config.disableDepletion; }
    public static boolean getXenon(Level level) { return !config.disableXenon; }

    public static void setSaveDials(boolean value) { config.saveDials = value; }
    public static void setPassiveCooling(double value) { config.passiveCooling = value; }
    public static void setPassiveCoolingInner(double value) { config.passiveCoolingInner = value; }
    public static void setColumnHeatFlow(double value) { config.columnHeatFlow = value; }
    public static void setFuelDiffusionMod(double value) { config.fuelDiffusionMod = value; }
    public static void setHeatProvision(double value) { config.heatProvision = value; }
    public static void setColumnHeight(int value) { config.columnHeight = value; }
    public static void setPermaScrap(boolean value) { config.permaScrap = value; }
    public static void setBoilerHeatConsumption(double value) { config.boilerHeatConsumption = value; }
    public static void setControlSpeed(double value) { config.controlSpeed = value; }
    public static void setReactivityMod(double value) { config.reactivityMod = value; }
    public static void setOutgasserMod(double value) { config.outgasserMod = value; }
    public static void setSurgeMod(double value) { config.surgeMod = value; }
    public static void setFluxRange(int value) { config.fluxRange = value; }
    public static void setReaSimRange(int value) { config.reasimRange = value; }
    public static void setReasimBoilers(boolean value) { config.reasimBoilers = value; }
    public static void setReaSimBoilerSpeed(double value) { config.reasimBoilerSpeed = value; }
    public static void setDisableMeltdowns(boolean value) { config.disableMeltdowns = value; }
    public static void setEnableMeltdownOverpressure(boolean value) { config.enableMeltdownOverpressure = value; }
    public static void setModeratorEfficiency(double value) { config.moderatorEfficiency = value; }
    public static void setAbsorberEfficiency(double value) { config.absorberEfficiency = value; }
    public static void setReflectorEfficiency(double value) { config.reflectorEfficiency = value; }
    public static void setDisableDepletion(boolean value) { config.disableDepletion = value; }
    public static void setDisableXenon(boolean value) { config.disableXenon = value; }
    public static void setAbsorberHeatConversion(double value) { config.absorberHeatConversion = value; }
}
