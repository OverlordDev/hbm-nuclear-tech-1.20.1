package com.hbm.port.machine.oil;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FT_Combustible;
import com.hbm.port.api.fluid.trait.FT_Combustible.FuelGrade;
import com.hbm.port.api.fluid.trait.FT_Coolable;
import com.hbm.port.api.fluid.trait.FT_Coolable.CoolingType;
import com.hbm.port.api.fluid.trait.FT_Flammable;
import com.hbm.port.api.fluid.trait.FT_Heatable;
import com.hbm.port.api.fluid.trait.FT_Heatable.HeatingStep;
import com.hbm.port.api.fluid.trait.FT_Polluting;
import com.hbm.port.api.fluid.trait.FluidTrait;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Gaseous;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Liquid;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Viscous;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.energy.CableEntity;
import com.hbm.port.energy.EnergyRegistration;
import com.hbm.port.energy.PowerTestContent;
import com.hbm.port.energy.UniNodespace;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.machine.storage.BarrelEntity;
import com.hbm.port.machine.storage.BarrelRegistration;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the oil refinery slice: the five fraction fluid values, the multiblock
 * footprint/ports/dismantling, the {@code hbm:refinery} recipe and its 50/25/15/10 fractions, the
 * per-tick 100 mB / 5 HE conversion and its stops, the original NBT keys, both port networks and
 * the 13-slot menu.
 *
 * <p>The template is the 17 x 16 x 17 all-air {@code oil_layout}. The core sits at relative y 6 so
 * the nine-block tower fits. Ticks are driven directly on the block entity so the one-operation-per-
 * tick behaviour is deterministic.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class RefineryGameTests {
    private static final Direction FACING = Direction.NORTH;
    private static final BlockPos CORE = new BlockPos(8, 6, 8);

    @GameTest(template = "oil_layout")
    public static void blocksKeepOriginalPropertiesAndLoot(GameTestHelper helper) {
        BlockState machine = RefineryRegistration.MACHINE_REFINERY.get().defaultBlockState();
        BlockState part = RefineryRegistration.MACHINE_REFINERY_PART.get().defaultBlockState();

        if (machine.getBlock().defaultDestroyTime() != 5.0F || part.getBlock().defaultDestroyTime() != 5.0F) {
            helper.fail("Refinery blocks do not keep the original hardness 5"); return;
        }
        if (machine.getBlock().getExplosionResistance() != 20.0F || part.getBlock().getExplosionResistance() != 20.0F) {
            helper.fail("Refinery blocks do not keep the original blast resistance 20"); return;
        }
        if (!machine.is(BlockTags.MINEABLE_WITH_PICKAXE) || !part.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
            helper.fail("Refinery blocks are not in the pickaxe tag"); return;
        }
        if (!machine.getBlock().getLootTable().equals(RefineryRegistration.MACHINE_REFINERY.get().getLootTable())) {
            helper.fail("machine_refinery does not use its own loot table"); return;
        }
        if (!part.getBlock().getLootTable().equals(BuiltInLootTables.EMPTY)) {
            helper.fail("The invisible part carries a loot table"); return;
        }
        if (!machine.getBlock().getDescriptionId().equals("block.hbm.machine_refinery")) {
            helper.fail("The refinery does not use the block.hbm.machine_refinery key"); return;
        }

        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.setBlock(new BlockPos(1, 1, 1), RefineryRegistration.MACHINE_REFINERY.get());
        List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, null);
        if (drops.size() != 1 || !drops.get(0).is(RefineryRegistration.MACHINE_REFINERY_ITEM.get())) {
            helper.fail("machine_refinery does not drop itself exactly once"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fractionsKeepOriginalValues(GameTestHelper helper) {
        if (HbmFluids.HOTOIL.getId() != 9 || HbmFluids.HEAVYOIL.getId() != 10 || HbmFluids.NAPHTHA.getId() != 11
                || HbmFluids.LIGHTOIL.getId() != 12 || HbmFluids.PETROLEUM.getId() != 13) {
            helper.fail("The five fractions were not appended after the existing fluid ids"); return;
        }
        if (HbmFluids.HOTOIL.getColor() != 0x300900 || HbmFluids.HEAVYOIL.getColor() != 0x141312
                || HbmFluids.NAPHTHA.getColor() != 0x595744 || HbmFluids.LIGHTOIL.getColor() != 0x8C7451
                || HbmFluids.PETROLEUM.getColor() != 0x7CB7C9) {
            helper.fail("Fraction colours differ from the original table"); return;
        }
        if (HbmFluids.HOTOIL.getTemperature() != 350 || HbmFluids.HEAVYOIL.getTemperature() != 20
                || HbmFluids.NAPHTHA.getTemperature() != 20 || HbmFluids.LIGHTOIL.getTemperature() != 20
                || HbmFluids.PETROLEUM.getTemperature() != 20) {
            helper.fail("Fraction temperatures differ from the original table"); return;
        }
        if (!HbmFluids.HOTOIL.getUnlocalizedName().equals("hbmfluid.hotoil")
                || !HbmFluids.PETROLEUM.getUnlocalizedName().equals("hbmfluid.petroleum")) {
            helper.fail("Fractions do not use the original hbmfluid.* keys"); return;
        }

        expectTraitSet(helper, HbmFluids.HOTOIL, FT_Liquid.class, FT_Viscous.class, FT_Polluting.class, FT_Coolable.class);
        expectTraitSet(helper, HbmFluids.HEAVYOIL, FT_Flammable.class, FT_Combustible.class, FT_Liquid.class, FT_Viscous.class, FT_Polluting.class);
        expectTraitSet(helper, HbmFluids.NAPHTHA, FT_Flammable.class, FT_Combustible.class, FT_Liquid.class, FT_Viscous.class, FT_Polluting.class);
        expectTraitSet(helper, HbmFluids.LIGHTOIL, FT_Flammable.class, FT_Combustible.class, FT_Liquid.class, FT_Polluting.class);
        expectTraitSet(helper, HbmFluids.PETROLEUM, FT_Flammable.class, FT_Gaseous.class, FT_Polluting.class);

        expectFlammable(helper, HbmFluids.HEAVYOIL, 50_000L);
        expectFlammable(helper, HbmFluids.NAPHTHA, 125_000L);
        expectFlammable(helper, HbmFluids.LIGHTOIL, 200_000L);
        expectFlammable(helper, HbmFluids.PETROLEUM, 25_000L);
        expectCombustible(helper, HbmFluids.HEAVYOIL, FuelGrade.LOW, 25_000L);
        expectCombustible(helper, HbmFluids.NAPHTHA, FuelGrade.MEDIUM, 200_000L);
        expectCombustible(helper, HbmFluids.LIGHTOIL, FuelGrade.MEDIUM, 500_000L);

        expectPollution(helper, HbmFluids.HOTOIL, 0.004F);
        expectPollution(helper, HbmFluids.HEAVYOIL, 0.004F);
        expectPollution(helper, HbmFluids.NAPHTHA, 0.001F);
        expectPollution(helper, HbmFluids.LIGHTOIL, 0.001F);
        expectPollution(helper, HbmFluids.PETROLEUM, 0.0002F);

        FT_Coolable hot = HbmFluids.HOTOIL.getTrait(FT_Coolable.class);
        if (hot.coolsTo != HbmFluids.OIL || hot.amountReq != 1 || hot.amountProduced != 1 || hot.heatEnergy != 10
                || Double.compare(hot.getEfficiency(CoolingType.HEATEXCHANGER), 1.0D) != 0
                || Double.compare(hot.getEfficiency(CoolingType.TURBINE), 0.0D) != 0) {
            helper.fail("HOTOIL does not keep the original OIL cooling step"); return;
        }

        FT_Heatable oil = HbmFluids.OIL.getTrait(FT_Heatable.class);
        HeatingStep step = oil.getFirstStep();
        if (step == null || step.typeProduced != HbmFluids.HOTOIL || step.heatReq != 10
                || step.amountReq != 1 || step.amountProduced != 1) {
            helper.fail("OIL does not heat into HOTOIL with the original 10 TU step"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void buildsAndDismantlesMultiblock(GameTestHelper helper) {
        if (!Arrays.equals(RefineryLayout.DIMENSIONS, new int[]{8, 0, 1, 1, 1, 1}) || RefineryLayout.OFFSET != 1) {
            helper.fail("The refinery dimensions or placement offset differ from MachineRefinery"); return;
        }
        List<BlockPos> occupied = RefineryLayout.occupiedPositions(CORE);
        if (occupied.size() != 81) { helper.fail("The refinery footprint is " + occupied.size() + " instead of 81"); return; }

        List<RefineryLayout.Port> literalPorts = List.of(
                new RefineryLayout.Port(CORE.offset(-1, 0, -1), Direction.WEST),
                new RefineryLayout.Port(CORE.offset(-1, 0, -1), Direction.NORTH),
                new RefineryLayout.Port(CORE.offset(1, 0, -1), Direction.EAST),
                new RefineryLayout.Port(CORE.offset(1, 0, -1), Direction.NORTH),
                new RefineryLayout.Port(CORE.offset(1, 0, 1), Direction.EAST),
                new RefineryLayout.Port(CORE.offset(1, 0, 1), Direction.SOUTH),
                new RefineryLayout.Port(CORE.offset(-1, 0, 1), Direction.WEST),
                new RefineryLayout.Port(CORE.offset(-1, 0, 1), Direction.SOUTH));
        if (!RefineryLayout.ports(CORE).equals(literalPorts)) {
            helper.fail("The eight port definitions differ from TilePortShapes.refinery"); return;
        }
        if (RefineryLayout.portPositions(CORE).size() != 4) { helper.fail("The ports do not share four cells"); return; }

        RefineryEntity refinery = build(helper, CORE, FACING);
        if (refinery == null) { helper.fail("Refinery core was not created at " + CORE); return; }

        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(RefineryRegistration.MACHINE_REFINERY.get())) { helper.fail("Core block missing at " + pos); return; }
                continue;
            }
            if (!state.is(RefineryRegistration.MACHINE_REFINERY_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (!RefineryPartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean shouldBePort = RefineryLayout.isPortOffset(pos.getX() - CORE.getX() + 1, pos.getY() - CORE.getY(), pos.getZ() - CORE.getZ() + 1);
            if (state.getValue(RefineryPartBlock.PORT) != shouldBePort) { helper.fail("Wrong port flag at " + pos); return; }
            if (shouldBePort) {
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof RefineryPartEntity part)) {
                    helper.fail("Port part at " + pos + " has no proxy entity"); return;
                }
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port part at " + pos + " carries a block entity"); return;
            }
        }

        List<RefineryLayout.Port> actual = refinery.getPorts();
        if (actual.size() != 8) { helper.fail("getPorts returned " + actual.size() + " entries"); return; }
        for (int i = 0; i < 8; i++) {
            RefineryLayout.Port expected = literalPorts.get(i);
            RefineryLayout.Port found = actual.get(i);
            if (!found.pos().equals(helper.absolutePos(expected.pos())) || found.side() != expected.side()) {
                helper.fail("getPorts entry " + i + " does not match the original position/direction"); return;
            }
        }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE.above()), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }

        refinery = build(helper, CORE, FACING);
        if (refinery == null) { helper.fail("Refinery core was not rebuilt"); return; }
        for (BlockPos pos : occupied) {
            BlockState rebuilt = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE) ? !rebuilt.is(RefineryRegistration.MACHINE_REFINERY.get())
                    : !rebuilt.is(RefineryRegistration.MACHINE_REFINERY_PART.get())) {
                helper.fail("The rebuild did not restore " + pos + ": " + rebuilt); return;
            }
        }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void refineryRecipeKeepsOriginalFractions(GameTestHelper helper) {
        RefineryRecipe recipe = RefineryRecipes.find(helper.getLevel(), HbmFluids.HOTOIL);
        if (recipe == null) { helper.fail("No hbm:refinery recipe for HOTOIL was loaded"); return; }
        if (recipe.input() != HbmFluids.HOTOIL || recipe.inputAmount() != 100) {
            helper.fail("The recipe input is not 100 mB HOTOIL"); return;
        }
        HbmFluid[] expectedFluids = {HbmFluids.HEAVYOIL, HbmFluids.NAPHTHA, HbmFluids.LIGHTOIL, HbmFluids.PETROLEUM};
        int[] expectedAmounts = {50, 25, 15, 10};
        for (int i = 0; i < 4; i++) {
            if (recipe.output(i).fluid() != expectedFluids[i] || recipe.output(i).amount() != expectedAmounts[i]) {
                helper.fail("Fraction " + i + " is not the original " + expectedAmounts[i] + "% " + expectedFluids[i]); return;
            }
        }
        if (!recipe.solid().is(HbmPort.SULFUR.get()) || recipe.solid().getCount() != 1) {
            helper.fail("The recipe solid output is not one sulfur"); return;
        }
        if (RefineryRecipes.find(helper.getLevel(), HbmFluids.OIL) != null) {
            helper.fail("A refinery recipe was invented for OIL; the original only refines HOTOIL"); return;
        }
        ResourceLocation typeId = net.minecraft.core.registries.BuiltInRegistries.RECIPE_TYPE.getKey(RefineryRegistration.REFINERY_TYPE.get());
        if (typeId == null || !typeId.equals(new ResourceLocation(HbmPort.MOD_ID, "refinery"))) {
            helper.fail("The recipe type is not registered as hbm:refinery"); return;
        }
        if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, "refinery/hotoil_to_fractions")).isEmpty()) {
            helper.fail("The ported refinery recipe is not in the recipe manager"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void hotOilRefinesIntoFractions(GameTestHelper helper) {
        RefineryEntity refinery = build(helper, CORE, FACING);
        if (refinery == null) { helper.fail("Refinery core was not created"); return; }
        refinery.tanks[0].setFill(1_000);
        refinery.power = RefineryEntity.MAX_POWER;

        refinery.tick();
        if (refinery.tanks[0].getFill() != 900 || refinery.power != 995L || !refinery.isOn) {
            helper.fail("One operation did not consume 100 mB and 5 HE: input=" + refinery.tanks[0].getFill()
                    + " power=" + refinery.power + " on=" + refinery.isOn); return;
        }
        expectFractions(helper, refinery, 50, 25, 15, 10);

        for (int tick = 0; tick < 9; tick++) refinery.tick();
        if (refinery.tanks[0].getFill() != 0 || refinery.power != 950L) {
            helper.fail("1000 mB HOTOIL did not take ten operations: input=" + refinery.tanks[0].getFill()
                    + " power=" + refinery.power); return;
        }
        expectFractions(helper, refinery, 500, 250, 150, 100);

        if (refinery.sulfur != 0 || !refinery.getItem(RefineryEntity.SLOT_SULFUR_OUT).is(HbmPort.SULFUR.get())) {
            helper.fail("Ten operations did not produce one sulfur in slot 11: sulfur=" + refinery.sulfur
                    + " slot=" + refinery.getItem(RefineryEntity.SLOT_SULFUR_OUT)); return;
        }

        refinery.tick();
        if (refinery.power != 950L || refinery.getItem(RefineryEntity.SLOT_SULFUR_OUT).getCount() != 1) {
            helper.fail("An empty input tank still consumed power or produced sulfur"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void plainOilDoesNotRefine(GameTestHelper helper) {
        RefineryEntity refinery = build(helper, CORE, FACING);
        if (refinery == null) { helper.fail("Refinery core was not created"); return; }
        refinery.tanks[0].setTankType(HbmFluids.OIL);
        refinery.tanks[0].setFill(1_000);
        refinery.power = RefineryEntity.MAX_POWER;

        refinery.tick();
        if (refinery.tanks[0].getFill() != 1_000 || refinery.power != RefineryEntity.MAX_POWER || refinery.isOn) {
            helper.fail("The refinery consumed plain OIL, which has no original recipe"); return;
        }
        for (int i = 1; i < refinery.tanks.length; i++) {
            if (refinery.tanks[i].getTankType() != HbmFluids.NONE || refinery.tanks[i].getFill() != 0) {
                helper.fail("Output tank " + i + " was not reset to NONE"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void insufficientPowerStopsRefining(GameTestHelper helper) {
        RefineryEntity refinery = build(helper, CORE, FACING);
        if (refinery == null) { helper.fail("Refinery core was not created"); return; }
        refinery.tanks[0].setFill(1_000);
        refinery.power = RefineryEntity.POWER_PER_OPERATION - 1;

        for (int tick = 0; tick < 10; tick++) refinery.tick();
        if (refinery.tanks[0].getFill() != 1_000 || refinery.power != RefineryEntity.POWER_PER_OPERATION - 1
                || refinery.tanks[1].getFill() != 0 || refinery.isOn) {
            helper.fail("A refinery under 5 HE refined anyway: input=" + refinery.tanks[0].getFill()
                    + " power=" + refinery.power + " heavy=" + refinery.tanks[1].getFill()); return;
        }

        refinery.power = RefineryEntity.POWER_PER_OPERATION;
        refinery.tick();
        if (refinery.power != 0 || refinery.tanks[1].getFill() != 50) {
            helper.fail("Exactly 5 HE did not run one operation: power=" + refinery.power
                    + " heavy=" + refinery.tanks[1].getFill()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void insufficientInputStopsRefining(GameTestHelper helper) {
        RefineryEntity refinery = build(helper, CORE, FACING);
        if (refinery == null) { helper.fail("Refinery core was not created"); return; }
        refinery.tanks[0].setFill(99);
        refinery.power = RefineryEntity.MAX_POWER;

        refinery.tick();
        if (refinery.tanks[0].getFill() != 99 || refinery.power != RefineryEntity.MAX_POWER || refinery.isOn) {
            helper.fail("99 mB was enough for an operation"); return;
        }

        refinery.tanks[0].setFill(100);
        refinery.tick();
        if (refinery.tanks[0].getFill() != 0 || refinery.power != 995L) {
            helper.fail("100 mB did not run exactly one operation: input=" + refinery.tanks[0].getFill()
                    + " power=" + refinery.power); return;
        }
        expectFractions(helper, refinery, 50, 25, 15, 10);
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void fullOutputStopsRefining(GameTestHelper helper) {
        RefineryEntity refinery = build(helper, CORE, FACING);
        if (refinery == null) { helper.fail("Refinery core was not created"); return; }
        refinery.tanks[0].setFill(1_000);
        refinery.power = RefineryEntity.MAX_POWER;
        refinery.tanks[1].setFill(23_990);

        refinery.tick();
        if (refinery.tanks[0].getFill() != 1_000 || refinery.power != RefineryEntity.MAX_POWER || refinery.isOn) {
            helper.fail("A full heavy oil tank did not stop the operation"); return;
        }

        refinery.tanks[1].setFill(23_950);
        refinery.tick();
        if (refinery.tanks[0].getFill() != 900 || refinery.tanks[1].getFill() != 24_000) {
            helper.fail("The operation did not run once the output had room: input=" + refinery.tanks[0].getFill()
                    + " heavy=" + refinery.tanks[1].getFill()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void savesAndLoadsOriginalKeys(GameTestHelper helper) {
        RefineryEntity refinery = new RefineryEntity(BlockPos.ZERO, RefineryRegistration.MACHINE_REFINERY.get().defaultBlockState());
        refinery.power = 123L;
        refinery.sulfur = 7;
        refinery.tanks[0].setFill(12_345);
        refinery.tanks[1].setFill(1_111);
        refinery.tanks[2].setFill(2_222);
        refinery.tanks[3].setFill(3_333);
        refinery.tanks[4].setFill(4_444);
        refinery.setItem(RefineryEntity.SLOT_HEAVY_IN, new ItemStack(Items.BUCKET, 3));

        CompoundTag saved = refinery.saveWithFullMetadata();
        if (saved.getLong("power") != 123L || saved.getInt("sulfur") != 7) {
            helper.fail("The refinery NBT does not use the original power/sulfur keys"); return;
        }
        String[] prefixes = {"input", "heavy", "naphtha", "light", "petroleum"};
        int[] max = {64_000, 24_000, 24_000, 24_000, 24_000};
        HbmFluid[] types = {HbmFluids.HOTOIL, HbmFluids.HEAVYOIL, HbmFluids.NAPHTHA, HbmFluids.LIGHTOIL, HbmFluids.PETROLEUM};
        int[] fills = {12_345, 1_111, 2_222, 3_333, 4_444};
        for (int i = 0; i < prefixes.length; i++) {
            if (saved.getInt(prefixes[i]) != fills[i] || saved.getInt(prefixes[i] + "_max") != max[i]
                    || saved.getInt(prefixes[i] + "_type") != types[i].getId()) {
                helper.fail("Tank " + i + " does not use the original " + prefixes[i] + " NBT keys"); return;
            }
        }
        if (!saved.contains("exploded") || !saved.contains("onFire")
                || saved.getBoolean("exploded") || saved.getBoolean("onFire")) {
            helper.fail("The refinery does not write its exploded/onFire keys (false before any explosion)"); return;
        }

        RefineryEntity loaded = new RefineryEntity(BlockPos.ZERO, RefineryRegistration.MACHINE_REFINERY.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.power != 123L || loaded.sulfur != 7 || loaded.getItem(RefineryEntity.SLOT_HEAVY_IN).getCount() != 3) {
            helper.fail("Power, sulfur or items did not survive save and reload"); return;
        }
        for (int i = 0; i < prefixes.length; i++) {
            if (loaded.tanks[i].getTankType() != types[i] || loaded.tanks[i].getFill() != fills[i]
                    || loaded.tanks[i].getMaxFill() != max[i]) {
                helper.fail("Tank " + i + " did not survive save and reload"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void portsConnectThroughFluidNodespace(GameTestHelper helper) {
        FluidNodespace.clearAll();
        RefineryEntity refinery = build(helper, CORE, FACING);
        if (refinery == null) { helper.fail("Refinery core was not created"); return; }
        refinery.tanks[1].setFill(5_000);

        RefineryLayout.Port port = RefineryLayout.ports(CORE).get(2);
        BlockPos ductPos = port.pos().relative(port.side());
        BlockPos barrelPos = ductPos.relative(port.side());
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(barrelPos, BarrelRegistration.BARREL_STEEL.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        BarrelEntity barrel = (BarrelEntity) helper.getBlockEntity(barrelPos);
        if (duct == null || barrel == null) { helper.fail("Missing oil duct or barrel"); return; }
        duct.setFluidType(HbmFluids.HEAVYOIL);
        barrel.setTankType(HbmFluids.HEAVYOIL);
        barrel.tank.setFill(0);

        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(port.pos())) instanceof RefineryPartEntity part)
                || part.getFluidCore() != refinery) {
            helper.fail("The port part does not resolve to the refinery core"); return;
        }

        refinery.tick();
        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        refinery.tick();
        FluidNodespace.tick(helper.getLevel());
        if (barrel.tank.getFill() != 5_000 || refinery.tanks[1].getFill() != 0) {
            helper.fail("HEAVYOIL did not flow through the port: barrel=" + barrel.tank.getFill()
                    + " refinery=" + refinery.tanks[1].getFill()); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void portsAcceptPowerFromCables(GameTestHelper helper) {
        UniNodespace.clearAll();
        RefineryEntity refinery = build(helper, CORE, FACING);
        if (refinery == null) { helper.fail("Refinery core was not created"); return; }

        RefineryLayout.Port port = RefineryLayout.ports(CORE).get(0);
        BlockPos cablePos = port.pos().relative(port.side());
        BlockPos sourcePos = cablePos.relative(port.side());
        helper.setBlock(cablePos, EnergyRegistration.RED_CABLE.get());
        helper.setBlock(sourcePos, EnergyRegistration.POWER_TEST_PROVIDER.get());
        CableEntity cable = (CableEntity) helper.getBlockEntity(cablePos);
        PowerTestContent.ProviderEntity source = (PowerTestContent.ProviderEntity) helper.getBlockEntity(sourcePos);
        if (cable == null || source == null) { helper.fail("Missing power cable or source"); return; }
        source.power = 10_000L;
        refinery.power = 0;

        refinery.tick();
        cable.tick(helper.getLevel());
        UniNodespace.tick(helper.getLevel());
        refinery.tick();
        UniNodespace.tick(helper.getLevel());
        if (refinery.power != RefineryEntity.MAX_POWER || source.power != 10_000L - RefineryEntity.MAX_POWER) {
            helper.fail("Power did not flow through the port up to the 1000 HE ceiling: refinery=" + refinery.power
                    + " source=" + source.power); return;
        }
        UniNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menuKeepsOriginalSlotsAndValues(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        RefineryEntity refinery = new RefineryEntity(BlockPos.ZERO, RefineryRegistration.MACHINE_REFINERY.get().defaultBlockState());
        refinery.power = 900L;
        refinery.tanks[0].setFill(64_000);
        refinery.tanks[1].setFill(12_345);
        refinery.tanks[2].setFill(23_999);
        refinery.tanks[3].setFill(1);
        refinery.tanks[4].setFill(24_000);
        RefineryMenu menu = (RefineryMenu) refinery.createMenu(0, player.getInventory(), player);

        if (menu.slots.size() != 49) { helper.fail("Menu has " + menu.slots.size() + " slots instead of 49"); return; }
        int[][] expected = {{158, 108}, {12, 90}, {12, 108}, {64, 90}, {64, 108}, {82, 90}, {82, 108},
                {100, 90}, {100, 108}, {118, 90}, {118, 108}, {38, 90}, {38, 108}};
        for (int i = 0; i < expected.length; i++) {
            if (menu.slots.get(i).x != expected[i][0] || menu.slots.get(i).y != expected[i][1]) {
                helper.fail("Machine slot " + i + " is at " + menu.slots.get(i).x + "/" + menu.slots.get(i).y
                        + " instead of " + expected[i][0] + "/" + expected[i][1]); return;
            }
        }
        int[] takeOnly = {2, 4, 6, 8, 10, 11};
        for (int slot : takeOnly) {
            if (menu.slots.get(slot).mayPlace(new ItemStack(Items.BUCKET))) {
                helper.fail("Take-only slot " + slot + " accepts items"); return;
            }
        }
        int[] plain = {0, 1, 3, 5, 7, 9, 12};
        for (int slot : plain) {
            if (!menu.slots.get(slot).mayPlace(new ItemStack(Items.BUCKET))) {
                helper.fail("Plain slot " + slot + " rejects items"); return;
            }
        }
        if (menu.slots.get(13).x != 11 || menu.slots.get(13).y != 158 || menu.slots.get(40).x != 11 || menu.slots.get(40).y != 216) {
            helper.fail("Player inventory is not at the original 182 x 240 coordinates"); return;
        }
        if (menu.power() != 900L || menu.tankFill(0) != 64_000 || menu.tankFill(1) != 12_345
                || menu.tankFill(2) != 23_999 || menu.tankFill(3) != 1 || menu.tankFill(4) != 24_000) {
            helper.fail("Menu split values do not recombine to the original amounts"); return;
        }
        if (menu.tankCapacity(0) != 64_000 || menu.tankCapacity(1) != 24_000 || menu.tankCapacity(4) != 24_000) {
            helper.fail("Menu tank capacities differ from the original 64000/24000"); return;
        }
        for (int i = 0; i < 5; i++) {
            if (menu.tankTypeId(i) != refinery.tanks[i].getTankType().getId()) {
                helper.fail("Menu tank type " + i + " is not the tank's fluid id"); return;
            }
        }

        menu.slots.get(13).set(new ItemStack(Items.REDSTONE, 5));
        menu.quickMoveStack(player, 13);
        if (!menu.slots.get(0).getItem().is(Items.REDSTONE) || menu.slots.get(0).getItem().getCount() != 5) {
            helper.fail("Shift-clicking the player inventory did not reach the battery slot"); return;
        }
        helper.succeed();
    }

    private static void expectFractions(GameTestHelper helper, RefineryEntity refinery, int heavy, int naphtha, int light, int petroleum) {
        if (refinery.tanks[1].getFill() != heavy || refinery.tanks[2].getFill() != naphtha
                || refinery.tanks[3].getFill() != light || refinery.tanks[4].getFill() != petroleum) {
            helper.fail("Fractions are " + refinery.tanks[1].getFill() + "/" + refinery.tanks[2].getFill()
                    + "/" + refinery.tanks[3].getFill() + "/" + refinery.tanks[4].getFill()
                    + " instead of " + heavy + "/" + naphtha + "/" + light + "/" + petroleum);
        }
    }

    @SafeVarargs
    private static void expectTraitSet(GameTestHelper helper, HbmFluid fluid, Class<? extends FluidTrait>... classes) {
        List<Class<? extends FluidTrait>> expected = Arrays.asList(classes);
        if (fluid.getTraits().size() != expected.size()) {
            helper.fail(fluid.getName() + " has " + fluid.getTraits().size() + " traits, expected " + expected); return;
        }
        for (Class<? extends FluidTrait> clazz : classes) {
            if (!fluid.hasTrait(clazz)) {
                helper.fail(fluid.getName() + " is missing " + clazz.getSimpleName()); return;
            }
        }
    }

    private static void expectFlammable(GameTestHelper helper, HbmFluid fluid, long energy) {
        FT_Flammable trait = fluid.getTrait(FT_Flammable.class);
        if (trait == null || trait.getHeatEnergy() != energy) {
            helper.fail(fluid.getName() + " flammable energy is not " + energy); return;
        }
    }

    private static void expectCombustible(GameTestHelper helper, HbmFluid fluid, FuelGrade grade, long energy) {
        FT_Combustible trait = fluid.getTrait(FT_Combustible.class);
        if (trait == null || trait.getGrade() != grade || trait.getCombustionEnergy() != energy) {
            helper.fail(fluid.getName() + " combustible value is not " + grade + "/" + energy); return;
        }
    }

    private static void expectPollution(GameTestHelper helper, HbmFluid fluid, float soot) {
        FT_Polluting trait = fluid.getTrait(FT_Polluting.class);
        if (trait == null) { helper.fail(fluid.getName() + " has no pollution trait"); return; }
        Float burn = trait.burnMap.get(PollutionType.SOOT);
        Float release = trait.releaseMap.get(PollutionType.POISON);
        if (burn == null || Float.compare(burn, soot) != 0 || release == null || Float.compare(release, 0.00005F) != 0) {
            helper.fail(fluid.getName() + " pollution does not match the original P_OIL/P_FUEL/P_GAS"); return;
        }
    }

    private static RefineryEntity build(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockPos anchor = core.relative(facing);
        BlockState state = RefineryRegistration.MACHINE_REFINERY.get().defaultBlockState().setValue(RefineryBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((RefineryBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof RefineryEntity refinery ? refinery : null;
    }
}
