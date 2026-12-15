package com.hbm.port.block.utility;

import com.hbm.port.api.energy.IEnergyReceiver;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.oil.OilRegistration;
import com.hbm.port.machine.rbmk.RbmkFuelRodItem;
import com.hbm.port.machine.rbmk.RbmkItems;
import com.hbm.port.material.pwr.PwrFuelRegistration;
import com.hbm.port.material.pwr.PwrFuels;
import com.hbm.port.material.waste.WasteRegistration;
import com.hbm.port.radiation.RadiationData;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("hbm")
@PrefixGameTestTemplate(false)
public class UtilityGameTests {
    private static final BlockPos CENTER = new BlockPos(8, 4, 8);
    private static Block block(String id) { return UtilityRegistration.ALL.get(id).get(); }
    private static UtilityEntity place(GameTestHelper h, String id) {
        h.setBlock(CENTER, block(id));
        return (UtilityEntity) h.getLevel().getBlockEntity(h.absolutePos(CENTER));
    }

    @GameTest(template = "oil_layout")
    public static void utilityRegistrationAndLoot(GameTestHelper h) {
        h.assertTrue(UtilityRegistration.ALL.size() == 14, "Eight base blocks plus six metadata variants");
        UtilityRegistration.ALL.forEach((id, reg) -> {
            Block b = reg.get();
            h.assertTrue(b.asItem() != Items.AIR && b.defaultDestroyTime() == (id.equals("geiger") ? 15 : 5), id);
            h.assertTrue(b.getExplosionResistance() == (id.equals("machine_well") ? 20 : id.equals("geiger") ? 0.25F : 10), id);
            h.setBlock(CENTER, b);
            BlockPos p = h.absolutePos(CENTER);
            var drops = Block.getDrops(b.defaultBlockState(), h.getLevel(), p, h.getLevel().getBlockEntity(p));
            h.assertTrue(drops.size() == 1 && drops.get(0).is(b.asItem()), id + " self drop");
        });
        h.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void geigerSamplesAndComparator(GameTestHelper h) {
        UtilityEntity g = place(h, "geiger");
        BlockPos p = g.getBlockPos();
        float old = g.radiation();
        try {
            RadiationData.set(h.getLevel(), p.getX(), p.getY(), p.getZ(), 10.5F);
            for (int i = 0; i < 9; i++) g.tick();
            h.assertTrue(g.reading == 0 && g.timer == 9, "Early sample");
            g.tick();
            h.assertTrue(g.reading == 10.5F && g.getBlockState().getAnalogOutputSignal(h.getLevel(), p) == 3, "10t sample and ceiling");
            h.assertTrue(Arrays.equals(UtilityEntity.clicks(0.5F), new int[]{0,0,1})
                    && Arrays.equals(UtilityEntity.clicks(10), new int[]{2})
                    && Arrays.equals(UtilityEntity.clicks(26), new int[]{5,6}), "Click weighting");
        } finally {
            RadiationData.set(h.getLevel(), p.getX(), p.getY(), p.getZ(), old);
        }
        h.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void steelCrateStoresLastSlot(GameTestHelper h) {
        UtilityEntity c = place(h, "crate_steel");
        c.setItem(53, new ItemStack(Items.COAL, 64));
        h.assertTrue(c.getContainerSize() == 54 && c.getSlotsForFace(Direction.UP).length == 54, "54 slots");
        h.assertTrue(c.getBlockState().getAnalogOutputSignal(h.getLevel(), c.getBlockPos()) == 1, "Crate comparator");
        var drop = Block.getDrops(c.getBlockState(), h.getLevel(), c.getBlockPos(), c).get(0);
        c.clearContent();
        c.load(drop.getTagElement("BlockEntityTag"));
        h.assertTrue(c.getItem(53).getCount() == 64, "Last slot survives harvest");
        h.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void storageFilterAndStockpile(GameTestHelper h) {
        int[] capacities = {10000,100000,1000000,100};
        int index = 0;
        for (String suffix : new String[]{"", "_desh", "_alloy", "_wood"}) {
            UtilityEntity s = place(h, "mass_storage" + suffix);
            h.assertTrue(s.capacity == capacities[index++] && s.getContainerSize() == 3, "Storage tier " + suffix);
            s.setItem(1, new ItemStack(Items.COAL));
            s.setItem(0, new ItemStack(Items.DIAMOND));
            s.tick();
            h.assertTrue(s.stock == 0, "Filter mismatch");
            s.stock = s.capacity - 1;
            s.setItem(0, new ItemStack(Items.COAL, 2));
            s.tick();
            s.tick();
            h.assertTrue(s.stock == s.capacity && s.signal == 15 && s.getItem(0).getCount() == 1, "Stockpile cap");
            s.output = true;
            s.tick();
            h.assertTrue(s.getItem(2).getCount() == 64 && s.stock == s.capacity - 64, "Automatic output");
        }
        h.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void derrickUsesWorldTimeAndDeposits(GameTestHelper h) {
        DerrickEntity w = (DerrickEntity) place(h, "machine_well");
        h.assertTrue(w.getContainerSize() == 8 && w.transferPower(100001) == 1 && w.getMaxPower() == 100000, "Derrick buffer");
        h.assertTrue(w.oil.getMaxFill() == 64000 && w.gas.getMaxFill() == 64000, "Derrick tanks");
        h.setBlock(CENTER.below(), OilRegistration.ORE_OIL_EMPTY.get());
        h.setBlock(CENTER.below().east(), OilRegistration.ORE_OIL.get());
        w.tick();
        h.assertTrue(w.getPower() == 99900 && w.oil.getFill() == (h.getLevel().getGameTime() % 50 == 0 ? 500 : 0), "World time gate");
        if (w.oil.getFill() == 0) w.drill();
        h.assertTrue(w.oil.getFill() == 500 && w.gas.getFill() >= 100 && w.gas.getFill() <= 500, "Deposit yield");
        w.gas.setFill(64000);
        w.tick();
        h.assertTrue(w.getPower() == 99900 && w.indicator == 2, "Full gas tank stops drilling");
        ItemStack drop = Block.getDrops(w.getBlockState(), h.getLevel(), w.getBlockPos(), w).get(0);
        w.oil.setFill(0);
        w.gas.setFill(0);
        ((com.hbm.port.api.persist.IPersistentNBT) w).readPersistentNBT(drop.getTag());
        h.assertTrue(w.oil.getFill() == 500 && w.oil.getTankType() == HbmFluids.OIL && w.gas.getFill() == 64000
                && w.gas.getTankType() == HbmFluids.GAS && w.getPower() == 99900, "Persistent derrick drop");
        h.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void electricHeatCostsAndTransfer(GameTestHelper h) {
        HeaterEntity.Electric e = (HeaterEntity.Electric) place(h, "heater_electric");
        h.setBlock(CENTER.below(), block("heater_oilburner"));
        HeaterEntity.Burner b = (HeaterEntity.Burner) h.getLevel().getBlockEntity(e.getBlockPos().below());
        b.heat = 100;
        e.heat = 1000;
        e.toggle();
        h.assertTrue(e.getMaxPower() == 4000 && e.transferPower(4001) == 1, "Level 1 capacity");
        e.tick();
        h.assertTrue(e.heat == 1184 && e.getPower() == 3800 && b.heat == 0, "Decay, pull and generation order");
        for (int i = 1; i < 10; i++) e.toggle();
        h.assertTrue(e.consumption() == 5023 && e.getMaxPower() == 100460, "Level 10 cost");
        e.toggle();
        h.assertTrue(e.getMaxPower() == 0, "Wrap to off");
        h.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void oilburnerFuelAndCooling(GameTestHelper h) {
        HeaterEntity.Burner b = (HeaterEntity.Burner) place(h, "heater_oilburner");
        h.assertTrue(b.tank.getTankType() == HbmFluids.HEATINGOIL && b.tank.getMaxFill() == 16000 && b.getContainerSize() == 4, "Burner defaults");
        b.on = true;
        b.tank.setFill(100);
        b.tick();
        h.assertTrue(b.heat == 150 && b.tank.getFill() == 99, "Default burn");
        b.setting = 40;
        b.tick();
        h.assertTrue(b.setting == 10 && b.heat == 1650 && b.tank.getFill() == 89, "Base rate limit");
        b.setItem(3, new ItemStack(AssemblyRegistration.UPGRADE_OVERDRIVE_3.get()));
        b.setting = 40;
        b.tick();
        h.assertTrue(b.heat == 7650 && b.tank.getFill() == 49, "Overdrive III");
        b.on = false;
        b.tick();
        h.assertTrue(b.heat == 7643, "Idle loss");
        h.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void drumFuelRecipesAndRodCooling(GameTestHelper h) {
        UtilityEntity drum = place(h, "machine_waste_drum");
        h.assertTrue(drum.getContainerSize() == 12 && drum.getMaxStackSize() == 1, "Drum slots");
        ItemStack hot = new ItemStack(WasteRegistration.depletedFuelHot("waste_uranium"));
        h.assertTrue(UtilityEntity.cooled(hot) == WasteRegistration.depletedFuel("waste_uranium")
                && !drum.canTakeItemThroughFace(0, hot, Direction.DOWN), "Hot waste");
        var fuel = PwrFuels.ALL.get(0);
        h.assertTrue(UtilityEntity.cooled(new ItemStack(PwrFuelRegistration.hot(fuel))) == PwrFuelRegistration.depleted(fuel), "PWR mapping");
        ItemStack rod = new ItemStack(RbmkItems.RBMK_FUEL_UEU.get());
        RbmkFuelRodItem.setCoreHeat(rod, 50);
        RbmkFuelRodItem.setHullHeat(rod, 50);
        drum.setItem(11, rod);
        drum.tick();
        h.assertTrue(RbmkFuelRodItem.getHullHeat(rod) == 50 && !drum.canTakeItemThroughFace(11, rod, Direction.UP), "Dry rod at cutoff");
        h.setBlock(CENTER.above(), Blocks.WATER);
        drum.tick();
        h.assertTrue(RbmkFuelRodItem.getHullHeat(rod) < 50, "Water cooling");
        h.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void absorberTiersAndSchedule(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos p = h.absolutePos(CENTER);
        float old = RadiationData.get(level, p.getX(), p.getY(), p.getZ());
        float[] amounts = {2.5F,10,100,10000};
        int index = 0;
        try {
            for (String suffix : new String[]{"", "_red", "_green", "_pink"}) {
                AbsorberBlock b = (AbsorberBlock) block("rad_absorber" + suffix);
                h.setBlock(CENTER, b);
                h.assertTrue(level.getBlockTicks().hasScheduledTick(p, b), "Scheduled on placement");
                RadiationData.set(level, p.getX(), p.getY(), p.getZ(), 20000);
                b.tick(b.defaultBlockState(), level, p, level.random);
                h.assertTrue(RadiationData.get(level, p.getX(), p.getY(), p.getZ()) == 20000 - amounts[index++], suffix + " absorption");
            }
        } finally {
            h.setBlock(CENTER, Blocks.AIR);
            RadiationData.set(level, p.getX(), p.getY(), p.getZ(), old);
        }
        h.succeed();
    }

    @GameTest(template = "oil_layout")
    public static void utilityMultiblockPortsAndRemoval(GameTestHelper h) {
        HeaterEntity.Electric tile = (HeaterEntity.Electric) place(h, "heater_electric");
        BlockState state = tile.getBlockState();
        BlockPos core = tile.getBlockPos();
        state.getBlock().setPlacedBy(h.getLevel(), core, state, null, ItemStack.EMPTY);
        tile.toggle();
        BlockPos port = core.relative(state.getValue(UtilityBlock.FACING), 2);
        IEnergyReceiver receiver = (IEnergyReceiver) h.getLevel().getBlockEntity(port);
        h.assertTrue(receiver.transferPower(200) == 0 && tile.getPower() == 200, "HE proxy");
        h.getLevel().removeBlock(port, false);
        h.assertTrue(h.getLevel().isEmptyBlock(core) && h.getLevel().isEmptyBlock(core.east()), "Part dismantles core and shell");
        h.succeed();
    }
}
