package com.hbm.port;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Block items without display transforms are drawn with the identity transform, so they appear
 * huge or off-centre in the inventory, in hand and on the ground. Every block item model must
 * reach a model that defines {@code display} (normally minecraft:block/block).
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ItemDisplayGameTests {
    private static final List<String> ITEMS = List.of(
            "balefire", "barrel_steel", "charge_c4", "charge_dynamite", "charge_miner", "charge_semtex",
            "crate_can", "crate_supply", "leaves_layer", "ore_sellafield_diamond", "ore_sellafield_emerald",
            "ore_sellafield_radgem", "ore_sellafield_schrabidium", "ore_sellafield_uranium_scorched",
            "ore_volcano", "rbmk_display_blank", "turret_sentry_damaged", "wood_barrier");

    @GameTest(template = "empty", batch = "itemdisplay")
    public static void blockItemModelsInheritDisplayTransforms(GameTestHelper helper) {
        for (String id : ITEMS) {
            if (!hasDisplay(helper, "hbm:item/" + id)) {
                helper.fail("hbm:item/" + id + " has no display transforms in its parent chain");
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "itemdisplay")
    public static void everyRegisteredItemResolvesAName(GameTestHelper helper) {
        // Technical blocks that have no name in the original lang file either.
        List<String> technical = List.of("custom_machine", "machine_lpw2", "structure_anchor",
                "geysir_chlorine", "geysir_nether");
        for (Item item : ForgeRegistries.ITEMS.getValues()) {
            ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
            if (key == null || !HbmPort.MOD_ID.equals(key.getNamespace()) || technical.contains(key.getPath())) continue;
            String descriptionId = item.getDescriptionId();
            String shown = new ItemStack(item).getHoverName().getString();
            if (shown.equals(descriptionId)) {
                helper.fail(key + " shows its raw id: no translation for " + descriptionId);
                return;
            }
        }
        helper.succeed();
    }

    private static boolean hasDisplay(GameTestHelper helper, String ref) {
        String current = ref;
        for (int depth = 0; depth < 10; depth++) {
            if (current.startsWith("minecraft:")) return true;
            int colon = current.indexOf(':');
            String namespace = colon < 0 ? "minecraft" : current.substring(0, colon);
            String path = colon < 0 ? current : current.substring(colon + 1);
            JsonObject model = json(helper, "/assets/" + namespace + "/models/" + path + ".json");
            if (model == null) return false;
            if (model.has("display")) return true;
            if (!model.has("parent")) return false;
            current = model.get("parent").getAsString();
            if (!current.contains(":")) current = "minecraft:" + current;
        }
        return false;
    }

    private static JsonObject json(GameTestHelper helper, String path) {
        try (InputStream stream = ItemDisplayGameTests.class.getResourceAsStream(path)) {
            if (stream == null) {
                helper.fail("Missing resource " + path);
                return null;
            }
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                    .getAsJsonObject();
        } catch (IOException e) {
            helper.fail("Could not read " + path + ": " + e.getMessage());
            return null;
        }
    }

    private ItemDisplayGameTests() { }
}
