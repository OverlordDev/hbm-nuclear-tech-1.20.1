package com.hbm.port.fluid.container;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.storage.BarrelEntity;
import com.hbm.port.machine.storage.BarrelRegistration;
import com.hbm.port.machine.storage.MachineFluidTankEntity;
import com.hbm.port.machine.storage.TankRegistration;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the fluid container registry, the NBT subtypes and the barrel / machine tank
 * slot handlers. The block entities are ticked directly through their {@code serverTick} methods,
 * like the other storage tests.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class FluidContainerGameTests {
    private static final BlockPos BARREL = new BlockPos(1, 1, 1);

    @GameTest(template = "empty")
    public static void registryExposesEveryRegisteredFluid(GameTestHelper helper) {
        ItemStack airblastTank = FluidContainerItem.create(ContainerRegistration.FLUID_TANK_FULL, HbmFluids.AIRBLAST);
        ItemStack flueTank = FluidContainerItem.create(ContainerRegistration.FLUID_TANK_FULL, HbmFluids.FLUE);
        ItemStack flueLead = FluidContainerItem.create(ContainerRegistration.FLUID_TANK_LEAD_FULL, HbmFluids.FLUE);
        ItemStack flueBarrel = FluidContainerItem.create(ContainerRegistration.FLUID_BARREL_FULL, HbmFluids.FLUE);
        ItemStack emptyTank = new ItemStack(ContainerRegistration.FLUID_TANK_EMPTY);

        if (FluidContainerRegistry.getFluid(airblastTank) != HbmFluids.AIRBLAST
                || FluidContainerRegistry.getFluid(flueTank) != HbmFluids.FLUE
                || FluidContainerRegistry.getFluid(flueBarrel) != HbmFluids.FLUE) {
            helper.fail("The registry does not resolve the stored fluid of a filled container"); return;
        }
        if (FluidContainerRegistry.getAmount(airblastTank) != 1_000 || FluidContainerRegistry.getAmount(flueTank) != 1_000
                || FluidContainerRegistry.getAmount(flueLead) != 1_000 || FluidContainerRegistry.getAmount(flueBarrel) != 16_000) {
            helper.fail("The registry does not resolve the original container amounts"); return;
        }
        if (FluidContainerRegistry.getContainer(flueTank) == null || FluidContainerRegistry.getContainer(emptyTank) == null
                || FluidContainerRegistry.getFullContainer(emptyTank, HbmFluids.FLUE) == null
                || FluidContainerRegistry.getEmptyContainer(flueTank) == null) {
            helper.fail("Container lookup by stack or by fluid failed"); return;
        }
        if (FluidContainerRegistry.getFluid(emptyTank) != HbmFluids.NONE || FluidContainerRegistry.getAmount(emptyTank) != 0
                || !FluidContainerRegistry.getContainers(HbmFluids.NONE).isEmpty()) {
            helper.fail("An empty container or NONE reports stored fluid"); return;
        }

        List<FluidContainer> airblast = FluidContainerRegistry.getContainers(HbmFluids.AIRBLAST);
        List<FluidContainer> flue = FluidContainerRegistry.getContainers(HbmFluids.FLUE);
        if (airblast.size() != 3 || flue.size() != 4) {
            helper.fail("Expected tank, lead tank and barrel per fluid plus the FLUE gas tank, got "
                    + airblast.size() + "/" + flue.size()); return;
        }
        ItemStack gasTank = FluidContainerItem.create(ContainerRegistration.GAS_FULL_ITEM, HbmFluids.FLUE);
        if (FluidContainerRegistry.getFluid(gasTank) != HbmFluids.FLUE
                || FluidContainerRegistry.getAmount(gasTank) != 1_000) {
            helper.fail("The FLUE gas tank is not registered with 1000 mB"); return;
        }
        if (FluidContainerRegistry.getContainer(flueTank) != FluidContainerRegistry.getContainer(HbmFluids.FLUE, emptyTank)) {
            helper.fail("getContainer(stack) and getContainer(fluid, empty) disagree"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fillAndDrainRoundTripKeepsTypeAndAmount(GameTestHelper helper) {
        ItemStack emptyTank = new ItemStack(ContainerRegistration.FLUID_TANK_EMPTY);
        ItemStack fullTank = FluidContainerRegistry.fillContainer(emptyTank, HbmFluids.FLUE, 1_000);

        if (fullTank.isEmpty() || !fullTank.is(ContainerRegistration.FLUID_TANK_FULL)
                || FluidContainerRegistry.getFluid(fullTank) != HbmFluids.FLUE
                || FluidContainerRegistry.getAmount(fullTank) != 1_000) {
            helper.fail("fillContainer did not produce a FLUE universal tank"); return;
        }
        if (!FluidContainerRegistry.fillContainer(emptyTank, HbmFluids.FLUE, 999).isEmpty()) {
            helper.fail("fillContainer accepted one mB less than the container amount"); return;
        }
        ItemStack drained = FluidContainerRegistry.drainContainer(fullTank);
        if (!drained.is(ContainerRegistration.FLUID_TANK_EMPTY) || drained.getCount() != 1) {
            helper.fail("drainContainer did not return the empty tank"); return;
        }
        if (FluidContainerRegistry.getFluid(fullTank) != HbmFluids.FLUE || fullTank.getCount() != 1) {
            helper.fail("drainContainer mutated the full stack"); return;
        }

        ItemStack fullBarrel = FluidContainerRegistry.fillContainer(
                new ItemStack(ContainerRegistration.FLUID_BARREL_EMPTY), HbmFluids.AIRBLAST, 16_000);
        if (fullBarrel.isEmpty() || FluidContainerRegistry.getAmount(fullBarrel) != 16_000
                || FluidContainerRegistry.getFluid(fullBarrel) != HbmFluids.AIRBLAST) {
            helper.fail("The 16,000 mB barrel round-trip is wrong"); return;
        }
        if (!FluidContainerRegistry.fillContainer(
                new ItemStack(ContainerRegistration.FLUID_BARREL_EMPTY), HbmFluids.AIRBLAST, 15_999).isEmpty()) {
            helper.fail("The barrel accepted less than 16,000 mB"); return;
        }
        ItemStack fullLead = FluidContainerRegistry.fillContainer(
                new ItemStack(ContainerRegistration.FLUID_TANK_LEAD_EMPTY), HbmFluids.FLUE, 1_000);
        if (fullLead.isEmpty() || !fullLead.is(ContainerRegistration.FLUID_TANK_LEAD_FULL)) {
            helper.fail("The 1,000 mB lead tank round-trip is wrong"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void subtypeNbtSurvivesItemStackSave(GameTestHelper helper) {
        ItemStack stack = FluidContainerItem.create(ContainerRegistration.FLUID_BARREL_FULL, HbmFluids.AIRBLAST);
        CompoundTag saved = stack.save(new CompoundTag());
        ItemStack loaded = ItemStack.of(saved);

        if (!loaded.is(ContainerRegistration.FLUID_BARREL_FULL)
                || FluidContainerItem.getFluid(loaded) != HbmFluids.AIRBLAST
                || FluidContainerRegistry.getAmount(loaded) != 16_000) {
            helper.fail("The container subtype did not survive ItemStack save and load"); return;
        }
        if (loaded.getTag() == null || loaded.getTag().getInt(FluidContainerItem.NBT_FLUID) != HbmFluids.AIRBLAST.getId()) {
            helper.fail("The Fluid NBT key is not the internal fluid id"); return;
        }
        ItemStack empty = new ItemStack(ContainerRegistration.FLUID_TANK_EMPTY);
        if (FluidContainerItem.getFluid(empty) != HbmFluids.NONE || empty.hasTag()) {
            helper.fail("A fresh empty tank carries a fluid tag"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void barrelSlotsDrainAndFillWithCapacityAndTypeRules(GameTestHelper helper) {
        BarrelEntity barrel = new BarrelEntity(BlockPos.ZERO, BarrelRegistration.BARREL_STEEL.get().defaultBlockState());
        barrel.setTankType(HbmFluids.FLUE);
        BlockState state = BarrelRegistration.BARREL_STEEL.get().defaultBlockState();

        barrel.setItem(2, FluidContainerItem.create(ContainerRegistration.FLUID_TANK_FULL, HbmFluids.FLUE));
        BarrelEntity.serverTick(helper.getLevel(), BlockPos.ZERO, state, barrel);
        if (barrel.tank.getFill() != 1_000 || !barrel.getItem(2).isEmpty()
                || !barrel.getItem(3).is(ContainerRegistration.FLUID_TANK_EMPTY)) {
            helper.fail("Slot 2 did not drain a filled tank into the barrel and leave the empty tank"); return;
        }

        barrel.setItem(4, new ItemStack(ContainerRegistration.FLUID_TANK_EMPTY));
        BarrelEntity.serverTick(helper.getLevel(), BlockPos.ZERO, state, barrel);
        if (barrel.tank.getFill() != 0 || !barrel.getItem(4).isEmpty()
                || !barrel.getItem(5).is(ContainerRegistration.FLUID_TANK_FULL)
                || FluidContainerItem.getFluid(barrel.getItem(5)) != HbmFluids.FLUE) {
            helper.fail("Slot 4 did not fill an empty tank from the barrel"); return;
        }

        barrel.clearContent();
        barrel.tank.setFill(15_500);
        barrel.setItem(2, FluidContainerItem.create(ContainerRegistration.FLUID_TANK_FULL, HbmFluids.FLUE));
        BarrelEntity.serverTick(helper.getLevel(), BlockPos.ZERO, state, barrel);
        if (barrel.tank.getFill() != 15_500 || barrel.getItem(2).isEmpty()) {
            helper.fail("The barrel overfilled past its 16,000 mB capacity"); return;
        }

        barrel.tank.setFill(15_000);
        BarrelEntity.serverTick(helper.getLevel(), BlockPos.ZERO, state, barrel);
        if (barrel.tank.getFill() != 16_000 || !barrel.getItem(2).isEmpty()) {
            helper.fail("The barrel did not drain into its last 1,000 mB of capacity"); return;
        }

        barrel.clearContent();
        barrel.tank.setFill(0);
        barrel.setItem(2, FluidContainerItem.create(ContainerRegistration.FLUID_TANK_FULL, HbmFluids.AIRBLAST));
        BarrelEntity.serverTick(helper.getLevel(), BlockPos.ZERO, state, barrel);
        if (barrel.tank.getFill() != 0 || barrel.getItem(2).isEmpty()) {
            helper.fail("The barrel accepted a container of the wrong fluid"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void machineTankSlotsDrainAndFillWithCapacityAndTypeRules(GameTestHelper helper) {
        MachineFluidTankEntity tank = new MachineFluidTankEntity(BlockPos.ZERO, TankRegistration.MACHINE_FLUIDTANK.get().defaultBlockState());
        tank.setTankType(HbmFluids.FLUE);
        BlockState state = TankRegistration.MACHINE_FLUIDTANK.get().defaultBlockState();

        tank.setItem(2, FluidContainerItem.create(ContainerRegistration.FLUID_BARREL_FULL, HbmFluids.FLUE));
        MachineFluidTankEntity.serverTick(helper.getLevel(), BlockPos.ZERO, state, tank);
        if (tank.tank().getFill() != 16_000 || !tank.getItem(2).isEmpty()
                || !tank.getItem(3).is(ContainerRegistration.FLUID_BARREL_EMPTY)) {
            helper.fail("The machine tank did not drain a 16,000 mB barrel into slot 3"); return;
        }

        tank.setItem(4, new ItemStack(ContainerRegistration.FLUID_TANK_EMPTY));
        MachineFluidTankEntity.serverTick(helper.getLevel(), BlockPos.ZERO, state, tank);
        if (tank.tank().getFill() != 15_000 || !tank.getItem(4).isEmpty()
                || !tank.getItem(5).is(ContainerRegistration.FLUID_TANK_FULL)) {
            helper.fail("The machine tank did not fill an empty tank from slot 4"); return;
        }

        tank.clearContent();
        tank.tank().setFill(255_500);
        tank.setItem(2, FluidContainerItem.create(ContainerRegistration.FLUID_TANK_FULL, HbmFluids.FLUE));
        MachineFluidTankEntity.serverTick(helper.getLevel(), BlockPos.ZERO, state, tank);
        if (tank.tank().getFill() != 255_500 || tank.getItem(2).isEmpty()) {
            helper.fail("The machine tank overfilled past 256,000 mB"); return;
        }
        tank.tank().setFill(255_000);
        MachineFluidTankEntity.serverTick(helper.getLevel(), BlockPos.ZERO, state, tank);
        if (tank.tank().getFill() != 256_000 || !tank.getItem(2).isEmpty()) {
            helper.fail("The machine tank did not use its last 1,000 mB of capacity"); return;
        }

        tank.clearContent();
        tank.tank().setFill(0);
        tank.setItem(2, FluidContainerItem.create(ContainerRegistration.FLUID_TANK_FULL, HbmFluids.AIRBLAST));
        MachineFluidTankEntity.serverTick(helper.getLevel(), BlockPos.ZERO, state, tank);
        if (tank.tank().getFill() != 0 || tank.getItem(2).isEmpty()) {
            helper.fail("The machine tank accepted a container of the wrong fluid"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fullLoopFilledContainerFillsBarrelThenRefillsContainer(GameTestHelper helper) {
        helper.setBlock(BARREL, BarrelRegistration.BARREL_STEEL.get());
        BarrelEntity barrel = (BarrelEntity) helper.getBlockEntity(BARREL);
        if (barrel == null) { helper.fail("Missing barrel block entity"); return; }
        BlockPos absolute = helper.absolutePos(BARREL);
        BlockState state = helper.getLevel().getBlockState(absolute);
        barrel.setTankType(HbmFluids.FLUE);

        barrel.setItem(2, FluidContainerItem.create(ContainerRegistration.FLUID_TANK_FULL, HbmFluids.FLUE));
        BarrelEntity.serverTick(helper.getLevel(), absolute, state, barrel);
        if (barrel.tank.getFill() != 1_000 || barrel.tank.getTankType() != HbmFluids.FLUE) {
            helper.fail("A FLUE tank in slot 2 did not put 1,000 mB into the empty barrel"); return;
        }

        barrel.setItem(4, new ItemStack(ContainerRegistration.FLUID_TANK_EMPTY));
        BarrelEntity.serverTick(helper.getLevel(), absolute, state, barrel);
        ItemStack output = barrel.getItem(5);
        if (barrel.tank.getFill() != 0 || !output.is(ContainerRegistration.FLUID_TANK_FULL)
                || FluidContainerItem.getFluid(output) != HbmFluids.FLUE
                || FluidContainerRegistry.getAmount(output) != 1_000) {
            helper.fail("The barrel loop did not return the 1,000 mB FLUE tank"); return;
        }
        helper.succeed();
    }
}
