package com.hbm.port.machine.rbmk;

import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.machine.ItemRBMKRod} with the original burn, xenon, enrichment,
 * depletion, heat diffusion and heat provision arithmetic. Only the item-side display hooks
 * (the long tooltip, the pellet crafting item and the creative-tab metadata list) are omitted;
 * the simulation values are the original ones.
 */
public class RbmkFuelRodItem extends Item {
    public String fullName = "";
    public double reactivity;
    public double selfRate;
    public EnumBurnFunc function = EnumBurnFunc.LOG_TEN;
    public EnumDepleteFunc depFunc = EnumDepleteFunc.GENTLE_SLOPE;
    public double xGen = 0.5D;
    public double xBurn = 50D;
    public double heat = 1D;
    public double yield;
    public double meltingPoint = 1000D;
    public double diffusion = 0.02D;
    public IRbmkFluxReceiver.NType nType = IRbmkFluxReceiver.NType.SLOW;
    public IRbmkFluxReceiver.NType rType = IRbmkFluxReceiver.NType.FAST;
    public int colorTint = 0x304825;
    public double heatCoeffStart = 0D;
    public double heatCoeffLength = 0D;

    public RbmkFuelRodItem(Properties properties, String fullName) {
        super(properties);
        this.fullName = fullName;
    }

    public RbmkFuelRodItem setTint(int tint) { this.colorTint = tint; return this; }
    public RbmkFuelRodItem setYield(double value) { this.yield = value; return this; }
    public RbmkFuelRodItem setStats(double funcEnd) { return setStats(funcEnd, 0D); }
    public RbmkFuelRodItem setStats(double funcEnd, double selfRate) { this.reactivity = funcEnd; this.selfRate = selfRate; return this; }
    public RbmkFuelRodItem setFunction(EnumBurnFunc value) { this.function = value; return this; }
    public RbmkFuelRodItem setDepletionFunction(EnumDepleteFunc value) { this.depFunc = value; return this; }
    public RbmkFuelRodItem setHeatCoeff(double start, double length) { this.heatCoeffStart = start; this.heatCoeffLength = length; return this; }
    public RbmkFuelRodItem setXenon(double gen, double burn) { this.xGen = gen; this.xBurn = burn; return this; }
    public RbmkFuelRodItem setHeat(double value) { this.heat = value; return this; }
    public RbmkFuelRodItem setDiffusion(double value) { this.diffusion = value; return this; }
    public RbmkFuelRodItem setMeltingPoint(double value) { this.meltingPoint = value; return this; }
    public RbmkFuelRodItem setNeutronTypes(IRbmkFluxReceiver.NType nType, IRbmkFluxReceiver.NType rType) {
        this.nType = nType;
        this.rType = rType;
        return this;
    }

    /** {@code ItemRBMKRod.burn}: poison generation/burnup, reactivity, depletion, core heat. */
    public double burn(Level level, ItemStack stack, double inFlux) {
        inFlux += this.selfRate;

        if (RBMKDials.getXenon(level)) {
            double xenon = getPoison(stack);
            xenon -= xenonBurnFunc(inFlux);
            inFlux *= 1D - getPoisonLevel(stack);
            xenon += xenonGenFunc(inFlux);
            if (xenon < 0D) xenon = 0D;
            if (xenon > 100D) xenon = 100D;
            setPoison(stack, xenon);
        }

        double mult = 1D;
        double coreHeat = this.getCoreHeat(stack);
        if (this.heatCoeffStart != 0 && coreHeat >= this.heatCoeffStart) {
            double prog = (coreHeat - this.heatCoeffStart) / this.heatCoeffLength;
            if (prog > 1) prog = 1;
            mult = Math.sin((prog * Math.PI + Math.PI) / 2);
        }

        double outFlux = reactivityFunc(inFlux, getEnrichment(stack) * mult) * RBMKDials.getReactivityMod(level);

        if (RBMKDials.getDepletion(level)) {
            double y = getYield(stack);
            y -= inFlux;
            if (y < 0D) y = 0D;
            setYield(stack, y);
        }
        coreHeat += outFlux * this.heat;
        this.setCoreHeat(stack, rectify(coreHeat));
        return outFlux;
    }

    static double rectify(double num) {
        if (num > 1_000_000D) num = 1_000_000D;
        if (num < 20D || Double.isNaN(num)) num = 20D;
        return num;
    }

    /** {@code ItemRBMKRod.updateHeat}. */
    public void updateHeat(Level level, ItemStack stack, double mod) {
        double coreHeat = this.getCoreHeat(stack);
        double hullHeat = this.getHullHeat(stack);
        if (coreHeat > hullHeat) {
            double mid = (coreHeat - hullHeat) / 2D;
            double diffusion = this.diffusion * RBMKDials.getFuelDiffusionMod(level) * mod;
            this.setCoreHeat(stack, rectify(coreHeat - mid * diffusion));
            this.setHullHeat(stack, rectify(hullHeat + mid * diffusion));
        }
    }

    /** {@code ItemRBMKRod.provideHeat}. */
    public double provideHeat(Level level, ItemStack stack, double heat, double mod) {
        double hullHeat = this.getHullHeat(stack);

        if (hullHeat > this.meltingPoint) {
            double coreHeat = this.getCoreHeat(stack);
            double avg = (heat + hullHeat + coreHeat) / 3D;
            this.setCoreHeat(stack, avg);
            this.setHullHeat(stack, avg);
            return avg - heat;
        }

        if (hullHeat <= heat) return 0;
        double ret = (hullHeat - heat) / 2;
        ret *= RBMKDials.getFuelHeatProvision(level) * mod;
        hullHeat -= ret;
        this.setHullHeat(stack, hullHeat);
        return ret;
    }

    public enum EnumBurnFunc {
        PASSIVE,
        LOG_TEN,
        PLATEU,
        ARCH,
        SIGMOID,
        SQUARE_ROOT,
        LINEAR,
        QUADRATIC,
        EXPERIMENTAL
    }

    /** {@code ItemRBMKRod.reactivityFunc}. */
    public double reactivityFunc(double in, double enrichment) {
        double flux = in * reactivityModByEnrichment(enrichment);
        return switch (this.function) {
            case PASSIVE -> this.selfRate * enrichment;
            case LOG_TEN -> Math.log10(flux + 1) * 0.5D * this.reactivity;
            case PLATEU -> (1 - Math.pow(Math.E, -flux / 25D)) * this.reactivity;
            case ARCH -> Math.max((flux - (flux * flux / 10000D)) / 100D * this.reactivity, 0D);
            case SIGMOID -> this.reactivity / (1 + Math.pow(Math.E, -(flux - 50D) / 10D));
            case SQUARE_ROOT -> Math.sqrt(flux) * this.reactivity / 10D;
            case LINEAR -> flux / 100D * this.reactivity;
            case QUADRATIC -> flux * flux / 10000D * this.reactivity;
            case EXPERIMENTAL -> flux * (Math.sin(flux) + 1) * this.reactivity;
        };
    }

    public enum EnumDepleteFunc {
        LINEAR,
        RAISING_SLOPE,
        BOOSTED_SLOPE,
        GENTLE_SLOPE,
        STATIC
    }

    /** {@code ItemRBMKRod.reactivityModByEnrichment}. */
    public double reactivityModByEnrichment(double enrichment) {
        return switch (this.depFunc) {
            case STATIC -> 1D;
            case BOOSTED_SLOPE -> enrichment + Math.sin((enrichment - 1) * (enrichment - 1) * Math.PI);
            case RAISING_SLOPE -> enrichment + (Math.sin(enrichment * Math.PI) / 2D);
            case GENTLE_SLOPE -> enrichment + (Math.sin(enrichment * Math.PI) / 3D);
            default -> enrichment;
        };
    }

    public double xenonGenFunc(double flux) { return flux * this.xGen; }
    public double xenonBurnFunc(double flux) { return (flux * flux) / this.xBurn; }

    public static double getEnrichment(ItemStack stack) {
        return getYield(stack) / ((RbmkFuelRodItem) stack.getItem()).yield;
    }

    public static double getPoisonLevel(ItemStack stack) { return getPoison(stack) / 100D; }

    // Special flux curve API of the original, unused by the stage-1 fuel table.
    public boolean specialFluxCurve = false;
    private BiFunction<Double, Double, Double> ratioCurve;
    private BiFunction<Double, Double, Double> fluxCurve;

    public RbmkFuelRodItem setFluxCurve(boolean value) { this.specialFluxCurve = value; return this; }
    public RbmkFuelRodItem setOutputRatioCurve(Function<Double, Double> func) {
        this.ratioCurve = (fluxRatioIn, depletion) -> func.apply(fluxRatioIn) * 1.0D;
        return this;
    }
    public RbmkFuelRodItem setDepletionOutputRatioCurve(BiFunction<Double, Double, Double> func) { this.ratioCurve = func; return this; }
    public RbmkFuelRodItem setOutputFluxCurve(BiFunction<Double, Double, Double> func) { this.fluxCurve = func; return this; }
    public double fluxRatioOut(double fluxRatioIn, double depletion) {
        return Mth.clamp(this.ratioCurve.apply(fluxRatioIn, depletion), 0, 1);
    }
    public double fluxFromRatio(double quantity, double ratio) { return this.fluxCurve.apply(quantity, ratio); }

    public static void setYield(ItemStack stack, double value) { setDouble(stack, "yield", value); }
    public static double getYield(ItemStack stack) { return getDouble(stack, "yield"); }
    public static void setPoison(ItemStack stack, double value) { setDouble(stack, "xenon", value); }
    public static double getPoison(ItemStack stack) { return getDouble(stack, "xenon"); }
    public static void setCoreHeat(ItemStack stack, double value) { setDouble(stack, "core", value); }
    public static double getCoreHeat(ItemStack stack) { return getDouble(stack, "core"); }
    public static void setHullHeat(ItemStack stack, double value) { setDouble(stack, "hull", value); }
    public static double getHullHeat(ItemStack stack) { return getDouble(stack, "hull"); }

    public static void setDouble(ItemStack stack, String key, double value) {
        if (stack.getTag() == null) setNbtDefaults(stack);
        stack.getTag().putDouble(key, value);
    }

    public static double getDouble(ItemStack stack, String key) {
        if (stack.getTag() == null) setNbtDefaults(stack);
        return stack.getTag().getDouble(key);
    }

    private static void setNbtDefaults(ItemStack stack) {
        CompoundTag tag = new CompoundTag();
        stack.setTag(tag);
        if (stack.getItem() instanceof RbmkFuelRodItem rod) tag.putDouble("yield", rod.yield);
        tag.putDouble("core", 20D);
        tag.putDouble("hull", 20D);
    }

    @Override
    public void onCraftedBy(ItemStack stack, Level level, net.minecraft.world.entity.player.Player player) {
        setNbtDefaults(stack);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getEnrichment(stack) < 1D;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round((float) (1D - getEnrichment(stack)) * 13F);
    }
}
