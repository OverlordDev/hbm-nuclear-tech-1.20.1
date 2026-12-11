package com.hbm.port.api.fluid.trait;

import com.hbm.port.api.fluid.HbmFluid;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

/**
 * Port of {@code com.hbm.inventory.fluid.trait.FT_Heatable}: the heating steps of a fluid and the
 * efficiency of the different heating machine types.
 *
 * <p>{@link #addStep(int, int, HbmFluid, int)} keeps the original argument order
 * {@code (heat, requiredAmount, producedType, producedAmount)} and the original "add in ascending
 * heat order" contract. The original tooltip and JSON config methods are omitted.</p>
 *
 * <p>Steps whose produced fluid is not ported yet are omitted from the data table (see
 * {@code HbmFluids}); unlike the original, {@link #getFirstStep()} therefore returns {@code null}
 * for a heatable fluid that currently has no ported step instead of throwing.</p>
 */
public class FT_Heatable extends FluidTrait {
    protected List<HeatingStep> steps = new ArrayList<>();
    protected HashMap<HeatingType, Double> efficiency = new HashMap<>();

    /** Add in ascending order, lowest heat required goes first. */
    public FT_Heatable addStep(int heat, int req, HbmFluid type, int prod) {
        this.steps.add(new HeatingStep(req, heat, type, prod));
        return this;
    }

    /** Sets the efficiency for a machine type; the main difference is with water. */
    public FT_Heatable setEff(HeatingType type, double eff) {
        this.efficiency.put(type, eff);
        return this;
    }

    public double getEfficiency(HeatingType type) {
        Double eff = this.efficiency.get(type);
        return eff != null ? eff : 0.0D;
    }

    public HeatingStep getFirstStep() {
        return this.steps.isEmpty() ? null : this.steps.get(0);
    }

    /** All registered steps in the original order; the port's data table may be incomplete. */
    public List<HeatingStep> getSteps() {
        return Collections.unmodifiableList(this.steps);
    }

    public static class HeatingStep {
        public final int amountReq;
        public final int heatReq;
        public final HbmFluid typeProduced;
        public final int amountProduced;

        public HeatingStep(int req, int heat, HbmFluid type, int prod) {
            this.amountReq = req;
            this.heatReq = heat;
            this.typeProduced = type;
            this.amountProduced = prod;
        }
    }

    /** {@code FT_Heatable.HeatingType}, values and declaration order unchanged. */
    public enum HeatingType {
        BOILER,
        HEATEXCHANGER,
        PWR,
        ICF,
        PA
    }
}
