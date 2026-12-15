package com.hbm.port.block.powergen2;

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
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilConstructionRecipe;
import com.hbm.port.material.Components;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class Powergen2GameTests {
    private static final BlockPos CORE = new BlockPos(8, 2, 8);

    private static BlockEntity place(GameTestHelper h, Machine kind, BlockPos pos) {
        h.setBlock(pos, kind.block());
        return h.getLevel().getBlockEntity(h.absolutePos(pos));
    }

    @GameTest(template = "powergen_layout")
    public static void machineRegistryAndValues(GameTestHelper h) {
        for (Machine kind : Machine.values()) {
            var block = kind.block();
            var state = block.defaultBlockState();
            h.assertTrue(ForgeRegistries.BLOCKS.getKey(block).toString().equals("hbm:" + kind.id)
                    && block.asItem() != Items.AIR && ForgeRegistries.ITEMS.getKey(block.asItem()).equals(ForgeRegistries.BLOCKS.getKey(block)), kind.id);
            h.assertTrue(state.is(BlockTags.MINEABLE_WITH_PICKAXE) && state.getDestroySpeed(h.getLevel(), h.absolutePos(CORE)) == 5
                    && block.getExplosionResistance() == 10 && state.getSoundType() == SoundType.STONE && state.getLightEmission() == 0, kind.id + " properties");
            BlockEntity tile = place(h, kind, CORE);
            h.assertTrue(tile.getType().isValid(state) && Block.getDrops(state, h.getLevel(), tile.getBlockPos(), tile).get(0).is(block.asItem()), kind.id + " loot");
        }
        h.succeed();
    }

    @GameTest(template = "powergen_layout")
    public static void steamConversionAndBackpressure(GameTestHelper h) {
        Engine e = (Engine) place(h, Machine.STEAM, CORE);
        h.assertTrue(e.tanks[0].getMaxFill() == 2000 && e.tanks[1].getMaxFill() == 20, "Steam capacities");
        e.tanks[0].setFill(2000);
        e.tanks[1].setFill(19);
        e.tick();
        h.assertTrue(e.power == 170 && e.tanks[0].getFill() == 1900 && e.tanks[1].getFill() == 20 && e.acceleration == 0.1F, "Steam ratio");
        e.tick();
        h.assertTrue(e.power == 0 && e.tanks[0].getFill() == 1900 && e.acceleration == 0, "Full exhaust");
        e.tanks[1].setFill(0);
        e.tick();
        h.assertTrue(e.power == 3230 && e.tanks[1].getFill() == 19, "Bulk conversion");
        h.succeed();
    }

    @GameTest(template = "powergen_layout")
    public static void steamThroughDuctAndCable(GameTestHelper h) {
        var level = h.getLevel();
        var block = Machine.STEAM.block();
        block.setPlacedBy(level, h.absolutePos(CORE.south()), block.defaultBlockState(), null, new ItemStack(block));
        Engine engine = (Engine) h.getBlockEntity(CORE);
        BlockPos duct = CORE.above().west(2), cable = duct.south();
        h.setBlock(duct, FluidRegistration.FLUID_DUCT.get());
        h.setBlock(duct.west(), FluidRegistration.FLUID_TEST_PROVIDER.get());
        h.setBlock(cable, EnergyRegistration.RED_CABLE.get());
        h.setBlock(cable.west(), EnergyRegistration.POWER_TEST_RECEIVER.get());
        var pipe = (FluidDuctEntity) h.getBlockEntity(duct);
        var source = (FluidTestContent.ProviderEntity) h.getBlockEntity(duct.west());
        var receiver = (PowerTestContent.ReceiverEntity) h.getBlockEntity(cable.west());
        pipe.setFluidType(HbmFluids.STEAM);
        source.tank.setTankType(HbmFluids.STEAM);
        source.tank.setFill(100);
        receiver.power = 0;
        pipe.tick(level);
        FluidNodespace.tick(level);
        h.assertTrue(source.tank.getFill() == 0 && engine.tanks[0].getFill() == 100, "Steam port transfer");
        engine.tick();
        ((CableEntity) h.getBlockEntity(cable)).tick(level);
        UniNodespace.tick(level);
        h.assertTrue(engine.power == 0 && receiver.power == 170, "Engine cable transfer");
        h.succeed();
    }

    private static void stirling(GameTestHelper h, Machine kind, int limit) {
        HeatExchanger source = (HeatExchanger) place(h, Machine.HEATER, CORE.below());
        Engine e = (Engine) place(h, kind, CORE);
        source.heat = 10 * limit;
        e.tick();
        h.assertTrue(source.heat == 9 * limit && e.power == limit / 2 && e.overspeed == 0, "Heat at limit");
        for (int i = 1; i <= 300; i++) {
            source.heat = 10 * (limit + 1);
            e.tick();
            if (i == 60) h.assertTrue(e.cooldown == 0, "Early warning");
            if (i == 61) h.assertTrue(e.cooldown == 100, "Warning delay");
        }
        h.assertTrue(e.hasCog && e.overspeed == 300, "Early failure");
        source.heat = 10 * (limit + 1);
        e.tick();
        h.assertTrue(!e.hasCog && e.getProviderSpeed() == 0, "Cog failure");
        var pos = e.getBlockPos();
        var state = e.getBlockState();
        h.getLevel().removeBlock(pos, false);
        var drop = Block.getDrops(state, h.getLevel(), pos, e).get(0);
        h.assertTrue(Engine.missing(drop), "Lost missing cog on drop");
        kind.block().setPlacedBy(h.getLevel(), pos.south(), state, null, drop);
        Engine restored = (Engine) h.getLevel().getBlockEntity(pos);
        var gear = new ItemStack(kind == Machine.STIRLING ? Components.GEAR_LARGE.get() : Components.GEAR_LARGE_STEEL.get());
        h.assertTrue(!restored.hasCog && !restored.repair(new ItemStack(Items.STICK)) && restored.repair(gear) && gear.isEmpty(), "Repair");
        h.succeed();
    }

    @GameTest(template = "powergen_layout")
    public static void basicStirlingOverspeed(GameTestHelper h) { stirling(h, Machine.STIRLING, 300); }

    @GameTest(template = "powergen_layout")
    public static void steelStirlingOverspeed(GameTestHelper h) { stirling(h, Machine.STEEL, 1500); }

    @GameTest(template = "powergen_layout")
    public static void creativeStirlingNeedsHeat(GameTestHelper h) {
        Engine e = (Engine) place(h, Machine.CREATIVE, CORE);
        e.tick();
        h.assertTrue(e.power == 0, "Creative heat requirement");
        HeatExchanger source = (HeatExchanger) place(h, Machine.HEATER, CORE.below());
        source.heat = 50009;
        e.tick();
        h.assertTrue(e.power == 5000 && source.heat == 45009 && e.overspeed == 0, "Creative efficiency");
        h.succeed();
    }

    @GameTest(template = "powergen_layout")
    public static void exchangerCyclesAndPersistence(GameTestHelper h) {
        HeatExchanger e = (HeatExchanger) place(h, Machine.HEATER, CORE);
        h.assertTrue(e.tanks[0].getMaxFill() == 24000 && e.tanks[1].getMaxFill() == 24000 && e.amount == 24000 && e.delay == 1, "Defaults");
        e.configure(3, 2);
        e.heat = 1000;
        e.tanks[0].setFill(5);
        e.tick(1);
        h.assertTrue(e.heat == 999 && e.tanks[0].getFill() == 5, "Passive decay");
        e.tick(2);
        h.assertTrue(e.heat == 1898 && e.tanks[1].getFill() == 3, "Cooling cap");
        var saved = e.saveWithoutMetadata();
        e.select(HbmFluids.STEAM);
        e.heat = 0;
        e.tanks[0].setFill(199);
        e.tick(4);
        h.assertTrue(e.heat == 100 && e.tanks[0].getFill() == 99 && e.tanks[1].getFill() == 1, "Steam efficiency");
        e.load(saved);
        h.assertTrue(e.heat == 1898 && e.tanks[0].getFill() == 2 && e.tanks[0].getTankType() == HbmFluids.COOLANT_HOT, "Heater NBT");
        h.succeed();
    }

    private static GasTurbine fueled(GameTestHelper h) {
        GasTurbine t = (GasTurbine) place(h, Machine.GAS, CORE);
        t.tanks[0].setFill(100000);
        t.tanks[1].setFill(16000);
        t.tanks[2].setFill(16000);
        return t;
    }

    @GameTest(template = "powergen_layout")
    public static void turbinePhases(GameTestHelper h) {
        GasTurbine t = fueled(h);
        t.state = -1;
        for (int i = 1; i <= 579; i++) t.tick(i);
        h.assertTrue(t.state == -1 && t.counter == 579 && t.rpm == 9, "Startup length");
        t.tick(580);
        h.assertTrue(t.state == 1 && t.counter == 225 && t.rpm == 10 && t.temp == 300, "Idle");
        t.tanks[1].setFill(0);
        t.tick(581);
        h.assertTrue(t.state == 0 && t.tanks[0].getFill() == 99998, "Final phase tick");
        for (int i = 0; i < 225; i++) t.tick(i);
        h.assertTrue(t.counter == 0 && t.rpm == 0 && t.temp == 0, "Shutdown length");
        h.succeed();
    }

    @GameTest(template = "powergen_layout")
    public static void turbineFuelAndCombinedCycle(GameTestHelper h) {
        GasTurbine t = fueled(h);
        h.assertTrue(t.getMaxPower() == 1000000 && t.tanks[3].getMaxFill() == 160000 && GasTurbine.energy(HbmFluids.GAS) == 75000, "Ratings");
        t.state = 1;
        t.slider = 60;
        t.rpm = 100;
        t.temp = 600;
        t.output = 3750;
        t.tick(10);
        t.tick(11);
        h.assertTrue(t.power == 7500 && t.tanks[0].getFill() == 99895 && t.tanks[1].getFill() == 15999, "Fuel and lube");
        h.assertTrue(t.tanks[2].getFill() == 15990 && t.tanks[3].getFill() == 100, "Steam recovery");
        t.auto = true;
        t.power = 1000000;
        t.tick(12);
        h.assertTrue(t.slider == 59 && t.power == 1000000, "Automatic throttle");
        var saved = t.saveWithoutMetadata();
        t.slider = t.state = 0;
        t.load(saved);
        h.assertTrue(t.slider == 59 && t.state == 1 && t.counter == 225, "Running NBT");
        h.succeed();
    }

    @GameTest(template = "powergen_layout")
    public static void turbinePortsAndDismantling(GameTestHelper h) {
        BlockPos pos = h.absolutePos(CORE);
        var level = h.getLevel();
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            var block = Machine.GAS.block();
            var state = block.defaultBlockState().setValue(MachineBlock.FACING, facing);
            block.setPlacedBy(level, pos.relative(facing), state, null, new ItemStack(block));
            var core = level.getBlockEntity(pos);
            var side = facing.getClockWise();
            if (facing == Direction.SOUTH) h.assertTrue(side == Direction.WEST && level.isEmptyBlock(pos.west(5))
                    && !level.isEmptyBlock(pos.east(5)), "Legacy SOUTH frame");
            var power = (MachinePart.Proxy) level.getBlockEntity(pos.above().relative(side, 4));
            var fluid = (MachinePart.Proxy) level.getBlockEntity(pos.above().relative(side, -5));
            h.assertTrue(power.getEnergyHandler() == core && power.getFluidCore() == null && fluid.getFluidCore() == core, "Ports " + facing);
            var cells = Machine.GAS.cells(pos, facing);
            h.assertTrue(cells.size() == 90 && cells.stream().noneMatch(level::isEmptyBlock), "Footprint");
            level.removeBlock(pos.relative(facing), false);
            h.assertTrue(cells.stream().allMatch(level::isEmptyBlock), "Orphaned turbine");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void constructionAndGearRecovery(GameTestHelper h) {
        var recipes = new ArrayList<AnvilConstructionRecipe>();
        EngineRecipes.appendTo(recipes);
        h.assertTrue(recipes.size() == 7, "Recipe count");
        for (var recipe : recipes) {
            h.assertTrue(recipe.tierLower == 2, "Anvil tier");
            for (var entry : recipe.input) h.assertTrue(!entry.displayStack().isEmpty() && !entry.displayStack().is(Items.BARRIER),
                    "Missing ingredient " + recipe.input.indexOf(entry) + " in recipe " + recipes.indexOf(recipe));
            for (var entry : recipe.output) h.assertTrue(!entry.stack.isEmpty(), "Missing output");
        }
        ItemStack broken = new ItemStack(Machine.STIRLING.block());
        broken.getOrCreateTag().putBoolean("MissingCog", true);
        h.assertTrue(!recipes.get(3).input.get(0).matches(broken) && recipes.get(4).input.get(0).matches(broken)
                && recipes.get(4).output.size() == 3, "Broken engine returned gear");
        h.succeed();
    }
}
