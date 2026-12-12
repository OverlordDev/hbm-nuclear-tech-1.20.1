package com.hbm.port.machine.rbmk;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.material.NuclearMaterials;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Contract tests for the stage 2b RBMK auxiliary columns: ids/hardness, the exact boiler
 * water-to-steam and heat arithmetic, cooler heat removal, heater heat-exchange arithmetic,
 * outgasser flux gate/progress, storage capacity, autoloader loading/unloading, ReaSim ports and
 * NBT round-trips. Every test drives the block entities directly.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class RbmkAuxGameTests {
    private static final double EPS = 1.0E-9D;

    @GameTest(template = "empty")
    public static void auxiliaryBlocksMatchTheOriginal(GameTestHelper helper) {
        Block[] columns = { RbmkAuxRegistration.RBMK_BOILER.get(), RbmkAuxRegistration.RBMK_COOLER.get(),
                RbmkAuxRegistration.RBMK_HEATER.get(), RbmkAuxRegistration.RBMK_OUTGASSER.get(),
                RbmkAuxRegistration.RBMK_STORAGE.get() };
        for (Block block : columns) {
            if (block.defaultDestroyTime() != 3F || block.getExplosionResistance() != 30F) {
                helper.fail("RBMK auxiliary column does not keep hardness 3 / resistance 30: " + block); return;
            }
            if (block.asItem() == Items.AIR) { helper.fail("Auxiliary column has no item form: " + block); return; }
        }
        Block[] heavy = { RbmkAuxRegistration.RBMK_AUTOLOADER.get(), RbmkAuxRegistration.RBMK_STEAM_INLET.get(),
                RbmkAuxRegistration.RBMK_STEAM_OUTLET.get() };
        for (Block block : heavy) {
            if (block.defaultDestroyTime() != 50F || block.getExplosionResistance() != 60F) {
                helper.fail("Heavy RBMK auxiliary block does not keep hardness 50 / resistance 60: " + block); return;
            }
            if (block.asItem() == Items.AIR) { helper.fail("Heavy RBMK auxiliary block has no item form: " + block); return; }
        }

        String[] ids = { "rbmk_boiler", "rbmk_cooler", "rbmk_heater", "rbmk_outgasser", "rbmk_storage",
                "rbmk_autoloader", "rbmk_steam_inlet", "rbmk_steam_outlet" };
        Block[] blocks = { RbmkAuxRegistration.RBMK_BOILER.get(), RbmkAuxRegistration.RBMK_COOLER.get(),
                RbmkAuxRegistration.RBMK_HEATER.get(), RbmkAuxRegistration.RBMK_OUTGASSER.get(),
                RbmkAuxRegistration.RBMK_STORAGE.get(), RbmkAuxRegistration.RBMK_AUTOLOADER.get(),
                RbmkAuxRegistration.RBMK_STEAM_INLET.get(), RbmkAuxRegistration.RBMK_STEAM_OUTLET.get() };
        TagKey<Block> sliceTag = BlockTags.create(new ResourceLocation("hbm", "rbmk_aux"));
        for (int i = 0; i < ids.length; i++) {
            ResourceLocation key = ForgeRegistries.BLOCKS.getKey(blocks[i]);
            if (key == null || !key.getPath().equals(ids[i])) {
                helper.fail("RBMK auxiliary block id changed: " + key); return;
            }
            BlockState state = blocks[i].defaultBlockState();
            if (!state.is(sliceTag)) { helper.fail("RBMK auxiliary block is missing hbm:rbmk_aux: " + ids[i]); return; }
        }
        if (ForgeRegistries.BLOCK_ENTITY_TYPES.getKey(RbmkAuxRegistration.RBMK_AUTOLOADER_ENTITY.get()) == null
                || ForgeRegistries.MENU_TYPES.getKey(RbmkAuxRegistration.RBMK_BOILER_MENU.get()) == null
                || ForgeRegistries.MENU_TYPES.getKey(RbmkAuxRegistration.RBMK_AUTOLOADER_MENU.get()) == null) {
            helper.fail("Auxiliary block entity or menu type is not registered"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void boilerConvertsWaterAndDrawsOriginalHeat(GameTestHelper helper) {
        RBMKDials.config.reset();
        RBMKDials.setPassiveCooling(0D);
        RBMKDials.setPassiveCoolingInner(0D);
        RbmkBoilerEntity boiler = place(helper, new BlockPos(1, 1, 1), RbmkAuxRegistration.RBMK_BOILER.get(), RbmkBoilerEntity.class);
        if (boiler == null) { helper.fail("Boiler block entity was not created"); return; }

        boiler.heat = 1_000D;
        boiler.feed.setFill(10_000);
        boiler.steam.setFill(0);
        RbmkSimulation.get(helper.getLevel()).tickOnce();

        check(helper, "boiler water used", boiler.consumption, 9_000);
        check(helper, "boiler steam produced", boiler.output, 900_000);
        check(helper, "boiler feed after one tick", boiler.feed.getFill(), 1_000);
        check(helper, "boiler steam after one tick", boiler.steam.getFill(), 900_000);
        check(helper, "boiler heat after one tick", boiler.heat, 100D);

        boiler.heat = 99D;
        boiler.feed.setFill(1_000);
        boiler.steam.setFill(0);
        RbmkSimulation.get(helper.getLevel()).tickOnce();
        check(helper, "boiler below heat floor consumption", boiler.consumption, 0);
        check(helper, "boiler below heat floor steam", boiler.steam.getFill(), 0);

        boiler.heat = 1_000D;
        boiler.feed.setFill(10_000);
        boiler.steam.setTankType(HbmFluids.HOTSTEAM);
        boiler.steam.setFill(0);
        RbmkSimulation.get(helper.getLevel()).tickOnce();
        check(helper, "hot steam water used", boiler.consumption, 7_000);
        check(helper, "hot steam produced", boiler.output, 70_000);
        check(helper, "hot steam heat", boiler.heat, 300D);
        RBMKDials.config.reset();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void boilerCompressorCyclesTheFourSteamTypes(GameTestHelper helper) {
        RBMKDials.config.reset();
        RbmkBoilerEntity boiler = place(helper, new BlockPos(1, 1, 1), RbmkAuxRegistration.RBMK_BOILER.get(), RbmkBoilerEntity.class);
        if (boiler == null) { helper.fail("Boiler block entity was not created"); return; }
        boiler.heat = 0D;
        boiler.feed.setFill(1);

        if (boiler.steam.getTankType() != HbmFluids.STEAM) { helper.fail("Boiler does not start on STEAM"); return; }
        boiler.cycleCompressor();
        if (boiler.steam.getTankType() != HbmFluids.HOTSTEAM) { helper.fail("Compressor did not reach HOTSTEAM"); return; }
        boiler.cycleCompressor();
        if (boiler.steam.getTankType() != HbmFluids.SUPERHOTSTEAM) { helper.fail("Compressor did not reach SUPERHOTSTEAM"); return; }
        boiler.cycleCompressor();
        if (boiler.steam.getTankType() != HbmFluids.ULTRAHOTSTEAM) { helper.fail("Compressor did not reach ULTRAHOTSTEAM"); return; }
        boiler.cycleCompressor();
        if (boiler.steam.getTankType() != HbmFluids.STEAM) { helper.fail("Compressor did not return to STEAM"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void coolerRemovesOriginalHeatAndConsumesCoolant(GameTestHelper helper) {
        RBMKDials.config.reset();
        RBMKDials.setPassiveCooling(0D);
        RBMKDials.setPassiveCoolingInner(0D);
        RbmkCoolerEntity cooler = place(helper, new BlockPos(0, 1, 0), RbmkAuxRegistration.RBMK_COOLER.get(), RbmkCoolerEntity.class);
        RbmkRodEntity rod = place(helper, new BlockPos(1, 1, 0), RbmkRegistration.RBMK_ROD.get(), RbmkRodEntity.class);
        if (cooler == null || rod == null) { helper.fail("Cooler or rod block entity was not created"); return; }

        cooler.heat = 1_000D;
        rod.heat = 1_000D;
        cooler.tanks[0].setFill(50);
        cooler.tanks[1].setFill(0);
        RbmkSimulation.get(helper.getLevel()).tickOnce();

        check(helper, "cooler cold coolant", cooler.tanks[0].getFill(), 0);
        check(helper, "cooler warm coolant", cooler.tanks[1].getFill(), 50);
        check(helper, "cooler own heat", cooler.heat, 800D);
        check(helper, "cooler neighbour heat", rod.heat, 800D);
        RBMKDials.config.reset();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void heaterUsesOriginalHeatExchangerArithmetic(GameTestHelper helper) {
        RBMKDials.config.reset();
        RBMKDials.setPassiveCooling(0D);
        RBMKDials.setPassiveCoolingInner(0D);
        RbmkHeaterEntity heater = place(helper, new BlockPos(1, 1, 1), RbmkAuxRegistration.RBMK_HEATER.get(), RbmkHeaterEntity.class);
        if (heater == null) { helper.fail("Heater block entity was not created"); return; }

        heater.heat = 1_000D;
        heater.feed.setFill(16_000);
        heater.steam.setFill(0);
        RbmkSimulation.get(helper.getLevel()).tickOnce();

        check(helper, "heater feed", heater.feed.getFill(), 13_334);
        check(helper, "heater output", heater.steam.getFill(), 2_666);
        check(helper, "heater heat", heater.heat, 600.1D);

        heater.heat = 40D;
        heater.feed.setFill(16_000);
        heater.steam.setFill(0);
        RbmkSimulation.get(helper.getLevel()).tickOnce();
        check(helper, "heater below heat floor", heater.feed.getFill(), 16_000);
        check(helper, "heater below heat floor output", heater.steam.getFill(), 0);
        RBMKDials.config.reset();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void outgasserFluxGateAndProgress(GameTestHelper helper) {
        RBMKDials.config.reset();
        RbmkOutgasserEntity outgasser = place(helper, new BlockPos(1, 1, 1), RbmkAuxRegistration.RBMK_OUTGASSER.get(), RbmkOutgasserEntity.class);
        if (outgasser == null) { helper.fail("Outgasser block entity was not created"); return; }

        ItemStack input = new ItemStack(NuclearMaterials.item("ingot_th232"));
        outgasser.setItem(0, input.copy());
        outgasser.receiveFlux(new RbmkNeutronStream(outgasser, 0, 1, 5_000D, 0D));
        check(helper, "outgasser first flux", outgasser.progress, 5_000D);

        outgasser.receiveFlux(new RbmkNeutronStream(outgasser, 0, 1, 10_000D, 1D));
        check(helper, "outgasser ratio efficiency", outgasser.progress, 7_000D);

        outgasser.receiveFlux(new RbmkNeutronStream(outgasser, 0, 1, 4_000D, 0D));
        check(helper, "outgasser progress reset", outgasser.progress, 0D);
        if (!outgasser.getItem(1).is(NuclearMaterials.item("ingot_thorium_fuel"))) {
            helper.fail("Outgasser did not produce ingot_thorium_fuel"); return;
        }
        if (outgasser.getItem(1).getCount() != 1) { helper.fail("Outgasser output count is not one"); return; }

        outgasser.receiveFlux(new RbmkNeutronStream(outgasser, 0, 1, 5_000D, 0D));
        check(helper, "empty outgasser flux gate", outgasser.progress, 0D);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void storageKeepsTwelveRodSlotsAndCompacts(GameTestHelper helper) {
        RbmkStorageEntity storage = place(helper, new BlockPos(1, 1, 1), RbmkAuxRegistration.RBMK_STORAGE.get(), RbmkStorageEntity.class);
        if (storage == null) { helper.fail("Storage block entity was not created"); return; }
        if (storage.getContainerSize() != 12) { helper.fail("Storage does not have twelve slots"); return; }

        ItemStack rod = new ItemStack(RbmkItems.RBMK_FUEL_RA226BE.get());
        if (!storage.canLoad(rod)) { helper.fail("Empty storage rejects a rod load"); return; }
        storage.load(rod.copy());
        if (!storage.getItem(11).is(RbmkItems.RBMK_FUEL_RA226BE.get()) || storage.canLoad(rod)) {
            helper.fail("Storage load does not use slot 11"); return;
        }
        if (storage.canUnload()) { helper.fail("Storage reports an unload with an empty slot 0"); return; }

        storage.setItem(0, rod.copy());
        if (!storage.canUnload() || !storage.provideNext().is(RbmkItems.RBMK_FUEL_RA226BE.get())) {
            helper.fail("Storage unload does not use slot 0"); return;
        }
        storage.unload();
        if (!storage.getItem(0).isEmpty()) { helper.fail("Storage unload left the rod in slot 0"); return; }
        if (storage.isItemValidForSlot(0, new ItemStack(Items.DIRT)) || !storage.isItemValidForSlot(0, rod)) {
            helper.fail("Storage slot rule is not fuel-rod only"); return;
        }

        storage.setItem(5, rod.copy());
        storage.compact();
        if (!storage.getItem(5).isEmpty() || !storage.getItem(4).is(RbmkItems.RBMK_FUEL_RA226BE.get())) {
            helper.fail("Storage compaction did not move the rod one slot"); return;
        }
        for (int i = 0; i < 4; i++) storage.compact();
        if (!storage.getItem(0).is(RbmkItems.RBMK_FUEL_RA226BE.get())) {
            helper.fail("Storage compaction did not reach slot 0"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void autoloaderLoadsAndUnloadsAnAdjacentRodColumn(GameTestHelper helper) {
        RbmkRodEntity rod = place(helper, new BlockPos(1, 1, 1), RbmkRegistration.RBMK_ROD.get(), RbmkRodEntity.class);
        RbmkAutoloaderEntity loader = place(helper, new BlockPos(1, 2, 1), RbmkAuxRegistration.RBMK_AUTOLOADER.get(), RbmkAutoloaderEntity.class);
        if (rod == null || loader == null) { helper.fail("Autoloader or rod block entity was not created"); return; }

        ItemStack fresh = new ItemStack(RbmkItems.RBMK_FUEL_RA226BE.get());
        loader.setItem(0, fresh.copy());
        for (int t = 0; t <= 300; t++) loader.tickLoader(t);

        if (rod.getRod().isEmpty()) { helper.fail("Autoloader did not load a rod into the column"); return; }
        if (!loader.getItem(0).isEmpty()) { helper.fail("Autoloader did not consume its input rod"); return; }
        if (loader.cycle != 50) { helper.fail("Autoloader default cycle is not 50"); return; }

        RbmkFuelRodItem fuel = (RbmkFuelRodItem) rod.getRod().getItem();
        RbmkFuelRodItem.setYield(rod.getRod(), fuel.yield * 0.1D);
        loader.setItem(0, fresh.copy());
        for (int t = 301; t <= 700; t++) loader.tickLoader(t);

        if (rod.getRod().isEmpty() || RbmkFuelRodItem.getEnrichment(rod.getRod()) < 0.99D) {
            helper.fail("Autoloader did not insert the fresh rod after unloading"); return;
        }
        ItemStack unloaded = loader.getItem(9);
        if (unloaded.isEmpty() || !(unloaded.getItem() instanceof RbmkFuelRodItem)
                || RbmkFuelRodItem.getEnrichment(unloaded) > 0.2D) {
            helper.fail("Autoloader did not move the depleted rod to the output slots"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void steamPortsMoveReasimWaterAndSteam(GameTestHelper helper) {
        RBMKDials.config.reset();
        RBMKDials.setReasimBoilers(true);
        RbmkRodEntity inletRod = place(helper, new BlockPos(1, 1, 0), RbmkRegistration.RBMK_ROD.get(), RbmkRodEntity.class);
        RbmkSteamInletEntity inlet = place(helper, new BlockPos(0, 1, 0), RbmkAuxRegistration.RBMK_STEAM_INLET.get(), RbmkSteamInletEntity.class);
        RbmkRodEntity outletRod = place(helper, new BlockPos(1, 1, 2), RbmkRegistration.RBMK_ROD.get(), RbmkRodEntity.class);
        RbmkSteamOutletEntity outlet = place(helper, new BlockPos(0, 1, 2), RbmkAuxRegistration.RBMK_STEAM_OUTLET.get(), RbmkSteamOutletEntity.class);
        if (inletRod == null || inlet == null || outletRod == null || outlet == null) {
            helper.fail("Steam port block entity was not created"); return;
        }

        inlet.tank.setFill(32_000);
        outletRod.reasimSteam = 5_000;
        inlet.serverTick();
        outlet.serverTick();

        check(helper, "inlet column water", inletRod.reasimWater, 16_000);
        check(helper, "inlet tank", inlet.tank.getFill(), 16_000);
        check(helper, "outlet tank", outlet.tank.getFill(), 5_000);
        check(helper, "outlet column steam", outletRod.reasimSteam, 0);
        RBMKDials.config.reset();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void auxiliaryNbtRoundTrips(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockState state = RbmkAuxRegistration.RBMK_BOILER.get().defaultBlockState();

        RbmkBoilerEntity boiler = new RbmkBoilerEntity(pos, state);
        boiler.heat = 321.5D;
        boiler.feed.setFill(1_234);
        boiler.steam.setTankType(HbmFluids.HOTSTEAM);
        boiler.steam.setFill(4_321);
        CompoundTag boilerTag = boiler.saveWithoutMetadata();
        RbmkBoilerEntity boilerCopy = new RbmkBoilerEntity(pos, state);
        boilerCopy.load(boilerTag);
        if (boilerCopy.heat != 321.5D || boilerCopy.feed.getFill() != 1_234
                || boilerCopy.steam.getFill() != 4_321 || boilerCopy.steam.getTankType() != HbmFluids.HOTSTEAM) {
            helper.fail("Boiler NBT did not round-trip"); return;
        }

        RbmkHeaterEntity heater = new RbmkHeaterEntity(pos, state);
        heater.heat = 654.25D;
        heater.feed.setFill(12_345);
        heater.steam.setTankType(HbmFluids.COOLANT_HOT);
        heater.steam.setFill(6_789);
        heater.setItem(0, new ItemStack(RbmkItems.RBMK_FUEL_RA226BE.get()));
        RbmkHeaterEntity heaterCopy = new RbmkHeaterEntity(pos, state);
        heaterCopy.load(heater.saveWithoutMetadata());
        if (heaterCopy.heat != 654.25D || heaterCopy.feed.getFill() != 12_345 || heaterCopy.steam.getFill() != 6_789
                || heaterCopy.steam.getTankType() != HbmFluids.COOLANT_HOT || heaterCopy.getItem(0).isEmpty()) {
            helper.fail("Heater NBT did not round-trip"); return;
        }

        RbmkOutgasserEntity outgasser = new RbmkOutgasserEntity(pos, state);
        outgasser.progress = 4_321.25D;
        outgasser.gas.setFill(1_111);
        outgasser.setItem(0, new ItemStack(NuclearMaterials.item("ingot_th232")));
        RbmkOutgasserEntity outgasserCopy = new RbmkOutgasserEntity(pos, state);
        outgasserCopy.load(outgasser.saveWithoutMetadata());
        if (outgasserCopy.progress != 4_321.25D || outgasserCopy.gas.getFill() != 1_111
                || outgasserCopy.gas.getTankType() != HbmFluids.TRITIUM || outgasserCopy.getItem(0).isEmpty()) {
            helper.fail("Outgasser NBT did not round-trip"); return;
        }

        RbmkStorageEntity storage = new RbmkStorageEntity(pos, state);
        storage.setItem(3, new ItemStack(RbmkItems.RBMK_FUEL_RA226BE.get()));
        RbmkStorageEntity storageCopy = new RbmkStorageEntity(pos, state);
        storageCopy.load(storage.saveWithoutMetadata());
        if (!storageCopy.getItem(3).is(RbmkItems.RBMK_FUEL_RA226BE.get())) {
            helper.fail("Storage NBT did not round-trip"); return;
        }

        RbmkAutoloaderEntity autoloader = new RbmkAutoloaderEntity(pos, state);
        autoloader.piston = 0.75D;
        autoloader.isRetracting = false;
        autoloader.delay = 7;
        autoloader.cycle = 65;
        autoloader.setItem(9, new ItemStack(RbmkItems.RBMK_FUEL_RA226BE.get()));
        RbmkAutoloaderEntity autoloaderCopy = new RbmkAutoloaderEntity(pos, state);
        autoloaderCopy.load(autoloader.saveWithoutMetadata());
        if (autoloaderCopy.piston != 0.75D || autoloaderCopy.isRetracting || autoloaderCopy.delay != 7
                || autoloaderCopy.cycle != 65 || autoloaderCopy.getItem(9).isEmpty()) {
            helper.fail("Autoloader NBT did not round-trip"); return;
        }
        helper.succeed();
    }

    private static <T> T place(GameTestHelper helper, BlockPos pos, Block block, Class<T> type) {
        helper.setBlock(pos, block);
        Object entity = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        return type.isInstance(entity) ? type.cast(entity) : null;
    }

    private static void check(GameTestHelper helper, String what, double actual, double expected) {
        if (Math.abs(actual - expected) > EPS) helper.fail(what + " is " + actual + ", expected " + expected);
    }

    private static void check(GameTestHelper helper, String what, int actual, int expected) {
        if (actual != expected) helper.fail(what + " is " + actual + ", expected " + expected);
    }
}
