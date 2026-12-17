package com.hbm.port.item.tools6;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.fluid.HbmFluidTank;
import com.hbm.port.fluid.container.FluidContainerSlots;
import com.hbm.port.machine.storage.BarrelEntity;
import com.hbm.port.machine.storage.BarrelRegistration;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** A pipette in a machine's container slots is filled from or emptied into the tank, staying in the slot. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PipetteSlotGameTests {
    private static List<ItemStack> slots(ItemStack first) {
        List<ItemStack> list = new ArrayList<>();
        list.add(first);
        list.add(ItemStack.EMPTY);
        return list;
    }

    private static Tools6.PipetteItem pipetteItem(String id) {
        return (Tools6.PipetteItem) Tools6.item(id);
    }

    @GameTest(template = "empty")
    public static void tankFillsAndEmptiesAPipetteInPlace(GameTestHelper helper) {
        ItemStack pipette = new ItemStack(pipetteItem("pipette"));
        List<ItemStack> slots = slots(pipette);
        HbmFluidTank tank = new HbmFluidTank(HbmFluids.DIESEL, 16_000);
        tank.setFill(600);
        if (!FluidContainerSlots.fillFrom(tank, slots, 0, 1) || tank.getFill() != 0 || pipetteItem("pipette").getFill(pipette) != 600
                || pipetteItem("pipette").getType(pipette) != HbmFluids.DIESEL || slots.get(0) != pipette) {
            helper.fail("The pipette takes the 600 mB and stays in its slot"); return;
        }
        tank.setFill(800);
        FluidContainerSlots.fillFrom(tank, slots, 0, 1);
        if (tank.getFill() != 400 || pipetteItem("pipette").getFill(pipette) != 1_000) {
            helper.fail("Capacity caps the fill: tank " + tank.getFill()); return;
        }
        HbmFluidTank other = new HbmFluidTank(HbmFluids.DIESEL, 16_000);
        if (!FluidContainerSlots.drainInto(other, slots, 0, 1) || other.getFill() != 1_000
                || pipetteItem("pipette").getFill(pipette) != 0 || pipetteItem("pipette").getType(pipette) != HbmFluids.NONE) {
            helper.fail("A full pipette empties into the tank and forgets its fluid"); return;
        }
        // A different fluid is refused while the pipette holds something.
        pipetteItem("pipette").tryFill(HbmFluids.DIESEL, 100, pipette);
        HbmFluidTank water = new HbmFluidTank(HbmFluids.WATER, 16_000);
        water.setFill(500);
        if (FluidContainerSlots.fillFrom(water, slots, 0, 1) || water.getFill() != 500) { helper.fail("A pipette with diesel takes no water"); return; }
        // A pressurised tank does not fill the item.
        HbmFluidTank pressurised = new HbmFluidTank(HbmFluids.DIESEL, 16_000).withPressure(1);
        pressurised.setFill(500);
        if (FluidContainerSlots.fillFrom(pressurised, slots, 0, 1) || pressurised.getFill() != 500) { helper.fail("Pressure blocks the fill"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void plainPipetteFizzlesInTheSlot(GameTestHelper helper) {
        List<ItemStack> slots = slots(new ItemStack(pipetteItem("pipette")));
        HbmFluidTank acid = new HbmFluidTank(HbmFluids.NITRIC_ACID, 16_000);
        acid.setFill(300);
        if (!FluidContainerSlots.fillFrom(acid, slots, 0, 1) || !slots.get(0).isEmpty() || acid.getFill() != 0) {
            helper.fail("The plain pipette is destroyed and the acid is gone"); return;
        }
        List<ItemStack> boron = slots(new ItemStack(pipetteItem("pipette_boron")));
        acid.setFill(300);
        if (!FluidContainerSlots.fillFrom(acid, boron, 0, 1) || boron.get(0).isEmpty() || pipetteItem("pipette_boron").getFill(boron.get(0)) != 300) {
            helper.fail("The boron pipette holds acid"); return;
        }
        List<ItemStack> lab = slots(new ItemStack(pipetteItem("pipette_laboratory")));
        HbmFluidTank oil = new HbmFluidTank(HbmFluids.DIESEL, 16_000);
        oil.setFill(500);
        FluidContainerSlots.fillFrom(oil, lab, 0, 1);
        if (pipetteItem("pipette_laboratory").getFill(lab.get(0)) != 50 || oil.getFill() != 450) { helper.fail("The laboratory pipette holds 50 mB"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void barrelServesPipettesInItsSlots(GameTestHelper helper) {
        BarrelEntity barrel = new BarrelEntity(BlockPos.ZERO, BarrelRegistration.BARREL_STEEL.get().defaultBlockState());
        barrel.setTankType(HbmFluids.DIESEL);
        barrel.tank.setFill(700);
        ItemStack pipette = new ItemStack(pipetteItem("pipette"));
        barrel.setItem(4, pipette);
        if (!barrel.canPlaceItemThroughFace(4, pipette, Direction.UP) || barrel.canPlaceItemThroughFace(2, pipette, Direction.UP)) {
            helper.fail("An empty pipette belongs into the fill slot, not the drain slot"); return;
        }
        barrel.tick();
        if (barrel.tank.getFill() != 0 || pipetteItem("pipette").getFill(barrel.getItem(4)) != 700) { helper.fail("The barrel fills the pipette"); return; }
        ItemStack full = barrel.getItem(4);
        if (!FluidContainerSlots.canDrain(full, HbmFluids.DIESEL) || FluidContainerSlots.canDrain(full, HbmFluids.WATER)
                || !FluidContainerSlots.canFill(new ItemStack(pipetteItem("pipette")), HbmFluids.WATER)) {
            helper.fail("canDrain and canFill follow the pipette's contents"); return;
        }
        barrel.setItem(4, ItemStack.EMPTY);
        barrel.setItem(2, full);
        barrel.tick();
        if (barrel.tank.getFill() != 700 || pipetteItem("pipette").getFill(barrel.getItem(2)) != 0) { helper.fail("The barrel drains the pipette"); return; }
        helper.succeed();
    }
}
