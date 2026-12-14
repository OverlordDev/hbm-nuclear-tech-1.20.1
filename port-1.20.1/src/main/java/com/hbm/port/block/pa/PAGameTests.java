package com.hbm.port.block.pa;

import com.hbm.port.block.pa.PARegistration.Coil;
import com.hbm.port.block.pa.PARegistration.Kind;
import com.hbm.port.block.pa.Particle.PAState;
import com.hbm.port.block.pa.Particle.Recipe;
import com.hbm.port.machine.assembly.AssemblyRecipes;
import com.hbm.port.material.tool.special.SpecialToolType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm")
@PrefixGameTestTemplate(false)
public final class PAGameTests {
    private static final BlockPos CENTER = new BlockPos(8, 5, 8);

    private static PAEntity place(GameTestHelper h, Kind kind, BlockPos p) {
        BlockState state = kind.block.get().defaultBlockState();
        h.setBlock(p, state);
        kind.block.get().setPlacedBy(h.getLevel(), h.absolutePos(p), state, null, ItemStack.EMPTY);
        return (PAEntity) h.getBlockEntity(p);
    }
    private static Particle particle(PAEntity tile) {
        return new Particle(tile, tile.getBlockPos(), Direction.WEST, new ItemStack(Items.CHICKEN), new ItemStack(Items.CHICKEN));
    }

    @GameTest(template = "oil_layout")
    public static void paRegistrationAndRecipes(GameTestHelper h) {
        int[] capacities = {10_000_000, 1_000_000, 2_500_000, 2_500_000, 1_000_000, 0};
        int[] slots = {5, 5, 2, 2, 1, 0};
        for (Kind kind : Kind.values()) {
            PABlock block = kind.block.get();
            BlockState s = block.defaultBlockState();
            h.assertTrue(s.getDestroySpeed(h.getLevel(), h.absolutePos(CENTER)) == 5 && block.getExplosionResistance() == 10
                    && block.getSoundType(s) == SoundType.METAL && !s.canOcclude() && s.getLightEmission() == 0, kind + " properties");
            h.assertTrue(kind.entity.get().isValid(s) && block.asItem() != Items.AIR && kind.capacity == capacities[kind.ordinal()]
                    && kind.slots == slots[kind.ordinal()], kind + " registration");
            h.assertTrue(AssemblyRecipes.all(h.getLevel()).stream().anyMatch(r -> r.output().is(block.asItem()) && r.power() == 100
                    && r.duration() == (kind == Kind.BEAMLINE ? 200 : 400)), kind + " assembly");
            var drops = Block.getDrops(s, h.getLevel(), h.absolutePos(CENTER), null);
            h.assertTrue(drops.size() == 1 && drops.get(0).is(block.asItem()), kind + " loot");
        }
        h.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void paPlacementFromFloor(GameTestHelper h) {
        var player = h.makeMockPlayer();
        player.setYRot(90);
        BlockPos floor = h.absolutePos(CENTER.below());
        h.setBlock(CENTER.below(), Blocks.STONE);
        var hit = new BlockHitResult(floor.getCenter(), Direction.UP, floor, false);
        for (Kind kind : Kind.values()) {
            BlockItem item = (BlockItem) kind.block.get().asItem();
            var context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(item), hit);
            h.assertTrue(item.place(context).consumesAction(), kind + " floor placement");
            PAEntity tile = PABlock.resolve(h.getLevel(), floor.above());
            int height = kind == Kind.DETECTOR ? 2 : kind == Kind.BEAMLINE ? 0 : 1;
            h.assertTrue(tile != null && tile.getBlockPos().equals(floor.above(1 + height)) && tile.beam() == Direction.NORTH, kind + " anchor and rotation");
            h.setBlock(CENTER, Blocks.AIR);
        }
        h.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void paShellsPortsAndRemoval(GameTestHelper h) {
        int[] sizes = {81, 225, 27, 27, 81, 3}, ports = {10, 5, 8, 4, 6, 0};
        for (Kind kind : Kind.values()) {
            PAEntity tile = place(h, kind, CENTER);
            int count = 0, proxies = 0;
            for (BlockPos p : kind.block.get().cells(tile.getBlockPos(), Direction.NORTH)) {
                h.assertTrue(PABlock.resolve(h.getLevel(), p) == tile, kind + " core lookup");
                count++;
                if (h.getLevel().getBlockEntity(p) instanceof PAPort port) {
                    proxies++;
                    h.assertTrue(port.getEnergyHandler() == tile && port.getFluidCore() == tile, "proxy forwarding");
                }
            }
            h.assertTrue(count == sizes[kind.ordinal()] && proxies == ports[kind.ordinal()], kind + " geometry");
            h.setBlock(CENTER.east(), Blocks.AIR);
            h.assertTrue(h.getBlockState(CENTER).isAir() && h.getBlockState(CENTER.west()).isAir(), kind + " removal");
        }
        h.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void paCoolingAndBackpressure(GameTestHelper h) {
        PAEntity tile = place(h, Kind.RFC, CENTER);
        h.assertTrue(tile.temperature == 293 && tile.coolantTanks[0].getMaxFill() == 4000, "ambient and tank size");
        tile.coolantTanks[0].setFill(4000);
        tile.tick();
        h.assertTrue(tile.temperature == 285.5F && tile.coolantTanks[0].getFill() == 3985 && tile.coolantTanks[1].getFill() == 15, "cooling rate");
        tile.temperature = 123;
        tile.tick();
        h.assertTrue(tile.isCool() && tile.coolantTanks[1].getFill() == 20, "maintenance cost");
        tile.coolantTanks[1].setFill(3999);
        tile.tick();
        h.assertTrue(tile.temperature == 125 && tile.coolantTanks[1].getFill() == 4000, "blocked output");
        h.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void paSourceCapsulesAndPersistence(GameTestHelper h) {
        PAEntity s = place(h, Kind.SOURCE, CENTER);
        h.assertTrue(s.getMaxStackSize() == 1 && ((PAPort) h.getBlockEntity(CENTER.below())).getMaxStackSize() == 1, "single source inputs");
        s.temperature = 123;
        s.power = 100_000;
        s.setItem(1, Recipe.stack("particle_hydrogen"));
        s.setItem(2, Recipe.stack("particle_copper"));
        s.runSource();
        h.assertTrue(s.power == 0 && s.particle.pos.equals(s.getBlockPos().west(5)) && s.particle.dir == Direction.WEST, "launch");
        h.assertTrue(s.getItem(3).is(Recipe.stack("particle_empty").getItem()) && s.getItem(4).is(s.getItem(3).getItem()), "capsules");
        s.particle.momentum = 3500;
        s.particle.defocus = 700;
        s.particle.distanceTraveled = 63;
        CompoundTag tag = s.saveWithoutMetadata();
        s.particle = null;
        s.load(tag);
        h.assertTrue(s.particle.momentum == 3500 && s.particle.defocus == 700 && s.particle.distanceTraveled == 63
                && s.particle.input1.is(Recipe.stack("particle_hydrogen").getItem()) && s.temperature == 123, "particle NBT");
        s.runSource();
        h.assertTrue(s.state == PAState.CRASH_DERAIL && s.particle == null, "derail");
        h.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void paBeamlineWindowAndEntry(GameTestHelper h) {
        PAEntity b = place(h, Kind.BEAMLINE, CENTER);
        Particle p = particle(b);
        h.assertTrue(b.canParticleEnter(Direction.WEST, b.getBlockPos().east()) && !b.canParticleEnter(Direction.EAST, b.getBlockPos().west()), "one way");
        b.onEnter(p, p.dir);
        h.assertTrue(b.didPass && p.distanceTraveled == 3 && b.getExitPos(p).equals(b.getBlockPos().west(2)), "pass");
        PABlock.toggle(h.getLevel(), b.getBlockPos().east(), SpecialToolType.SCREWDRIVER);
        h.assertTrue(b.saveWithoutMetadata().getBoolean("window") && b.getBlockState().getValue(PABlock.WINDOW), "window");
        h.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void paCavityDefocusLimit(GameTestHelper h) {
        PAEntity r = place(h, Kind.RFC, CENTER);
        r.temperature = 123;
        r.power = 500_000;
        Particle p = particle(r);
        p.defocus = 900;
        r.onEnter(p, p.dir);
        h.assertTrue(!p.invalid && p.momentum == 100 && p.defocus == 1000 && p.distanceTraveled == 9 && r.power == 250_000, "RFC gain");
        r.onEnter(p, p.dir);
        h.assertTrue(p.invalid && r.state == PAState.CRASH_DEFOCUS && r.power == 0, "strict upper bound");
        h.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void paQuadrupoleCoilLimits(GameTestHelper h) {
        PAEntity q = place(h, Kind.QUADRUPOLE, CENTER);
        q.temperature = 123;
        q.power = 2_500_000;
        q.setItem(1, new ItemStack(Coil.NIOBIUM.item.get()));
        Particle p = particle(q);
        p.defocus = 90;
        p.momentum = 1499;
        q.onEnter(p, p.dir);
        h.assertTrue(p.defocus == 0 && p.distanceTraveled == 3 && q.power == 1_500_000, "low speed penalty");
        p.momentum = 8401;
        q.onEnter(p, p.dir);
        h.assertTrue(q.state == PAState.CRASH_OVERSPEED && q.power == 1_500_000, "coil max");
        h.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void paDipoleSwitchAndDistance(GameTestHelper h) {
        PAEntity d = place(h, Kind.DIPOLE, CENTER);
        d.temperature = 123;
        d.power = 2_500_000;
        d.threshold = 100;
        d.dirLower = 3;
        d.dirUpper = 2;
        d.dirRedstone = 1;
        d.setItem(1, new ItemStack(Coil.GOLD.item.get()));
        d.load(d.saveWithoutMetadata());
        Particle p = particle(d);
        d.onEnter(p, p.dir);
        h.assertTrue(p.distanceTraveled == 3 && d.power == 2_400_000, "inline");
        p.momentum = 100;
        d.onEnter(p, p.dir);
        h.assertTrue(p.distanceTraveled == 0 && d.power == 1_400_000 && d.getExitDir(p) == Direction.SOUTH, "turn penalty");
        h.setBlock(CENTER.east(2).above(2), Blocks.REDSTONE_BLOCK);
        h.assertTrue(d.getExitPos(p).equals(d.getBlockPos().east(2)) && p.dir == Direction.EAST, "redstone route");
        h.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void paDetectorRecipeAndBlockedOutput(GameTestHelper h) {
        PAEntity d = place(h, Kind.DETECTOR, CENTER);
        d.temperature = 123;
        d.power = 300_000;
        Particle p = new Particle(d, d.getBlockPos(), Direction.WEST, Recipe.stack("particle_copper"), Recipe.stack("particle_hydrogen"));
        p.momentum = 299;
        d.onEnter(p, p.dir);
        h.assertTrue(d.state == PAState.CRASH_UNDERSPEED && d.power == 200_000, "underspeed");
        p.momentum = 300;
        d.onEnter(p, p.dir);
        h.assertTrue(d.state == PAState.SUCCESS && d.getItem(3).isEmpty(), "legacy blocked success");
        d.setItem(1, Recipe.stack("particle_empty"));
        d.onEnter(p, p.dir);
        h.assertTrue(d.getItem(1).isEmpty() && d.getItem(3).is(Recipe.stack("particle_amat").getItem()) && d.power == 0, "detector product");
        h.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void paSourceThroughBeamlineToDetector(GameTestHelper h) {
        // Only the source core fits at the far edge of this 17-cell template.
        h.setBlock(CENTER.east(8), Kind.SOURCE.block.get());
        PAEntity source = (PAEntity) h.getBlockEntity(CENTER.east(8));
        PAEntity tube = place(h, Kind.BEAMLINE, CENTER.east(2));
        PAEntity detector = place(h, Kind.DETECTOR, CENTER.west(4));
        source.power = detector.power = 100_000;
        source.temperature = detector.temperature = 123;
        source.setItem(1, new ItemStack(Items.CHICKEN));
        source.setItem(2, new ItemStack(Items.CHICKEN));
        source.runSource();
        source.particle.momentum = 100;
        source.runSource();
        h.assertTrue(tube.didPass && source.lastSpeed == 100, "beamline traversal");
        source.runSource();
        h.assertTrue(source.state == PAState.SUCCESS && source.particle == null && detector.getItem(3).is(Recipe.stack("nugget").getItem())
                && detector.getItem(4).is(detector.getItem(3).getItem()), "two detector outputs");
        h.succeed();
    }
}
