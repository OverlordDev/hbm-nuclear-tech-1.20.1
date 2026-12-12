package com.hbm.port.machine.rbmk;

import com.hbm.port.HbmPort;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the stage 1 RBMK core: the dial table, the original passive rod burn
 * (flux, heat, xenon, depletion), moderator/absorber/reflector/control attenuation, manual
 * control movement and surge, horizontal heat transfer and passive cooling, and NBT.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class RbmkGameTests {
    private static final String TEMPLATE = "rbmk_layout";
    private static final double EPS = 1.0E-6D;

    @GameTest(template = TEMPLATE)
    public static void dialDefaultsMatchTheOriginal(GameTestHelper helper) {
        RBMKDials.config.reset();
        Level level = helper.getLevel();
        if (RBMKDials.getPassiveCooling(level) != 2.5D
                || RBMKDials.getPassiveCoolingInner(level) != 0.1D
                || RBMKDials.getColumnHeatFlow(level) != 0.2D
                || RBMKDials.getFuelDiffusionMod(level) != 1.0D
                || RBMKDials.getFuelHeatProvision(level) != 0.2D
                || RBMKDials.getColumnHeight(level) != 3
                || !RBMKDials.getPermaScrap(level)
                || RBMKDials.getBoilerHeatConsumption(level) != 0.1D
                || RBMKDials.getControlSpeed(level) != 1.0D
                || RBMKDials.getReactivityMod(level) != 1.0D
                || RBMKDials.getOutgasserMod(level) != 1.0D
                || RBMKDials.getSurgeMod(level) != 1.0D
                || RBMKDials.getFluxRange(level) != 5
                || RBMKDials.getReaSimRange(level) != 10
                || RBMKDials.getReasimBoilers(level)
                || RBMKDials.getReaSimBoilerSpeed(level) != 0.05D
                || RBMKDials.getMeltdownsDisabled(level)
                || RBMKDials.getOverpressure(level)
                || RBMKDials.getModeratorEfficiency(level) != 1.0D
                || RBMKDials.getAbsorberEfficiency(level) != 1.0D
                || RBMKDials.getAbsorberHeatConversion(level) != 0.05D
                || RBMKDials.getReflectorEfficiency(level) != 1.0D
                || !RBMKDials.getDepletion(level)
                || !RBMKDials.getXenon(level)) {
            helper.fail("The RBMK dial defaults are not the original table"); return;
        }
        if (!Integer.valueOf(4).equals(RBMKDials.RBMKKeys.KEY_COLUMN_HEIGHT.defValue)) {
            helper.fail("dialColumnHeight no longer keeps the original rule default of 4"); return;
        }
        RBMKDials.setModeratorEfficiency(0.5D);
        RBMKDials.setColumnHeight(7);
        if (RBMKDials.getModeratorEfficiency(level) != 0.5D || RBMKDials.getColumnHeight(level) != 7) {
            helper.fail("The RBMK dial setters do not take effect"); return;
        }
        RBMKDials.config.reset();
        if (RBMKDials.getModeratorEfficiency(level) != 1.0D || RBMKDials.getColumnHeight(level) != 3) {
            helper.fail("RBMKDials.Config.reset did not restore the defaults"); return;
        }

        Block[] blocks = {
                RbmkRegistration.RBMK_BLANK.get(), RbmkRegistration.RBMK_MODERATOR.get(),
                RbmkRegistration.RBMK_ABSORBER.get(), RbmkRegistration.RBMK_REFLECTOR.get(),
                RbmkRegistration.RBMK_ROD.get(), RbmkRegistration.RBMK_ROD_MOD.get(),
                RbmkRegistration.RBMK_CONTROL.get(), RbmkRegistration.RBMK_CONTROL_MOD.get()
        };
        for (Block block : blocks) {
            if (block.defaultDestroyTime() != 3F || block.getExplosionResistance() != 30F) {
                helper.fail("RBMK block does not keep hardness 3 / resistance 30: " + block); return;
            }
            if (!block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail("RBMK block is missing the pickaxe tag: " + block); return;
            }
            if (block.asItem() == Items.AIR) {
                helper.fail("RBMK block has no item form: " + block); return;
            }
        }
        if (((RbmkRodBlock) RbmkRegistration.RBMK_ROD.get()).moderated
                || !((RbmkRodBlock) RbmkRegistration.RBMK_ROD_MOD.get()).moderated) {
            helper.fail("The rod moderated flags are swapped"); return;
        }
        if (((RbmkControlBlock) RbmkRegistration.RBMK_CONTROL.get()).moderated
                || !((RbmkControlBlock) RbmkRegistration.RBMK_CONTROL_MOD.get()).moderated) {
            helper.fail("The control moderated flags are swapped"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void fuelRodProducesOriginalFluxHeatAndDepletes(GameTestHelper helper) {
        RBMKDials.config.reset();
        RbmkSimulation simulation = simulation(helper);
        RbmkRodEntity rod = placeRod(helper, new BlockPos(1, 7, 1), RbmkItems.RBMK_FUEL_RA226BE.get());

        simulation.tickOnce();
        ItemStack stack = rod.getRod();
        check(helper, "yield after tick 1", RbmkFuelRodItem.getYield(stack), 99_999_980D);
        check(helper, "xenon after tick 1", RbmkFuelRodItem.getPoison(stack), 0D);
        check(helper, "core heat after tick 1", RbmkFuelRodItem.getCoreHeat(stack), 20.525D);
        check(helper, "hull heat after tick 1", RbmkFuelRodItem.getHullHeat(stack), 18.1575D);
        check(helper, "column heat after tick 1", rod.heat, 20D);
        check(helper, "input flux after tick 1", rod.lastInFlux, 0D);
        check(helper, "output flux after tick 1", rod.lastOutFlux, 20D);
        if (!rod.hasRod) { helper.fail("The rod column did not report a loaded rod"); return; }

        simulation.tickOnce();
        check(helper, "yield after tick 2", RbmkFuelRodItem.getYield(stack), 99_999_960D);
        check(helper, "xenon after tick 2", RbmkFuelRodItem.getPoison(stack), 0D);
        check(helper, "core heat after tick 2", RbmkFuelRodItem.getCoreHeat(stack), 20.458125D);
        check(helper, "hull heat after tick 2", RbmkFuelRodItem.getHullHeat(stack), 20D);
        check(helper, "column heat after tick 2", rod.heat, 20D);
        check(helper, "input flux after tick 2", rod.lastInFlux, 0D);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void moderatorChangesTheNeutronRatio(GameTestHelper helper) {
        RBMKDials.config.reset();
        RBMKDials.setDisableXenon(true);
        RBMKDials.setDisableDepletion(true);
        RbmkSimulation simulation = simulation(helper);

        placeRod(helper, new BlockPos(1, 7, 1), RbmkItems.RBMK_FUEL_MEA.get());
        helper.setBlock(new BlockPos(1, 7, 2), RbmkRegistration.RBMK_BLANK.get());
        RbmkRodEntity blankTarget = placeRod(helper, new BlockPos(1, 7, 3), RbmkItems.RBMK_FUEL_HEU235.get());

        placeRod(helper, new BlockPos(5, 7, 5), RbmkItems.RBMK_FUEL_MEA.get());
        helper.setBlock(new BlockPos(5, 7, 6), RbmkRegistration.RBMK_MODERATOR.get());
        RbmkRodEntity moderatedTarget = placeRod(helper, new BlockPos(5, 7, 7), RbmkItems.RBMK_FUEL_HEU235.get());

        simulation.tickOnce();
        simulation.tickOnce();
        check(helper, "fast source output", blankTarget.lastFluxQuantity, 6.986D);
        check(helper, "unmoderated ratio", blankTarget.lastFluxRatio, 1D);
        check(helper, "unmoderated input", blankTarget.lastInFlux, 3.493D);
        check(helper, "moderated ratio", moderatedTarget.lastFluxRatio, 0D);
        check(helper, "moderated input", moderatedTarget.lastInFlux, 6.986D);
        RBMKDials.config.reset();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void moderatorEfficiencyScalesTheRatio(GameTestHelper helper) {
        RBMKDials.config.reset();
        RBMKDials.setDisableXenon(true);
        RBMKDials.setDisableDepletion(true);
        RBMKDials.setModeratorEfficiency(0.5D);
        RbmkSimulation simulation = simulation(helper);
        placeRod(helper, new BlockPos(1, 7, 1), RbmkItems.RBMK_FUEL_MEA.get());
        helper.setBlock(new BlockPos(1, 7, 2), RbmkRegistration.RBMK_MODERATOR.get());
        RbmkRodEntity target = placeRod(helper, new BlockPos(1, 7, 3), RbmkItems.RBMK_FUEL_HEU235.get());

        simulation.tickOnce();
        simulation.tickOnce();
        check(helper, "half moderator ratio", target.lastFluxRatio, 0.5D);
        check(helper, "half moderated input", target.lastInFlux, 5.2395D);
        RBMKDials.config.reset();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void absorberBlocksAndConvertsHeat(GameTestHelper helper) {
        RBMKDials.config.reset();
        RBMKDials.setDisableDepletion(true);
        RbmkSimulation simulation = simulation(helper);
        placeRod(helper, new BlockPos(1, 7, 1), RbmkItems.RBMK_FUEL_RA226BE.get());
        helper.setBlock(new BlockPos(3, 7, 1), RbmkRegistration.RBMK_ABSORBER.get());
        RbmkAbsorberEntity absorber = (RbmkAbsorberEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(3, 7, 1)));
        RbmkRodEntity target = placeRod(helper, new BlockPos(5, 7, 1), RbmkItems.RBMK_FUEL_HEU235.get());

        simulation.tickOnce();
        absorber.heat = 1000D;
        simulation.tickOnce();
        check(helper, "absorber heat conversion and cooling", absorber.heat, 998.5D);
        check(helper, "absorbed target flux", target.lastFluxQuantity, 0D);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void absorberEfficiencyScalesFlux(GameTestHelper helper) {
        RBMKDials.config.reset();
        RBMKDials.setDisableDepletion(true);
        RBMKDials.setAbsorberEfficiency(0.5D);
        RbmkSimulation simulation = simulation(helper);
        placeRod(helper, new BlockPos(1, 7, 1), RbmkItems.RBMK_FUEL_RA226BE.get());
        helper.setBlock(new BlockPos(3, 7, 1), RbmkRegistration.RBMK_ABSORBER.get());
        RbmkAbsorberEntity absorber = (RbmkAbsorberEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(3, 7, 1)));
        RbmkRodEntity target = placeRod(helper, new BlockPos(5, 7, 1), RbmkItems.RBMK_FUEL_HEU235.get());

        simulation.tickOnce();
        absorber.heat = 1000D;
        simulation.tickOnce();
        check(helper, "half absorbed target flux", target.lastFluxQuantity, 10D);
        check(helper, "half absorbed target input", target.lastInFlux, 10D);
        check(helper, "half absorber heat", absorber.heat, 998.5D);
        RBMKDials.config.reset();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void reflectorReturnsFluxToTheSource(GameTestHelper helper) {
        RBMKDials.config.reset();
        RbmkSimulation simulation = simulation(helper);
        RbmkRodEntity source = placeRod(helper, new BlockPos(1, 7, 1), RbmkItems.RBMK_FUEL_RA226BE.get());
        helper.setBlock(new BlockPos(1, 7, 3), RbmkRegistration.RBMK_REFLECTOR.get());

        simulation.tickOnce();
        simulation.tickOnce();
        check(helper, "reflected flux", source.lastFluxQuantity, 20D);
        check(helper, "reflected ratio", source.lastFluxRatio, 0D);
        check(helper, "reflected input", source.lastInFlux, 20D);

        RBMKDials.setReflectorEfficiency(0.5D);
        simulation.tickOnce();
        check(helper, "half reflector returns nothing", source.lastFluxQuantity, 0D);
        RBMKDials.config.reset();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void controlRodExtractionScalesFlux(GameTestHelper helper) {
        RBMKDials.config.reset();
        RBMKDials.setDisableDepletion(true);
        RbmkSimulation simulation = simulation(helper);
        placeRod(helper, new BlockPos(1, 7, 1), RbmkItems.RBMK_FUEL_RA226BE.get());
        helper.setBlock(new BlockPos(3, 7, 1), RbmkRegistration.RBMK_CONTROL.get());
        RbmkControlManualEntity control = (RbmkControlManualEntity) helper.getLevel().getBlockEntity(
                helper.absolutePos(new BlockPos(3, 7, 1)));
        RbmkRodEntity target = placeRod(helper, new BlockPos(5, 7, 1), RbmkItems.RBMK_FUEL_HEU235.get());
        control.level = 0.5D;
        control.targetLevel = 0.5D;

        simulation.tickOnce();
        simulation.tickOnce();
        check(helper, "half extracted control flux", target.lastFluxQuantity, 10D);
        check(helper, "half extracted control input", target.lastInFlux, 10D);

        control.level = 0D;
        control.targetLevel = 0D;
        simulation.tickOnce();
        check(helper, "fully inserted control flux", target.lastFluxQuantity, 0D);
        check(helper, "fully inserted control mult", control.getMult(), 0D);

        control.level = 0.25D;
        control.targetLevel = 0.25D;
        simulation.tickOnce();
        check(helper, "quarter extracted control flux", target.lastFluxQuantity, 5D);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void manualControlMovesTowardTarget(GameTestHelper helper) {
        RBMKDials.config.reset();
        RbmkSimulation simulation = simulation(helper);
        helper.setBlock(new BlockPos(1, 7, 1), RbmkRegistration.RBMK_CONTROL.get());
        RbmkControlManualEntity control = (RbmkControlManualEntity) helper.getLevel().getBlockEntity(
                helper.absolutePos(new BlockPos(1, 7, 1)));

        control.setTarget(1D);
        simulation.tickOnce();
        check(helper, "one control step", control.level, 0.00277D);
        if (control.startingLevel != 0D) { helper.fail("setTarget did not latch the starting level"); return; }

        RBMKDials.setControlSpeed(2D);
        simulation.tickOnce();
        check(helper, "two-speed control step", control.level, 0.00831D);

        control.setTarget(0.001D);
        simulation.tickOnce();
        check(helper, "control retraction step", control.level, 0.00277D);

        RBMKDials.setControlSpeed(1D);
        control.level = 0.045D;
        control.setTarget(0D);
        double expectedSurge = Math.sin(Math.pow(0.955D, 15D) * Math.PI) * 0.045D;
        check(helper, "manual control surge", control.getMult(), 0.045D + expectedSurge);
        RBMKDials.config.reset();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void heatTransferAndPassiveCooling(GameTestHelper helper) {
        RBMKDials.config.reset();
        RbmkSimulation simulation = simulation(helper);
        helper.setBlock(new BlockPos(1, 7, 1), RbmkRegistration.RBMK_BLANK.get());
        helper.setBlock(new BlockPos(2, 7, 1), RbmkRegistration.RBMK_BLANK.get());
        helper.setBlock(new BlockPos(5, 7, 5), RbmkRegistration.RBMK_BLANK.get());
        RbmkBlankEntity a = (RbmkBlankEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(1, 7, 1)));
        RbmkBlankEntity b = (RbmkBlankEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(2, 7, 1)));
        RbmkBlankEntity c = (RbmkBlankEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(5, 7, 5)));

        a.heat = 1000D;
        b.heat = 0D;
        a.moveHeat();
        check(helper, "heat source after one move", a.heat, 898.1D);
        check(helper, "heat sink after one move", b.heat, 100D);

        a.heat = 1000D;
        b.heat = 0D;
        RBMKDials.setColumnHeatFlow(0.5D);
        a.moveHeat();
        check(helper, "half flow source", a.heat, 748.1D);
        check(helper, "half flow sink", b.heat, 250D);

        RBMKDials.setColumnHeatFlow(0.2D);
        c.heat = 100D;
        c.moveHeat();
        check(helper, "isolated passive cooling", c.heat, 97.5D);

        a.heat = 1000D;
        b.heat = 0D;
        c.heat = 100D;
        simulation.tickOnce();
        check(helper, "ticked source heat", a.heat, 818.29D);
        check(helper, "ticked sink heat", b.heat, 177.91D);
        check(helper, "ticked isolated heat", c.heat, 97.5D);
        RBMKDials.config.reset();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void nbtRoundTripKeepsColumnState(GameTestHelper helper) {
        RBMKDials.config.reset();
        helper.setBlock(new BlockPos(1, 7, 1), RbmkRegistration.RBMK_ROD.get());
        helper.setBlock(new BlockPos(2, 7, 1), RbmkRegistration.RBMK_CONTROL.get());
        RbmkRodEntity rod = (RbmkRodEntity) helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(1, 7, 1)));
        RbmkControlManualEntity control = (RbmkControlManualEntity) helper.getLevel().getBlockEntity(
                helper.absolutePos(new BlockPos(2, 7, 1)));

        rod.heat = 123.45D;
        rod.reasimWater = 10;
        rod.reasimSteam = 20;
        rod.fluxQuantity = 7.5D;
        rod.fluxFastRatio = 0.25D;
        rod.lastFluxQuantity = 7.5D;
        rod.lastFluxRatio = 0.25D;
        rod.hasRod = true;
        rod.rodColor = 0x123456;
        ItemStack fuel = new ItemStack(RbmkItems.RBMK_FUEL_HEU235.get());
        RbmkFuelRodItem.setYield(fuel, 12_345_678.5D);
        RbmkFuelRodItem.setPoison(fuel, 12.5D);
        RbmkFuelRodItem.setCoreHeat(fuel, 456.75D);
        RbmkFuelRodItem.setHullHeat(fuel, 250.25D);
        rod.setRod(fuel);

        control.heat = 321.5D;
        control.level = 0.42D;
        control.targetLevel = 0.88D;
        control.startingLevel = 0.11D;

        CompoundTag rodTag = rod.saveWithoutMetadata();
        RbmkRodEntity loadedRod = new RbmkRodEntity(rod.getBlockPos().offset(0, 4, 0), rod.getBlockState());
        loadedRod.load(rodTag);
        check(helper, "NBT rod heat", loadedRod.heat, 123.45D);
        if (loadedRod.reasimWater != 10 || loadedRod.reasimSteam != 20 || !loadedRod.hasRod) {
            helper.fail("NBT did not restore the rod column fields"); return;
        }
        check(helper, "NBT rod buffered flux", loadedRod.fluxQuantity, 7.5D);
        check(helper, "NBT rod buffered ratio", loadedRod.fluxFastRatio, 0.25D);
        check(helper, "NBT rod last flux is not persisted", loadedRod.lastFluxQuantity, 0D);
        ItemStack loadedFuel = loadedRod.getRod();
        if (loadedFuel.getItem() != RbmkItems.RBMK_FUEL_HEU235.get()
                || RbmkFuelRodItem.getYield(loadedFuel) != 12_345_678.5D
                || RbmkFuelRodItem.getPoison(loadedFuel) != 12.5D
                || RbmkFuelRodItem.getCoreHeat(loadedFuel) != 456.75D
                || RbmkFuelRodItem.getHullHeat(loadedFuel) != 250.25D) {
            helper.fail("NBT did not restore the fuel rod item data"); return;
        }

        CompoundTag controlTag = control.saveWithoutMetadata();
        RbmkControlManualEntity loadedControl = new RbmkControlManualEntity(
                control.getBlockPos().offset(0, 4, 0), control.getBlockState());
        loadedControl.load(controlTag);
        check(helper, "NBT control heat", loadedControl.heat, 321.5D);
        check(helper, "NBT control level", loadedControl.level, 0.42D);
        check(helper, "NBT control target", loadedControl.targetLevel, 0.88D);
        check(helper, "NBT control starting level", loadedControl.startingLevel, 0.11D);
        check(helper, "NBT control mult", loadedControl.getMult(), 0.42D);
        helper.succeed();
    }

    /// HELPERS ///

    private static RbmkSimulation simulation(GameTestHelper helper) {
        return RbmkSimulation.get(helper.getLevel());
    }

    private static RbmkRodEntity placeRod(GameTestHelper helper, BlockPos pos, RbmkFuelRodItem fuel) {
        helper.setBlock(pos, RbmkRegistration.RBMK_ROD.get());
        RbmkRodEntity rod = (RbmkRodEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        if (rod == null) return null;
        rod.setRod(new ItemStack(fuel));
        return rod;
    }

    private static void check(GameTestHelper helper, String what, double actual, double expected) {
        if (Math.abs(actual - expected) > EPS) {
            helper.fail(what + " is " + actual + ", expected " + expected);
        }
    }
}
