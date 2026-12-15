package com.hbm.port.block.pile;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.oreproc.CrystallizerRecipes;
import com.hbm.port.block.pile.Channel.Kind;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.machine.assembly.AssemblyRecipes;
import com.hbm.port.material.tool.special.SpecialToolType;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class PileGameTests {
    private static BlockPos center(GameTestHelper h) { return h.absolutePos(new BlockPos(6, 3, 6)); }
    private static ResourceLocation id(String name) { return new ResourceLocation("hbm", name); }
    private static LegacyEntity put(GameTestHelper h, BlockPos p, Kind k, int m) {
        h.getLevel().setBlockAndUpdate(p, k.state(m));
        return (LegacyEntity) h.getLevel().getBlockEntity(p);
    }

    @GameTest(template = "zirnox_layout")
    public static void pileRegistrationAndProperties(GameTestHelper h) {
        var tag = TagKey.create(Registries.BLOCK, id("pile1_mineable"));
        h.assertTrue(PileRegistration.BLOCKS.getEntries().size() == 12, "block count");
        for (var entry : PileRegistration.BLOCKS.getEntries()) {
            Block b = entry.get();
            BlockState s = b.defaultBlockState();
            h.assertTrue(s.is(tag) && s.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE)
                    && ForgeRegistries.ITEMS.getValue(entry.getId()) == b.asItem() && b.asItem() != Items.AIR, "tag/item " + entry.getId());
            h.assertTrue(s.getDestroySpeed(h.getLevel(), center(h)) == (b instanceof PileBlock ? 15 : 5) && b.getExplosionResistance() == 10, "strength " + entry.getId());
            h.assertTrue(s.getLightEmission() == 0 && s.getSoundType() == SoundType.METAL && s.isCollisionShapeFullBlock(h.getLevel(), center(h)), "shape/light/sound " + entry.getId());
            if (b instanceof Graphite) h.assertTrue(s.getFireSpreadSpeed(h.getLevel(), center(h), Direction.UP) == 30
                    && s.getFlammability(h.getLevel(), center(h), Direction.UP) == 5, "fire " + entry.getId());
        }
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void pileLegacyDrops(GameTestHelper h) {
        for (Kind k : Kind.values()) for (int m : new int[]{1, 5, 13}) {
            var drops = Block.getDrops(k.state(m), h.getLevel(), center(h), null);
            boolean rod = k != Kind.DRILLED && k != Kind.FUEL;
            h.assertTrue(drops.size() == 1 + (rod ? 1 : 0) + ((m & 4) >> 2), "drop count " + k + m);
            h.assertTrue(drops.get(0).is(PileRegistration.item("ingot_graphite")) && drops.get(0).getCount() == 8, "graphite " + k);
            if (rod) h.assertTrue(drops.stream().anyMatch(s -> s.is(PileRegistration.item(k.rod))), "rod " + k);
        }
        h.assertTrue(Block.getDrops(PileBlock.state(1), h.getLevel(), center(h), null).isEmpty(), "core loot");
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void pileSleeveAndRichRod(GameTestHelper h) {
        var player = h.makeMockPlayer();
        var l = h.getLevel();
        BlockPos p = center(h);
        put(h, p, Kind.DRILLED, 2);
        for (String name : List.of("shell_aluminium", "pile_rod_pu239")) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(PileRegistration.item(name)));
            for (Direction side : List.of(Direction.UP, Direction.WEST)) {
                l.getBlockState(p).use(l, player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(p), side, p, false));
                h.assertTrue(player.getMainHandItem().isEmpty() == (side == Direction.WEST), name + " face");
            }
        }
        h.assertTrue(l.getBlockState(p) == Kind.FUEL.state(14) && ((LegacyEntity) l.getBlockEntity(p)).progress == 49000, "rich rod");
        ((Channel) Kind.FUEL.block.get()).onToolUse(l, player, p, Direction.WEST, 0, 0, 0, SpecialToolType.SCREWDRIVER);
        h.assertTrue(l.getBlockState(p) == Kind.DRILLED.state(6), "sleeve retained");
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void pileRayAndDetector(GameTestHelper h) {
        BlockPos p = center(h);
        LegacyEntity source = put(h, p, Kind.SOURCE, 2);
        put(h, p.east(), Kind.ROD, 10);
        LegacyEntity fuel = put(h, p.east(3), Kind.FUEL, 2);
        source.ray(new Vec3(1, 0, 0), 10);
        h.assertTrue(fuel.neutrons == 0, "ray stops at missing tile");
        LegacyEntity detector = put(h, p.east(), Kind.DETECTOR, 10);
        put(h, p.east(2), Kind.ROD, 10);
        source.ray(new Vec3(1, 0, 0), 10.5);
        h.assertTrue(fuel.neutrons == 10 && detector.neutrons == 10, "cumulative ray and floor");
        detector.tick();
        h.assertTrue(h.getLevel().getBlockState(p.east(2)) == Kind.ROD.state(2), "detector chain");
        detector.tick();
        h.assertTrue(h.getLevel().getBlockState(p.east()) == Kind.DETECTOR.state(2), "one tick hold");
        detector.tick();
        h.assertTrue(h.getLevel().getBlockState(p.east(2)) == Kind.ROD.state(10), "release");
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void pileLegacyHeatAndBreeding(GameTestHelper h) {
        BlockPos p = center(h);
        LegacyEntity e = put(h, p, Kind.FUEL, 4);
        e.heat = 200;
        e.neutrons = 20;
        e.tick();
        h.assertTrue(e.heat == 205 && e.progress == 18, "sleeve cooling and heat feedback");
        e.applyFan();
        h.assertTrue(e.heat == 199, "fan");
        e.heat = 0;
        e.progress = 48999;
        e.neutrons = 1;
        e.tick();
        h.assertTrue(e.getBlockState() == Kind.FUEL.state(12) && e.getBlockState().getAnalogOutputSignal(h.getLevel(), p) == 15, "rich threshold");
        e.progress = 49999;
        e.neutrons = 1;
        e.tick();
        h.assertTrue(h.getLevel().getBlockState(p) == Kind.PLUTONIUM.state(4), "plutonium");
        e = put(h, p, Kind.LITHIUM, 6);
        e.progress = 29999;
        e.neutrons = 1;
        e.tick();
        h.assertTrue(h.getLevel().getBlockState(p) == Kind.TRITIUM.state(6), "tritium");
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void pilePushMovesFuelData(GameTestHelper h) {
        BlockPos p = center(h);
        LegacyEntity e = put(h, p, Kind.FUEL, 6);
        e.progress = 123;
        e.heat = 74;
        put(h, p.east(), Kind.DRILLED, 2);
        h.assertTrue(((Channel) Kind.FUEL.block.get()).insertItem(h.getLevel(), p, Direction.EAST, new ItemStack(PileRegistration.item("pile_rod_source"))), "push");
        LegacyEntity moved = (LegacyEntity) h.getLevel().getBlockEntity(p.east());
        h.assertTrue(h.getLevel().getBlockState(p) == Kind.SOURCE.state(6) && moved.getBlockState() == Kind.FUEL.state(2)
                && moved.progress == 123 && moved.heat == 74, "stationary sleeve and moving NBT");
        h.succeed();
    }

    private static Simulation form(GameTestHelper h) {
        var l = h.getLevel();
        BlockPos p = center(h).north(2);
        PileBrick b = (PileBrick) PileRegistration.BRICK.get();
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-2, -2, 0), p.offset(2, 2, 4))) l.setBlockAndUpdate(q.immutable(), b.defaultBlockState());
        b.onToolUse(l, h.makeMockPlayer(), p, Direction.NORTH, 0, 0, 0, SpecialToolType.HAND_DRILL);
        h.assertTrue(l.getBlockState(p) == PileBlock.state(1) && l.getBlockState(p.east(2)) == PileBlock.state(8), "core and edge");
        return ((PileEntity) l.getBlockEntity(p)).sim;
    }

    @GameTest(template = "zirnox_layout")
    public static void pileDrillAndPersist(GameTestHelper h) {
        Simulation s = form(h);
        BlockPos p = s.owner.getBlockPos().east();
        var player = h.makeMockPlayer();
        h.assertTrue(!s.drill(p.east(), Direction.SOUTH, player) && s.drill(p, Direction.SOUTH, player), "edge and bore");
        h.assertTrue(!s.drill(center(h).west(2), Direction.EAST, player), "intersection");
        h.assertTrue(h.getLevel().getBlockState(p.south(4)) == PileBlock.state(4), "outlet");
        s.fuel.get(0).push(new ItemStack(Rod.RA226BE.item.get()));
        s.tick();
        Simulation saved = new Simulation(s.owner, s.owner.saveWithoutMetadata());
        var bore = saved.fuel.get(0);
        h.assertTrue(bore.incoming == 1 && bore.heat == 20 && bore.rods[0].is(Rod.RA226BE.item.get()) && bore.length == 5, "channel NBT");
        h.assertTrue(s.drill(p, Direction.SOUTH, player) && s.fuel.isEmpty() && h.getLevel().getBlockState(p) == PileBlock.state(0), "undrill");
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void pileDismantling(GameTestHelper h) {
        Simulation s = form(h);
        BlockPos core = s.owner.getBlockPos();
        h.getLevel().removeBlock(core.east(), false);
        h.runAfterDelay(3, () -> {
            for (BlockPos q : BlockPos.betweenClosed(core.offset(-2, -2, 0), core.offset(2, 2, 4))) {
                h.assertTrue(h.getLevel().getBlockState(q).is(PileRegistration.BRICK.get()), "brick restored at " + q);
            }
            h.succeed();
        });
    }

    @GameTest(template = "zirnox_layout")
    public static void pileActuators(GameTestHelper h) {
        Simulation s = form(h);
        var player = h.makeMockPlayer();
        BlockPos p = s.owner.getBlockPos().east();
        BlockPos vent = center(h).west(2).above(), control = center(h).west().above(2).north();
        h.assertTrue(s.drill(p, Direction.SOUTH, player) && s.drill(vent, Direction.EAST, player) && s.drill(control, Direction.DOWN, player), "three bores");
        BlockPos[] positions = {p.north(), vent.west(), control.above()};
        int[] metas = {0, 6, 8};
        DeviceEntity[] devices = new DeviceEntity[3];
        for (int i = 0; i < 3; i++) {
            BlockState state = PileRegistration.DEVICE.get().defaultBlockState().setValue(PileDevice.META, metas[i]);
            h.getLevel().setBlockAndUpdate(positions[i], state);
            devices[i] = (DeviceEntity) h.getLevel().getBlockEntity(positions[i]);
            h.assertTrue(Block.getDrops(state, h.getLevel(), positions[i], devices[i]).get(0).is(PileRegistration.item(PileDevice.ids.get(i))), "device loot " + i);
        }
        devices[0].stack = new ItemStack(Rod.NU.item.get());
        devices[0].loading = true;
        for (int i = 0; i < 22; i++) devices[0].tick();
        h.assertTrue(s.fuel.get(0).rods[0].is(Rod.NU.item.get()) && devices[0].stack.isEmpty(), "loader cycle");
        h.assertTrue(devices[1].canConnect(HbmFluids.AIR, Direction.WEST) && !devices[1].canConnect(HbmFluids.AIR, Direction.EAST)
                && devices[1].transferFluid(HbmFluids.AIR, 0, 4000) == 4000 && devices[1].transferFluid(HbmFluids.AIR, 1, 4000) == 0, "vent port");
        devices[1].tick();
        s.fuel.get(0).heat = 100;
        s.tick();
        h.assertTrue(s.vents.get(0).air == 995 && devices[1].tank.getFill() == 3000 && Math.abs(s.highestHeat - 94.905) < 1E-8, "vent cooling");
        devices[2].target = 1;
        for (int i = 0; i < 61; i++) devices[2].tick();
        h.assertTrue(s.controls.get(0).control == 1, "control stroke");
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void pileRodConversions(GameTestHelper h) {
        Rod[] sequence = {Rod.NU, Rod.PU239, Rod.RGP, Rod.THORIUM, Rod.THORIUM_FUEL};
        Rod[] next = {Rod.PU239, Rod.RGP, Rod.WASTE, Rod.THORIUM_FUEL, Rod.WASTE};
        int[] life = {25000, 500, 1000, 35000, 2000};
        for (int i = 0; i < sequence.length; i++) {
            Rod r = sequence[i];
            ItemStack stack = r.react(new ItemStack(r.item.get()), life[i] - 0.5);
            h.assertTrue(Rod.depletion(stack) == life[i] - 0.5 && r.react(stack, 0.5).is(next[i].item.get()), "conversion " + r);
        }
        h.succeed();
    }

    @GameTest(template = "zirnox_layout")
    public static void pileRecipeRegistration(GameTestHelper h) {
        for (String name : List.of("block_graphite", "ingot_graphite_from_block", "pile_device", "pile_device_vent", "pile_device_control",
                "assembly/pile_brick", "assembly/pile_rod.ra226be", "assembly/pile_rod.po210be", "assembly/pile_rod.zr", "assembly/pile_rod.nu",
                "assembly/pile_rod.thorium")) h.assertTrue(h.getLevel().getRecipeManager().byKey(id(name)).isPresent(), name);
        var graphite = CrystallizerRecipes.getOutput(h.getLevel(), new ItemStack(Items.COAL_BLOCK), HbmFluids.PEROXIDE);
        h.assertTrue(graphite != null && graphite.acidAmount() == 500 && graphite.duration() == 600 && graphite.itemAmount() == 1
                && graphite.output().is(PileRegistration.GRAPHITE.get().asItem()), "crystallizer graphite");
        var group = AssemblyRecipes.inGroup(h.getLevel(), "autoswitch.pilerod");
        var available = AssemblyRecipes.available(h.getLevel(), null);
        h.assertTrue(group.size() == 5 && available.containsAll(group) && group.stream().allMatch(r -> r.duration() == 40 && r.power() == 200), "rod selection");
        h.assertTrue(available.stream().anyMatch(r -> r.output().is(PileRegistration.BRICK.get().asItem()) && r.duration() == 20 && r.power() == 250
                && r.count(0) == 1 && r.count(1) == 2 && r.count(2) == 2 && !r.input(2).isEmpty()), "brick selection");
        var recipes = AnvilRecipes.selectableRecipes();
        for (int i = 0; i < 8; i++) {
            var recipe = recipes.get(AnvilRecipes.availableRecipes().size() + 1 + i);
            h.assertTrue(recipe.tierLower == (i < 4 ? 2 : 4) && !recipe.getDisplay().isEmpty(), "anvil " + i);
        }
        h.succeed();
    }
}
