package com.hbm.port;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class AssetGapGameTests {
    // Audit 1a and 1c list BALEFIRE by enum name. Its registered path is nuke_fstbmb.
    private static final Set<String> STATES = ids(11, """
            nuke_fstbmb conveyor_test_enterable fluid_test_provider fluid_test_receiver
            machine_electrolyser_part machine_hydrotreater_port machine_industrial_boiler_port machine_oven_part
            machine_solar_boiler_part special_tool_test_drillable special_tool_test_repairable
            """);
    private static final Set<String> BELTS = ids(6, """
            conveyor conveyor_chute conveyor_double conveyor_express conveyor_lift conveyor_triple
            """);
    private static final Set<String> ITEMS = ids(106, """
            nuke_fstbmb glyphid_blaster_spawn_egg glyphid_brenda_spawn_egg glyphid_nuclear_spawn_egg egg_glyphid
            glyphid_behemoth_spawn_egg glyphid_bombardier_spawn_egg glyphid_brawler_spawn_egg
            glyphid_digger_spawn_egg glyphid_scout_spawn_egg glyphid_spawn_egg bobmazon_hidden barricade
            machine_excavator foundry_basin foundry_channel foundry_mold foundry_outlet foundry_slagtap
            foundry_tank machine_crucible slag machine_reactor_part machine_reactor_small_part reactor_breeding
            reactor_research ammo_bmg50_ap ammo_bmg50_du ammo_bmg50_fmj ammo_bmg50_jhp ammo_bmg50_sp
            billet_cobalt ingot_cobalt nugget_cobalt powder_cobalt powder_cobalt_tiny billet_am241
            billet_mox_fuel billet_neptunium billet_plutonium billet_plutonium_fuel billet_polonium billet_pu238
            billet_pu239 billet_pu240 billet_pu241 billet_ra226 billet_technetium billet_th232
            billet_thorium_fuel billet_u233 billet_u235 billet_u238 billet_uranium billet_uranium_fuel
            ingot_am241 ingot_mox_fuel ingot_neptunium ingot_plutonium ingot_plutonium_fuel ingot_polonium
            ingot_pu238 ingot_pu239 ingot_pu240 ingot_pu241 ingot_ra226 ingot_technetium ingot_th232
            ingot_thorium_fuel ingot_u233 ingot_u235 ingot_u238 ingot_uranium ingot_uranium_fuel nugget_am241
            nugget_mox_fuel nugget_neptunium nugget_plutonium nugget_plutonium_fuel nugget_polonium nugget_pu238
            nugget_pu239 nugget_pu240 nugget_pu241 nugget_ra226 nugget_technetium nugget_th232
            nugget_thorium_fuel nugget_u233 nugget_u235 nugget_u238 nugget_uranium nugget_uranium_fuel
            powder_neptunium powder_plutonium powder_polonium powder_ra226 powder_thorium powder_uranium
            wire_dense_aluminium wire_dense_lead wire_dense_steel wire_fine_titanium launch_pad_large
            launch_pad_rusted pollution_detector
            """);
    private static final Set<String> DECO = ids(14, """
            brick_concrete_broken_slab brick_concrete_cracked_slab brick_concrete_mossy_slab brick_concrete_slab
            concrete_smooth_slab concrete_tile_slab reinforced_stone_slab brick_concrete_broken_stairs
            brick_concrete_cracked_stairs brick_concrete_mossy_stairs brick_concrete_stairs
            concrete_smooth_stairs concrete_stairs reinforced_stone_stairs
            """);
    private static final Set<String> PLATES = ids(3, """
            waste_plate_pu239 waste_plate_u233 waste_plate_u235
            """);

    private static Set<String> ids(int expected, String names) {
        Set<String> ids = Set.of(names.strip().split("\\s+"));
        if (ids.size() != expected) {
            throw new IllegalStateException("Expected " + expected + " asset IDs, got " + ids.size());
        }
        return ids;
    }

    @GameTest(template = "empty", batch = "assetGaps")
    public static void assetGapBlockModels(GameTestHelper helper) throws IOException {
        Set<String> models = new HashSet<>();
        for (Set<String> group : Set.of(STATES, BELTS, DECO)) {
            for (String id : group) {
                JsonObject variants = json("blockstates/" + id).getAsJsonObject("variants");
                helper.assertTrue(variants.size() > 0, "No variants for " + id);
                for (JsonElement variant : variants.asMap().values()) {
                    models.add(variant.getAsJsonObject().get("model").getAsString());
                }
            }
        }
        helper.assertTrue(models.size() == 11 + 14 + 42, "Unexpected variant model count " + models.size());
        for (String model : models) {
            checkModel(helper, model);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "assetGaps")
    public static void assetGapItemModels(GameTestHelper helper) throws IOException {
        int layers = 0;
        for (Set<String> group : Set.of(ITEMS, BELTS, DECO, PLATES)) {
            for (String id : group) {
                if (checkModel(helper, "hbm:item/" + id)) {
                    layers++;
                }
            }
        }
        helper.assertTrue(layers == 105 + 1, "Unexpected layer0 count " + layers);
        helper.succeed();
    }

    private static boolean checkModel(GameTestHelper helper, String model) throws IOException {
        helper.assertTrue(model.startsWith("hbm:"), "Unexpected model " + model);
        JsonObject data = json("models/" + model.substring(4));
        String parent = data.get("parent").getAsString();
        if (parent.startsWith("hbm:")) {
            helper.assertTrue(parent.startsWith("hbm:block/"), "Invalid block parent " + parent);
            checkModel(helper, parent);
            return false;
        }
        JsonObject textures = data.getAsJsonObject("textures");
        helper.assertTrue(textures.size() > 0, "No textures for " + model);
        for (JsonElement value : textures.asMap().values()) {
            String texture = value.getAsString();
            if (texture.startsWith("hbm:")) {
                String path = "/assets/hbm/textures/" + texture.substring(4) + ".png";
                helper.assertTrue(AssetGapGameTests.class.getResource(path) != null, "Missing " + path);
            }
        }
        return textures.has("layer0");
    }

    private static JsonObject json(String name) throws IOException {
        String path = "/assets/hbm/" + name + ".json";
        try (InputStream stream = AssetGapGameTests.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IOException("Missing " + path);
            }
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
