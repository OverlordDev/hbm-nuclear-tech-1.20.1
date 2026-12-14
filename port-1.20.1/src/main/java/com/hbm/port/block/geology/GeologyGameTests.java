package com.hbm.port.block.geology;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.block.depth.DepthDepositConfig;
import com.hbm.port.block.depth.DepthRegistration;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class GeologyGameTests {
    private static final List<String> SURFACE = List.of("cluster_aluminium", "cluster_copper", "cluster_iron", "cluster_titanium");
    private static final List<String> DEEP = List.of("cluster_depth_iron", "cluster_depth_titanium", "cluster_depth_tungsten");
    private static final List<String> MASONRY = List.of("depth_brick", "depth_dnt", "depth_nether_brick", "depth_nether_tiles", "depth_tiles");
    private static final String TREASURE = "block_meteor_treasure";
    private static final List<String> ALL = List.of(SURFACE, DEEP, MASONRY, List.of(TREASURE)).stream().flatMap(List::stream).toList();

    private static ResourceLocation id(String name) {
        return new ResourceLocation(HbmPort.MOD_ID, name);
    }

    private static Block block(String name) {
        return BuiltInRegistries.BLOCK.get(id(name));
    }

    private static JsonObject json(String path) {
        try (var stream = GeologyGameTests.class.getResourceAsStream(path + ".json")) {
            if (stream == null) throw new IllegalStateException(path);
            return JsonParser.parseString(new String(stream.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException ex) {
            throw new IllegalStateException(path, ex);
        }
    }

    @GameTest(template = "empty")
    public static void geologyRegistrationAndTag(GameTestHelper h) {
        var tag = TagKey.create(Registries.BLOCK, id("geology_mineable"));
        for (String name : ALL) {
            h.assertTrue(BuiltInRegistries.ITEM.get(id(name)) instanceof BlockItem item && item.getBlock() == block(name)
                    && block(name).defaultBlockState().is(tag), name);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void geologyStrengthAndTools(GameTestHelper h) {
        var player = h.makeMockPlayer();
        for (String name : ALL) {
            boolean deep = DEEP.contains(name) || MASONRY.contains(name);
            var state = block(name).defaultBlockState();
            int hardness = deep ? -1 : name.equals(TREASURE) ? 15 : 5;
            int resistance = name.equals("depth_dnt") ? 60000 : deep ? 10 : name.equals(TREASURE) ? 360 : 15;
            h.assertTrue(state.getDestroySpeed(h.getLevel(), BlockPos.ZERO) == hardness
                    && block(name).getExplosionResistance() == resistance && block(name).getSoundType(state) == SoundType.STONE
                    && state.requiresCorrectToolForDrops() != deep, name);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            if (!deep) h.assertTrue(!state.canHarvestBlock(h.getLevel(), BlockPos.ZERO, player), name + " bare hand");
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
            if (deep) h.assertTrue(state.getDestroyProgress(player, h.getLevel(), BlockPos.ZERO) == 0, name);
            else h.assertTrue(state.canHarvestBlock(h.getLevel(), BlockPos.ZERO, player), name + " pickaxe");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void geologyModelsResolveOriginalTextures(GameTestHelper h) {
        for (String name : ALL) {
            String texture = name.equals(TREASURE) ? "meteor_treasure" : name;
            String root = "/assets/hbm/";
            String model = "hbm:block/" + name;
            h.assertTrue(model.equals(json(root + "blockstates/" + name).getAsJsonObject("variants").getAsJsonObject("").get("model").getAsString())
                    && model.equals(json(root + "models/item/" + name).get("parent").getAsString())
                    && ("hbm:block/" + texture).equals(json(root + "models/block/" + name).getAsJsonObject("textures").get("all").getAsString())
                    && GeologyGameTests.class.getResource(root + "textures/block/" + texture + ".png") != null, name);
        }
        h.succeed();
    }

    private static ItemStack fortune() {
        var tool = new ItemStack(Items.IRON_PICKAXE);
        tool.enchant(Enchantments.BLOCK_FORTUNE, 3);
        return tool;
    }

    private static int checkDrop(GameTestHelper h, String name, ItemStack tool, String expected, int max) {
        var drops = Block.getDrops(block(name).defaultBlockState(), h.getLevel(), BlockPos.ZERO, null, null, tool);
        h.assertTrue(drops.size() == 1 && drops.get(0).is(BuiltInRegistries.ITEM.get(id(expected)))
                && drops.get(0).getCount() >= 1 && drops.get(0).getCount() <= max, name + " dropped " + drops);
        return drops.get(0).getCount();
    }

    @GameTest(template = "empty")
    public static void ordinaryClustersIgnoreFortune(GameTestHelper h) {
        for (String name : SURFACE) {
            String crystal = name.replace("cluster_", "crystal_");
            checkDrop(h, name, new ItemStack(Items.IRON_PICKAXE), crystal, 1);
            for (int i = 0; i < 32; i++) checkDrop(h, name, fortune(), crystal, 1);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void depthClustersUseOreFortune(GameTestHelper h) {
        for (String name : DEEP) {
            String crystal = name.replace("cluster_depth_", "crystal_");
            checkDrop(h, name, new ItemStack(Items.IRON_PICKAXE), crystal, 1);
            var functions = json("/data/hbm/loot_tables/blocks/" + name).getAsJsonArray("pools").get(0).getAsJsonObject()
                    .getAsJsonArray("entries").get(0).getAsJsonObject().getAsJsonArray("children").get(1).getAsJsonObject().getAsJsonArray("functions");
            h.assertTrue("minecraft:ore_drops".equals(functions.get(0).getAsJsonObject().get("formula").getAsString()), name);
            for (int i = 0; i < 64; i++) checkDrop(h, name, fortune(), crystal, 4);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void depthMasonryDropsItself(GameTestHelper h) {
        for (String name : MASONRY) checkDrop(h, name, fortune(), name, 1);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void geologySilkTouch(GameTestHelper h) {
        var silk = new ItemStack(Items.IRON_PICKAXE);
        silk.enchant(Enchantments.SILK_TOUCH, 1);
        for (String name : ALL) checkDrop(h, name, silk, name, 1);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void meteorTreasurePool(GameTestHelper h) {
        var names = List.of("cobalt_pickaxe", "ingot_zirconium", "ingot_niobium", "ingot_cobalt", "ingot_boron",
                "ingot_starmetal", "crystal_gold", "circuit_vacuum_tube", "circuit_chip", "definitelyfood", "crate_can",
                "pill_herbal", "serum", "heart_piece", "scrumpy", "launch_code_piece", "egg_glyphid", "gem_alexandrite", "blueprint_folder_discover");
        int[] weights = {10, 10, 10, 10, 10, 5, 10, 10, 10, 25, 10, 10, 5, 5, 5, 5, 5, 1, 1};
        int[] min = {1, 1, 1, 1, 1, 1, 1, 4, 2, 16, 1, 1, 1, 1, 1, 1, 1, 1, 1};
        int[] max = {1, 16, 16, 16, 16, 1, 4, 8, 4, 32, 3, 2, 1, 1, 1, 1, 1, 1, 1};
        var pool = json("/data/hbm/loot_tables/blocks/" + TREASURE).getAsJsonArray("pools").get(1).getAsJsonObject();
        var entries = pool.getAsJsonArray("entries");
        h.assertTrue(entries.size() == names.size() && pool.getAsJsonObject("rolls").get("min").getAsInt() == 1
                && pool.getAsJsonObject("rolls").get("max").getAsInt() == 3, TREASURE);
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.get(i).getAsJsonObject();
            var key = id(names.get(i));
            h.assertTrue(BuiltInRegistries.ITEM.containsKey(key) && key.toString().equals(entry.get("name").getAsString())
                    && entry.get("weight").getAsInt() == weights[i], key.toString());
            if (max[i] == 1) h.assertTrue(!entry.has("functions"), names.get(i));
            else {
                var count = entry.getAsJsonArray("functions").get(0).getAsJsonObject().getAsJsonObject("count");
                h.assertTrue(count.get("min").getAsInt() == min[i] && count.get("max").getAsInt() == max[i], names.get(i));
            }
        }
        for (int i = 0; i < 128; i++) {
            var drops = Block.getDrops(block(TREASURE).defaultBlockState(), h.getLevel(), BlockPos.ZERO, null, null, fortune());
            h.assertTrue(drops.size() >= 1 && drops.size() <= 3, drops.toString());
            for (var stack : drops) {
                int k = names.indexOf(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
                h.assertTrue(k >= 0 && stack.getCount() >= min[k] && stack.getCount() <= max[k], stack.toString());
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void geologyDepthDeposits(GameTestHelper h) {
        var registry = h.getLevel().registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        for (String name : DEEP) {
            var feature = registry.get(id(name)).feature().value();
            var placement = json("/data/hbm/worldgen/placed_feature/" + name).getAsJsonArray("placement");
            var height = placement.get(3).getAsJsonObject().getAsJsonObject("height");
            h.assertTrue(feature.feature() == DepthRegistration.FEATURE && feature.config() instanceof DepthDepositConfig c
                    && c.ore() == block(name) && c.filler() == DepthRegistration.STONE_DEPTH.get() && c.target() == Blocks.STONE
                    && c.size() == 5 && c.fill() == 0.6 && height.getAsJsonObject("min_inclusive").get("absolute").getAsInt() == 0
                    && height.getAsJsonObject("max_inclusive").get("absolute").getAsInt() == 2
                    && placement.get(0).getAsJsonObject().get("chance").getAsInt() == (name.endsWith("iron") ? 24 : 32), name);
        }
        h.succeed();
    }
}
