package com.hbm.port.machine.powergen;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FT_Combustible;
import com.hbm.port.api.fluid.trait.FT_Combustible.FuelGrade;
import com.hbm.port.api.fluid.trait.FT_Polluting;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.energy.CableEntity;
import com.hbm.port.energy.EnergyRegistration;
import com.hbm.port.energy.PowerTestContent;
import com.hbm.port.energy.UniNodespace;
import com.hbm.port.fluid.FluidDuctEntity;
import com.hbm.port.fluid.FluidNodespace;
import com.hbm.port.fluid.FluidRegistration;
import com.hbm.port.fluid.FluidTestContent;
import com.hbm.port.machine.assembly.MachineUpgradeItem;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Contract tests for the power generation slice: registrations and block values, both multiblocks
 * and their four ports, the exact combustion engine fuel/piston/throttle table, the exact turbofan
 * fuel/afterburner table, the redstone gate, pollution amounts, NBT keys, the original container
 * slots/buttons, and the two networks through a real port.
 *
 * <p>The template is a 17 x 10 x 17 all-air structure with the core at relative (8, 2, 8), which
 * leaves room for the 7 x 3 x 3 turbofan and the 6 x 2 x 2 combustion engine in every facing. Ticks
 * are driven directly on the block entity.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class PowerGenGameTests {
    private static final Direction FACING = Direction.NORTH;
    private static final BlockPos CORE = new BlockPos(8, 2, 8);

    @GameTest(template = "powergen_layout")
    public static void registrationsAndBlockValues(GameTestHelper helper) {
        BlockState engine = PowerGenRegistration.MACHINE_COMBUSTION_ENGINE.get().defaultBlockState();
        BlockState enginePart = PowerGenRegistration.MACHINE_COMBUSTION_ENGINE_PART.get().defaultBlockState();
        BlockState turbofan = PowerGenRegistration.MACHINE_TURBOFAN.get().defaultBlockState();
        BlockState turbofanPart = PowerGenRegistration.MACHINE_TURBOFAN_PART.get().defaultBlockState();

        for (BlockState state : List.of(engine, enginePart, turbofan, turbofanPart)) {
            if (state.getBlock().defaultDestroyTime() != 5.0F) { helper.fail("Hardness is not the original 5: " + state); return; }
            if (state.getBlock().getExplosionResistance() != 10.0F) { helper.fail("Resistance is not the original 10: " + state); return; }
            if (!state.is(BlockTags.MINEABLE_WITH_PICKAXE)) { helper.fail("Not in the pickaxe tag: " + state); return; }
        }
        if (!engine.getBlock().getLootTable().equals(PowerGenRegistration.id("blocks/machine_combustion_engine"))
                || !turbofan.getBlock().getLootTable().equals(PowerGenRegistration.id("blocks/machine_turbofan"))) {
            helper.fail("A machine does not use its own loot table"); return;
        }
        if (enginePart.getBlock().getLootTable() != BuiltInLootTables.EMPTY
                || turbofanPart.getBlock().getLootTable() != BuiltInLootTables.EMPTY) {
            helper.fail("A shell block has a loot table"); return;
        }
        if (!engine.getBlock().getDescriptionId().equals("block.hbm.machine_combustion_engine")
                || !turbofan.getBlock().getDescriptionId().equals("block.hbm.machine_turbofan")) {
            helper.fail("A machine does not use the original block.hbm key"); return;
        }
        if (!(PowerGenRegistration.MACHINE_COMBUSTION_ENGINE_ITEM.get() instanceof BlockItem engineItem)
                || engineItem.getBlock() != PowerGenRegistration.MACHINE_COMBUSTION_ENGINE.get()
                || !(PowerGenRegistration.MACHINE_TURBOFAN_ITEM.get() instanceof BlockItem turbofanItem)
                || turbofanItem.getBlock() != PowerGenRegistration.MACHINE_TURBOFAN.get()) {
            helper.fail("A machine has no matching BlockItem"); return;
        }
        if (ForgeRegistries.ITEMS.containsKey(PowerGenRegistration.id("machine_combustion_engine_part"))
                || ForgeRegistries.ITEMS.containsKey(PowerGenRegistration.id("machine_turbofan_part"))) {
            helper.fail("An invisible shell got an item of its own"); return;
        }
        if (!Arrays.equals(CombustionEngineLayout.DIMENSIONS, new int[]{1, 0, 1, 0, 3, 2})
                || CombustionEngineLayout.OFFSET != 0 || CombustionEngineLayout.VOLUME != 24) {
            helper.fail("The combustion engine dimensions/offset/volume differ from the original"); return;
        }
        if (!Arrays.equals(TurbofanLayout.DIMENSIONS, new int[]{2, 0, 1, 1, 3, 3})
                || TurbofanLayout.OFFSET != 1 || TurbofanLayout.VOLUME != 63) {
            helper.fail("The turbofan dimensions/offset/volume differ from the original"); return;
        }
        if (PowerGenRegistration.MACHINE_COMBUSTION_ENGINE_MENU.get() == null
                || PowerGenRegistration.MACHINE_TURBOFAN_MENU.get() == null
                || PowerGenRegistration.MACHINE_COMBUSTION_ENGINE_ENTITY.get() == null
                || PowerGenRegistration.MACHINE_TURBOFAN_ENTITY.get() == null) {
            helper.fail("A block entity type or menu type is missing"); return;
        }

        String[][] pistons = {{"piston_set_steel", "STEEL"}, {"piston_set_dura", "DURA"},
                {"piston_set_desh", "DESH"}, {"piston_set_starmetal", "STARMETAL"}};
        for (String[] entry : pistons) {
            if (!ForgeRegistries.ITEMS.containsKey(PowerGenRegistration.id(entry[0]))) {
                helper.fail("Missing piston set " + entry[0]); return;
            }
            ItemStack stack = new ItemStack(ForgeRegistries.ITEMS.getValue(PowerGenRegistration.id(entry[0])));
            if (stack.getMaxStackSize() != 1 || !(stack.getItem() instanceof ItemPistonSet piston)
                    || !piston.type().name().equals(entry[1])) {
                helper.fail("Piston set " + entry[0] + " does not keep the original type/stack size"); return;
            }
        }
        for (int tier = 1; tier <= 3; tier++) {
            ItemStack stack = new ItemStack(ForgeRegistries.ITEMS.getValue(PowerGenRegistration.id("upgrade_afterburn_" + tier)));
            if (!(stack.getItem() instanceof MachineUpgradeItem upgrade)
                    || upgrade.type() != UpgradeType.AFTERBURN || upgrade.tier() != tier) {
                helper.fail("Afterburner upgrade " + tier + " is not the original AFTERBURN tier"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "powergen_layout")
    public static void pistonSetsCarryOriginalEfficiencyTable(GameTestHelper helper) {
        double[][] expected = {
                {1.00D, 0.75D, 0.25D, 0.00D, 0.00D},
                {0.50D, 1.00D, 0.90D, 0.50D, 0.00D},
                {0.00D, 0.50D, 1.00D, 0.75D, 0.00D},
                {0.50D, 0.75D, 1.00D, 0.90D, 0.50D}};
        ItemPistonSet.PistonType[] types = ItemPistonSet.PistonType.values();
        if (types.length != 4) { helper.fail("Expected four piston types"); return; }
        for (int i = 0; i < types.length; i++) {
            double[] actual = types[i].efficiencies();
            if (actual.length != 5) { helper.fail(types[i] + " does not list five grades"); return; }
            for (int grade = 0; grade < 5; grade++) {
                if (actual[grade] != expected[i][grade]) {
                    helper.fail(types[i] + " grade " + grade + " is " + actual[grade] + " instead of " + expected[i][grade]); return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "powergen_layout")
    public static void combustionEngineBuildsAndDismantlesMultiblock(GameTestHelper helper) {
        CombustionEngineEntity engine = buildEngine(helper, CORE, FACING);
        if (engine == null) { helper.fail("Combustion engine core was not created"); return; }

        List<BlockPos> occupied = CombustionEngineLayout.occupiedPositions(CORE, FACING);
        if (occupied.size() != CombustionEngineLayout.VOLUME) {
            helper.fail("The engine volume is " + occupied.size() + " instead of 24"); return;
        }
        int portEntities = 0;
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(PowerGenRegistration.MACHINE_COMBUSTION_ENGINE.get())) { helper.fail("Core block missing at " + pos); return; }
                continue;
            }
            if (!state.is(PowerGenRegistration.MACHINE_COMBUSTION_ENGINE_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (!CombustionEnginePartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean shouldBePort = CombustionEngineLayout.isPort(CORE, FACING, pos);
            if (state.getValue(CombustionEnginePartBlock.PORT) != shouldBePort) { helper.fail("Wrong port flag at " + pos); return; }
            if (shouldBePort) {
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof CombustionEnginePartEntity part)
                        || part.getFluidCore() != engine) {
                    helper.fail("Port part at " + pos + " does not resolve to the engine core"); return;
                }
                portEntities++;
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port shell at " + pos + " carries a block entity"); return;
            }
        }
        if (portEntities != 4) { helper.fail("Expected four port entities, found " + portEntities); return; }

        List<CombustionEngineLayout.Port> expected = CombustionEngineLayout.ports(CORE, FACING);
        List<CombustionEngineLayout.Port> actual = engine.getPorts();
        for (int i = 0; i < 4; i++) {
            if (!actual.get(i).pos().equals(helper.absolutePos(expected.get(i).pos()))
                    || actual.get(i).side() != expected.get(i).side()) {
                helper.fail("getPorts entry " + i + " does not match the original position/direction"); return;
            }
        }
        if (!actual.get(0).pos().equals(helper.absolutePos(CORE.east())) || actual.get(0).side() != Direction.NORTH
                || !actual.get(2).pos().equals(helper.absolutePos(CORE.south().east())) || actual.get(2).side() != Direction.SOUTH) {
            helper.fail("The four ports are not the original core-relative cells"); return;
        }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE.above().west()), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }
        engine = buildEngine(helper, CORE, FACING);
        if (engine == null) { helper.fail("Engine core was not rebuilt"); return; }
        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "powergen_layout")
    public static void combustionEngineBurnsDieselAtOriginalRate(GameTestHelper helper) {
        CombustionEngineEntity engine = buildEngine(helper, CORE, FACING);
        if (engine == null) { helper.fail("Combustion engine core was not created"); return; }
        engine.tank.setTankType(HbmFluids.DIESEL);
        engine.tank.setFill(24_000);
        engine.setItem(CombustionEngineEntity.SLOT_PISTON, new ItemStack(PowerGenRegistration.PISTON_SET_DESH.get()));
        engine.isOn = true;
        engine.setting = 30;
        engine.power = 0L;

        FT_Combustible diesel = HbmFluids.DIESEL.getTrait(FT_Combustible.class);
        if (diesel == null || diesel.getGrade() != FuelGrade.HIGH || diesel.getCombustionEnergy() != 500_000L) {
            helper.fail("DIESEL is not FT_Combustible(HIGH, 500,000)"); return;
        }
        if (engine.getHEPerTick() != 3_000.0D) {
            helper.fail("The GUI formula reports " + engine.getHEPerTick() + " HE/t instead of 3,000"); return;
        }

        engine.tick();
        if (engine.tank.getFill() != 23_994 || engine.power != 3_000L || engine.tenth != 0 || !engine.wasOn) {
            helper.fail("One full-throttle tick did not burn 6 mB for 3,000 HE: fill=" + engine.tank.getFill()
                    + " power=" + engine.power + " tenth=" + engine.tenth); return;
        }
        for (int i = 0; i < 4; i++) engine.tick();
        if (engine.tank.getFill() != 23_970 || engine.power != 15_000L) {
            helper.fail("Five full-throttle ticks did not burn 30 mB for 15,000 HE: fill=" + engine.tank.getFill()
                    + " power=" + engine.power); return;
        }

        engine.setting = 1;
        for (int i = 0; i < 5; i++) engine.tick();
        if (engine.tank.getFill() != 23_969 || engine.tenth != 0 || engine.power != 15_500L) {
            helper.fail("Five ticks at setting 1 did not burn exactly 1 mB for 500 HE: fill=" + engine.tank.getFill()
                    + " tenth=" + engine.tenth + " power=" + engine.power); return;
        }
        helper.succeed();
    }

    @GameTest(template = "powergen_layout")
    public static void combustionEnginePistonGradesMatchOriginal(GameTestHelper helper) {
        CombustionEngineEntity engine = buildEngine(helper, CORE, FACING);
        if (engine == null) { helper.fail("Combustion engine core was not created"); return; }
        engine.tank.setTankType(HbmFluids.HEAVYOIL);
        engine.tank.setFill(1_000);
        engine.isOn = true;
        engine.setting = 30;

        engine.setItem(CombustionEngineEntity.SLOT_PISTON, new ItemStack(PowerGenRegistration.PISTON_SET_STEEL.get()));
        engine.tick();
        if (engine.power != 150L || engine.tank.getFill() != 994) {
            helper.fail("STEEL on LOW oil did not produce 150 HE/t for 6 mB: power=" + engine.power
                    + " fill=" + engine.tank.getFill()); return;
        }

        engine.setItem(CombustionEngineEntity.SLOT_PISTON, new ItemStack(PowerGenRegistration.PISTON_SET_DURA.get()));
        engine.power = 0L;
        engine.tank.setFill(1_000);
        engine.tick();
        if (engine.power != 75L) { helper.fail("DURA on LOW oil did not produce 75 HE/t: " + engine.power); return; }

        engine.setItem(CombustionEngineEntity.SLOT_PISTON, new ItemStack(PowerGenRegistration.PISTON_SET_DESH.get()));
        engine.power = 0L;
        engine.tank.setFill(1_000);
        engine.tick();
        if (engine.power != 0L || engine.tank.getFill() != 1_000 || engine.wasOn) {
            helper.fail("DESH on LOW oil (efficiency 0) burned fuel: power=" + engine.power + " fill=" + engine.tank.getFill()); return;
        }

        engine.setItem(CombustionEngineEntity.SLOT_PISTON, new ItemStack(PowerGenRegistration.PISTON_SET_DURA.get()));
        engine.tank.setTankType(HbmFluids.DIESEL);
        engine.tank.setFill(1_000);
        engine.power = 0L;
        engine.tick();
        if (engine.power != 2_700L) {
            helper.fail("DURA on HIGH diesel did not produce 2,700 HE/t (efficiency 0.90): " + engine.power); return;
        }

        engine.setItem(CombustionEngineEntity.SLOT_PISTON, new ItemStack(PowerGenRegistration.PISTON_SET_DESH.get()));
        engine.tank.setTankType(HbmFluids.KEROSENE);
        engine.tank.setFill(1_000);
        engine.power = 0L;
        engine.tick();
        if (engine.power != 5_625L) {
            helper.fail("DESH on AERO kerosene did not produce 5,625 HE/t (efficiency 0.75): " + engine.power); return;
        }

        engine.setItem(CombustionEngineEntity.SLOT_PISTON, new ItemStack(PowerGenRegistration.PISTON_SET_STEEL.get()));
        engine.tank.setTankType(HbmFluids.KEROSENE);
        engine.tank.setFill(1_000);
        engine.power = 0L;
        engine.tick();
        if (engine.power != 0L || engine.tank.getFill() != 1_000) {
            helper.fail("STEEL on AERO kerosene (efficiency 0) burned fuel"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "powergen_layout")
    public static void combustionEngineNeedsFuelPistonAndThrottle(GameTestHelper helper) {
        CombustionEngineEntity engine = buildEngine(helper, CORE, FACING);
        if (engine == null) { helper.fail("Combustion engine core was not created"); return; }
        engine.tank.setTankType(HbmFluids.DIESEL);
        engine.tank.setFill(1_000);
        engine.isOn = true;
        engine.setting = 30;

        engine.tick();
        if (engine.power != 0L || engine.tank.getFill() != 1_000) { helper.fail("The engine ran without a piston"); return; }

        engine.setItem(CombustionEngineEntity.SLOT_PISTON, new ItemStack(PowerGenRegistration.PISTON_SET_DESH.get()));
        engine.setting = 0;
        engine.tick();
        if (engine.power != 0L || engine.tank.getFill() != 1_000) { helper.fail("The engine ran at throttle 0"); return; }

        engine.setting = 30;
        engine.isOn = false;
        engine.tick();
        if (engine.power != 0L || engine.tank.getFill() != 1_000) { helper.fail("The engine ran while switched off"); return; }

        engine.isOn = true;
        engine.tank.setTankType(HbmFluids.WATER);
        engine.tank.setFill(1_000);
        engine.tick();
        if (engine.power != 0L || engine.tank.getFill() != 1_000) { helper.fail("The engine burned a non-combustible fluid"); return; }

        engine.tank.setTankType(HbmFluids.DIESEL);
        engine.tank.setFill(0);
        engine.tick();
        if (engine.power != 0L) { helper.fail("The engine produced power from an empty tank"); return; }

        engine.tank.setFill(500);
        engine.tick();
        if (engine.power != 3_000L) { helper.fail("A refuelled engine did not resume at 3,000 HE/t: " + engine.power); return; }

        // The original machine has no air intake, no RPM and no heat: the only tank is the fuel tank
        // and the only producing inputs are fuel, piston and throttle.
        if (engine.getAllTanks().length != 1 || engine.getReceivingTanks().length != 1
                || engine.getSendingTanks().length != 3) {
            helper.fail("The engine tank layout is not the original fuel + three smoke tanks"); return;
        }
        engine.setting = 15;
        if (engine.getHEPerTick() != 1_500.0D) {
            helper.fail("Power is not linear in the throttle: " + engine.getHEPerTick()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "powergen_layout")
    public static void combustionEnginePollutionMatchesOriginal(GameTestHelper helper) {
        CombustionEngineEntity engine = buildEngine(helper, CORE, FACING);
        if (engine == null) { helper.fail("Combustion engine core was not created"); return; }
        engine.tank.setTankType(HbmFluids.DIESEL);
        engine.tank.setFill(24_000);
        engine.setItem(CombustionEngineEntity.SLOT_PISTON, new ItemStack(PowerGenRegistration.PISTON_SET_DESH.get()));
        engine.isOn = true;
        engine.setting = 30;
        engine.power = 0L;

        FT_Polluting polluting = HbmFluids.DIESEL.getTrait(FT_Polluting.class);
        if (polluting == null || polluting.burnMap.get(PollutionType.SOOT) == null) {
            helper.fail("DIESEL does not carry P_FUEL soot"); return;
        }
        int perGate = (int) Math.ceil(60 * CombustionEngineEntity.POLLUTION_PER_TENTH
                * polluting.burnMap.get(PollutionType.SOOT) * 100F);
        if (perGate != 3) { helper.fail("One gate is " + perGate + " mB instead of the original 3"); return; }

        // The test body runs inside a single server tick, so the world clock is pinned while a whole
        // batch of ticks is driven directly. Wait for the next real % 5 gate instead, with the
        // machine switched off so nothing can happen before the measured tick.
        engine.isOn = false;
        int wait = (int) (CombustionEngineEntity.POLLUTION_INTERVAL - helper.getLevel().getGameTime() % CombustionEngineEntity.POLLUTION_INTERVAL);
        helper.runAfterDelay(wait, () -> {
            if (helper.getLevel().getGameTime() % CombustionEngineEntity.POLLUTION_INTERVAL != 0) {
                helper.fail("The delayed tick is not on a pollution gate"); return;
            }
            engine.isOn = true;
            engine.tick();
            engine.isOn = false;
            if (engine.smoke.getFill() != perGate || engine.smoke.getTankType() != HbmFluids.SMOKE) {
                helper.fail("One gate produced " + engine.smoke.getFill() + " mB soot instead of " + perGate); return;
            }
            if (engine.smoke_leaded.getFill() != 0 || engine.smoke_poison.getFill() != 0) {
                helper.fail("Diesel produced heavy metal or poison smoke"); return;
            }
            if (engine.power != 3_000L) { helper.fail("The gate tick did not produce 3,000 HE: " + engine.power); return; }
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void combustionEngineSavesAndLoadsOriginalKeys(GameTestHelper helper) {
        CombustionEngineEntity engine = new CombustionEngineEntity(BlockPos.ZERO,
                PowerGenRegistration.MACHINE_COMBUSTION_ENGINE.get().defaultBlockState());
        engine.setting = 17;
        engine.power = 1_234_567L;
        engine.isOn = true;
        engine.tenth = 7;
        engine.tank.setTankType(HbmFluids.DIESEL);
        engine.tank.setFill(12_345);
        engine.smoke.setFill(12);
        engine.setItem(CombustionEngineEntity.SLOT_PISTON, new ItemStack(PowerGenRegistration.PISTON_SET_DESH.get()));

        CompoundTag saved = engine.saveWithFullMetadata();
        if (saved.getInt("setting") != 17 || saved.getLong("power") != 1_234_567L || !saved.getBoolean("isOn")
                || saved.getInt("tenth") != 7 || saved.getInt("tank") != 12_345
                || saved.getInt("tank_max") != 24_000 || saved.getInt("tank_type") != HbmFluids.DIESEL.getId()
                || saved.getInt("smoke0") != 12) {
            helper.fail("Combustion engine NBT does not use the original setting/power/isOn/tenth/tank keys"); return;
        }

        CombustionEngineEntity loaded = new CombustionEngineEntity(BlockPos.ZERO,
                PowerGenRegistration.MACHINE_COMBUSTION_ENGINE.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.setting != 17 || loaded.power != 1_234_567L || !loaded.isOn || loaded.tenth != 7
                || loaded.tank.getTankType() != HbmFluids.DIESEL || loaded.tank.getFill() != 12_345
                || loaded.smoke.getFill() != 12 || loaded.piston() != ItemPistonSet.PistonType.DESH) {
            helper.fail("Combustion engine data did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "powergen_layout")
    public static void turbofanBuildsAndDismantlesMultiblock(GameTestHelper helper) {
        TurbofanEntity turbofan = buildTurbofan(helper, CORE, FACING);
        if (turbofan == null) { helper.fail("Turbofan core was not created"); return; }

        List<BlockPos> occupied = TurbofanLayout.occupiedPositions(CORE, FACING);
        if (occupied.size() != TurbofanLayout.VOLUME) {
            helper.fail("The turbofan volume is " + occupied.size() + " instead of 63"); return;
        }
        int portEntities = 0;
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(CORE)) {
                if (!state.is(PowerGenRegistration.MACHINE_TURBOFAN.get())) { helper.fail("Core block missing at " + pos); return; }
                continue;
            }
            if (!state.is(PowerGenRegistration.MACHINE_TURBOFAN_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (!TurbofanPartBlock.core(pos, state).equals(CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean shouldBePort = TurbofanLayout.isPort(CORE, FACING, pos);
            if (state.getValue(TurbofanPartBlock.PORT) != shouldBePort) { helper.fail("Wrong port flag at " + pos); return; }
            if (shouldBePort) {
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof TurbofanPartEntity part)
                        || part.getFluidCore() != turbofan) {
                    helper.fail("Port part at " + pos + " does not resolve to the turbofan core"); return;
                }
                portEntities++;
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port shell at " + pos + " carries a block entity"); return;
            }
        }
        if (portEntities != 4) { helper.fail("Expected four port entities, found " + portEntities); return; }

        List<TurbofanLayout.Port> expected = TurbofanLayout.ports(CORE, FACING);
        List<TurbofanLayout.Port> actual = turbofan.getPorts();
        for (int i = 0; i < 4; i++) {
            if (!actual.get(i).pos().equals(helper.absolutePos(expected.get(i).pos()))
                    || actual.get(i).side() != expected.get(i).side()) {
                helper.fail("getPorts entry " + i + " does not match the original position/direction"); return;
            }
        }
        if (!actual.get(0).pos().equals(helper.absolutePos(CORE.north())) || actual.get(0).side() != Direction.NORTH
                || !actual.get(3).pos().equals(helper.absolutePos(CORE.south().west())) || actual.get(3).side() != Direction.SOUTH) {
            helper.fail("The four ports are not the original core-relative cells"); return;
        }

        helper.getLevel().destroyBlock(helper.absolutePos(CORE.east().above(2)), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }
        turbofan = buildTurbofan(helper, CORE, FACING);
        if (turbofan == null) { helper.fail("Turbofan core was not rebuilt"); return; }
        helper.getLevel().destroyBlock(helper.absolutePos(CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "powergen_layout")
    public static void turbofanBurnsKeroseneAtOriginalRate(GameTestHelper helper) {
        TurbofanEntity turbofan = buildTurbofan(helper, CORE, FACING);
        if (turbofan == null) { helper.fail("Turbofan core was not created"); return; }
        turbofan.tank.setTankType(HbmFluids.KEROSENE);
        turbofan.tank.setFill(24_000);
        turbofan.power = 0L;

        FT_Combustible kerosene = HbmFluids.KEROSENE.getTrait(FT_Combustible.class);
        if (kerosene == null || kerosene.getGrade() != FuelGrade.AERO || kerosene.getCombustionEnergy() != 1_250_000L) {
            helper.fail("KEROSENE is not FT_Combustible(AERO, 1,250,000)"); return;
        }
        if (turbofan.tank.getMaxFill() != 24_000 || turbofan.blood.getMaxFill() != 24_000
                || turbofan.blood.getTankType() != HbmFluids.BLOOD) {
            helper.fail("The turbofan tanks are not the original 24,000 mB KEROSENE/BLOOD pair"); return;
        }

        turbofan.tick();
        if (turbofan.tank.getFill() != 23_999 || turbofan.power != 1_250L || turbofan.output != 1_250
                || turbofan.consumption != 1 || !turbofan.wasOn) {
            helper.fail("One tick did not burn 1 mB for 1,250 HE: fill=" + turbofan.tank.getFill()
                    + " power=" + turbofan.power + " output=" + turbofan.output); return;
        }
        for (int i = 0; i < 9; i++) turbofan.tick();
        if (turbofan.tank.getFill() != 23_990 || turbofan.power != 12_500L) {
            helper.fail("Ten ticks did not burn 10 mB for 12,500 HE: fill=" + turbofan.tank.getFill()
                    + " power=" + turbofan.power); return;
        }

        turbofan.setItem(TurbofanEntity.SLOT_UPGRADE, new ItemStack(PowerGenRegistration.UPGRADE_AFTERBURN_3.get()));
        turbofan.tick();
        if (turbofan.afterburner != 3 || turbofan.tank.getFill() != 23_986 || turbofan.output != 10_000
                || turbofan.power != 22_500L) {
            helper.fail("Afterburner 3 did not burn 4 mB for 10,000 HE: fill=" + turbofan.tank.getFill()
                    + " output=" + turbofan.output + " power=" + turbofan.power); return;
        }
        if (TurbofanEntity.outputFor(1_250L, 7, 6) != 26_250 || TurbofanEntity.outputFor(1_250L, 10, 12) != 62_500) {
            helper.fail("The afterburner multiplier is not 1 + min(level / 3, 4)"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "powergen_layout")
    public static void turbofanPollutionMatchesOriginal(GameTestHelper helper) {
        TurbofanEntity turbofan = buildTurbofan(helper, CORE, FACING);
        if (turbofan == null) { helper.fail("Turbofan core was not created"); return; }
        turbofan.tank.setTankType(HbmFluids.KEROSENE);
        turbofan.tank.setFill(0);
        turbofan.setItem(TurbofanEntity.SLOT_UPGRADE, new ItemStack(PowerGenRegistration.UPGRADE_AFTERBURN_3.get()));

        FT_Polluting polluting = HbmFluids.KEROSENE.getTrait(FT_Polluting.class);
        if (polluting == null || polluting.burnMap.get(PollutionType.SOOT) == null) {
            helper.fail("KEROSENE does not carry P_FUEL soot"); return;
        }
        int amountToBurn = 1 + TurbofanEntity.MAX_AFTERBURNER;
        int perGate = (int) Math.ceil(amountToBurn * TurbofanEntity.POLLUTION_MULTIPLIER
                * polluting.burnMap.get(PollutionType.SOOT) * 100F);
        if (perGate != 3) { helper.fail("One turbofan gate is " + perGate + " mB instead of the original 3"); return; }

        // Empty tank during the wait, so only the measured tick can pollute; the world clock is
        // pinned inside the test body, so wait for the next real % 20 gate.
        int wait = (int) (TurbofanEntity.POLLUTION_INTERVAL - helper.getLevel().getGameTime() % TurbofanEntity.POLLUTION_INTERVAL);
        helper.runAfterDelay(wait, () -> {
            if (helper.getLevel().getGameTime() % TurbofanEntity.POLLUTION_INTERVAL != 0) {
                helper.fail("The delayed tick is not on a pollution gate"); return;
            }
            turbofan.tank.setFill(1_000);
            turbofan.tick();
            if (turbofan.smoke.getFill() != perGate || turbofan.smoke_leaded.getFill() != 0
                    || turbofan.smoke_poison.getFill() != 0) {
                helper.fail("One turbofan gate produced " + turbofan.smoke.getFill() + " mB soot instead of " + perGate); return;
            }
            if (turbofan.output != 10_000) { helper.fail("The gate tick did not produce 10,000 HE/t: " + turbofan.output); return; }
            helper.succeed();
        });
    }

    @GameTest(template = "powergen_layout")
    public static void turbofanRequiresAeroFuelAndRedstone(GameTestHelper helper) {
        TurbofanEntity turbofan = buildTurbofan(helper, CORE, FACING);
        if (turbofan == null) { helper.fail("Turbofan core was not created"); return; }

        turbofan.tank.setTankType(HbmFluids.DIESEL);
        turbofan.tank.setFill(1_000);
        turbofan.power = 0L;
        turbofan.tick();
        if (turbofan.tank.getFill() != 999 || turbofan.power != 0L || !turbofan.wasOn) {
            helper.fail("A HIGH-grade fuel was not consumed without producing power: fill=" + turbofan.tank.getFill()
                    + " power=" + turbofan.power); return;
        }

        turbofan.tank.setTankType(HbmFluids.WATER);
        turbofan.tank.setFill(1_000);
        turbofan.power = 0L;
        turbofan.tick();
        if (turbofan.tank.getFill() != 999 || turbofan.power != 0L) {
            helper.fail("A non-combustible fluid was not consumed without power: fill=" + turbofan.tank.getFill()); return;
        }

        turbofan.tank.setTankType(HbmFluids.KEROSENE);
        turbofan.tank.setFill(1_000);
        turbofan.power = 0L;
        TurbofanLayout.Port gate = TurbofanLayout.ports(CORE, FACING).get(0);
        BlockPos redstone = gate.pos().relative(gate.side());
        helper.setBlock(redstone, Blocks.REDSTONE_BLOCK);
        turbofan.tick();
        if (!turbofan.hasRedstoneSignal() || turbofan.tank.getFill() != 1_000 || turbofan.power != 0L || turbofan.wasOn) {
            helper.fail("A redstone signal at a port cell did not stop the burn: fill=" + turbofan.tank.getFill()
                    + " power=" + turbofan.power); return;
        }
        helper.setBlock(redstone, Blocks.AIR);
        turbofan.tick();
        if (turbofan.tank.getFill() != 999 || turbofan.power != 1_250L) {
            helper.fail("Removing the redstone signal did not restore the burn"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "powergen_layout")
    public static void turbofanUpgradeSlotDrivesAfterburner(GameTestHelper helper) {
        TurbofanEntity turbofan = buildTurbofan(helper, CORE, FACING);
        if (turbofan == null) { helper.fail("Turbofan core was not created"); return; }
        turbofan.tank.setTankType(HbmFluids.KEROSENE);
        turbofan.tank.setFill(24_000);

        turbofan.setItem(TurbofanEntity.SLOT_UPGRADE, new ItemStack(PowerGenRegistration.UPGRADE_AFTERBURN_1.get()));
        turbofan.tick();
        if (turbofan.afterburner != 1 || turbofan.output != 3_333) {
            helper.fail("Tier 1 gave afterburner " + turbofan.afterburner + " / output " + turbofan.output); return;
        }
        turbofan.setItem(TurbofanEntity.SLOT_UPGRADE, new ItemStack(PowerGenRegistration.UPGRADE_AFTERBURN_2.get()));
        turbofan.tick();
        if (turbofan.afterburner != 2) { helper.fail("Tier 2 gave afterburner " + turbofan.afterburner); return; }
        turbofan.setItem(TurbofanEntity.SLOT_UPGRADE, new ItemStack(PowerGenRegistration.UPGRADE_AFTERBURN_3.get()));
        turbofan.tick();
        if (turbofan.afterburner != 3) { helper.fail("Tier 3 gave afterburner " + turbofan.afterburner); return; }

        turbofan.setItem(TurbofanEntity.SLOT_UPGRADE, new ItemStack(Items.REDSTONE));
        turbofan.tick();
        if (turbofan.afterburner != 0) { helper.fail("A non-upgrade item set the afterburner"); return; }

        turbofan.setItem(TurbofanEntity.SLOT_UPGRADE, new ItemStack(PowerGenRegistration.UPGRADE_AFTERBURN_3.get()));
        if (turbofan.upgradeLevel() != TurbofanEntity.MAX_AFTERBURNER) {
            helper.fail("The afterburner level is not capped at 3"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void turbofanSavesAndLoadsOriginalKeys(GameTestHelper helper) {
        TurbofanEntity turbofan = new TurbofanEntity(BlockPos.ZERO,
                PowerGenRegistration.MACHINE_TURBOFAN.get().defaultBlockState());
        turbofan.power = 987_654L;
        turbofan.tank.setTankType(HbmFluids.KEROSENE);
        turbofan.tank.setFill(4_321);
        turbofan.blood.setFill(55);
        turbofan.showBlood = true;

        CompoundTag saved = turbofan.saveWithFullMetadata();
        if (saved.getLong("powerTime") != 987_654L || saved.getInt("fuel") != 4_321
                || saved.getInt("fuel_max") != 24_000 || saved.getInt("fuel_type") != HbmFluids.KEROSENE.getId()
                || saved.getInt("blood") != 55 || !saved.getBoolean("showBlood")) {
            helper.fail("Turbofan NBT does not use the original powerTime/fuel/blood/showBlood keys"); return;
        }

        TurbofanEntity loaded = new TurbofanEntity(BlockPos.ZERO,
                PowerGenRegistration.MACHINE_TURBOFAN.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.power != 987_654L || loaded.tank.getTankType() != HbmFluids.KEROSENE
                || loaded.tank.getFill() != 4_321 || loaded.blood.getFill() != 55 || !loaded.showBlood) {
            helper.fail("Turbofan data did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "powergen_layout")
    public static void combustionEngineMenuKeepsOriginalSlotsAndThrottle(GameTestHelper helper) {
        CombustionEngineEntity engine = buildEngine(helper, CORE, FACING);
        if (engine == null) { helper.fail("Combustion engine core was not created"); return; }
        engine.power = 123_456L;
        engine.tank.setFill(23_456);
        engine.setting = 12;

        Player player = helper.makeMockPlayer();
        BlockPos core = helper.absolutePos(CORE);
        player.setPos(core.getX() + 0.5D, core.getY() + 0.5D, core.getZ() + 0.5D);
        CombustionEngineMenu menu = (CombustionEngineMenu) engine.createMenu(0, player.getInventory(), player);

        if (menu.slots.size() != 41) { helper.fail("Menu has " + menu.slots.size() + " slots instead of 41"); return; }
        int[][] expected = {{17, 17}, {17, 53}, {88, 71}, {143, 71}, {35, 71}};
        for (int i = 0; i < expected.length; i++) {
            if (menu.slots.get(i).x != expected[i][0] || menu.slots.get(i).y != expected[i][1]) {
                helper.fail("Slot " + i + " is not at the original position"); return;
            }
        }
        if (menu.slots.get(1).mayPlace(new ItemStack(Items.BUCKET))) { helper.fail("The fluid output slot accepts items"); return; }
        if (menu.slots.get(5).x != 8 || menu.slots.get(5).y != 121 || menu.slots.get(32).y != 179) {
            helper.fail("Player inventory is not at the original 176 x 203 coordinates"); return;
        }
        if (menu.power() != 123_456L || menu.tankFill() != 23_456 || menu.setting() != 12 || !menu.stillValid(player)) {
            helper.fail("Menu values do not match the block entity: power=" + menu.power() + " fill=" + menu.tankFill()
                    + " setting=" + menu.setting() + " valid=" + menu.stillValid(player)); return;
        }
        if (!(engine.getDisplayName().getContents() instanceof TranslatableContents title)
                || !title.getKey().equals("container.hbm.combustionEngine")) {
            helper.fail("The engine does not use the container.hbm.combustionEngine title"); return;
        }
        if (menu.isOn()) { helper.fail("A fresh engine reports ignition on"); return; }

        if (!menu.clickMenuButton(player, CombustionEngineMenu.BUTTON_TOGGLE) || !engine.isOn || !menu.isOn()) {
            helper.fail("The ignition button did not switch the engine on"); return;
        }
        if (!menu.clickMenuButton(player, CombustionEngineMenu.BUTTON_TOGGLE) || engine.isOn) {
            helper.fail("The ignition button did not switch the engine off again"); return;
        }
        int throttle = CombustionEngineMenu.BUTTON_THROTTLE_BASE + 30;
        if (!menu.clickMenuButton(player, throttle) || engine.setting != 30 || menu.setting() != 30) {
            helper.fail("The throttle button channel did not reach setting 30"); return;
        }
        if (!menu.clickMenuButton(player, CombustionEngineMenu.BUTTON_THROTTLE_BASE) || engine.setting != 0) {
            helper.fail("The throttle button channel did not reach setting 0"); return;
        }
        if (menu.clickMenuButton(player, 999)) { helper.fail("An unknown menu button was accepted"); return; }

        menu.slots.get(5).set(new ItemStack(PowerGenRegistration.PISTON_SET_DURA.get()));
        menu.quickMoveStack(player, 5);
        if (!menu.slots.get(2).getItem().is(PowerGenRegistration.PISTON_SET_DURA.get())) {
            helper.fail("Shift-clicking a piston did not reach the piston slot"); return;
        }
        menu.slots.get(5).set(ItemFluidIdentifier.create(HbmFluids.KEROSENE, HbmFluids.GAS));
        menu.quickMoveStack(player, 5);
        if (!(menu.slots.get(4).getItem().getItem() instanceof ItemFluidIdentifier)) {
            helper.fail("Shift-clicking an identifier did not reach the fluid identifier slot"); return;
        }
        menu.slots.get(5).set(new ItemStack(Items.REDSTONE));
        menu.quickMoveStack(player, 5);
        if (!menu.slots.get(0).getItem().is(Items.REDSTONE)) {
            helper.fail("Shift-clicking a container item did not reach the fluid input slot"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "powergen_layout")
    public static void turbofanMenuKeepsOriginalSlots(GameTestHelper helper) {
        TurbofanEntity turbofan = buildTurbofan(helper, CORE, FACING);
        if (turbofan == null) { helper.fail("Turbofan core was not created"); return; }
        turbofan.power = 654_321L;
        turbofan.tank.setFill(12_345);
        turbofan.blood.setFill(99);
        turbofan.showBlood = true;
        turbofan.setItem(TurbofanEntity.SLOT_UPGRADE, new ItemStack(PowerGenRegistration.UPGRADE_AFTERBURN_2.get()));

        Player player = helper.makeMockPlayer();
        BlockPos core = helper.absolutePos(CORE);
        player.setPos(core.getX() + 0.5D, core.getY() + 0.5D, core.getZ() + 0.5D);
        TurbofanMenu menu = (TurbofanMenu) turbofan.createMenu(0, player.getInventory(), player);

        if (menu.slots.size() != 41) { helper.fail("Menu has " + menu.slots.size() + " slots instead of 41"); return; }
        int[][] expected = {{17, 17}, {17, 53}, {98, 71}, {143, 71}, {44, 71}};
        for (int i = 0; i < expected.length; i++) {
            if (menu.slots.get(i).x != expected[i][0] || menu.slots.get(i).y != expected[i][1]) {
                helper.fail("Slot " + i + " is not at the original position"); return;
            }
        }
        if (menu.slots.get(1).mayPlace(new ItemStack(Items.BUCKET))) { helper.fail("The fluid output slot accepts items"); return; }
        if (menu.power() != 654_321L || menu.tankFill() != 12_345 || menu.bloodFill() != 99
                || !menu.showBlood() || !menu.stillValid(player)) {
            helper.fail("Menu values do not match the block entity"); return;
        }
        if (!(turbofan.getDisplayName().getContents() instanceof TranslatableContents title)
                || !title.getKey().equals("container.hbm.machineTurbofan")) {
            helper.fail("The turbofan does not use the container.hbm.machineTurbofan title"); return;
        }
        if (menu.afterburner() != 0) { helper.fail("A fresh turbofan reports an afterburner level"); return; }

        turbofan.setItem(TurbofanEntity.SLOT_UPGRADE, ItemStack.EMPTY);
        menu.slots.get(5).set(new ItemStack(PowerGenRegistration.UPGRADE_AFTERBURN_3.get()));
        menu.quickMoveStack(player, 5);
        if (!menu.slots.get(2).getItem().is(PowerGenRegistration.UPGRADE_AFTERBURN_3.get())) {
            helper.fail("Shift-clicking an afterburner upgrade did not reach the upgrade slot"); return;
        }
        menu.slots.get(5).set(ItemFluidIdentifier.create(HbmFluids.KEROSENE, HbmFluids.GAS));
        menu.quickMoveStack(player, 5);
        if (!(menu.slots.get(4).getItem().getItem() instanceof ItemFluidIdentifier)) {
            helper.fail("Shift-clicking an identifier did not reach the fluid identifier slot"); return;
        }
        menu.slots.get(5).set(new ItemStack(Items.REDSTONE));
        menu.quickMoveStack(player, 5);
        if (!menu.slots.get(0).getItem().is(Items.REDSTONE)) {
            helper.fail("Shift-clicking a container item did not reach the fluid input slot"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "powergen_layout")
    public static void powerFlowsThroughPortIntoPowerNet(GameTestHelper helper) {
        UniNodespace.clearAll();
        CombustionEngineEntity engine = buildEngine(helper, CORE, FACING);
        if (engine == null) { helper.fail("Combustion engine core was not created"); return; }
        engine.power = 500L;

        CombustionEngineLayout.Port port = CombustionEngineLayout.ports(CORE, FACING).get(0);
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
        if (engine.power != 0L || receiver.power != 500L) {
            helper.fail("Power did not flow through the port into the net: engine=" + engine.power
                    + " receiver=" + receiver.power); return;
        }
        if (cable.getNode() == null || cable.getNode().net.providerCount() != 1) {
            helper.fail("The port did not subscribe the engine as exactly one provider"); return;
        }
        UniNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "powergen_layout")
    public static void keroseneFlowsThroughPortIntoReceiverTank(GameTestHelper helper) {
        FluidNodespace.clearAll();
        TurbofanEntity turbofan = buildTurbofan(helper, CORE, FACING);
        if (turbofan == null) { helper.fail("Turbofan core was not created"); return; }
        turbofan.tank.setTankType(HbmFluids.KEROSENE);
        turbofan.tank.setFill(0);

        TurbofanLayout.Port port = TurbofanLayout.ports(CORE, FACING).get(1);
        BlockPos ductPos = port.pos().relative(port.side());
        BlockPos providerPos = ductPos.relative(port.side());
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(providerPos, FluidRegistration.FLUID_TEST_PROVIDER.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        FluidTestContent.ProviderEntity provider = (FluidTestContent.ProviderEntity) helper.getBlockEntity(providerPos);
        if (duct == null || provider == null) { helper.fail("Missing duct or provider"); return; }
        duct.setFluidType(HbmFluids.KEROSENE);
        provider.tank.setTankType(HbmFluids.KEROSENE);
        provider.tank.setFill(800);

        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        if (turbofan.tank.getFill() != 800 || provider.tank.getFill() != 0) {
            helper.fail("KEROSENE did not flow through the port into the turbofan: turbofan="
                    + turbofan.tank.getFill() + " provider=" + provider.tank.getFill()); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    private static CombustionEngineEntity buildEngine(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockState state = PowerGenRegistration.MACHINE_COMBUSTION_ENGINE.get().defaultBlockState()
                .setValue(CombustionEngineBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(core), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(core));
        ((CombustionEngineBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(core),
                placed, helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof CombustionEngineEntity engine ? engine : null;
    }

    private static TurbofanEntity buildTurbofan(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockPos anchor = core.relative(facing);
        BlockState state = PowerGenRegistration.MACHINE_TURBOFAN.get().defaultBlockState()
                .setValue(TurbofanBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((TurbofanBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor),
                placed, helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof TurbofanEntity turbofan ? turbofan : null;
    }
}
