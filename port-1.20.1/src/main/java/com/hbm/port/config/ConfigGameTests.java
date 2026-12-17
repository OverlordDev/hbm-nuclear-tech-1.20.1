package com.hbm.port.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.block.bomb.nuke.NukeBomb2Kind;
import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.block.pile.LegacyEntity;
import com.hbm.port.block.plants.PlantsRegistration;
import com.hbm.port.machine.anvil.AnvilIngredient;
import com.hbm.port.machine.anvil.AnvilSmithingRecipe;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import com.hbm.port.machine.epresschamber.ExposureChamberRecipes;
import com.hbm.port.machine.foundry.CrucibleEntity;
import com.hbm.port.machine.keyforgemisc.RtgEntity;
import com.hbm.port.machine.orbusprecass.PrecAssRecipes;
import com.hbm.port.machine.slopperradiolysis.RtgPelletItem;
import com.hbm.port.machine.slopperradiolysis.RtgPellets;
import com.hbm.port.machine.slopperradiolysis.SlopperRadiolysisRegistration;
import com.hbm.port.machine.utilmachines.ChimneyBrickEntity;
import com.hbm.port.machine.utilmachines.ChimneyIndustrialEntity;
import com.hbm.port.machine.utilmachines.UtilMachinesRegistration;
import com.hbm.port.material.tool.ability.ToolAbilityConfig;
import com.hbm.port.nuke.NukeExplosion;
import com.hbm.port.pollution.PollutionHandler;
import com.hbm.port.worldgen.hive.GlyphidHiveFeature;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the central {@code hbm.toml} config (config1 slice): registration and
 * original defaults, and the behaviour changes behind the wired gates (pollution multiplier
 * and enable toggle, hive gating, mycelium spread, RTG decay/scale, expensive mode, 528 mode,
 * rampant forcing, machine dynamic config, tool/LBSM sync and nuke values). Every test saves
 * the values it touches and restores them in a finally block, so later batches stay
 * deterministic.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ConfigGameTests {
    private static final ResourceLocation SPARKTICLE = new ResourceLocation(HbmPort.MOD_ID, "particle_sparkticle");
    private static final ResourceLocation SCHRABIDATE = new ResourceLocation(HbmPort.MOD_ID, "ingot_schrabidate");
    private static final ResourceLocation DEGENERATE = new ResourceLocation(HbmPort.MOD_ID, "item_expensive_degenerate_matter");

    @GameTest(template = "empty", batch = "config1")
    public static void registrationAndDefaultsMatchOriginal(GameTestHelper helper) {
        if (!ConfigRegistration.isRegistered()) {
            helper.fail("hbm.toml was never registered"); return;
        }
        if (HbmConfig.enable528() || HbmConfig.enableExpensiveMode() || HbmConfig.enableLBSM()
                || HbmConfig.enableMyceliumSpread() || HbmConfig.rampantMode()) {
            helper.fail("A default-off master toggle reads on"); return;
        }
        if (HbmConfig.pollutionMult() != 1D || !HbmConfig.enablePollution() || !HbmConfig.enablePoison()
                || !HbmConfig.enableHives() || HbmConfig.hiveSpawn() != 256
                || !HbmConfig.doRTGsDecay() || !HbmConfig.rtgDecay() || HbmConfig.scaleRTGPower()) {
            helper.fail("Pollution, hive or RTG defaults are not the original runtime values"); return;
        }
        if (!HbmConfig.rtgDecay() || HbmConfig.longDecayChance() != 216_000 || HbmConfig.shortDecayChance() != 18_000
                || HbmConfig.schrabOreChance() != 250) {
            helper.fail("VersatileConfig decay chances or schrab chance are wrong"); return;
        }
        if (HbmConfig.scoutThreshold() != 1D || HbmConfig.scoutSwarmSpawnChance() != 3
                || HbmConfig.swarmCooldown() != 2400 || HbmConfig.targetingThreshold() != 1D
                || HbmConfig.largeHiveChance() != 5 || HbmConfig.largeHiveThreshold() != 20
                || HbmConfig.rampantScoutSpawnThresh() != 13D || HbmConfig.rampantScoutSpawnChance() != 1400
                || HbmConfig.spawnMax() != 50D) {
            helper.fail("Glyphid defaults are not the original config values"); return;
        }
        if (HbmConfig.hellRad() != 0.1D || !HbmConfig.enableContamination() || !HbmConfig.enableChunkRads()
                || HbmConfig.buffMobThreshold() != 15D || HbmConfig.sootFogThreshold() != 35D
                || HbmConfig.disableAsbestos() || HbmConfig.disableCoal()) {
            helper.fail("Radiation, hazard or pollution defaults are wrong"); return;
        }
        if (HbmConfig.gadgetRadius() != 150 || HbmConfig.tsarRadius() != 500 || HbmConfig.missileRadius() != 100
                || HbmConfig.mk5() != 50 || HbmConfig.falloutRange() != 100 || HbmConfig.falloutDelay() != 4
                || HbmConfig.blastSpeed() != 1024 || HbmConfig.explosionAlgorithm() != 2
                || HbmConfig.ciwsAccuracy() != 50 || HbmConfig.recursionDepth() != 1000
                || HbmConfig.recursiveStone() || !HbmConfig.abilityVein()) {
            helper.fail("Bomb, tool or CIWS defaults are wrong"); return;
        }
        if (!HbmConfig.enable528ColtanDeposit() || HbmConfig.enable528ColtanSpawn() || HbmConfig.coltanRate() != 2
                || HbmConfig.enable528ReasimBoilers()) {
            helper.fail("528 sub-flag defaults or their off-forcing are wrong"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "config1")
    public static void pollutionMultiplierScalesEmissions(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int x = 400_000;
        int z = 400_000;
        double previous = HbmConfig.POLLUTION_MULT.get();
        try {
            PollutionHandler.clear(level);
            HbmConfig.POLLUTION_MULT.set(2.5D);
            PollutionHandler.incrementPollution(level, x, 64, z, PollutionType.SOOT, 4F);
            if (PollutionHandler.getPollution(level, x, 64, z, PollutionType.SOOT) != 10F) {
                helper.fail("A 2.5x multiplier did not turn 4 soot into 10"); return;
            }
            PollutionHandler.decrementPollution(level, x, 64, z, PollutionType.SOOT, 2F);
            if (PollutionHandler.getPollution(level, x, 64, z, PollutionType.SOOT) != 5F) {
                helper.fail("The multiplier did not scale the decrement either"); return;
            }
            HbmConfig.POLLUTION_MULT.set(0.5D);
            PollutionHandler.incrementPollution(level, x, 64, z, PollutionType.SOOT, 4F);
            if (PollutionHandler.getPollution(level, x, 64, z, PollutionType.SOOT) != 7F) {
                helper.fail("A 0.5x multiplier did not add exactly 2"); return;
            }
        } finally {
            HbmConfig.POLLUTION_MULT.set(previous);
            PollutionHandler.clear(level);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "config1")
    public static void pollutionEnableToggleStopsWrites(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        int x = 410_000;
        int z = 410_000;
        boolean previous = HbmConfig.ENABLE_POLLUTION.get();
        try {
            PollutionHandler.clear(level);
            HbmConfig.ENABLE_POLLUTION.set(false);
            PollutionHandler.incrementPollution(level, x, 64, z, PollutionType.SOOT, 50F);
            PollutionHandler.setPollution(level, x, 64, z, PollutionType.SOOT, 50F);
            if (PollutionHandler.getPollutionData(level, x, 64, z) != null) {
                helper.fail("Writes landed while pollution was disabled"); return;
            }
            HbmConfig.ENABLE_POLLUTION.set(true);
            if (PollutionHandler.getPollution(level, x, 64, z, PollutionType.SOOT) != 0F) {
                helper.fail("Pollution written while disabled leaked through"); return;
            }
        } finally {
            HbmConfig.ENABLE_POLLUTION.set(previous);
            PollutionHandler.clear(level);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "config1")
    public static void hiveGatingFollowsConfig(GameTestHelper helper) {
        boolean previousHives = HbmConfig.ENABLE_HIVES.get();
        int previousSpawn = HbmConfig.HIVE_SPAWN.get();
        try {
            if (!GlyphidHiveFeature.shouldGenerate(new FixedRandom(0))
                    || GlyphidHiveFeature.shouldGenerate(new FixedRandom(7))) {
                helper.fail("The default 1-in-256 roll does not accept only 0"); return;
            }
            HbmConfig.ENABLE_HIVES.set(false);
            if (GlyphidHiveFeature.shouldGenerate(new FixedRandom(0))) {
                helper.fail("Hives generated while enableHives was off"); return;
            }
            HbmConfig.ENABLE_HIVES.set(true);
            HbmConfig.HIVE_SPAWN.set(1);
            if (!GlyphidHiveFeature.shouldGenerate(new FixedRandom(0))) {
                helper.fail("hiveSpawn 1 did not accept every chunk"); return;
            }
            HbmConfig.HIVE_SPAWN.set(0);
            if (HbmConfig.hiveSpawn() != 256) {
                helper.fail("hiveSpawn 0 was not guarded back to the 256 default"); return;
            }
        } finally {
            HbmConfig.ENABLE_HIVES.set(previousHives);
            HbmConfig.HIVE_SPAWN.set(previousSpawn);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "config1")
    public static void myceliumSpreadFollowsConfig(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Block mush = PlantsRegistration.block("mush");
        BlockPos soil = helper.absolutePos(new BlockPos(1, 1, 1));
        BlockPos pos = soil.above();
        boolean previous = HbmConfig.ENABLE_MYCELIUM_SPREAD.get();
        try {
            if (PlantsRegistration.myceliumEnabled()) {
                helper.fail("The plants-slice mycelium config does not default off"); return;
            }
            level.setBlockAndUpdate(pos, mush.defaultBlockState());
            level.setBlockAndUpdate(soil, DecoRegistration.WASTE_EARTH.get().defaultBlockState());
            level.getBlockState(pos).randomTick(level, pos, new ScriptedRandom());
            if (!level.getBlockState(soil).is(DecoRegistration.WASTE_EARTH.get())) {
                helper.fail("Mycelium spread while the config was off"); return;
            }
            HbmConfig.ENABLE_MYCELIUM_SPREAD.set(true);
            level.setBlockAndUpdate(soil, DecoRegistration.WASTE_EARTH.get().defaultBlockState());
            level.getBlockState(pos).randomTick(level, pos, new ScriptedRandom());
            if (!level.getBlockState(soil).is(DecoRegistration.WASTE_MYCELIUM.get())) {
                helper.fail("Mycelium did not spread onto waste earth with the config on"); return;
            }
        } finally {
            HbmConfig.ENABLE_MYCELIUM_SPREAD.set(previous);
            level.setBlockAndUpdate(soil, DecoRegistration.WASTE_EARTH.get().defaultBlockState());
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "config1")
    public static void rtgDecayAndScaleFollowConfig(GameTestHelper helper) {
        RtgPelletItem lead = (RtgPelletItem) SlopperRadiolysisRegistration.pellet(RtgPellets.Pellet.LEAD);
        RtgPelletItem gold = (RtgPelletItem) SlopperRadiolysisRegistration.pellet(RtgPellets.Pellet.GOLD);
        boolean previousDecay = HbmConfig.DO_RTGS_DECAY.get();
        boolean previousScale = HbmConfig.SCALE_RTG_POWER.get();
        boolean previous528 = HbmConfig.ENABLE_528.get();
        try {
            ItemStack stack = new ItemStack(lead);
            if (lead.heat() != 600 || gold.heat() != 200 || lead.power(stack) != 600 || RtgEntity.heatMax() != 600) {
                helper.fail("Default RTG heats are not the decay-mode 600/200"); return;
            }
            long max = lead.maxLifespan();
            stack.getOrCreateTag().putLong(RtgPelletItem.TAG_DEPLETION, 5L);
            lead.update(stack);
            if (lead.lifespan(stack) != 4L) {
                helper.fail("A pellet did not lose exactly one tick of life"); return;
            }
            HbmConfig.DO_RTGS_DECAY.set(false);
            if (lead.heat() != 200 || gold.heat() != 100 || lead.power(stack) != 200 || RtgEntity.heatMax() != 200) {
                helper.fail("No-decay heats are not the original 200/100 with a 200 heatMax"); return;
            }
            ItemStack dead = new ItemStack(lead);
            dead.getOrCreateTag().putLong(RtgPelletItem.TAG_DEPLETION, 0L);
            if (!lead.update(dead).is(lead) || lead.lifespan(dead) != 0L) {
                helper.fail("A pellet decayed while RTG decay was off"); return;
            }
            HbmConfig.DO_RTGS_DECAY.set(true);
            HbmConfig.SCALE_RTG_POWER.set(true);
            ItemStack half = new ItemStack(lead);
            half.getOrCreateTag().putLong(RtgPelletItem.TAG_DEPLETION, max / 2);
            if (lead.power(half) != 300) {
                helper.fail("Scaled power at half life is not ceil(600 * 0.5) = 300: " + lead.power(half)); return;
            }
            HbmConfig.SCALE_RTG_POWER.set(false);
            HbmConfig.DO_RTGS_DECAY.set(false);
            HbmConfig.ENABLE_528.set(true);
            if (!HbmConfig.rtgDecay() || !HbmConfig.scaleRTGPower() || lead.heat() != 600) {
                helper.fail("528 mode did not force RTG decay and scaling on"); return;
            }
            if (HbmConfig.longDecayChance() != 15 * 72_000 || HbmConfig.shortDecayChance() != 3 * 72_000) {
                helper.fail("528 decay chances are not the original 15h/3h"); return;
            }
        } finally {
            HbmConfig.DO_RTGS_DECAY.set(previousDecay);
            HbmConfig.SCALE_RTG_POWER.set(previousScale);
            HbmConfig.ENABLE_528.set(previous528);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "config1")
    public static void expensiveModeChangesAssemblyFluidAndExposureRecipe(GameTestHelper helper) {
        boolean previous = HbmConfig.ENABLE_EXPENSIVE_MODE.get();
        try {
            AssemblyRecipe heatex = helper.getLevel().getRecipeManager()
                    .byKey(new ResourceLocation(HbmPort.MOD_ID, "assembly/pwr_heatex"))
                    .filter(candidate -> candidate instanceof AssemblyRecipe)
                    .map(candidate -> (AssemblyRecipe) candidate).orElse(null);
            if (heatex == null) {
                helper.fail("ass.pwrheatex is missing"); return;
            }
            if (heatex.effectiveInputFluid() != null || heatex.effectiveInputFluidAmount() != 0) {
                helper.fail("The expensive fluid leaked in while expensive mode was off"); return;
            }
            Item sparkticle = BuiltInRegistries.ITEM.get(SPARKTICLE);
            Item schrabidate = BuiltInRegistries.ITEM.get(SCHRABIDATE);
            Item degenerate = BuiltInRegistries.ITEM.get(DEGENERATE);
            if (sparkticle == Items.AIR || schrabidate == Items.AIR || degenerate == Items.AIR) {
                helper.fail("An exposure-chamber item is missing from the registry"); return;
            }
            if (ExposureChamberRecipes.getRecipe(new ItemStack(sparkticle), new ItemStack(schrabidate)) == null) {
                helper.fail("The non-expensive sparkticle recipe does not match by default"); return;
            }
            HbmConfig.ENABLE_EXPENSIVE_MODE.set(true);
            if (heatex.effectiveInputFluid() != HbmFluids.PERFLUOROMETHYL || heatex.effectiveInputFluidAmount() != 4_000) {
                helper.fail("The expensive perfluoromethyl alternate did not take over"); return;
            }
            if (ExposureChamberRecipes.getRecipe(new ItemStack(sparkticle), new ItemStack(schrabidate)) != null) {
                helper.fail("The schrabidate recipe still matched in expensive mode"); return;
            }
            if (ExposureChamberRecipes.getRecipe(new ItemStack(sparkticle), new ItemStack(degenerate))
                    != ExposureChamberRecipes.EXPENSIVE_RECIPE) {
                helper.fail("The degenerate-matter recipe did not match in expensive mode"); return;
            }
        } finally {
            HbmConfig.ENABLE_EXPENSIVE_MODE.set(previous);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "config1")
    public static void enable528GatesPrecAssAndPile(GameTestHelper helper) {
        boolean previous528 = HbmConfig.ENABLE_528.get();
        boolean previousColtan = HbmConfig.X528_ENABLE_COLTAN_SPAWNING.get();
        boolean previousStandIn = PrecAssRecipes.ENABLE_528;
        try {
            PrecAssRecipes.ENABLE_528 = false;
            HbmConfig.ENABLE_528.set(false);
            if (PrecAssRecipes.available("528.chip").stream().anyMatch(recipe -> recipe.enable528())) {
                helper.fail("528 prec-assembler recipes are visible by default"); return;
            }
            if (LegacyEntity.life() != 50_000 || LegacyEntity.lithiumLife() != 30_000) {
                helper.fail("Default pile lifetimes are not 50000/30000"); return;
            }
            HbmConfig.ENABLE_528.set(true);
            if (PrecAssRecipes.available("528.chip").stream().noneMatch(recipe -> recipe.name().equals("precass.chip"))) {
                helper.fail("precass.chip is not available in 528 mode"); return;
            }
            if (LegacyEntity.life() != 75_000 || LegacyEntity.lithiumLife() != 50_000) {
                helper.fail("528 pile lifetimes are not 75000/50000"); return;
            }
            if (!HbmConfig.true528() || !HbmConfig.enable528ReasimBoilers()) {
                helper.fail("true528() is false at the default 528 sub-flags"); return;
            }
            HbmConfig.X528_ENABLE_COLTAN_SPAWNING.set(true);
            if (HbmConfig.true528()) {
                helper.fail("true528() stayed true with coltan spawning on"); return;
            }
        } finally {
            HbmConfig.ENABLE_528.set(previous528);
            HbmConfig.X528_ENABLE_COLTAN_SPAWNING.set(previousColtan);
            PrecAssRecipes.ENABLE_528 = previousStandIn;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "config1")
    public static void rampantModeForcesGlyphidSubFlags(GameTestHelper helper) {
        boolean previous = HbmConfig.RAMPANT_MODE.get();
        try {
            if (HbmConfig.rampantNaturalScoutSpawn() || HbmConfig.rampantDig()
                    || HbmConfig.scoutThreshold() != 1D || HbmConfig.scoutSwarmSpawnChance() != 3
                    || HbmConfig.pollutionMult() != 1D) {
                helper.fail("Rampant sub-flag forcing leaked in by default"); return;
            }
            ChimneyBrickEntity brick = new ChimneyBrickEntity(BlockPos.ZERO,
                    UtilMachinesRegistration.CHIMNEY_BRICK.get().defaultBlockState());
            ChimneyIndustrialEntity industrial = new ChimneyIndustrialEntity(BlockPos.ZERO,
                    UtilMachinesRegistration.CHIMNEY_INDUSTRIAL.get().defaultBlockState());
            if (brick.getPollutionMod() != 0.25D || industrial.getPollutionMod() != 0.1D) {
                helper.fail("Default chimney pollution mods are not 0.25/0.1"); return;
            }
            HbmConfig.RAMPANT_MODE.set(true);
            if (!HbmConfig.rampantNaturalScoutSpawn() || !HbmConfig.rampantExtendedTargeting()
                    || !HbmConfig.rampantDig() || !HbmConfig.trueRam()) {
                helper.fail("Rampant mode did not force its sub-flags on"); return;
            }
            if (HbmConfig.scoutThreshold() != 0.1D || HbmConfig.scoutSwarmSpawnChance() != 1
                    || HbmConfig.pollutionMult() != 3D || HbmConfig.bombardierChance()[2] != 0) {
                helper.fail("Rampant load-time adjustments (threshold, swarm, multiplier, bombardier) are wrong"); return;
            }
            if (brick.getPollutionMod() != 0.4D || industrial.getPollutionMod() != 0.2D) {
                helper.fail("Rampant chimney mods are not the 0.4 override (industrial halved)"); return;
            }
        } finally {
            HbmConfig.RAMPANT_MODE.set(previous);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "config1")
    public static void machineDynConfigOverridesCrucible(GameTestHelper helper) throws Exception {
        int recipeCap = CrucibleEntity.recipeZCapacity;
        int wasteCap = CrucibleEntity.wasteZCapacity;
        int processTime = CrucibleEntity.processTime;
        double diffusion = CrucibleEntity.diffusion;
        int maxHeat = CrucibleEntity.maxHeat;
        Path dir = Files.createTempDirectory("hbm-config1-machine");
        Path file = dir.resolve("hbmMachines.json");
        try {
            Files.writeString(file, "{\"crucible\":{\"I:recipeCapacity\":123,\"I:wasteCapacity\":124,"
                    + "\"I:processHeat\":777,\"D:diffusion\":0.5,\"I:heatCap\":55555}}");
            MachineDynConfig.initialize(file);
            if (CrucibleEntity.recipeZCapacity != 123 || CrucibleEntity.wasteZCapacity != 124
                    || CrucibleEntity.processTime != 777 || CrucibleEntity.diffusion != 0.5D
                    || CrucibleEntity.maxHeat != 55555) {
                helper.fail("hbmMachines.json values did not reach the crucible statics"); return;
            }
            JsonObject written = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            JsonObject crucible = written.getAsJsonObject("crucible");
            if (!written.has("info") || crucible == null
                    || crucible.get("I:processHeat").getAsInt() != 777
                    || crucible.get("D:diffusion").getAsDouble() != 0.5D
                    || crucible.get("I:heatCap").getAsInt() != 55555) {
                helper.fail("The rewritten hbmMachines.json lost the crucible values or the info block"); return;
            }
            Files.writeString(file, "{\"crucible\":{\"D:diffusion\":0.75}}");
            MachineDynConfig.initialize(file);
            if (CrucibleEntity.diffusion != 0.75D || CrucibleEntity.processTime != 777) {
                helper.fail("A missing key did not keep its current value"); return;
            }
        } finally {
            CrucibleEntity.recipeZCapacity = recipeCap;
            CrucibleEntity.wasteZCapacity = wasteCap;
            CrucibleEntity.processTime = processTime;
            CrucibleEntity.diffusion = diffusion;
            CrucibleEntity.maxHeat = maxHeat;
            Files.deleteIfExists(file);
            Files.deleteIfExists(dir);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "config1")
    public static void toolSyncAndLbsmAnvilFollowConfig(GameTestHelper helper) {
        boolean previousVein = HbmConfig.ABILITY_VEIN.get();
        int previousDepth = HbmConfig.RECURSION_DEPTH.get();
        boolean previousStone = HbmConfig.RECURSION_STONE.get();
        boolean previousLbsm = HbmConfig.ENABLE_LBSM.get();
        boolean savedVeinField = ToolAbilityConfig.abilityVein;
        int savedDepthField = ToolAbilityConfig.recursionDepth;
        boolean savedStoneField = ToolAbilityConfig.recursiveStone;
        try {
            // Forge's file watcher can reload hbm.toml from another thread between these lines.
            for (int attempt = 0; attempt < 20; attempt++) {
                HbmConfig.ABILITY_VEIN.set(false);
                HbmConfig.RECURSION_DEPTH.set(42);
                HbmConfig.RECURSION_STONE.set(true);
                HbmConfig.syncToolAbilityConfig();
                if (!ToolAbilityConfig.abilityVein && ToolAbilityConfig.recursionDepth == 42
                        && ToolAbilityConfig.recursiveStone) break;
            }
            if (ToolAbilityConfig.abilityVein || ToolAbilityConfig.recursionDepth != 42
                    || !ToolAbilityConfig.recursiveStone) {
                helper.fail("Central tool values did not sync into ToolAbilityConfig"); return;
            }
            HbmConfig.ENABLE_LBSM.set(true);
            if (!HbmConfig.enableLBSM() || HbmConfig.schrabOreChance() != 20) {
                helper.fail("LBSM did not switch the schrab ore chance to 20"); return;
            }
            AnvilSmithingRecipe recipe = new AnvilSmithingRecipe(3, new ItemStack(Items.IRON_INGOT),
                    new AnvilIngredient(new ItemStack(Items.IRON_INGOT)), new AnvilIngredient(new ItemStack(Items.COAL)));
            if (recipe.tier != 1) {
                helper.fail("LBSM did not unlock the anvil recipe to tier 1"); return;
            }
            HbmConfig.ENABLE_LBSM.set(false);
            AnvilSmithingRecipe plain = new AnvilSmithingRecipe(3, new ItemStack(Items.IRON_INGOT),
                    new AnvilIngredient(new ItemStack(Items.IRON_INGOT)), new AnvilIngredient(new ItemStack(Items.COAL)));
            if (plain.tier != 3) {
                helper.fail("The anvil tier stayed unlocked after LBSM was turned off"); return;
            }
        } finally {
            HbmConfig.ABILITY_VEIN.set(previousVein);
            HbmConfig.RECURSION_DEPTH.set(previousDepth);
            HbmConfig.RECURSION_STONE.set(previousStone);
            HbmConfig.ENABLE_LBSM.set(previousLbsm);
            HbmConfig.syncToolAbilityConfig();
            ToolAbilityConfig.abilityVein = savedVeinField;
            ToolAbilityConfig.recursionDepth = savedDepthField;
            ToolAbilityConfig.recursiveStone = savedStoneField;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "config1")
    public static void nukeValuesDriveFalloutScaleAndRadii(GameTestHelper helper) {
        int previousRange = HbmConfig.FALLOUT_RANGE.get();
        int previousFleija = HbmConfig.FLEIJA_RADIUS.get();
        try {
            if (NukeExplosion.falloutScale(100, 0) != 250 || NukeBomb2Kind.FLEIJA.radius() != 50) {
                helper.fail("Default fallout scale or FLEIJA radius is wrong"); return;
            }
            HbmConfig.FALLOUT_RANGE.set(50);
            if (NukeExplosion.falloutScale(100, 0) != 125) {
                helper.fail("falloutRange 50 did not halve the fallout scale"); return;
            }
            HbmConfig.FLEIJA_RADIUS.set(77);
            if (NukeBomb2Kind.FLEIJA.radius() != 77) {
                helper.fail("The fleijaRadius config did not reach the bomb radius"); return;
            }
        } finally {
            HbmConfig.FALLOUT_RANGE.set(previousRange);
            HbmConfig.FLEIJA_RADIUS.set(previousFleija);
        }
        helper.succeed();
    }

    /** A {@link RandomSource} whose bounded rolls always return one fixed value below the bound. */
    private static final class FixedRandom implements RandomSource {
        private final int value;

        FixedRandom(int value) {
            this.value = value;
        }

        @Override public RandomSource fork() { return this; }
        @Override public PositionalRandomFactory forkPositional() { throw new UnsupportedOperationException(); }
        @Override public void setSeed(long seed) { }
        @Override public int nextInt() { return 0; }
        @Override public long nextLong() { return 0L; }
        @Override public boolean nextBoolean() { return false; }
        @Override public float nextFloat() { return 0F; }
        @Override public double nextDouble() { return 0D; }
        @Override public double nextGaussian() { return 0D; }

        @Override public int nextInt(int bound) {
            return this.value < bound ? this.value : 0;
        }
    }

    /** Mush rolls: the mycelium roll (bound 5) succeeds, the spread roll (bound 25) stops the tick. */
    private static final class ScriptedRandom implements RandomSource {
        @Override public RandomSource fork() { return this; }
        @Override public PositionalRandomFactory forkPositional() { throw new UnsupportedOperationException(); }
        @Override public void setSeed(long seed) { }
        @Override public int nextInt() { return 0; }
        @Override public long nextLong() { return 0L; }
        @Override public boolean nextBoolean() { return false; }
        @Override public float nextFloat() { return 0F; }
        @Override public double nextDouble() { return 0D; }
        @Override public double nextGaussian() { return 0D; }

        @Override public int nextInt(int bound) {
            return bound == 25 ? 1 : 0;
        }
    }
}
