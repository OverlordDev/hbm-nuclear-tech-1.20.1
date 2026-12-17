package com.hbm.port.material.oreworld;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.block.bombs2.BlockFissureBomb;
import com.hbm.port.block.bombs2.Bombs2Registration;
import com.hbm.port.block.depth.DepthDepositConfig;
import com.hbm.port.block.depth.DepthDepositFeature;
import com.hbm.port.block.depth.DepthRegistration;
import com.hbm.port.block.fluids3.Fluids3Registration;
import com.hbm.port.block.gases.GasesRegistration;
import com.hbm.port.machine.bedrock.BedrockRegistration;
import com.hbm.port.machine.centrifuge.CentrifugeRecipes;
import com.hbm.port.machine.centrifuge.CentrifugeRegistration;
import com.hbm.port.machine.fel.FelWavelength;
import com.hbm.port.machine.oreproc.CrystallizerRecipe;
import com.hbm.port.machine.oreproc.OreProcRegistration;
import com.hbm.port.machine.shredder.ShredderRecipes;
import com.hbm.port.machine.shredder.ShredderRegistration;
import com.hbm.port.machine.silex.SilexRecipes;
import com.hbm.port.machine.oil.OilRegistration;
import com.hbm.port.machine.oil.PumpjackEntity;
import com.hbm.port.machine.utilmachines.FrackingTowerEntity;
import com.hbm.port.machine.utilmachines.UtilMachinesRegistration;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.OreFeature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Dedicated contract tests for the ore-world slice: the ten new ore/deposit blocks, their exact
 * values, drops, assets and language fragments; the world generation features, biome modifiers
 * and deterministic placement of the rare-earth, alexandrite, nether and end ores, the smoldering
 * feature, the bedrock-oil feature and the depth zirconium deposit; the live fracking-tower and
 * pumpjack bedrock-oil interactions; the fissure bomb conversion, volcano tick/lava sender and
 * Hephaestus heat scan; the SILEX ore_tikite row and final counts; the centrifuge, crystallizer
 * and shredder ore rows with their updated totals; and the remaining skipped/dead rows.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class OreWorldGameTests {
    private static final String BATCH = "oreworld1";
    private static final float EPS = 1.0E-4F;
    private static final List<String> LOCALES = List.of("de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl",
            "pt_br", "ru_ru", "uk_ua", "zh_cn");
    private static final String[] IDS = {"ore_rare", "ore_gneiss_rare", "ore_nether_coal", "ore_nether_smoldering",
            "ore_nether_fire", "ore_alexandrite", "ore_depth_zirconium", "ore_bedrock_oil", "ore_volcano",
            "ore_tikite"};
    private static final float[] HARDNESS = {5.0F, 1.5F, 0.4F, 0.4F, 0.4F, -1.0F, -1.0F, -1.0F, -1.0F, 5.0F};
    private static final float[] RESISTANCE = {10.0F, 10.0F, 10.0F, 10.0F, 10.0F, 10.0F, 10.0F,
            1_000_000.0F, 1_000_000.0F, 10.0F};
    private static final int[] LIGHT = {0, 0, 10, 15, 0, 0, 0, 0, 15, 0};
    private static final boolean[] TOOL = {true, true, true, true, true, false, false, false, false, true};

    private static final Path ROOT = Files.isDirectory(Path.of("merge")) ? Path.of("") : Path.of("..");

    @GameTest(template = "empty", batch = BATCH)
    public static void oreBlocksRegistrationAssetsAndLang(GameTestHelper helper) {
        if (OreWorldRegistration.ids().size() != IDS.length) {
            helper.fail("Ore-world manifest size is " + OreWorldRegistration.ids().size()); return;
        }
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        TagKey<Block> local = TagKey.create(Registries.BLOCK, id("oreworld_pickaxe"));
        for (int i = 0; i < IDS.length; i++) {
            String name = IDS[i];
            Block block = OreWorldRegistration.block(name);
            Item item = OreWorldRegistration.item(name);
            if (block == null || item == null || !BuiltInRegistries.BLOCK.getKey(block).equals(id(name))
                    || !BuiltInRegistries.ITEM.getKey(item).equals(id(name))) {
                helper.fail(name + " registration id mismatch"); return;
            }
            if (!(item instanceof BlockItem blockItem) || blockItem.getBlock() != block) {
                helper.fail(name + " has no matching BlockItem"); return;
            }
            BlockState state = block.defaultBlockState();
            if (Math.abs(state.getDestroySpeed(level, pos) - HARDNESS[i]) > EPS
                    || Math.abs(block.getExplosionResistance() - RESISTANCE[i]) > EPS
                    || state.getLightEmission() != LIGHT[i]
                    || block.getSoundType(state) != SoundType.STONE
                    || state.requiresCorrectToolForDrops() != TOOL[i]) {
                helper.fail(name + " property mismatch: speed=" + state.getDestroySpeed(level, pos)
                        + " res=" + block.getExplosionResistance() + " light=" + state.getLightEmission()
                        + " sound=" + block.getSoundType(state) + " tool=" + state.requiresCorrectToolForDrops());
                return;
            }
            boolean pick = name.equals("ore_rare") || name.equals("ore_gneiss_rare")
                    || name.equals("ore_nether_coal") || name.equals("ore_nether_smoldering")
                    || name.equals("ore_nether_fire") || name.equals("ore_tikite");
            if (pick != (state.is(local) && state.is(BlockTags.MINEABLE_WITH_PICKAXE))) {
                helper.fail(name + " pickaxe tag membership is wrong"); return;
            }
            if (!pick && (state.is(local) || state.is(BlockTags.MINEABLE_WITH_PICKAXE))) {
                helper.fail(name + " unbreakable block claimed a pickaxe tag"); return;
            }
            if (readResource(helper, "/assets/hbm/blockstates/" + name + ".json") == null
                    || readResource(helper, "/assets/hbm/models/block/" + name + ".json") == null
                    || readResource(helper, "/assets/hbm/models/item/" + name + ".json") == null
                    || readResource(helper, "/data/hbm/loot_tables/blocks/" + name + ".json") == null) return;
            if (!name.equals("ore_volcano")) {
                String texture = name.equals("ore_tikite") ? "ore_tikite_alt" : name;
                byte[] ported = readBytes("/assets/hbm/textures/block/" + texture + ".png");
                if (ported == null || !Arrays.equals(ported,
                        readOriginalBytes("src/main/resources/assets/hbm/textures/blocks/" + texture + ".png"))) {
                    helper.fail(name + " texture is not byte-identical to original " + texture + ".png"); return;
                }
            }
            if (name.equals("ore_nether_coal")) {
                byte[] meta = readBytes("/assets/hbm/textures/block/ore_nether_coal.png.mcmeta");
                if (meta == null || !Arrays.equals(meta,
                        readOriginalBytes("src/main/resources/assets/hbm/textures/blocks/ore_nether_coal.png.mcmeta"))) {
                    helper.fail("ore_nether_coal animation metadata mismatch"); return;
                }
            }
        }
        // Special textures / models.
        byte[] overlay = readBytes("/assets/hbm/textures/block/molten_overlay.png");
        byte[] overlayMeta = readBytes("/assets/hbm/textures/block/molten_overlay.png.mcmeta");
        if (overlay == null || overlayMeta == null
                || !Arrays.equals(overlay,
                        readOriginalBytes("src/main/resources/assets/hbm/textures/blocks/molten_overlay.png"))
                || !Arrays.equals(overlayMeta,
                        readOriginalBytes("src/main/resources/assets/hbm/textures/blocks/molten_overlay.png.mcmeta"))) {
            helper.fail("molten_overlay texture/metadata mismatch"); return;
        }
        String volcanoModel = readText("/assets/hbm/models/block/ore_volcano.json");
        if (volcanoModel == null || !volcanoModel.contains("minecraft:block/bedrock")
                || !volcanoModel.contains("hbm:block/molten_overlay")) {
            helper.fail("ore_volcano model does not combine bedrock and molten_overlay"); return;
        }
        String tikiteModel = readText("/assets/hbm/models/block/ore_tikite.json");
        if (tikiteModel == null || !tikiteModel.contains("hbm:block/ore_tikite_alt")) {
            helper.fail("ore_tikite model does not use the original ore_tikite_alt texture"); return;
        }
        // ore_depth_* tooltips and ore_bedrock_oil no-mob-spawn.
        for (String name : new String[]{"ore_alexandrite", "ore_depth_zirconium"}) {
            List<Component> lines = new ArrayList<>();
            OreWorldRegistration.block(name).appendHoverText(new ItemStack(OreWorldRegistration.item(name)), level,
                    lines, TooltipFlag.Default.NORMAL);
            if (lines.size() != 1 || !(lines.get(0).getContents() instanceof TranslatableContents tc)
                    || !tc.getKey().equals("trait.tile.depth")
                    || lines.get(0).getStyle().getColor() == null
                    || lines.get(0).getStyle().getColor().getValue() != ChatFormatting.YELLOW.getColor()) {
                helper.fail(name + " lost its yellow trait.tile.depth tooltip"); return;
            }
        }
        Block oil = OreWorldRegistration.block("ore_bedrock_oil");
        BlockState oilState = oil.defaultBlockState();
        if (oilState.isValidSpawn(level, pos, EntityType.ZOMBIE)
                || oil.isValidSpawn(oilState, level, pos, SpawnPlacements.Type.ON_GROUND, EntityType.ZOMBIE)) {
            helper.fail("ore_bedrock_oil allows mob spawning"); return;
        }
        // Language fragments: 10 locales, 10 keys, original English names exact.
        String[] enNames = {"Rare Earth Ore", "Schist Rare Earth Ore", "Burning Nether Coal Ore",
                "Smoldering Netherrack", "Nether Phosphorus Ore", "Alexandrite Ore", "Depth Zirconium Ore",
                "Bedrock Oil Deposit", "Geothermal Vent", "Trixite"};
        for (String code : LOCALES) {
            Path file = ROOT.resolve("merge/oreworld1/lang_" + code + ".json");
            if (!Files.isRegularFile(file)) { helper.fail("Missing lang fragment " + code); return; }
            JsonObject json;
            try {
                json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            } catch (Exception exception) {
                helper.fail("Invalid lang fragment " + code + ": " + exception.getMessage()); return;
            }
            if (json.size() != IDS.length) { helper.fail(code + " lang key count " + json.size()); return; }
            for (int i = 0; i < IDS.length; i++) {
                String key = "block.hbm." + IDS[i];
                if (!json.has(key) || json.get(key).getAsString().isBlank()) {
                    helper.fail(code + " missing " + key); return;
                }
                if (code.equals("en_us") && !json.get(key).getAsString().equals(enNames[i])) {
                    helper.fail("en_us " + key + " is not the original name"); return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void oreDropsFortuneSilkAndNeighbourSwap(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(4, 20, 4));
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        ItemStack silk = new ItemStack(Items.IRON_PICKAXE);
        silk.enchant(Enchantments.SILK_TOUCH, 1);
        ItemStack fortune3 = new ItemStack(Items.IRON_PICKAXE);
        fortune3.enchant(Enchantments.BLOCK_FORTUNE, 3);

        if (!checkAlternativesDrop(helper, level, pos, "ore_rare", "hbm:chunk_rare", 1, 1, 4, pick, silk, fortune3)) return;
        if (!checkAlternativesDrop(helper, level, pos, "ore_gneiss_rare", "hbm:chunk_rare", 1, 1, 4, pick, silk, fortune3)) return;
        if (!checkAlternativesDrop(helper, level, pos, "ore_depth_zirconium", "hbm:nugget_zirconium", 2, 3, 12, pick, silk, fortune3)) return;
        // alexandrite: 1 normal, fortune capped at 2.
        Block alex = OreWorldRegistration.block("ore_alexandrite");
        if (!singleDrop(helper, alex, pick, "hbm:gem_alexandrite", 1) || !silkDrop(helper, alex, silk)) return;
        boolean reachedTwo = false;
        for (int i = 0; i < 200; i++) {
            ItemStack stack = singleDropStack(helper, alex, fortune3, "hbm:gem_alexandrite");
            if (stack == null) return;
            if (stack.getCount() < 1 || stack.getCount() > 2) {
                helper.fail("ore_alexandrite fortune 3 count " + stack.getCount() + " outside 1..2"); return;
            }
            if (stack.getCount() == 2) reachedTwo = true;
        }
        if (!reachedTwo) { helper.fail("ore_alexandrite fortune never reached the cap of 2"); return; }

        // nether coal: coal_infernal, fortune-scaling, gas on break.
        if (!checkAlternativesDrop(helper, level, pos, "ore_nether_coal", "hbm:coal_infernal", 1, 1, 4, pick, silk, fortune3)) return;
        BlockPos gasPos = helper.absolutePos(new BlockPos(6, 20, 6));
        level.setBlockAndUpdate(gasPos, Blocks.AIR.defaultBlockState());
        OreWorldRegistration.block("ore_nether_coal").spawnAfterBreak(
                OreWorldRegistration.block("ore_nether_coal").defaultBlockState(), level, gasPos, ItemStack.EMPTY, true);
        if (!level.getBlockState(gasPos).is(GasesRegistration.GAS_MONOXIDE.get())) {
            helper.fail("ore_nether_coal break did not emit gas_monoxide"); return;
        }
        level.setBlockAndUpdate(gasPos, Blocks.AIR.defaultBlockState());

        // smoldering: powder_fire x1, ignores fortune, silk returns the block.
        Block smoldering = OreWorldRegistration.block("ore_nether_smoldering");
        if (!singleDrop(helper, smoldering, pick, "hbm:powder_fire", 1) || !silkDrop(helper, smoldering, silk)) return;
        for (int i = 0; i < 20; i++) {
            ItemStack stack = singleDropStack(helper, smoldering, fortune3, "hbm:powder_fire");
            if (stack == null) return;
            if (stack.getCount() != 1) { helper.fail("ore_nether_smoldering applied fortune: " + stack.getCount()); return; }
        }

        // nether fire: 10% ingot_phosphorus / 90% powder_fire, fortune multiplies.
        Block fire = OreWorldRegistration.block("ore_nether_fire");
        if (!silkDrop(helper, fire, silk)) return;
        Set<String> seen = new HashSet<>();
        boolean maxSeen = false;
        boolean minSeen = false;
        for (int i = 0; i < 240; i++) {
            List<ItemStack> normal = Block.getDrops(fire.defaultBlockState(), level, pos, null, null, pick);
            if (normal.size() != 1 || normal.get(0).getCount() != 1) {
                helper.fail("ore_nether_fire normal drop wrong: " + normal); return;
            }
            String key = BuiltInRegistries.ITEM.getKey(normal.get(0).getItem()).toString();
            if (!key.equals("hbm:ingot_phosphorus") && !key.equals("hbm:powder_fire")) {
                helper.fail("ore_nether_fire dropped " + key); return;
            }
            seen.add(key);
            List<ItemStack> lucky = Block.getDrops(fire.defaultBlockState(), level, pos, null, null, fortune3);
            if (lucky.size() != 1 || lucky.get(0).getCount() < 1 || lucky.get(0).getCount() > 4) {
                helper.fail("ore_nether_fire fortune drop wrong: " + lucky); return;
            }
            if (lucky.get(0).getCount() > 1) maxSeen = true;
            if (lucky.get(0).getCount() == 1) minSeen = true;
        }
        if (!seen.contains("hbm:ingot_phosphorus") || !seen.contains("hbm:powder_fire") || !maxSeen || !minSeen) {
            helper.fail("ore_nether_fire distribution did not cover both drops and fortune bounds: " + seen); return;
        }

        // self-dropping ores.
        for (String name : new String[]{"ore_tikite", "ore_bedrock_oil", "ore_volcano"}) {
            Block block = OreWorldRegistration.block(name);
            if (!singleDrop(helper, block, pick, "hbm:" + name, 1) || !silkDrop(helper, block, silk)) return;
            ItemStack lucky = singleDropStack(helper, block, fortune3, "hbm:" + name);
            if (lucky == null || lucky.getCount() != 1) {
                helper.fail(name + " was affected by fortune"); return;
            }
        }

        // BlockOre neighbour oil swap for the pure BlockOre family.
        for (String name : new String[]{"ore_rare", "ore_gneiss_rare", "ore_nether_fire"}) {
            Block block = OreWorldRegistration.block(name);
            BlockPos p = helper.absolutePos(new BlockPos(8, 20, 8));
            level.setBlockAndUpdate(p, block.defaultBlockState());
            level.setBlockAndUpdate(p.below(), OilRegistration.ORE_OIL_EMPTY.get().defaultBlockState());
            block.neighborChanged(block.defaultBlockState(), level, p,
                    OilRegistration.ORE_OIL_EMPTY.get(), p.below(), false);
            if (!level.getBlockState(p).is(OilRegistration.ORE_OIL_EMPTY.get())
                    || !level.getBlockState(p.below()).is(OilRegistration.ORE_OIL.get())) {
                helper.fail(name + " lost the BlockOre oil-deposit neighbour swap"); return;
            }
            level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(p.below(), Blocks.AIR.defaultBlockState());
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void worldgenFeatureDefinitionsAndBiomeModifiers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        if (BuiltInRegistries.FEATURE.get(OreWorldRegistration.SMOLDERING_FEATURE_ID) != OreWorldRegistration.SMOLDERING_FEATURE
                || BuiltInRegistries.FEATURE.get(OreWorldRegistration.BEDROCK_OIL_FEATURE_ID) != OreWorldRegistration.BEDROCK_OIL_FEATURE) {
            helper.fail("Custom worldgen feature types are not registered under their ids"); return;
        }
        var configured = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        var placedReg = level.registryAccess().registryOrThrow(Registries.PLACED_FEATURE);

        // Standard ore configurations and placed JSON values.
        String[][] simple = {
                // id, host, size, count, minY, maxY
                {"ore_rare", "minecraft:stone", "5", "6", "5", "24"},
                {"ore_gneiss_rare", "hbm:stone_gneiss", "6", "6", "30", "39"},
                {"ore_alexandrite", "minecraft:stone", "3", "1", "10", "14"},
                {"ore_nether_fire", "minecraft:netherrack", "6", "24", "0", "126"},
                {"ore_nether_coal", "minecraft:netherrack", "32", "8", "16", "111"},
                {"ore_tikite", "minecraft:end_stone", "6", "8", "0", "126"}
        };
        for (String[] row : simple) {
            ConfiguredFeature<?, ?> cf = configured.get(id(row[0]));
            if (cf == null || !(cf.config() instanceof OreConfiguration ore) || ore.size != Integer.parseInt(row[2])) {
                helper.fail(row[0] + " configured feature size/host config wrong"); return;
            }
            Block block = OreWorldRegistration.block(row[0]);
            Block host = BuiltInRegistries.BLOCK.get(new ResourceLocation(row[1]));
            if (ore.targetStates.size() != 1 || !ore.targetStates.get(0).state.is(block)
                    || !ore.targetStates.get(0).target.test(host.defaultBlockState(), RandomSource.create(1))) {
                helper.fail(row[0] + " configured target/host mismatch"); return;
            }
            PlacedFeature pf = placedReg.get(id(row[0]));
            if (pf == null || pf.feature().value() != cf) { helper.fail(row[0] + " placed feature mismatch"); return; }
            JsonObject json = readJson(helper, "/data/hbm/worldgen/placed_feature/" + row[0] + ".json");
            if (json == null) return;
            if (count(json) != Integer.parseInt(row[3]) || height(json, "min_inclusive") != Integer.parseInt(row[4])
                    || height(json, "max_inclusive") != Integer.parseInt(row[5])) {
                helper.fail(row[0] + " placed JSON values wrong: " + json); return;
            }
            if (row[0].equals("ore_alexandrite") && rarity(json) != 100) {
                helper.fail("ore_alexandrite rarity is not 100"); return;
            }
            if (!row[0].equals("ore_alexandrite") && rarity(json) != -1) {
                helper.fail(row[0] + " invented a rarity filter"); return;
            }
        }
        // smoldering and bedrock oil custom features.
        ConfiguredFeature<?, ?> smolder = configured.get(id("ore_nether_smoldering"));
        if (smolder == null || smolder.feature() != OreWorldRegistration.SMOLDERING_FEATURE
                || placedReg.get(id("ore_nether_smoldering")) == null
                || placedReg.get(id("ore_nether_smoldering")).feature().value() != smolder) {
            helper.fail("ore_nether_smoldering feature entries wrong"); return;
        }
        JsonObject smolderPlaced = readJson(helper, "/data/hbm/worldgen/placed_feature/ore_nether_smoldering.json");
        if (smolderPlaced == null || smolderPlaced.getAsJsonArray("placement").size() != 1) {
            helper.fail("ore_nether_smoldering placement is not the single biome modifier"); return;
        }
        ConfiguredFeature<?, ?> oil = configured.get(id("ore_bedrock_oil"));
        if (oil == null || oil.feature() != OreWorldRegistration.BEDROCK_OIL_FEATURE
                || placedReg.get(id("ore_bedrock_oil")) == null
                || placedReg.get(id("ore_bedrock_oil")).feature().value() != oil) {
            helper.fail("ore_bedrock_oil feature entries wrong"); return;
        }
        // depth zirconium deposit.
        ConfiguredFeature<?, ?> zirc = configured.get(id("ore_depth_zirconium"));
        if (zirc == null || !(zirc.config() instanceof DepthDepositConfig zc)
                || !zc.ore().defaultBlockState().is(OreWorldRegistration.block("ore_depth_zirconium"))
                || !zc.filler().defaultBlockState().is(DepthRegistration.STONE_DEPTH.get())
                || !zc.target().defaultBlockState().is(Blocks.STONE)
                || zc.size() != 5 || Math.abs(zc.fill() - 0.8D) > EPS) {
            helper.fail("ore_depth_zirconium depth deposit config wrong"); return;
        }
        JsonObject zincJson = readJson(helper, "/data/hbm/worldgen/placed_feature/ore_depth_zirconium.json");
        if (zincJson == null || rarity(zincJson) != 16 || height(zincJson, "min_inclusive") != 0
                || height(zincJson, "max_inclusive") != 2) {
            helper.fail("ore_depth_zirconium placed values wrong"); return;
        }
        // The five meteor subtypes are complete; the eight legacy ids are not blocks.
        for (String name : new String[]{"iron", "copper", "aluminium", "rareearth", "cobalt"}) {
            if (BuiltInRegistries.BLOCK.get(id("ore_meteor_" + name)) == Blocks.AIR) {
                helper.fail("Missing real meteor ore subtype ore_meteor_" + name); return;
            }
        }
        for (String legacy : new String[]{"lead", "lithium", "starmetal", "sulfur", "thorium", "titanium",
                "tungsten", "uranium"}) {
            if (BuiltInRegistries.BLOCK.get(id("ore_meteor_" + legacy)) != Blocks.AIR
                    || BuiltInRegistries.ITEM.get(id("ore_meteor_" + legacy)) != Items.AIR) {
                helper.fail("Legacy lang-only meteor id is registered: ore_meteor_" + legacy); return;
            }
        }
        // Biome modifiers and actual biome generation steps.
        var biomeRegistry = level.registryAccess().registryOrThrow(Registries.BIOME);
        var plains = biomeRegistry.getOrThrow(Biomes.PLAINS);
        var wastes = biomeRegistry.getOrThrow(Biomes.NETHER_WASTES);
        var end = biomeRegistry.getOrThrow(Biomes.THE_END);
        int underground = GenerationStep.Decoration.UNDERGROUND_ORES.ordinal();
        Object[][] modifiers = {
                {"oreworld_ores_overworld", "#minecraft:is_overworld",
                        List.of("ore_rare", "ore_gneiss_rare", "ore_alexandrite", "ore_bedrock_oil")},
                {"oreworld_ores_nether", "#minecraft:is_nether",
                        List.of("ore_nether_fire", "ore_nether_coal", "ore_nether_smoldering")},
                {"oreworld_ores_end", "#minecraft:is_end", List.of("ore_tikite")},
                {"depth_ores_overworld", "#minecraft:is_overworld",
                        List.of("ore_depth_cinnebar", "ore_depth_borax", "ore_depth_zirconium")}
        };
        for (Object[] mod : modifiers) {
            String modifierId = (String) mod[0];
            String modifierBiomes = (String) mod[1];
            @SuppressWarnings("unchecked")
            List<String> modifierFeatures = (List<String>) mod[2];
            JsonObject json = readJson(helper, "/data/hbm/forge/biome_modifier/" + modifierId + ".json");
            if (json == null) return;
            if (!"forge:add_features".equals(json.get("type").getAsString())
                    || !modifierBiomes.equals(json.get("biomes").getAsString())
                    || !"underground_ores".equals(json.get("step").getAsString())) {
                helper.fail(modifierId + " modifier shape wrong"); return;
            }
            Set<String> listed = new HashSet<>();
            for (var f : json.getAsJsonArray("features")) listed.add(f.getAsString());
            for (String feature : modifierFeatures) {
                if (!listed.contains("hbm:" + feature)) {
                    helper.fail(modifierId + " missing feature " + feature); return;
                }
            }
        }
        for (String name : new String[]{"ore_rare", "ore_gneiss_rare", "ore_alexandrite", "ore_bedrock_oil",
                "ore_depth_cinnebar", "ore_depth_borax", "ore_depth_zirconium"}) {
            PlacedFeature pf = placedReg.get(id(name));
            if (!hasFeature(plains, underground, pf)) {
                helper.fail(name + " is missing from plains underground_ores"); return;
            }
        }
        for (String name : new String[]{"ore_nether_fire", "ore_nether_coal", "ore_nether_smoldering"}) {
            if (!hasFeature(wastes, underground, placedReg.get(id(name)))) {
                helper.fail(name + " is missing from nether wastes underground_ores"); return;
            }
        }
        if (!hasFeature(end, underground, placedReg.get(id("ore_tikite")))) {
            helper.fail("ore_tikite is missing from the end underground_ores"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void oreFeaturePlacementHostGatingAndDepth(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var configured = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        BlockPos base = helper.absolutePos(new BlockPos(8, 20, 8)).atY(20);
        // Half stone / half gneiss platform; ore_gneiss_rare must only replace gneiss.
        for (int dx = -6; dx <= 6; dx++) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dz = -6; dz <= 6; dz++) {
                    Block host = dx < 0 ? Blocks.STONE : BuiltInRegistries.BLOCK.get(id("stone_gneiss"));
                    level.setBlockAndUpdate(base.offset(dx, dy, dz), host.defaultBlockState());
                }
            }
        }
        ConfiguredFeature<?, ?> gneiss = configured.get(id("ore_gneiss_rare"));
        if (gneiss == null || !(gneiss.feature() instanceof OreFeature) || !gneiss.place(level,
                level.getChunkSource().getGenerator(), RandomSource.create(77L), base)) {
            helper.fail("ore_gneiss_rare failed to place"); return;
        }
        int gneissPlaced = 0;
        boolean stoneTouched = false;
        for (int dx = -6; dx <= 6; dx++) for (int dy = -4; dy <= 4; dy++) for (int dz = -6; dz <= 6; dz++) {
            BlockState state = level.getBlockState(base.offset(dx, dy, dz));
            if (state.is(OreWorldRegistration.ORE_GNEISS_RARE.get())) {
                if (dx < 0) stoneTouched = true;
                gneissPlaced++;
            }
        }
        if (gneissPlaced == 0 || stoneTouched) {
            helper.fail("ore_gneiss_rare placed=" + gneissPlaced + " stoneTouched=" + stoneTouched); return;
        }
        // rare earth ore on the stone half.
        ConfiguredFeature<?, ?> rare = configured.get(id("ore_rare"));
        if (rare == null || !rare.place(level, level.getChunkSource().getGenerator(),
                RandomSource.create(78L), base)) {
            helper.fail("ore_rare failed to place"); return;
        }
        int rarePlaced = 0;
        for (int dx = -6; dx <= 6; dx++) for (int dy = -4; dy <= 4; dy++) for (int dz = -6; dz <= 6; dz++) {
            if (level.getBlockState(base.offset(dx, dy, dz)).is(OreWorldRegistration.ORE_RARE.get())) rarePlaced++;
        }
        if (rarePlaced == 0) { helper.fail("ore_rare placed no blocks"); return; }
        // depth zirconium deposit on stone.
        BlockPos depositOrigin = helper.absolutePos(new BlockPos(8, 22, 8)).atY(22).offset(12, 0, 0);
        for (int dx = -6; dx <= 6; dx++) for (int dy = -6; dy <= 6; dy++) for (int dz = -6; dz <= 6; dz++) {
            level.setBlockAndUpdate(depositOrigin.offset(dx, dy, dz), Blocks.STONE.defaultBlockState());
        }
        DepthDepositConfig zc = (DepthDepositConfig) configured.get(id("ore_depth_zirconium")).config();
        if (!DepthDepositFeature.generate(level, depositOrigin, zc, RandomSource.create(11L))) {
            helper.fail("depth zirconium deposit placed nothing"); return;
        }
        int zircOre = 0;
        int zircFiller = 0;
        for (int dx = -6; dx <= 6; dx++) for (int dy = -6; dy <= 6; dy++) for (int dz = -6; dz <= 6; dz++) {
            BlockState state = level.getBlockState(depositOrigin.offset(dx, dy, dz));
            if (state.is(OreWorldRegistration.ORE_DEPTH_ZIRCONIUM.get())) zircOre++;
            if (state.is(DepthRegistration.STONE_DEPTH.get())) zircFiller++;
        }
        if (zircOre == 0 || zircFiller == 0) {
            helper.fail("depth zirconium deposit ore=" + zircOre + " filler=" + zircFiller); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void smolderingAndBedrockOilGenerationDeterministic(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // Fixed chunk instead of the structure position: the seed search and the placement must not depend on where
        // the GameTest grid happens to put this structure, which changes whenever tests are added.
        BlockPos anchor = new BlockPos(520_008, 60, 520_008);
        int chunkX = anchor.getX() >> 4;
        int chunkZ = anchor.getZ() >> 4;
        int baseX = chunkX << 4;
        int baseZ = chunkZ << 4;

        // Smoldering feature: netherrack floor at y 70 with air above across the whole chunk.
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            level.setBlockAndUpdate(new BlockPos(baseX + x, 70, baseZ + z), Blocks.NETHERRACK.defaultBlockState());
            for (int y = 71; y <= 75; y++) {
                level.setBlockAndUpdate(new BlockPos(baseX + x, y, baseZ + z), Blocks.AIR.defaultBlockState());
            }
        }
        if (SmolderingFeature.generate(level, baseX, baseZ, RandomSource.create(42L))) {
            int smolder = 0;
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                for (int y = 66; y <= 112; y++) {
                    BlockPos p = new BlockPos(baseX + x, y, baseZ + z);
                    if (level.getBlockState(p).is(OreWorldRegistration.ORE_NETHER_SMOLDERING.get())) {
                        if (!level.getBlockState(p.above()).isAir() || y < 11 || y > 111) {
                            helper.fail("ore_nether_smoldering violated air/y bounds at " + p); return;
                        }
                        smolder++;
                    }
                }
            }
            if (smolder == 0) { helper.fail("SmolderingFeature placed no ore in the netherrack floor"); return; }
        }
        // Determinism of the smoldering feature with the same random.
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            level.setBlockAndUpdate(new BlockPos(baseX + x, 70, baseZ + z), Blocks.NETHERRACK.defaultBlockState());
            for (int y = 71; y <= 75; y++) level.setBlockAndUpdate(new BlockPos(baseX + x, y, baseZ + z),
                    Blocks.AIR.defaultBlockState());
        }
        SmolderingFeature.generate(level, baseX, baseZ, RandomSource.create(42L));
        int firstSmolder = 0;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 66; y <= 112; y++) {
            if (level.getBlockState(new BlockPos(baseX + x, y, baseZ + z)).is(OreWorldRegistration.ORE_NETHER_SMOLDERING.get())) {
                firstSmolder++;
            }
        }
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            level.setBlockAndUpdate(new BlockPos(baseX + x, 70, baseZ + z), Blocks.NETHERRACK.defaultBlockState());
            for (int y = 71; y <= 75; y++) level.setBlockAndUpdate(new BlockPos(baseX + x, y, baseZ + z),
                    Blocks.AIR.defaultBlockState());
        }
        SmolderingFeature.generate(level, baseX, baseZ, RandomSource.create(42L));
        int secondSmolder = 0;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 66; y <= 112; y++) {
            if (level.getBlockState(new BlockPos(baseX + x, y, baseZ + z)).is(OreWorldRegistration.ORE_NETHER_SMOLDERING.get())) {
                secondSmolder++;
            }
        }
        if (secondSmolder != firstSmolder) {
            helper.fail("SmolderingFeature is not deterministic: " + firstSmolder + " vs " + secondSmolder); return;
        }

        // ---- bedrock oil feature: find a seed where the target chunk is a source hit with
        // usable xCoord/zCoord and at least one surface damage sample landing inside the chunk.
        long worldSeed = -1L;
        for (long seed = 0; seed < 400_000L; seed++) {
            long sourceSeed = BedrockOilFeature.sourceSeed(seed, chunkX, chunkZ);
            Random random = new Random(sourceSeed);
            if (random.nextInt(BedrockOilFeature.FREQUENCY) != BedrockOilFeature.FREQUENCY - 2) continue;
            int xCoord = random.nextInt(16);
            int zCoord = random.nextInt(16);
            if (xCoord >= 5 || zCoord >= 5) continue;
            boolean surfaceHit = false;
            for (int i = 0; i < BedrockOilFeature.SPOT_COUNT; i++) {
                int rx = (int) (random.nextGaussian() * BedrockOilFeature.SPOT_WIDTH) - xCoord;
                int rz = (int) (random.nextGaussian() * BedrockOilFeature.SPOT_WIDTH) - zCoord;
                if (rx < 0 || rx >= 16 || rz < 0 || rz >= 16) continue;
                surfaceHit = true;
                break;
            }
            if (!surfaceHit) continue;
            worldSeed = seed;
            break;
        }
        if (worldSeed < 0) { helper.fail("Could not find a deterministic bedrock-oil seed"); return; }

        // Set up the bedrock-oil layer (stone y 0..4) and a grass surface at y=120 in the chunk.
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            for (int y = 0; y < 5; y++) {
                level.setBlockAndUpdate(new BlockPos(baseX + x, y, baseZ + z), Blocks.STONE.defaultBlockState());
            }
            for (int y = 121; y <= 127; y++) {
                level.setBlockAndUpdate(new BlockPos(baseX + x, y, baseZ + z), Blocks.AIR.defaultBlockState());
            }
            level.setBlockAndUpdate(new BlockPos(baseX + x, 120, baseZ + z), Blocks.GRASS_BLOCK.defaultBlockState());
        }
        int changed = BedrockOilFeature.generate(level, chunkX, chunkZ, worldSeed);
        int oilBlocks = 0;
        boolean badOil = false;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            for (int y = 0; y < 5; y++) {
                if (level.getBlockState(new BlockPos(baseX + x, y, baseZ + z))
                        .is(OreWorldRegistration.ORE_BEDROCK_OIL.get())) oilBlocks++;
            }
            for (int y = 0; y < 128; y++) {
                if (y >= 5 && y != 120 && level.getBlockState(new BlockPos(baseX + x, y, baseZ + z))
                        .is(OreWorldRegistration.ORE_BEDROCK_OIL.get())) badOil = true;
            }
        }
        int surfaceChanges = 0;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            BlockState top = level.getBlockState(new BlockPos(baseX + x, 120, baseZ + z));
            if (top.is(com.hbm.port.block.deco.DecoRegistration.DIRT_DEAD.get())
                    || top.is(com.hbm.port.block.deco.DecoRegistration.DIRT_OILY.get())) surfaceChanges++;
        }
        if (changed <= 0 || oilBlocks == 0 || badOil || surfaceChanges == 0) {
            helper.fail("BedrockOilFeature changed=" + changed + " oil=" + oilBlocks + " badOil=" + badOil
                    + " surface=" + surfaceChanges + " seed=" + worldSeed); return;
        }
        // Re-run with the same seed on reset terrain and compare exactly.
        Set<BlockPos> firstOil = new HashSet<>();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 5; y++) {
            BlockPos p = new BlockPos(baseX + x, y, baseZ + z);
            if (level.getBlockState(p).is(OreWorldRegistration.ORE_BEDROCK_OIL.get())) firstOil.add(p);
        }
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            for (int y = 0; y < 5; y++) {
                level.setBlockAndUpdate(new BlockPos(baseX + x, y, baseZ + z), Blocks.STONE.defaultBlockState());
            }
            level.setBlockAndUpdate(new BlockPos(baseX + x, 120, baseZ + z), Blocks.GRASS_BLOCK.defaultBlockState());
        }
        BedrockOilFeature.generate(level, chunkX, chunkZ, worldSeed);
        Set<BlockPos> secondOil = new HashSet<>();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 0; y < 5; y++) {
            BlockPos p = new BlockPos(baseX + x, y, baseZ + z);
            if (level.getBlockState(p).is(OreWorldRegistration.ORE_BEDROCK_OIL.get())) secondOil.add(p);
        }
        if (!firstOil.equals(secondOil)) {
            helper.fail("BedrockOilFeature is not deterministic for seed " + worldSeed); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void frackingBedrockOilBranchAndPumpjackInteraction(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos core = helper.absolutePos(new BlockPos(4, 30, 4));
        FrackingTowerEntity tower = new FrackingTowerEntity(core,
                UtilMachinesRegistration.MACHINE_FRACKING_TOWER.get().defaultBlockState());
        tower.setLevel(level);
        BlockPos bedrockDeposit = core.below();
        level.setBlockAndUpdate(bedrockDeposit, OreWorldRegistration.ORE_BEDROCK_OIL.get().defaultBlockState());
        tower.power = FrackingTowerEntity.MAX_POWER;
        tower.tanks[2].setFill(FrackingTowerEntity.SOLUTION_REQUIRED);
        for (int tick = 0; tick < FrackingTowerEntity.DELAY; tick++) tower.tick();
        if (tower.tanks[0].getFill() != FrackingTowerEntity.OIL_PER_BEDROCK_DEPOSIT
                || tower.tanks[1].getFill() < FrackingTowerEntity.GAS_PER_BEDROCK_DEPOSIT_MIN
                || tower.tanks[1].getFill() > FrackingTowerEntity.GAS_PER_BEDROCK_DEPOSIT_MAX
                || tower.tanks[2].getFill() != 0
                || !level.getBlockState(bedrockDeposit).is(OreWorldRegistration.ORE_BEDROCK_OIL.get())) {
            helper.fail("Fracking bedrock branch wrong: oil=" + tower.tanks[0].getFill() + " gas="
                    + tower.tanks[1].getFill() + " sol=" + tower.tanks[2].getFill() + " block="
                    + level.getBlockState(bedrockDeposit)); return;
        }
        // Clamp at tank capacity and direct onSuck with an ordinary oil deposit still yields 1000/100..500.
        tower.tanks[0].setFill(63_950);
        tower.tanks[1].setFill(63_990);
        tower.tanks[2].setFill(10);
        tower.onSuck(bedrockDeposit);
        if (tower.tanks[0].getFill() != 64_000 || tower.tanks[1].getFill() != 64_000 || tower.tanks[2].getFill() != 0) {
            helper.fail("Fracking bedrock clamp failed: " + tower.tanks[0].getFill() + "/" + tower.tanks[1].getFill()); return;
        }
        // Ordinary oil branch sanity: 1000 oil + 100..500 gas.
        BlockPos oilPos = helper.absolutePos(new BlockPos(8, 30, 8));
        level.setBlockAndUpdate(oilPos, OilRegistration.ORE_OIL.get().defaultBlockState());
        tower.tanks[0].setFill(0);
        tower.tanks[1].setFill(0);
        tower.tanks[2].setFill(10);
        tower.onSuck(oilPos);
        if (tower.tanks[0].getFill() != FrackingTowerEntity.OIL_PER_DEPOSIT
                || tower.tanks[1].getFill() < FrackingTowerEntity.GAS_PER_DEPOSIT_MIN
                || tower.tanks[1].getFill() > FrackingTowerEntity.GAS_PER_DEPOSIT_MAX) {
            helper.fail("Fracking ordinary oil branch wrong: " + tower.tanks[0].getFill() + "/" + tower.tanks[1].getFill());
            return;
        }

        // Pumpjack: direct bedrock oil is not a canSuckBlock candidate, so it cannot be drilled
        // (resistance >= 1000) and yields nothing; through an empty deposit chain suckRec stops
        // on bedrock oil with no yield (original base doSuck).
        BlockPos pumpPos = helper.absolutePos(new BlockPos(12, 30, 4));
        PumpjackEntity pump = new PumpjackEntity(pumpPos,
                OilRegistration.MACHINE_PUMPJACK.get().defaultBlockState());
        pump.setLevel(level);
        level.setBlockAndUpdate(pumpPos.below(), OreWorldRegistration.ORE_BEDROCK_OIL.get().defaultBlockState());
        pump.power = PumpjackEntity.MAX_POWER;
        for (int tick = 0; tick < 25; tick++) {
            pump.power = PumpjackEntity.MAX_POWER;
            pump.tick();
        }
        if (pump.tanks[0].getFill() != 0 || pump.tanks[1].getFill() != 0
                || !level.getBlockState(pumpPos.below()).is(OreWorldRegistration.ORE_BEDROCK_OIL.get())) {
            helper.fail("Pumpjack extracted bedrock oil directly"); return;
        }
        // Chain: ore_oil_empty below pump, bedrock oil directly below that.
        level.setBlockAndUpdate(pumpPos.below(), OilRegistration.ORE_OIL_EMPTY.get().defaultBlockState());
        level.setBlockAndUpdate(pumpPos.below(2), OreWorldRegistration.ORE_BEDROCK_OIL.get().defaultBlockState());
        for (int tick = 0; tick < 25; tick++) {
            pump.power = PumpjackEntity.MAX_POWER;
            pump.tick();
        }
        if (pump.tanks[0].getFill() != 0 || pump.tanks[1].getFill() != 0
                || !level.getBlockState(pumpPos.below(2)).is(OreWorldRegistration.ORE_BEDROCK_OIL.get())
                || !level.getBlockState(pumpPos.below()).is(OilRegistration.ORE_OIL_EMPTY.get())) {
            helper.fail("Pumpjack bedrock chain interaction wrong: " + pump.tanks[0].getFill() + "/"
                    + pump.tanks[1].getFill()); return;
        }
        level.setBlockAndUpdate(pumpPos.below(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pumpPos.below(2), Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void volcanoFissureBombAndHephaestusHeat(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(5, 30, 5));
        BlockFissureBomb bomb = (BlockFissureBomb) Bombs2Registration.FISSURE_BOMB.get();
        level.setBlockAndUpdate(pos, BedrockRegistration.ORE_BEDROCK.get().defaultBlockState());
        level.setBlockAndUpdate(pos.east(), OreWorldRegistration.ORE_BEDROCK_OIL.get().defaultBlockState());
        level.setBlockAndUpdate(pos.west(), Blocks.STONE.defaultBlockState());
        bomb.convert(level, pos);
        if (!level.getBlockState(pos).is(OreWorldRegistration.ORE_VOLCANO.get())
                || level.getBlockState(pos).getValue(FissureBlock.CRATER)
                || !level.getBlockState(pos.east()).is(Blocks.BEDROCK)
                || !level.getBlockState(pos.west()).is(Blocks.STONE)) {
            helper.fail("Fissure bomb conversion of bedrock/oil/stone is wrong"); return;
        }
        // Volcano random tick spawns volcanic or radioactive lava based on the crater state.
        Block volcano = OreWorldRegistration.ORE_VOLCANO.get();
        BlockPos vPos = helper.absolutePos(new BlockPos(8, 30, 8));
        BlockState normal = volcano.defaultBlockState().setValue(FissureBlock.CRATER, false);
        level.setBlockAndUpdate(vPos.above(), Blocks.AIR.defaultBlockState());
        ((FissureBlock) volcano).tick(normal, level, vPos, RandomSource.create(1));
        if (!level.getBlockState(vPos.above()).is(Fluids3Registration.Kind.VOLCANIC_LAVA.block.get())) {
            helper.fail("ore_volcano normal tick did not place volcanic_lava_block: "
                    + level.getBlockState(vPos.above())); return;
        }
        BlockState crater = volcano.defaultBlockState().setValue(FissureBlock.CRATER, true);
        BlockPos cPos = helper.absolutePos(new BlockPos(9, 30, 8));
        level.setBlockAndUpdate(cPos.above(), Blocks.AIR.defaultBlockState());
        ((FissureBlock) volcano).tick(crater, level, cPos, RandomSource.create(1));
        if (!level.getBlockState(cPos.above()).is(Fluids3Registration.Kind.RAD_LAVA.block.get())) {
            helper.fail("ore_volcano crater tick did not place rad_lava_block"); return;
        }
        // Fissure block entity tank refills LAVA and offers it on all sides.
        BlockPos fPos = helper.absolutePos(new BlockPos(10, 30, 8));
        level.setBlockAndUpdate(fPos, volcano.defaultBlockState());
        if (!(level.getBlockEntity(fPos) instanceof FissureEntity fissure)) {
            helper.fail("ore_volcano has no FissureEntity"); return;
        }
        fissure.tick();
        if (fissure.lava.getTankType() != com.hbm.port.api.fluid.HbmFluids.LAVA || fissure.lava.getFill() != 1000
                || fissure.getAllTanks().length != 1 || fissure.getSendingTanks().length != 1
                || !fissure.canConnect(com.hbm.port.api.fluid.HbmFluids.LAVA, Direction.UP)
                || fissure.canConnect(com.hbm.port.api.fluid.HbmFluids.WATER, Direction.UP)) {
            helper.fail("FissureEntity LAVA tank/sender wrong"); return;
        }
        if (!BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(OreWorldRegistration.FISSURE_ENTITY.get())
                .equals(id("tileentity_fissure"))) {
            helper.fail("Fissure block entity id is not tileentity_fissure"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void silexTikiteRowAndCounts(GameTestHelper helper) {
        if (SilexRecipes.ORIGINAL_RECIPES != 295 || SilexRecipes.portedCount() != 295
                || SilexRecipes.examinedCount() != 295 || SilexRecipes.skippedCount() != 0
                || !SilexRecipes.skippedReasons().isEmpty() || SilexRecipes.entries().size() != 295) {
            helper.fail("SILEX counts wrong: ported=" + SilexRecipes.portedCount() + " skipped="
                    + SilexRecipes.skippedCount() + " reasons=" + SilexRecipes.skippedReasons()); return;
        }
        ItemStack input = new ItemStack(OreWorldRegistration.item("ore_tikite"));
        SilexRecipes.SilexRecipe recipe = SilexRecipes.getOutput(input);
        if (recipe == null || recipe.fluidProduced != 900 || recipe.fluidConsumed != 100
                || recipe.laserStrength != FelWavelength.UV || recipe.outputs.size() != 4
                || recipe.totalWeight() != 10) {
            helper.fail("SILEX ore_tikite recipe header wrong"); return;
        }
        String[][] expected = {{"powder_plutonium", "2"}, {"powder_cobalt", "3"}, {"powder_niobium", "3"},
                {"powder_nitan_mix", "2"}};
        for (int i = 0; i < expected.length; i++) {
            SilexRecipes.WeightedOutput out = recipe.outputs.get(i);
            Item item = BuiltInRegistries.ITEM.get(id(expected[i][0]));
            if (!out.stack().is(item) || out.stack().getCount() != 1 || out.weight() != Integer.parseInt(expected[i][1])) {
                helper.fail("SILEX ore_tikite output " + i + " wrong: " + out); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void centrifugeCrystallizerShredderRowsAndCounts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        if (level.getRecipeManager().getAllRecipesFor(CentrifugeRegistration.CENTRIFUGE_TYPE.get()).size() != 152
                || level.getRecipeManager().getAllRecipesFor(OreProcRegistration.CRYSTALLIZER_TYPE.get()).size() != 329
                || level.getRecipeManager().getAllRecipesFor(ShredderRegistration.SHREDDER_TYPE.get()).size() != 165) {
            helper.fail("Machine recipe totals are not centrifuge=152 crystallizer=329 shredder=165: "
                    + level.getRecipeManager().getAllRecipesFor(CentrifugeRegistration.CENTRIFUGE_TYPE.get()).size()
                    + "/" + level.getRecipeManager().getAllRecipesFor(OreProcRegistration.CRYSTALLIZER_TYPE.get()).size()
                    + "/" + level.getRecipeManager().getAllRecipesFor(ShredderRegistration.SHREDDER_TYPE.get()).size());
            return;
        }
        for (String block : new String[]{"ore_rare", "ore_gneiss_rare"}) {
            if (!checkCentrifuge(helper, level, new ItemStack(OreWorldRegistration.block(block)), new Object[]{
                    "powder_desh_mix", 1, "nugget_zirconium", 1, "nugget_zirconium", 1, "minecraft:gravel", 1})) return;
        }
        if (!checkCentrifuge(helper, level, new ItemStack(OreWorldRegistration.block("ore_tikite")), new Object[]{
                "powder_plutonium", 1, "powder_cobalt", 2, "powder_niobium", 2, "minecraft:end_stone", 1})) return;
        if (!checkCentrifuge(helper, level, new ItemStack(OreWorldRegistration.block("ore_nether_fire")), new Object[]{
                "minecraft:blaze_powder", 2, "powder_fire", 2, "ingot_phosphorus", 1, "minecraft:netherrack", 1})) return;

        CrystallizerRecipe rare = crystallizer(helper, level, "crystallizer/rareearth_ore_to_crystal_rare");
        if (rare == null || !rare.input().test(new ItemStack(OreWorldRegistration.block("ore_rare")))
                || !rare.input().test(new ItemStack(OreWorldRegistration.block("ore_gneiss_rare")))
                || !rare.output().is(item("crystal_rare")) || rare.output().getCount() != 1
                || rare.acid() != com.hbm.port.api.fluid.HbmFluids.SULFURIC_ACID || rare.acidAmount() != 500
                || rare.duration() != 600 || rare.itemAmount() != 1 || Math.abs(rare.productivity() - 0.05F) > EPS) {
            helper.fail("rareearth crystallizer recipe values wrong"); return;
        }
        CrystallizerRecipe fire = crystallizer(helper, level, "crystallizer/nether_fire_ore_to_crystal_phosphorus");
        if (fire == null || !fire.input().test(new ItemStack(OreWorldRegistration.block("ore_nether_fire")))
                || !fire.output().is(item("crystal_phosphorus"))
                || fire.acid() != com.hbm.port.api.fluid.HbmFluids.PEROXIDE || fire.acidAmount() != 500
                || fire.duration() != 600 || fire.itemAmount() != 1 || Math.abs(fire.productivity() - 0.05F) > EPS) {
            helper.fail("nether_fire crystallizer recipe values wrong"); return;
        }
        CrystallizerRecipe tikite = crystallizer(helper, level, "crystallizer/tikite_ore_to_crystal_trixite");
        if (tikite == null || !tikite.input().test(new ItemStack(OreWorldRegistration.block("ore_tikite")))
                || !tikite.output().is(item("crystal_trixite"))
                || tikite.acid() != com.hbm.port.api.fluid.HbmFluids.SULFURIC_ACID || tikite.acidAmount() != 500
                || tikite.duration() != 600 || tikite.itemAmount() != 1 || Math.abs(tikite.productivity() - 0.05F) > EPS) {
            helper.fail("tikite crystallizer recipe values wrong"); return;
        }

        if (!checkShredder(helper, level, OreWorldRegistration.block("ore_nether_fire"), "powder_fire", 6)
                || !checkShredder(helper, level, OreWorldRegistration.block("ore_rare"), "powder_desh_mix", 1)
                || !checkShredder(helper, level, item("crystal_rare"), "powder_desh_mix", 2)
                || !checkShredder(helper, level, item("crystal_trixite"), "powder_plutonium", 6)) return;
        if (ShredderRecipes.getOutputs(level, new ItemStack(OreWorldRegistration.block("ore_gneiss_rare"))) != null) {
            helper.fail("ore_gneiss_rare invented a shredder recipe"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void remainingSkipsAndLegacyIdsStayAbsent(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        if (com.hbm.port.machine.cyclotron.CyclotronRecipes.portedCount() != 40
                || com.hbm.port.machine.cyclotron.CyclotronRecipes.skippedCount() != 2
                || com.hbm.port.machine.cyclotron.CyclotronRecipes.skippedReasons().getOrDefault("dustPhosphorus", 0) != 2) {
            helper.fail("Cyclotron dead phosphorus rows changed"); return;
        }
        if (com.hbm.port.machine.cyclotron.PurexRecipes.byName(level, "purex.watznaqadah") != null
                || com.hbm.port.machine.cyclotron.PurexRecipes.byName(level, "purex.watznaqadria") != null
                || !com.hbm.port.machine.cyclotron.PurexRecipes.SKIPPED_NAMES.equals(
                        List.of("purex.watznaqadah", "purex.watznaqadria"))) {
            helper.fail("PUREX external naquadria rows changed"); return;
        }
        for (String present : new String[]{"crystallizer/meteorite_sword_treated_to_meteorite_sword_etched",
                "crystallizer/scrap_plastic_board_blank_to_circuit_star_piece_board_blank",
                "crystallizer/chemical_dye_black_from_coal_woodoil"}) {
            if (level.getRecipeManager().byKey(id(present)).isEmpty()) {
                helper.fail("Miscitems1 crystallizer row missing: " + present); return;
            }
        }
        for (String legacy : new String[]{"ore_coal_oil", "ore_coal_oil_burning", "ore_daffergon", "ore_reiium",
                "ore_unobtainium", "ore_verticium", "ore_weidanium", "ore_bedrock_coltan"}) {
            if (BuiltInRegistries.BLOCK.get(id(legacy)) != Blocks.AIR
                    || BuiltInRegistries.ITEM.get(id(legacy)) != Items.AIR) {
                helper.fail("Legacy lang-only ore id is registered: " + legacy); return;
            }
        }
        // The four former ore-block skips are all loaded now.
        for (String recipe : new String[]{"centrifuge_ore_tikite", "centrifuge_rareearth_ore",
                "centrifuge_ore_nether_fire", "crystallizer/rareearth_ore_to_crystal_rare",
                "crystallizer/nether_fire_ore_to_crystal_phosphorus", "crystallizer/tikite_ore_to_crystal_trixite"}) {
            if (level.getRecipeManager().byKey(id(recipe)).isEmpty()) {
                helper.fail("Formerly skipped ore recipe is missing: " + recipe); return;
            }
        }
        helper.succeed();
    }

    /// HELPERS ///

    private static boolean checkAlternativesDrop(GameTestHelper helper, ServerLevel level, BlockPos pos, String blockName,
            String dropId, int minCount, int maxCount, int fortuneMax, ItemStack pick, ItemStack silk, ItemStack fortune) {
        Block block = OreWorldRegistration.block(blockName);
        if (!silkDrop(helper, block, silk)) return false;
        int min = Integer.MAX_VALUE;
        int max = 0;
        for (int i = 0; i < 240; i++) {
            List<ItemStack> drops = Block.getDrops(block.defaultBlockState(), level, pos, null, null, pick);
            if (drops.size() != 1 || !drops.get(0).is(item(dropId))
                    || drops.get(0).getCount() < minCount || drops.get(0).getCount() > maxCount) {
                helper.fail(blockName + " normal drop wrong: " + drops); return false;
            }
            List<ItemStack> lucky = Block.getDrops(block.defaultBlockState(), level, pos, null, null, fortune);
            if (lucky.size() != 1 || !lucky.get(0).is(item(dropId))
                    || lucky.get(0).getCount() < minCount || lucky.get(0).getCount() > fortuneMax) {
                helper.fail(blockName + " fortune drop wrong: " + lucky); return false;
            }
            min = Math.min(min, lucky.get(0).getCount());
            max = Math.max(max, lucky.get(0).getCount());
        }
        if (min < minCount || max <= maxCount) {
            helper.fail(blockName + " fortune bounds not reached: min=" + min + " max=" + max); return false;
        }
        return true;
    }

    private static boolean singleDrop(GameTestHelper helper, Block block, ItemStack tool, String dropId, int count) {
        ItemStack stack = singleDropStack(helper, block, tool, dropId);
        if (stack == null) return false;
        if (stack.getCount() != count) {
            helper.fail(blockName(block) + " dropped " + stack.getCount() + " instead of " + count); return false;
        }
        return true;
    }

    private static ItemStack singleDropStack(GameTestHelper helper, Block block, ItemStack tool, String dropId) {
        List<ItemStack> drops = Block.getDrops(block.defaultBlockState(), helper.getLevel(),
                helper.absolutePos(new BlockPos(4, 20, 4)), null, null, tool);
        if (drops.size() != 1 || !drops.get(0).is(item(dropId))) {
            helper.fail(blockName(block) + " drop is not " + dropId + ": " + drops); return null;
        }
        return drops.get(0);
    }

    private static boolean silkDrop(GameTestHelper helper, Block block, ItemStack silk) {
        List<ItemStack> drops = Block.getDrops(block.defaultBlockState(), helper.getLevel(), BlockPos.ZERO, null, null, silk);
        if (drops.size() != 1 || !drops.get(0).is(block.asItem()) || drops.get(0).getCount() != 1) {
            helper.fail(blockName(block) + " silk touch drop wrong: " + drops); return false;
        }
        return true;
    }

    private static boolean checkCentrifuge(GameTestHelper helper, ServerLevel level, ItemStack input, Object[] expected) {
        ItemStack[] outputs = CentrifugeRecipes.getOutput(level, input);
        if (outputs == null) { helper.fail("No centrifuge recipe for " + input); return false; }
        for (int i = 0; i < 4; i++) {
            String id = (String) expected[i * 2];
            Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(id.contains(":") ? id : "hbm:" + id));
            int count = (Integer) expected[i * 2 + 1];
            if (!outputs[i].is(item) || outputs[i].getCount() != count) {
                helper.fail("Centrifuge output " + i + " for " + input + " wrong: " + outputs[i]); return false;
            }
        }
        return true;
    }

    private static CrystallizerRecipe crystallizer(GameTestHelper helper, ServerLevel level, String path) {
        return level.getRecipeManager().byKey(id(path)).filter(CrystallizerRecipe.class::isInstance)
                .map(CrystallizerRecipe.class::cast).orElse(null);
    }

    private static boolean checkShredder(GameTestHelper helper, ServerLevel level, Block block, String outId, int count) {
        ItemStack[] outputs = ShredderRecipes.getOutputs(level, new ItemStack(block));
        if (outputs == null || outputs.length != 1 || !outputs[0].is(item(outId)) || outputs[0].getCount() != count) {
            helper.fail("Shredder output for " + new ItemStack(block) + " wrong: " + Arrays.toString(outputs));
            return false;
        }
        return true;
    }

    private static boolean checkShredder(GameTestHelper helper, ServerLevel level, Item input, String outId, int count) {
        ItemStack[] outputs = ShredderRecipes.getOutputs(level, new ItemStack(input));
        if (outputs == null || outputs.length != 1 || !outputs[0].is(item(outId)) || outputs[0].getCount() != count) {
            helper.fail("Shredder output for " + input + " wrong: " + Arrays.toString(outputs)); return false;
        }
        return true;
    }

    private static String blockName(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).getPath();
    }

    private static boolean hasFeature(net.minecraft.world.level.biome.Biome biome, int step, PlacedFeature feature) {
        return biome.getGenerationSettings().features().size() > step
                && biome.getGenerationSettings().features().get(step).stream().anyMatch(h -> h.value() == feature);
    }

    private static int count(JsonObject placed) {
        for (var entry : placed.getAsJsonArray("placement")) {
            JsonObject json = entry.getAsJsonObject();
            if ("minecraft:count".equals(json.get("type").getAsString())) {
                var value = json.get("count");
                if (value.isJsonPrimitive()) return value.getAsInt();
                return value.getAsJsonObject().getAsJsonObject("value").get("max_inclusive").getAsInt();
            }
        }
        return -1;
    }

    private static int rarity(JsonObject placed) {
        for (var entry : placed.getAsJsonArray("placement")) {
            JsonObject json = entry.getAsJsonObject();
            if ("minecraft:rarity_filter".equals(json.get("type").getAsString())) {
                return json.get("chance").getAsInt();
            }
        }
        return -1;
    }

    private static int height(JsonObject placed, String bound) {
        for (var entry : placed.getAsJsonArray("placement")) {
            JsonObject json = entry.getAsJsonObject();
            if ("minecraft:height_range".equals(json.get("type").getAsString())) {
                return json.getAsJsonObject("height").getAsJsonObject(bound).get("absolute").getAsInt();
            }
        }
        return -1;
    }

    private static JsonObject readJson(GameTestHelper helper, String path) {
        String text = readText(path);
        if (text == null) { helper.fail("Missing resource " + path); return null; }
        try {
            return JsonParser.parseString(text).getAsJsonObject();
        } catch (Exception exception) {
            helper.fail("Bad JSON " + path + ": " + exception.getMessage()); return null;
        }
    }

    private static String readResource(GameTestHelper helper, String path) {
        String text = readText(path);
        if (text == null) helper.fail("Missing resource " + path);
        return text;
    }

    private static String readText(String path) {
        try (InputStream in = OreWorldGameTests.class.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception exception) {
            return null;
        }
    }

    private static byte[] readBytes(String path) {
        try (InputStream in = OreWorldGameTests.class.getResourceAsStream(path)) {
            return in == null ? null : in.readAllBytes();
        } catch (Exception exception) {
            return null;
        }
    }

    private static byte[] readOriginalBytes(String relative) {
        try {
            Path path = ROOT.resolve("../" + relative);
            return Files.isRegularFile(path) ? Files.readAllBytes(path) : null;
        } catch (Exception exception) {
            return null;
        }
    }

    private static Item item(String path) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation(path.contains(":") ? path : "hbm:" + path));
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private OreWorldGameTests() { }
}
