package com.hbm.port.sound;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.hbm.port.HbmPort;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class SoundGameTests {
    @GameTest(template = "empty")
    public static void everySoundIsRegistered(GameTestHelper helper) {
        HbmSounds.catalog().entrySet().forEach(pair -> {
            ResourceLocation id = new ResourceLocation(HbmPort.MOD_ID, pair.getKey());
            String key = pair.getValue().getAsJsonObject().get("legacyKey").getAsString();
            var event = HbmSounds.get(key);
            if (!id.equals(event.getLocation()) || ForgeRegistries.SOUND_EVENTS.getValue(id) != event) {
                helper.fail("Missing sound " + key + " at " + id);
            }
        });
        helper.succeed();
    }

    private static String name(JsonElement sound) {
        return sound.isJsonPrimitive() ? sound.getAsString() : sound.getAsJsonObject().get("name").getAsString();
    }

    @GameTest(template = "empty")
    public static void everySoundFileExists(GameTestHelper helper) {
        for (var pair : HbmSounds.catalog().entrySet()) {
            for (var sound : pair.getValue().getAsJsonObject().getAsJsonArray("sounds")) {
                var id = new ResourceLocation(name(sound));
                String file = "/assets/" + id.getNamespace() + "/sounds/" + id.getPath() + ".ogg";
                if (SoundGameTests.class.getResource(file) == null) helper.fail(pair.getKey() + " missing " + file);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void exactSoundCount(GameTestHelper helper) {
        int count = HbmSounds.catalog().size();
        if (count != 362) helper.fail("Expected 362 sounds, got " + count);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void soundCategoriesAndPaths(GameTestHelper helper) {
        JsonObject catalog = HbmSounds.catalog();
        sample(helper, catalog, "legacy/block.pressoperate", "block.pressOperate", "block", "hbm:block/pressoperate");
        sample(helper, catalog, "item.unpack", "item.unpack", "player", "hbm:tool/extract1");
        sample(helper, catalog, "legacy/music.recordlambdacore", "music.recordLambdaCore", "record", "hbm:music/recordlambdacore");
        sample(helper, catalog, "entity.ufoblast", "entity.ufoblast", "hostile", "hbm:entity/ufoblast");
        helper.succeed();
    }

    private static void sample(GameTestHelper helper, JsonObject catalog, String id, String key, String category, String path) {
        JsonObject entry = catalog.getAsJsonObject(id);
        if (entry == null || !key.equals(entry.get("legacyKey").getAsString())
                || !category.equals(entry.get("category").getAsString())
                || !path.equals(name(entry.getAsJsonArray("sounds").get(0)))) helper.fail("Incorrect definition for " + key);
    }
}
