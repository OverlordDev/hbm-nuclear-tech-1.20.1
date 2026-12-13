package com.hbm.port.api.fluid.trait;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.pollution.PollutionHandler;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.inventory.fluid.trait.FluidTrait}.
 *
 * <p>In 1.7.10 the base class also carried tooltip hooks ({@code addInfo},
 * {@code addInfoHidden}), JSON (de)serialization for the config-driven trait overrides and a
 * trait-name registry. None of that is needed here: traits are static data attached to
 * {@link com.hbm.port.api.fluid.HbmFluid} by {@link com.hbm.port.api.fluid.HbmFluids} and lookups
 * are class keys. The fluid-release side effect is kept, because the ported gas flare and the
 * pollution slice use it; {@link #onRelease} dispatches to {@link FT_Polluting}.</p>
 */
public abstract class FluidTrait {
    /** {@code FluidTrait.FluidReleaseType}, declaration order unchanged. */
    public enum FluidReleaseType {
        SPILL,
        BURN,
        VOID
    }

    /**
     * {@code FluidTrait.onRelease}: apply the release side effects of a fluid. The original
     * signature carried the tank and the three coordinates; the port passes the level and the
     * block position once and lets the trait do the same work.
     */
    public static void onRelease(Level world, BlockPos pos, HbmFluid type, FluidReleaseType release, int mB) {
        if (world == null || world.isClientSide || type == null || release == FluidReleaseType.VOID) return;
        FT_Polluting polluting = type.getTrait(FT_Polluting.class);
        if (polluting == null) return;
        for (Map.Entry<PollutionType, Float> entry : (release == FluidReleaseType.BURN
                ? polluting.burnMap : polluting.releaseMap).entrySet()) {
            PollutionHandler.incrementPollution(world, pos.getX(), pos.getY(), pos.getZ(), entry.getKey(),
                    entry.getValue() * mB);
        }
    }
}
