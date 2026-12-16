package com.hbm.port.machine.pyrocoker;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FT_Flammable;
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
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.assembly.MachineUpgradeItem.UpgradeType;
import com.hbm.port.machine.firebox.FireboxEntity;
import com.hbm.port.machine.firebox.FireboxRegistration;
import com.hbm.port.machine.storage.BarrelEntity;
import com.hbm.port.machine.storage.BarrelRegistration;
import com.hbm.port.material.missing.MissingItemsRegistration;
import com.hbm.port.material.missing2.MissingItems2Registration;
import com.hbm.port.pollution.PollutionHandler;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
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
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Contract tests for the pyro oven / coker slice: registration ids and block values, both exact
 * multiblock footprints and port tables, the ported pyrolysis entries and the coker entries,
 * the exact power and heat gates, the original pollution amounts, NBT round-trips, both menus and
 * the two port networks.
 *
 * <p>The template is the 17 x 32 x 17 all-air {@code pyrocoker_layout}; the coker core sits at
 * (4, 0, 4) so its 23-block shaft fits, the pyro oven core at (11, 8, 11). Ticks are driven
 * directly on the block entities so the heat and progress arithmetic is deterministic.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class PyroCokerGameTests {
    private static final Direction FACING = Direction.NORTH;
    private static final BlockPos PYRO_CORE = new BlockPos(11, 8, 11);
    private static final BlockPos COKER_CORE = new BlockPos(4, 1, 4);

    @GameTest(template = "empty")
    public static void registrationsKeepOriginalIdsAndValues(GameTestHelper helper) {
        expectId(helper, PyroCokerRegistration.MACHINE_PYROOVEN.get(), "machine_pyrooven", "block");
        expectId(helper, PyroCokerRegistration.MACHINE_PYROOVEN_PART.get(), "machine_pyrooven_part", "block");
        expectId(helper, PyroCokerRegistration.MACHINE_COKER.get(), "machine_coker", "block");
        expectId(helper, PyroCokerRegistration.MACHINE_COKER_PART.get(), "machine_coker_part", "block");
        expectId(helper, PyroCokerRegistration.MACHINE_PYROOVEN_ITEM.get(), "machine_pyrooven", "item");
        expectId(helper, PyroCokerRegistration.MACHINE_COKER_ITEM.get(), "machine_coker", "item");
        expectId(helper, PyroCokerRegistration.COKE_COAL.get(), "coke_coal", "item");
        expectId(helper, PyroCokerRegistration.COKE_LIGNITE.get(), "coke_lignite", "item");
        expectId(helper, PyroCokerRegistration.COKE_PETROLEUM.get(), "coke_petroleum", "item");

        BlockState pyro = PyroCokerRegistration.MACHINE_PYROOVEN.get().defaultBlockState();
        BlockState coker = PyroCokerRegistration.MACHINE_COKER.get().defaultBlockState();
        for (BlockState state : List.of(pyro, coker, PyroCokerRegistration.MACHINE_PYROOVEN_PART.get().defaultBlockState(),
                PyroCokerRegistration.MACHINE_COKER_PART.get().defaultBlockState())) {
            if (state.getBlock().defaultDestroyTime() != 5.0F || state.getBlock().getExplosionResistance() != 10.0F) {
                helper.fail(state.getBlock() + " does not keep the original hardness 5 / resistance 10"); return;
            }
            if (!state.is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail(state.getBlock() + " is not in the pickaxe tag"); return;
            }
        }
        if (!pyro.getBlock().getDescriptionId().equals("block.hbm.machine_pyrooven")
                || !coker.getBlock().getDescriptionId().equals("block.hbm.machine_coker")) {
            helper.fail("The block description ids differ from block.hbm.machine_*"); return;
        }
        if (!pyro.getBlock().getLootTable().equals(new ResourceLocation("hbm", "blocks/machine_pyrooven"))
                || !coker.getBlock().getLootTable().equals(new ResourceLocation("hbm", "blocks/machine_coker"))) {
            helper.fail("The machine loot tables are not hbm:blocks/machine_*"); return;
        }
        if (!PyroCokerRegistration.MACHINE_PYROOVEN_PART.get().getLootTable().equals(BuiltInLootTables.EMPTY)
                || !PyroCokerRegistration.MACHINE_COKER_PART.get().getLootTable().equals(BuiltInLootTables.EMPTY)) {
            helper.fail("An invisible part carries a loot table"); return;
        }

        if (HbmFluids.OIL_COKER.getId() != 51 || HbmFluids.NAPHTHA_COKER.getId() != 52
                || HbmFluids.GAS_COKER.getId() != 53) {
            helper.fail("The coker byproduct fluids are not the appended ids 51/52/53"); return;
        }
        if (HbmFluids.OIL_COKER.getColor() != 0x001802 || HbmFluids.NAPHTHA_COKER.getColor() != 0x495944
                || HbmFluids.GAS_COKER.getColor() != 0xDEF4CA) {
            helper.fail("The coker byproduct colours differ from the original table"); return;
        }
        if (!HbmFluids.OIL_COKER.hasTrait(FT_Liquid.class) || !HbmFluids.NAPHTHA_COKER.hasTrait(FT_Liquid.class)
                || !HbmFluids.GAS_COKER.hasTrait(FT_Gaseous.class)) {
            helper.fail("The coker byproduct traits differ from the original LIQUID/GASEOUS sets"); return;
        }

        ResourceLocation typeId = BuiltInRegistries.RECIPE_TYPE.getKey(PyroCokerRegistration.PYRO_OVEN_TYPE.get());
        if (typeId == null || !typeId.equals(new ResourceLocation("hbm", "pyro_oven"))) {
            helper.fail("The pyro recipe type is not registered as hbm:pyro_oven"); return;
        }
        typeId = BuiltInRegistries.RECIPE_TYPE.getKey(PyroCokerRegistration.COKER_TYPE.get());
        if (typeId == null || !typeId.equals(new ResourceLocation("hbm", "coker"))) {
            helper.fail("The coker recipe type is not registered as hbm:coker"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cokeItemsAndSolidFuelExist(GameTestHelper helper) {
        if (MissingItemsRegistration.item("ingot_graphite") == null
                || MissingItems2Registration.item("solid_fuel") == null
                || MissingItems2Registration.item("solid_fuel_bf") == null) {
            helper.fail("The recipe items ingot_graphite/solid_fuel/solid_fuel_bf are missing"); return;
        }
        if (PyroCokerRegistration.COKE_PETROLEUM.get().getMaxStackSize() != 64
                || PyroCokerRegistration.COKE_COAL.get().getMaxStackSize() != 64) {
            helper.fail("The coke items do not keep the original stack size 64"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "pyrocoker_layout")
    public static void pyroOvenBuildsAndDismantles(GameTestHelper helper) {
        if (!java.util.Arrays.equals(PyroOvenLayout.DIMENSIONS, new int[]{2, 0, 3, 3, 2, 2})
                || PyroOvenLayout.OFFSET != 3) {
            helper.fail("The pyro oven dimensions or offset differ from MachinePyroOven"); return;
        }
        List<BlockPos> occupied = PyroOvenLayout.occupiedPositions(PYRO_CORE);
        if (occupied.size() != 105 || PyroOvenLayout.VOLUME != 105) {
            helper.fail("The pyro oven footprint is " + occupied.size() + " instead of 105"); return;
        }

        PyroOvenEntity oven = buildPyro(helper, PYRO_CORE, FACING);
        if (oven == null) { helper.fail("Pyro oven core was not created"); return; }

        int ports = 0;
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(PYRO_CORE)) {
                if (!state.is(PyroCokerRegistration.MACHINE_PYROOVEN.get())) { helper.fail("Core block missing"); return; }
                continue;
            }
            if (!state.is(PyroCokerRegistration.MACHINE_PYROOVEN_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (!PyroOvenPartBlock.core(pos, state).equals(PYRO_CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            boolean port = PyroOvenLayout.isPort(PYRO_CORE, FACING, pos);
            if (state.getValue(PyroOvenPartBlock.PORT) != port) { helper.fail("Wrong port flag at " + pos); return; }
            if (port) {
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof PyroOvenPartEntity part)) {
                    helper.fail("Port part at " + pos + " has no proxy entity"); return;
                }
                ports++;
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port shell at " + pos + " carries a block entity"); return;
            }
        }
        if (ports != 6) { helper.fail("Expected six port proxies, found " + ports); return; }

        List<PyroOvenLayout.Port> expected = List.of(
                new PyroOvenLayout.Port(PYRO_CORE.offset(-2, 0, -2), Direction.WEST),
                new PyroOvenLayout.Port(PYRO_CORE.offset(-2, 0, -1), Direction.WEST),
                new PyroOvenLayout.Port(PYRO_CORE.offset(-2, 0, 0), Direction.WEST),
                new PyroOvenLayout.Port(PYRO_CORE.offset(-2, 0, 1), Direction.WEST),
                new PyroOvenLayout.Port(PYRO_CORE.offset(-2, 0, 2), Direction.WEST));
        BlockPos absoluteCore = helper.absolutePos(PYRO_CORE);
        List<PyroOvenLayout.Port> actual = oven.getPorts();
        if (actual.size() != 5) { helper.fail("getPorts returned " + actual.size() + " cells"); return; }
        for (int i = 0; i < 5; i++) {
            if (!actual.get(i).pos().equals(helper.absolutePos(expected.get(i).pos()))
                    || actual.get(i).side() != expected.get(i).side()) {
                helper.fail("Pyro port " + i + " does not match TileEntityMachinePyroOven.getPorts"); return;
            }
        }
        if (!oven.getSmokePort().pos().equals(absoluteCore.offset(1, 2, 0))
                || oven.getSmokePort().side() != Direction.UP) {
            helper.fail("The smoke port is not the original (x-rot, y+2, z-rot) cell"); return;
        }

        helper.getLevel().destroyBlock(helper.absolutePos(PYRO_CORE.offset(0, 0, 1)), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }

        oven = buildPyro(helper, PYRO_CORE, FACING);
        if (oven == null) { helper.fail("Pyro oven core was not rebuilt"); return; }
        helper.getLevel().destroyBlock(helper.absolutePos(PYRO_CORE), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking the core left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "pyrocoker_layout")
    public static void cokerBuildsAndDismantles(GameTestHelper helper) {
        if (!java.util.Arrays.equals(CokerLayout.DIMENSIONS, new int[]{22, 0, 1, 1, 1, 1}) || CokerLayout.OFFSET != 1) {
            helper.fail("The coker dimensions or offset differ from MachineCoker"); return;
        }
        List<BlockPos> occupied = CokerLayout.occupiedPositions(COKER_CORE);
        if (occupied.size() != 307 || CokerLayout.VOLUME != 307) {
            helper.fail("The coker footprint is " + occupied.size() + " instead of 307"); return;
        }
        if (!occupied.contains(COKER_CORE.offset(2, 1, 2)) || !occupied.contains(COKER_CORE.offset(2, 6, 2))
                || !occupied.contains(COKER_CORE.offset(2, 0, 2)) || occupied.contains(COKER_CORE.offset(2, 7, 2))) {
            helper.fail("The 5 x 5 bulge or the corner columns are not where getAllDimensions puts them"); return;
        }

        CokerEntity coker = buildCoker(helper, COKER_CORE, FACING);
        if (coker == null) { helper.fail("Coker core was not created"); return; }

        int ports = 0;
        for (BlockPos pos : occupied) {
            BlockState state = helper.getLevel().getBlockState(helper.absolutePos(pos));
            if (pos.equals(COKER_CORE)) {
                if (!state.is(PyroCokerRegistration.MACHINE_COKER.get())) { helper.fail("Core block missing"); return; }
                continue;
            }
            if (!state.is(PyroCokerRegistration.MACHINE_COKER_PART.get())) { helper.fail("Part block missing at " + pos); return; }
            if (!CokerPartBlock.core(pos, state).equals(COKER_CORE)) { helper.fail("Part at " + pos + " points at the wrong core"); return; }
            int dx = pos.getX() - COKER_CORE.getX() + CokerLayout.RADIUS;
            int dy = pos.getY() - COKER_CORE.getY();
            int dz = pos.getZ() - COKER_CORE.getZ() + CokerLayout.RADIUS;
            boolean port = CokerLayout.isPortOffset(dx, dy, dz);
            if (state.getValue(CokerPartBlock.PORT) != port) { helper.fail("Wrong port flag at " + pos); return; }
            if (port) {
                if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof CokerPartEntity part)) {
                    helper.fail("Port part at " + pos + " has no proxy entity"); return;
                }
                ports++;
            } else if (helper.getLevel().getBlockEntity(helper.absolutePos(pos)) != null) {
                helper.fail("Non-port shell at " + pos + " carries a block entity"); return;
            }
        }
        if (ports != 4) { helper.fail("Expected four port proxies, found " + ports); return; }

        List<CokerLayout.Port> expected = List.of(
                new CokerLayout.Port(helper.absolutePos(COKER_CORE.offset(-1, 0, -1)), Direction.WEST),
                new CokerLayout.Port(helper.absolutePos(COKER_CORE.offset(-1, 0, -1)), Direction.NORTH),
                new CokerLayout.Port(helper.absolutePos(COKER_CORE.offset(1, 0, -1)), Direction.EAST),
                new CokerLayout.Port(helper.absolutePos(COKER_CORE.offset(1, 0, -1)), Direction.NORTH),
                new CokerLayout.Port(helper.absolutePos(COKER_CORE.offset(1, 0, 1)), Direction.EAST),
                new CokerLayout.Port(helper.absolutePos(COKER_CORE.offset(1, 0, 1)), Direction.SOUTH),
                new CokerLayout.Port(helper.absolutePos(COKER_CORE.offset(-1, 0, 1)), Direction.WEST),
                new CokerLayout.Port(helper.absolutePos(COKER_CORE.offset(-1, 0, 1)), Direction.SOUTH));
        if (!coker.getPorts().equals(expected)) {
            helper.fail("The coker ports differ from TilePortShapes.refinery"); return;
        }

        helper.getLevel().destroyBlock(helper.absolutePos(COKER_CORE.offset(-1, 0, 1)), false);
        for (BlockPos pos : occupied) {
            if (!helper.getLevel().getBlockState(helper.absolutePos(pos)).isAir()) {
                helper.fail("Breaking a shell left " + pos + " behind"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "pyrocoker_layout")
    public static void pyroRecipeTableIsExact(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        expectPyro(helper, level, "solid_fuel_smear", HbmFluids.SMEAR, 14_000, null, 0, "hbm:solid_fuel", 1, null, 0, 60);
        expectPyro(helper, level, "solid_fuel_naphtha", HbmFluids.NAPHTHA, 5_700, null, 0, "hbm:solid_fuel", 1, null, 0, 60);
        expectPyro(helper, level, "solid_fuel_diesel", HbmFluids.DIESEL, 3_600, null, 0, "hbm:solid_fuel", 1, null, 0, 60);
        expectPyro(helper, level, "solid_fuel_lightoil", HbmFluids.LIGHTOIL, 3_600, null, 0, "hbm:solid_fuel", 1, null, 0, 60);
        expectPyro(helper, level, "solid_fuel_kerosene", HbmFluids.KEROSENE, 2_400, null, 0, "hbm:solid_fuel", 1, null, 0, 60);
        expectPyro(helper, level, "solid_fuel_petroleum", HbmFluids.PETROLEUM, 28_000, null, 0, "hbm:solid_fuel", 1, null, 0, 60);
        expectPyro(helper, level, "solid_fuel_aromatics", HbmFluids.AROMATICS, 28_000, null, 0, "hbm:solid_fuel", 1, null, 0, 60);
        expectPyro(helper, level, "solid_fuel_unsaturateds", HbmFluids.UNSATURATEDS, 720, null, 0, "hbm:solid_fuel", 1, null, 0, 60);
        expectPyro(helper, level, "solid_fuel_balefire", HbmFluids.BALEFIRE, 12_000, null, 0, "hbm:solid_fuel_bf", 1, null, 0, 60);
        expectPyro(helper, level, "heavyoil_from_coal_gem", HbmFluids.HYDROGEN, 500, "#forge:gems/coal", 1, null, 0,
                HbmFluids.HEAVYOIL, 1_000, 100);
        expectPyro(helper, level, "heavyoil_from_coal_dust", HbmFluids.HYDROGEN, 500, "#forge:dusts/coal", 1, null, 0,
                HbmFluids.HEAVYOIL, 1_000, 100);
        expectPyro(helper, level, "hydrogen_from_natural_gas", HbmFluids.GAS, 12_000, null, 0, "hbm:ingot_graphite", 1,
                HbmFluids.HYDROGEN, 8_000, 60);
        expectPyro(helper, level, "soot_from_tar", null, 0, "#forge:oil_tar", 4, "hbm:ash_soot", 1,
                HbmFluids.CARBONDIOXIDE, 1_000, 40);

        if (PyroOvenRecipes.find(level, HbmFluids.NONE, new ItemStack(Items.COAL)) != null) {
            helper.fail("A pyrolysis recipe matched without its fluid"); return;
        }
        // The pyrofluids1 slice adds the syngas/coalgas/tetrachloride entries asserted in
        // PyroFluids1GameTests; this slice's original 13 entries are pinned above.
        helper.succeed();
    }

    @GameTest(template = "pyrocoker_layout")
    public static void cokerRecipeTableIsExact(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        expectCoker(helper, level, "heavyoil", HbmFluids.HEAVYOIL, 16_000, "hbm:coke_petroleum", 1, HbmFluids.OIL_COKER, 1_600);
        expectCoker(helper, level, "smear", HbmFluids.SMEAR, 16_000, "hbm:coke_petroleum", 1, HbmFluids.OIL_COKER, 1_600);
        expectCoker(helper, level, "naphtha", HbmFluids.NAPHTHA, 4_100, "hbm:coke_petroleum", 1, HbmFluids.NAPHTHA_COKER, 410);
        expectCoker(helper, level, "diesel", HbmFluids.DIESEL, 1_600, "hbm:coke_petroleum", 1, HbmFluids.NAPHTHA_COKER, 160);
        expectCoker(helper, level, "lightoil", HbmFluids.LIGHTOIL, 1_600, "hbm:coke_petroleum", 1, HbmFluids.GAS_COKER, 160);
        expectCoker(helper, level, "aromatics", HbmFluids.AROMATICS, 32_000, "hbm:coke_petroleum", 1, HbmFluids.GAS_COKER, 3_200);
        expectCoker(helper, level, "bitumen", HbmFluids.BITUMEN, 16_000, "hbm:coke_petroleum", 1, HbmFluids.OIL_COKER, 1_600);
        // pyrofluids1 slice: COALCREOSOTE has its original registerAuto coker entry (250,000 TU bucket).
        expectCoker(helper, level, "coalcreosote", HbmFluids.COALCREOSOTE, 3_200, "hbm:coke_petroleum", 1, HbmFluids.NAPHTHA_COKER, 320);

        if (CokerRecipes.all(level).size() != 33) {
            helper.fail("The coker loaded " + CokerRecipes.all(level).size() + " entries instead of 33"); return;
        }

        // The original AROMATICS entry needs 32,000 mB but the input tank only holds 16,000: the
        // entry exists and is found, yet no state can satisfy it. The port keeps that dead entry.
        CokerEntity coker = buildCoker(helper, COKER_CORE, FACING);
        if (coker == null) { helper.fail("Coker core was not created"); return; }
        coker.tanks[0].setTankType(HbmFluids.AROMATICS);
        coker.tanks[0].setFill(CokerEntity.INPUT_TANK_CAPACITY);
        if (coker.getRecipe() == null) { helper.fail("The AROMATICS coker entry is missing"); return; }
        if (coker.canProcess()) { helper.fail("The oversized AROMATICS entry was made processable"); return; }
        helper.succeed();
    }

    @GameTest(template = "pyrocoker_layout")
    public static void pyroOvenRunsOneExactRecipe(GameTestHelper helper) {
        PyroOvenEntity oven = buildPyro(helper, PYRO_CORE, FACING);
        if (oven == null) { helper.fail("Pyro oven core was not created"); return; }

        oven.tanks[0].setTankType(HbmFluids.HYDROGEN);
        oven.tanks[0].setFill(500);
        oven.power = PyroOvenEntity.MAX_POWER;
        oven.setItem(PyroOvenEntity.SLOT_INPUT, new ItemStack(Items.COAL));

        // 1F / 100F accumulates to 1.0099994F after 101 additions, exactly like the original float.
        for (int tick = 0; tick < 101; tick++) oven.tick();
        if (oven.tanks[0].getFill() != 0 || oven.getItem(PyroOvenEntity.SLOT_INPUT).getCount() != 0) {
            helper.fail("101 ticks did not consume 500 mB hydrogen and one coal: "
                    + oven.tanks[0].getFill() + "/" + oven.getItem(PyroOvenEntity.SLOT_INPUT)); return;
        }
        if (oven.tanks[1].getTankType() != HbmFluids.HEAVYOIL || oven.tanks[1].getFill() != 1_000) {
            helper.fail("The recipe did not produce 1,000 mB heavy oil: " + oven.tanks[1].getTankType()
                    + "/" + oven.tanks[1].getFill()); return;
        }
        if (oven.power != PyroOvenEntity.MAX_POWER - 1_010_000L) {
            helper.fail("101 ticks consumed " + (PyroOvenEntity.MAX_POWER - oven.power) + " HE instead of 1,010,000"); return;
        }
        if (oven.progress != 0F) {
            helper.fail("The oven did not reset its progress after the operation"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "pyrocoker_layout")
    public static void pyroOvenNeedsPowerAndInputs(GameTestHelper helper) {
        PyroOvenEntity oven = buildPyro(helper, PYRO_CORE, FACING);
        if (oven == null) { helper.fail("Pyro oven core was not created"); return; }

        oven.tanks[0].setTankType(HbmFluids.HYDROGEN);
        oven.tanks[0].setFill(1_000);
        oven.setItem(PyroOvenEntity.SLOT_INPUT, new ItemStack(Items.COAL));
        oven.power = PyroOvenEntity.CONSUMPTION - 1;
        for (int tick = 0; tick < 5; tick++) oven.tick();
        if (oven.progress != 0F || oven.power != PyroOvenEntity.CONSUMPTION - 1 || oven.isProgressing) {
            helper.fail("The oven progressed below the 10,000 HE gate"); return;
        }

        oven.power = PyroOvenEntity.CONSUMPTION;
        oven.tick();
        if (oven.progress != 0.01F || oven.power != 0L || !oven.isProgressing) {
            helper.fail("Exactly 10,000 HE did not buy one tick of progress: progress=" + oven.progress
                    + " power=" + oven.power); return;
        }

        oven.power = PyroOvenEntity.MAX_POWER;
        oven.setItem(PyroOvenEntity.SLOT_INPUT, new ItemStack(Items.GUNPOWDER));
        for (int tick = 0; tick < 5; tick++) oven.tick();
        if (oven.progress != 0F || oven.isProgressing) { helper.fail("A wrong input item still progressed"); return; }

        oven.setItem(PyroOvenEntity.SLOT_INPUT, new ItemStack(Items.COAL));
        oven.tanks[0].setFill(499);
        for (int tick = 0; tick < 5; tick++) oven.tick();
        if (oven.progress != 0F || oven.isProgressing) { helper.fail("499 mB of hydrogen still progressed"); return; }

        oven.tanks[0].setFill(500);
        oven.tanks[1].setTankType(HbmFluids.HEAVYOIL);
        oven.tanks[1].setFill(23_500);
        for (int tick = 0; tick < 5; tick++) oven.tick();
        if (oven.progress != 0F || oven.isProgressing) { helper.fail("A full output tank still progressed"); return; }
        helper.succeed();
    }

    @GameTest(template = "pyrocoker_layout")
    public static void pyroOvenUpgradesMatchOriginalFormula(GameTestHelper helper) {
        PyroOvenEntity oven = buildPyro(helper, PYRO_CORE, FACING);
        if (oven == null) { helper.fail("Pyro oven core was not created"); return; }

        if (PyroOvenEntity.getConsumption(0, 0) != 10_000 || PyroOvenEntity.getConsumption(1, 0) != 40_000
                || PyroOvenEntity.getConsumption(2, 0) != 90_000 || PyroOvenEntity.getConsumption(0, 1) != 5_000
                || PyroOvenEntity.getConsumption(0, 3) != 2_500) {
            helper.fail("getConsumption does not match consumption * (speed+1)^2 / (saving+1)"); return;
        }

        oven.setItem(PyroOvenEntity.SLOT_UPGRADE_A, new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()));
        if (oven.upgradeLevel(UpgradeType.SPEED) != 1) { helper.fail("One speed upgrade did not give level 1"); return; }
        oven.setItem(PyroOvenEntity.SLOT_UPGRADE_B, new ItemStack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        // UpgradeManagerNT sums item tiers (1 + 3) and caps at the valid maximum 3, it does not count items.
        if (oven.upgradeLevel(UpgradeType.SPEED) != 3) { helper.fail("Speed tiers 1 + 3 did not give the capped level 3"); return; }
        oven.setItem(PyroOvenEntity.SLOT_UPGRADE_A, new ItemStack(AssemblyRegistration.UPGRADE_OVERDRIVE_1.get()));
        oven.setItem(PyroOvenEntity.SLOT_UPGRADE_B, new ItemStack(AssemblyRegistration.UPGRADE_POWER_1.get()));
        if (oven.upgradeLevel(UpgradeType.SPEED) != 0 || oven.upgradeLevel(UpgradeType.OVERDRIVE) != 1
                || oven.upgradeLevel(UpgradeType.POWER) != 1) {
            helper.fail("The upgrade slots do not count per type"); return;
        }

        // speed 1: 100 - 25 = 75 ticks; hash 40,000 HE per tick.
        oven.setItem(PyroOvenEntity.SLOT_UPGRADE_A, new ItemStack(AssemblyRegistration.UPGRADE_SPEED_1.get()));
        oven.setItem(PyroOvenEntity.SLOT_UPGRADE_B, ItemStack.EMPTY);
        oven.tanks[0].setTankType(HbmFluids.HYDROGEN);
        oven.tanks[0].setFill(500);
        oven.setItem(PyroOvenEntity.SLOT_INPUT, new ItemStack(Items.COAL));
        oven.power = PyroOvenEntity.MAX_POWER;
        oven.tick();
        if (Math.abs(oven.progress - 1F / 75F) > 1.0E-6F || oven.power != PyroOvenEntity.MAX_POWER - 40_000L) {
            helper.fail("Speed 1 did not use the 75-tick / 40,000 HE formula: progress=" + oven.progress
                    + " power=" + oven.power); return;
        }

        // speed 1 + overdrive 1: 75 / 3 = 25 ticks; speed slot + overdrive*2 = 3 -> 160,000 HE per tick.
        oven.setItem(PyroOvenEntity.SLOT_UPGRADE_B, new ItemStack(AssemblyRegistration.UPGRADE_OVERDRIVE_1.get()));
        oven.power = PyroOvenEntity.MAX_POWER;
        oven.progress = 0F;
        oven.tick();
        if (Math.abs(oven.progress - 1F / 25F) > 1.0E-6F || oven.power != PyroOvenEntity.MAX_POWER - 160_000L) {
            helper.fail("Overdrive 1 did not use the /3 duration and (1+2)^2 consumption: progress=" + oven.progress
                    + " power=" + oven.power); return;
        }
        helper.succeed();
    }

    @GameTest(template = "pyrocoker_layout")
    public static void pyroOvenPollutionMatchesOriginal(GameTestHelper helper) {
        PyroOvenEntity oven = buildPyro(helper, PYRO_CORE, FACING);
        if (oven == null) { helper.fail("Pyro oven core was not created"); return; }
        PollutionHandler.clear(helper.getLevel());

        oven.tanks[0].setTankType(HbmFluids.HYDROGEN);
        oven.tanks[0].setFill(500);
        oven.setItem(PyroOvenEntity.SLOT_INPUT, new ItemStack(Items.COAL));
        oven.power = PyroOvenEntity.MAX_POWER;

        for (int tick = 0; tick < 12; tick++) oven.tick();
        if (oven.smoke.getFill() != 48 || oven.isVenting) {
            helper.fail("12 ticks did not fill the 50 mB smoke buffer to 48: " + oven.smoke.getFill()); return;
        }
        if (PollutionHandler.getPollution(helper.getLevel(), helper.absolutePos(PYRO_CORE).getX(),
                helper.absolutePos(PYRO_CORE).getY(), helper.absolutePos(PYRO_CORE).getZ(), PollutionType.SOOT) != 0F) {
            helper.fail("The buffer overflowed before the 13th tick"); return;
        }

        oven.tick();
        float soot = PollutionHandler.getPollution(helper.getLevel(), helper.absolutePos(PYRO_CORE).getX(),
                helper.absolutePos(PYRO_CORE).getY(), helper.absolutePos(PYRO_CORE).getZ(), PollutionType.SOOT);
        if (oven.smoke.getFill() != 50 || !oven.isVenting) {
            helper.fail("The 13th tick did not clamp the smoke buffer at 50 and vent"); return;
        }
        if (Math.abs(soot - 0.02F) > 1.0E-6F) {
            helper.fail("The 13th tick released " + soot + " SOOT instead of 0.02"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "pyrocoker_layout")
    public static void cokerHeatPullMatchesOriginal(GameTestHelper helper) {
        CokerEntity coker = buildCoker(helper, COKER_CORE, FACING);
        if (coker == null) { helper.fail("Coker core was not created"); return; }
        helper.setBlock(COKER_CORE.below(), FireboxRegistration.FIREBOX.get());
        FireboxEntity source = (FireboxEntity) helper.getBlockEntity(COKER_CORE.below());
        if (source == null) { helper.fail("Missing heat source below the coker"); return; }

        // ceil((10,000 - 0) * 0.25) = 2,500; the empty input tank keeps canProcess false.
        source.heatEnergy = 10_000;
        coker.heat = 0;
        coker.tick();
        if (coker.heat != 2_500 || source.getHeatStored() != 7_500) {
            helper.fail("0.25 diffusion did not pull 2,500 TU: coker=" + coker.heat + " source=" + source.getHeatStored()); return;
        }

        // diff == 0 returns before decay.
        source.heatEnergy = 1_234;
        coker.heat = 1_234;
        coker.tick();
        if (coker.heat != 1_234) { helper.fail("Equal source and coker heat decayed the buffer"); return; }

        // Colder source: fall through to the 0.1% decay.
        source.heatEnergy = 1_000;
        coker.heat = 5_000;
        coker.tick();
        if (coker.heat != 4_995 || source.getHeatStored() != 1_000) {
            helper.fail("A colder source did not fall through to decay: " + coker.heat); return;
        }

        // Cap at maxHeat: the original pulls the full ceil(diff * 0.25) and clamps afterwards.
        source.heatEnergy = CokerEntity.MAX_HEAT + 1_000;
        coker.heat = CokerEntity.MAX_HEAT - 5;
        coker.tick();
        if (coker.heat != CokerEntity.MAX_HEAT || source.getHeatStored() != CokerEntity.MAX_HEAT + 748) {
            helper.fail("The pull was not clamped at maxHeat: coker=" + coker.heat + " source=" + source.getHeatStored()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "pyrocoker_layout")
    public static void cokerCokesHeavyOilAtOriginalRate(GameTestHelper helper) {
        CokerEntity coker = buildCoker(helper, COKER_CORE, FACING);
        if (coker == null) { helper.fail("Coker core was not created"); return; }
        coker.tanks[0].setTankType(HbmFluids.HEAVYOIL);
        coker.tanks[0].setFill(16_000);

        coker.heat = CokerEntity.MAX_HEAT;
        coker.tick();
        if (coker.progress != 1_000 || coker.heat != 99_000 || !coker.wasOn) {
            helper.fail("100,000 TU did not burn 1,000 TU into 1,000 progress: " + coker.progress + "/" + coker.heat); return;
        }

        coker.heat = CokerEntity.MAX_HEAT;
        coker.progress = 19_000;
        coker.tick();
        if (coker.progress != 0 || coker.getItem(CokerEntity.SLOT_OUTPUT).getCount() != 1
                || !coker.getItem(CokerEntity.SLOT_OUTPUT).is(PyroCokerRegistration.COKE_PETROLEUM.get())) {
            helper.fail("20,000 progress did not produce one petroleum coke: " + coker.progress + "/"
                    + coker.getItem(CokerEntity.SLOT_OUTPUT)); return;
        }
        if (coker.tanks[0].getFill() != 0 || coker.tanks[1].getTankType() != HbmFluids.OIL_COKER
                || coker.tanks[1].getFill() != 1_600) {
            helper.fail("The operation did not consume 16,000 mB and produce 1,600 mB coker oil: "
                    + coker.tanks[0].getFill() + "/" + coker.tanks[1].getFill()); return;
        }

        coker.tanks[0].setFill(15_999);
        coker.progress = 0;
        coker.heat = CokerEntity.MAX_HEAT;
        coker.tick();
        if (coker.progress != 0) { helper.fail("A 1 mB shortfall still burned heat into progress"); return; }
        if (coker.canProcess()) { helper.fail("15,999 mB was enough for an operation"); return; }
        helper.succeed();
    }

    @GameTest(template = "pyrocoker_layout")
    public static void cokerNeedsHeatAndPollutesOnTheFiveTickGate(GameTestHelper helper) {
        CokerEntity coker = buildCoker(helper, COKER_CORE, FACING);
        if (coker == null) { helper.fail("Coker core was not created"); return; }
        PollutionHandler.clear(helper.getLevel());
        coker.tanks[0].setTankType(HbmFluids.HEAVYOIL);
        coker.tanks[0].setFill(16_000);

        coker.heat = 0;
        for (int tick = 0; tick < 5; tick++) coker.tick();
        if (coker.progress != 0 || coker.wasOn) { helper.fail("The coker progressed without heat"); return; }

        coker.heat = CokerEntity.MAX_HEAT;
        coker.tick();
        if (coker.heat != 99_000 || coker.progress != 1_000) { helper.fail("The burn did not use heat/100"); return; }

        for (int tick = 0; tick < 3; tick++) coker.tick();
        float early = PollutionHandler.getPollution(helper.getLevel(), helper.absolutePos(COKER_CORE).getX(),
                helper.absolutePos(COKER_CORE).getY(), helper.absolutePos(COKER_CORE).getZ(), PollutionType.SOOT);
        if (early != 0F) { helper.fail("Pollution was emitted before the five-tick gate"); return; }

        coker.tick();
        float soot = PollutionHandler.getPollution(helper.getLevel(), helper.absolutePos(COKER_CORE).getX(),
                helper.absolutePos(COKER_CORE).getY(), helper.absolutePos(COKER_CORE).getZ(), PollutionType.SOOT);
        if (Math.abs(soot - 0.2F) > 1.0E-6F) {
            helper.fail("The five-tick gate emitted " + soot + " SOOT instead of 0.2"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void pyroOvenSavesAndLoadsOriginalKeys(GameTestHelper helper) {
        PyroOvenEntity oven = new PyroOvenEntity(BlockPos.ZERO, PyroCokerRegistration.MACHINE_PYROOVEN.get().defaultBlockState());
        oven.power = 1_234_567L;
        oven.progress = 0.5F;
        oven.tanks[0].setTankType(HbmFluids.HYDROGEN);
        oven.tanks[0].setFill(12_345);
        oven.tanks[1].setTankType(HbmFluids.HEAVYOIL);
        oven.tanks[1].setFill(6_789);
        oven.smoke.setFill(42);
        oven.setItem(PyroOvenEntity.SLOT_INPUT, new ItemStack(Items.COAL, 7));

        CompoundTag saved = oven.saveWithFullMetadata();
        if (saved.getLong("power") != 1_234_567L || Float.compare(saved.getFloat("prog"), 0.5F) != 0) {
            helper.fail("The pyro oven NBT does not use the original power/prog keys"); return;
        }
        if (saved.getInt("t0") != 12_345 || saved.getInt("t0_type") != HbmFluids.HYDROGEN.getId()
                || saved.getInt("t1") != 6_789 || saved.getInt("t1_type") != HbmFluids.HEAVYOIL.getId()
                || saved.getInt("smoke0") != 42) {
            helper.fail("The pyro oven NBT does not use the original t0/t1/smoke0 keys"); return;
        }

        PyroOvenEntity loaded = new PyroOvenEntity(BlockPos.ZERO, PyroCokerRegistration.MACHINE_PYROOVEN.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.power != 1_234_567L || Float.compare(loaded.progress, 0.5F) != 0
                || loaded.tanks[0].getTankType() != HbmFluids.HYDROGEN || loaded.tanks[0].getFill() != 12_345
                || loaded.tanks[1].getTankType() != HbmFluids.HEAVYOIL || loaded.tanks[1].getFill() != 6_789
                || loaded.smoke.getFill() != 42 || loaded.getItem(PyroOvenEntity.SLOT_INPUT).getCount() != 7) {
            helper.fail("The pyro oven did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cokerSavesAndLoadsOriginalKeys(GameTestHelper helper) {
        CokerEntity coker = new CokerEntity(BlockPos.ZERO, PyroCokerRegistration.MACHINE_COKER.get().defaultBlockState());
        coker.heat = 98_765;
        coker.progress = 19_999;
        coker.tanks[0].setTankType(HbmFluids.SMEAR);
        coker.tanks[0].setFill(1_234);
        coker.tanks[1].setTankType(HbmFluids.GAS_COKER);
        coker.tanks[1].setFill(4_321);
        coker.setItem(CokerEntity.SLOT_OUTPUT, new ItemStack(PyroCokerRegistration.COKE_PETROLEUM.get(), 3));

        CompoundTag saved = coker.saveWithFullMetadata();
        if (saved.getInt("heat") != 98_765 || saved.getInt("prog") != 19_999) {
            helper.fail("The coker NBT does not use the original heat/prog keys"); return;
        }
        CokerEntity loaded = new CokerEntity(BlockPos.ZERO, PyroCokerRegistration.MACHINE_COKER.get().defaultBlockState());
        loaded.load(saved);
        if (loaded.heat != 98_765 || loaded.progress != 19_999
                || loaded.tanks[0].getTankType() != HbmFluids.SMEAR || loaded.tanks[0].getFill() != 1_234
                || loaded.tanks[1].getTankType() != HbmFluids.GAS_COKER || loaded.tanks[1].getFill() != 4_321
                || loaded.getItem(CokerEntity.SLOT_OUTPUT).getCount() != 3) {
            helper.fail("The coker did not survive save and reload"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void menusKeepOriginalSlots(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();

        PyroOvenEntity oven = new PyroOvenEntity(BlockPos.ZERO, PyroCokerRegistration.MACHINE_PYROOVEN.get().defaultBlockState());
        oven.power = 900_000L;
        oven.progress = 0.25F;
        oven.tanks[0].setFill(24_000);
        oven.tanks[1].setTankType(HbmFluids.HEAVYOIL);
        oven.tanks[1].setFill(12_000);
        PyroOvenMenu pyroMenu = (PyroOvenMenu) oven.createMenu(0, player.getInventory(), player);

        if (pyroMenu.slots.size() != 42) { helper.fail("Pyro menu has " + pyroMenu.slots.size() + " slots instead of 42"); return; }
        int[][] expected = {{152, 72}, {35, 45}, {89, 45}, {8, 72}, {71, 72}, {89, 72}};
        for (int i = 0; i < expected.length; i++) {
            if (pyroMenu.slots.get(i).x != expected[i][0] || pyroMenu.slots.get(i).y != expected[i][1]) {
                helper.fail("Pyro slot " + i + " is at " + pyroMenu.slots.get(i).x + "/" + pyroMenu.slots.get(i).y); return;
            }
        }
        if (pyroMenu.slots.get(2).mayPlace(new ItemStack(Items.BUCKET))) { helper.fail("The pyro output slot accepts items"); return; }
        if (!pyroMenu.slots.get(0).mayPlace(new ItemStack(Items.BUCKET))) { helper.fail("The pyro battery slot rejects items"); return; }
        if (pyroMenu.slots.get(6).x != 8 || pyroMenu.slots.get(6).y != 122 || pyroMenu.slots.get(33).y != 180) {
            helper.fail("The pyro player inventory is not at the original 176 x 204 coordinates"); return;
        }
        if (pyroMenu.power() != 900_000L || pyroMenu.tankFill(0) != 24_000 || pyroMenu.tankFill(1) != 12_000
                || pyroMenu.progress() != 250) {
            helper.fail("The pyro menu split values do not recombine: power=" + pyroMenu.power()
                    + " progress=" + pyroMenu.progress()); return;
        }

        pyroMenu.slots.get(6).set(new ItemStack(Items.COAL, 4));
        pyroMenu.quickMoveStack(player, 6);
        if (!pyroMenu.slots.get(1).getItem().is(Items.COAL)) { helper.fail("Coal was not routed into the pyro input slot"); return; }

        CokerEntity coker = new CokerEntity(BlockPos.ZERO, PyroCokerRegistration.MACHINE_COKER.get().defaultBlockState());
        coker.heat = 65_432;
        coker.progress = 12_345;
        coker.tanks[0].setFill(16_000);
        coker.tanks[1].setTankType(HbmFluids.OIL_COKER);
        coker.tanks[1].setFill(8_000);
        CokerMenu cokerMenu = (CokerMenu) coker.createMenu(0, player.getInventory(), player);

        if (cokerMenu.slots.size() != 38) { helper.fail("Coker menu has " + cokerMenu.slots.size() + " slots instead of 38"); return; }
        if (cokerMenu.slots.get(0).x != 35 || cokerMenu.slots.get(0).y != 72
                || cokerMenu.slots.get(1).x != 97 || cokerMenu.slots.get(1).y != 27) {
            helper.fail("The coker machine slots are not at (35,72)/(97,27)"); return;
        }
        if (cokerMenu.slots.get(1).mayPlace(new ItemStack(Items.BUCKET))) { helper.fail("The coker output slot accepts items"); return; }
        if (cokerMenu.heat() != 65_432 || cokerMenu.progress() != 12_345
                || cokerMenu.tankFill(0) != 16_000 || cokerMenu.tankFill(1) != 8_000) {
            helper.fail("The coker menu split values do not recombine: heat=" + cokerMenu.heat()
                    + " progress=" + cokerMenu.progress()); return;
        }
        cokerMenu.slots.get(2).set(new ItemStack(Items.COAL, 4));
        cokerMenu.quickMoveStack(player, 2);
        if (!cokerMenu.slots.get(2).getItem().is(Items.COAL)) { helper.fail("The coker moved a non-identifier item"); return; }
        helper.succeed();
    }

    @GameTest(template = "pyrocoker_layout")
    public static void pyroOvenTakesPowerThroughItsPort(GameTestHelper helper) {
        UniNodespace.clearAll();
        PyroOvenEntity oven = buildPyro(helper, PYRO_CORE, FACING);
        if (oven == null) { helper.fail("Pyro oven core was not created"); return; }

        PyroOvenLayout.Port port = PyroOvenLayout.ports(PYRO_CORE, FACING).get(0);
        BlockPos cablePos = port.pos().relative(port.side());
        BlockPos sourcePos = cablePos.relative(port.side());
        helper.setBlock(cablePos, EnergyRegistration.RED_CABLE.get());
        helper.setBlock(sourcePos, EnergyRegistration.POWER_TEST_PROVIDER.get());
        CableEntity cable = (CableEntity) helper.getBlockEntity(cablePos);
        PowerTestContent.ProviderEntity source = (PowerTestContent.ProviderEntity) helper.getBlockEntity(sourcePos);
        if (cable == null || source == null) { helper.fail("Missing cable or power source"); return; }
        source.power = 10_000L;
        oven.power = 0;

        // The red cable moves at its own 1,000 HE/t speed, so ten cable ticks deliver the 10,000.
        for (int tick = 0; tick < 20; tick++) {
            cable.tick(helper.getLevel());
            oven.tick();
            UniNodespace.tick(helper.getLevel());
        }
        if (oven.power != 10_000L || source.power != 0L) {
            helper.fail("Power did not flow through the port: oven=" + oven.power + " source=" + source.power); return;
        }
        UniNodespace.clearAll();
        helper.succeed();
    }

    @GameTest(template = "pyrocoker_layout")
    public static void cokerSendsByproductThroughItsPort(GameTestHelper helper) {
        FluidNodespace.clearAll();
        CokerEntity coker = buildCoker(helper, COKER_CORE, FACING);
        if (coker == null) { helper.fail("Coker core was not created"); return; }
        coker.tanks[1].setTankType(HbmFluids.OIL_COKER);
        coker.tanks[1].setFill(5_000);

        CokerLayout.Port port = CokerLayout.ports(COKER_CORE).get(2);
        BlockPos ductPos = port.pos().relative(port.side());
        BlockPos barrelPos = ductPos.relative(port.side());
        helper.setBlock(ductPos, FluidRegistration.FLUID_DUCT.get());
        helper.setBlock(barrelPos, BarrelRegistration.BARREL_STEEL.get());
        FluidDuctEntity duct = (FluidDuctEntity) helper.getBlockEntity(ductPos);
        BarrelEntity barrel = (BarrelEntity) helper.getBlockEntity(barrelPos);
        if (duct == null || barrel == null) { helper.fail("Missing oil duct or barrel"); return; }
        duct.setFluidType(HbmFluids.OIL_COKER);
        barrel.setTankType(HbmFluids.OIL_COKER);
        barrel.tank.setFill(0);

        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(port.pos())) instanceof CokerPartEntity part)
                || part.getFluidCore() != coker) {
            helper.fail("The coker port part does not resolve to the core"); return;
        }

        coker.tick();
        duct.tick(helper.getLevel());
        FluidNodespace.tick(helper.getLevel());
        coker.tick();
        FluidNodespace.tick(helper.getLevel());
        if (barrel.tank.getFill() != 5_000 || coker.tanks[1].getFill() != 0) {
            helper.fail("OIL_COKER did not flow through the port: barrel=" + barrel.tank.getFill()
                    + " coker=" + coker.tanks[1].getFill()); return;
        }
        FluidNodespace.clearAll();
        helper.succeed();
    }

    /// HELPERS ///

    private static void expectId(GameTestHelper helper, Object entry, String path, String kind) {
        ResourceLocation id = kind.equals("block") ? ForgeRegistries.BLOCKS.getKey((Block) entry)
                : ForgeRegistries.ITEMS.getKey((net.minecraft.world.item.Item) entry);
        if (id == null || !id.equals(new ResourceLocation("hbm", path))) {
            helper.fail(kind + " " + path + " is registered as " + id);
        }
    }

    private static void expectPyro(GameTestHelper helper, ServerLevel level, String name, HbmFluid inputFluid,
            int inputAmount, String inputItem, int inputCount, String outputItem, int outputCount,
            HbmFluid outputFluid, int outputAmount, int duration) {
        PyroOvenRecipe recipe = level.getRecipeManager().byKey(new ResourceLocation("hbm", "pyro_oven/" + name))
                .map(value -> (PyroOvenRecipe) value).orElse(null);
        if (recipe == null) { helper.fail("Missing pyro recipe hbm:pyro_oven/" + name); return; }
        if (recipe.duration() != duration) { helper.fail(name + " duration is " + recipe.duration() + " instead of " + duration); return; }
        if (inputFluid != null && (!recipe.hasInputFluid() || recipe.inputFluid().fluid() != inputFluid
                || recipe.inputFluid().amount() != inputAmount)) {
            helper.fail(name + " fluid input is not " + inputAmount + " mB " + inputFluid); return;
        }
        if (inputFluid == null && recipe.hasInputFluid()) { helper.fail(name + " should have no fluid input"); return; }
        if (inputItem != null) {
            if (!recipe.hasInputItem() || recipe.inputItemCount() != inputCount) {
                helper.fail(name + " item input count is not " + inputCount); return;
            }
            if (!recipe.inputItem().toJson().toString().contains(inputItem.startsWith("#")
                    ? inputItem.substring(1) : inputItem)) {
                helper.fail(name + " item input is not " + inputItem + ": " + recipe.inputItem().toJson()); return;
            }
        } else if (recipe.hasInputItem()) {
            helper.fail(name + " should have no item input"); return;
        }
        if (outputItem != null) {
            if (!recipe.hasOutputItem() || !recipe.outputItem().is(ForgeRegistries.ITEMS.getValue(new ResourceLocation(outputItem)))
                    || recipe.outputItem().getCount() != outputCount) {
                helper.fail(name + " does not output " + outputCount + " x " + outputItem); return;
            }
        } else if (recipe.hasOutputItem()) {
            helper.fail(name + " should have no item output"); return;
        }
        if (outputFluid != null && (!recipe.hasOutputFluid() || recipe.outputFluid().fluid() != outputFluid
                || recipe.outputFluid().amount() != outputAmount)) {
            helper.fail(name + " fluid output is not " + outputAmount + " mB " + outputFluid); return;
        }
        if (outputFluid == null && recipe.hasOutputFluid()) { helper.fail(name + " should have no fluid output"); }
    }

    private static void expectCoker(GameTestHelper helper, ServerLevel level, String name, HbmFluid input, int amount,
            String output, int outputCount, HbmFluid byproduct, int byproductAmount) {
        CokerRecipe recipe = level.getRecipeManager().byKey(new ResourceLocation("hbm", "coker/" + name))
                .map(value -> (CokerRecipe) value).orElse(null);
        if (recipe == null) { helper.fail("Missing coker recipe hbm:coker/" + name); return; }
        if (recipe.input() != input || recipe.inputAmount() != amount) {
            helper.fail(name + " input is not " + amount + " mB " + input); return;
        }
        if (!recipe.hasOutput() || !recipe.output().is(ForgeRegistries.ITEMS.getValue(new ResourceLocation(output)))
                || recipe.output().getCount() != outputCount) {
            helper.fail(name + " does not output " + outputCount + " x " + output); return;
        }
        if (!recipe.hasByproduct() || recipe.byproduct().fluid() != byproduct
                || recipe.byproduct().amount() != byproductAmount) {
            helper.fail(name + " byproduct is not " + byproductAmount + " mB " + byproduct); return;
        }
    }

    private static PyroOvenEntity buildPyro(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockPos anchor = core.relative(facing, PyroOvenLayout.OFFSET);
        BlockState state = PyroCokerRegistration.MACHINE_PYROOVEN.get().defaultBlockState().setValue(PyroOvenBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((PyroOvenBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof PyroOvenEntity oven ? oven : null;
    }

    private static CokerEntity buildCoker(GameTestHelper helper, BlockPos core, Direction facing) {
        BlockPos anchor = core.relative(facing);
        BlockState state = PyroCokerRegistration.MACHINE_COKER.get().defaultBlockState().setValue(CokerBlock.FACING, facing);
        helper.getLevel().setBlockAndUpdate(helper.absolutePos(anchor), state);
        BlockState placed = helper.getLevel().getBlockState(helper.absolutePos(anchor));
        ((CokerBlock) placed.getBlock()).setPlacedBy(helper.getLevel(), helper.absolutePos(anchor), placed,
                helper.makeMockPlayer(), ItemStack.EMPTY);
        return helper.getLevel().getBlockEntity(helper.absolutePos(core)) instanceof CokerEntity coker ? coker : null;
    }
}
