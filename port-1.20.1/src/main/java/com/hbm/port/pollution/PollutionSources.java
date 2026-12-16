package com.hbm.port.pollution;

import com.hbm.port.api.fluid.trait.PollutionType;
import java.util.List;

/**
 * The exact direct-emission values of the ported pollution sources, with the original constant
 * expressions kept visible. Fluid-based sources (diesel, gas flare) are expressed as the original
 * per-mB multiplier over the {@code FT_Polluting} maps and are not rows of this table.
 */
public final class PollutionSources {
    /** {@code TileEntityFireboxBase}: {@code SOOT_PER_SECOND * 3} per 20 ticks. */
    public static final float FIREBOX_SOOT = PollutionHandler.SOOT_PER_SECOND * 3F;
    /** {@code TileEntityMachineWoodBurner}: {@code SOOT_PER_SECOND} per 20 ticks. */
    public static final float WOOD_BURNER_SOOT = PollutionHandler.SOOT_PER_SECOND;
    /** {@code TileEntityFurnaceIron}: {@code SOOT_PER_SECOND} per 20 ticks. */
    public static final float IRON_FURNACE_SOOT = PollutionHandler.SOOT_PER_SECOND;
    /** {@code TileEntityFurnaceSteel}: {@code SOOT_PER_SECOND * 2} per active slot per 20 ticks. */
    public static final float STEEL_FURNACE_SOOT = PollutionHandler.SOOT_PER_SECOND * 2F;
    /** {@code TileEntityMachineElectricFurnace}: {@code SOOT_PER_SECOND} per 20 ticks. */
    public static final float ELECTRIC_FURNACE_SOOT = PollutionHandler.SOOT_PER_SECOND;
    /** {@code TileEntityMachineRefinery.refine}: {@code SOOT_PER_SECOND * 5} per 20 ticks. */
    public static final float REFINERY_SOOT = PollutionHandler.SOOT_PER_SECOND * 5F;
    /** {@code TileEntityMachineRefinery} on-fire branch: {@code SOOT_PER_SECOND * 70} every 20 ticks while any tank burns. Not a {@link #SOURCES} row. */
    public static final float REFINERY_ON_FIRE_SOOT = PollutionHandler.SOOT_PER_SECOND * 70F;
    /** {@code TileEntityMachineRotaryFurnace}: {@code SOOT_PER_SECOND / 10} per progressing tick with burn time left, buffered in the 50 mB smoke tank. Not a {@link #SOURCES} row. */
    public static final float ROTARY_FURNACE_SOOT = PollutionHandler.SOOT_PER_SECOND / 10F;
    /** {@code TileEntityMachinePyroOven.updateEntity}: {@code SOOT_PER_SECOND} per progressing tick, buffered in the 50 mB smoke tank. Not a {@link #SOURCES} row: that table is pinned at its seven entries. */
    public static final float PYRO_OVEN_SOOT = PollutionHandler.SOOT_PER_SECOND;
    /** {@code TileEntityMachineCoker.updateEntity}: {@code SOOT_PER_SECOND * 5} every 5 ticks while running. Not a {@link #SOURCES} row. */
    public static final float COKER_SOOT = PollutionHandler.SOOT_PER_SECOND * 5F;
    /** {@code TileEntityCrucible}: {@code SOOT_PER_SECOND / 20} per tick and non-empty pour stack. */
    public static final float CRUCIBLE_SOOT = PollutionHandler.SOOT_PER_SECOND / 20F;
    /** {@code TileEntityFurnaceCombination}: {@code SOOT_PER_SECOND * 3} every 20 active ticks. */
    public static final float COMBINATION_OVEN_SOOT = PollutionHandler.SOOT_PER_SECOND * 3F;
    /** {@code TileEntityChimneyBrick.getPollutionMod()}: the original 0.25 multiplier. */
    public static final double CHIMNEY_BRICK_POLLUTION_MOD = 0.25D;
    /** {@code TileEntityChimneyIndustrial.getPollutionMod()}: the original 0.1 multiplier. */
    public static final double CHIMNEY_INDUSTRIAL_POLLUTION_MOD = 0.1D;

    /** {@code TileEntityMachineDiesel}: the original 5F passed to {@code pollute(type, BURN, 5F)}. */
    public static final float DIESEL_BURN_AMOUNT = 5F;
    /** {@code TileEntityMachineDiesel}: the original {@code getTotalWorldTime() % 5 == 0} gate. */
    public static final int DIESEL_INTERVAL = 5;
    /** {@code TileEntityMachineGasFlare}: {@code eject * 5} passed to {@code FluidTrait.onRelease}. */
    public static final int FLARE_RELEASE_MULTIPLIER = 5;

    /** One fixed machine emission, in original units. */
    public record Source(String id, PollutionType type, float amount, int intervalTicks, String origin) { }

    public static final List<Source> SOURCES = List.of(
            new Source("heater_firebox", PollutionType.SOOT, FIREBOX_SOOT, 20, "TileEntityFireboxBase"),
            new Source("machine_wood_burner", PollutionType.SOOT, WOOD_BURNER_SOOT, 20, "TileEntityMachineWoodBurner"),
            new Source("machine_furnace_iron", PollutionType.SOOT, IRON_FURNACE_SOOT, 20, "TileEntityFurnaceIron"),
            new Source("machine_furnace_steel", PollutionType.SOOT, STEEL_FURNACE_SOOT, 20, "TileEntityFurnaceSteel (per slot)"),
            new Source("machine_electric_furnace", PollutionType.SOOT, ELECTRIC_FURNACE_SOOT, 20, "TileEntityMachineElectricFurnace"),
            new Source("machine_refinery", PollutionType.SOOT, REFINERY_SOOT, 20, "TileEntityMachineRefinery"),
            new Source("machine_crucible", PollutionType.SOOT, CRUCIBLE_SOOT, 1, "TileEntityCrucible (per pour stack)"));

    private PollutionSources() { }
}
