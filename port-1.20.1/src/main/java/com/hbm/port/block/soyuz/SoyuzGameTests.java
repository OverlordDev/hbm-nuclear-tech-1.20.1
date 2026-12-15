package com.hbm.port.block.soyuz;

import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.soyuz.SoyuzPadEntity.SoyuzStatus;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder("hbm")
@PrefixGameTestTemplate(false)
public final class SoyuzGameTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    private static ItemStack stack(String name) {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", name)));
    }

    private static PadEntity pad(GameTestHelper h, Block block) {
        PadEntity pad = (PadEntity) SoyuzInventory.create(h.absolutePos(POS), block.defaultBlockState());
        pad.setLevel(h.getLevel());
        pad.setItem(0, stack(pad.layout == Layout.LAMBDA ? "missile_lambda" : "missile_soyuz"));
        pad.setItem(pad.layout == Layout.LAMBDA ? 1 : 2, stack("sat_mapper"));
        pad.power = 1_000_000;
        return pad;
    }

    @GameTest(template = "empty", batch = "soyuz1")
    public static void soyuzRegistrationAndProperties(GameTestHelper h) {
        for (String id : List.of("launchpad_lambda", "launchpad_soyuz", "soyuz_launcher", "soyuz_capsule", "struct_soyuz_core")) {
            Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation("hbm", id));
            h.assertTrue(block instanceof SoyuzBlock && stack(id).is(block.asItem()), id);
            var state = block.defaultBlockState();
            h.assertTrue(state.getDestroySpeed(h.getLevel(), POS) == 5 && block.getExplosionResistance() == 10
                    && state.getLightEmission() == 0 && SoyuzRegistration.TILE.get().isValid(state), id + " properties");
        }
        for (String id : List.of("struct_launcher", "struct_scaffold")) {
            h.assertTrue(h.getLevel().getRecipeManager().byKey(new ResourceLocation("hbm", id)).isPresent(), id);
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "soyuz1")
    public static void soyuzAssemblyPack(GameTestHelper h) throws IOException {
        var path = ModList.get().getModFileById("hbm").getFile().findResource("soyuz1");
        try (var resources = new PathPackResources("soyuz1", path, true)) {
            h.assertTrue(resources.getRootResource("pack.mcmeta") != null, "assembly pack metadata");
            var file = resources.getResource(PackType.SERVER_DATA, new ResourceLocation("hbm", "recipes/assembly/launchpad_lambda.json"));
            try (var reader = new InputStreamReader(file.get(), StandardCharsets.UTF_8)) {
                var r = new AssemblyRecipe.Serializer().fromJson(new ResourceLocation("hbm", "assembly/launchpad_lambda"), GsonHelper.parse(reader));
                h.assertTrue(r.output().is(SoyuzRegistration.LAMBDA.get().asItem()) && r.duration() == 1200 && r.power() == 5000
                        && r.inputCount() == 5 && r.count(0) == 64 && r.count(1) == 24 && r.count(2) == 4
                        && r.count(3) == 1 && r.count(4) == 1, "Lambda assembly inputs and cost");
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "soyuz1")
    public static void soyuzRotatedExtentsAndPorts(GameTestHelper h) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            var lambda = Layout.LAMBDA.cells(BlockPos.ZERO, dir);
            h.assertTrue(lambda.size() == 554 && !lambda.contains(BlockPos.ZERO.above(2)), "Lambda silo rim");
            var cells = Layout.SOYUZ.cells(BlockPos.ZERO, dir);
            var end = BlockPos.ZERO.relative(dir, 2).relative(dir.getCounterClockWise(), 58);
            h.assertTrue(cells.contains(end.above()) && !cells.contains(end.above(2)), "Soyuz rails");
            h.assertTrue(cells.contains(BlockPos.ZERO.relative(dir, -4).relative(dir.getCounterClockWise(), -5).above(53)), "tower");
        }
        h.assertTrue(Layout.LAMBDA.port(7, 1, -6) && !Layout.LAMBDA.port(7, 1, -1) && Layout.SOYUZ.port(-10, 1, -9), "ports");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "soyuz1")
    public static void lambdaPowerAndErection(GameTestHelper h) {
        var p = (LambdaPadEntity) pad(h, SoyuzRegistration.LAMBDA.get());
        p.power = 9999;
        p.update();
        h.assertTrue(p.power == 9999 && p.finishedAllMoving(), "power gate");
        for (int i = 0; i < 500 && !p.erected; i++) {
            p.power = p.getMaxPower();
            p.update();
        }
        h.assertTrue(p.power == 990_000 && p.erected && p.erectorCenter() && p.doorsClosed() && p.rotorUp(), "erection sequence");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "soyuz1")
    public static void lambdaPropellantsAndPayload(GameTestHelper h) {
        var p = (LambdaPadEntity) pad(h, SoyuzRegistration.LAMBDA.get());
        h.assertTrue(p.tanks[0].getTankType() == HbmFluids.GASOLINE_LEADED && p.tanks[1].getTankType() == HbmFluids.PEROXIDE, "propellants");
        h.assertTrue(p.tanks[0].getMaxFill() == 64_000 && !p.canPlaceItem(1, stack("sat_gerald")), "orbiter restriction");
        p.tanks[0].setFill(24_000);
        p.tanks[1].setFill(23_999);
        h.assertTrue(!p.canLaunch(), "short peroxide");
        p.tanks[1].setFill(24_000);
        p.erected = true;
        p.launch();
        h.assertTrue(p.countdown == 200, "Lambda countdown");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "soyuz1")
    public static void soyuzFuelingAndCountdown(GameTestHelper h) {
        var p = (SoyuzPadEntity) pad(h, SoyuzRegistration.SOYUZ.get());
        for (int i = 0; i < 510; i++) {
            p.power = 1_000_000;
            p.update();
        }
        h.assertTrue(p.soyuzStatus == SoyuzStatus.FUELING && p.fuelCountdown == 300, "wait for fuel");
        h.assertTrue(p.tanks[0].getTankType() == HbmFluids.KEROSENE_REFORM && p.tanks[1].getTankType() == HbmFluids.OXYGEN, "Soyuz tanks");
        for (var tank : p.tanks) tank.setFill(100_000);
        for (int i = 0; i < 301; i++) {
            p.power = 1_000_000;
            p.update();
        }
        h.assertTrue(p.soyuzStatus == SoyuzStatus.READY, "ready");
        p.launch();
        h.assertTrue(p.soyuzStatus == SoyuzStatus.LAUNCHING && p.countdown == 600, "launch timer");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "soyuz1")
    public static void soyuzCargoAndLander(GameTestHelper h) {
        var p = pad(h, SoyuzRegistration.SOYUZ.get());
        for (var tank : p.tanks) tank.setFill(100_000);
        p.setItem(2, stack("sat_gerald"));
        h.assertTrue(!p.canLaunch(), "Gerald needs a lander");
        p.setItem(3, stack("missile_soyuz_lander"));
        h.assertTrue(p.canLaunch(), "lander loaded");
        p.cargoMode = true;
        p.targetX = p.targetZ = 0;
        h.assertTrue(!p.canLaunch(), "empty hold");
        p.setItem(26, new ItemStack(Items.APPLE));
        h.assertTrue(p.canLaunch() && !p.canPlaceItem(9, p.getItem(0)), "last cargo slot and rocket exclusion");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "soyuz1")
    public static void legacyOxygenOmissionAndReset(GameTestHelper h) {
        var p = pad(h, SoyuzRegistration.LEGACY.get());
        p.tanks[0].setFill(128_000);
        p.power = 750_000;
        h.assertTrue(p.canLaunch() && !p.hasAllFuel(), "original hasRocket check occurs twice");
        p.launch();
        p.update();
        h.assertTrue(p.countdown == 599, "legacy countdown");
        p.power--;
        p.update();
        h.assertTrue(!p.starting && p.countdown == 600, "power loss resets launch");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "soyuz1")
    public static void legacyConstructionAndDrops(GameTestHelper h) {
        int[] counts = new int[3];
        for (int i = 0; i < Layout.COMPONENTS.length; i++) {
            int[] b = Layout.COMPONENTS[i];
            counts[i < 5 ? 0 : i < 11 ? 1 : 2] += (b[3]-b[0]+1)*(b[4]-b[1]+1)*(b[5]-b[2]+1);
        }
        h.assertTrue(counts[0] == 414 && counts[1] == 294 && counts[2] == 447, "assembly materials");
        var state = SoyuzRegistration.LEGACY.get().defaultBlockState();
        var drops = Block.getDrops(state, h.getLevel(), h.absolutePos(POS), null);
        for (String id : List.of("struct_launcher", "struct_scaffold", "concrete_smooth", "struct_soyuz_core")) {
            int expected = switch (id) { case "struct_launcher" -> 414; case "struct_scaffold" -> 447; case "concrete_smooth" -> 294; default -> 1; };
            h.assertTrue(drops.stream().filter(s -> s.is(stack(id).getItem())).mapToInt(ItemStack::getCount).sum() == expected, id);
        }
        h.assertTrue(Block.getDrops(state.setValue(SoyuzBlock.PART, true), h.getLevel(), h.absolutePos(POS), null).isEmpty(), "duplicate drops");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "soyuz1")
    public static void capsuleLandingAndPersistence(GameTestHelper h) {
        h.setBlock(POS, Blocks.STONE);
        var p = h.absolutePos(POS);
        Flight flight = new Flight(SoyuzRegistration.DESCENT.get(), h.getLevel());
        flight.setPos(p.getX()+0.5, p.getY()+1, p.getZ()+0.5);
        flight.skin(2);
        flight.payload.set(17, new ItemStack(Items.APPLE, 13));
        flight.tick();
        var capsule = (SoyuzInventory) h.getLevel().getBlockEntity(p.above());
        var copy = SoyuzInventory.create(p.above(), capsule.getBlockState());
        copy.load(capsule.saveWithoutMetadata());
        h.assertTrue(copy.getContainerSize() == 19 && copy.getItem(17).getCount() == 13 && PadEntity.skin(copy.getItem(18)) == 2, "cargo and skin");
        var handler = capsule.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.DOWN).orElseThrow(IllegalStateException::new);
        h.assertTrue(handler.extractItem(17, 13, true).getCount() == 13, "hopper retrieval");
        h.succeed();
    }
}
