package com.hbm.port.block.machines7;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.conveyor.EntityMovingItem;
import com.hbm.port.block.machines7.Machines7Registration.Kind;
import com.hbm.port.item.HbmStamps;
import com.hbm.port.machine.satellite.SatelliteBase;
import com.hbm.port.machine.satellite.SatelliteDriveType;
import com.hbm.port.material.waste.WasteLongClass;
import com.hbm.port.material.waste.WasteRegistration;
import com.hbm.port.material.waste.WasteShortClass;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder("hbm")
@PrefixGameTestTemplate(false)
public final class Machines7GameTests {
    private static final BlockPos P = new BlockPos(1, 2, 1);
    private static MachineEntity place(GameTestHelper h, Kind kind) {
        h.setBlock(P, kind.block().defaultBlockState().setValue(MachineBlock.FACE, Direction.EAST));
        return (MachineEntity) h.getBlockEntity(P);
    }
    private static void ticks(MachineEntity m, int n) {
        for (int i = 0; i < n; i++) MachineEntity.tick(m.getLevel(), m.getBlockPos(), m.getBlockState(), m);
    }

    @GameTest(template = "empty", batch = "machines7") public static void machines7Registration(GameTestHelper h) {
        var tag = TagKey.create(Registries.BLOCK, ResourceLocation.parse("hbm:machines7_mineable"));
        h.assertTrue(Kind.values().length == 6, "six blocks");
        for (Kind k : Kind.values()) {
            var id = ResourceLocation.parse("hbm:" + k.id);
            var s = k.block().defaultBlockState();
            h.assertTrue(ForgeRegistries.BLOCKS.getValue(id) == k.block() && ForgeRegistries.ITEMS.getValue(id) == k.block().asItem()
                    && s.is(tag) && Machines7Registration.ENTITY.get().isValid(s), k.id);
            h.assertTrue(s.getDestroySpeed(h.getLevel(), h.absolutePos(P)) == 5 && s.getSoundType() == SoundType.STONE
                    && s.getLightEmission() == 0 && k.block().getExplosionResistance() == (k == Kind.COMPUTER ? 30 : 10), k.id + " properties");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines7") public static void machines7Footprints(GameTestHelper h) {
        var computer = (MachineBlock) Kind.COMPUTER.block();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            var cells = computer.cells(P, d);
            h.assertTrue(cells.size() == 381 && cells.contains(P.relative(d, 8)) && cells.contains(P.above(7))
                    && !cells.contains(P.relative(d, 9)), "five boxes " + d);
        }
        var m = place(h, Kind.PRESS);
        var b = (MachineBlock) Kind.PRESS.block();
        b.setPlacedBy(h.getLevel(), m.getBlockPos(), m.getBlockState(), null, ItemStack.EMPTY);
        h.assertTrue(b.root(h.getLevel(), m.getBlockPos().above(2)) == m, "upper proxy");
        h.getLevel().removeBlock(m.getBlockPos().above(), false);
        h.assertTrue(m.isRemoved() && h.getBlockState(P.above(2)).isAir(), "proxy teardown");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines7") public static void machines7PressStroke(GameTestHelper h) {
        var m = place(h, Kind.PRESS);
        var p = m.getBlockPos();
        var item = new EntityMovingItem(h.getLevel());
        item.setPos(p.getX() + .5, p.getY() + 1.25, p.getZ() + .5);
        item.setItemStack(new ItemStack(HbmPort.INGOT_COPPER.get(), 2));
        h.getLevel().addFreshEntity(item);
        m.setPower(50001);
        m.setItem(0, new ItemStack(HbmStamps.STAMP_IRON_PLATE.get()));
        ticks(m, 1);
        h.assertTrue(m.power == 50000 && m.press == 0 && !m.canConnect(Direction.DOWN), "stack rejection and HE cap");
        item.setItemStack(new ItemStack(HbmPort.INGOT_COPPER.get()));
        ticks(m, 8);
        h.assertTrue(m.press == 1 && m.delay == 5 && m.power == 49200 && m.getItem(0).getDamageValue() == 1
                && item.isRemoved() && h.getLevel().getEntitiesOfClass(EntityMovingItem.class, new AABB(p.above())).stream()
                .anyMatch(e -> e.getItemStack().is(HbmPort.PLATE_COPPER.get())), "copper plate and stamp wear");
        ticks(m, 13);
        h.assertTrue(m.press == 0 && !m.retract && m.power == 48400, "pause and return");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines7") public static void machines7SirenEdges(GameTestHelper h) {
        var m = place(h, Kind.SIREN);
        m.setItem(0, new ItemStack(Track.HATCH.item.get()));
        m.siren(true);
        h.assertTrue(m.active && m.track().volume == 250 && !m.canPlaceItem(0, m.getItem(0)), "loop and automation");
        m.siren(false);
        h.assertTrue(!m.active && m.pulse == 0, "loop stop");
        for (Track t : new Track[]{Track.APC_PASS, Track.RAZORTRAIN}) {
            m.setItem(0, new ItemStack(t.item.get()));
            m.siren(true);
            m.siren(true);
            m.siren(false);
        }
        h.assertTrue(m.pulse == 2 && !m.lock && Track.values().length == 20, "one play per edge");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines7") public static void machines7DrumDecay(GameTestHelper h) {
        var m = place(h, Kind.DRUM);
        m.setItem(23, new ItemStack(WasteRegistration.shortWasteTiny(WasteShortClass.URANIUM233), 2));
        h.assertTrue(m.getItem(23).getCount() == 1 && Drum.rule(m.getItem(23)).chance() == 1800
                && Drum.rule(new ItemStack(WasteRegistration.longWaste(WasteLongClass.values()[0]))).chance() == 216000, "decay periods");
        RandomSource random = RandomSource.create(7);
        for (int i = 0; i < 18000 && Drum.rule(m.getItem(23)) != null; i++) Drum.run(m, h.getLevel(), m.getBlockPos(), random);
        h.assertTrue(m.getItem(23).is(WasteRegistration.shortWasteDepletedTiny(WasteShortClass.URANIUM233))
                && Drum.extract(m.getItem(23)) && m.tanks[0].getFill() == 5 && m.tanks[1].getFill() == 10, "depletion and yields");
        var copy = new MachineEntity(m.getBlockPos(), m.getBlockState());
        copy.load(m.saveWithoutMetadata());
        h.assertTrue(copy.tanks[0].getMaxFill() == 16000 && copy.tanks[1].getMaxFill() == 16000 && copy.tanks[1].getFill() == 10
                && copy.getReceivingTanks().length == 0 && copy.getSendingTanks().length == 2, "tank persistence and output");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines7") public static void machines7Computation(GameTestHelper h) {
        var m = place(h, Kind.COMPUTER);
        h.assertTrue(m.maxPower == 100000 && m.tanks[0].getMaxFill() == 4000 && Computation.RECIPES.size() == 16, "initial limits");
        m.recipe = Computation.RECIPES.get(0);
        ticks(m, 1);
        h.assertTrue(m.maxPower == 1000000 && m.tanks[0].getMaxFill() == 32000 && m.tanks[1].getMaxFill() == 32000
                && m.transferFluid(HbmFluids.WATER, 0, 16000) == 0, "water recipe");
        m.setItem(2, Media.DRIVE_FLASH_EMPTY.stack(1));
        m.setItem(5, new ItemStack(Items.STONE));
        m.setPower(20000);
        ticks(m, 1);
        h.assertTrue(!m.processing && m.power == 20000, "blocked output");
        m.setItem(5, ItemStack.EMPTY);
        ticks(m, 1);
        h.assertTrue(m.processing && m.progress == 1D / 18000 && m.power == 10000, "progress cost");
        m.progress = 1 - .5 / 18000;
        Computation.run(m, RandomSource.create(0));
        h.assertTrue(m.getItem(2).isEmpty() && m.getItem(5).is(Media.DRIVE_FLASH_FLIGHTSIM.item.get()) && m.power == 0
                && m.tanks[0].getFill() == 0 && m.tanks[1].getFill() == 16000 && m.tanks[1].getTankType() == HbmFluids.SPENTSTEAM, "completion");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines7") public static void machines7TapeExchange(GameTestHelper h) {
        var m = place(h, Kind.TAPE);
        var sat = new SatelliteBase();
        sat.produceData(SatelliteDriveType.DISK_EMPTY, SatelliteDriveType.DISK_ORBITDATA);
        m.setItem(0, Media.DRIVE_FLASH_EMPTY.stack(1));
        m.setItem(1, Media.DRIVE_DISK_EMPTY.stack(2));
        m.setItem(11, Media.DRIVE_DISK_EMPTY.stack(1));
        m.exchange(sat);
        h.assertTrue(!sat.hasData(h.getLevel()) && m.getItem(1).is(Media.DRIVE_DISK_ORBITDATA.item.get()) && Media.indicator(m.getItem(1)) == 3
                && Media.indicator(m.getItem(11)) == 2 && Media.indicator(m.getItem(2)) == 0 && Media.indicator(Media.DRIVE_FLASH_BROKEN.stack(1)) == 1,
                "first matching disk consumes data once");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines7") public static void machines7InserterStroke(GameTestHelper h) {
        var m = place(h, Kind.INSERTER);
        var drilled = ForgeRegistries.BLOCKS.getValue(ResourceLocation.parse("hbm:block_graphite_drilled"));
        var meta = (IntegerProperty) drilled.getStateDefinition().getProperty("meta");
        h.setBlock(P.east(2), drilled.defaultBlockState().setValue(meta, 2));
        h.setBlock(P.east(), Blocks.STONE);
        h.setBlock(P.above(), Blocks.REDSTONE_BLOCK);
        h.assertTrue(m.retract && !m.lastState, "blocked front");
        h.setBlock(P.east(), Blocks.AIR);
        m.signal();
        m.setItem(0, new ItemStack(ForgeRegistries.ITEMS.getValue(ResourceLocation.parse("hbm:pile_rod_source"))));
        ticks(m, 24);
        h.assertTrue(m.extend == 24 && !m.isEmpty(), "before insertion");
        ticks(m, 1);
        h.assertTrue(m.extend == 25 && m.delay == 5 && m.isEmpty() && h.getBlockState(P.east(2)).is(
                ForgeRegistries.BLOCKS.getValue(ResourceLocation.parse("hbm:block_graphite_source"))), "channel insertion");
        ticks(m, 30);
        m.signal();
        h.assertTrue(m.extend == 0 && m.retract && m.lastState, "held signal does not repeat");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "machines7") public static void machines7Menus(GameTestHelper h) {
        var player = h.makeMockPlayer();
        for (Kind k : new Kind[]{Kind.SIREN, Kind.DRUM, Kind.TAPE, Kind.COMPUTER}) {
            var m = place(h, k);
            var menu = m.createMenu(1, player.getInventory(), player);
            h.assertTrue(menu.slots.size() == k.slots + 36 && menu.getSlot(k.slots).getContainerSlot() == 9, k.id + " layout");
            if (k == Kind.SIREN) h.assertTrue(menu.getSlot(0).mayPlace(new ItemStack(Items.STONE)), "manual siren slot");
        }
        h.succeed();
    }
}
