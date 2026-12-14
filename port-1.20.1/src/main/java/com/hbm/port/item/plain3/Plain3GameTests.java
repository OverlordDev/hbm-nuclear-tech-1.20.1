package com.hbm.port.item.plain3;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Plain3GameTests {
    @GameTest(template = "empty", batch = "plain3")
    public static void plain3ItemsAndAssets(GameTestHelper helper) throws IOException {
        var entries = Plain3Items.ITEMS.getEntries();
        helper.assertTrue(entries.size() == 12, "Expected 12 plain3 items, got " + entries.size());
        for (var entry : entries) {
            String id = entry.getId().getPath();
            Item item = entry.get();
            helper.assertTrue(item.getClass() == Item.class && BuiltInRegistries.ITEM.get(entry.getId()) == item, id);
            helper.assertTrue(item.getDefaultInstance().getMaxStackSize() == (id.equals("coal_eternal") ? 1 : 64), id);
            String texture = switch (id) {
                case "disperser_canister_empty" -> "disperser_canister";
                case "glyphid_gland_empty" -> "glyphid_gland";
                default -> id;
            };
            try (var reader = new InputStreamReader(asset("models/item/" + id + ".json"), StandardCharsets.UTF_8)) {
                JsonObject model = JsonParser.parseReader(reader).getAsJsonObject();
                helper.assertTrue(model.get("parent").getAsString().equals("item/generated"), id);
                String layer = model.getAsJsonObject("textures").get("layer0").getAsString();
                helper.assertTrue(layer.equals("hbm:item/" + texture), id + " uses " + layer);
            }
            try (InputStream png = asset("textures/item/" + texture + ".png")) {
                helper.assertTrue(png.read() == 0x89, "Invalid PNG for " + id);
            }
        }
        helper.succeed();
    }

    private static InputStream asset(String path) throws IOException {
        InputStream stream = Plain3GameTests.class.getResourceAsStream("/assets/hbm/" + path);
        if (stream == null) throw new IOException("Missing " + path);
        return stream;
    }

    @GameTest(template = "empty", batch = "plain3")
    public static void plain3Translations(GameTestHelper helper) throws IOException {
        Path folder = Path.of("../merge/items3");
        if (!Files.isDirectory(folder)) folder = Path.of("merge/items3");
        for (String locale : List.of("de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn")) {
            String text = Files.readString(folder.resolve("lang_" + locale + ".json"));
            JsonObject lang = JsonParser.parseString(text).getAsJsonObject();
            helper.assertTrue(lang.size() == 12, locale + " fragment size");
            for (var entry : Plain3Items.ITEMS.getEntries()) {
                String key = entry.get().getDescriptionId();
                helper.assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(), locale + " missing " + key);
            }
        }
        helper.succeed();
    }
}
