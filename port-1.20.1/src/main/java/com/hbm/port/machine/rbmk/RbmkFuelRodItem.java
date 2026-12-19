package com.hbm.port.machine.rbmk;

import com.hbm.port.radiation.source.HazardRegistry;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.machine.ItemRBMKRod} with the original burn, xenon, enrichment,
 * depletion, heat diffusion and heat provision arithmetic. The long tooltip is the original one
 * ({@code trait.rbmk.*} lines, {@code trait.rbmx.*} for the DRX rod).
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

    /**
     * Fresh and depleted RADIATION values of the original {@code HazardRegistry.registerRBMKRod}
     * table (base, target, linear). The third value is 1 for the rods registered with the
     * {@code linear} flag, which use {@code 1 - enrichment} instead of {@code 1 - enrichment^2}.
     */
    private static final Map<String, float[]> RADIATION = new HashMap<>();

    private static void radiation(String id, float base, float target) { radiation(id, base, target, false); }

    private static void radiation(String id, float base, float target, boolean linear) {
        RADIATION.put(id, new float[]{base, target, linear ? 1F : 0F});
    }

    static {
        // rod_rbmk = 4; target = wst * rod_rbmk * factor, copied from HazardRegistry lines 363-394.
        radiation("rbmk_fuel_ueu", 1.4F, 1200F);
        radiation("rbmk_fuel_meu", 2F, 1290F);
        radiation("rbmk_fuel_heu233", 20F, 1860F);
        radiation("rbmk_fuel_heu235", 4F, 1800F);
        radiation("rbmk_fuel_uzh", 0.5F, 1200F);
        radiation("rbmk_fuel_thmeu", 7F, 1050F);
        radiation("rbmk_fuel_lep", 17F, 1500F);
        radiation("rbmk_fuel_mep", 25F, 1800F);
        radiation("rbmk_fuel_hep", 20F, 1950F);
        radiation("rbmk_fuel_hep241", 100F, 2100F);
        radiation("rbmk_fuel_lea", 19F, 1560F);
        radiation("rbmk_fuel_mea", 36F, 1830F);
        radiation("rbmk_fuel_hea241", 34F, 2010F);
        radiation("rbmk_fuel_hea242", 38F, 2040F);
        radiation("rbmk_fuel_men", 6F, 1350F);
        radiation("rbmk_fuel_hen", 10F, 1800F);
        radiation("rbmk_fuel_mox", 10F, 1530F);
        radiation("rbmk_fuel_les", 23.4F, 1470F);
        radiation("rbmk_fuel_mes", 23.4F, 1800F);
        radiation("rbmk_fuel_hes", 23.4F, 3000F);
        radiation("rbmk_fuel_leaus", 0F, 2250F);
        radiation("rbmk_fuel_heaus", 0F, 1950F);
        radiation("rbmk_fuel_po210be", 900F, 90F, true);
        radiation("rbmk_fuel_ra226be", 90F, 36F, true);
        radiation("rbmk_fuel_pu238be", 120F, 150F);
        radiation("rbmk_fuel_balefire_gold", 2000F, 600000F, true);
        radiation("rbmk_fuel_flashlead", 50000F, 200F, true);
        radiation("rbmk_fuel_balefire", 1_200_000F, 120_000_000F, true);
        radiation("rbmk_fuel_zfb_bismuth", 10F, 300F);
        radiation("rbmk_fuel_zfb_pu241", 2F, 450F);
        radiation("rbmk_fuel_zfb_am_mix", 10F, 600F);
        radiation("rbmk_fuel_drx", 1_200_000F, 120_000_000F, true);
    }

    /** {@code HazardModifierRBMKRadiation}: base-to-target depletion curve plus xenon poison. */
    public float radiation(ItemStack stack) {
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        float[] entry = key == null ? null : RADIATION.get(key.getPath());
        if (entry == null) return 0F;
        double enrichment = getEnrichment(stack);
        double depletion = entry[2] > 0F ? 1D - enrichment : 1D - enrichment * enrichment;
        double radical = entry[0] + (entry[1] - entry[0]) * depletion;
        return (float) (radical + HazardRegistry.XE135 * getPoisonLevel(stack));
    }

    /** {@code HazardModifierRBMKHot}: fire seconds from the hull heat, capped at 60. */
    public float hot(ItemStack stack) {
        double heat = getHullHeat(stack);
        return (float) Math.max(0D, Math.min(Math.ceil((heat - 100D) / 10D), 60D));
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

    private static String tr(String key, Object... args) {
        return Component.translatable(key, args).getString();
    }

    /** {@code EnumBurnFunc.title}. */
    static String funcTitle(EnumBurnFunc function) {
        return switch (function) {
            case PASSIVE -> ChatFormatting.DARK_GREEN + "SAFE / PASSIVE";
            case LOG_TEN -> ChatFormatting.YELLOW + "MEDIUM / LOGARITHMIC";
            case PLATEU -> ChatFormatting.GREEN + "SAFE / EULER";
            case ARCH -> ChatFormatting.RED + "DANGEROUS / NEGATIVE-QUADRATIC";
            case SIGMOID -> ChatFormatting.GREEN + "SAFE / SIGMOID";
            case SQUARE_ROOT -> ChatFormatting.YELLOW + "MEDIUM / SQUARE ROOT";
            case LINEAR -> ChatFormatting.RED + "DANGEROUS / LINEAR";
            case QUADRATIC -> ChatFormatting.RED + "DANGEROUS / QUADRATIC";
            case EXPERIMENTAL -> ChatFormatting.RED + "EXPERIMENTAL / SINE SLOPE";
        };
    }

    /** {@code ItemRBMKRod.getFuncDescription}. */
    public String getFuncDescription(ItemStack stack) {
        String text = switch (this.function) {
            case PASSIVE -> ChatFormatting.RED + "" + selfRate;
            case LOG_TEN -> "log10(%1$s + 1) * 0.5 * %2$s";
            case PLATEU -> "(1 - e^(-%1$s / 25)) * %2$s";
            case ARCH -> "(%1$s - %1$s\u00b2 / 10000) / 100 * %2$s [0;\u221e]";
            case SIGMOID -> "%2$s / (1 + e^(-(%1$s - 50) / 10))";
            case SQUARE_ROOT -> "sqrt(%1$s) * %2$s / 10";
            case LINEAR -> "%1$s / 100 * %2$s";
            case QUADRATIC -> "%1$s\u00b2 / 10000 * %2$s";
            case EXPERIMENTAL -> "%1$s * (sin(%1$s) + 1) * %2$s";
        };
        double enrichment = getEnrichment(stack);
        String flux = selfRate > 0 ? "(x" + ChatFormatting.RED + " + " + selfRate + ChatFormatting.WHITE + ")" : "x";
        if (enrichment < 1) {
            enrichment = reactivityModByEnrichment(enrichment);
            String enrichmentMod = ChatFormatting.YELLOW + "" + ((int) (enrichment * 1000D) / 1000D) + ChatFormatting.WHITE;
            String enrichmentPer = ChatFormatting.GOLD + " (" + ((int) (enrichment * 1000D) / 10D) + "%)";
            flux = "(" + flux + " * " + enrichmentMod + ")";
            return String.format(Locale.US, text, flux, reactivity).concat(enrichmentPer);
        }
        return String.format(Locale.US, text, flux, reactivity);
    }

    /** {@code ItemRBMKRod.addInformation}: the fuel's whole stat sheet and the live depletion, xenon and temperatures. */
    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> list, TooltipFlag flag) {
        boolean drx = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(this).getPath().equals("rbmk_fuel_drx");
        String t = drx ? "trait.rbmx." : "trait.rbmk.";
        String x = drx ? ".x" : "";
        String deg = drx ? "m" : "\u00b0C";
        list.add(Component.literal(ChatFormatting.ITALIC + this.fullName));
        if (getHullHeat(stack) >= 50 || getCoreHeat(stack) >= 50) {
            list.add(Component.literal(ChatFormatting.GOLD + tr("desc.item.wasteCooling")));
        }
        if (selfRate > 0 || this.function == EnumBurnFunc.SIGMOID) {
            list.add(Component.literal(ChatFormatting.RED + tr(t + "source")));
        }
        list.add(Component.literal(ChatFormatting.GREEN + tr(t + "depletion", ((int) (((yield - getYield(stack)) / yield) * 100000D)) / 1000D + "%")));
        list.add(Component.literal(ChatFormatting.DARK_PURPLE + tr(t + "xenon", ((int) (getPoison(stack) * 1000D) / 1000D) + "%")));
        list.add(Component.literal(ChatFormatting.BLUE + tr(t + "splitsWith", tr(nType.unlocalized + x))));
        list.add(Component.literal(ChatFormatting.BLUE + tr(t + "splitsInto", tr(rType.unlocalized + x))));
        list.add(Component.literal(ChatFormatting.YELLOW + tr(t + "fluxFunc", ChatFormatting.WHITE + getFuncDescription(stack))));
        list.add(Component.literal(ChatFormatting.YELLOW + tr(t + "funcType", funcTitle(this.function))));
        list.add(Component.literal(ChatFormatting.YELLOW + tr(t + "xenonGen", ChatFormatting.WHITE + "x * " + xGen)));
        list.add(Component.literal(ChatFormatting.YELLOW + tr(t + "xenonBurn", ChatFormatting.WHITE + "x\u00b2 / " + xBurn)));
        list.add(Component.literal(ChatFormatting.GOLD + tr(t + "heat", heat + "\u00b0C")));
        list.add(Component.literal(ChatFormatting.GOLD + tr(t + "diffusion", diffusion + "\u00b9/\u00b2")));
        list.add(Component.literal(ChatFormatting.RED + tr(t + "skinTemp", ((int) (getHullHeat(stack) * 10D) / 10D) + deg)));
        list.add(Component.literal(ChatFormatting.RED + tr(t + "coreTemp", ((int) (getCoreHeat(stack) * 10D) / 10D) + deg)));
        list.add(Component.literal(ChatFormatting.DARK_RED + tr(t + "melt", meltingPoint + deg)));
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
