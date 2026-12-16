package com.hbm.port.client.tesr;

import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Dedicated-server contract tests for the clienttesr1 TESR slice. The renderer classes are
 * client-only, so this suite verifies them without loading them: compiled class bytes are
 * present on the classpath, the OBJ/texture assets are byte-identical to the 1.7.10
 * originals (SHA-256 against the hashes taken at copy time), every block-entity id in
 * {@link ClientTesr1Mapping} resolves in the registry, all referenced assets exist, the
 * placeholder block models were replaced by the empty TESR model with steel-cube items, and
 * placing core blocks still ticks server-side with no renderer present. Live in-client
 * rendering cannot be exercised by this suite.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ClientTesr1GameTests {
    private static final String PKG = "/com/hbm/port/client/tesr/";

    private static final Map<String, String> HASHES = new LinkedHashMap<>();

    static {
        HASHES.put("models/machines/chemical_factory.obj", "236ea2d07e368551af318fffacaaa80b679efd498545e07db9e1e9bb0cb4cbd0");
        HASHES.put("textures/models/machines/chemical_factory.png", "bbfca14edbea7b69ac1b9b51815a259f91f44d4d57620b0eb1a1666760104313");
        HASHES.put("models/machines/ammo_press.obj", "af066ff46298ebb1ed1c0326205cadce65d99be8260ec45a2bdf8c9744fa0e20");
        HASHES.put("models/machines/cyclotron.obj", "9cfded667d511d93c18352167db30c50406e998265c008403dabb4cd66514f9f");
        HASHES.put("textures/models/machines/cyclotron_coin_filled.png", "4fa88c003bc5ad8663caef267fce372fad31c767c1a66149622e8d29aad391c2");
        HASHES.put("models/machines/purex.obj", "ac429e66554a202cbba4603fd5e2807efbd8bf0702e4c621607b3cfc46154cb9");
        HASHES.put("models/machines/orbus.obj", "59be9d661a4cbaa10e50da7f18032abd08a2b65bb5656bb53c84a02bbb9746b5");
        HASHES.put("models/sphere_uv.obj", "3280a6861cea890925fd394fe9ecb1e2ae6efed10a5c829650b449200afbba4e");
        HASHES.put("models/machines/mining_laser.obj", "f60e9e781dac2cb33335e1a924f8f7d312c9bb4a8fd13693ee941a585c2304e8");
        HASHES.put("models/reactors/icf.obj", "82799ba01f376a86a0528da8421cf9220a1a2253e7365689f8416f1787eab96e");
        HASHES.put("models/machines/autosaw.obj", "0253c5e5b858f2d8765d31f65b232d9a4e77e758f63ea11e507cbea7e60fb0f6");
        HASHES.put("models/epress_body.obj", "8e085aeb4b011ccc2ebb553a4586f5428daeace13a60a8c31d2e8571540a3855");
        HASHES.put("models/machines/exposure_chamber.obj", "579a6a4678b40d071fbbe464f418485e2fc1da65744361425c9b9f33956087df");
        HASHES.put("models/machines/turbofan.obj", "112f58b9955e3b0f4537843e6550ccce6479b61da29171e2a4f3a190590ab8e4");
        HASHES.put("textures/models/machines/turbofan_afterburner.png", "b816756dc28e76ad1efadaccbb92f93392cb5b160874f098909dcca9ce7ac9d5");
        HASHES.put("models/machines/pyrooven.obj", "d003b9afe270ebc5032416b074f2269dcb5b1160c4934c39f533c7f30a55abe0");
        HASHES.put("models/machines/ore_slopper.obj", "4163d846506434cc36c08bde257329977ad5b6e0b35fabe02b04657ee71f8afb");
        HASHES.put("models/machines/lpw2.obj", "c1d529709422d61e4ea5b27cb63422c668abc78410711acfd78fa7cd025271c7");
        HASHES.put("models/rbmk/crane_console.obj", "1e394533a64b2b976455057a3eb1599ab67202ba57d9273a651ecee98a70c796");
        HASHES.put("models/machines/fensu2.obj", "93f8e7c2cc2794f92e4f215e06ea5392f5f7fe4b1f75a98f632d8dff6cdf4d94");
        HASHES.put("textures/models/machines/battery_quantum.png", "647a4bd2c90e23d164411cf745b527e5278f8a7aa19ed1eaee1969cb0564b666");
        HASHES.put("models/bombgeneric.obj", "cb5cb61821994b0e0f7088f560bec99f5051dd3e2067556807d9444463ab43e1");
    }

    private static final List<String> SUPPLEMENTARY_ASSETS = List.of(
            "textures/models/machines/cyclotron_ashes.png", "textures/models/machines/cyclotron_ashes_filled.png",
            "textures/models/machines/cyclotron_book.png", "textures/models/machines/cyclotron_book_filled.png",
            "textures/models/machines/cyclotron_gavel.png", "textures/models/machines/cyclotron_gavel_filled.png",
            "textures/models/machines/cyclotron_coin.png",
            "textures/models/machines/mining_laser_pivot.png", "textures/models/machines/mining_laser_laser.png",
            "textures/models/epress_head.png", "models/epress_head.obj",
            "textures/models/machines/turbofan_back.png", "textures/particle/rbmk_fire.png",
            "textures/models/machines/battery_sc.png", "textures/models/machines/battery_redstone.png",
            "textures/models/machines/battery_lead.png", "textures/models/machines/battery_lithium.png",
            "textures/models/machines/battery_sodium.png", "textures/models/machines/battery_schrabidium.png",
            "textures/models/machines/capacitor_copper.png", "textures/models/machines/capacitor_gold.png",
            "textures/models/machines/capacitor_niobium.png", "textures/models/machines/capacitor_tantalum.png",
            "textures/models/machines/capacitor_bismuth.png", "textures/models/machines/capacitor_spark.png",
            "textures/models/misc/danger_diamond.png", "textures/models/fusion/plasma.png",
            "textures/models/fusion/plasma_sparkle.png", "textures/models/machines/lpw2_term_error.png",
            "textures/models/bombgeneric.png", "models/rbmk/crane.obj", "textures/models/machines/rbmk_crane.png");

    @GameTest(template = "empty", batch = "clienttesr1")
    public static void rendererClassBytesPresent(GameTestHelper helper) throws IOException {
        List<String> names = new ArrayList<>(List.of("TesrObjMesh", "TesrBeam", "TesrRenderer", "ClientTesr1Client", "ClientTesr1Mapping"));
        for (var entry : ClientTesr1Mapping.ENTRIES) names.add(entry.portRenderer());
        Set<String> seen = new TreeSet<>();
        for (String name : names) {
            if (!seen.add(name)) continue;
            try (InputStream stream = ClientTesr1GameTests.class.getResourceAsStream(PKG + name + ".class")) {
                helper.assertTrue(stream != null, "Missing compiled renderer class " + name);
                helper.assertTrue(stream.readAllBytes().length > 100, "Renderer class " + name + " looks empty");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clienttesr1")
    public static void registrationClassReferencesRenderers(GameTestHelper helper) throws IOException {
        byte[] bytes;
        try (InputStream stream = ClientTesr1GameTests.class.getResourceAsStream(PKG + "ClientTesr1Client.class")) {
            helper.assertTrue(stream != null, "Missing ClientTesr1Client.class");
            bytes = stream.readAllBytes();
        }
        String constants = new String(bytes, StandardCharsets.ISO_8859_1);
        helper.assertTrue(constants.contains("registerBlockEntityRenderer"), "ClientTesr1Client does not register block entity renderers");
        helper.assertTrue(constants.contains("FMLConstructModEvent"), "ClientTesr1Client has no construct self-registration");
        helper.assertTrue(constants.contains("Dist"), "ClientTesr1Client is not dist-guarded");
        for (var entry : ClientTesr1Mapping.ENTRIES) {
            helper.assertTrue(constants.contains(entry.portRenderer()), "ClientTesr1Client does not reference " + entry.portRenderer());
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clienttesr1")
    public static void assetsByteIdentical(GameTestHelper helper) throws IOException {
        for (Map.Entry<String, String> hash : HASHES.entrySet()) {
            String actual = sha256("/assets/hbm/" + hash.getKey());
            helper.assertTrue(hash.getValue().equals(actual),
                    "Asset " + hash.getKey() + " differs from the 1.7.10 original (expected " + hash.getValue() + ", got " + actual + ")");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clienttesr1")
    public static void mappingResolvesBlockEntityTypes(GameTestHelper helper) {
        helper.assertTrue(ClientTesr1Mapping.ENTRIES.size() == 32,
                "Expected 32 renderer mappings, got " + ClientTesr1Mapping.ENTRIES.size());
        for (var entry : ClientTesr1Mapping.ENTRIES) {
            var type = ForgeRegistries.BLOCK_ENTITY_TYPES.getValue(
                    ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, entry.blockEntityId()));
            helper.assertTrue(type != null, "No block entity type hbm:" + entry.blockEntityId() + " for " + entry.portRenderer());
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clienttesr1")
    public static void mappingAssetsExist(GameTestHelper helper) {
        for (var entry : ClientTesr1Mapping.ENTRIES) {
            if (entry.model() != null) {
                helper.assertTrue(ClientTesr1GameTests.class.getResource("/assets/hbm/" + entry.model()) != null,
                        "Missing model " + entry.model() + " for " + entry.portRenderer());
            }
            if (entry.texture() != null) {
                helper.assertTrue(ClientTesr1GameTests.class.getResource("/assets/hbm/" + entry.texture()) != null,
                        "Missing texture " + entry.texture() + " for " + entry.portRenderer());
            }
        }
        for (String asset : SUPPLEMENTARY_ASSETS) {
            helper.assertTrue(ClientTesr1GameTests.class.getResource("/assets/hbm/" + asset) != null, "Missing asset " + asset);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clienttesr1")
    public static void placeholderModelsReplaced(GameTestHelper helper) throws IOException {
        for (var entry : ClientTesr1Mapping.ENTRIES) {
            if (entry.model() == null) continue;
            String blockId = switch (entry.blockEntityId()) {
                case "tileentity_bombmulti" -> "bomb_multi";
                case "ammo_press" -> "machine_ammo_press";
                case "epress" -> "machine_epress";
                case "exposure_chamber" -> "machine_exposure_chamber";
                default -> entry.blockEntityId();
            };
            String itemId = blockId.equals("icf") ? "icf" : blockId;
            String blockParent = parentOf("/assets/hbm/models/block/" + blockId + ".json");
            helper.assertTrue("minecraft:block/block".equals(blockParent),
                    "Block model " + blockId + " still uses placeholder parent " + blockParent);
            String itemParent = parentOf("/assets/hbm/models/item/" + itemId + ".json");
            // Render2 replaced the cube fallback with the original BEWLR item form for every
            // covered machine; machine_rtg and machine_lpw2 had no original item renderer.
            String expectedItemParent = (blockId.equals("machine_rtg") || blockId.equals("machine_lpw2"))
                    ? "hbm:block/tesr1_steel_cube" : "minecraft:builtin/entity";
            helper.assertTrue(expectedItemParent.equals(itemParent),
                    "Item model " + itemId + " parent is " + itemParent + ", expected " + expectedItemParent);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clienttesr1")
    public static void serverSafeMappingLoads(GameTestHelper helper) throws Exception {
        Class<?> mapping = Class.forName("com.hbm.port.client.tesr.ClientTesr1Mapping");
        helper.assertTrue(mapping != null, "ClientTesr1Mapping did not load on the server");
        helper.assertTrue(ClientTesr1Mapping.ENTRIES.stream().map(ClientTesr1Mapping.Entry::originalRenderer).distinct().count() == 32,
                "Original renderer names are not distinct");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clienttesr1", timeoutTicks = 60)
    public static void coreBlocksTickWithoutRenderer(GameTestHelper helper) {
        var drain = ForgeRegistries.BLOCKS.getValue(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "machine_drain"));
        var rtg = ForgeRegistries.BLOCKS.getValue(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "machine_rtg"));
        var microwave = ForgeRegistries.BLOCKS.getValue(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "machine_microwave"));
        helper.assertTrue(drain != null && rtg != null && microwave != null, "Test blocks missing from registry");
        helper.setBlock(new BlockPos(1, 1, 1), drain.defaultBlockState());
        helper.setBlock(new BlockPos(3, 1, 1), rtg.defaultBlockState());
        helper.setBlock(new BlockPos(5, 1, 1), microwave.defaultBlockState());
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getBlockEntity(new BlockPos(1, 1, 1)) != null, "Drain block entity missing after ticking");
            helper.assertTrue(helper.getBlockEntity(new BlockPos(3, 1, 1)) != null, "RTG block entity missing after ticking");
            helper.assertTrue(helper.getBlockEntity(new BlockPos(5, 1, 1)) != null, "Microwave block entity missing after ticking");
        });
    }

    private static String sha256(String path) throws IOException {
        try (InputStream stream = ClientTesr1GameTests.class.getResourceAsStream(path)) {
            if (stream == null) throw new IOException("Missing resource " + path);
            try {
                MessageDigest digest = MessageDigest.getInstance("SHA-256");
                byte[] buffer = new byte[8192];
                int read;
                while ((read = stream.read(buffer)) >= 0) digest.update(buffer, 0, read);
                return HexFormat.of().formatHex(digest.digest());
            } catch (NoSuchAlgorithmException e) {
                throw new IOException(e);
            }
        }
    }

    private static String parentOf(String path) throws IOException {
        try (InputStream stream = ClientTesr1GameTests.class.getResourceAsStream(path)) {
            if (stream == null) throw new IOException("Missing " + path);
            var json = JsonParser.parseReader(new java.io.InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
            return json.has("parent") ? json.get("parent").getAsString() : "<none>";
        }
    }
}
