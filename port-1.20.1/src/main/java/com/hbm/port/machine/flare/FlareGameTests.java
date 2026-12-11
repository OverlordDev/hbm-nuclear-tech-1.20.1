package com.hbm.port.machine.flare;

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
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.Arrays;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Contract tests for the flare stack: block values/loot/tag, the 3 x 12 x 3 multiblock and its four
 * ports, the exact burn/vent values and gates, the 100,000 HE provider through a real cable, the
 * 64,000 mB tank, NBT keys, and the original container slots/buttons.
 *
 * <p>The template is a 17 x 16 x 17 all-air structure with the core at relative y 2, so the twelve
 * layers of the tower fit. Ticks are driven directly on the block entity.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class FlareGameTests {
    private static final Direction FACING = Direction.NORTH;
    private static final BlockPos CORE = new BlockPos(8, 2, 8);

    @GameTest(template = "flare_layout")
    public static void blockKeepsOriginalPropertiesAndLoot(GameTestHelper helper) {
        BlockState flare = FlareRegistration.MACHINE_FLARE.get().defaultBlockState();
        BlockState part = FlareRegistration.MACHINE_FLARE_PART.get().defaultBlockState();

        if (flare.getBlock().defaultDestroyTime() != 5.0F || part.getBlock().defaultDestroyTime() != 5.0F) {
            helper.fail("The flare blocks do not keep the original hardness 5"); return;
        }
        if (flare.getBlock().getExplosionResistance() != 100.0F || part.getBlock().getExplosionResistance() != 100.0F) {
            helper.fail("The flare blocks do not keep the original resistance 100"); return;
        }
        if (!flare.is(BlockTags.MINEABLE_WITH_PICKAXE) || !part.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            helper.fail("The flare blocks are not in the pickaxe tag"); return;
        }
        if (!flare.getBlock().getLootTable().equals(FlareRegistration.id("blocks/machine_flare"))) {
            helper.fail("machine_flare does not use its own loot table"); return;
        }
        if (!flare.getBlock().getDescriptionId().equals("block.hbm.machine_flare")) {
            helper.fail("machine_flare does not use the block.hbm.machine_flare key"); return;
        }
        if (!(FlareRegistration.MACHINE_FLARE_ITEM.get() instanceof BlockItem item)
                || item.getBlock() != FlareRegistration.MACHINE_FLARE.get()) {
            helper.fail("machine_flare has no BlockItem"); return;
        }
        if (ForgeRegistries.ITEMS.containsKey(FlareRegistration.id("machine_flare_part"))) {
            helper.fail("The invisible shell got an item of its own"); return;
        }
        if (!Arrays.equals(FlareLayout.DIMENSIONS, new int[]{11, 0, 1, 1, 1, 1}) || FlareLayout.OFFSET != 1) {
            helper.fail("The flare dimensions/offset differ from the original"); return;
        }

        helper.setBlock(new BlockPos(1, 1, 1), FlareRegistration.MACHINE_FLARE.get());
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        List<ItemStack> drops = Block.getDrops(helper.getLevel().getBlockState(pos), helper.getLevel(), pos, null);
        if (drops.size() != 1 || !drops.get(0).is(FlareRegistration.MACHINE_FLARE_ITEM.get()) || drops.get(0).getCount() != 1) {
            helper.fail("machine_flare does not drop exactly one of itself"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "flare_layout")
    public static void buildsAndDismantlesMultiblock(GameTestHelper helper) {
        FlareEntity flare = buildFlare(helper, CORE, FACING);
        if (flare == null) { helper.fail("Flare core was not created"); return; }

        List<BlockPos> occupied = FlareLayout.occupiedPositions(CORE);
        if (occupied.size() != FlareLayout.VOLUME || occupied.size() != 108) {
            helper.fail("The flare volume is " + occupied.size() + " instead of 108"); return;
        }
        int portEntities = 0;
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(FlareRegistration.MACHINE_FLARE.get())) { helper.fail("Core block missing at " + pos); return; }
                continue;
            }
            if (!state.is(FlareRegistration.MACHINE_FLARE_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (!FlarePartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean shouldBePort = FlareLayout.isPort(CORE, pos);
            if (state.getValue(FlarePartBlock.PORT) != shouldBePort) { helper.fail("Wrong port flag at " + pos); return; }
            if (shouldBePort) {
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof FlarePartEntity part)
                        || part.getFluidCore() != flare) {
                    helper.fail("Port part at " + pos + " does not resolve to the flare core"); return;
                }
                portEntities++;
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port shell at " + pos + " carries a block entity"); return;
            }
        }
        if (portEntities != 4) { helper.fail("Expected four port entities, found " + portEntities); return; }

        List<FlareLayout.Port> ports = FlareLayout.ports(CORE);
        List<FlareLayout.Port> actual = flare.getPorts();
        for (int i = 0; i < 4; i++) {
            FlareLayout.Port expected = ports.get(i);
            FlareLayout.Port found = actual.get(i);
            if (!found.pos().equals(helper.absolutePos(expected.pos())) || found.side() != expected.side()) {
                helper.fail("getPorts entry " + i + " does not match the original position/direction"); return;
            }
        }
        if (!actual.get(0).pos().equals(helper.absolutePos(CORE.offset(1, 0, 0))) || actual.get(0).side() != Direction.EAST
                || !actual.get(3).pos().equals(helper.absolutePos(CORE.offset(0, 0, -1))) || actual.get(3).side() != Direction.NORTH) {
            helper.fail("The four ports are not the bottom-layer face centres"); return;
        }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE.above(5)), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }

        flare = buildFlare(helper, CORE, FACING);
        if (flare == null) { helper.fail("Flare core was not rebuilt"); return; }
        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "flare_layout")
    public static void noBurnWithoutValveOrIgnition(GameTestHelper helper) {
        FlareEntity flare = buildFlare(helper, CORE, FACING);
        if (flare == null) { helper.fail("Flare core was not created"); return; }
        flare.tank.setTankType(HbmFluids.GAS);
        flare.tank.setFill(10_000);

        flare.isOn = false;
        flare.doesBurn = false;
        for (int tick = 0; tick < 5; tick++) flare.tick();
        if (flare.tank.getFill() != 10_000 || flare.power != 0L || flare.fluidUsed != 0) {
            helper.fail("A closed valve still consumed or burned gas: fill=" + flare.tank.getFill()
                    + " power=" + flare.power + " used=" + flare.fluidUsed); return;
        }

        flare.isOn = true;
        flare.doesBurn = false;
        flare.tick();
        if (flare.tank.getFill() != 9_950 || flare.power != 0L || flare.fluidUsed != 50) {
            helper.fail("An unignited flare did not vent exactly 50 mB: fill=" + flare.tank.getFill()
                    + " power=" + flare.power + " used=" + flare.fluidUsed); return;
        }

        flare.isOn = false;
        flare.doesBurn = true;
        int before = flare.tank.getFill();
        flare.tick();
        if (flare.tank.getFill() != before || flare.power != 0L) {
            helper.fail("A closed valve burned with the ignition on"); return;
        }

        flare.isOn = true;
        flare.tick();
        if (flare.tank.getFill() != before - 10 || flare.power != 20L || flare.fluidUsed != 10 || flare.output != 20) {
            helper.fail("An ignited flare did not burn 10 mB for 20 HE: fill=" + flare.tank.getFill()
                    + " power=" + flare.power + " used=" + flare.fluidUsed + " output=" + flare.output); return;
        }
        helper.succeed();
    }

    @GameTest(template = "flare_layout")
    public static void gasBurnsAtOriginalPowerPerMillibucket(GameTestHelper helper) {
        FlareEntity flare = buildFlare(helper, CORE, FACING);
        if (flare == null) { helper.fail("Flare core was not created"); return; }
        flare.tank.setTankType(HbmFluids.GAS);
        flare.tank.setFill(64_000);
        flare.isOn = true;
        flare.doesBurn = true;

        for (int tick = 0; tick < 10; tick++) flare.tick();
        if (flare.tank.getFill() != 63_900) {
            helper.fail("Ten burn ticks used " + (64_000 - flare.tank.getFill()) + " mB instead of 100"); return;
        }
        if (flare.power != 200L || flare.output != 20) {
            helper.fail("GAS did not produce 2 HE/mB: power=" + flare.power + " output=" + flare.output); return;
        }
        if (HbmFluids.GAS.getTrait(com.hbm.port.api.fluid.trait.FT_Flammable.class).getHeatEnergy() != 10_000L) {
            helper.fail("GAS no longer carries FT_Flammable(10,000)"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "flare_layout")
    public static void nonFlammableFluidDoesNotBurn(GameTestHelper helper) {
        FlareEntity flare = buildFlare(helper, CORE, FACING);
        if (flare == null) { helper.fail("Flare core was not created"); return; }
        flare.isOn = true;
        flare.doesBurn = true;

        flare.tank.setTankType(HbmFluids.AIRBLAST);
        flare.tank.setFill(1_000);
        flare.tick();
        if (flare.tank.getFill() != 950 || flare.power != 0L || flare.fluidUsed != 50) {
            helper.fail("A non-flammable gas did not vent without producing power: fill=" + flare.tank.getFill()
                    + " power=" + flare.power + " used=" + flare.fluidUsed); return;
        }

        flare.tank.setTankType(HbmFluids.WATER);
        flare.tank.setFill(1_000);
        flare.tick();
        if (flare.tank.getFill() != 1_000 || flare.power != 0L || flare.fluidUsed != 0) {
            helper.fail("A non-flammable liquid was consumed by the flare"); return;
        }

        if (FlareEntity.isFlammable(HbmFluids.AIRBLAST) || FlareEntity.isFlammable(HbmFluids.WATER)
                || !FlareEntity.isGaseous(HbmFluids.AIRBLAST) || FlareEntity.isGaseous(HbmFluids.WATER)) {
            helper.fail("The flammable/gaseous trait checks do not match the fluid table"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "flare_layout")
    public static void tankCapacityAndBurnLimit(GameTestHelper helper) {
        FlareEntity flare = buildFlare(helper, CORE, FACING);
        if (flare == null) { helper.fail("Flare core was not created"); return; }
        if (flare.tank.getMaxFill() != 64_000 || flare.tank.getTankType() != HbmFluids.GAS) {
            helper.fail("The flare tank is not the original 64,000 mB GAS tank"); return;
        }
        flare.tank.setFill(70_000);
        if (flare.tank.getFill() != 64_000) { helper.fail("The tank did not cap at 64,000 mB"); return; }

        flare.tank.setFill(5);
        flare.power = 0L;
        flare.isOn = true;
        flare.doesBurn = true;
        flare.tick();
        if (flare.tank.getFill() != 0 || flare.power != 10L || flare.fluidUsed != 5) {
            helper.fail("A 5 mB tank did not burn completely for 10 HE: fill=" + flare.tank.getFill()
                    + " power=" + flare.power + " used=" + flare.fluidUsed); return;
        }

        flare.tank.setFill(64_000);
        flare.power = FlareEntity.MAX_POWER - 10L;
        flare.tick();
        if (flare.tank.getFill() != 63_990 || flare.power != FlareEntity.MAX_POWER) {
            helper.fail("The 100,000 HE buffer did not cap: fill=" + flare.tank.getFill() + " power=" + flare.power); return;
        }
        flare.tick();
        if (flare.tank.getFill() != 63_980 || flare.power != FlareEntity.MAX_POWER) {
            helper.fail("A full buffer did not keep burning and wasting gas"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "flare_layout")
    public static void energyFlowsThroughPortIntoPowerNet(GameTestHelper helper) {
        UniNodespace.clearAll();
        FlareEntity flare = buildFlare(helper, CORE, FACING);
        if (flare == null) { helper.fail("Flare core was not created"); return; }
        flare.power = 500L;

        FlareLayout.Port port = FlareLayout.ports(CORE).get(0);
        BlockPos cablePos = port.pos().relative(port.side());
        BlockPos receiverPos = cablePos.relative(port.side());
        helper.setBlock(cablePos, EnergyRegistration.RED_CABLE.get());
        helper.setBlock(receiverPos, EnergyRegistration.POWER_TEST_RECEIVER.get());
        CableEntity cable = (CableEntity) helper.getBlockEntity(cablePos);
        PowerTestContent.ReceiverEntity receiver = (PowerTestContent.ReceiverEntity) helper.getBlockEntity(receiverPos);
        if (cable == null || receiver == null) { helper.fail("Missing cable or receiver"); return; }
        receiver.power = 0L;

        cable.tick(helper.getLevel());
        UniNodespace.tick(helper.getLevel());
        if (flare.power != 0L || receiver.power != 500L) {
            helper.fail("Power did not flow through the port into the net: flare=" + flare.power
                    + " receiver=" + receiver.power); return;
        }
        if (cable.getNode() == null || cable.getNode().net.providerCount() != 1) {
            helper.fail("The port did not subscribe the flare as exactly one provider"); return;
        }
        UniNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "flare_layout")
    public static void gasFlowsThroughPortIntoReceiverTank(GameTestHelper helper) {
        FluidNodespace.clearAll();
        FlareEntity flare = buildFlare(helper, CORE, FACING);
        if (flare == null) { helper.fail("Flare core was not created"); return; }
        flare.tank.setTankType(HbmFluids.GAS);
        flare.tank.setFill(0);

        FlareLayout.Port port = FlareLayout.ports(CORE).get(1);
        BlockPos ductPos = port.pos().relative(port.side());
        BlockPos providerPos = ductPos.relative(port.side());
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(providerPos, FluidRegistration.FLUID_TEST_PROVIDER.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        FluidTestContent.ProviderEntity provider = (FluidTestContent.ProviderEntity) helper.getBlockEntity(providerPos);
        if (duct == null || provider == null) { helper.fail("Missing duct or provider"); return; }
        duct.setFluidType(HbmFluids.GAS);
        provider.tank.setTankType(HbmFluids.GAS);
        provider.tank.setFill(800);

        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        if (flare.tank.getFill() != 800 || provider.tank.getFill() != 0) {
            helper.fail("GAS did not flow through the port into the flare: flare=" + flare.tank.getFill()
                    + " provider=" + provider.tank.getFill()); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "flare_layout")
    public static void fluidIdentifierSlotSetsTankType(GameTestHelper helper) {
        FlareEntity flare = buildFlare(helper, CORE, FACING);
        if (flare == null) { helper.fail("Flare core was not created"); return; }
        flare.tank.setTankType(HbmFluids.GAS);
        flare.tank.setFill(1_000);
        flare.setItem(FlareEntity.SLOT_FLUID_ID, ItemFluidIdentifier.create(HbmFluids.AIRBLAST, HbmFluids.GAS));

        flare.tick();
        if (flare.tank.getTankType() != HbmFluids.AIRBLAST || flare.tank.getFill() != 0) {
            helper.fail("The fluid identifier slot did not change (and void) the tank type"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void savesAndLoadsOriginalKeys(GameTestHelper helper) {
        FlareEntity flare = new FlareEntity(BlockPos.ZERO, FlareRegistration.MACHINE_FLARE.get().defaultBlockState());
        flare.power = 123_456L;
        flare.tank.setFill(12_345);
        flare.isOn = true;
        flare.doesBurn = true;
        flare.setItem(0, new ItemStack(Items.REDSTONE, 7));

        CompoundTag saved = flare.saveWithFullMetadata();
        if (saved.getLong("powerTime") != 123_456L || saved.getInt("gas") != 12_345
                || saved.getInt("gas_max") != 64_000 || saved.getInt("gas_type") != HbmFluids.GAS.getId()
                || !saved.getBoolean("isOn") || !saved.getBoolean("doesBurn")) {
            helper.fail("Flare NBT does not use the original powerTime/gas/isOn/doesBurn keys"); return;
        }

        FlareEntity loaded = new FlareEntity(BlockPos.ZERO, FlareRegistration.MACHINE_FLARE.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.power != 123_456L || loaded.tank.getTankType() != HbmFluids.GAS
                || loaded.tank.getFill() != 12_345 || loaded.tank.getMaxFill() != 64_000
                || !loaded.isOn || !loaded.doesBurn || loaded.getItem(0).getCount() != 7) {
            helper.fail("Flare data did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "flare_layout")
    public static void menuKeepsOriginalSlotsAndButtons(GameTestHelper helper) {
        FlareEntity flare = buildFlare(helper, CORE, FACING);
        if (flare == null) { helper.fail("Flare core was not created"); return; }
        flare.power = 123_456L;
        flare.tank.setFill(54_321);

        Player player = helper.makeMockPlayer();
        BlockPos absoluteCore = helper.absolutePos(CORE);
        player.setPos(absoluteCore.getX() + 0.5D, absoluteCore.getY() + 0.5D, absoluteCore.getZ() + 0.5D);
        FlareMenu menu = (FlareMenu) flare.createMenu(0, player.getInventory(), player);

        if (menu.slots.size() != 42) { helper.fail("Menu has " + menu.slots.size() + " slots instead of 42"); return; }
        int[][] expected = {{143, 71}, {17, 17}, {17, 53}, {35, 71}, {80, 71}, {98, 71}};
        for (int i = 0; i < expected.length; i++) {
            if (menu.slots.get(i).x != expected[i][0] || menu.slots.get(i).y != expected[i][1]) {
                helper.fail("Slot " + i + " is not at the original position"); return;
            }
        }
        if (menu.slots.get(2).mayPlace(new ItemStack(Items.BUCKET))) {
            helper.fail("The fluid output slot accepts items"); return;
        }
        if (menu.slots.get(6).x != 8 || menu.slots.get(6).y != 121 || menu.slots.get(33).y != 179) {
            helper.fail("Player inventory is not at the original 176 x 203 coordinates"); return;
        }
        if (menu.power() != 123_456L || menu.tankFill() != 54_321 || !menu.stillValid(player)) {
            helper.fail("Menu values do not match the block entity"); return;
        }
        if (!(flare.getDisplayName().getContents() instanceof TranslatableContents title)
                || !title.getKey().equals("container.hbm.machineGasFlare")) {
            helper.fail("The flare does not use the container.hbm.machineGasFlare title"); return;
        }
        if (menu.isOn() || menu.doesBurn()) { helper.fail("A fresh flare reports an open valve or ignition"); return; }

        if (!menu.clickMenuButton(player, FlareMenu.BUTTON_VALVE) || !flare.isOn || !menu.isOn()) {
            helper.fail("The valve button did not open the flow valve"); return;
        }
        if (!menu.clickMenuButton(player, FlareMenu.BUTTON_VALVE) || flare.isOn) {
            helper.fail("The valve button did not close the flow valve again"); return;
        }
        if (!menu.clickMenuButton(player, FlareMenu.BUTTON_VALVE) || !flare.isOn) {
            helper.fail("The valve button did not reopen the flow valve"); return;
        }
        if (!menu.clickMenuButton(player, FlareMenu.BUTTON_IGNITION) || !flare.doesBurn || !menu.doesBurn()) {
            helper.fail("The ignition button did not switch the ignition on"); return;
        }
        if (!flare.isBurning() || !menu.burning()) {
            helper.fail("The GUI flame state does not match valve+ignition+fuel"); return;
        }
        if (menu.clickMenuButton(player, 99)) { helper.fail("An unknown menu button was accepted"); return; }

        menu.slots.get(6).set(new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()));
        menu.quickMoveStack(player, 6);
        if (!menu.slots.get(4).getItem().is(AssemblyRegistration.UPGRADE_SPEED_1.get())) {
            helper.fail("Shift-clicking an upgrade did not reach an upgrade slot"); return;
        }
        menu.slots.get(6).set(ItemFluidIdentifier.create(HbmFluids.WATER, HbmFluids.GAS));
        menu.quickMoveStack(player, 6);
        if (!(menu.slots.get(3).getItem().getItem() instanceof ItemFluidIdentifier)) {
            helper.fail("Shift-clicking an identifier did not reach the fluid identifier slot"); return;
        }
        menu.slots.get(6).set(new ItemStack(Items.REDSTONE));
        menu.quickMoveStack(player, 6);
        if (!menu.slots.get(1).getItem().is(Items.REDSTONE)) {
            helper.fail("Shift-clicking a container item did not reach the fluid input slot"); return;
        }
        helper.succeed();
    }

    private static FlareEntity buildFlare(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockPos anchor = core.relative(facing);
        BlockState state = FlareRegistration.MACHINE_FLARE.get().defaultBlockState().setValue(FlareBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((FlareBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed, helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof FlareEntity flare ? flare : null;
    }
}
