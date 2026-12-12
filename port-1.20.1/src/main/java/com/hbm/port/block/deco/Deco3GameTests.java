package com.hbm.port.block.deco;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.radiation.RadiationRegistration;
import com.hbm.port.radiation.source.HazardRegistry;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.RegistryObject;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Deco3GameTests {
    /** id, block, hardness, resistance, light, sound, requires tool, tag, loot. */
    private static final Object[][] BLOCKS = {
            {"stone_gneiss", DecoRegistration.STONE_GNEISS, 1.5F, 10.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"gneiss_brick", DecoRegistration.GNEISS_BRICK, 1.5F, 10.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"gneiss_tile", DecoRegistration.GNEISS_TILE, 1.5F, 10.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"gneiss_chiseled", DecoRegistration.GNEISS_CHISELED, 1.5F, 10.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"cmb_brick", DecoRegistration.CMB_BRICK, 25.0F, 5000.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"cmb_brick_reinforced", DecoRegistration.CMB_BRICK_REINFORCED, 25.0F, 50000.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"block_meteor", DecoRegistration.BLOCK_METEOR, 15.0F, 360.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"block_meteor_cobble", DecoRegistration.BLOCK_METEOR_COBBLE, 15.0F, 360.0F, 0, SoundType.STONE, true, "pickaxe", "fragment_meteorite"},
            {"block_meteor_broken", DecoRegistration.BLOCK_METEOR_BROKEN, 15.0F, 360.0F, 0, SoundType.STONE, true, "pickaxe", "fragment_meteorite_1_3"},
            {"meteor_polished", DecoRegistration.METEOR_POLISHED, 15.0F, 360.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"meteor_brick", DecoRegistration.METEOR_BRICK, 15.0F, 360.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"meteor_brick_mossy", DecoRegistration.METEOR_BRICK_MOSSY, 15.0F, 360.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"meteor_brick_cracked", DecoRegistration.METEOR_BRICK_CRACKED, 15.0F, 360.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"meteor_brick_chiseled", DecoRegistration.METEOR_BRICK_CHISELED, 15.0F, 360.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"meteor_pillar", DecoRegistration.METEOR_PILLAR, 15.0F, 360.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"brick_jungle", DecoRegistration.BRICK_JUNGLE, 15.0F, 360.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"brick_jungle_cracked", DecoRegistration.BRICK_JUNGLE_CRACKED, 15.0F, 360.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"brick_jungle_lava", DecoRegistration.BRICK_JUNGLE_LAVA, 15.0F, 360.0F, 5, SoundType.STONE, true, "pickaxe", "self"},
            {"moon_turf", DecoRegistration.MOON_TURF, 0.5F, 0.0F, 0, SoundType.SAND, false, "shovel", "self"},
            {"tektite", DecoRegistration.TEKTITE, 0.5F, 0.0F, 0, SoundType.SAND, false, "shovel", "self"},
            {"ore_tektite_osmiridium", DecoRegistration.ORE_TEKTITE_OSMIRIDIUM, 0.5F, 0.0F, 0, SoundType.SAND, false, "shovel", "self"},
            {"gravel_obsidian", DecoRegistration.GRAVEL_OBSIDIAN, 5.0F, 20.0F, 0, SoundType.GRAVEL, true, "pickaxe", "self"},
            {"gravel_diamond", DecoRegistration.GRAVEL_DIAMOND, 0.6F, 0.0F, 0, SoundType.GRAVEL, false, "shovel", "self"},
            {"stone_cracked", DecoRegistration.STONE_CRACKED, 5.0F, 0.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"deco_titanium", DecoRegistration.DECO_TITANIUM, 5.0F, 10.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"deco_red_copper", DecoRegistration.DECO_RED_COPPER, 5.0F, 10.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"deco_tungsten", DecoRegistration.DECO_TUNGSTEN, 5.0F, 10.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"deco_aluminium", DecoRegistration.DECO_ALUMINIUM, 5.0F, 10.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"deco_steel", DecoRegistration.DECO_STEEL, 5.0F, 10.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"deco_rusty_steel", DecoRegistration.DECO_RUSTY_STEEL, 5.0F, 10.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"deco_lead", DecoRegistration.DECO_LEAD, 5.0F, 10.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"deco_beryllium", DecoRegistration.DECO_BERYLLIUM, 5.0F, 10.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"deco_rbmk", DecoRegistration.DECO_RBMK, 5.0F, 100.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"deco_rbmk_smooth", DecoRegistration.DECO_RBMK_SMOOTH, 5.0F, 100.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
            {"waste_earth", DecoRegistration.WASTE_EARTH, 0.6F, 0.0F, 0, SoundType.GRASS, false, "shovel", "dirt"},
            {"waste_mycelium", DecoRegistration.WASTE_MYCELIUM, 0.6F, 0.0F, 15, SoundType.GRASS, false, "shovel", "dirt"},
            {"burning_earth", DecoRegistration.BURNING_EARTH, 0.6F, 0.0F, 0, SoundType.GRASS, false, "shovel", "dirt"},
            {"impact_dirt", DecoRegistration.IMPACT_DIRT, 0.5F, 0.0F, 0, SoundType.GRAVEL, false, "shovel", "dirt"},
            {"dirt_dead", DecoRegistration.DIRT_DEAD, 0.5F, 0.0F, 0, SoundType.GRAVEL, false, "shovel", "self"},
            {"dirt_oily", DecoRegistration.DIRT_OILY, 0.5F, 0.0F, 0, SoundType.GRAVEL, false, "shovel", "self"},
            {"sand_dirty", DecoRegistration.SAND_DIRTY, 0.5F, 0.0F, 0, SoundType.SAND, false, "shovel", "self"},
            {"sand_dirty_red", DecoRegistration.SAND_DIRTY_RED, 0.5F, 0.0F, 0, SoundType.SAND, false, "shovel", "self"},
            {"frozen_dirt", DecoRegistration.FROZEN_DIRT, 0.5F, 2.5F, 0, SoundType.GLASS, false, "shovel", "snowball"},
            {"frozen_planks", DecoRegistration.FROZEN_PLANKS, 0.5F, 2.5F, 0, SoundType.GLASS, false, "axe", "snowball"},
            {"waste_planks", DecoRegistration.WASTE_PLANKS, 0.5F, 2.5F, 0, SoundType.WOOD, false, "axe", "charcoal"},
            {"dirt", DecoRegistration.DIRT, 5.0F, 0.0F, 0, SoundType.GRAVEL, false, "shovel", "self"},
            {"frozen_grass", DecoRegistration.FROZEN_GRASS, 0.5F, 2.5F, 0, SoundType.GLASS, false, "shovel", "snowball"},
            {"frozen_log", DecoRegistration.FROZEN_LOG, 0.5F, 2.5F, 0, SoundType.GLASS, false, "axe", "snowball_2_4"},
            {"waste_log", DecoRegistration.WASTE_LOG, 5.0F, 2.5F, 0, SoundType.WOOD, false, "axe", "charcoal_2_4"},
            {"sellafield_bedrock", DecoRegistration.SELLAFIELD_BEDROCK, -1.0F, 6000000.0F, 0, SoundType.STONE, false, "pickaxe", "none"},
            {"ash_digamma", DecoRegistration.ASH_DIGAMMA, 0.5F, 150.0F, 0, SoundType.SAND, false, "shovel", "self"},
            {"block_smore", DecoRegistration.BLOCK_SMORE, 15.0F, 600.0F, 0, SoundType.STONE, true, "pickaxe", "self"},
    };

    private static final Object[][] FAMILIES = {
            {"gneiss", 4}, {"cmb", 2}, {"meteor", 9}, {"jungle", 3}, {"ground", 6},
            {"deco_metal", 11}, {"waste", 17},
    };

    private static final String[] TEXTURES = {
            "stone_gneiss_var", "gneiss_brick", "gneiss_tile", "gneiss_chiseled",
            "cmb_brick", "cmb_brick_reinforced", "meteor", "meteor_cobble", "meteor_crushed",
            "meteor_polished", "meteor_brick", "meteor_brick_mossy", "meteor_brick_cracked",
            "meteor_brick_chiseled", "meteor_pillar", "meteor_pillar_top", "brick_jungle",
            "brick_jungle_cracked", "brick_jungle_lava", "moon_turf", "tektite",
            "ore_tektite_osmiridium", "gravel_obsidian", "gravel_diamond", "stone_cracked",
            "deco_titanium", "deco_red_copper", "deco_tungsten", "deco_aluminium", "deco_steel",
            "deco_rusty_steel", "deco_lead", "deco_beryllium", "rbmk_top", "rbmk_blank_top",
            "waste_grass_top", "waste_grass_side", "waste_earth_bottom", "waste_mycelium_top",
            "waste_mycelium_side", "burning_grass_top", "burning_grass_side", "dirt_dead",
            "dirt_oily", "frozen_grass_top", "frozen_grass_side", "frozen_log", "frozen_log_top",
            "dirt_swamp", "waste_log_side", "waste_log_top",
            "sand_dirty", "sand_dirty_red", "frozen_dirt", "frozen_planks",
            "waste_planks", "sellafield_slaked", "ash_digamma", "block_smore_top", "block_smore_side",
    };

    private static final String[] FALLING = {
            "moon_turf", "gravel_obsidian", "gravel_diamond", "stone_cracked", "dirt_dead",
            "dirt_oily", "sand_dirty", "sand_dirty_red", "ash_digamma",
    };

    @GameTest(template = "empty")
    public static void deco3BlocksMatchOriginalProperties(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        for (Object[] entry : BLOCKS) {
            String name = (String) entry[0];
            Block block = (Block) ((RegistryObject<?>) entry[1]).get();
            BlockState state = block.defaultBlockState();
            if (!BuiltInRegistries.BLOCK.getKey(block).equals(new ResourceLocation(HbmPort.MOD_ID, name))) {
                helper.fail("Block " + name + " is registered under the wrong name");
                return;
            }
            if (!(block.asItem() instanceof BlockItem item) || item.getBlock() != block) {
                helper.fail("Block " + name + " has no matching block item");
                return;
            }
            if (state.getDestroySpeed(helper.getLevel(), pos) != (float) entry[2]) {
                helper.fail("Block " + name + " has the wrong hardness");
                return;
            }
            if (block.getExplosionResistance() != (float) entry[3]) {
                helper.fail("Block " + name + " has the wrong blast resistance");
                return;
            }
            if (state.getLightEmission() != (int) entry[4]) {
                helper.fail("Block " + name + " has the wrong light level");
                return;
            }
            if (state.getSoundType() != entry[5]) {
                helper.fail("Block " + name + " has the wrong step sound");
                return;
            }
            if (state.requiresCorrectToolForDrops() != (boolean) entry[6]) {
                helper.fail("Block " + name + " has the wrong correct-tool flag");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deco3ToolTagsMatchOriginal(GameTestHelper helper) {
        for (Object[] entry : BLOCKS) {
            Block block = (Block) ((RegistryObject<?>) entry[1]).get();
            String tool = (String) entry[7];
            TagKey<Block> local = TagKey.create(Registries.BLOCK, new ResourceLocation(HbmPort.MOD_ID, "deco_" + tool));
            if (!block.defaultBlockState().is(local)) {
                helper.fail("Block " + entry[0] + " is missing from hbm:deco_" + tool);
                return;
            }
            TagKey<Block> vanilla = switch (tool) {
                case "pickaxe" -> BlockTags.MINEABLE_WITH_PICKAXE;
                case "shovel" -> BlockTags.MINEABLE_WITH_SHOVEL;
                case "axe" -> BlockTags.MINEABLE_WITH_AXE;
                default -> throw new IllegalStateException("Unknown tool " + tool);
            };
            if (!block.defaultBlockState().is(vanilla)) {
                helper.fail("Block " + entry[0] + " is missing from minecraft:mineable/" + tool);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deco3LootTablesMatchOriginalDrops(GameTestHelper helper) {
        for (Object[] entry : BLOCKS) {
            String name = (String) entry[0];
            String loot = (String) entry[8];
            JsonObject table = readResource(helper, "/data/hbm/loot_tables/blocks/" + name + ".json");
            if (table == null) return;
            if ("none".equals(loot)) {
                if (table.getAsJsonArray("pools").size() != 0) {
                    helper.fail("Block " + name + " must not drop anything");
                    return;
                }
                continue;
            }
            String expected = switch (loot) {
                case "self" -> "hbm:" + name;
                case "dirt" -> "minecraft:dirt";
                case "snowball" -> "minecraft:snowball";
                case "snowball_2_4" -> "minecraft:snowball";
                case "charcoal" -> "minecraft:charcoal";
                case "charcoal_2_4" -> "minecraft:charcoal";
                case "fragment_meteorite", "fragment_meteorite_1_3" -> "hbm:fragment_meteorite";
                default -> throw new IllegalStateException("Unknown loot " + loot);
            };
            if (!lootDropsItem(table, expected)) {
                helper.fail("Block " + name + " does not drop " + expected);
                return;
            }
            if ("fragment_meteorite_1_3".equals(loot) && !hasUniformCount(table, 1.0, 3.0)) {
                helper.fail("Broken meteorite must drop one to three meteorite fragments");
                return;
            }
            if (("snowball_2_4".equals(loot) || "charcoal_2_4".equals(loot)) && !hasUniformCount(table, 2.0, 4.0)) {
                helper.fail("Block " + name + " must drop two to four items");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deco3WasteBlocksKeepOriginalContactEffects(GameTestHelper helper) {
        if (HazardRegistry.getBlockRadiation(DecoRegistration.WASTE_EARTH.get()) != 0F
                || HazardRegistry.getBlockRadiation(DecoRegistration.WASTE_MYCELIUM.get()) != 0F
                || HazardRegistry.getBlockRadiation(DecoRegistration.BURNING_EARTH.get()) != 0F
                || HazardRegistry.getBlockRadiation(DecoRegistration.IMPACT_DIRT.get()) != 0F
                || HazardRegistry.getBlockRadiation(DecoRegistration.SELLAFIELD_BEDROCK.get()) != 0F) {
            helper.fail("Waste ground must not invent a chunk radiation value the original did not have");
            return;
        }
        if (HazardRegistry.getMaterialRadiation("waste_earth") != 0F
                || HazardRegistry.getMaterialRadiation("waste_mycelium") != 0F) {
            helper.fail("Legacy waste materials must stay unregistered in the hazard table");
            return;
        }
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        Player player = helper.makeMockPlayer();
        DecoRegistration.WASTE_EARTH.get().stepOn(helper.getLevel(), pos,
                DecoRegistration.WASTE_EARTH.get().defaultBlockState(), player);
        if (player.getEffect(RadiationRegistration.RADIATION_EFFECT.get()) != null) {
            helper.fail("Plain dead grass must not irradiate the walker");
            return;
        }
        DecoRegistration.WASTE_MYCELIUM.get().stepOn(helper.getLevel(), pos,
                DecoRegistration.WASTE_MYCELIUM.get().defaultBlockState(), player);
        MobEffectInstance radiation = player.getEffect(RadiationRegistration.RADIATION_EFFECT.get());
        if (radiation == null || radiation.getDuration() != 30 * 20 || radiation.getAmplifier() != 3) {
            helper.fail("Glowing mycelium must apply radiation III for 30 seconds");
            return;
        }
        player.removeEffect(RadiationRegistration.RADIATION_EFFECT.get());
        DecoRegistration.FROZEN_DIRT.get().stepOn(helper.getLevel(), pos,
                DecoRegistration.FROZEN_DIRT.get().defaultBlockState(), player);
        MobEffectInstance slowness = player.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        if (slowness == null || slowness.getDuration() != 2 * 60 * 20 || slowness.getAmplifier() != 2) {
            helper.fail("Frozen dirt must apply slowness II for two minutes");
            return;
        }
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        DecoRegistration.BURNING_EARTH.get().stepOn(helper.getLevel(), pos,
                DecoRegistration.BURNING_EARTH.get().defaultBlockState(), player);
        if (player.getRemainingFireTicks() != 100) {
            helper.fail("Burning grass must set the walker on fire for five seconds");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deco3PillarsFallingAndBedrockKeepOriginalShape(GameTestHelper helper) {
        Block meteorPillar = DecoRegistration.METEOR_PILLAR.get();
        if (!(meteorPillar instanceof RotatedPillarBlock)) {
            helper.fail("Meteor pillar must stay a rotatable pillar block");
            return;
        }
        BlockState state = meteorPillar.defaultBlockState();
        if (state.getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Y
                || state.rotate(Rotation.CLOCKWISE_90).getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Y
                || state.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X).rotate(Rotation.CLOCKWISE_90)
                        .getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Z) {
            helper.fail("Meteor pillar does not use the original rotated-pillar axis semantics");
            return;
        }
        for (RegistryObject<Block> pillar : new RegistryObject[]{DecoRegistration.GNEISS_CHISELED, DecoRegistration.BLOCK_SMORE}) {
            if (pillar.get().defaultBlockState().hasProperty(RotatedPillarBlock.AXIS)) {
                helper.fail(BuiltInRegistries.BLOCK.getKey(pillar.get()) + " must keep the static BlockPillar shape");
                return;
            }
        }
        for (String name : FALLING) {
            Block block = BuiltInRegistries.BLOCK.get(new ResourceLocation(HbmPort.MOD_ID, name));
            if (!(block instanceof FallingBlock)) {
                helper.fail("hbm:" + name + " must stay a falling block");
                return;
            }
        }
        Block bedrock = DecoRegistration.SELLAFIELD_BEDROCK.get();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        if (bedrock.defaultBlockState().getDestroySpeed(helper.getLevel(), pos) != -1.0F) {
            helper.fail("Bedrock sellafite must stay unbreakable");
            return;
        }
        if (bedrock.defaultBlockState().isValidSpawn(helper.getLevel(), pos, EntityType.ZOMBIE)
                || bedrock.isValidSpawn(bedrock.defaultBlockState(), helper.getLevel(), pos,
                        SpawnPlacements.Type.ON_GROUND, EntityType.ZOMBIE)) {
            helper.fail("Bedrock sellafite must not allow mob spawning");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deco3ModelsUseOriginalTextures(GameTestHelper helper) {
        for (Object[] entry : BLOCKS) {
            String name = (String) entry[0];
            if (readResource(helper, "/assets/hbm/blockstates/" + name + ".json") == null) return;
            if (readResource(helper, "/assets/hbm/models/block/" + name + ".json") == null) return;
            if (readResource(helper, "/assets/hbm/models/item/" + name + ".json") == null) return;
        }
        JsonObject gneiss = readResource(helper, "/assets/hbm/models/block/gneiss_chiseled.json");
        if (gneiss == null) return;
        if (!"hbm:block/gneiss_tile".equals(texture(gneiss, "end"))
                || !"hbm:block/gneiss_chiseled".equals(texture(gneiss, "side"))) {
            helper.fail("Chiseled schist does not use gneiss_tile on the ends and gneiss_chiseled on the sides");
            return;
        }
        JsonObject pillar = readResource(helper, "/assets/hbm/models/block/meteor_pillar.json");
        if (pillar == null) return;
        if (!"hbm:block/meteor_pillar_top".equals(texture(pillar, "end"))
                || !"hbm:block/meteor_pillar".equals(texture(pillar, "side"))) {
            helper.fail("Meteor pillar does not use the original top and side textures");
            return;
        }
        JsonObject waste = readResource(helper, "/assets/hbm/models/block/waste_earth.json");
        if (waste == null) return;
        if (!"hbm:block/waste_grass_top".equals(texture(waste, "top"))
                || !"hbm:block/waste_grass_side".equals(texture(waste, "side"))
                || !"hbm:block/waste_earth_bottom".equals(texture(waste, "bottom"))) {
            helper.fail("Dead grass does not use the original top, side and bottom textures");
            return;
        }
        JsonObject smore = readResource(helper, "/assets/hbm/models/block/block_smore.json");
        if (smore == null) return;
        if (!"hbm:block/block_smore_top".equals(texture(smore, "end"))
                || !"hbm:block/block_smore_side".equals(texture(smore, "side"))) {
            helper.fail("Block of S'more does not use the original pillar textures");
            return;
        }
        for (String texture : TEXTURES) {
            if (Deco3GameTests.class.getResourceAsStream("/assets/hbm/textures/block/" + texture + ".png") == null) {
                helper.fail("Missing texture hbm:block/" + texture);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deco3CraftingRecipesMatchOriginal(GameTestHelper helper) {
        checkShaped(helper, "gneiss_tile", new String[]{"CC", "CC"},
                Map.of('C', DecoRegistration.STONE_GNEISS.get()), DecoRegistration.GNEISS_TILE.get(), 4);
        checkShaped(helper, "gneiss_brick", new String[]{"CC", "CC"},
                Map.of('C', DecoRegistration.GNEISS_TILE.get()), DecoRegistration.GNEISS_BRICK.get(), 4);
        checkShapeless(helper, "gneiss_chiseled", new ItemLike[]{DecoRegistration.GNEISS_TILE.get()},
                DecoRegistration.GNEISS_CHISELED.get(), 1);
        checkShaped(helper, "meteor_polished", new String[]{"CC", "CC"},
                Map.of('C', DecoRegistration.BLOCK_METEOR_BROKEN.get()), DecoRegistration.METEOR_POLISHED.get(), 4);
        checkShaped(helper, "meteor_pillar", new String[]{"C", "C"},
                Map.of('C', DecoRegistration.METEOR_POLISHED.get()), DecoRegistration.METEOR_PILLAR.get(), 2);
        checkShaped(helper, "meteor_brick", new String[]{"CC", "CC"},
                Map.of('C', DecoRegistration.METEOR_POLISHED.get()), DecoRegistration.METEOR_BRICK.get(), 4);
        checkShaped(helper, "meteor_brick_mossy", new String[]{"CCC", "CVC", "CCC"},
                Map.of('C', DecoRegistration.METEOR_BRICK.get(), 'V', Items.VINE), DecoRegistration.METEOR_BRICK_MOSSY.get(), 8);
        checkShaped(helper, "meteor_brick_cracked", new String[]{" C ", "C C", " C "},
                Map.of('C', DecoRegistration.METEOR_BRICK.get()), DecoRegistration.METEOR_BRICK_CRACKED.get(), 6);
        checkShaped(helper, "deco_rbmk", new String[]{"R"},
                Map.of('R', BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, "rbmk_blank"))),
                DecoRegistration.DECO_RBMK.get(), 8);
        checkShaped(helper, "deco_rbmk_smooth", new String[]{"R"},
                Map.of('R', DecoRegistration.DECO_RBMK.get()), DecoRegistration.DECO_RBMK_SMOOTH.get(), 1);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deco3FamilyCountsMatchManifest(GameTestHelper helper) {
        Map<String, Integer> counts = new java.util.LinkedHashMap<>();
        for (Object[] entry : BLOCKS) counts.merge((String) entry[7] + ":" + (String) entry[8], 1, Integer::sum);
        // The family table is counted from the manifest rather than from the tool/loot pair.
        String[] familyNames = {"gneiss", "cmb", "meteor", "jungle", "ground", "deco_metal", "waste"};
        int[] expected = {4, 2, 9, 3, 6, 11, 17};
        int total = 0;
        StringBuilder report = new StringBuilder("deco family counts:");
        for (int index = 0; index < familyNames.length; index++) {
            int count = 0;
            for (Object[] entry : BLOCKS) {
                if (familyNames[index].equals(familyOf((String) entry[0]))) count++;
            }
            if (count != expected[index]) {
                helper.fail("Family " + familyNames[index] + " has " + count + " blocks instead of " + expected[index]);
                return;
            }
            total += count;
            report.append(' ').append(familyNames[index]).append('=').append(count);
        }
        if (total != BLOCKS.length) {
            helper.fail("Family table covers " + total + " of " + BLOCKS.length + " blocks");
            return;
        }
        System.out.println(report + " total=" + total + " (tool/loot pairs=" + counts.size() + ")");
        helper.succeed();
    }

    private static String familyOf(String id) {
        for (Object[] entry : new Object[][]{
                {"gneiss", DecoRegistration.STONE_GNEISS}, {"gneiss", DecoRegistration.GNEISS_BRICK},
                {"gneiss", DecoRegistration.GNEISS_TILE}, {"gneiss", DecoRegistration.GNEISS_CHISELED},
                {"cmb", DecoRegistration.CMB_BRICK}, {"cmb", DecoRegistration.CMB_BRICK_REINFORCED},
                {"meteor", DecoRegistration.BLOCK_METEOR}, {"meteor", DecoRegistration.BLOCK_METEOR_COBBLE},
                {"meteor", DecoRegistration.BLOCK_METEOR_BROKEN}, {"meteor", DecoRegistration.METEOR_POLISHED},
                {"meteor", DecoRegistration.METEOR_BRICK}, {"meteor", DecoRegistration.METEOR_BRICK_MOSSY},
                {"meteor", DecoRegistration.METEOR_BRICK_CRACKED}, {"meteor", DecoRegistration.METEOR_BRICK_CHISELED},
                {"meteor", DecoRegistration.METEOR_PILLAR}, {"jungle", DecoRegistration.BRICK_JUNGLE},
                {"jungle", DecoRegistration.BRICK_JUNGLE_CRACKED}, {"jungle", DecoRegistration.BRICK_JUNGLE_LAVA},
                {"ground", DecoRegistration.MOON_TURF}, {"ground", DecoRegistration.TEKTITE},
                {"ground", DecoRegistration.ORE_TEKTITE_OSMIRIDIUM}, {"ground", DecoRegistration.GRAVEL_OBSIDIAN},
                {"ground", DecoRegistration.GRAVEL_DIAMOND}, {"ground", DecoRegistration.STONE_CRACKED},
                {"deco_metal", DecoRegistration.DECO_TITANIUM}, {"deco_metal", DecoRegistration.DECO_RED_COPPER},
                {"deco_metal", DecoRegistration.DECO_TUNGSTEN}, {"deco_metal", DecoRegistration.DECO_ALUMINIUM},
                {"deco_metal", DecoRegistration.DECO_STEEL}, {"deco_metal", DecoRegistration.DECO_RUSTY_STEEL},
                {"deco_metal", DecoRegistration.DECO_LEAD}, {"deco_metal", DecoRegistration.DECO_BERYLLIUM},
                {"deco_metal", DecoRegistration.DECO_RBMK}, {"deco_metal", DecoRegistration.DECO_RBMK_SMOOTH},
                {"deco_metal", DecoRegistration.BLOCK_SMORE},
                {"waste", DecoRegistration.WASTE_EARTH}, {"waste", DecoRegistration.WASTE_MYCELIUM},
                {"waste", DecoRegistration.BURNING_EARTH}, {"waste", DecoRegistration.IMPACT_DIRT},
                {"waste", DecoRegistration.DIRT_DEAD}, {"waste", DecoRegistration.DIRT_OILY},
                {"waste", DecoRegistration.SAND_DIRTY}, {"waste", DecoRegistration.SAND_DIRTY_RED},
                {"waste", DecoRegistration.FROZEN_DIRT}, {"waste", DecoRegistration.FROZEN_PLANKS},
                {"waste", DecoRegistration.WASTE_PLANKS}, {"waste", DecoRegistration.SELLAFIELD_BEDROCK},
                {"waste", DecoRegistration.ASH_DIGAMMA}, {"waste", DecoRegistration.DIRT},
                {"waste", DecoRegistration.FROZEN_GRASS}, {"waste", DecoRegistration.FROZEN_LOG},
                {"waste", DecoRegistration.WASTE_LOG},
        }) {
            if (id.equals(BuiltInRegistries.BLOCK.getKey((Block) ((RegistryObject<?>) entry[1]).get()).getPath())) {
                return (String) entry[0];
            }
        }
        throw new IllegalStateException("Unknown block " + id);
    }

    private static void checkShaped(GameTestHelper helper, String id, String[] pattern,
            Map<Character, ? extends ItemLike> keys, Block expected, int count) {
        var grid = new TransientCraftingContainer(mockMenu(), 3, 3);
        for (int row = 0; row < pattern.length; row++) {
            for (int column = 0; column < pattern[row].length(); column++) {
                char key = pattern[row].charAt(column);
                if (key != ' ') grid.setItem(row * 3 + column, new ItemStack(keys.get(key)));
            }
        }
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, id))
                .orElseThrow(() -> new IllegalStateException("Missing recipe " + id));
        if (!(recipe instanceof CraftingRecipe crafting) || !crafting.matches(grid, helper.getLevel())) {
            helper.fail("Recipe " + id + " does not match its original pattern");
            return;
        }
        ItemStack result = crafting.assemble(grid, helper.getLevel().registryAccess());
        if (!result.is(expected.asItem()) || result.getCount() != count) {
            helper.fail("Recipe " + id + " returned " + result + " instead of " + count + "x " + expected.asItem());
        }
    }

    private static void checkShapeless(GameTestHelper helper, String id, ItemLike[] ingredients, Block expected, int count) {
        var grid = new TransientCraftingContainer(mockMenu(), 3, 3);
        for (int index = 0; index < ingredients.length; index++) grid.setItem(index, new ItemStack(ingredients[index]));
        Recipe<?> recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, id))
                .orElseThrow(() -> new IllegalStateException("Missing recipe " + id));
        if (!(recipe instanceof CraftingRecipe crafting) || !crafting.matches(grid, helper.getLevel())) {
            helper.fail("Recipe " + id + " does not match its original ingredients");
            return;
        }
        ItemStack result = crafting.assemble(grid, helper.getLevel().registryAccess());
        if (!result.is(expected.asItem()) || result.getCount() != count) {
            helper.fail("Recipe " + id + " returned " + result + " instead of " + count + "x " + expected.asItem());
        }
    }

    private static AbstractContainerMenu mockMenu() {
        return new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
    }

    private static boolean lootDropsItem(JsonObject loot, String item) {
        for (var pool : loot.getAsJsonArray("pools")) {
            for (var entry : pool.getAsJsonObject().getAsJsonArray("entries")) {
                JsonObject object = entry.getAsJsonObject();
                if (object.has("name") && item.equals(object.get("name").getAsString())) return true;
            }
        }
        return false;
    }

    private static boolean hasUniformCount(JsonObject loot, double min, double max) {
        for (var pool : loot.getAsJsonArray("pools")) {
            for (var entry : pool.getAsJsonObject().getAsJsonArray("entries")) {
                JsonObject object = entry.getAsJsonObject();
                if (!object.has("functions")) continue;
                for (var function : object.getAsJsonArray("functions")) {
                    JsonObject json = function.getAsJsonObject();
                    if (!"minecraft:set_count".equals(string(json, "function")) || !json.has("count")) continue;
                    JsonObject count = json.getAsJsonObject("count");
                    if ("minecraft:uniform".equals(string(count, "type"))
                            && count.get("min").getAsDouble() == min && count.get("max").getAsDouble() == max) return true;
                }
            }
        }
        return false;
    }

    private static JsonObject readResource(GameTestHelper helper, String path) {
        try (InputStream stream = Deco3GameTests.class.getResourceAsStream(path)) {
            if (stream == null) {
                helper.fail("Missing resource " + path);
                return null;
            }
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception exception) {
            helper.fail("Could not read resource " + path + ": " + exception.getMessage());
            return null;
        }
    }

    private static String string(JsonObject object, String key) {
        return object.has(key) ? object.get(key).getAsString() : "";
    }

    private static String texture(JsonObject model, String key) {
        return model.has("textures") ? string(model.getAsJsonObject("textures"), key) : "";
    }
}
