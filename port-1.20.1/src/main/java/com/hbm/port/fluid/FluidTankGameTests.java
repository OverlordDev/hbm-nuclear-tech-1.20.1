package com.hbm.port.fluid;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Contract tests for {@link HbmFluidTank}: clamping, pressure reset and both NBT key schemes. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class FluidTankGameTests {

    @GameTest(template = "empty")
    public static void fillIsClampedAndPressureChangeResets(GameTestHelper helper) {
        HbmFluidTank tank = new HbmFluidTank(HbmFluids.FLUE, 1_000);

        tank.setFill(1_500);
        if (tank.getFill() != 1_000) {
            helper.fail("setFill(1500) stored " + tank.getFill());
            return;
        }
        tank.setFill(-5);
        if (tank.getFill() != 0) {
            helper.fail("setFill(-5) stored " + tank.getFill());
            return;
        }

        tank.withPressure(0);
        tank.setFill(500);
        tank.withPressure(2);
        if (tank.getFill() != 0 || tank.getPressure() != 2) {
            helper.fail("Changing the pressure did not reset the tank: fill=" + tank.getFill() + " pressure=" + tank.getPressure());
            return;
        }

        tank.setFill(300);
        tank.setTankType(HbmFluids.AIRBLAST);
        if (tank.getTankType() != HbmFluids.AIRBLAST || tank.getFill() != 0) {
            helper.fail("Changing the type did not empty the tank");
            return;
        }

        tank.resetTank();
        if (tank.getTankType() != HbmFluids.NONE || tank.getFill() != 0 || tank.getPressure() != 0) {
            helper.fail("resetTank left " + tank.getTankType() + "/" + tank.getFill() + "/" + tank.getPressure());
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nbtRoundTripKeepsOriginalKeys(GameTestHelper helper) {
        HbmFluidTank tank = new HbmFluidTank(HbmFluids.FLUE, 4_000);
        tank.withPressure(3).setFill(1_234);

        CompoundTag tag = new CompoundTag();
        tank.writeToNBT(tag, "tank");
        if (tag.getInt("tank") != 1_234 || tag.getInt("tank_max") != 4_000
                || tag.getInt("tank_type") != HbmFluids.FLUE.getId() || tag.getShort("tank_p") != 3) {
            helper.fail("Prefix NBT keys are not the original tank/tank_max/tank_type/tank_p");
            return;
        }

        HbmFluidTank loaded = new HbmFluidTank(HbmFluids.NONE, 1);
        loaded.readFromNBT(tag, "tank");
        if (loaded.getTankType() != HbmFluids.FLUE || loaded.getFill() != 1_234
                || loaded.getMaxFill() != 4_000 || loaded.getPressure() != 3) {
            helper.fail("Prefix NBT round trip lost data");
            return;
        }

        CompoundTag fixed = new CompoundTag();
        tank.writeToNBT(fixed);
        if (fixed.getInt("Fill") != 1_234 || fixed.getInt("Max") != 4_000
                || fixed.getInt("Type") != HbmFluids.FLUE.getId() || fixed.getShort("P") != 3) {
            helper.fail("Fixed NBT keys are not Fill/Max/Type/P");
            return;
        }
        HbmFluidTank loadedFixed = new HbmFluidTank(HbmFluids.NONE, 1);
        loadedFixed.readFromNBT(fixed);
        if (loadedFixed.getTankType() != HbmFluids.FLUE || loadedFixed.getFill() != 1_234 || loadedFixed.getPressure() != 3) {
            helper.fail("Fixed NBT round trip lost data");
            return;
        }

        CompoundTag oversized = new CompoundTag();
        oversized.putInt("Fill", 99_999);
        oversized.putInt("Max", 100);
        oversized.putInt("Type", HbmFluids.FLUE.getId());
        loaded.readFromNBT(oversized);
        if (loaded.getFill() != 100) {
            helper.fail("Read did not clamp the fill to the stored maximum: " + loaded.getFill());
            return;
        }
        helper.succeed();
    }
}
