package com.hbm.port.machine.rbmk;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.rbmk.RbmkControlAutoEntity.RBMKFunction;
import com.hbm.port.radiation.EntityRadiation;
import com.hbm.port.radiation.RadiationData;
import com.hbm.port.radiation.RadiationRegistration;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Contract tests for RBMK stage 3: the automatic control curves, the ReaSim eight-ray spread and
 * boiler values, the powered ReaSim control, the meltdown shell/debris sequence, debris
 * lifetimes and radiation, the radiating/digamma shells and the NBT keys.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class RbmkStage3GameTests {
    private static final String TEMPLATE = "empty";
    private static final double EPS = 1.0E-9D;

    @GameTest(template = TEMPLATE)
    public static void stageThreeBlocksMatchTheOriginal(GameTestHelper helper) {
        Block[] columns = { RbmkStage3Registration.RBMK_CONTROL_AUTO.get(),
                RbmkStage3Registration.RBMK_CONTROL_REASIM.get(),
                RbmkStage3Registration.RBMK_CONTROL_REASIM_AUTO.get(),
                RbmkStage3Registration.RBMK_ROD_REASIM.get(),
                RbmkStage3Registration.RBMK_ROD_REASIM_MOD.get() };
        for (Block block : columns) {
            if (block.defaultDestroyTime() != 3F || block.getExplosionResistance() != 30F) {
                helper.fail("Stage 3 column does not keep hardness 3 / resistance 30: " + block); return;
            }
            if (!block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail("Stage 3 column is missing the pickaxe tag: " + block); return;
            }
            if (block.asItem() == Items.AIR) { helper.fail("Stage 3 column has no item form: " + block); return; }
        }

        Block[] debris = { RbmkStage3Registration.PRIBRIS.get(), RbmkStage3Registration.PRIBRIS_BURNING.get(),
                RbmkStage3Registration.PRIBRIS_RADIATING.get(), RbmkStage3Registration.PRIBRIS_DIGAMMA.get() };
        for (Block block : debris) {
            if (block.defaultDestroyTime() != 50F || block.getExplosionResistance() != 600F) {
                helper.fail("Debris shell does not keep hardness 50 / resistance 600: " + block); return;
            }
            if (block.asItem() == Items.AIR) { helper.fail("Debris shell has no item form: " + block); return; }
        }

        String[] ids = { "rbmk_control_auto", "rbmk_control_reasim", "rbmk_control_reasim_auto",
                "rbmk_rod_reasim", "rbmk_rod_reasim_mod", "pribris", "pribris_burning", "pribris_radiating",
                "pribris_digamma" };
        Block[] blocks = { RbmkStage3Registration.RBMK_CONTROL_AUTO.get(),
                RbmkStage3Registration.RBMK_CONTROL_REASIM.get(),
                RbmkStage3Registration.RBMK_CONTROL_REASIM_AUTO.get(),
                RbmkStage3Registration.RBMK_ROD_REASIM.get(),
                RbmkStage3Registration.RBMK_ROD_REASIM_MOD.get(),
                RbmkStage3Registration.PRIBRIS.get(), RbmkStage3Registration.PRIBRIS_BURNING.get(),
                RbmkStage3Registration.PRIBRIS_RADIATING.get(), RbmkStage3Registration.PRIBRIS_DIGAMMA.get() };
        for (int i = 0; i < ids.length; i++) {
            if (!ForgeRegistries.BLOCKS.getKey(blocks[i]).getPath().equals(ids[i])) {
                helper.fail("Stage 3 block id changed: " + ForgeRegistries.BLOCKS.getKey(blocks[i])); return;
            }
        }

        if (((RbmkRodBlock) RbmkStage3Registration.RBMK_ROD_REASIM.get()).moderated
                || !((RbmkRodBlock) RbmkStage3Registration.RBMK_ROD_REASIM_MOD.get()).moderated
                || !((RbmkRodBlock) RbmkStage3Registration.RBMK_ROD_REASIM.get()).reaSim) {
            helper.fail("The ReaSim rod moderated/reaSim flags are wrong"); return;
        }
        if (((RbmkControlAutoBlock) RbmkStage3Registration.RBMK_CONTROL_AUTO.get()).powered
                || !((RbmkControlAutoBlock) RbmkStage3Registration.RBMK_CONTROL_REASIM_AUTO.get()).powered) {
            helper.fail("The automatic control powered flags are wrong"); return;
        }
        if (!(RbmkStage3Registration.RBMK_CONTROL_REASIM.get() instanceof RbmkPoweredBlock)) {
            helper.fail("The manual ReaSim control is not powered"); return;
        }
        if (ForgeRegistries.BLOCK_ENTITY_TYPES.getKey(RbmkStage3Registration.RBMK_CONTROL_AUTO_ENTITY.get()) == null
                || ForgeRegistries.BLOCK_ENTITY_TYPES.getKey(RbmkStage3Registration.RBMK_ROD_REASIM_ENTITY.get()) == null
                || ForgeRegistries.ENTITY_TYPES.getKey(RbmkStage3Registration.RBMK_DEBRIS_ENTITY.get()) == null
                || ForgeRegistries.MENU_TYPES.getKey(RbmkStage3Registration.RBMK_CONTROL_MENU.get()) == null) {
            helper.fail("A stage 3 registry entry is missing"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void autoControlMapsHeatThroughTheOriginalCurves(GameTestHelper helper) {
        RBMKDials.config.reset();
        RbmkControlAutoEntity auto = place(helper, new BlockPos(1, 1, 1),
                RbmkStage3Registration.RBMK_CONTROL_AUTO.get(), RbmkControlAutoEntity.class);
        if (auto == null) { helper.fail("Automatic control block entity was not created"); return; }

        auto.heatLower = 400D;
        auto.heatUpper = 600D;
        auto.levelLower = 10D;
        auto.levelUpper = 90D;

        auto.function = RBMKFunction.LINEAR;
        auto.heat = 500D;
        auto.tickColumn();
        check(helper, "linear target", auto.targetLevel, 0.5D);

        auto.function = RBMKFunction.QUAD_UP;
        auto.heat = 500D;
        auto.tickColumn();
        check(helper, "quadratic target", auto.targetLevel, 0.3D);

        auto.function = RBMKFunction.QUAD_DOWN;
        auto.heat = 500D;
        auto.tickColumn();
        check(helper, "inverse quadratic target", auto.targetLevel, 0.7D);

        auto.function = RBMKFunction.LINEAR;
        auto.heat = 300D;
        auto.tickColumn();
        check(helper, "below lower heat bound", auto.targetLevel, 0.1D);

        auto.heat = 700D;
        auto.tickColumn();
        check(helper, "above upper heat bound", auto.targetLevel, 0.9D);

        auto.heatLower = 0D;
        auto.heatUpper = 1_000D;
        auto.levelLower = 200D;
        auto.levelUpper = 300D;
        auto.heat = 500D;
        auto.tickColumn();
        check(helper, "target upper clamp", auto.targetLevel, 1D);

        auto.levelLower = -200D;
        auto.levelUpper = -100D;
        auto.heat = 500D;
        auto.tickColumn();
        check(helper, "target lower clamp", auto.targetLevel, 0D);

        auto.levelLower = 0D;
        auto.levelUpper = 100D;
        auto.level = 0D;
        auto.levelLower = 100D;
        auto.levelUpper = 100D;
        auto.heat = 500D;
        auto.tickColumn();
        check(helper, "auto control movement", auto.level, RbmkControlEntity.SPEED);
        RBMKDials.config.reset();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void autoControlTargetFollowsColumnHeatFromFlux(GameTestHelper helper) {
        RBMKDials.config.reset();
        RbmkRodEntity rod = place(helper, new BlockPos(1, 1, 1), RbmkRegistration.RBMK_ROD.get(), RbmkRodEntity.class);
        RbmkControlAutoEntity auto = place(helper, new BlockPos(2, 1, 1),
                RbmkStage3Registration.RBMK_CONTROL_AUTO.get(), RbmkControlAutoEntity.class);
        if (rod == null || auto == null) { helper.fail("Rod or automatic control block entity was not created"); return; }

        auto.heatLower = 0D;
        auto.heatUpper = 1_000D;
        auto.levelLower = 0D;
        auto.levelUpper = 100D;
        rod.heat = 1_000D;
        auto.heat = 0D;

        RbmkSimulation.get(helper.getLevel()).tickOnce();
        check(helper, "heat after one shared move", auto.heat, 177.91D);
        check(helper, "target from the heated column", auto.targetLevel, 0.1D);
        RBMKDials.config.reset();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void reaSimRodEmitsEightRaysAtThreeQuartersFlux(GameTestHelper helper) {
        RBMKDials.config.reset();
        RbmkSimulation simulation = RbmkSimulation.get(helper.getLevel());
        RbmkRodEntity reaSim = place(helper, new BlockPos(5, 1, 5),
                RbmkStage3Registration.RBMK_ROD_REASIM.get(), RbmkRodEntity.class);
        RbmkRodEntity normal = place(helper, new BlockPos(1, 1, 1), RbmkRegistration.RBMK_ROD.get(), RbmkRodEntity.class);
        if (reaSim == null || normal == null) { helper.fail("Rod block entity was not created"); return; }
        reaSim.setRod(new ItemStack(RbmkItems.RBMK_FUEL_RA226BE.get()));
        normal.setRod(new ItemStack(RbmkItems.RBMK_FUEL_RA226BE.get()));

        simulation.tickOnce();
        if (reaSim.getConsoleType() != RbmkColumnType.FUEL_SIM) {
            helper.fail("ReaSim rod does not report the FUEL_SIM console type"); return;
        }

        int reaSimRays = 0;
        int normalRays = 0;
        double angleSum = 0D;
        List<Double> angles = new java.util.ArrayList<>();
        for (RbmkNeutronStream stream : simulation.pendingStreams()) {
            if (stream.origin == reaSim) {
                reaSimRays++;
                check(helper, "ReaSim ray flux", stream.fluxQuantity, 15D);
                angles.add(Math.toDegrees(Math.atan2(stream.dirZ, stream.dirX)));
                angleSum += Math.sqrt(stream.dirX * stream.dirX + stream.dirZ * stream.dirZ);
            }
            if (stream.origin == normal) {
                normalRays++;
                check(helper, "normal ray flux", stream.fluxQuantity, 20D);
            }
        }
        if (reaSimRays != 8) { helper.fail("ReaSim rod emitted " + reaSimRays + " rays, expected 8"); return; }
        if (normalRays != 4) { helper.fail("Normal rod emitted " + normalRays + " rays, expected 4"); return; }
        if (Math.abs(angleSum - 8D) > 1.0E-6D) { helper.fail("ReaSim ray vectors are not unit length"); return; }

        angles.sort(Double::compare);
        for (int i = 0; i < angles.size(); i++) {
            double next = i + 1 < angles.size() ? angles.get(i + 1) : angles.get(0) + 360D;
            if (Math.abs(next - angles.get(i) - 45D) > 1.0E-6D) {
                helper.fail("ReaSim rays are not 45 degrees apart: " + angles); return;
            }
        }
        double offset = ((angles.get(0) % 45D) + 45D) % 45D;
        if (offset > 1.0E-6D && Math.abs(offset - 9D) > 1.0E-6D && Math.abs(offset - 18D) > 1.0E-6D
                && Math.abs(offset - 27D) > 1.0E-6D && Math.abs(offset - 36D) > 1.0E-6D) {
            helper.fail("ReaSim rotation is not a multiple of 9 degrees: " + offset); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void reaSimRodBoilsWaterWithTheOriginalRate(GameTestHelper helper) {
        RBMKDials.config.reset();
        RBMKDials.setReasimBoilers(true);
        RBMKDials.setPassiveCooling(0D);
        RBMKDials.setPassiveCoolingInner(0D);
        RbmkRodEntity rod = place(helper, new BlockPos(1, 1, 1),
                RbmkStage3Registration.RBMK_ROD_REASIM.get(), RbmkRodEntity.class);
        if (rod == null) { helper.fail("ReaSim rod block entity was not created"); return; }

        rod.heat = 3_000D;
        rod.reasimWater = 16_000;
        rod.reasimSteam = 0;
        RbmkSimulation.get(helper.getLevel()).tickOnce();

        check(helper, "ReaSim water after one tick", rod.reasimWater, 15_200);
        check(helper, "ReaSim steam after one tick", rod.reasimSteam, 800);
        check(helper, "ReaSim heat after one tick", rod.heat, 2_920D);

        rod.heat = 99D;
        rod.reasimWater = 1_000;
        RbmkSimulation.get(helper.getLevel()).tickOnce();
        check(helper, "ReaSim water below heat floor", rod.reasimWater, 1_000);
        check(helper, "ReaSim steam below heat floor", rod.reasimSteam, 800);
        RBMKDials.config.reset();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void reaSimControlNeedsTheOriginalPower(GameTestHelper helper) {
        RBMKDials.config.reset();
        RbmkSimulation simulation = RbmkSimulation.get(helper.getLevel());
        RbmkControlManualEntity manual = place(helper, new BlockPos(1, 1, 1),
                RbmkStage3Registration.RBMK_CONTROL_REASIM.get(), RbmkControlManualEntity.class);
        RbmkControlAutoEntity auto = place(helper, new BlockPos(5, 1, 5),
                RbmkStage3Registration.RBMK_CONTROL_REASIM_AUTO.get(), RbmkControlAutoEntity.class);
        RbmkControlAutoEntity free = place(helper, new BlockPos(9, 1, 9),
                RbmkStage3Registration.RBMK_CONTROL_AUTO.get(), RbmkControlAutoEntity.class);
        if (manual == null || auto == null || free == null) { helper.fail("Control block entity was not created"); return; }

        if (!manual.isPowered() || !auto.isPowered() || free.isPowered()) {
            helper.fail("Control powered flags do not follow the original block list"); return;
        }
        if (manual.getMaxPower() != 50_000L || !manual.canConnect(net.minecraft.core.Direction.DOWN)
                || manual.canConnect(net.minecraft.core.Direction.UP)
                || manual.getPriority() != com.hbm.port.api.energy.IEnergyReceiver.ConnectionPriority.LOW) {
            helper.fail("ReaSim control power interface does not keep the original values"); return;
        }
        if (free.getMaxPower() != 0L || free.canConnect(net.minecraft.core.Direction.DOWN)) {
            helper.fail("The unpowered control accepts energy"); return;
        }

        manual.setTarget(1D);
        simulation.tickOnce();
        check(helper, "unpowered control did not move", manual.level, 0D);
        if (manual.hasPower) { helper.fail("Unpowered control reports power"); return; }

        manual.setPower(5_000L);
        simulation.tickOnce();
        check(helper, "first powered step", manual.level, RbmkControlEntity.SPEED);
        check(helper, "power after first step", manual.power, 0L);

        simulation.tickOnce();
        check(helper, "control without power did not move", manual.level, RbmkControlEntity.SPEED);

        auto.setPower(50_000L);
        auto.heatLower = 0D;
        auto.heatUpper = 1_000D;
        auto.levelLower = 0D;
        auto.levelUpper = 100D;
        auto.heat = 500D;
        auto.targetLevel = 0.5D;
        simulation.tickOnce();
        check(helper, "powered automatic step", auto.level, RbmkControlEntity.SPEED);
        check(helper, "automatic power drain", auto.power, 45_000L);

        free.setTarget(1D);
        free.heatLower = 0D;
        free.heatUpper = 1_000D;
        free.levelLower = 0D;
        free.levelUpper = 100D;
        free.heat = 500D;
        simulation.tickOnce();
        check(helper, "unpowered automatic control still moves", free.level, RbmkControlEntity.SPEED);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void controlAutoNbtRoundTrips(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockState state = RbmkStage3Registration.RBMK_CONTROL_AUTO.get().defaultBlockState();
        RbmkControlAutoEntity auto = new RbmkControlAutoEntity(pos, state);
        auto.heat = 321.5D;
        auto.level = 0.42D;
        auto.targetLevel = 0.88D;
        auto.levelLower = 11.5D;
        auto.levelUpper = 77.5D;
        auto.heatLower = 123.5D;
        auto.heatUpper = 4_567.5D;
        auto.function = RBMKFunction.QUAD_DOWN;

        CompoundTag tag = auto.saveWithoutMetadata();
        RbmkControlAutoEntity copy = new RbmkControlAutoEntity(pos.offset(0, 4, 0), state);
        copy.load(tag);
        check(helper, "NBT auto heat", copy.heat, 321.5D);
        check(helper, "NBT auto level", copy.level, 0.42D);
        check(helper, "NBT auto target", copy.targetLevel, 0.88D);
        check(helper, "NBT auto levelLower", copy.levelLower, 11.5D);
        check(helper, "NBT auto levelUpper", copy.levelUpper, 77.5D);
        check(helper, "NBT auto heatLower", copy.heatLower, 123.5D);
        check(helper, "NBT auto heatUpper", copy.heatUpper, 4_567.5D);
        if (copy.function != RBMKFunction.QUAD_DOWN) { helper.fail("NBT auto function did not round-trip"); return; }

        CompoundTag legacy = tag.copy();
        legacy.remove("function");
        RbmkControlAutoEntity legacyCopy = new RbmkControlAutoEntity(pos.offset(0, 4, 0), state);
        legacyCopy.load(legacy);
        if (legacyCopy.function != RBMKFunction.LINEAR) {
            helper.fail("A tag without function does not fall back to LINEAR"); return;
        }

        RbmkControlManualEntity manual = new RbmkControlManualEntity(pos, state);
        manual.level = 0.25D;
        manual.targetLevel = 0.75D;
        RbmkControlManualEntity manualCopy = new RbmkControlManualEntity(pos.offset(0, 4, 0), state);
        manualCopy.load(manual.saveWithoutMetadata());
        check(helper, "NBT manual level", manualCopy.level, 0.25D);
        check(helper, "NBT manual target", manualCopy.targetLevel, 0.75D);
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void meltdownWritesTheOriginalShellAndSpawnsDebris(GameTestHelper helper) {
        RBMKDials.config.reset();
        RbmkRodEntity rod = place(helper, new BlockPos(1, 1, 1), RbmkRegistration.RBMK_ROD.get(), RbmkRodEntity.class);
        if (rod == null) { helper.fail("Rod block entity was not created"); return; }
        rod.setRod(new ItemStack(RbmkItems.RBMK_FUEL_RA226BE.get()));
        rod.heat = 2_000D;

        BlockPos absolute = helper.absolutePos(new BlockPos(1, 1, 1));
        AABB area = new AABB(absolute).inflate(12D);
        List<RbmkDebrisEntity> before = List.copyOf(helper.getLevel().getEntitiesOfClass(RbmkDebrisEntity.class, area));
        rod.meltdown();

        for (int i = 0; i <= 3; i++) {
            BlockState state = helper.getBlockState(new BlockPos(1, 1 + i, 1));
            boolean shell = state.is(RbmkStage3Registration.PRIBRIS.get())
                    || state.is(RbmkStage3Registration.PRIBRIS_BURNING.get());
            if (i == 0 && !state.is(RbmkStage3Registration.PRIBRIS.get())) {
                helper.fail("Meltdown did not place pribris at the column bottom: " + state); return;
            }
            if (i > 0 && !shell && !state.isAir()) {
                helper.fail("Meltdown left an unexpected block in the column: " + state); return;
            }
        }
        if (!rod.getRod().isEmpty()) { helper.fail("Meltdown did not destroy the fuel rod"); return; }

        List<RbmkDebrisEntity> debris = helper.getLevel().getEntitiesOfClass(RbmkDebrisEntity.class,
                new AABB(absolute).inflate(12D));
        debris.removeAll(before);
        int fuel = 0;
        int element = 0;
        int other = 0;
        for (RbmkDebrisEntity entity : debris) {
            switch (entity.getDebrisType()) {
                case FUEL -> fuel++;
                case ELEMENT -> element++;
                default -> other++;
            }
        }
        if (fuel < 1 || fuel > 3) { helper.fail("Meltdown spawned " + fuel + " fuel chunks, expected 1..3"); return; }
        if (element != 1) { helper.fail("Meltdown spawned " + element + " element chunks, expected 1"); return; }
        if (other != 0) { helper.fail("Meltdown spawned " + other + " unexpected debris"); return; }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void meltdownMeltsEveryConnectedColumn(GameTestHelper helper) {
        RBMKDials.config.reset();
        place(helper, new BlockPos(1, 1, 1), RbmkRegistration.RBMK_BLANK.get(), RbmkBlankEntity.class);
        RbmkBlankEntity middle = place(helper, new BlockPos(2, 1, 1), RbmkRegistration.RBMK_BLANK.get(), RbmkBlankEntity.class);
        place(helper, new BlockPos(3, 1, 1), RbmkRegistration.RBMK_BLANK.get(), RbmkBlankEntity.class);
        if (middle == null) { helper.fail("Middle column block entity was not created"); return; }

        middle.heat = 2_000D;
        middle.meltdown();

        for (int x = 1; x <= 3; x++) {
            if (!helper.getBlockState(new BlockPos(x, 1, 1)).is(RbmkStage3Registration.PRIBRIS.get())) {
                helper.fail("Connected column at x=" + x + " was not melted"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void superheatedColumnsMeltDownOnTheirOwn(GameTestHelper helper) {
        RBMKDials.config.reset();
        RbmkRodEntity rod = place(helper, new BlockPos(1, 1, 1), RbmkRegistration.RBMK_ROD.get(), RbmkRodEntity.class);
        if (rod == null) { helper.fail("Rod block entity was not created"); return; }

        rod.setRod(new ItemStack(RbmkItems.RBMK_FUEL_RA226BE.get()));
        rod.heat = 2_000D;
        RbmkSimulation.get(helper.getLevel()).tickOnce();

        if (!rod.isRemoved()) { helper.fail("A column above the melting point did not melt down"); return; }
        if (!helper.getBlockState(new BlockPos(1, 1, 1)).is(RbmkStage3Registration.PRIBRIS.get())) {
            helper.fail("The superheated column did not leave pribris"); return;
        }
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void columnAndStreamRadiateLikeTheOriginal(GameTestHelper helper) {
        RBMKDials.config.reset();
        ServerLevel level = helper.getLevel();
        RadiationData.get(level).clear();

        RbmkRodEntity rod = place(helper, new BlockPos(1, 1, 1), RbmkRegistration.RBMK_ROD.get(), RbmkRodEntity.class);
        if (rod == null) { helper.fail("Rod block entity was not created"); return; }

        rod.radiateFromFlux(level, 20D);
        BlockPos rodPos = helper.absolutePos(new BlockPos(1, 1, 1));
        float columnRad = RadiationData.get(level).getChunkValue(rodPos.getX() >> 4, rodPos.getZ() >> 4);
        check(helper, "column radiation from 20 flux", columnRad, 1F);

        RadiationData.get(level).clear();
        rod.setRod(new ItemStack(RbmkItems.RBMK_FUEL_RA226BE.get()));
        RbmkSimulation simulation = RbmkSimulation.get(level);
        simulation.tickOnce();
        simulation.tickOnce();
        boolean sprayed = false;
        for (int dx = -2; dx <= 2 && !sprayed; dx++) {
            for (int dz = -2; dz <= 2 && !sprayed; dz++) {
                sprayed = RadiationData.get(level, rodPos.getX() + dx, rodPos.getY(), rodPos.getZ() + dz) > 0F;
            }
        }
        if (!sprayed) { helper.fail("The neutron stream did not spray any chunk radiation"); return; }
        RadiationData.get(level).clear();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void debrisLifetimesAndNbtMatchTheOriginal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos absolute = helper.absolutePos(new BlockPos(1, 1, 1));
        int[] lifetimes = { 3 * 60 * 20, 3 * 60 * 20, 10 * 60 * 20, 60 * 20, 15 * 60 * 20, 30 * 20 };
        for (int i = 0; i < lifetimes.length; i++) {
            RbmkDebrisEntity entity = new RbmkDebrisEntity(level, absolute.getX() + 0.5D, absolute.getY() + 0.5D,
                    absolute.getZ() + 0.5D, RbmkDebrisType.values()[i]);
            if (entity.getLifetime() != lifetimes[i]) {
                helper.fail("Debris lifetime " + RbmkDebrisType.values()[i] + " is " + entity.getLifetime()
                        + ", expected " + lifetimes[i]); return;
            }
        }

        RbmkDebrisEntity fuel = new RbmkDebrisEntity(level, absolute.getX() + 0.5D, absolute.getY() + 0.5D,
                absolute.getZ() + 0.5D, RbmkDebrisType.FUEL);
        CompoundTag tag = new CompoundTag();
        fuel.addAdditionalSaveData(tag);
        RbmkDebrisEntity copy = new RbmkDebrisEntity(level, absolute.getX(), absolute.getY(), absolute.getZ(), RbmkDebrisType.BLANK);
        copy.readAdditionalSaveData(tag);
        if (copy.getDebrisType() != RbmkDebrisType.FUEL) { helper.fail("Debris NBT did not round-trip"); return; }

        RBMKDials.setPermaScrap(false);
        RbmkDebrisEntity expiring = new RbmkDebrisEntity(level, absolute.getX() + 0.5D, absolute.getY() + 0.5D,
                absolute.getZ() + 0.5D, RbmkDebrisType.BLANK);
        level.addFreshEntity(expiring);
        expiring.tickCount = 4_000;
        expiring.tick();
        if (!expiring.isRemoved()) { helper.fail("Debris did not expire after its lifetime"); return; }

        RBMKDials.setPermaScrap(true);
        RbmkDebrisEntity permanent = new RbmkDebrisEntity(level, absolute.getX() + 2.5D, absolute.getY() + 0.5D,
                absolute.getZ() + 0.5D, RbmkDebrisType.BLANK);
        level.addFreshEntity(permanent);
        permanent.tickCount = 4_000;
        permanent.tick();
        if (permanent.isRemoved()) { helper.fail("PermaScrap debris expired"); return; }
        permanent.discard();
        RBMKDials.config.reset();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void fuelDebrisRadiatesNearbyEntities(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos absolute = helper.absolutePos(new BlockPos(1, 1, 1));
        Cow cow = EntityType.COW.create(level);
        if (cow == null) { helper.fail("Could not create a test cow"); return; }
        cow.moveTo(absolute.getX() + 0.5D, absolute.getY(), absolute.getZ() + 0.5D, 0F, 0F);
        level.addFreshEntity(cow);

        RbmkDebrisEntity debris = new RbmkDebrisEntity(level, absolute.getX() + 0.5D, absolute.getY() + 1D,
                absolute.getZ() + 0.5D, RbmkDebrisType.FUEL);
        debris.tick();
        MobEffectInstance effect = cow.getEffect(RadiationRegistration.RADIATION_EFFECT.get());
        if (effect == null) { helper.fail("Fuel debris did not apply the radiation effect"); return; }
        if (effect.getAmplifier() != 9 || effect.getDuration() != 60 * 20) {
            helper.fail("Fuel debris effect is " + effect.getAmplifier() + "/" + effect.getDuration()
                    + ", expected 9/1200"); return;
        }

        RadiationRegistration.RADIATION_EFFECT.get().applyEffectTick(cow, 9);
        check(helper, "fuel debris radiation", EntityRadiation.getRadiation(cow), 0.5D);
        cow.discard();
        helper.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void radiatingDebrisContaminatesAndBurns(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, RbmkStage3Registration.PRIBRIS_RADIATING.get());
        BlockPos absolute = helper.absolutePos(pos);
        BlockState state = helper.getBlockState(pos);
        if (state.getValue(RbmkRadiatingDebrisBlock.CHARGE) != 0) {
            helper.fail("Radiating debris does not start at charge 0"); return;
        }
        if (!helper.getBlockState(pos).is(RbmkStage3Registration.PRIBRIS_RADIATING.get())) {
            helper.fail("Radiating debris block was not placed"); return;
        }
        RbmkRadiatingDebrisBlock block = (RbmkRadiatingDebrisBlock) RbmkStage3Registration.PRIBRIS_RADIATING.get();
        if (block.tickRate(level) < 20 || block.tickRate(level) > 39) {
            helper.fail("Radiating debris tick rate is outside 20..39"); return;
        }

        Cow far = EntityType.COW.create(level);
        Cow near = EntityType.COW.create(level);
        if (far == null || near == null) { helper.fail("Could not create test cows"); return; }
        far.moveTo(absolute.getX() + 0.5D, absolute.getY() + 0.5D, absolute.getZ() + 10.5D, 0F, 0F);
        near.moveTo(absolute.getX() + 0.5D, absolute.getY() + 0.5D, absolute.getZ() + 2.5D, 0F, 0F);
        level.addFreshEntity(far);
        level.addFreshEntity(near);

        block.radiate(level, absolute);

        if (EntityRadiation.getRadiation(far) <= 0F) { helper.fail("Radiating debris did not contaminate a distant entity"); return; }
        if (!near.isDeadOrDying()) { helper.fail("Radiating debris did not burn a close entity"); return; }
        far.discard();
        near.discard();

        helper.setBlock(new BlockPos(3, 1, 1), RbmkStage3Registration.PRIBRIS.get());
        helper.setBlock(new BlockPos(4, 1, 1), RbmkStage3Registration.PRIBRIS_DIGAMMA.get());
        BlockState digammaState = helper.getBlockState(new BlockPos(4, 1, 1));
        RbmkDigammaDebrisBlock digamma = (RbmkDigammaDebrisBlock) RbmkStage3Registration.PRIBRIS_DIGAMMA.get();
        digamma.tick(digammaState, level, helper.absolutePos(new BlockPos(4, 1, 1)), level.random);
        if (!helper.getBlockState(new BlockPos(3, 1, 1)).is(RbmkStage3Registration.PRIBRIS_DIGAMMA.get())) {
            helper.fail("Digamma debris did not convert the adjacent shell"); return;
        }
        helper.succeed();
    }

    private static <T> T place(GameTestHelper helper, BlockPos pos, Block block, Class<T> type) {
        helper.setBlock(pos, block);
        Object entity = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        return type == null ? null : type.isInstance(entity) ? type.cast(entity) : null;
    }

    private static void check(GameTestHelper helper, String what, double actual, double expected) {
        if (Math.abs(actual - expected) > EPS) helper.fail(what + " is " + actual + ", expected " + expected);
    }

    private static void check(GameTestHelper helper, String what, int actual, int expected) {
        if (actual != expected) helper.fail(what + " is " + actual + ", expected " + expected);
    }

    private static void check(GameTestHelper helper, String what, long actual, long expected) {
        if (actual != expected) helper.fail(what + " is " + actual + ", expected " + expected);
    }

    private static void check(GameTestHelper helper, String what, float actual, float expected) {
        if (Math.abs(actual - expected) > EPS) helper.fail(what + " is " + actual + ", expected " + expected);
    }
}
