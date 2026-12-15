package com.hbm.port.block.machines5;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.machine.assembly.AssemblyRecipes;
import com.hbm.port.machine.storage.ItemFluidIdentifier;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder("hbm")
@PrefixGameTestTemplate(false)
public final class Machines5GameTests {
    private static final BlockPos POS = new BlockPos(1, 2, 1);

    private static MachineEntity place(GameTestHelper h, Block block) {
        h.setBlock(POS, block);
        return (MachineEntity) h.getBlockEntity(POS);
    }

    @GameTest(template = "empty", batch = "machines5") public static void machines5Registration(GameTestHelper h) {
        var tag = TagKey.create(Registries.BLOCK, new ResourceLocation("hbm", "machines5_mineable"));
        var blocks = List.of(Machines5Registration.LARGE, Machines5Registration.SMALL, Machines5Registration.VACUUM,
                Machines5Registration.SPACER, Machines5Registration.GEO);
        int[] volume = {1053, 475, 81, 9, 108}, radius = {4, 2, 1, 1, 1}, ports = {12, 4, 4, 0, 8};
        for (int i = 0; i < blocks.size(); i++) {
            var b = (MachineBlock) blocks.get(i).get();
            var state = b.defaultBlockState();
            h.assertTrue(b.asItem() == ForgeRegistries.ITEMS.getValue(blocks.get(i).getId()) && state.is(tag), b.model + " registration");
            h.assertTrue(state.is(BlockTags.MINEABLE_WITH_PICKAXE), b.model + " pickaxe");
            h.assertTrue(state.getDestroySpeed(h.getLevel(), h.absolutePos(POS)) == (i == 4 ? 10 : 5)
                    && b.getExplosionResistance() == (i == 2 ? 20 : 10), b.model + " strength");
            h.assertTrue(state.getSoundType() == SoundType.STONE && state.getLightEmission() == 0
                    && state.isCollisionShapeFullBlock(h.getLevel(), h.absolutePos(POS)), b.model + " shape");
            var cells = new HashSet<BlockPos>();
            for (int j = 0; j < b.volume; j++) cells.add(b.offset(j));
            h.assertTrue(b.radius == radius[i] && cells.size() == volume[i] && cells.stream().filter(b::port).count() == ports[i], b.model + " layout");
            var drops = Block.getDrops(state, h.getLevel(), h.absolutePos(POS), null);
            h.assertTrue(drops.size() == 1 && drops.get(0).is(b.asItem()) && drops.get(0).getCount() == 1, b.model + " drop");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines5") public static void machines5LargeTower(GameTestHelper h) {
        var m = place(h, Machines5Registration.LARGE.get());
        h.assertTrue(m.transferFluid(HbmFluids.SPENTSTEAM, 0, 10_001) == 1, "large input");
        m.tick();
        h.assertTrue(m.throughput == 10_000 && m.waterTimer == 20 && m.getFluidAvailable(HbmFluids.WATER, 0) == 10_000, "full conversion");
        m.tick();
        h.assertTrue(m.waterTimer == 19 && m.throughput == 0 && m.tanks[0].getFill() == 0, "timer");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines5") public static void machines5SmallTower(GameTestHelper h) {
        var m = place(h, Machines5Registration.SMALL.get());
        h.assertTrue(m.transferFluid(HbmFluids.SPENTSTEAM, 0, 1001) == 1 && m.tanks[1].getMaxFill() == 1000, "aux capacity");
        m.tanks[1].setFill(999);
        m.tick();
        h.assertTrue(m.throughput == 1 && m.tanks[0].getFill() == 999, "output bound");
        m.useUpFluid(HbmFluids.WATER, 0, 1000);
        m.tick();
        h.assertTrue(m.tanks[1].getFill() == 999 && m.tanks[0].getFill() == 0, "restart");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines5") public static void machines5Spacer(GameTestHelper h) {
        var m = place(h, Machines5Registration.SPACER.get());
        var level = h.getLevel();
        var pos = m.getBlockPos();
        m.machine.setPlacedBy(level, pos, m.getBlockState(), h.makeMockPlayer(), new ItemStack(m.machine));
        h.assertTrue(m.machine.getTicker(level, m.getBlockState(), Machines5Registration.ENTITY.get()) == null && m.tanks.length == 0, "passive");
        for (var p : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
            h.assertTrue(level.getBlockState(p).is(m.machine) && m.machine.root(level, p, level.getBlockState(p)) == m, "separator cell");
        }
        level.removeBlock(pos.east(), false);
        h.assertTrue(level.isEmptyBlock(pos) && level.isEmptyBlock(pos.west()), "part teardown");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines5") public static void machines5RefineryPorts(GameTestHelper h) {
        var m = place(h, Machines5Registration.VACUUM.get());
        var pos = m.getBlockPos();
        var level = h.getLevel();
        m.machine.setPlacedBy(level, pos, m.getBlockState(), h.makeMockPlayer(), new ItemStack(m.machine));
        var corner = (MachinePort) level.getBlockEntity(pos.east().south());
        h.assertTrue(corner.getFluidCore() == m && corner.getEnergyHandler() == m && level.getBlockEntity(pos.east()) == null, "proxy");
        h.assertTrue(!m.canConnect(Direction.DOWN) && m.canConnect(Direction.UP) && m.getMaxPower() == 1_000_000, "power");
        h.assertTrue(m.transferFluid(HbmFluids.OIL, 0, 100) == 100 && m.transferFluid(HbmFluids.OIL, 2, 64_001) == 1, "pressure 2");
        var drop = Block.getDrops(m.getBlockState(), level, pos, m).get(0);
        level.removeBlock(pos, false);
        var restored = place(h, Machines5Registration.VACUUM.get());
        restored.machine.setPlacedBy(level, pos, restored.getBlockState(), h.makeMockPlayer(), drop);
        h.assertTrue(restored.tanks[0].getFill() == 64_000 && restored.tanks[0].getPressure() == 2, "persistent drop");
        level.removeBlock(pos, false);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines5") public static void machines5RefineryFractions(GameTestHelper h) {
        var m = place(h, Machines5Registration.VACUUM.get());
        m.setPower(9999);
        m.tanks[0].setFill(100);
        m.tick();
        h.assertTrue(!m.running && m.tanks[0].getFill() == 100, "minimum power");
        m.transferPower(1);
        m.tick();
        int[] amounts = {40, 25, 20, 15};
        for (int i = 0; i < 4; i++) h.assertTrue(m.sending[i].getFill() == amounts[i] && m.sending[i].getMaxFill() == 24_000, "fraction " + i);
        h.assertTrue(m.running && m.getPower() == 0 && m.tanks[0].getFill() == 0 && m.tanks[4].getTankType() == HbmFluids.SOURGAS, "oil batch");
        m.setPower(10_000);
        m.tanks[0].setFill(100);
        m.tanks[4].setFill(23_986);
        m.tick();
        h.assertTrue(!m.running && m.tanks[0].getFill() == 100 && m.getPower() == 10_000, "atomic output check");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines5") public static void machines5RefineryMenu(GameTestHelper h) {
        var m = place(h, Machines5Registration.VACUUM.get());
        var player = h.makeMockPlayer();
        var menu = new VacuumMenu(1, player.getInventory(), m);
        var center = m.getBlockPos().getCenter();
        player.setPos(center.add(12, 0, 0));
        h.assertTrue(menu.stillValid(player), "12 block range");
        player.setPos(center.add(12.01, 0, 0));
        h.assertTrue(!menu.stillValid(player), "outside menu range");
        h.assertTrue(menu.slots.size() == 48 && !menu.getSlot(1).isActive() && !menu.getSlot(2).isActive()
                && !menu.getSlot(4).mayPlace(new ItemStack(Items.BUCKET)) && menu.getSlot(11).x == 26 && menu.getSlot(11).y == 108, "slots");
        m.inventory.setItem(11, ItemFluidIdentifier.create(HbmFluids.OIL_DS, HbmFluids.NONE));
        m.tick();
        m.transferFluid(HbmFluids.OIL_DS, 2, 100);
        m.setPower(10_001);
        m.tick();
        var copy = new MachineEntity(m.getBlockPos(), m.getBlockState());
        copy.load(m.saveWithoutMetadata());
        h.assertTrue(copy.tanks[4].getTankType() == HbmFluids.REFORMGAS && copy.tanks[4].getFill() == 15
                && copy.getPower() == 1 && !copy.inventory.getItem(11).isEmpty(), "desulfurized batch reload");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines5") public static void machines5GeothermalScan(GameTestHelper h) {
        var level = h.getLevel();
        // The flat test world can put the template below the legacy y=0 cutoff.
        var core = h.absolutePos(POS).atY(210);
        var below = core.below();
        level.setBlockAndUpdate(core, Machines5Registration.GEO.get().defaultBlockState());
        var m = (MachineEntity) level.getBlockEntity(core);
        m.scan(100);
        int initial = m.bufferedHeat;
        level.setBlockAndUpdate(below, Blocks.LAVA.defaultBlockState());
        m.scan(110);
        h.assertTrue(m.bufferedHeat == initial + 5, "lava");
        level.setBlockAndUpdate(below, Blocks.AIR.defaultBlockState());
        h.assertTrue(level.isEmptyBlock(below), "lava cleared before rescan");
        m.scan(111);
        h.assertTrue(m.bufferedHeat >= initial + 5, "cached layer");
        int before = m.bufferedHeat;
        m.scan(120);
        h.assertTrue(m.bufferedHeat == before - 5, "rescan after lava removal");
        h.assertTrue(m.machine.port(new BlockPos(0, 11, 1)) && !m.machine.port(new BlockPos(1, 10, 0)), "roof ports");
        level.removeBlock(core, false);
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines5") public static void machines5GeothermalHeating(GameTestHelper h) {
        var m = place(h, Machines5Registration.GEO.get());
        h.assertTrue(!m.canConnect(HbmFluids.OIL, Direction.UP) && m.canConnect(HbmFluids.OIL, Direction.SOUTH), "horizontal");
        m.bufferedHeat = 29;
        m.tanks[0].setFill(3);
        m.heatFluid();
        h.assertTrue(m.tanks[0].getFill() == 1 && m.tanks[1].getFill() == 2 && m.tanks[1].getTankType() == HbmFluids.HOTOIL, "10 TU per oil");
        m.tanks[1].setFill(24_000);
        m.heatFluid();
        h.assertTrue(m.tanks[0].getFill() == 1 && m.tanks[0].getMaxFill() == 24_000, "output capacity");
        m.tanks[0].setTankType(HbmFluids.SPENTSTEAM);
        m.heatFluid();
        h.assertTrue(m.tanks[0].getTankType().isNone() && m.tanks[1].getTankType().isNone(), "invalid heat step");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines5") public static void machines5AdditionalHeatSteps(GameTestHelper h) {
        var m = place(h, Machines5Registration.GEO.get());
        for (var input : List.of(HbmFluids.CRACKOIL, HbmFluids.BLOOD)) {
            boolean oil = input == HbmFluids.CRACKOIL;
            m.tanks[0].setTankType(input);
            m.tanks[0].setFill(2);
            m.bufferedHeat = oil ? 9 : 499;
            m.heatFluid();
            h.assertTrue(m.tanks[1].getFill() == 0, "below threshold");
            m.bufferedHeat++;
            m.heatFluid();
            h.assertTrue(m.tanks[0].getFill() == 1 && m.tanks[1].getFill() == 1
                    && m.tanks[1].getTankType() == (oil ? HbmFluids.HOTCRACKOIL : HbmFluids.BLOOD_HOT), "heat threshold");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines5") public static void machines5Recipes(GameTestHelper h) {
        var recipes = AnvilRecipes.selectableRecipes();
        for (var b : List.of(Machines5Registration.SMALL, Machines5Registration.LARGE)) {
            var recipe = recipes.stream().filter(r -> r.getDisplay().is(b.get().asItem())).findFirst().orElseThrow();
            boolean large = b == Machines5Registration.LARGE;
            h.assertTrue(recipe.tierLower == (large ? 4 : 3) && recipe.input.get(2).stacksize == (large ? 16 : 4), "anvil " + b.getId());
        }
        for (var b : List.of(Machines5Registration.VACUUM, Machines5Registration.GEO)) {
            var recipe = AssemblyRecipes.available(h.getLevel(), null).stream().filter(r -> r.output().is(b.get().asItem())).findFirst().orElseThrow();
            h.assertTrue(recipe.power() == 100 && recipe.duration() == 200 && recipe.inputCount() == (b == Machines5Registration.GEO ? 6 : 7), "assembly");
            for (int i = 0; i < recipe.inputCount(); i++) h.assertTrue(recipe.input(i).getItems().length > 0, "missing input " + i);
        }
        var spacer = h.getLevel().getRecipeManager().byKey(Machines5Registration.SPACER.getId()).orElseThrow();
        h.assertTrue(spacer.getIngredients().size() == 3 && spacer.getIngredients().get(0).test(new ItemStack(Items.IRON_BARS)), "BHB");
        h.succeed();
    }
}
