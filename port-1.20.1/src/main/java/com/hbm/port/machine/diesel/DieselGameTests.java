package com.hbm.port.machine.diesel;

import com.hbm.port.machine.battery.BatteryRegistration;
import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FT_Combustible;
import com.hbm.port.api.fluid.trait.FT_Combustible.FuelGrade;
import com.hbm.port.api.fluid.trait.FT_Flammable;
import com.hbm.port.api.fluid.trait.FT_Polluting;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Gaseous;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Liquid;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.energy.CableEntity;
import com.hbm.port.energy.EnergyRegistration;
import com.hbm.port.energy.PowerTestContent;
import com.hbm.port.energy.UniNodespace;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.fluid.FluidTestContent;
import com.hbm.port.fluid.container.ContainerRegistration;
import com.hbm.port.fluid.container.FluidContainer;
import com.hbm.port.fluid.container.FluidContainerItem;
import com.hbm.port.fluid.container.FluidContainerRegistry;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the diesel generator and its DIESEL fluid: the original traits and colour,
 * block values/loot/tag, the 16,000 mB tank, the 50,000 HE provider, the exact 375 HE/mB of HIGH
 * fuel, the LOW-grade rejection, all generation gates, the power cap, the six fluid ports through
 * a real duct net, NBT keys and the original container slots/button.
 *
 * <p>Ticks are driven directly on the block entity, as in the flare, condenser and turbine tests.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class DieselGameTests {
    private static final BlockPos MACHINE = new BlockPos(1, 1, 1);

    @GameTest(template = "empty")
    public static void dieselMatchesOriginalFluidTraits(GameTestHelper helper) {
        if (HbmFluids.DIESEL.getId() != 8 || !HbmFluids.DIESEL.getName().equals("DIESEL")) {
            helper.fail("DIESEL was not appended as id 8"); return;
        }
        if (HbmFluids.DIESEL.getColor() != 0xF2EED5 || HbmFluids.DIESEL.getTemperature() != 20
                || !HbmFluids.DIESEL.getUnlocalizedName().equals("hbmfluid.diesel")) {
            helper.fail("DIESEL colour, temperature or lang key differs from the original"); return;
        }
        if (!HbmFluids.DIESEL.hasTrait(FT_Flammable.class) || !HbmFluids.DIESEL.hasTrait(FT_Combustible.class)
                || !HbmFluids.DIESEL.hasTrait(FT_Liquid.class) || !HbmFluids.DIESEL.hasTrait(FT_Polluting.class)) {
            helper.fail("DIESEL is missing FT_Flammable/FT_Combustible/LIQUID/P_FUEL"); return;
        }
        if (HbmFluids.DIESEL.hasTrait(FT_Gaseous.class)) {
            helper.fail("DIESEL was marked gaseous"); return;
        }
        if (HbmFluids.DIESEL.getTrait(FT_Flammable.class).getHeatEnergy() != 200_000L) {
            helper.fail("DIESEL no longer carries FT_Flammable(200,000)"); return;
        }
        FT_Combustible combustible = HbmFluids.DIESEL.getTrait(FT_Combustible.class);
        if (combustible.getGrade() != FuelGrade.HIGH || combustible.getCombustionEnergy() != 500_000L) {
            helper.fail("DIESEL no longer carries FT_Combustible(HIGH, 500,000)"); return;
        }
        FT_Polluting polluting = HbmFluids.DIESEL.getTrait(FT_Polluting.class);
        if (polluting.burnMap.size() != 1 || polluting.releaseMap.size() != 1
                || Math.abs(polluting.burnMap.get(PollutionType.SOOT) - 0.001F) > 1.0E-6F
                || Math.abs(polluting.releaseMap.get(PollutionType.POISON) - 0.00005F) > 1.0E-6F) {
            helper.fail("DIESEL does not carry the P_FUEL pollution maps"); return;
        }
        List<FluidContainer> containers = FluidContainerRegistry.getContainers(HbmFluids.DIESEL);
        if (containers.size() != 5) {
            helper.fail("DIESEL should have tank, lead tank, barrel, canister and red barrel containers, found " + containers.size()); return;
        }
        ItemStack canister = FluidContainerItem.create(ContainerRegistration.FLUID_CANISTER_FULL, HbmFluids.DIESEL);
        if (FluidContainerRegistry.getFluid(canister) != HbmFluids.DIESEL
                || FluidContainerRegistry.getAmount(canister) != ContainerRegistration.CANISTER_CAPACITY) {
            helper.fail("The DIESEL canister is not registered"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blockKeepsOriginalPropertiesAndLoot(GameTestHelper helper) {
        Block block = DieselRegistration.MACHINE_DIESEL.get();
        helper.setBlock(MACHINE, block);
        BlockPos absolute = helper.absolutePos(MACHINE);
        BlockState state = helper.getLevel().getBlockState(absolute);

        if (state.getDestroySpeed(helper.getLevel(), absolute) != 5.0F || block.getExplosionResistance() != 10.0F) {
            helper.fail("machine_diesel does not keep the original hardness 5 / resistance 10"); return;
        }
        if (!state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            helper.fail("machine_diesel is not tagged mineable with a pickaxe"); return;
        }
        if (!block.getLootTable().equals(DieselRegistration.id("blocks/machine_diesel"))) {
            helper.fail("machine_diesel does not use its own loot table"); return;
        }
        if (!block.getDescriptionId().equals("block.hbm.machine_diesel")) {
            helper.fail("machine_diesel does not use the block.hbm.machine_diesel key"); return;
        }
        if (!(DieselRegistration.MACHINE_DIESEL_ITEM.get() instanceof BlockItem item)
                || item.getBlock() != block) {
            helper.fail("machine_diesel has no BlockItem"); return;
        }
        if (!(helper.getBlockEntity(MACHINE) instanceof DieselEntity)) {
            helper.fail("machine_diesel did not create its block entity"); return;
        }
        List<ItemStack> drops = Block.getDrops(state, helper.getLevel(), absolute, null, null, new ItemStack(Items.IRON_PICKAXE));
        if (drops.size() != 1 || !drops.get(0).is(block.asItem()) || drops.get(0).getCount() != 1) {
            helper.fail("machine_diesel does not drop exactly one of itself"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void entityKeepsOriginalTankPowerAndPorts(GameTestHelper helper) {
        DieselEntity diesel = placeDiesel(helper, MACHINE);
        if (diesel == null) { helper.fail("Diesel block entity was not created"); return; }

        if (diesel.tank.getTankType() != HbmFluids.DIESEL || diesel.tank.getMaxFill() != 16_000
                || diesel.tank.getFill() != 0) {
            helper.fail("The diesel tank is not an empty 16,000 mB DIESEL tank"); return;
        }
        if (DieselEntity.maxPower != 50_000L || diesel.powerCap != 50_000L || diesel.getMaxPower() != 50_000L) {
            helper.fail("The diesel generator does not keep the original 50,000 HE buffer"); return;
        }
        if (diesel.getHEFromFuel() != 375L || !diesel.hasAcceptableFuel()) {
            helper.fail("An empty DIESEL tank does not report the original 375 HE/mB"); return;
        }
        if (diesel.getAllTanks().length != 1 || diesel.getReceivingTanks().length != 1
                || diesel.getReceivingTanks()[0] != diesel.tank || diesel.getSendingTanks().length != 3
                || diesel.getSendingTanks()[0] != diesel.getSmokeTanks()[0]
                || diesel.getSendingTanks()[1] != diesel.getSmokeTanks()[1]
                || diesel.getSendingTanks()[2] != diesel.getSmokeTanks()[2]) {
            helper.fail("The diesel tank is not the single receiving tank, or its three smoke buffers are not the sending tanks"); return;
        }
        List<DieselEntity.Port> ports = diesel.getPorts();
        if (ports.size() != 6) { helper.fail("Expected six ports, found " + ports.size()); return; }
        BlockPos absolute = helper.absolutePos(MACHINE);
        for (Direction side : Direction.values()) {
            if (!ports.contains(new DieselEntity.Port(absolute.relative(side), side))) {
                helper.fail("Missing the " + side + " port"); return;
            }
            if (!diesel.canConnect(HbmFluids.DIESEL, side) || diesel.canConnect(HbmFluids.WATER, side)) {
                helper.fail("Port filtering does not accept DIESEL on side " + side); return;
            }
        }
        if (!diesel.canPlaceItem(DieselEntity.SLOT_FUEL_IN,
                FluidContainerItem.create(ContainerRegistration.FLUID_TANK_FULL, HbmFluids.DIESEL))) {
            helper.fail("The fuel slot rejects a DIESEL container"); return;
        }
        if (diesel.canPlaceItem(DieselEntity.SLOT_FUEL_IN, new ItemStack(ContainerRegistration.FLUID_TANK_EMPTY))
                || diesel.canPlaceItem(DieselEntity.SLOT_BATTERY, new ItemStack(Items.REDSTONE))) {
            helper.fail("The fuel/battery slots accept invalid items"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void highFuelProducesExactly375HePerMb(GameTestHelper helper) {
        DieselEntity diesel = placeDiesel(helper, MACHINE);
        if (diesel == null) { helper.fail("Diesel block entity was not created"); return; }
        diesel.tank.setFill(1_000);
        diesel.isOn = true;

        for (int tick = 0; tick < 4; tick++) diesel.generate();
        if (diesel.tank.getFill() != 996 || diesel.power != 1_500L || !diesel.wasOn) {
            helper.fail("Four generating ticks used " + (1_000 - diesel.tank.getFill()) + " mB for " + diesel.power + " HE");
            return;
        }
        if (DieselEntity.getHEFromFuel(HbmFluids.DIESEL) != 375L) {
            helper.fail("DIESEL does not produce 500,000 / 1,000 * 0.75 = 375 HE/mB"); return;
        }
        for (int tick = 0; tick < 6; tick++) diesel.generate();
        if (diesel.tank.getFill() != 990 || diesel.power != 3_750L) {
            helper.fail("Ten generating ticks did not produce 3,750 HE from 10 mB: fill="
                    + diesel.tank.getFill() + " power=" + diesel.power); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fuelGradeTableMatchesOriginal(GameTestHelper helper) {
        if (DieselEntity.getHEFromGrade(FuelGrade.HIGH, 500_000L) != 375L
                || DieselEntity.getHEFromGrade(FuelGrade.MEDIUM, 300_000L) != 150L
                || DieselEntity.getHEFromGrade(FuelGrade.AERO, 1_250_000L) != 125L
                || DieselEntity.getHEFromGrade(FuelGrade.GAS, 500_000L) != 0L) {
            helper.fail("The MEDIUM/HIGH/AERO efficiency table or the GAS rejection changed"); return;
        }
        if (DieselEntity.getHEFromGrade(FuelGrade.LOW, 200_000L) != 0L) {
            helper.fail("LOW-grade fuel is not rejected"); return;
        }
        if (DieselEntity.fuelEfficiency.get(FuelGrade.MEDIUM) != 0.5D
                || DieselEntity.fuelEfficiency.get(FuelGrade.HIGH) != 0.75D
                || DieselEntity.fuelEfficiency.get(FuelGrade.AERO) != 0.1D
                || DieselEntity.fuelEfficiency.containsKey(FuelGrade.LOW)) {
            helper.fail("The original fuel efficiency map changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void offRedstoneEmptyAndUnsupportedFuelStopGeneration(GameTestHelper helper) {
        DieselEntity diesel = placeDiesel(helper, MACHINE);
        if (diesel == null) { helper.fail("Diesel block entity was not created"); return; }
        diesel.tank.setFill(100);

        diesel.isOn = false;
        diesel.generate();
        if (diesel.tank.getFill() != 100 || diesel.power != 0L || diesel.wasOn) {
            helper.fail("A switched-off generator consumed fuel"); return;
        }

        diesel.isOn = true;
        helper.setBlock(MACHINE.above(), Blocks.REDSTONE_BLOCK);
        diesel.generate();
        if (diesel.tank.getFill() != 100 || diesel.power != 0L || diesel.wasOn) {
            helper.fail("A redstone-powered generator consumed fuel"); return;
        }
        helper.getLevel().removeBlock(helper.absolutePos(MACHINE.above()), false);

        diesel.generate();
        if (diesel.tank.getFill() != 99 || diesel.power != 375L || !diesel.wasOn) {
            helper.fail("Removing the redstone signal did not restart generation"); return;
        }

        diesel.tank.setFill(0);
        diesel.power = 0L;
        diesel.wasOn = false;
        diesel.generate();
        if (diesel.power != 0L || diesel.tank.getFill() != 0 || diesel.wasOn) {
            helper.fail("An empty tank still generated power"); return;
        }

        diesel.tank.setTankType(HbmFluids.WATER);
        diesel.tank.setFill(100);
        diesel.isOn = true;
        diesel.power = 0L;
        diesel.wasOn = false;
        diesel.generate();
        if (diesel.tank.getFill() != 100 || diesel.power != 0L || diesel.wasOn) {
            helper.fail("An unsupported fuel was consumed"); return;
        }
        if (DieselEntity.getHEFromFuel(HbmFluids.WATER) != 0L
                || DieselEntity.getHEFromFuel(HbmFluids.OIL) != 0L) {
            helper.fail("A fluid without FT_Combustible reported usable energy"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void powerCapClampsAndWastesFuel(GameTestHelper helper) {
        DieselEntity diesel = placeDiesel(helper, MACHINE);
        if (diesel == null) { helper.fail("Diesel block entity was not created"); return; }
        diesel.tank.setFill(1_000);
        diesel.isOn = true;
        diesel.power = 49_900L;

        diesel.generate();
        if (diesel.power != 50_000L || diesel.tank.getFill() != 999) {
            helper.fail("The 50,000 HE cap did not clamp the first tick: power=" + diesel.power); return;
        }
        diesel.generate();
        if (diesel.power != 50_000L || diesel.tank.getFill() != 998) {
            helper.fail("A full buffer did not keep burning fuel: fill=" + diesel.tank.getFill()); return;
        }
        diesel.power = 25_000L;
        if (diesel.getPowerScaled(52) != 26L) {
            helper.fail("getPowerScaled does not match (power * i) / powerCap"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dieselFlowsThroughPortIntoReceiverTank(GameTestHelper helper) {
        FluidNodespace.clearAll();
        DieselEntity diesel = placeDiesel(helper, new BlockPos(0, 1, 1));
        if (diesel == null) { helper.fail("Diesel block entity was not created"); return; }

        BlockPos ductPos = new BlockPos(1, 1, 1);
        BlockPos providerPos = new BlockPos(2, 1, 1);
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(providerPos, FluidRegistration.FLUID_TEST_PROVIDER.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        FluidTestContent.ProviderEntity provider = (FluidTestContent.ProviderEntity) helper.getBlockEntity(providerPos);
        if (duct == null || provider == null) { helper.fail("Missing duct or provider"); return; }
        duct.setFluidType(HbmFluids.DIESEL);
        provider.tank.setTankType(HbmFluids.DIESEL);
        provider.tank.setFill(800);

        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        if (diesel.tank.getFill() != 800 || provider.tank.getFill() != 0) {
            helper.fail("DIESEL did not flow through the port into the generator: diesel="
                    + diesel.tank.getFill() + " provider=" + provider.tank.getFill()); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void powerFlowsThroughPortIntoPowerNet(GameTestHelper helper) {
        UniNodespace.clearAll();
        DieselEntity diesel = placeDiesel(helper, new BlockPos(0, 1, 1));
        if (diesel == null) { helper.fail("Diesel block entity was not created"); return; }
        diesel.power = 500L;

        BlockPos cablePos = new BlockPos(1, 1, 1);
        BlockPos receiverPos = new BlockPos(2, 1, 1);
        helper.setBlock(cablePos, EnergyRegistration.RED_CABLE.get());
        helper.setBlock(receiverPos, EnergyRegistration.POWER_TEST_RECEIVER.get());
        CableEntity cable = (CableEntity) helper.getBlockEntity(cablePos);
        PowerTestContent.ReceiverEntity receiver = (PowerTestContent.ReceiverEntity) helper.getBlockEntity(receiverPos);
        if (cable == null || receiver == null) { helper.fail("Missing cable or receiver"); return; }
        receiver.power = 0L;

        cable.tick(helper.getLevel());
        UniNodespace.tick(helper.getLevel());
        if (diesel.power != 0L || receiver.power != 500L) {
            helper.fail("Power did not flow through the port into the net: diesel=" + diesel.power
                    + " receiver=" + receiver.power); return;
        }
        if (cable.getNode() == null || cable.getNode().net.providerCount() != 1) {
            helper.fail("The port did not subscribe the generator as exactly one provider"); return;
        }
        UniNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void savesAndLoadsOriginalKeys(GameTestHelper helper) {
        DieselEntity diesel = placeDiesel(helper, MACHINE);
        if (diesel == null) { helper.fail("Diesel block entity was not created"); return; }
        diesel.power = 12_345L;
        diesel.powerCap = 40_000L;
        diesel.tank.setFill(1_234);
        diesel.isOn = true;
        diesel.setItem(DieselEntity.SLOT_FUEL_IN, new ItemStack(Items.REDSTONE, 7));

        CompoundTag saved = diesel.saveWithFullMetadata();
        if (saved.getLong("powerTime") != 12_345L || saved.getLong("powerCap") != 40_000L
                || saved.getInt("fuel") != 1_234 || saved.getInt("fuel_max") != 16_000
                || saved.getInt("fuel_type") != HbmFluids.DIESEL.getId() || !saved.getBoolean("isOn")) {
            helper.fail("Diesel NBT does not use the original isOn/powerTime/powerCap/fuel keys"); return;
        }

        DieselEntity loaded = new DieselEntity(BlockPos.ZERO, DieselRegistration.MACHINE_DIESEL.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.power != 12_345L || loaded.powerCap != 40_000L || loaded.tank.getTankType() != HbmFluids.DIESEL
                || loaded.tank.getFill() != 1_234 || loaded.tank.getMaxFill() != 16_000
                || !loaded.isOn || loaded.getItem(DieselEntity.SLOT_FUEL_IN).getCount() != 7) {
            helper.fail("Diesel data did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menuKeepsOriginalSlotsAndButton(GameTestHelper helper) {
        DieselEntity diesel = placeDiesel(helper, MACHINE);
        if (diesel == null) { helper.fail("Diesel block entity was not created"); return; }
        diesel.power = 12_345L;
        diesel.tank.setFill(4_321);

        Player player = helper.makeMockPlayer();
        BlockPos absolute = helper.absolutePos(MACHINE);
        player.setPos(absolute.getX() + 0.5D, absolute.getY() + 0.5D, absolute.getZ() + 0.5D);
        DieselMenu menu = (DieselMenu) diesel.createMenu(0, player.getInventory(), player);

        if (menu.slots.size() != 40) { helper.fail("Menu has " + menu.slots.size() + " slots instead of 40"); return; }
        int[][] expected = {{17, 17}, {17, 53}, {141, 71}, {35, 71}};
        for (int i = 0; i < expected.length; i++) {
            if (menu.slots.get(i).x != expected[i][0] || menu.slots.get(i).y != expected[i][1]) {
                helper.fail("Machine slot " + i + " is not at the original position"); return;
            }
        }
        if (menu.slots.get(4).x != 8 || menu.slots.get(4).y != 121 || menu.slots.get(31).y != 179) {
            helper.fail("Player inventory is not at the original 176 x 203 coordinates"); return;
        }
        if (menu.slots.get(1).mayPlace(new ItemStack(Items.BUCKET))) {
            helper.fail("The emptied-container slot accepts items"); return;
        }
        if (menu.slots.get(2).mayPlace(new ItemStack(Items.REDSTONE))) {
            helper.fail("The battery slot accepts a non-battery item"); return;
        }
        if (!menu.slots.get(2).mayPlace(new ItemStack(BatteryRegistration.BATTERY_POTATO.get()))) {
            helper.fail("The battery slot rejects a battery item"); return;
        }
        if (!menu.slots.get(3).mayPlace(ItemFluidIdentifier.create(HbmFluids.DIESEL, HbmFluids.WATER))) {
            helper.fail("The fluid identifier slot rejects identifiers"); return;
        }
        if (menu.power() != 12_345L || menu.powerCap() != 50_000L || menu.tankFill() != 4_321 || menu.tankCapacity() != 16_000
                || menu.tankTypeId() != HbmFluids.DIESEL.getId() || !menu.stillValid(player)) {
            helper.fail("Menu values do not match the block entity"); return;
        }
        if (!(diesel.getDisplayName().getContents() instanceof TranslatableContents title)
                || !title.getKey().equals("container.hbm.machineDiesel")) {
            helper.fail("The generator does not use the container.hbm.machineDiesel title"); return;
        }
        if (menu.isOn() || menu.wasOn()) { helper.fail("A fresh generator reports itself as running"); return; }

        if (!menu.clickMenuButton(player, DieselMenu.BUTTON_TOGGLE) || !diesel.isOn || !menu.isOn()) {
            helper.fail("The on/off button did not switch the generator on"); return;
        }
        diesel.tank.setFill(100);
        diesel.tick();
        if (!diesel.wasOn || !menu.wasOn() || diesel.power != 12_720L) {
            helper.fail("The running indicator or generating tick does not match"); return;
        }
        if (!menu.clickMenuButton(player, DieselMenu.BUTTON_TOGGLE) || diesel.isOn) {
            helper.fail("The on/off button did not switch the generator off again"); return;
        }
        if (menu.clickMenuButton(player, 99)) { helper.fail("An unknown menu button was accepted"); return; }

        menu.slots.get(4).set(ItemFluidIdentifier.create(HbmFluids.WATER, HbmFluids.DIESEL));
        menu.quickMoveStack(player, 4);
        if (!(menu.slots.get(3).getItem().getItem() instanceof ItemFluidIdentifier)) {
            helper.fail("Shift-clicking an identifier did not reach the identifier slot"); return;
        }
        menu.slots.get(4).set(FluidContainerItem.create(ContainerRegistration.FLUID_TANK_FULL, HbmFluids.DIESEL));
        menu.quickMoveStack(player, 4);
        if (!menu.slots.get(0).getItem().is(ContainerRegistration.FLUID_TANK_FULL)) {
            helper.fail("Shift-clicking a DIESEL container did not reach the fuel slot"); return;
        }
        helper.succeed();
    }

    private static DieselEntity placeDiesel(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, DieselRegistration.MACHINE_DIESEL.get());
        return helper.getBlockEntity(pos) instanceof DieselEntity diesel ? diesel : null;
    }
}
