package com.hbm.port.machine.oil;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.energy.CableEntity;
import com.hbm.port.energy.EnergyRegistration;
import com.hbm.port.energy.PowerTestContent;
import com.hbm.port.energy.UniNodespace;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.storage.BarrelEntity;
import com.hbm.port.machine.storage.BarrelRegistration;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the oil slice: the three deposit blocks and their loot, the OIL/GAS fluid
 * values, the pumpjack multiblock/parts/ports, the drill scan and deposit rules, tank caps, NBT and
 * the shared oil-well menu.
 *
 * <p>The template is a 17 x 16 x 17 all-air structure. The core sits at relative y 6 so the
 * three-block tower fits and so the drill's scan reaches the deposit below; the original absolute
 * drill floor (world Y 5) is applied to the dimension's build floor, four blocks lower than the
 * test deposit. Ticks are driven directly on the block entity so the 25-tick interval is
 * deterministic.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class PumpjackGameTests {
    private static final Direction FACING = Direction.NORTH;
    private static final BlockPos CORE = new BlockPos(8, 6, 8);

    @GameTest(template = "oil_layout")
    public static void blocksKeepOriginalPropertiesAndLoot(GameTestHelper helper) {
        BlockState oil = OilRegistration.ORE_OIL.get().defaultBlockState();
        BlockState empty = OilRegistration.ORE_OIL_EMPTY.get().defaultBlockState();
        BlockState sand = OilRegistration.ORE_OIL_SAND.get().defaultBlockState();
        BlockState machine = OilRegistration.MACHINE_PUMPJACK.get().defaultBlockState();
        BlockState part = OilRegistration.MACHINE_PUMPJACK_PART.get().defaultBlockState();
        BlockState pipe = OilRegistration.OIL_PIPE.get().defaultBlockState();

        if (oil.getBlock().defaultDestroyTime() != 5.0F || empty.getBlock().defaultDestroyTime() != 5.0F
                || sand.getBlock().defaultDestroyTime() != 0.5F || machine.getBlock().defaultDestroyTime() != 5.0F
                || part.getBlock().defaultDestroyTime() != 5.0F || pipe.getBlock().defaultDestroyTime() != 5.0F) {
            helper.fail("Oil blocks do not keep the original hardness values"); return;
        }
        if (oil.getBlock().getExplosionResistance() != 10.0F || empty.getBlock().getExplosionResistance() != 10.0F
                || sand.getBlock().getExplosionResistance() != 1.0F || machine.getBlock().getExplosionResistance() != 20.0F
                || part.getBlock().getExplosionResistance() != 20.0F || pipe.getBlock().getExplosionResistance() != 10.0F) {
            helper.fail("Oil blocks do not keep the original blast resistance values"); return;
        }
        if (!oil.is(BlockTags.MINEABLE_WITH_PICKAXE) || !empty.is(BlockTags.MINEABLE_WITH_PICKAXE)
                || !sand.is(BlockTags.MINEABLE_WITH_PICKAXE) || !machine.is(BlockTags.MINEABLE_WITH_PICKAXE)
                || !part.is(BlockTags.MINEABLE_WITH_PICKAXE) || !pipe.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            helper.fail("Oil blocks are not all in the pickaxe tag"); return;
        }
        if (!(sand.getBlock() instanceof FallingBlock)) {
            helper.fail("ore_oil_sand is not a falling sand-like block"); return;
        }
        if (!oil.getBlock().getLootTable().equals(OilRegistration.id("blocks/ore_oil"))
                || !empty.getBlock().getLootTable().equals(OilRegistration.id("blocks/ore_oil_empty"))
                || !sand.getBlock().getLootTable().equals(OilRegistration.id("blocks/ore_oil_sand"))
                || !machine.getBlock().getLootTable().equals(OilRegistration.id("blocks/machine_pumpjack"))) {
            helper.fail("Oil blocks do not use their own loot tables"); return;
        }
        if (!oil.getBlock().getDescriptionId().equals("block.hbm.ore_oil")
                || !empty.getBlock().getDescriptionId().equals("block.hbm.ore_oil_empty")
                || !sand.getBlock().getDescriptionId().equals("block.hbm.ore_oil_sand")
                || !machine.getBlock().getDescriptionId().equals("block.hbm.machine_pumpjack")) {
            helper.fail("Oil blocks do not use the block.hbm.* name keys"); return;
        }

        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.setBlock(new BlockPos(1, 1, 1), OilRegistration.ORE_OIL.get());
        List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, null);
        if (drops.size() != 1 || !drops.get(0).is(OilRegistration.OIL_TAR.get()) || drops.get(0).getCount() != 1) {
            helper.fail("ore_oil does not drop exactly one crude oil tar"); return;
        }
        helper.setBlock(new BlockPos(2, 1, 1), OilRegistration.ORE_OIL_EMPTY.get());
        BlockPos emptyPos = helper.absolutePos(new BlockPos(2, 1, 1));
        List<ItemStack> emptyDrops = Block.getDrops(level.getBlockState(emptyPos), level, emptyPos, null);
        if (emptyDrops.size() != 1 || !emptyDrops.get(0).is(OilRegistration.ORE_OIL_EMPTY_ITEM.get())) {
            helper.fail("ore_oil_empty does not drop itself"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fluidsKeepOriginalValues(GameTestHelper helper) {
        if (HbmFluids.OIL.getId() != 6 || HbmFluids.GAS.getId() != 7) {
            helper.fail("OIL/GAS were not appended after the existing fluid ids"); return;
        }
        if (HbmFluids.OIL.getColor() != 0x020202 || HbmFluids.GAS.getColor() != 0xFFFEED
                || HbmFluids.OIL.getTemperature() != 20 || HbmFluids.GAS.getTemperature() != 20) {
            helper.fail("OIL/GAS colours or temperatures differ from the original"); return;
        }
        if (!HbmFluids.OIL.getUnlocalizedName().equals("hbmfluid.oil")
                || !HbmFluids.GAS.getUnlocalizedName().equals("hbmfluid.gas")) {
            helper.fail("OIL/GAS do not use the original hbmfluid.* keys"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void buildsAndDismantlesMultiblock(GameTestHelper helper) {
        int[][] originalDimensions = {
                {3, 0, 0, 0, 0, 6},
                {0, 0, -1, 1, -2, 4},
                {0, 0, 1, -1, -1, 5},
                {0, 0, -1, 1, 1, 1, 0, 0, -3},
                {0, 0, 1, -1, 2, 2, 0, 0, -3},
        };
        if (PumpjackLayout.ALL_DIMENSIONS.length != originalDimensions.length) {
            helper.fail("getAllDimensions does not have the original five entries"); return;
        }
        for (int i = 0; i < originalDimensions.length; i++) {
            if (!Arrays.equals(PumpjackLayout.ALL_DIMENSIONS[i], originalDimensions[i])) {
                helper.fail("getAllDimensions entry " + i + " differs from the original"); return;
            }
        }
        List<PumpjackLayout.Port> literalPorts = List.of(
                new PumpjackLayout.Port(new BlockPos(6, 6, 7), Direction.NORTH),
                new PumpjackLayout.Port(new BlockPos(6, 6, 9), Direction.SOUTH),
                new PumpjackLayout.Port(new BlockPos(4, 6, 7), Direction.NORTH),
                new PumpjackLayout.Port(new BlockPos(4, 6, 9), Direction.SOUTH));
        if (!PumpjackLayout.ports(CORE, FACING).equals(literalPorts)) {
            helper.fail("The four port positions/directions differ from getPorts"); return;
        }

        PumpjackEntity pumpjack = buildPumpjack(helper, CORE, FACING);
        if (pumpjack == null) { helper.fail("Pumpjack core was not created"); return; }

        List<BlockPos> occupied = PumpjackLayout.occupiedPositions(CORE, FACING);
        if (occupied.size() != 36) { helper.fail("Pumpjack footprint is " + occupied.size() + " instead of 36"); return; }

        List<PumpjackLayout.Port> ports = PumpjackLayout.ports(CORE, FACING);
        int portEntities = 0;
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(OilRegistration.MACHINE_PUMPJACK.get())) { helper.fail("Core block missing at " + pos); return; }
                continue;
            }
            if (!state.is(OilRegistration.MACHINE_PUMPJACK_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (!PumpjackPartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean shouldBePort = PumpjackLayout.isPort(CORE, FACING, pos);
            if (state.getValue(PumpjackPartBlock.PORT) != shouldBePort) { helper.fail("Wrong port flag at " + pos); return; }
            if (shouldBePort) {
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof PumpjackPartEntity part)) {
                    helper.fail("Port part at " + pos + " has no proxy entity"); return;
                }
                portEntities++;
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port part at " + pos + " carries a block entity"); return;
            }
        }
        if (portEntities != 4) { helper.fail("Expected four port entities, found " + portEntities); return; }

        List<PumpjackLayout.Port> actual = pumpjack.getPorts();
        BlockPos absoluteCore = helper.absolutePos(CORE);
        for (int i = 0; i < 4; i++) {
            PumpjackLayout.Port expected = ports.get(i);
            PumpjackLayout.Port found = actual.get(i);
            if (!found.pos().equals(helper.absolutePos(expected.pos())) || found.side() != expected.side()) {
                helper.fail("getPorts entry " + i + " does not match the original position/direction"); return;
            }
        }
        if (!actual.get(0).pos().equals(absoluteCore.relative(FACING.getCounterClockWise(), 2).relative(FACING))) {
            helper.fail("The first port is not two blocks sideways plus one in front"); return;
        }

        BlockPos shell = CORE.relative(FACING.getCounterClockWise(), 3);
        helper.getLevel().destroyBlock(helper.absolutePos(shell), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }

        pumpjack = buildPumpjack(helper, CORE, FACING);
        if (pumpjack == null) { helper.fail("Pumpjack core was not rebuilt"); return; }
        for (BlockPos pos : occupied) {
            BlockState rebuilt = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE) ? !rebuilt.is(OilRegistration.MACHINE_PUMPJACK.get())
                    : !rebuilt.is(OilRegistration.MACHINE_PUMPJACK_PART.get())) {
                helper.fail("The rebuild did not restore " + pos + ": " + rebuilt); return;
            }
        }
        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : occupied) {
            BlockState leftover = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (!leftover.isAir()) {
                helper.fail("Breaking the core left " + pos + " behind: " + leftover
                        + (leftover.getBlock() instanceof PumpjackPartBlock ? " core=" + PumpjackPartBlock.core(pos, leftover) : "")); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void drillsDepositAfterTwentyFiveTicks(GameTestHelper helper) {
        PumpjackEntity pumpjack = buildPumpjack(helper, CORE, FACING);
        if (pumpjack == null) { helper.fail("Pumpjack core was not created"); return; }
        helper.setBlock(CORE.below(), OilRegistration.ORE_OIL.get());
        pumpjack.power = 10_000L;

        for (int tick = 0; tick < PumpjackEntity.DELAY - 1; tick++) pumpjack.tick();
        if (pumpjack.tanks[0].getFill() != 0 || pumpjack.tanks[1].getFill() != 0) {
            helper.fail("The pumpjack produced oil before the 25-tick delay"); return;
        }
        if (pumpjack.power != 10_000L - (PumpjackEntity.DELAY - 1) * PumpjackEntity.POWER_CONSUMPTION) {
            helper.fail("The pumpjack did not consume 200 HE per active tick: " + pumpjack.power); return;
        }

        pumpjack.tick();
        if (pumpjack.tanks[0].getFill() != 750) { helper.fail("Deposit did not add 750 mB OIL: " + pumpjack.tanks[0].getFill()); return; }
        int gas = pumpjack.tanks[1].getFill();
        if (gas < 50 || gas > 250) { helper.fail("Deposit gas is outside 50..250 mB: " + gas); return; }
        if (pumpjack.power != 10_000L - PumpjackEntity.DELAY * PumpjackEntity.POWER_CONSUMPTION) {
            helper.fail("Drilling tick did not consume 200 HE: " + pumpjack.power); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void noPowerStopsDrilling(GameTestHelper helper) {
        PumpjackEntity pumpjack = buildPumpjack(helper, CORE, FACING);
        if (pumpjack == null) { helper.fail("Pumpjack core was not created"); return; }
        helper.setBlock(CORE.below(), OilRegistration.ORE_OIL.get());
        pumpjack.power = PumpjackEntity.POWER_CONSUMPTION - 1;

        for (int tick = 0; tick < 100; tick++) pumpjack.tick();
        if (pumpjack.power != PumpjackEntity.POWER_CONSUMPTION - 1L || pumpjack.tanks[0].getFill() != 0
                || pumpjack.tanks[1].getFill() != 0 || pumpjack.indicator != 2) {
            helper.fail("A pumpjack under 200 HE drilled anyway"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void bedrockBlocksTheDrill(GameTestHelper helper) {
        PumpjackEntity pumpjack = buildPumpjack(helper, CORE, FACING);
        if (pumpjack == null) { helper.fail("Pumpjack core was not created"); return; }
        helper.setBlock(CORE.below(), net.minecraft.world.level.block.Blocks.BEDROCK);
        pumpjack.power = 10_000L;

        pumpjack.tick();
        for (int tick = 0; tick < PumpjackEntity.DELAY - 1; tick++) pumpjack.tick();
        if (pumpjack.tanks[0].getFill() != 0 || pumpjack.tanks[1].getFill() != 0 || pumpjack.indicator != 2) {
            helper.fail("Bedrock did not stop the drill"); return;
        }
        if (!helper.getLevel().getBlockState(helper.absolutePos(CORE.below())).is(net.minecraft.world.level.block.Blocks.BEDROCK)) {
            helper.fail("The drill replaced bedrock"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void drillsShaftAndSkipsExistingPipes(GameTestHelper helper) {
        PumpjackEntity pumpjack = buildPumpjack(helper, CORE, FACING);
        if (pumpjack == null) { helper.fail("Pumpjack core was not created"); return; }
        helper.setBlock(CORE.below(3), OilRegistration.ORE_OIL.get());
        pumpjack.power = 50_000L;

        for (int operation = 0; operation < 2; operation++) {
            for (int tick = 0; tick < PumpjackEntity.DELAY; tick++) pumpjack.tick();
        }
        if (!helper.getLevel().getBlockState(helper.absolutePos(CORE.below())).is(OilRegistration.OIL_PIPE.get())) {
            helper.fail("The first drilled cell is not an oil pipe"); return;
        }
        if (!helper.getLevel().getBlockState(helper.absolutePos(CORE.below(2))).is(OilRegistration.OIL_PIPE.get())) {
            helper.fail("The second drilled cell is not an oil pipe"); return;
        }
        if (pumpjack.tanks[0].getFill() != 0) { helper.fail("A pipe was mistaken for a deposit"); return; }

        for (int tick = 0; tick < PumpjackEntity.DELAY; tick++) pumpjack.tick();
        if (pumpjack.tanks[0].getFill() != 750) {
            helper.fail("The drill did not reach the third cell deposit: " + pumpjack.tanks[0].getFill()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void tanksCapAtSixtyFourThousand(GameTestHelper helper) {
        PumpjackEntity pumpjack = buildPumpjack(helper, CORE, FACING);
        if (pumpjack == null) { helper.fail("Pumpjack core was not created"); return; }
        helper.setBlock(CORE.below(), OilRegistration.ORE_OIL.get());
        pumpjack.power = 10_000L;
        pumpjack.tanks[0].setFill(63_900);
        pumpjack.tanks[1].setFill(63_950);

        for (int tick = 0; tick < PumpjackEntity.DELAY; tick++) pumpjack.tick();
        if (pumpjack.tanks[0].getFill() != 64_000 || pumpjack.tanks[1].getFill() != 64_000) {
            helper.fail("Tanks did not cap at 64,000 mB: " + pumpjack.tanks[0].getFill() + "/" + pumpjack.tanks[1].getFill()); return;
        }

        pumpjack.tick();
        if (pumpjack.indicator != 2 || pumpjack.tanks[0].getFill() != 64_000) {
            helper.fail("A full pumpjack did not stop with indicator 2"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void depositTurnsIntoEmptyDeposit(GameTestHelper helper) {
        PumpjackEntity pumpjack = buildPumpjack(helper, CORE, FACING);
        if (pumpjack == null) { helper.fail("Pumpjack core was not created"); return; }
        helper.setBlock(CORE.below(), OilRegistration.ORE_OIL.get());
        BlockPos deposit = helper.absolutePos(CORE.below());

        if (PumpjackEntity.DRAIN_CHANCE != 0.025D) { helper.fail("Drain chance is not 2.5%"); return; }
        for (int attempt = 0; attempt < 5_000; attempt++) {
            pumpjack.tanks[0].setFill(0);
            pumpjack.tanks[1].setFill(0);
            pumpjack.onSuck(deposit);
        }
        if (!helper.getLevel().getBlockState(deposit).is(OilRegistration.ORE_OIL_EMPTY.get())) {
            helper.fail("5,000 drains never replaced ore_oil with ore_oil_empty"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void portsConnectThroughFluidNodespace(GameTestHelper helper) {
        FluidNodespace.clearAll();
        PumpjackEntity pumpjack = buildPumpjack(helper, CORE, FACING);
        if (pumpjack == null) { helper.fail("Pumpjack core was not created"); return; }
        pumpjack.tanks[0].setFill(5_000);

        PumpjackLayout.Port port = PumpjackLayout.ports(CORE, FACING).get(0);
        BlockPos ductPos = port.pos().relative(port.side());
        BlockPos barrelPos = ductPos.relative(port.side());
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(barrelPos, BarrelRegistration.BARREL_STEEL.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        BarrelEntity barrel = (BarrelEntity) helper.getBlockEntity(barrelPos);
        if (duct == null || barrel == null) { helper.fail("Missing oil duct or barrel"); return; }
        duct.setFluidType(HbmFluids.OIL);
        barrel.setTankType(HbmFluids.OIL);
        barrel.tank.setFill(0);

        if (!(helper.getBlockEntity(port.pos()) instanceof PumpjackPartEntity part) || part.getFluidCore() != pumpjack) {
            helper.fail("The port part does not resolve to the pumpjack core"); return;
        }

        pumpjack.tick();
        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        pumpjack.tick();
        FluidNodespace.tick(helper.getLevel());
        if (barrel.tank.getFill() != 5_000 || pumpjack.tanks[0].getFill() != 0) {
            helper.fail("OIL did not flow through the port: barrel=" + barrel.tank.getFill()
                    + " pumpjack=" + pumpjack.tanks[0].getFill()); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void portsAcceptPowerFromCables(GameTestHelper helper) {
        UniNodespace.clearAll();
        PumpjackEntity pumpjack = buildPumpjack(helper, CORE, FACING);
        if (pumpjack == null) { helper.fail("Pumpjack core was not created"); return; }

        PumpjackLayout.Port port = PumpjackLayout.ports(CORE, FACING).get(0);
        BlockPos cablePos = port.pos().relative(port.side());
        BlockPos sourcePos = cablePos.relative(port.side());
        helper.setBlock(cablePos, EnergyRegistration.RED_CABLE.get());
        helper.setBlock(sourcePos, EnergyRegistration.POWER_TEST_PROVIDER.get());
        CableEntity cable = (CableEntity) helper.getBlockEntity(cablePos);
        PowerTestContent.ProviderEntity source = (PowerTestContent.ProviderEntity) helper.getBlockEntity(sourcePos);
        if (cable == null || source == null) { helper.fail("Missing power cable or source"); return; }
        source.power = 10_000L;
        pumpjack.power = 0;

        pumpjack.tick();
        cable.tick(helper.getLevel());
        UniNodespace.tick(helper.getLevel());
        pumpjack.tick();
        UniNodespace.tick(helper.getLevel());
        if (pumpjack.power <= 0 || source.power >= 10_000L) {
            helper.fail("Power did not flow through the port into the pumpjack: pumpjack=" + pumpjack.power
                    + " source=" + source.power); return;
        }
        UniNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void savesAndLoadsOriginalKeys(GameTestHelper helper) {
        PumpjackEntity pumpjack = new PumpjackEntity(BlockPos.ZERO, OilRegistration.MACHINE_PUMPJACK.get().defaultBlockState());
        pumpjack.power = 123_456L;
        pumpjack.tanks[0].setFill(12_345);
        pumpjack.tanks[1].setFill(54_321);
        pumpjack.setItem(0, new ItemStack(Items.REDSTONE, 7));

        CompoundTag saved = pumpjack.saveWithFullMetadata();
        if (saved.getLong("power") != 123_456L || saved.getInt("t0") != 12_345
                || saved.getInt("t0_max") != 64_000 || saved.getInt("t0_type") != HbmFluids.OIL.getId()
                || saved.getInt("t1") != 54_321 || saved.getInt("t1_max") != 64_000
                || saved.getInt("t1_type") != HbmFluids.GAS.getId()) {
            helper.fail("Pumpjack NBT does not use the original power/t0/t1 keys"); return;
        }
        if (saved.contains("indicator")) { helper.fail("Pumpjack saved the non-original indicator key"); return; }

        PumpjackEntity loaded = new PumpjackEntity(BlockPos.ZERO, OilRegistration.MACHINE_PUMPJACK.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.power != 123_456L || loaded.tanks[0].getTankType() != HbmFluids.OIL
                || loaded.tanks[0].getFill() != 12_345 || loaded.tanks[1].getTankType() != HbmFluids.GAS
                || loaded.tanks[1].getFill() != 54_321 || loaded.getItem(0).getCount() != 7) {
            helper.fail("Pumpjack data did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menuKeepsOriginalSlotsAndValues(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        PumpjackEntity pumpjack = new PumpjackEntity(BlockPos.ZERO, OilRegistration.MACHINE_PUMPJACK.get().defaultBlockState());
        pumpjack.power = 123_456L;
        pumpjack.tanks[0].setFill(64_000);
        pumpjack.tanks[1].setFill(54_321);
        PumpjackMenu menu = (PumpjackMenu) pumpjack.createMenu(0, player.getInventory(), player);

        if (menu.slots.size() != 43) { helper.fail("Menu has " + menu.slots.size() + " slots instead of 43"); return; }
        int[][] expected = {{8, 58}, {94, 22}, {94, 58}, {130, 22}, {130, 58}, {156, 36}, {156, 54}};
        for (int i = 0; i < expected.length; i++) {
            if (menu.slots.get(i).x != expected[i][0] || menu.slots.get(i).y != expected[i][1]) {
                helper.fail("Slot " + i + " is not at the original position"); return;
            }
        }
        if (menu.slots.get(2).mayPlace(new ItemStack(Items.BUCKET)) || menu.slots.get(4).mayPlace(new ItemStack(Items.BUCKET))) {
            helper.fail("The two output slots accept items"); return;
        }
        if (menu.slots.get(7).x != 12 || menu.slots.get(7).y != 108 || menu.slots.get(34).y != 166) {
            helper.fail("Player inventory is not at the original 184 x 190 coordinates"); return;
        }
        if (menu.power() != 123_456L || menu.oilFill() != 64_000 || menu.gasFill() != 54_321
                || menu.oilCapacity() != 64_000 || menu.gasCapacity() != 64_000) {
            helper.fail("Menu split values do not recombine to the original amounts"); return;
        }

        menu.slots.get(7).set(new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()));
        menu.quickMoveStack(player, 7);
        if (!menu.slots.get(5).getItem().is(AssemblyRegistration.UPGRADE_SPEED_1.get())) {
            helper.fail("Shift-clicking an upgrade did not reach the upgrade slot"); return;
        }
        helper.succeed();
    }

    private static PumpjackEntity buildPumpjack(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockState state = OilRegistration.MACHINE_PUMPJACK.get().defaultBlockState().setValue(PumpjackBlock.FACING, facing);
        BlockPos absolute = helper.absolutePos(core);
        helper.getLevel().setBlockAndUpdate(absolute, state);
        BlockState placed = helper.getLevel().getBlockState(absolute);
        ((PumpjackBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), absolute, placed, helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(absolute) instanceof PumpjackEntity pumpjack ? pumpjack : null;
    }
}
