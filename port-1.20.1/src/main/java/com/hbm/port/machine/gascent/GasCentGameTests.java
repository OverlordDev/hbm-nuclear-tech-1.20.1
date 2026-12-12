package com.hbm.port.machine.gascent;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.energy.CableEntity;
import com.hbm.port.energy.EnergyRegistration;
import com.hbm.port.energy.PowerTestContent;
import com.hbm.port.energy.UniNodespace;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.fluid.FluidTestContent;
import com.hbm.port.machine.ShortSync;
import com.hbm.port.machine.gascent.GasCentrifugeRecipes.PseudoFluidType;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import com.hbm.port.material.NuclearMaterials;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the gas centrifuge: the original 1 x 4 column and its three power+fluid
 * proxies, the 150-tick/200 HE UF6 batch and the upgraded 80-tick/300 HE batch, the three stop
 * conditions, the ten-tick cascade (including the LEUF6 terminal conversion), the original NBT
 * keys, fluid and energy ports through the column, the menu slots and the complete pseudo-fluid
 * table.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class GasCentGameTests {
    private static final BlockPos CORE = new BlockPos(2, 1, 2);
    private static final Direction FACING = Direction.SOUTH;

    @GameTest(template = "gascent_layout")
    public static void buildsAndDismantlesTheOriginalColumn(GameTestHelper helper) {
        GasCentEntity gasCent = build(helper, CORE, FACING);
        if (gasCent == null) { helper.fail("Gas centrifuge core was not created"); return; }

        if (!Arrays.equals(GasCentLayout.dimensions(), new int[]{3, 0, 0, 0, 0, 0}) || GasCentLayout.offset() != 0) {
            helper.fail("Dimensions/offset do not match the original {3,0,0,0,0,0}/0"); return;
        }
        if (GasCentLayout.occupiedPositions(CORE).size() != GasCentLayout.VOLUME || GasCentLayout.VOLUME != 4) {
            helper.fail("The column is not the original four cells"); return;
        }

        int ports = 0;
        for (BlockPos pos : GasCentLayout.occupiedPositions(CORE)) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(GasCentRegistration.MACHINE_GAS_CENT.get())) { helper.fail("Core block missing at " + pos); return; }
                continue;
            }
            if (!state.is(GasCentRegistration.MACHINE_GAS_CENT_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (state.getValue(GasCentPartBlock.DY) != pos.getY() - CORE.getY()) { helper.fail("Wrong part height at " + pos); return; }
            if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof GasCentPartEntity part)
                    || part.getFluidCore() != gasCent || part.getEnergyHandler() != gasCent) {
                helper.fail("Part at " + pos + " does not proxy both networks to the core"); return;
            }
            ports++;
        }
        if (ports != 3) { helper.fail("Expected three power/fluid proxies, found " + ports); return; }

        List<GasCentLayout.Port> expectedPorts = new ArrayList<>();
        for (Direction side : Direction.values()) expectedPorts.add(new GasCentLayout.Port(helper.absolutePos(CORE), side));
        if (!gasCent.getPorts().equals(expectedPorts) || gasCent.getPorts().size() != 6) {
            helper.fail("The core is not the original all-six-directions port"); return;
        }
        if (GasCentLayout.highlightPorts(CORE).size() != 4) { helper.fail("The original getAllPorts has four cells"); return; }
        for (Direction side : Direction.values()) {
            if (!gasCent.canConnect(HbmFluids.UF6, side)) { helper.fail("UF6 is refused on side " + side); return; }
        }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE.above(1)), false);
        for (BlockPos pos : GasCentLayout.occupiedPositions(CORE)) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a part left " + pos + " behind"); return;
            }
        }
        if (gasCent.isLoaded()) { helper.fail("The removed core still reports itself as loaded"); return; }

        gasCent = build(helper, CORE, FACING);
        if (gasCent == null) { helper.fail("Gas centrifuge was not rebuilt"); return; }
        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : GasCentLayout.occupiedPositions(CORE)) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "gascent_layout")
    public static void uf6BatchTakesTheOriginalDurationAndPower(GameTestHelper helper) {
        GasCentEntity gasCent = build(helper, CORE, FACING);
        if (gasCent == null) { helper.fail("Gas centrifuge core was not created"); return; }

        gasCent.tank.setFill(400);
        gasCent.power = GasCentEntity.MAX_POWER;
        gasCent.tick();
        if (gasCent.tank.getFill() != 0 || gasCent.inputTank.getFill() != 400 || gasCent.progress != 1
                || gasCent.power != GasCentEntity.MAX_POWER - GasCentEntity.POWER_DRAIN || !gasCent.isProgressing) {
            helper.fail("The first tick did not convert 400 mB UF6 into NUF6 and start the 200 HE batch: tank="
                    + gasCent.tank.getFill() + " input=" + gasCent.inputTank.getFill() + " progress=" + gasCent.progress
                    + " power=" + gasCent.power); return;
        }

        for (int i = 0; i < 149; i++) gasCent.tick();
        if (gasCent.inputTank.getFill() != 0 || gasCent.inputTank.getTankType() != PseudoFluidType.NUF6
                || gasCent.outputTank.getFill() != 300 || gasCent.outputTank.getTankType() != PseudoFluidType.LEUF6
                || gasCent.power != GasCentEntity.MAX_POWER - 150L * GasCentEntity.POWER_DRAIN || gasCent.progress != 0) {
            helper.fail("One 400 mB NUF6 batch did not produce 300 mB LEUF6 after 150 ticks at 200 HE: input="
                    + gasCent.inputTank.getFill() + " output=" + gasCent.outputTank.getFill()
                    + " power=" + gasCent.power + " progress=" + gasCent.progress); return;
        }
        if (!gasCent.getItem(0).is(NuclearMaterials.item("nugget_u238")) || gasCent.getItem(0).getCount() != 1) {
            helper.fail("The NUF6 batch did not insert the original one U238 nugget: " + gasCent.getItem(0)); return;
        }

        gasCent.tick();
        if (gasCent.isProgressing || gasCent.progress != 0 || gasCent.power != 70_000L) {
            helper.fail("The machine kept running after its pseudo input was exhausted"); return;
        }

        // upgrade_gc_speed: 80 ticks at 300 HE per tick.
        gasCent.tank.setFill(400);
        gasCent.inputTank.setFill(0);
        gasCent.outputTank.setFill(0);
        gasCent.progress = 0;
        gasCent.power = GasCentEntity.MAX_POWER;
        gasCent.setItem(GasCentEntity.SLOT_UPGRADE, new ItemStack(GasCentRegistration.UPGRADE_GC_SPEED.get()));
        for (int i = 0; i < 80; i++) gasCent.tick();
        if (gasCent.getProcessingSpeed() != 80 || gasCent.outputTank.getFill() != 300
                || gasCent.power != GasCentEntity.MAX_POWER - 80L * GasCentEntity.POWER_DRAIN_UPGRADED) {
            helper.fail("The gas centrifuge upgrade did not run the batch in 80 ticks at 300 HE: speed="
                    + gasCent.getProcessingSpeed() + " output=" + gasCent.outputTank.getFill() + " power=" + gasCent.power); return;
        }
        helper.succeed();
    }

    @GameTest(template = "gascent_layout")
    public static void insufficientPowerUf6OrSpaceStopsTheBatch(GameTestHelper helper) {
        GasCentEntity gasCent = build(helper, CORE, FACING);
        if (gasCent == null) { helper.fail("Gas centrifuge core was not created"); return; }

        gasCent.inputTank.setFill(800);
        gasCent.power = 0;
        gasCent.tick();
        if (gasCent.progress != 0 || gasCent.isProgressing || gasCent.inputTank.getFill() != 800) {
            helper.fail("The machine processed without power"); return;
        }

        gasCent.power = 1_000;
        gasCent.inputTank.setFill(399);
        gasCent.tick();
        if (gasCent.progress != 0 || gasCent.isProgressing || gasCent.inputTank.getFill() != 399 || gasCent.power != 1_000) {
            helper.fail("The machine processed with 399 mB of a 400 mB pseudo fluid"); return;
        }

        gasCent.inputTank.setFill(400);
        gasCent.outputTank.setTankType(PseudoFluidType.LEUF6);
        gasCent.outputTank.setFill(GasCentEntity.PSEUDO_TANK_CAPACITY);
        gasCent.tick();
        if (gasCent.progress != 0 || gasCent.isProgressing) { helper.fail("A full pseudo output tank did not block the batch"); return; }

        gasCent.outputTank.setFill(0);
        for (int i = 0; i < GasCentEntity.OUTPUT_SLOTS; i++) gasCent.setItem(i, new ItemStack(Items.DIRT, 64));
        gasCent.tick();
        if (gasCent.progress != 0 || gasCent.isProgressing) { helper.fail("Full output slots did not block the batch"); return; }
        for (int i = 0; i < GasCentEntity.OUTPUT_SLOTS; i++) gasCent.setItem(i, ItemStack.EMPTY);

        // The original subtracts the tick's power first and then zeroes power and progress.
        gasCent.inputTank.setFill(400);
        gasCent.power = 100;
        gasCent.tick();
        if (gasCent.power != 0 || gasCent.progress != 0 || !gasCent.isProgressing) {
            helper.fail("Underflowing power did not clamp to 0 and reset progress: power="
                    + gasCent.power + " progress=" + gasCent.progress); return;
        }
        gasCent.tick();
        if (gasCent.isProgressing || gasCent.progress != 0) { helper.fail("The machine kept reporting progress at 0 HE"); return; }
        helper.succeed();
    }

    @GameTest(template = "gascent_layout")
    public static void cascadeTransfersIntoTheNeighbourBehindTheFacing(GameTestHelper helper) {
        GasCentEntity first = build(helper, CORE, FACING);
        GasCentEntity second = build(helper, CORE.north(), FACING);
        if (first == null || second == null) { helper.fail("Cascade centrifuges were not created"); return; }

        first.tank.setFill(400);
        first.power = GasCentEntity.MAX_POWER;
        for (int i = 0; i < 150; i++) first.tick();
        if (first.outputTank.getFill() != 0 || second.inputTank.getTankType() != PseudoFluidType.LEUF6
                || second.inputTank.getFill() != 300 || second.outputTank.getTankType() != PseudoFluidType.MEUF6
                || second.tank.getTankType() != HbmFluids.UF6) {
            helper.fail("The ten-tick cascade did not retype and fill the neighbour: firstOut=" + first.outputTank.getFill()
                    + " secondType=" + second.inputTank.getTankType() + " secondIn=" + second.inputTank.getFill()
                    + " secondOutType=" + second.outputTank.getTankType()); return;
        }

        second.power = GasCentEntity.MAX_POWER;
        for (int i = 0; i < 150; i++) second.tick();
        if (second.inputTank.getFill() != 0 || second.outputTank.getFill() != 200
                || second.outputTank.getTankType() != PseudoFluidType.MEUF6
                || !second.getItem(0).is(NuclearMaterials.item("nugget_u238"))) {
            helper.fail("The second stage did not consume 300 mB LEUF6 into 200 mB MEUF6: in="
                    + second.inputTank.getFill() + " out=" + second.outputTank.getFill() + " item=" + second.getItem(0)); return;
        }

        // LEUF6 terminal conversion: 600 mB of output become six uranium fuel nuggets and one fluorite.
        GasCentEntity terminal = build(helper, CORE.east(3), FACING);
        if (terminal == null) { helper.fail("Terminal centrifuge was not created"); return; }
        terminal.inputTank.setTankType(PseudoFluidType.LEUF6);
        terminal.outputTank.setTankType(PseudoFluidType.MEUF6);
        terminal.outputTank.setFill(600);
        terminal.attemptCascade();
        ItemStack fuel = GasCentrifugeRecipes.stack("nugget_uranium_fuel", 6);
        ItemStack fluorite = GasCentrifugeRecipes.stack("fluorite", 1);
        if (terminal.outputTank.getFill() != 0 || terminal.getItem(0).getCount() != 6
                || !terminal.getItem(0).is(fuel.getItem()) || !terminal.getItem(1).is(fluorite.getItem())) {
            helper.fail("The LEUF6 terminal conversion did not make 6 uranium fuel nuggets and 1 fluorite: output="
                    + terminal.outputTank.getFill() + " slot0=" + terminal.getItem(0) + " slot1=" + terminal.getItem(1)); return;
        }
        helper.succeed();
    }

    @GameTest(template = "gascent_layout")
    public static void nbtRoundTripKeepsTheOriginalKeys(GameTestHelper helper) {
        GasCentEntity gasCent = build(helper, CORE, FACING);
        if (gasCent == null) { helper.fail("Gas centrifuge core was not created"); return; }
        gasCent.power = 12_345L;
        gasCent.progress = 77;
        gasCent.tank.setFill(500);
        gasCent.inputTank.setFill(1_111);
        gasCent.outputTank.setFill(2_222);
        gasCent.setItem(0, new ItemStack(NuclearMaterials.item("nugget_u238"), 3));

        CompoundTag tag = gasCent.saveWithoutMetadata();
        if (!tag.contains("inputTank") || !tag.contains("inputTank_max") || !tag.contains("inputTank_type")
                || !"NUF6".equals(tag.getString("inputTank_type")) || tag.getInt("inputTank_max") != 8_000) {
            helper.fail("Pseudo tank NBT is not the original <prefix>/<prefix>_max/<prefix>_type triple"); return;
        }

        GasCentEntity loaded = new GasCentEntity(helper.absolutePos(CORE).offset(20, 0, 0), gasCent.getBlockState());
        loaded.load(tag);
        if (loaded.power != 12_345L || loaded.progress != 77 || loaded.tank.getFill() != 500
                || loaded.inputTank.getFill() != 1_111 || loaded.outputTank.getFill() != 2_222) {
            helper.fail("NBT did not restore power/progress/tanks"); return;
        }
        if (loaded.tank.getTankType() != HbmFluids.UF6 || loaded.inputTank.getTankType() != PseudoFluidType.NUF6
                || loaded.outputTank.getTankType() != PseudoFluidType.LEUF6
                || loaded.inputTank.getMaxFill() != 8_000 || loaded.outputTank.getMaxFill() != 8_000) {
            helper.fail("NBT did not restore the three original tank types and capacities"); return;
        }
        if (!loaded.getItem(0).is(NuclearMaterials.item("nugget_u238")) || loaded.getItem(0).getCount() != 3) {
            helper.fail("NBT did not restore the output inventory"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "gascent_layout")
    public static void fluidAndEnergyPortsConnectThroughTheColumn(GameTestHelper helper) {
        FluidNodespace.clearAll();
        UniNodespace.clearAll();
        GasCentEntity gasCent = build(helper, CORE, FACING);
        if (gasCent == null) { helper.fail("Gas centrifuge core was not created"); return; }
        gasCent.tank.setFill(0);

        FluidDuctEntity upper = placeDuct(helper, new BlockPos(1, 2, 2));
        if (upper == null) { helper.fail("Missing fluid duct beside the upper proxy"); return; }
        upper.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());

        if (upper.getNode() == null || !upper.getNode().hasValidNet()) { helper.fail("The upper fluid port net was not established"); return; }
        if (upper.getNode().net.getType() != HbmFluids.UF6) { helper.fail("The fluid port net is not a UF6 net"); return; }
        if (upper.getNode().net.receiverCount() != 1 || upper.getNode().net.providerCount() != 0) {
            helper.fail("The upper proxy did not subscribe the core as exactly one receiver: "
                    + upper.getNode().net.receiverCount() + " receivers, " + upper.getNode().net.providerCount() + " providers"); return;
        }

        helper.setBlock(new BlockPos(0, 2, 2), FluidRegistration.FLUID_TEST_PROVIDER.get());
        if (!(helper.getBlockEntity(new BlockPos(0, 2, 2)) instanceof FluidTestContent.ProviderEntity provider)) {
            helper.fail("Missing UF6 test provider"); return;
        }
        provider.tank.setTankType(HbmFluids.UF6);
        provider.tank.setFill(FluidTestContent.TANK_CAPACITY);
        for (int i = 0; i < FluidNodespace.HANDLER_REFRESH_INTERVAL; i++) FluidNodespace.tick(helper.getLevel());
        if (gasCent.tank.getFill() != FluidTestContent.TANK_CAPACITY || provider.tank.getFill() != 0) {
            helper.fail("The upper part proxy did not move the provider's UF6 into the core tank: core="
                    + gasCent.tank.getFill() + " provider=" + provider.tank.getFill()); return;
        }

        // A second duct on the core itself subscribes the same core, so the net still holds one receiver.
        FluidDuctEntity bottom = placeDuct(helper, new BlockPos(1, 1, 2));
        if (bottom == null) { helper.fail("Missing fluid duct beside the core"); return; }
        bottom.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        if (bottom.getNode() == null || !bottom.getNode().hasValidNet() || bottom.getNode().net.receiverCount() != 1) {
            helper.fail("The core's own port did not deduplicate with the proxy subscription"); return;
        }

        // Energy: a cable beside the upper proxy must subscribe the core once and charge it.
        helper.setBlock(new BlockPos(3, 2, 2), EnergyRegistration.RED_CABLE.get());
        if (!(helper.getBlockEntity(new BlockPos(3, 2, 2)) instanceof CableEntity cable)) {
            helper.fail("Missing energy cable"); return;
        }
        cable.tick(helper.getLevel());
        helper.setBlock(new BlockPos(3, 3, 2), EnergyRegistration.POWER_TEST_PROVIDER.get());
        if (!(helper.getBlockEntity(new BlockPos(3, 3, 2)) instanceof PowerTestContent.ProviderEntity powerProvider)) {
            helper.fail("Missing power test provider"); return;
        }
        powerProvider.power = 1_000L;
        UniNodespace.tick(helper.getLevel());
        if (cable.getNode() == null || cable.getNode().net.receiverCount() != 1) {
            helper.fail("The part proxy did not subscribe the core as exactly one energy receiver"); return;
        }
        if (gasCent.power != 1_000L) {
            helper.fail("The energy port did not charge the core through the proxy: " + gasCent.power); return;
        }
        FluidNodespace.clearAll();
        UniNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "gascent_layout")
    public static void menuKeepsTheOriginalSlotsAndGauges(GameTestHelper helper) {
        GasCentEntity gasCent = build(helper, CORE, FACING);
        if (gasCent == null) { helper.fail("Gas centrifuge core was not created"); return; }
        Player player = helper.makeMockPlayer();
        player.setPos(helper.absolutePos(CORE).getX() + 0.5D, helper.absolutePos(CORE).getY() + 0.5D,
                helper.absolutePos(CORE).getZ() + 0.5D);

        GasCentMenu menu = new GasCentMenu(0, player.getInventory(), gasCent, gasCent.data());
        if (menu.slots.size() != 43) { helper.fail("Expected 43 menu slots, found " + menu.slots.size()); return; }
        int[][] expected = {{71, 53}, {89, 53}, {71, 71}, {89, 71}, {182, 71}, {91, 15}, {69, 15}, {8, 122}, {26, 122}};
        for (int i = 0; i < expected.length; i++) {
            if (menu.slots.get(i).x != expected[i][0] || menu.slots.get(i).y != expected[i][1]) {
                helper.fail("Slot " + i + " is at (" + menu.slots.get(i).x + "," + menu.slots.get(i).y
                        + "), expected (" + expected[i][0] + "," + expected[i][1] + ")"); return;
            }
        }
        if (menu.slots.get(33).x != 152 || menu.slots.get(33).y != 158
                || menu.slots.get(34).x != 8 || menu.slots.get(34).y != 180
                || menu.slots.get(42).x != 152 || menu.slots.get(42).y != 180) {
            helper.fail("The player inventory does not end at (152, 158) and the hotbar at (8..152, 180)"); return;
        }
        if (menu.slots.get(0).mayPlace(new ItemStack(Items.DIRT))
                || menu.slots.get(GasCentEntity.SLOT_BATTERY).mayPlace(new ItemStack(Items.DIRT))
                || menu.slots.get(GasCentEntity.SLOT_FLUID).mayPlace(new ItemStack(Items.DIRT))
                || menu.slots.get(GasCentEntity.SLOT_UPGRADE).mayPlace(new ItemStack(Items.DIRT))) {
            helper.fail("A machine slot accepted an item it must reject"); return;
        }
        ItemStack identifier = ItemFluidIdentifier.create(HbmFluids.UF6, HbmFluids.PUF6);
        if (!menu.slots.get(GasCentEntity.SLOT_FLUID).mayPlace(identifier)
                || !menu.slots.get(GasCentEntity.SLOT_UPGRADE).mayPlace(new ItemStack(GasCentRegistration.UPGRADE_GC_SPEED.get()))) {
            helper.fail("The identifier or upgrade slot rejected its own item"); return;
        }

        gasCent.power = 12_345L;
        gasCent.progress = 75;
        gasCent.inputTank.setFill(1_111);
        gasCent.outputTank.setFill(2_222);
        if (menu.power() != ShortSync.join(ShortSync.low(12_345), ShortSync.high(12_345)) || menu.power() != 12_345L
                || menu.progress() != 75 || menu.maxProgress() != GasCentEntity.PROCESSING_SPEED
                || menu.inputFill() != 1_111 || menu.outputFill() != 2_222
                || menu.inputType() != PseudoFluidType.NUF6 || menu.outputType() != PseudoFluidType.LEUF6
                || menu.inputCapacity() != 8_000 || menu.tankCapacity() != 2_000) {
            helper.fail("ContainerData does not expose the original power, progress or pseudo tanks"); return;
        }

        player.getInventory().setItem(9, identifier);
        ItemStack before = menu.slots.get(7).getItem();
        if (before.isEmpty() || !(before.getItem() instanceof ItemFluidIdentifier)) {
            helper.fail("The identifier is not in menu slot 7: " + before); return;
        }
        Item identifierItem = before.getItem();
        menu.quickMoveStack(player, 7);
        if (!gasCent.getItem(GasCentEntity.SLOT_FLUID).is(identifierItem)
                || !player.getInventory().getItem(9).isEmpty()) {
            helper.fail("Shift-click did not move the fluid identifier into slot 5: machine="
                    + gasCent.getItem(GasCentEntity.SLOT_FLUID) + " player=" + player.getInventory().getItem(9)); return;
        }
        player.getInventory().setItem(10, new ItemStack(Items.DIRT));
        if (!menu.quickMoveStack(player, 8).isEmpty()) { helper.fail("A plain item was shift-clicked into the machine"); return; }
        helper.succeed();
    }

    @GameTest(template = "gascent_layout")
    public static void pseudoFluidTableAndDisplayRecipesMatchTheOriginal(GameTestHelper helper) {
        if (PseudoFluidType.types.size() != 8) { helper.fail("Expected the eight original pseudo fluids"); return; }
        checkType(helper, PseudoFluidType.NONE, "NONE", 0, 0, null, false);
        checkType(helper, PseudoFluidType.HEUF6, "HEUF6", 300, 0, PseudoFluidType.NONE, true);
        checkType(helper, PseudoFluidType.MEUF6, "MEUF6", 200, 100, PseudoFluidType.HEUF6, false);
        checkType(helper, PseudoFluidType.LEUF6, "LEUF6", 300, 200, PseudoFluidType.MEUF6, false);
        checkType(helper, PseudoFluidType.NUF6, "NUF6", 400, 300, PseudoFluidType.LEUF6, false);
        checkType(helper, PseudoFluidType.PF6, "PF6", 300, 0, PseudoFluidType.NONE, false);
        checkType(helper, PseudoFluidType.MUD_HEAVY, "MUD_HEAVY", 500, 0, PseudoFluidType.NONE, false);
        checkType(helper, PseudoFluidType.MUD, "MUD", 1_000, 500, PseudoFluidType.MUD_HEAVY, false);

        if (!checkItems(helper, PseudoFluidType.HEUF6, "nugget_u238", 2, "nugget_u235", 1, "fluorite", 1)
                || !checkItems(helper, PseudoFluidType.MEUF6, "nugget_u238", 1)
                || !checkItems(helper, PseudoFluidType.LEUF6, "nugget_u238", 1, "fluorite", 1)
                || !checkItems(helper, PseudoFluidType.NUF6, "nugget_u238", 1)
                || !checkItems(helper, PseudoFluidType.PF6, "nugget_pu238", 1, "nugget_pu_mix", 2, "fluorite", 1)
                || !checkItems(helper, PseudoFluidType.MUD, "powder_lead", 1, "dust", 1)) return;
        if (PseudoFluidType.NONE.getOutput() != null) { helper.fail("NONE must keep the original null output array"); return; }
        List<PseudoFluidType.Output> heavy = PseudoFluidType.MUD_HEAVY.getOutputDefinitions();
        if (heavy == null || heavy.size() != 3 || !heavy.get(0).item().equals("powder_iron")
                || !heavy.get(1).item().equals("dust") || !heavy.get(2).item().equals("nuclear_waste_tiny")) {
            helper.fail("MUD_HEAVY does not keep the original iron/dust/waste outputs"); return;
        }

        if (GasCentrifugeRecipes.fluidConversions.size() != 2
                || GasCentrifugeRecipes.fluidConversions.get(HbmFluids.UF6) != PseudoFluidType.NUF6
                || GasCentrifugeRecipes.fluidConversions.get(HbmFluids.PUF6) != PseudoFluidType.PF6) {
            helper.fail("The hexafluoride conversions do not match the original table"); return;
        }

        List<GasCentrifugeRecipes.DisplayRecipe> display = GasCentrifugeRecipes.displayRecipes();
        if (display.size() != 3) { helper.fail("Expected the three ported NEI display recipes"); return; }
        GasCentrifugeRecipes.DisplayRecipe fast = display.get(0);
        GasCentrifugeRecipes.DisplayRecipe fuel = display.get(1);
        GasCentrifugeRecipes.DisplayRecipe plutonium = display.get(2);
        if (fast.input() != HbmFluids.UF6 || fast.inputAmount() != 1_200 || !fast.highSpeed() || fast.centrifuges() != 4
                || fast.outputs().get(0).count() != 11 || fast.outputs().get(1).count() != 1 || fast.outputs().get(2).count() != 4
                || fuel.input() != HbmFluids.UF6 || fuel.inputAmount() != 1_200 || fuel.highSpeed() || fuel.centrifuges() != 2
                || fuel.outputs().get(1).item() != "nugget_uranium_fuel" || fuel.outputs().get(1).count() != 6
                || plutonium.input() != HbmFluids.PUF6 || plutonium.inputAmount() != 900
                || plutonium.centrifuges() != 1 || plutonium.outputs().get(2).count() != 3) {
            helper.fail("The original gas centrifuge display recipes were not transferred"); return;
        }

        if (PseudoFluidType.byName("LEUF6") != PseudoFluidType.LEUF6 || PseudoFluidType.byName("MISSING") != PseudoFluidType.NONE
                || PseudoFluidType.byId(PseudoFluidType.HEUF6.getId()) != PseudoFluidType.HEUF6) {
            helper.fail("The pseudo-fluid name/id lookup is not the original types map"); return;
        }
        helper.succeed();
    }

    private static void checkType(GameTestHelper helper, PseudoFluidType type, String name, int consumed, int produced,
            PseudoFluidType output, boolean highSpeed) {
        if (!type.name.equals(name) || type.getFluidConsumed() != consumed || type.getFluidProduced() != produced
                || type.getOutputType() != output || type.getIfHighSpeed() != highSpeed) {
            helper.fail("Pseudo fluid " + name + " does not keep the original values"); return;
        }
    }

    private static boolean checkItems(GameTestHelper helper, PseudoFluidType type, Object... expected) {
        ItemStack[] output = type.getOutput();
        if (output == null) { helper.fail(type.name + " has no output array"); return false; }
        int count = 0;
        for (int i = 0; i < expected.length; i += 2) {
            if (count >= output.length) { helper.fail(type.name + " is missing output " + expected[i]); return false; }
            ItemStack expectedStack = GasCentrifugeRecipes.stack((String) expected[i], (Integer) expected[i + 1]);
            if (expectedStack.isEmpty() || !output[count].is(expectedStack.getItem()) || output[count].getCount() != expectedStack.getCount()) {
                helper.fail(type.name + " output " + count + " is not " + expected[i + 1] + " x " + expected[i]); return false;
            }
            count++;
        }
        return true;
    }

    private static GasCentEntity build(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockState state = GasCentRegistration.MACHINE_GAS_CENT.get().defaultBlockState().setValue(GasCentBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(core), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(core));
        ((GasCentBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(core), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof GasCentEntity gasCent ? gasCent : null;
    }

    private static FluidDuctEntity placeDuct(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, FluidRegistration.FLUID_DUCT.get());
        if (!(helper.getBlockEntity(pos) instanceof FluidDuctEntity duct)) return null;
        duct.setFluidType(HbmFluids.UF6);
        return duct;
    }
}
