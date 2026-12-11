package com.hbm.port.api.fluid.trait;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FT_Coolable.CoolingType;
import com.hbm.port.api.fluid.trait.FT_Heatable.HeatingStep;
import com.hbm.port.api.fluid.trait.FT_Heatable.HeatingType;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Gaseous;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Liquid;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_NoContainer;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Unsiphonable;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Viscous;
import com.hbm.port.machine.boiler.BoilerRegistration;
import com.hbm.port.machine.boiler.HeatBoilerBlock;
import com.hbm.port.machine.boiler.HeatBoilerEntity;
import com.hbm.port.machine.turbine.IndustrialTurbineEntity;
import com.hbm.port.machine.turbine.TurbineRegistration;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the fluid trait framework: the exact original trait table of the thirteen
 * ported fluids (including the pollution rates and the heating steps that are still unported),
 * the null/false result for a fluid without a trait, and the boiler/turbine conversions that now
 * read those traits instead of hardcoded constants.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class FluidTraitGameTests {
    private static final BlockPos BOILER_CORE = new BlockPos(2, 1, 2);
    private static final Direction BOILER_FACING = Direction.SOUTH;

    @GameTest(template = "empty")
    public static void traitTableMatchesTheOriginalFluids(GameTestHelper helper) {
        expectTraitSet(helper, HbmFluids.AIRBLAST, FT_Gaseous.class);

        expectTraitSet(helper, HbmFluids.FLUE, FT_Flammable.class, FT_Gaseous.class, FT_Polluting.class);
        expectLong(helper, "FLUE flammable energy", HbmFluids.FLUE.getTrait(FT_Flammable.class).getHeatEnergy(), 25_000L);
        FT_Polluting flue = HbmFluids.FLUE.getTrait(FT_Polluting.class);
        expectFloat(helper, "FLUE burn SOOT", flue.burnMap.get(PollutionType.SOOT), 0.0002F);
        expectFloat(helper, "FLUE release SOOT", flue.releaseMap.get(PollutionType.SOOT), 0.0002F * 5F);
        expectMapSizes(helper, "FLUE", flue, 1, 1);

        expectTraitSet(helper, HbmFluids.WATER, FT_Liquid.class, FT_Unsiphonable.class, FT_Heatable.class);
        FT_Heatable water = HbmFluids.WATER.getTrait(FT_Heatable.class);
        expectInt(helper, "WATER heating step count", water.getSteps().size(), 1);
        HeatingStep waterStep = water.getFirstStep();
        if (waterStep == null) { helper.fail("WATER has no first heating step"); return; }
        expectInt(helper, "WATER step heatReq", waterStep.heatReq, 200);
        expectInt(helper, "WATER step amountReq", waterStep.amountReq, 1);
        expectInt(helper, "WATER step amountProduced", waterStep.amountProduced, 100);
        if (waterStep.typeProduced != HbmFluids.STEAM) { helper.fail("WATER does not produce STEAM"); return; }
        expectDouble(helper, "WATER BOILER efficiency", water.getEfficiency(HeatingType.BOILER), 1.0D);
        expectDouble(helper, "WATER HEATEXCHANGER efficiency", water.getEfficiency(HeatingType.HEATEXCHANGER), 0.25D);
        expectDouble(helper, "WATER PWR efficiency", water.getEfficiency(HeatingType.PWR), 0.0D);
        expectDouble(helper, "WATER ICF efficiency", water.getEfficiency(HeatingType.ICF), 0.0D);
        expectDouble(helper, "WATER PA efficiency", water.getEfficiency(HeatingType.PA), 0.0D);

        expectTraitSet(helper, HbmFluids.STEAM, FT_Gaseous.class, FT_Unsiphonable.class, FT_Coolable.class);
        FT_Coolable steam = HbmFluids.STEAM.getTrait(FT_Coolable.class);
        if (steam.coolsTo != HbmFluids.SPENTSTEAM) { helper.fail("STEAM does not cool into SPENTSTEAM"); return; }
        expectInt(helper, "STEAM amountReq", steam.amountReq, 100);
        expectInt(helper, "STEAM amountProduced", steam.amountProduced, 1);
        expectInt(helper, "STEAM heatEnergy", steam.heatEnergy, 200);
        expectDouble(helper, "STEAM TURBINE efficiency", steam.getEfficiency(CoolingType.TURBINE), 1.0D);
        expectDouble(helper, "STEAM HEATEXCHANGER efficiency", steam.getEfficiency(CoolingType.HEATEXCHANGER), 0.5D);

        expectTraitSet(helper, HbmFluids.SPENTSTEAM, FT_NoContainer.class, FT_Gaseous.class);

        expectTraitSet(helper, HbmFluids.OIL, FT_Flammable.class, FT_Liquid.class, FT_Viscous.class,
                FT_Polluting.class, FT_Heatable.class);
        expectLong(helper, "OIL flammable energy", HbmFluids.OIL.getTrait(FT_Flammable.class).getHeatEnergy(), 10_000L);
        FT_Polluting oil = HbmFluids.OIL.getTrait(FT_Polluting.class);
        expectFloat(helper, "OIL burn SOOT", oil.burnMap.get(PollutionType.SOOT), 0.004F);
        expectFloat(helper, "OIL release POISON", oil.releaseMap.get(PollutionType.POISON), 0.00005F);
        expectMapSizes(helper, "OIL", oil, 1, 1);
        FT_Heatable oilHeat = HbmFluids.OIL.getTrait(FT_Heatable.class);
        expectInt(helper, "OIL heating step count", oilHeat.getSteps().size(), 1);
        HeatingStep oilStep = oilHeat.getFirstStep();
        if (oilStep == null) { helper.fail("OIL has no first heating step"); return; }
        expectInt(helper, "OIL step heatReq", oilStep.heatReq, 10);
        expectInt(helper, "OIL step amountReq", oilStep.amountReq, 1);
        expectInt(helper, "OIL step amountProduced", oilStep.amountProduced, 1);
        if (oilStep.typeProduced != HbmFluids.HOTOIL) { helper.fail("OIL does not produce HOTOIL"); return; }
        expectDouble(helper, "OIL BOILER efficiency", oilHeat.getEfficiency(HeatingType.BOILER), 1.0D);
        expectDouble(helper, "OIL HEATEXCHANGER efficiency", oilHeat.getEfficiency(HeatingType.HEATEXCHANGER), 1.0D);

        expectTraitSet(helper, HbmFluids.GAS, FT_Flammable.class, FT_Gaseous.class, FT_Polluting.class);
        expectLong(helper, "GAS flammable energy", HbmFluids.GAS.getTrait(FT_Flammable.class).getHeatEnergy(), 10_000L);
        FT_Polluting gas = HbmFluids.GAS.getTrait(FT_Polluting.class);
        expectFloat(helper, "GAS burn SOOT", gas.burnMap.get(PollutionType.SOOT), 0.0002F);
        expectFloat(helper, "GAS release POISON", gas.releaseMap.get(PollutionType.POISON), 0.00005F);
        expectMapSizes(helper, "GAS", gas, 1, 1);

        expectTraitSet(helper, HbmFluids.NONE);
        if (HbmFluids.NONE.hasTrait(FT_Flammable.class) || HbmFluids.NONE.getTrait(FT_Flammable.class) != null) {
            helper.fail("NONE reports a flammable trait"); return;
        }
        if (HbmFluids.WATER.hasTrait(FT_Coolable.class) || HbmFluids.WATER.getTrait(FT_Coolable.class) != null) {
            helper.fail("WATER reports a coolable trait"); return;
        }
        if (HbmFluids.STEAM.hasTrait(FT_Heatable.class) || HbmFluids.STEAM.getTrait(FT_Heatable.class) != null) {
            helper.fail("STEAM reports a heatable trait"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void boilerStillConverts200TuPerMb(GameTestHelper helper) {
        if (!HeatBoilerEntity.isBoilable(HbmFluids.WATER)) { helper.fail("WATER is no longer boilable"); return; }
        if (!HeatBoilerEntity.isBoilable(HbmFluids.OIL)) { helper.fail("OIL is no longer boilable into HOTOIL"); return; }

        HeatBoilerEntity boiler = buildBoiler(helper);
        if (boiler == null) { helper.fail("Boiler core was not created"); return; }
        boiler.waterTank().setTankType(HbmFluids.WATER);
        boiler.waterTank().setFill(1);
        boiler.steamTank().setFill(0);
        // tick() decays the buffer by max(heat/1000, 1) before converting, so 201 TU become 200.
        boiler.heat = 201;
        boiler.tick();

        if (boiler.waterTank().getFill() != 0 || boiler.steamTank().getFill() != 100
                || boiler.heat != 0 || !boiler.isOn) {
            helper.fail("200 TU did not convert 1 mB water into 100 mB steam: water="
                    + boiler.waterTank().getFill() + " steam=" + boiler.steamTank().getFill()
                    + " heat=" + boiler.heat); return;
        }
        if (boiler.steamTank().getTankType() != HbmFluids.STEAM || boiler.steamTank().getMaxFill() != 1_600_000) {
            helper.fail("The steam tank is not derived from WATER's first heating step"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void turbineStillConsumes100To1For200He(GameTestHelper helper) {
        if (!IndustrialTurbineEntity.isTurbineInput(HbmFluids.STEAM)) { helper.fail("STEAM is no longer a turbine input"); return; }
        if (IndustrialTurbineEntity.isTurbineInput(HbmFluids.WATER)) { helper.fail("WATER is treated as a turbine input"); return; }

        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        IndustrialTurbineEntity turbine = new IndustrialTurbineEntity(pos,
                TurbineRegistration.MACHINE_INDUSTRIAL_TURBINE.get().defaultBlockState());
        turbine.setLevel(helper.getLevel());
        turbine.tanks[0].setTankType(HbmFluids.STEAM);
        turbine.tanks[0].setFill(500);
        turbine.tanks[1].setTankType(HbmFluids.SPENTSTEAM);
        turbine.tanks[1].setFill(0);
        turbine.tick();

        if (turbine.tanks[0].getFill() != 400 || turbine.tanks[1].getFill() != 1) {
            helper.fail("100 mB steam did not become 1 mB spent steam: steam=" + turbine.tanks[0].getFill()
                    + " spent=" + turbine.tanks[1].getFill()); return;
        }
        if (turbine.info[0] != 100 || turbine.info[1] != 1 || turbine.info[2] != 200
                || turbine.powerBuffer != 200) {
            helper.fail("The turbine no longer reports 100 mB in, 1 mB out and 200 HE"); return;
        }
        if (turbine.maxPower != 300_000) {
            helper.fail("The turbine ceiling no longer uses the coolable heat energy: " + turbine.maxPower); return;
        }
        helper.succeed();
    }

    private static HeatBoilerEntity buildBoiler(GameTestHelper helper) {
        BlockPos anchor = BOILER_CORE.relative(BOILER_FACING);
        BlockState state = BoilerRegistration.MACHINE_BOILER.get().defaultBlockState()
                .setValue(HeatBoilerBlock.FACING, BOILER_FACING);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((HeatBoilerBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(BOILER_CORE)) instanceof HeatBoilerEntity boiler
                ? boiler : null;
    }

    @SafeVarargs
    private static void expectTraitSet(GameTestHelper helper, HbmFluid fluid, Class<? extends FluidTrait>... classes) {
        List<Class<? extends FluidTrait>> expected = Arrays.asList(classes);
        if (fluid.getTraits().size() != expected.size()) {
            helper.fail(fluid.getName() + " has [" + describe(fluid) + "], expected " + expected); return;
        }
        for (Class<? extends FluidTrait> clazz : classes) {
            if (!fluid.hasTrait(clazz)) {
                helper.fail(fluid.getName() + " is missing " + clazz.getSimpleName() + ", has [" + describe(fluid) + "]"); return;
            }
        }
    }

    private static String describe(HbmFluid fluid) {
        StringBuilder builder = new StringBuilder();
        for (FluidTrait trait : fluid.getTraits()) {
            if (builder.length() > 0) builder.append(", ");
            builder.append(trait.getClass().getSimpleName());
        }
        return builder.toString();
    }

    private static void expectInt(GameTestHelper helper, String what, int actual, int expected) {
        if (actual != expected) helper.fail(what + " is " + actual + ", expected " + expected);
    }

    private static void expectLong(GameTestHelper helper, String what, long actual, long expected) {
        if (actual != expected) helper.fail(what + " is " + actual + ", expected " + expected);
    }

    private static void expectFloat(GameTestHelper helper, String what, Float actual, float expected) {
        if (actual == null || Float.compare(actual, expected) != 0) {
            helper.fail(what + " is " + actual + ", expected " + expected);
        }
    }

    private static void expectDouble(GameTestHelper helper, String what, double actual, double expected) {
        if (Double.compare(actual, expected) != 0) helper.fail(what + " is " + actual + ", expected " + expected);
    }

    private static void expectMapSizes(GameTestHelper helper, String fluid, FT_Polluting trait, int release, int burn) {
        if (trait.releaseMap.size() != release || trait.burnMap.size() != burn) {
            helper.fail(fluid + " pollution maps have " + trait.releaseMap.size() + " release / "
                    + trait.burnMap.size() + " burn entries, expected " + release + " / " + burn);
        }
    }
}
