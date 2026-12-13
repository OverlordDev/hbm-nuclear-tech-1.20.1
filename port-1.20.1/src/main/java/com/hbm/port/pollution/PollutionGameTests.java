package com.hbm.port.pollution;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.machine.firebox.FireboxEntity;
import com.hbm.port.machine.firebox.FireboxRegistration;
import com.hbm.port.machine.ironfurnace.IronFurnaceEntity;
import com.hbm.port.machine.ironfurnace.IronFurnaceRegistration;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the pollution slice: the 64-block grid and API values, the exact spread and
 * decay pass, the saved-data NBT round trip, the smoke-buffer conversion, a ported machine's
 * emission, the detector readout and registry entry, the poison effect and the plant damage.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class PollutionGameTests {
    private static final float EPS = 1.0E-5F;
    private static final int API_X = 100_032;
    private static final int API_Z = 100_032;
    private static final int SPREAD_X = 200_000;
    private static final int SPREAD_Z = 200_000;
    private static final int SAVE_X = 300_000;
    private static final int SAVE_Z = 300_000;

    @GameTest(template = "empty", batch = "pollution")
    public static void pollutionApiMatchesOriginal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PollutionHandler.clear(level);

        if (PollutionHandler.SOOT_PER_SECOND != 0.04F || PollutionHandler.HEAVY_METAL_PER_SECOND != 0.02F
                || PollutionHandler.POISON_PER_SECOND != 0.02F) {
            helper.fail("The three baserates changed"); return;
        }
        if (PollutionHandler.GRID_SHIFT != 6 || PollutionHandler.SPREAD_INTERVAL != 60) {
            helper.fail("The grid or spread cadence changed"); return;
        }
        if (PollutionType.values().length != 4 || PollutionType.values()[0] != PollutionType.SOOT
                || PollutionType.values()[2] != PollutionType.HEAVYMETAL) {
            helper.fail("The pollutant enum order changed"); return;
        }

        if (PollutionHandler.getPollution(level, API_X, 64, API_Z, PollutionType.SOOT) != 0F) {
            helper.fail("A cleared grid returned a nonzero value"); return;
        }
        PollutionHandler.pollute(level, new BlockPos(API_X, 64, API_Z), PollutionType.SOOT, 5F);
        expect(helper, "pollute", PollutionHandler.getPollution(level, API_X, 64, API_Z, PollutionType.SOOT), 5F);

        PollutionHandler.incrementPollution(level, API_X, 64, API_Z, PollutionType.SOOT, 20_000F);
        expect(helper, "upper clamp", PollutionHandler.getPollution(level, API_X, 64, API_Z, PollutionType.SOOT), 10_000F);
        PollutionHandler.decrementPollution(level, API_X, 64, API_Z, PollutionType.SOOT, 2.5F);
        expect(helper, "decrement", PollutionHandler.getPollution(level, API_X, 64, API_Z, PollutionType.SOOT), 9_997.5F);
        PollutionHandler.decrementPollution(level, API_X, 64, API_Z, PollutionType.SOOT, 20_000F);
        expect(helper, "lower clamp", PollutionHandler.getPollution(level, API_X, 64, API_Z, PollutionType.SOOT), 0F);

        PollutionHandler.setPollution(level, API_X, 64, API_Z, PollutionType.POISON, 12.25F);
        expect(helper, "set", PollutionHandler.getPollution(level, API_X, 64, API_Z, PollutionType.POISON), 12.25F);
        if (PollutionHandler.getPollutionData(level, API_X, 64, API_Z) == null) {
            helper.fail("getPollutionData returned null for an existing cell"); return;
        }

        PollutionHandler.setPollution(level, API_X, 64, API_Z, PollutionType.HEAVYMETAL, 7F);
        expect(helper, "same 64-block cell", PollutionHandler.getPollution(level, API_X + 63, 64, API_Z + 63, PollutionType.HEAVYMETAL), 7F);
        if (PollutionHandler.getPollution(level, API_X + 64, 64, API_Z + 64, PollutionType.HEAVYMETAL) != 0F) {
            helper.fail("The grid cell is smaller than the original 64 blocks"); return;
        }
        PollutionHandler.clear(level);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pollution")
    public static void spreadAndDecayMatchOriginal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PollutionHandler.clear(level);
        PollutionHandler.setPollution(level, SPREAD_X, 64, SPREAD_Z, PollutionType.SOOT, 20F);
        PollutionHandler.setPollution(level, SPREAD_X, 64, SPREAD_Z, PollutionType.POISON, 20F);
        PollutionHandler.setPollution(level, SPREAD_X, 64, SPREAD_Z, PollutionType.HEAVYMETAL, 20F);
        PollutionHandler.setPollution(level, SPREAD_X, 64, SPREAD_Z, PollutionType.FALLOUT, 3F);

        PollutionHandler.spread(level);

        expect(helper, "soot decay", PollutionHandler.getPollution(level, SPREAD_X, 64, SPREAD_Z, PollutionType.SOOT), 15.84F);
        expect(helper, "poison decay", PollutionHandler.getPollution(level, SPREAD_X, 64, SPREAD_Z, PollutionType.POISON), 18F);
        expect(helper, "heavy decay", PollutionHandler.getPollution(level, SPREAD_X, 64, SPREAD_Z, PollutionType.HEAVYMETAL), 19.99F);
        expect(helper, "fallout untouched", PollutionHandler.getPollution(level, SPREAD_X, 64, SPREAD_Z, PollutionType.FALLOUT), 3F);

        expect(helper, "east soot", PollutionHandler.getPollution(level, SPREAD_X + 64, 64, SPREAD_Z, PollutionType.SOOT), 1F);
        expect(helper, "east poison", PollutionHandler.getPollution(level, SPREAD_X + 64, 64, SPREAD_Z, PollutionType.POISON), 0.5F);
        expect(helper, "west soot", PollutionHandler.getPollution(level, SPREAD_X - 64, 64, SPREAD_Z, PollutionType.SOOT), 1F);
        expect(helper, "north soot", PollutionHandler.getPollution(level, SPREAD_X, 64, SPREAD_Z + 64, PollutionType.SOOT), 1F);
        expect(helper, "south soot", PollutionHandler.getPollution(level, SPREAD_X, 64, SPREAD_Z - 64, PollutionType.SOOT), 1F);
        if (PollutionHandler.getPollution(level, SPREAD_X + 64, 64, SPREAD_Z, PollutionType.HEAVYMETAL) != 0F
                || PollutionHandler.getPollution(level, SPREAD_X + 64, 64, SPREAD_Z, PollutionType.FALLOUT) != 0F) {
            helper.fail("Heavy metal or fallout was spread to a neighbour"); return;
        }

        PollutionHandler.clear(level);
        PollutionHandler.setPollution(level, SPREAD_X, 64, SPREAD_Z, PollutionType.SOOT, 10F);
        PollutionHandler.setPollution(level, SPREAD_X, 64, SPREAD_Z, PollutionType.POISON, 10F);
        PollutionHandler.setPollution(level, SPREAD_X, 64, SPREAD_Z, PollutionType.HEAVYMETAL, 10F);
        PollutionHandler.spread(level);

        expect(helper, "soot at threshold", PollutionHandler.getPollution(level, SPREAD_X, 64, SPREAD_Z, PollutionType.SOOT), 9.9F);
        expect(helper, "poison at threshold", PollutionHandler.getPollution(level, SPREAD_X, 64, SPREAD_Z, PollutionType.POISON), 9.95F);
        expect(helper, "heavy at threshold", PollutionHandler.getPollution(level, SPREAD_X, 64, SPREAD_Z, PollutionType.HEAVYMETAL), 9.995F);
        if (PollutionHandler.getPollutionData(level, SPREAD_X + 64, 64, SPREAD_Z) != null) {
            helper.fail("A non-polluting cell was created at the spread threshold"); return;
        }
        PollutionHandler.clear(level);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pollution")
    public static void savedDataRoundTripKeepsOriginalKeys(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PollutionHandler.clear(level);
        PollutionHandler.setPollution(level, SAVE_X, 64, SAVE_Z, PollutionType.SOOT, 1.25F);
        PollutionHandler.setPollution(level, SAVE_X, 64, SAVE_Z, PollutionType.POISON, 2.5F);
        PollutionHandler.setPollution(level, SAVE_X, 64, SAVE_Z, PollutionType.HEAVYMETAL, 3.75F);
        PollutionHandler.setPollution(level, SAVE_X, 64, SAVE_Z, PollutionType.FALLOUT, 4.5F);

        if (!"hbmpollution".equals(PollutionSavedData.DATA_NAME)) {
            helper.fail("The saved-data file stem changed"); return;
        }

        PollutionSavedData saved = PollutionHandler.getSavedData(level);
        CompoundTag tag = saved.save(new CompoundTag());
        ListTag entries = tag.getList("entries", 10);
        if (entries.size() != 1) {
            helper.fail("Expected one saved cell, got " + entries.size()); return;
        }
        CompoundTag entry = entries.getCompound(0);
        int chunkX = SAVE_X >> 6;
        int chunkZ = SAVE_Z >> 6;
        if (entry.getInt("chunkX") != chunkX || entry.getInt("chunkZ") != chunkZ
                || Math.abs(entry.getFloat("soot") - 1.25F) > EPS
                || Math.abs(entry.getFloat("poison") - 2.5F) > EPS
                || Math.abs(entry.getFloat("heavymetal") - 3.75F) > EPS
                || Math.abs(entry.getFloat("fallout") - 4.5F) > EPS) {
            helper.fail("The saved cell does not use the original chunkX/chunkZ/lower-case float keys"); return;
        }

        PollutionSavedData loaded = PollutionSavedData.load(tag);
        PollutionData cell = loaded.getCell(chunkX, chunkZ);
        if (cell == null) {
            helper.fail("The saved cell did not load back"); return;
        }
        if (Math.abs(cell.pollution[PollutionType.SOOT.ordinal()] - 1.25F) > EPS
                || Math.abs(cell.pollution[PollutionType.POISON.ordinal()] - 2.5F) > EPS
                || Math.abs(cell.pollution[PollutionType.HEAVYMETAL.ordinal()] - 3.75F) > EPS
                || Math.abs(cell.pollution[PollutionType.FALLOUT.ordinal()] - 4.5F) > EPS) {
            helper.fail("The loaded cell values changed"); return;
        }
        PollutionHandler.clear(level);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pollution")
    public static void smokeBufferUsesOriginalConversion(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        level.setBlockAndUpdate(pos, FireboxRegistration.FIREBOX.get().defaultBlockState());
        if (!(level.getBlockEntity(pos) instanceof FireboxEntity firebox)) {
            helper.fail("The firebox block entity was not created"); return;
        }
        PollutionHandler.clear(level);
        if (firebox.smoke.getMaxFill() != 50 || firebox.smoke.getTankType() != HbmFluids.SMOKE) {
            helper.fail("The firebox smoke tank does not use the original 50 mB buffer"); return;
        }

        firebox.emitPollution();
        if (firebox.smoke.getFill() != 12) {
            helper.fail("0.12 soot did not become 12 mB of smoke: " + firebox.smoke.getFill()); return;
        }

        firebox.smoke.setFill(0);
        firebox.pollute(PollutionType.SOOT, 1F);
        if (firebox.smoke.getFill() != 50) {
            helper.fail("The smoke tank did not fill to its 50 mB cap"); return;
        }
        expect(helper, "smoke overflow", PollutionHandler.getPollution(level, pos.getX(), pos.getY(), pos.getZ(),
                PollutionType.SOOT), 0.5F);

        CompoundTag tag = firebox.saveWithFullMetadata();
        if (!tag.contains("smoke0") || !tag.contains("smoke1") || !tag.contains("smoke2")) {
            helper.fail("The smoke tanks did not use the original smoke0/1/2 NBT keys"); return;
        }
        firebox.smoke.setFill(0);
        firebox.load(tag);
        if (firebox.smoke.getFill() != 50) {
            helper.fail("The smoke tank did not survive the NBT round trip"); return;
        }
        PollutionHandler.clear(level);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pollution")
    public static void portedMachineEmitsOriginalAmount(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(5, 2, 1));
        level.setBlockAndUpdate(pos, IronFurnaceRegistration.IRON_FURNACE.get().defaultBlockState());
        if (!(level.getBlockEntity(pos) instanceof IronFurnaceEntity furnace)) {
            helper.fail("The iron furnace block entity was not created"); return;
        }
        PollutionHandler.clear(level);
        furnace.emitPollution();
        expect(helper, "iron furnace soot", PollutionHandler.getPollution(level, pos.getX(), pos.getY(), pos.getZ(),
                PollutionType.SOOT), 0.04F);
        PollutionHandler.clear(level);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pollution")
    public static void detectorReadsAndRoundsLikeOriginal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PollutionHandler.clear(level);
        BlockPos pos = new BlockPos(API_X, 64, API_Z);
        PollutionHandler.setPollution(level, pos.getX(), pos.getY(), pos.getZ(), PollutionType.SOOT, 1.2345F);
        PollutionHandler.setPollution(level, pos.getX(), pos.getY(), pos.getZ(), PollutionType.POISON, 0.5F);
        PollutionHandler.setPollution(level, pos.getX(), pos.getY(), pos.getZ(), PollutionType.HEAVYMETAL, 12.3456F);

        float[] values = PollutionDetectorItem.read(level, pos);
        if (values.length != 3 || Math.abs(values[0] - 1.23F) > EPS || Math.abs(values[1] - 0.5F) > EPS
                || Math.abs(values[2] - 12.34F) > EPS) {
            helper.fail("The detector values are not the original truncated soot/poison/heavy triad"); return;
        }
        String text = PollutionDetectorItem.readout(level, pos).getString();
        if (!text.contains("Soot: 1.23") || !text.contains("Poison: 0.5") || !text.contains("Heavy Metal: 12.34")) {
            helper.fail("The detector readout is " + text); return;
        }
        PollutionHandler.clear(level);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pollution")
    public static void detectorIsRegistered(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var item = PollutionRegistration.detector();
        if (item == null) {
            helper.fail("The pollution detector item is not registered"); return;
        }
        ResourceLocation id = new ResourceLocation(HbmPort.MOD_ID, "pollution_detector");
        if (BuiltInRegistries.ITEM.get(id) != item) {
            helper.fail("The detector is not registered under " + id); return;
        }
        if (new ItemStack(item).getMaxStackSize() != 1) {
            helper.fail("The detector is not stack size 1"); return;
        }
        if (!item.getDescriptionId().equals("item.hbm.pollution_detector")) {
            helper.fail("The detector description id is " + item.getDescriptionId()); return;
        }
        PollutionHandler.clear(level);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pollution")
    public static void poisonEffectMatchesOriginalThresholds(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var player = helper.makeMockPlayer();
        BlockPos spawn = helper.absolutePos(new BlockPos(3, 3, 3));
        player.setPos(spawn.getX() + 0.5D, spawn.getY(), spawn.getZ() + 0.5D);
        LivingEntity entity = player;
        PollutionHandler.clear(level);

        PollutionHandler.setPollution(level, entity.getBlockX(), entity.getBlockY(), entity.getBlockZ(), PollutionType.POISON, 11F);
        PollutionHandler.applyEntityEffects(entity);
        var poison = entity.getEffect(MobEffects.POISON);
        if (poison == null || poison.getAmplifier() != 0 || poison.getDuration() != 100) {
            helper.fail("Poison 11 did not apply poison I for 100 ticks"); return;
        }
        entity.removeEffect(MobEffects.POISON);

        PollutionHandler.setPollution(level, entity.getBlockX(), entity.getBlockY(), entity.getBlockZ(), PollutionType.POISON, 30F);
        PollutionHandler.applyEntityEffects(entity);
        poison = entity.getEffect(MobEffects.POISON);
        if (poison == null || poison.getAmplifier() != 1) {
            helper.fail("Poison 30 did not apply poison II"); return;
        }
        entity.removeEffect(MobEffects.POISON);

        PollutionHandler.setPollution(level, entity.getBlockX(), entity.getBlockY(), entity.getBlockZ(), PollutionType.POISON, 60F);
        PollutionHandler.applyEntityEffects(entity);
        var wither = entity.getEffect(MobEffects.WITHER);
        if (wither == null || wither.getAmplifier() != 2) {
            helper.fail("Poison 60 did not apply wither III"); return;
        }
        PollutionHandler.clear(level);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pollution")
    public static void worldDamageConvertsTheOriginalBlocks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos grass = helper.absolutePos(new BlockPos(7, 2, 1));
        BlockPos dirt = helper.absolutePos(new BlockPos(7, 2, 2));
        BlockPos plant = helper.absolutePos(new BlockPos(7, 2, 3));
        BlockPos leaves = helper.absolutePos(new BlockPos(7, 2, 4));
        BlockPos stone = helper.absolutePos(new BlockPos(7, 2, 5));

        level.setBlockAndUpdate(grass, Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(dirt, Blocks.DIRT.defaultBlockState());
        level.setBlockAndUpdate(plant, Blocks.GRASS.defaultBlockState());
        level.setBlockAndUpdate(leaves, Blocks.OAK_LEAVES.defaultBlockState());
        level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());

        PollutionHandler.damageBlock(level, grass);
        PollutionHandler.damageBlock(level, dirt);
        PollutionHandler.damageBlock(level, plant);
        PollutionHandler.damageBlock(level, leaves);
        PollutionHandler.damageBlock(level, stone);

        if (!level.getBlockState(grass).is(Blocks.COARSE_DIRT) || !level.getBlockState(dirt).is(Blocks.COARSE_DIRT)) {
            helper.fail("Grass or dirt did not become coarse dirt"); return;
        }
        if (!level.getBlockState(plant).isAir() || !level.getBlockState(leaves).isAir()) {
            helper.fail("Grass or leaves were not removed"); return;
        }
        if (!level.getBlockState(stone).is(Blocks.STONE)) {
            helper.fail("Stone was modified by the plant-damage rule"); return;
        }
        PollutionHandler.clear(level);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pollution")
    public static void pollutionSourceCountTableMatchesOriginal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<PollutionSources.Source> sources = PollutionSources.SOURCES;
        if (sources.size() != 7) {
            helper.fail("The pollution source table has " + sources.size() + " rows instead of 7"); return;
        }
        checkSource(helper, sources, "heater_firebox", PollutionSources.FIREBOX_SOOT, 20, 0.12F);
        checkSource(helper, sources, "machine_wood_burner", PollutionSources.WOOD_BURNER_SOOT, 20, 0.04F);
        checkSource(helper, sources, "machine_furnace_iron", PollutionSources.IRON_FURNACE_SOOT, 20, 0.04F);
        checkSource(helper, sources, "machine_furnace_steel", PollutionSources.STEEL_FURNACE_SOOT, 20, 0.08F);
        checkSource(helper, sources, "machine_electric_furnace", PollutionSources.ELECTRIC_FURNACE_SOOT, 20, 0.04F);
        checkSource(helper, sources, "machine_refinery", PollutionSources.REFINERY_SOOT, 20, 0.2F);
        checkSource(helper, sources, "machine_crucible", PollutionSources.CRUCIBLE_SOOT, 1, 0.002F);
        if (PollutionSources.DIESEL_BURN_AMOUNT != 5F || PollutionSources.DIESEL_INTERVAL != 5
                || PollutionSources.FLARE_RELEASE_MULTIPLIER != 5) {
            helper.fail("The diesel or flare multiplier changed"); return;
        }
        PollutionHandler.clear(level);
        helper.succeed();
    }

    private static void checkSource(GameTestHelper helper, List<PollutionSources.Source> sources, String id,
            float expected, int interval, float amount) {
        for (PollutionSources.Source source : sources) {
            if (!source.id().equals(id)) continue;
            if (Math.abs(source.amount() - amount) > EPS || source.intervalTicks() != interval
                    || source.type() != PollutionType.SOOT) {
                helper.fail("The source row " + id + " changed"); return;
            }
            return;
        }
        helper.fail("Missing pollution source " + id);
    }

    private static void expect(GameTestHelper helper, String what, float actual, float expected) {
        if (Math.abs(actual - expected) > 1.0E-4F) {
            helper.fail(what + " is " + actual + ", expected " + expected);
            throw new IllegalStateException("pollution expectation failed");
        }
    }
}
