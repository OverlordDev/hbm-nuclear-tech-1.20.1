package com.hbm.port.item.kits;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import java.util.Locale;
import javax.annotation.Nullable;

/** Port of the nine {@code JetpackPart.EnumJetpackPart} metadata variants, flattened to ids. */
public enum JetpackPartType {
    TANK_COALGAS(HbmFluids.COALGAS, 2_000_000, 0.75D),
    TANK_KEROSENE(HbmFluids.KEROSENE, 4_000_000, 1.0D),
    TANK_JETFUEL(HbmFluids.KEROSENE_REFORM, 8_000_000, 1.25D),
    EXTENSION_TANKS(12_000_000),
    THRUSTERS(0.1D, 1.0D),
    THRUSTER_LARGE(0.3D, 5.0D),
    STABILIZER,
    WINGS(true),
    WINGS_LMG(true);

    public final String id;
    /** Original {@code tankType}; null for non-tank parts. */
    @Nullable public final HbmFluid tankFluid;
    /** Original {@code tankSize}, in micro-buckets. */
    public final int tankSize;
    /** Original {@code velocity}; 0 for parts without a thruster/tank. */
    public final double velocity;
    /** Original {@code fuelUsageMult}. */
    public final double fuelUsageMult;
    public final boolean wings;

    JetpackPartType() {
        this(null, 0, 0D, 1D, false);
    }

    JetpackPartType(int tankSize) {
        this(null, tankSize, 0D, 1D, false);
    }

    JetpackPartType(boolean wings) {
        this(null, 0, 0D, 1D, wings);
    }

    JetpackPartType(double velocity, double fuelUsageMult) {
        this(null, 0, velocity, fuelUsageMult, false);
    }

    JetpackPartType(@Nullable HbmFluid tankFluid, int tankSize, double velocity) {
        this(tankFluid, tankSize, velocity, 1D, false);
    }

    JetpackPartType(@Nullable HbmFluid tankFluid, int tankSize, double velocity, double fuelUsageMult,
            boolean wings) {
        this.id = "jetpack_part_" + this.name().toLowerCase(Locale.ROOT);
        this.tankFluid = tankFluid;
        this.tankSize = tankSize;
        this.velocity = velocity;
        this.fuelUsageMult = fuelUsageMult;
        this.wings = wings;
    }

    public boolean isTank() { return this.tankFluid != null; }
    public boolean isThruster() { return this.velocity > 0D && this.tankFluid == null; }
    public boolean isWings() { return this.wings; }
    /** Original lang key {@code item.jetpack_part.<enum>.name}. */
    public String originalLangKey() {
        return "item.jetpack_part." + this.name().toLowerCase(Locale.ROOT) + ".name";
    }
    /** Original tooltip key {@code item.jetpack_part.<enum>.desc}. */
    public String descKey() {
        return "item.jetpack_part." + this.name().toLowerCase(Locale.ROOT) + ".desc";
    }
}
