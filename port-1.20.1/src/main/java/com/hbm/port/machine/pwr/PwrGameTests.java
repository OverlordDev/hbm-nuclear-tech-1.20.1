package com.hbm.port.machine.pwr;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FT_Heatable;
import com.hbm.port.api.fluid.trait.FT_Heatable.HeatingStep;
import com.hbm.port.api.fluid.trait.FT_Heatable.HeatingType;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.material.pwr.PwrFuel;
import com.hbm.port.material.pwr.PwrFuelRegistration;
import com.hbm.port.material.pwr.PwrFuels;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the PWR: block properties, the original assembly scan and its three
 * rejection paths, the full reactor counts and dismantling, the flux/heat arithmetic and fuel
 * depletion, control-rod reactivity, the 300 TU COOLANT loop, NBT, the meltdown threshold and the
 * original container slots.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class PwrGameTests {
    private static final Direction FACING = Direction.SOUTH;
    private static final BlockPos FULL_CONTROLLER = new BlockPos(2, 3, 5);
    private static final BlockPos PAIR_CONTROLLER = new BlockPos(1, 2, 5);

    @GameTest(template = "pwr_layout")
    public static void blockPropertiesMatchTheOriginal(GameTestHelper helper) {
        Block[] blocks = {
                PwrRegistration.PWR_CASING.get(), PwrRegistration.PWR_FUEL.get(),
                PwrRegistration.PWR_CONTROL.get(), PwrRegistration.PWR_CHANNEL.get(),
                PwrRegistration.PWR_HEATEX.get(), PwrRegistration.PWR_HEATSINK.get(),
                PwrRegistration.PWR_NEUTRON_SOURCE.get(), PwrRegistration.PWR_REFLECTOR.get(),
                PwrRegistration.PWR_PORT.get(), PwrRegistration.PWR_CONTROLLER.get()
        };
        for (Block block : blocks) {
            if (block.defaultDestroyTime() != 5F) {
                helper.fail("PWR block hardness is not the original 5: " + block); return;
            }
            if (block.getExplosionResistance() != 10F) {
                helper.fail("PWR block resistance is not the original 10: " + block); return;
            }
            if (!block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail("PWR block is missing the pickaxe tag: " + block); return;
            }
            if (block.asItem() == Items.AIR) {
                helper.fail("PWR block has no item form: " + block); return;
            }
        }
        if (PwrRegistration.PWR_BLOCK.get().defaultDestroyTime() != 15F
                || PwrRegistration.PWR_BLOCK.get().getExplosionResistance() != 10F
                || !PwrRegistration.PWR_BLOCK.get().defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            helper.fail("pwr_block is not the original hardness 15 / resistance 10 pickaxe block"); return;
        }
        if (PwrRegistration.PWR_BLOCK.get().asItem() != Items.AIR) {
            helper.fail("The hidden pwr_block unexpectedly has an item"); return;
        }
        BlockState east = PwrRegistration.PWR_CONTROLLER.get().defaultBlockState().setValue(PwrControllerBlock.FACING, Direction.EAST);
        if (east.getValue(PwrControllerBlock.FACING) != Direction.EAST) {
            helper.fail("pwr_controller does not expose the horizontal facing property"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "pwr_layout")
    public static void assemblesAndDismantlesTheFullReactor(GameTestHelper helper) {
        PwrControllerEntity controller = buildFullReactor(helper, true, true);
        if (controller == null) { helper.fail("The PWR controller block entity was not created"); return; }
        PwrAssembly.Result expected = PwrAssembly.scan(helper.getLevel(), helper.absolutePos(FULL_CONTROLLER), FACING);
        if (expected.errored()) {
            helper.fail("The minimal full reactor scan failed: " + expected.errors()); return;
        }
        if (!controller.assemble(helper.makeMockPlayer())) {
            helper.fail("The minimal full reactor did not assemble"); return;
        }
        if (!controller.assembled || controller.rodCount != 4 || controller.connections != 3
                || controller.connectionsControlled != 1 || controller.heatexCount != 1
                || controller.channelCount != 19 || controller.heatsinkCount != 1
                || controller.sourceCount != 1) {
            helper.fail("Assembly counts do not match the original: rods=" + controller.rodCount
                    + " conn=" + controller.connections + " ctrl=" + controller.connectionsControlled
                    + " heatex=" + controller.heatexCount + " channel=" + controller.channelCount
                    + " heatsink=" + controller.heatsinkCount + " source=" + controller.sourceCount); return;
        }
        if (controller.coreHeatCapacity != 10_500_000L || controller.rods().size() != 4 || controller.ports().size() != 1) {
            helper.fail("Core capacity, rod list or port list is wrong"); return;
        }

        // The original flood fill only reaches the casing cells that touch a core cell; the
        // remaining outer casing stays as it was. Check exactly the parts the scan returned.
        for (BlockPos pos : expected.parts().keySet()) {
            if (pos.equals(helper.absolutePos(FULL_CONTROLLER))) continue;
            BlockState state = helper.getLevel().getBlockState(pos);
            if (!state.is(PwrRegistration.PWR_BLOCK.get())) {
                helper.fail("Assembled part missing at " + pos); return;
            }
            if (!(helper.getLevel().getBlockEntity(pos) instanceof PwrShellEntity shell)
                    || !helper.absolutePos(FULL_CONTROLLER).equals(shell.getCorePos())) {
                helper.fail("Shell at " + pos + " does not point at the controller"); return;
            }
        }

        BlockPos port = helper.absolutePos(new BlockPos(0, 3, 3));
        if (!helper.getLevel().getBlockState(port).getValue(PwrShellBlock.PORT)) {
            helper.fail("The pwr_port cell was not converted to an assembled port"); return;
        }
        if (!(helper.getLevel().getBlockEntity(port) instanceof PwrShellEntity shell)
                || shell.getOriginalBlock() != PwrRegistration.PWR_PORT.get()
                || shell.getFluidCore() != controller) {
            helper.fail("The assembled port does not restore pwr_port or proxy the controller"); return;
        }
        if (!controller.ports().contains(port)) {
            helper.fail("The controller port list does not contain the access port"); return;
        }

        helper.getLevel().destroyBlock(helper.absolutePos(new BlockPos(1, 3, 5)), false);
        if (!helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(1, 3, 5))).is(PwrRegistration.PWR_CASING.get())) {
            helper.fail("Breaking a shell cell did not restore the stored pwr_casing"); return;
        }
        if (controller.assembled) { helper.fail("Breaking a shell cell did not disassemble the controller"); return; }
        helper.succeed();
    }

    @GameTest(template = "pwr_layout")
    public static void rejectsNonReactorBlock(GameTestHelper helper) {
        PwrControllerEntity controller = buildFullReactor(helper, true, true);
        if (controller == null) { helper.fail("The PWR controller block entity was not created"); return; }
        helper.setBlock(new BlockPos(2, 2, 3), Blocks.DIRT);
        PwrAssembly.Result result = PwrAssembly.scan(helper.getLevel(), helper.absolutePos(FULL_CONTROLLER), FACING);
        if (!result.errored() || !result.errors().contains(PwrAssembly.ERROR_NON_REACTOR)) {
            helper.fail("A dirt block in the grid was not reported as a non-reactor block: " + result.errors()); return;
        }
        if (controller.assemble(helper.makeMockPlayer()) || controller.assembled) {
            helper.fail("A reactor with a non-reactor part assembled"); return;
        }
        if (!helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(0, 1, 1))).is(PwrRegistration.PWR_CASING.get())) {
            helper.fail("A failed assembly converted a casing block"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "pwr_layout")
    public static void rejectsMissingFuelAndSource(GameTestHelper helper) {
        PwrControllerEntity noFuel = buildFullReactor(helper, false, true);
        if (noFuel == null) { helper.fail("The no-fuel controller block entity was not created"); return; }
        PwrAssembly.Result fuelResult = PwrAssembly.scan(helper.getLevel(), helper.absolutePos(FULL_CONTROLLER), FACING);
        if (!fuelResult.errored() || !fuelResult.errors().contains(PwrAssembly.ERROR_NO_FUEL) || noFuel.assemble(helper.makeMockPlayer())) {
            helper.fail("A reactor without fuel rods was accepted: " + fuelResult.errors()); return;
        }

        PwrControllerEntity noSource = buildFullReactor(helper, true, false);
        if (noSource == null) { helper.fail("The no-source controller block entity was not created"); return; }
        PwrAssembly.Result sourceResult = PwrAssembly.scan(helper.getLevel(), helper.absolutePos(FULL_CONTROLLER), FACING);
        if (!sourceResult.errored() || !sourceResult.errors().contains(PwrAssembly.ERROR_NO_SOURCE) || noSource.assemble(helper.makeMockPlayer())) {
            helper.fail("A reactor without neutron sources was accepted: " + sourceResult.errors()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "pwr_layout")
    public static void fuelProducesOriginalFluxHeatAndDepletes(GameTestHelper helper) {
        PwrControllerEntity controller = buildPairReactor(helper);
        if (controller == null) { helper.fail("The pair reactor controller was not created"); return; }
        PwrFuel fuel = PwrFuels.get("HEU235");
        if (fuel == null || fuel.heatEmission() != 7.5D || fuel.yield() != 1_000_000_000D) {
            helper.fail("The HEU-235 fuel row is not the original 7.5 TU / 1,000,000,000 yield"); return;
        }
        controller.setItem(PwrControllerEntity.SLOT_FUEL,
                new ItemStack(PwrFuelRegistration.fresh(fuel), 2));
        controller.tickSimulation();
        if (controller.amountLoaded != 1 || controller.flux != 20D || controller.coreHeat != 0L) {
            helper.fail("Tick 1 did not load one rod and set source flux 20: amount="
                    + controller.amountLoaded + " flux=" + controller.flux + " heat=" + controller.coreHeat); return;
        }
        controller.tickSimulation();
        if (controller.amountLoaded != 2 || controller.flux != 33D || controller.coreHeat != 102L
                || controller.connections != 1 || controller.connectionsControlled != 0
                || controller.processTime != 1_000_000_000D) {
            helper.fail("Tick 2 does not match the original flux/heat: amount=" + controller.amountLoaded
                    + " flux=" + controller.flux + " heat=" + controller.coreHeat
                    + " conn=" + controller.connections + " ctrl=" + controller.connectionsControlled
                    + " process=" + controller.processTime); return;
        }
        controller.tickSimulation();
        if (controller.flux != 37D || controller.coreHeat != 235L) {
            helper.fail("Tick 3 does not match the original flux/heat: flux=" + controller.flux + " heat=" + controller.coreHeat); return;
        }

        controller.setItem(PwrControllerEntity.SLOT_FUEL, ItemStack.EMPTY);
        controller.setItem(PwrControllerEntity.SLOT_OUTPUT, ItemStack.EMPTY);
        controller.typeLoaded = PwrFuels.ALL.indexOf(fuel);
        controller.amountLoaded = 1;
        controller.progress = fuel.yield() - 1D;
        controller.processTime = fuel.yield();
        controller.tickSimulation();
        if (!controller.getItem(PwrControllerEntity.SLOT_OUTPUT).is(PwrFuelRegistration.hot(fuel))
                || controller.amountLoaded != 0 || controller.typeLoaded != -1) {
            helper.fail("A rod at the original yield did not become the hot rod and unload: output="
                    + controller.getItem(PwrControllerEntity.SLOT_OUTPUT) + " amount=" + controller.amountLoaded
                    + " type=" + controller.typeLoaded); return;
        }
        helper.succeed();
    }

    @GameTest(template = "pwr_layout")
    public static void controlRodsReduceReactivity(GameTestHelper helper) {
        PwrControllerEntity controller = buildFullReactor(helper, true, true);
        if (controller == null || !controller.assemble(helper.makeMockPlayer())) {
            helper.fail("The control-rod reactor did not assemble"); return;
        }
        double inserted = controller.getTotalProcessMultiplier();
        controller.rodLevel = 0;
        double withdrawn = controller.getTotalProcessMultiplier();
        if (!(withdrawn > inserted) || inserted <= 0D || withdrawn <= 0D) {
            helper.fail("Withdrawing the control rods did not increase reactivity: inserted=" + inserted + " withdrawn=" + withdrawn); return;
        }
        if (controller.connections != 3 || controller.connectionsControlled != 1) {
            helper.fail("Controlled/uncontrolled connection counts are not the original 1/3: "
                    + controller.connectionsControlled + "/" + controller.connections); return;
        }
        controller.rodLevel = 100;
        controller.rodTarget = 0;
        controller.tickSimulation();
        if (controller.rodLevel != 99D) { helper.fail("The control rod did not move one step per tick: " + controller.rodLevel); return; }
        controller.rodTarget = 99.5D;
        controller.rodLevel = 100D;
        controller.tickSimulation();
        if (controller.rodLevel != 99.5D) { helper.fail("The control rod did not snap when within one unit"); return; }
        helper.succeed();
    }

    @GameTest(template = "pwr_layout")
    public static void coolantLoopMatchesTheOriginal(GameTestHelper helper) {
        FT_Heatable trait = HbmFluids.COOLANT.getTrait(FT_Heatable.class);
        HeatingStep step = trait == null ? null : trait.getFirstStep();
        if (trait == null || step == null || trait.getEfficiency(HeatingType.PWR) != 1D
                || step.amountReq != 1 || step.heatReq != 300 || step.amountProduced != 1
                || step.typeProduced != HbmFluids.COOLANT_HOT || HbmFluids.COOLANT_HOT.getTemperature() != 600) {
            helper.fail("The COOLANT -> COOLANT_HOT PWR trait is not the original 300 TU / 1 mB step"); return;
        }

        PwrControllerEntity controller = new PwrControllerEntity(helper.absolutePos(new BlockPos(8, 6, 8)),
                PwrRegistration.PWR_CONTROLLER.get().defaultBlockState());
        controller.setupTanks();
        if (controller.tanks[1].getTankType() != HbmFluids.COOLANT_HOT) {
            helper.fail("setupTanks did not select COOLANT_HOT as the produced type"); return;
        }
        controller.rodCount = 1;
        controller.heatsinkCount = 0;
        controller.channelCount = 1;
        controller.hullHeat = 100_000L;
        controller.tanks[0].setFill(128_000);
        controller.tanks[1].setFill(0);
        controller.updateCoolant();
        if (controller.hullHeat != 90_100L || controller.tanks[0].getFill() != 127_967
                || controller.tanks[1].getFill() != 33) {
            helper.fail("The original coolant cycle is wrong: hull=" + controller.hullHeat
                    + " cold=" + controller.tanks[0].getFill() + " hot=" + controller.tanks[1].getFill()); return;
        }

        controller.tanks[0].setTankType(HbmFluids.WATER);
        controller.setupTanks();
        if (controller.tanks[0].getTankType() != HbmFluids.NONE || controller.tanks[1].getTankType() != HbmFluids.NONE) {
            helper.fail("A non-PWR coolant was not reset to NONE like the original"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "pwr_layout")
    public static void meltdownThresholdIsTheOriginalCapacity(GameTestHelper helper) {
        PwrControllerEntity controller = new PwrControllerEntity(helper.absolutePos(new BlockPos(8, 6, 8)),
                PwrRegistration.PWR_CONTROLLER.get().defaultBlockState());
        if (controller.coreHeatCapacity != 10_000_000L) {
            helper.fail("The base core heat capacity is not the original 10,000,000 TU"); return;
        }
        controller.coreHeat = controller.coreHeatCapacity;
        if (controller.isOverheated()) { helper.fail("The reactor overheated exactly at its capacity"); return; }
        controller.coreHeat = controller.coreHeatCapacity + 1;
        if (!controller.isOverheated()) { helper.fail("The reactor did not overheat above its capacity"); return; }
        helper.succeed();
    }

    @GameTest(template = "pwr_layout")
    public static void nbtRoundTripKeepsReactorState(GameTestHelper helper) {
        PwrControllerEntity controller = buildFullReactor(helper, true, true);
        if (controller == null || !controller.assemble(helper.makeMockPlayer())) {
            helper.fail("The NBT reactor did not assemble"); return;
        }
        controller.coreHeat = 123_456_789_012L;
        controller.hullHeat = 98_765_432_100L;
        controller.flux = 123.5D;
        controller.progress = 456.75D;
        controller.processTime = 1_000_000_000D;
        controller.rodLevel = 42.5D;
        controller.rodTarget = 17.5D;
        controller.typeLoaded = 2;
        controller.amountLoaded = 3;
        controller.unloadDelay = 7;
        controller.tanks[0].setFill(111_111);
        controller.tanks[1].setFill(22_222);
        controller.setItem(PwrControllerEntity.SLOT_FUEL, new ItemStack(PwrFuelRegistration.fresh(PwrFuels.get("HEU235")), 5));
        controller.setItem(PwrControllerEntity.SLOT_IDENTIFIER, ItemFluidIdentifier.create(HbmFluids.COOLANT, HbmFluids.NONE));

        CompoundTag tag = controller.saveWithoutMetadata();
        PwrControllerEntity loaded = new PwrControllerEntity(controller.getBlockPos().offset(20, 0, 0), controller.getBlockState());
        loaded.load(tag);

        if (!loaded.assembled || loaded.coreHeat != controller.coreHeat || loaded.hullHeat != controller.hullHeat
                || loaded.coreHeatCapacity != controller.coreHeatCapacity || loaded.flux != controller.flux
                || loaded.progress != controller.progress || loaded.processTime != controller.processTime
                || loaded.rodLevel != controller.rodLevel || loaded.rodTarget != controller.rodTarget
                || loaded.typeLoaded != 2 || loaded.amountLoaded != 3
                || loaded.rodCount != 4 || loaded.connections != 3 || loaded.connectionsControlled != 1
                || loaded.heatexCount != 1 || loaded.channelCount != 19 || loaded.heatsinkCount != 1
                || loaded.sourceCount != 1) {
            helper.fail("NBT did not restore the reactor fields"); return;
        }
        if (loaded.tanks[0].getFill() != 111_111 || loaded.tanks[1].getFill() != 22_222
                || loaded.tanks[0].getTankType() != HbmFluids.COOLANT || loaded.tanks[1].getTankType() != HbmFluids.COOLANT_HOT) {
            helper.fail("NBT did not restore the two coolant tanks"); return;
        }
        if (!loaded.rods().equals(controller.rods()) || !loaded.ports().equals(controller.ports())) {
            helper.fail("NBT did not restore the rod and port coordinate lists"); return;
        }
        if (loaded.getItem(PwrControllerEntity.SLOT_FUEL).getCount() != 5
                || !(loaded.getItem(PwrControllerEntity.SLOT_IDENTIFIER).getItem() instanceof ItemFluidIdentifier)) {
            helper.fail("NBT did not restore the inventory"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "pwr_layout")
    public static void menuKeepsOriginalSlotsAndButtons(GameTestHelper helper) {
        PwrControllerEntity controller = buildFullReactor(helper, true, true);
        if (controller == null || !controller.assemble(helper.makeMockPlayer())) {
            helper.fail("The menu reactor did not assemble"); return;
        }
        Player player = helper.makeMockPlayer();
        player.setPos(controller.getBlockPos().getX() + 0.5D, controller.getBlockPos().getY() + 0.5D,
                controller.getBlockPos().getZ() + 0.5D);
        PwrMenu menu = new PwrMenu(0, player.getInventory(), controller, controller.data());

        if (menu.slots.size() != 39) { helper.fail("Expected 39 menu slots, found " + menu.slots.size()); return; }
        if (menu.slots.get(0).x != 53 || menu.slots.get(0).y != 5
                || menu.slots.get(1).x != 89 || menu.slots.get(1).y != 32
                || menu.slots.get(2).x != 8 || menu.slots.get(2).y != 59) {
            helper.fail("The machine slots do not match ContainerPWR (53,5)/(89,32)/(8,59)"); return;
        }
        if (menu.slots.get(3).x != 8 || menu.slots.get(3).y != 106
                || menu.slots.get(30).x != 8 || menu.slots.get(30).y != 164) {
            helper.fail("The player inventory does not match the original 8/106 and 8/164 origins"); return;
        }
        if (menu.slots.get(1).mayPlace(new ItemStack(PwrFuelRegistration.fresh(PwrFuels.get("HEU235"))))
                || !menu.slots.get(0).mayPlace(new ItemStack(PwrFuelRegistration.fresh(PwrFuels.get("HEU235"))))
                || menu.slots.get(0).mayPlace(new ItemStack(Items.DIRT))) {
            helper.fail("The fuel/output slot filtering is wrong"); return;
        }
        if (!menu.slots.get(2).mayPlace(ItemFluidIdentifier.create(HbmFluids.COOLANT, HbmFluids.NONE))) {
            helper.fail("The identifier slot does not accept a fluid identifier"); return;
        }
        if (!menu.clickMenuButton(player, PwrMenu.BUTTON_ROD_BASE + 25) || controller.rodTarget != 75D) {
            helper.fail("The rod button did not set the original 100 - 25 target: " + controller.rodTarget); return;
        }
        controller.coreHeat = 123_456_789L;
        controller.hullHeat = 42L;
        controller.flux = 45.5D;
        controller.typeLoaded = 2;
        controller.amountLoaded = 3;
        controller.tanks[0].setFill(123_456);
        if (menu.coreHeat() != 123_456_789L || menu.hullHeat() != 42L || menu.flux() != 45.5D
                || menu.typeLoaded() != 2 || menu.amountLoaded() != 3 || menu.tank0Fill() != 123_456
                || menu.tank0TypeId() != HbmFluids.COOLANT.getId() || !menu.assembled()) {
            helper.fail("The menu container data does not mirror the controller"); return;
        }
        helper.succeed();
    }

    /// BUILDERS ///

    private static PwrControllerEntity buildFullReactor(GameTestHelper helper, boolean withFuel, boolean withSource) {
        for (int x = 0; x <= 4; x++) {
            for (int y = 1; y <= 5; y++) {
                for (int z = 1; z <= 5; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (pos.equals(FULL_CONTROLLER)) continue;
                    Block block = PwrRegistration.PWR_CASING.get();
                    if (x == 0 && y == 3 && z == 3) block = PwrRegistration.PWR_PORT.get();
                    else if (x == 1 && y == 3 && z == 1) block = PwrRegistration.PWR_REFLECTOR.get();
                    else if (x >= 1 && x <= 3 && y >= 2 && y <= 4 && z >= 2 && z <= 4) block = PwrRegistration.PWR_CHANNEL.get();
                    helper.setBlock(pos, block);
                }
            }
        }
        helper.setBlock(new BlockPos(2, 3, 4), PwrRegistration.PWR_CONTROL.get());
        helper.setBlock(new BlockPos(3, 3, 4), PwrRegistration.PWR_CHANNEL.get());
        helper.setBlock(new BlockPos(1, 3, 3), PwrRegistration.PWR_CHANNEL.get());
        helper.setBlock(new BlockPos(2, 3, 3), withSource ? PwrRegistration.PWR_NEUTRON_SOURCE.get() : PwrRegistration.PWR_CHANNEL.get());
        helper.setBlock(new BlockPos(3, 3, 3), PwrRegistration.PWR_HEATEX.get());
        helper.setBlock(new BlockPos(1, 3, 2), PwrRegistration.PWR_CHANNEL.get());
        helper.setBlock(new BlockPos(2, 3, 2), PwrRegistration.PWR_HEATSINK.get());
        helper.setBlock(new BlockPos(3, 3, 2), PwrRegistration.PWR_CHANNEL.get());
        if (withFuel) {
            helper.setBlock(new BlockPos(1, 3, 4), PwrRegistration.PWR_FUEL.get());
            helper.setBlock(new BlockPos(3, 3, 4), PwrRegistration.PWR_FUEL.get());
            helper.setBlock(new BlockPos(1, 3, 3), PwrRegistration.PWR_FUEL.get());
            helper.setBlock(new BlockPos(1, 3, 2), PwrRegistration.PWR_FUEL.get());
        }
        helper.setBlock(new BlockPos(2, 3, 4), PwrRegistration.PWR_CONTROL.get());
        BlockState state = PwrRegistration.PWR_CONTROLLER.get().defaultBlockState().setValue(PwrControllerBlock.FACING, FACING);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(FULL_CONTROLLER), state);
        return helper.getLevel().getBlockEntity(helper.absolutePos(FULL_CONTROLLER)) instanceof PwrControllerEntity controller ? controller : null;
    }

    private static PwrControllerEntity buildPairReactor(GameTestHelper helper) {
        for (int x = 0; x <= 2; x++) {
            for (int y = 1; y <= 3; y++) {
                for (int z = 1; z <= 5; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (pos.equals(PAIR_CONTROLLER)) continue;
                    boolean interior = x == 1 && y == 2 && z >= 2 && z <= 4;
                    helper.setBlock(pos, interior ? PwrRegistration.PWR_CHANNEL.get() : PwrRegistration.PWR_CASING.get());
                }
            }
        }
        helper.setBlock(new BlockPos(1, 2, 4), PwrRegistration.PWR_FUEL.get());
        helper.setBlock(new BlockPos(1, 2, 3), PwrRegistration.PWR_FUEL.get());
        helper.setBlock(new BlockPos(1, 2, 2), PwrRegistration.PWR_NEUTRON_SOURCE.get());
        BlockState state = PwrRegistration.PWR_CONTROLLER.get().defaultBlockState().setValue(PwrControllerBlock.FACING, FACING);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(PAIR_CONTROLLER), state);
        PwrControllerEntity controller = helper.getLevel().getBlockEntity(helper.absolutePos(PAIR_CONTROLLER)) instanceof PwrControllerEntity c ? c : null;
        if (controller == null || !controller.assemble(helper.makeMockPlayer())) return null;
        controller.tanks[0].setTankType(HbmFluids.COOLANT);
        controller.tanks[0].setFill(PwrControllerEntity.TANK_CAPACITY);
        controller.tanks[1].setTankType(HbmFluids.COOLANT_HOT);
        controller.tanks[1].setFill(0);
        return controller;
    }
}
