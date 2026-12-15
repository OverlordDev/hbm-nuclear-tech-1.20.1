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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the liquefactor/solidifier slice: the two multiblocks and their ports, the
 * ported recipes with exact amounts and energy, the stop conditions, NBT, both nodespace
 * connections and the original menus.
 *
 * <p>The template is the existing 17 x 16 x 17 all-air {@code oil_layout}. The core sits at
 * relative y 6, so the three-block tower and the ducts/cables above the top port fit. Ticks are
 * driven directly on the block entities so the 60-tick process is deterministic.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class LiquefactorGameTests {
    private static final Direction FACING = Direction.NORTH;
    private static final BlockPos CORE = new BlockPos(8, 6, 8);

    @GameTest(template = "oil_layout")
    public static void blocksKeepOriginalPropertiesAndLoot(GameTestHelper helper) {
        BlockState liquefactor = LiquefactorRegistration.MACHINE_LIQUEFACTOR.get().defaultBlockState();
        BlockState solidifier = LiquefactorRegistration.MACHINE_SOLIDIFIER.get().defaultBlockState();
        BlockState liquefactorPart = LiquefactorRegistration.MACHINE_LIQUEFACTOR_PART.get().defaultBlockState();
        BlockState solidifierPart = LiquefactorRegistration.MACHINE_SOLIDIFIER_PART.get().defaultBlockState();

        for (BlockState state : List.of(liquefactor, solidifier, liquefactorPart, solidifierPart)) {
            if (state.getBlock().defaultDestroyTime() != 10.0F || state.getBlock().getExplosionResistance() != 20.0F) {
                helper.fail("Machine block does not keep the original hardness 10 / resistance 20: " + state); return;
            }
            if (!state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail("Machine block is not in the pickaxe tag: " + state); return;
            }
        }
        if (!liquefactor.getBlock().getLootTable().equals(OilRegistration.id("blocks/machine_liquefactor"))
                || !solidifier.getBlock().getLootTable().equals(OilRegistration.id("blocks/machine_solidifier"))) {
            helper.fail("Machines do not use their own loot tables"); return;
        }
        if (!liquefactor.getBlock().getDescriptionId().equals("block.hbm.machine_liquefactor")
                || !solidifier.getBlock().getDescriptionId().equals("block.hbm.machine_solidifier")) {
            helper.fail("Machines do not use the block.hbm.* name keys"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void buildsAndDismantlesMultiblock(GameTestHelper helper) {
        if (!Arrays.equals(OilMachineLayout.DIMENSIONS, new int[]{3, 0, 1, 1, 1, 1}) || OilMachineLayout.OFFSET != 1) {
            helper.fail("The original dimensions/offset are not kept"); return;
        }
        if (OilMachineLayout.occupiedPositions(CORE).size() != 36) {
            helper.fail("Footprint is not the original 3 x 4 x 3"); return;
        }
        if (!OilMachineLayout.coreFromAnchor(CORE.relative(FACING), FACING).equals(CORE)) {
            helper.fail("The core is not one block behind the clicked anchor"); return;
        }

        List<OilMachineLayout.Port> literalPorts = List.of(
                new OilMachineLayout.Port(CORE.above(3), Direction.UP),
                new OilMachineLayout.Port(CORE, Direction.DOWN),
                new OilMachineLayout.Port(CORE.above().east(), Direction.EAST),
                new OilMachineLayout.Port(CORE.above().west(), Direction.WEST),
                new OilMachineLayout.Port(CORE.above().south(), Direction.SOUTH),
                new OilMachineLayout.Port(CORE.above().north(), Direction.NORTH));
        if (!OilMachineLayout.ports(CORE).equals(literalPorts)) {
            helper.fail("The six ports do not match TilePortShapes.liquefactor"); return;
        }

        LiquefactorEntity liquefactor = buildLiquefactor(helper, CORE, FACING);
        if (liquefactor == null) { helper.fail("Liquefactor core was not created"); return; }

        int portEntities = 0;
        for (BlockPos pos : OilMachineLayout.occupiedPositions(CORE)) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(LiquefactorRegistration.MACHINE_LIQUEFACTOR.get())) { helper.fail("Core block missing at " + pos); return; }
                continue;
            }
            if (!state.is(LiquefactorRegistration.MACHINE_LIQUEFACTOR_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (!OilMachinePartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean shouldBePort = OilMachineLayout.isPort(CORE, pos);
            if (state.getValue(OilMachinePartBlock.PORT) != shouldBePort) { helper.fail("Wrong port flag at " + pos); return; }
            if (shouldBePort) {
                if (!(helper.getBlockEntity(pos) instanceof LiquefactorPartEntity)) { helper.fail("Port part at " + pos + " has no proxy entity"); return; }
                portEntities++;
            } else if (helper.getBlockEntity(pos) != null) {
                helper.fail("Non-port part at " + pos + " carries a block entity"); return;
            }
        }
        if (portEntities != 5) { helper.fail("Expected five port proxy entities, found " + portEntities); return; }

        List<OilMachineLayout.Port> actual = liquefactor.getPorts();
        for (int i = 0; i < literalPorts.size(); i++) {
            OilMachineLayout.Port expected = literalPorts.get(i);
            OilMachineLayout.Port found = actual.get(i);
            if (!found.pos().equals(helper.absolutePos(expected.pos())) || found.side() != expected.side()) {
                helper.fail("getPorts entry " + i + " does not match the original position/direction"); return;
            }
        }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE.offset(1, 0, 0)), false);
        for (BlockPos pos : OilMachineLayout.occupiedPositions(CORE)) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }

        SolidifierEntity solidifier = buildSolidifier(helper, CORE, FACING);
        if (solidifier == null) { helper.fail("Solidifier core was not created"); return; }
        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : OilMachineLayout.occupiedPositions(CORE)) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void liquefiesSnowIntoExactWater(GameTestHelper helper) {
        LiquefactorEntity liquefactor = buildLiquefactor(helper, CORE, FACING);
        if (liquefactor == null) { helper.fail("Liquefactor core was not created"); return; }
        LiquefactionRecipe recipe = LiquefactionRecipes.find(helper.getLevel(), new ItemStack(Blocks.SNOW));
        if (recipe == null || recipe.fluid() != HbmFluids.WATER || recipe.amount() != 500) {
            helper.fail("The original snow -> 500 mB WATER recipe is not loaded"); return;
        }
        liquefactor.setItem(LiquefactorEntity.SLOT_INPUT, new ItemStack(Blocks.SNOW, 3));
        liquefactor.power = 100_000L;

        for (int tick = 0; tick < LiquefactorEntity.PROCESS_TIME_BASE - 1; tick++) liquefactor.tick();
        if (liquefactor.progress != LiquefactorEntity.PROCESS_TIME_BASE - 1 || liquefactor.tank.getFill() != 0) {
            helper.fail("The liquefactor finished before the 60 tick process time"); return;
        }
        if (liquefactor.processTime != 60 || liquefactor.usage != 250) {
            helper.fail("processTime/usage are not the original 60/250 without upgrades"); return;
        }
        if (liquefactor.power != 100_000L - 59L * 250L) {
            helper.fail("The liquefactor did not consume 250 HE per active tick: " + liquefactor.power); return;
        }

        liquefactor.tick();
        if (liquefactor.tank.getTankType() != HbmFluids.WATER || liquefactor.tank.getFill() != 500) {
            helper.fail("Liquefaction produced " + liquefactor.tank.getTankType() + " " + liquefactor.tank.getFill()
                    + " instead of 500 mB WATER"); return;
        }
        if (liquefactor.getItem(LiquefactorEntity.SLOT_INPUT).getCount() != 2 || liquefactor.progress != 0) {
            helper.fail("Liquefaction did not consume exactly one input or did not reset progress"); return;
        }
        if (liquefactor.power != 100_000L - 60L * 250L) {
            helper.fail("The completing tick did not consume 250 HE: " + liquefactor.power); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void insufficientPowerStopsLiquefaction(GameTestHelper helper) {
        LiquefactorEntity liquefactor = buildLiquefactor(helper, CORE, FACING);
        if (liquefactor == null) { helper.fail("Liquefactor core was not created"); return; }
        liquefactor.setItem(LiquefactorEntity.SLOT_INPUT, new ItemStack(Blocks.SNOW));
        liquefactor.power = 249L;

        for (int tick = 0; tick < 120; tick++) liquefactor.tick();
        if (liquefactor.power != 249L || liquefactor.tank.getFill() != 0 || liquefactor.progress != 0) {
            helper.fail("A liquefactor under 250 HE processed anyway"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void missingInputStopsLiquefaction(GameTestHelper helper) {
        LiquefactorEntity liquefactor = buildLiquefactor(helper, CORE, FACING);
        if (liquefactor == null) { helper.fail("Liquefactor core was not created"); return; }
        liquefactor.power = 10_000L;

        for (int tick = 0; tick < 120; tick++) liquefactor.tick();
        if (liquefactor.power != 10_000L || liquefactor.tank.getFill() != 0 || liquefactor.progress != 0) {
            helper.fail("A liquefactor without an input processed anyway"); return;
        }
        // COAL gained its COALOIL liquefaction entry in the pyrofluids1 slice; a stick has none.
        if (liquefactor.canPlaceItem(LiquefactorEntity.SLOT_INPUT, new ItemStack(Items.STICK))
                || !liquefactor.canPlaceItem(LiquefactorEntity.SLOT_INPUT, new ItemStack(Items.SNOWBALL))) {
            helper.fail("The input slot does not accept exactly the ported recipes"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void fullTankStopsLiquefaction(GameTestHelper helper) {
        LiquefactorEntity liquefactor = buildLiquefactor(helper, CORE, FACING);
        if (liquefactor == null) { helper.fail("Liquefactor core was not created"); return; }
        liquefactor.setItem(LiquefactorEntity.SLOT_INPUT, new ItemStack(Blocks.SNOW));
        liquefactor.power = 10_000L;
        liquefactor.tank.setTankType(HbmFluids.WATER);
        liquefactor.tank.setFill(liquefactor.tank.getMaxFill());

        for (int tick = 0; tick < 120; tick++) liquefactor.tick();
        if (liquefactor.power != 10_000L || liquefactor.tank.getFill() != 24_000 || liquefactor.progress != 0) {
            helper.fail("A liquefactor with a full tank processed anyway"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void solidifiesWaterIntoExactIce(GameTestHelper helper) {
        SolidifierEntity solidifier = buildSolidifier(helper, CORE, FACING);
        if (solidifier == null) { helper.fail("Solidifier core was not created"); return; }
        SolidificationRecipe recipe = SolidificationRecipes.find(helper.getLevel(), HbmFluids.WATER);
        if (recipe == null || recipe.amount() != 1000 || !recipe.output().is(Items.ICE)) {
            helper.fail("The original 1000 mB WATER -> ice recipe is not loaded"); return;
        }
        solidifier.tank.setTankType(HbmFluids.WATER);
        solidifier.tank.setFill(5_000);
        solidifier.power = 100_000L;

        for (int tick = 0; tick < SolidifierEntity.PROCESS_TIME_BASE; tick++) solidifier.tick();
        if (solidifier.tank.getFill() != 4_000) { helper.fail("Solidification consumed " + (5_000 - solidifier.tank.getFill()) + " instead of 1000 mB"); return; }
        if (!solidifier.getItem(SolidifierEntity.SLOT_OUTPUT).is(Items.ICE) || solidifier.getItem(SolidifierEntity.SLOT_OUTPUT).getCount() != 1) {
            helper.fail("Solidification did not produce exactly one ice"); return;
        }
        if (solidifier.power != 100_000L - 60L * 250L || solidifier.progress != 0) {
            helper.fail("Solidification did not consume 250 HE for 60 ticks: " + solidifier.power); return;
        }

        for (int tick = 0; tick < SolidifierEntity.PROCESS_TIME_BASE; tick++) solidifier.tick();
        if (solidifier.getItem(SolidifierEntity.SLOT_OUTPUT).getCount() != 2 || solidifier.tank.getFill() != 3_000) {
            helper.fail("A second solidification did not stack the output"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void solidifierStopsWithoutPowerFluidOrSpace(GameTestHelper helper) {
        SolidifierEntity solidifier = buildSolidifier(helper, CORE, FACING);
        if (solidifier == null) { helper.fail("Solidifier core was not created"); return; }
        solidifier.tank.setTankType(HbmFluids.WATER);
        solidifier.tank.setFill(5_000);

        solidifier.power = 249L;
        for (int tick = 0; tick < 120; tick++) solidifier.tick();
        if (solidifier.power != 249L || solidifier.tank.getFill() != 5_000 || solidifier.progress != 0) {
            helper.fail("A solidifier under 250 HE processed anyway"); return;
        }

        solidifier.power = 10_000L;
        solidifier.tank.setFill(999);
        for (int tick = 0; tick < 120; tick++) solidifier.tick();
        if (solidifier.tank.getFill() != 999 || solidifier.progress != 0) {
            helper.fail("A solidifier with 999 mB processed a 1000 mB recipe"); return;
        }

        solidifier.tank.setFill(5_000);
        solidifier.setItem(SolidifierEntity.SLOT_OUTPUT, new ItemStack(Items.ICE, 64));
        for (int tick = 0; tick < 120; tick++) solidifier.tick();
        if (solidifier.tank.getFill() != 5_000 || solidifier.getItem(SolidifierEntity.SLOT_OUTPUT).getCount() != 64) {
            helper.fail("A solidifier with a full output slot processed anyway"); return;
        }

        solidifier.setItem(SolidifierEntity.SLOT_OUTPUT, ItemStack.EMPTY);
        // HYDROGEN has no solidification entry in the original table (DIESEL gained its
        // solid-fuel entry in the pyrofluids1 slice, at 9,000 mB).
        solidifier.tank.setTankType(HbmFluids.HYDROGEN);
        solidifier.tank.setFill(5_000);
        for (int tick = 0; tick < 120; tick++) solidifier.tick();
        if (solidifier.tank.getFill() != 5_000 || solidifier.progress != 0) {
            helper.fail("A solidifier with a fluid that has no ported recipe processed anyway"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void savesAndLoadsOriginalKeys(GameTestHelper helper) {
        LiquefactorEntity liquefactor = new LiquefactorEntity(BlockPos.ZERO, LiquefactorRegistration.MACHINE_LIQUEFACTOR.get().defaultBlockState());
        liquefactor.power = 123_456L;
        liquefactor.progress = 17;
        liquefactor.tank.setTankType(HbmFluids.WATER);
        liquefactor.tank.setFill(12_345);
        liquefactor.setItem(LiquefactorEntity.SLOT_INPUT, new ItemStack(Items.SNOWBALL, 7));

        CompoundTag saved = liquefactor.saveWithFullMetadata();
        if (saved.getLong("power") != 123_456L || saved.getInt("progress") != 17
                || saved.getInt("tank") != 12_345 || saved.getInt("tank_max") != 24_000
                || saved.getInt("tank_type") != HbmFluids.WATER.getId()) {
            helper.fail("Liquefactor NBT does not use the original power/progress/tank keys"); return;
        }
        LiquefactorEntity loadedLiquefactor = new LiquefactorEntity(BlockPos.ZERO, LiquefactorRegistration.MACHINE_LIQUEFACTOR.get().defaultBlockState());
        loadedLiquefactor.load(saved);
        if (loadedLiquefactor.power != 123_456L || loadedLiquefactor.progress != 17
                || loadedLiquefactor.tank.getTankType() != HbmFluids.WATER || loadedLiquefactor.tank.getFill() != 12_345
                || loadedLiquefactor.getItem(LiquefactorEntity.SLOT_INPUT).getCount() != 7) {
            helper.fail("Liquefactor data did not survive save and reload"); return;
        }

        SolidifierEntity solidifier = new SolidifierEntity(BlockPos.ZERO, LiquefactorRegistration.MACHINE_SOLIDIFIER.get().defaultBlockState());
        solidifier.power = 654_321L;
        solidifier.progress = 42;
        solidifier.tank.setTankType(HbmFluids.OIL);
        solidifier.tank.setFill(4_321);
        solidifier.setItem(SolidifierEntity.SLOT_OUTPUT, new ItemStack(Items.ICE, 3));

        CompoundTag solidifierTag = solidifier.saveWithFullMetadata();
        SolidifierEntity loadedSolidifier = new SolidifierEntity(BlockPos.ZERO, LiquefactorRegistration.MACHINE_SOLIDIFIER.get().defaultBlockState());
        loadedSolidifier.load(solidifierTag);
        if (loadedSolidifier.power != 654_321L || loadedSolidifier.progress != 42
                || loadedSolidifier.tank.getTankType() != HbmFluids.OIL || loadedSolidifier.tank.getFill() != 4_321
                || !loadedSolidifier.getItem(SolidifierEntity.SLOT_OUTPUT).is(Items.ICE)
                || loadedSolidifier.getItem(SolidifierEntity.SLOT_OUTPUT).getCount() != 3) {
            helper.fail("Solidifier data did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void liquefactorSendsThroughTopPort(GameTestHelper helper) {
        FluidNodespace.clearAll();
        LiquefactorEntity liquefactor = buildLiquefactor(helper, CORE, FACING);
        if (liquefactor == null) { helper.fail("Liquefactor core was not created"); return; }
        liquefactor.tank.setTankType(HbmFluids.WATER);
        liquefactor.tank.setFill(5_000);

        OilMachineLayout.Port port = liquefactor.getPorts().get(0);
        BlockPos topPort = CORE.above(OilMachineLayout.HEIGHT);
        if (!port.pos().equals(helper.absolutePos(topPort))) { helper.fail("The first port is not the top centre cell"); return; }
        BlockPos ductPos = topPort.above();
        BlockPos barrelPos = ductPos.above();
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(barrelPos, BarrelRegistration.BARREL_STEEL.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        BarrelEntity barrel = (BarrelEntity) helper.getBlockEntity(barrelPos);
        if (duct == null || barrel == null) { helper.fail("Missing fluid duct or barrel"); return; }
        duct.setFluidType(HbmFluids.WATER);
        barrel.setTankType(HbmFluids.WATER);
        barrel.tank.setFill(0);

        if (!(helper.getBlockEntity(topPort) instanceof LiquefactorPartEntity part) || part.getFluidCore() != liquefactor) {
            helper.fail("The top port does not resolve to the liquefactor core"); return;
        }

        liquefactor.tick();
        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        liquefactor.tick();
        FluidNodespace.tick(helper.getLevel());
        if (barrel.tank.getFill() != 5_000 || liquefactor.tank.getFill() != 0) {
            helper.fail("WATER did not flow through the top port: barrel=" + barrel.tank.getFill()
                    + " liquefactor=" + liquefactor.tank.getFill()); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void solidifierReceivesThroughTopPort(GameTestHelper helper) {
        FluidNodespace.clearAll();
        SolidifierEntity solidifier = buildSolidifier(helper, CORE, FACING);
        if (solidifier == null) { helper.fail("Solidifier core was not created"); return; }
        solidifier.tank.setTankType(HbmFluids.WATER);

        OilMachineLayout.Port port = solidifier.getPorts().get(0);
        BlockPos topPort = CORE.above(OilMachineLayout.HEIGHT);
        if (!port.pos().equals(helper.absolutePos(topPort))) { helper.fail("The first port is not the top centre cell"); return; }
        BlockPos ductPos = topPort.above();
        BlockPos barrelPos = ductPos.above();
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(barrelPos, BarrelRegistration.BARREL_STEEL.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        BarrelEntity barrel = (BarrelEntity) helper.getBlockEntity(barrelPos);
        if (duct == null || barrel == null) { helper.fail("Missing fluid duct or barrel"); return; }
        duct.setFluidType(HbmFluids.WATER);
        barrel.setTankType(HbmFluids.WATER);
        barrel.setMode(BarrelEntity.MODE_BOTH);
        barrel.tank.setFill(5_000);

        if (!(helper.getBlockEntity(topPort) instanceof SolidifierPartEntity part) || part.getFluidCore() != solidifier) {
            helper.fail("The top port does not resolve to the solidifier core"); return;
        }

        solidifier.tick();
        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        solidifier.tick();
        FluidNodespace.tick(helper.getLevel());
        if (solidifier.tank.getFill() != 5_000 || barrel.tank.getFill() != 0) {
            helper.fail("WATER did not flow into the solidifier: solidifier=" + solidifier.tank.getFill()
                    + " barrel=" + barrel.tank.getFill()); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void portsAcceptPowerFromCables(GameTestHelper helper) {
        UniNodespace.clearAll();
        SolidifierEntity solidifier = buildSolidifier(helper, CORE, FACING);
        if (solidifier == null) { helper.fail("Solidifier core was not created"); return; }
        OilMachineLayout.Port port = solidifier.getPorts().get(0);
        BlockPos topPort = CORE.above(OilMachineLayout.HEIGHT);
        if (!port.pos().equals(helper.absolutePos(topPort))) { helper.fail("The first port is not the top centre cell"); return; }
        BlockPos cablePos = topPort.above();
        BlockPos sourcePos = cablePos.above();
        helper.setBlock(cablePos, EnergyRegistration.RED_CABLE.get());
        helper.setBlock(sourcePos, EnergyRegistration.POWER_TEST_PROVIDER.get());
        CableEntity cable = (CableEntity) helper.getBlockEntity(cablePos);
        PowerTestContent.ProviderEntity source = (PowerTestContent.ProviderEntity) helper.getBlockEntity(sourcePos);
        if (cable == null || source == null) { helper.fail("Missing power cable or test provider"); return; }
        source.power = 10_000L;
        solidifier.power = 0L;

        if (!(helper.getBlockEntity(topPort) instanceof SolidifierPartEntity part) || part.getEnergyHandler() != solidifier) {
            helper.fail("The top port does not resolve energy to the solidifier core"); return;
        }

        solidifier.tick();
        cable.tick(helper.getLevel());
        UniNodespace.tick(helper.getLevel());
        solidifier.tick();
        UniNodespace.tick(helper.getLevel());
        if (solidifier.power <= 0L || source.power >= 10_000L) {
            helper.fail("Power did not flow through the port: solidifier=" + solidifier.power + " source=" + source.power); return;
        }
        UniNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyPortedRecipesExist(GameTestHelper helper) {
        int liquefaction = 0;
        int solidification = 0;
        for (var recipe : helper.getLevel().getRecipeManager().getRecipes()) {
            if (recipe.getType() == LiquefactorRegistration.LIQUEFACTOR_TYPE.get()) liquefaction++;
            if (recipe.getType() == LiquefactorRegistration.SOLIDIFIER_TYPE.get()) solidification++;
        }
        if (liquefaction != 34) { helper.fail("Expected 34 liquefaction recipes, found " + liquefaction); return; }
        if (solidification != 47) { helper.fail("Expected 47 solidification recipes, found " + solidification); return; }

        // pyrofluids1 slice: COALOIL/LAVA/ENDERJUICE liquefaction and the solid-fuel
        // solidification entries are ported now; GAS solidification stays commented out
        // in the original table.
        if (LiquefactionRecipes.find(helper.getLevel(), new ItemStack(Items.COAL)) == null
                || LiquefactionRecipes.find(helper.getLevel(), new ItemStack(Items.ENDER_PEARL)) == null
                || LiquefactionRecipes.find(helper.getLevel(), new ItemStack(Blocks.NETHERRACK)) == null) {
            helper.fail("A pyrofluids1 liquefaction recipe (COALOIL/LAVA/ENDERJUICE) is missing"); return;
        }
        SolidificationRecipe dieselSolid = SolidificationRecipes.find(helper.getLevel(), HbmFluids.DIESEL);
        if (dieselSolid == null || dieselSolid.amount() != 9_000
                || SolidificationRecipes.find(helper.getLevel(), HbmFluids.GAS) != null
                || SolidificationRecipes.find(helper.getLevel(), HbmFluids.NONE) != null) {
            helper.fail("The DIESEL solid-fuel entry is missing, or a GAS/NONE solidification recipe was invented"); return;
        }
        LiquefactionRecipe snowball = LiquefactionRecipes.find(helper.getLevel(), new ItemStack(Items.SNOWBALL));
        LiquefactionRecipe ice = LiquefactionRecipes.find(helper.getLevel(), new ItemStack(Items.ICE));
        if (snowball == null || snowball.amount() != 125 || ice == null || ice.amount() != 1000) {
            helper.fail("The ported water recipes do not keep their original amounts"); return;
        }
        SolidificationRecipe oil = SolidificationRecipes.find(helper.getLevel(), HbmFluids.OIL);
        if (oil == null || oil.amount() != 200 || !oil.output().is(OilRegistration.OIL_TAR.get())) {
            helper.fail("The ported OIL -> oil_tar recipe does not keep its original amount"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menusKeepOriginalSlotsAndValues(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        LiquefactorEntity liquefactor = new LiquefactorEntity(BlockPos.ZERO, LiquefactorRegistration.MACHINE_LIQUEFACTOR.get().defaultBlockState());
        liquefactor.power = 123_456L;
        liquefactor.progress = 30;
        liquefactor.processTime = 60;
        liquefactor.usage = 250;
        liquefactor.tank.setTankType(HbmFluids.WATER);
        liquefactor.tank.setFill(24_000);
        LiquefactorMenu liquefactorMenu = (LiquefactorMenu) liquefactor.createMenu(0, player.getInventory(), player);

        if (liquefactorMenu.slots.size() != 40) { helper.fail("Liquefactor menu has " + liquefactorMenu.slots.size() + " slots instead of 40"); return; }
        int[][] liquefactorSlots = {{35, 54}, {134, 72}, {98, 36}, {98, 54}};
        for (int i = 0; i < liquefactorSlots.length; i++) {
            if (liquefactorMenu.slots.get(i).x != liquefactorSlots[i][0] || liquefactorMenu.slots.get(i).y != liquefactorSlots[i][1]) {
                helper.fail("Liquefactor slot " + i + " is not at the original position"); return;
            }
        }
        if (liquefactorMenu.slots.get(4).x != 8 || liquefactorMenu.slots.get(4).y != 122
                || liquefactorMenu.slots.get(39).y != 180) {
            helper.fail("Liquefactor player inventory is not at the original 176 x 204 coordinates"); return;
        }
        if (liquefactorMenu.power() != 123_456L || liquefactorMenu.progress() != 30 || liquefactorMenu.processTime() != 60
                || liquefactorMenu.usage() != 250 || liquefactorMenu.tankFill() != 24_000
                || liquefactorMenu.tankCapacity() != 24_000 || liquefactorMenu.tankTypeId() != HbmFluids.WATER.getId()) {
            helper.fail("Liquefactor menu values do not recombine to the original amounts"); return;
        }
        if (liquefactorMenu.slots.get(1).mayPlace(new ItemStack(Items.REDSTONE))
                || !liquefactorMenu.slots.get(2).mayPlace(new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()))) {
            helper.fail("Liquefactor slot validity differs from the original"); return;
        }
        liquefactorMenu.slots.get(4).set(new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()));
        liquefactorMenu.quickMoveStack(player, 4);
        if (!liquefactorMenu.slots.get(2).getItem().is(AssemblyRegistration.UPGRADE_SPEED_1.get())) {
            helper.fail("Shift-clicking a speed upgrade did not reach the upgrade slot"); return;
        }

        SolidifierEntity solidifier = new SolidifierEntity(BlockPos.ZERO, LiquefactorRegistration.MACHINE_SOLIDIFIER.get().defaultBlockState());
        solidifier.power = 654_321L;
        solidifier.progress = 12;
        solidifier.processTime = 60;
        solidifier.usage = 500;
        solidifier.tank.setTankType(HbmFluids.OIL);
        solidifier.tank.setFill(1_234);
        SolidifierMenu solidifierMenu = (SolidifierMenu) solidifier.createMenu(0, player.getInventory(), player);

        if (solidifierMenu.slots.size() != 41) { helper.fail("Solidifier menu has " + solidifierMenu.slots.size() + " slots instead of 41"); return; }
        int[][] solidifierSlots = {{71, 45}, {134, 72}, {98, 36}, {98, 54}, {71, 72}};
        for (int i = 0; i < solidifierSlots.length; i++) {
            if (solidifierMenu.slots.get(i).x != solidifierSlots[i][0] || solidifierMenu.slots.get(i).y != solidifierSlots[i][1]) {
                helper.fail("Solidifier slot " + i + " is not at the original position"); return;
            }
        }
        if (solidifierMenu.power() != 654_321L || solidifierMenu.progress() != 12 || solidifierMenu.processTime() != 60
                || solidifierMenu.usage() != 500 || solidifierMenu.tankFill() != 1_234
                || solidifierMenu.tankCapacity() != 24_000 || solidifierMenu.tankTypeId() != HbmFluids.OIL.getId()) {
            helper.fail("Solidifier menu values do not recombine to the original amounts"); return;
        }
        if (solidifierMenu.slots.get(0).mayPlace(new ItemStack(Items.ICE))) {
            helper.fail("The solidifier output slot accepts items"); return;
        }
        helper.succeed();
    }

    private static LiquefactorEntity buildLiquefactor(GameTestHelper helper, BlockPos core, Direction facing) {
        return build(helper, core, facing, LiquefactorRegistration.MACHINE_LIQUEFACTOR.get());
    }

    private static SolidifierEntity buildSolidifier(GameTestHelper helper, BlockPos core, Direction facing) {
        return build(helper, core, facing, LiquefactorRegistration.MACHINE_SOLIDIFIER.get());
    }

    @SuppressWarnings("unchecked")
    private static <T> T build(GameTestHelper helper, BlockPos core, Direction facing, Block block) {
        ServerLevel level = helper.getLevel();
        BlockPos anchor = core.relative(facing);
        BlockState state = block.defaultBlockState().setValue(OilMachineBlock.FACING, facing);
        level.setBlockAndUpdate(helper.absolutePos(anchor), state);
        ((OilMachineBlock) block).setPlacedBy(level, helper.absolutePos(anchor), state, helper.makeMockPlayer(), ItemStack.EMPTY);
        return (T) level.getBlockEntity(helper.absolutePos(core));
    }
}
