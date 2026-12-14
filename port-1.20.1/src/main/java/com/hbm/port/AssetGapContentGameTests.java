package com.hbm.port;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class AssetGapContentGameTests {
    private static final Path ROOT = Files.isDirectory(Path.of("merge")) ? Path.of("") : Path.of("..");

    private static Set<String> audit(String section, String prefix, int count) throws IOException {
        String report = Files.readString(ROOT.resolve("merge/audit_assets/REPORT.md"));
        int start = report.indexOf("\n", report.indexOf("## " + section + "."));
        String rows = report.substring(start, report.indexOf("\n## ", start));
        Set<String> ids = new HashSet<>();
        Pattern.compile("`(\\w+)`").matcher(rows).results().forEach(m -> ids.add(prefix + m.group(1)));
        if (ids.size() != count) throw new IOException("Unexpected audit count for " + section + ": " + ids.size());
        return ids;
    }

    private static ResourceLocation id(String name) {
        return new ResourceLocation(HbmPort.MOD_ID, name);
    }

    @GameTest(template = "empty", batch = "assetGapContent")
    public static void auditLoot(GameTestHelper helper) throws IOException {
        for (String row : audit("2a", "", 22)) {
            String name = row.equals("BALEFIRE") ? "nuke_fstbmb" : row;
            if (name.endsWith("_port")) {
                Block part = BuiltInRegistries.BLOCK.getOptional(id(name.replace("_port", "_part"))).orElseThrow();
                helper.assertTrue(BuiltInRegistries.BLOCK_ENTITY_TYPE.getOptional(id(name)).orElseThrow()
                        .isValid(part.defaultBlockState()) && part.getLootTable().equals(BuiltInLootTables.EMPTY), name);
                continue;
            }
            Block block = BuiltInRegistries.BLOCK.getOptional(id(name)).orElseThrow();
            if (name.startsWith("charge_") || name.startsWith("mine_") || name.startsWith("volcano_")) {
                helper.assertTrue(block.getLootTable().equals(BuiltInLootTables.EMPTY), name);
                continue;
            }
            helper.assertTrue(block.getLootTable().equals(id("blocks/" + name)), name);
            LootTable table = helper.getLevel().getServer().getLootData().getLootTable(block.getLootTable());
            helper.assertTrue(table != LootTable.EMPTY, "Missing loot table for " + name);
            ItemStack tool = new ItemStack(Items.DIAMOND_PICKAXE);
            tool.enchant(Enchantments.BLOCK_FORTUNE, 3);
            LootParams params = new LootParams.Builder(helper.getLevel())
                    .withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                    .withParameter(LootContextParams.TOOL, tool)
                    .withParameter(LootContextParams.BLOCK_STATE, block.defaultBlockState())
                    .create(LootContextParamSets.BLOCK);
            List<ItemStack> drops = table.getRandomItems(params);
            if (name.startsWith("glyphid_base") || name.endsWith("_damaged")) {
                helper.assertTrue(drops.isEmpty(), name + " unexpectedly dropped " + drops);
            } else {
                boolean eggs = name.startsWith("glyphid_spawner");
                ResourceLocation expected = id(eggs ? "egg_glyphid" : name);
                helper.assertTrue(drops.size() == 1 && BuiltInRegistries.ITEM.getKey(drops.get(0).getItem()).equals(expected),
                        name + " expected " + expected + ", got " + drops);
                int count = drops.get(0).getCount();
                helper.assertTrue(eggs ? count >= 4 && count <= 6 : count == 1, name + " count " + count);
            }
        }
        helper.succeed();
    }

    private static JsonObject read(String file) throws IOException {
        return JsonParser.parseString(Files.readString(ROOT.resolve(file))).getAsJsonObject();
    }

    @GameTest(template = "empty", batch = "assetGapContent")
    public static void fragmentCoverage(GameTestHelper helper) throws IOException {
        Set<String> keys = audit("3a", "block.hbm.", 102);
        keys.addAll(audit("3b", "item.hbm.", 25));
        JsonObject current = read("src/main/resources/assets/hbm/lang/en_us.json");
        for (String key : keys) helper.assertTrue(current.has(key) && !current.get(key).getAsString().isBlank(), "Missing key " + key);
        for (String code : List.of("de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn")) {
            JsonObject lang = read("merge/assets2/lang_" + code + ".json");
            helper.assertTrue(lang.keySet().equals(keys), code + " differs from the 102 block and 25 item audit keys");
            for (String key : keys) {
                helper.assertTrue(lang.getAsJsonPrimitive(key).isString() && !lang.get(key).getAsString().isBlank(), code + " " + key);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "assetGapContent")
    public static void originalNames(GameTestHelper helper) throws IOException {
        JsonObject lang = read("merge/assets2/lang_en_us.json");
        Map.of("block.hbm.machine_keyforge", "Locksmith Table",
                "block.hbm.machine_ore_slopper", "Bedrock Ore Processor",
                "block.hbm.machine_solar_boiler", "Solar Tower Boiler",
                "block.hbm.machine_chemical_factory", "Chemical Factory",
                "item.hbm.key_fake", "Counterfeit Key",
                "item.hbm.ingot_mercury", "Drop of Mercury",
                "item.hbm.pellet_rtg", "Plutonium-238 RTG Pellet",
                "item.hbm.gun_b92", "\u00a79B92 Energy Pistol\u00a7r").forEach((key, value) ->
                helper.assertTrue(value.equals(lang.get(key).getAsString()), key));
        helper.succeed();
    }
}
