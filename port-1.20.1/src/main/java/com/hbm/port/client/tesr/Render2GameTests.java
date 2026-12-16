package com.hbm.port.client.tesr;

import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.machine.orbusprecass.PrecAssEntity;
import com.hbm.port.machine.orbusprecass.OrbusPrecassRegistration;
import com.hbm.port.machine.turret.TurretChekhovEntity;
import com.hbm.port.machine.turret.TurretSentryEntity;
import com.hbm.port.machine.turret.TurretRegistration;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Dedicated-server contract tests for the render2 slice (turrets, nukes, precision assembler
 * and the machine item forms). As with clienttesr1, the renderer classes are client-only and
 * are verified from compiled bytes and assets; the synced turret/precass state is verified by
 * driving the real entities through their update-tag round trip. Live in-client rendering
 * cannot be exercised by this suite.
 *
 * <p>The template is {@code render2_empty} (the mod {@code empty} structure with size depth
 * patched 3 -&gt; 1) rather than {@code empty}: {@code GameTestBatchRunner} advances the
 * placement cursor by each batch's row depth, and the shallower template keeps this batch's
 * footprint - and the resulting shift for later batches (notably the placement-sensitive
 * plants2 mush test, whose transposed Y is its structure's absolute Z) - as small as possible.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Render2GameTests {
    private static final String PKG = "/com/hbm/port/client/tesr/";

    private static final Map<String, String> HASHES = new LinkedHashMap<>();

    static {
        HASHES.put("models/turrets/turret_chekhov.obj", "a0dde60caf79b10af3c6cebad3a4684d22a773f6ad60967374bc4e279a3423ae");
        HASHES.put("models/turrets/turret_arty.obj", "85331649946d324f442f28a4447da72e09dcd577406d85b86c343403ce2209a8");
        HASHES.put("models/turrets/turret_sentry.obj", "acf013271eedc63b12c209ad65b977ad683436308436716fe08aae19126a372e");
        HASHES.put("models/turrets/turret_howard_damaged.obj", "b80bbb0c0310e709e25691fe5802e51302da5a87814d443795870e460914ef5f");
        HASHES.put("models/turrets/turret_himars.obj", "a371ebf673ab392c8726e3875fbeba2c46b4c9c2830d3317c66d611f87583452");
        HASHES.put("models/turrets/turret_microwave.obj", "83d7d7ed93f30d26e000985007640cdd3bf1482ec52f3d81d2dca1174a4c6162");
        HASHES.put("models/lilboy1.obj", "f5e99074a0055e6e4dc39bd806a903801a85ab9b89d69c635c6ec4441354ca34");
        HASHES.put("models/bombs/gadget.obj", "f60061a3ae08634211d10d62915c5db8d9a10bf38d3acbed2818718bed7fb37f");
        HASHES.put("models/bombs/tsar.obj", "08c0828e6cb1f019b6439b4a09eed5377615d2c178bfecfddae3d9f0f2bf9840");
        HASHES.put("models/bombs/fstbmb.obj", "fdd458b74624c5243ce114170b88c51060cffdb9d3a2afcffcd2981ba2b2da25");
        HASHES.put("models/bombs/n2.obj", "f1e4b8539de40501dab882748a3edd71a540e535c32b6a567c7bbccbd3db3882");
        HASHES.put("models/bombs/ufp.obj", "afae6bb2576b68688f521cf75cfad7be8ebb72417218cbfb0aa9f0aaf128c8c2");
        HASHES.put("models/machines/assembly_machine.obj", "78d507a864824fb47b6b579adb9fd3be47c4acd25986801787d9ced1bc6cab3d");
        HASHES.put("textures/models/turrets/chekhov.png", "69655d676b0e3ea66d1aa8705eb67d8baeba0c3637eb7babb8a9cc5ac996ab5f");
        HASHES.put("textures/models/turrets/sentry.png", "81c3c8cd4277016105b65e175f1eab1bdd3632d97909942d614081299db9a3e2");
        HASHES.put("textures/models/turrets/connector.png", "a5511c761a394d74f196da046e6d9f5fe3c93017b8fb3a9c501c6d92c0f6c1c5");
        HASHES.put("textures/models/fatman.png", "c4a491269f40c7516fdb1f740d6e1490f3fd21c1c3e23cb7c90bef625946c0ec");
        HASHES.put("textures/models/customnuke.png", "1e8cff3ec7c484998418094f7b2db6ff8a9c0493c9fdb289967e1ab603b90241");
        HASHES.put("textures/models/machines/precass.png", "3d2adb8219c1852a22674078f00a313c8d2e3242658ab64855a19c738803be98");
        HASHES.put("textures/models/projectiles/himars_standard.png", "072757def8ca089b3c43ff6cd6b20824c4fed71fc189d4d8eb18f439d807f2ed");
        HASHES.put("textures/misc/glintbf.png", "1c929675dc02a3d970c6883fd3aebc3f602b5e7b500a234d055a1087db8a9081");
        HASHES.put("textures/models/turrets/rusted/howard.png", "bcaff10ec503c289e841ee5bb8adee18e8e0643a4f3dac11a1cab93110d61377");
    }

    @GameTest(template = "render2_empty", batch = "render2")
    public static void rendererClassBytesPresent(GameTestHelper helper) throws IOException {
        List<String> names = new ArrayList<>(List.of("TurretRendererBase", "NukeRendererBase",
                "ClientRender2Client", "ClientRender2Mapping", "Render2ItemSpecs", "Render2Items",
                "Render2ItemRenderer", "Render2BlockItem"));
        for (var entry : ClientRender2Mapping.ENTRIES) names.add(entry.portRenderer());
        Set<String> seen = new TreeSet<>();
        for (String name : names) {
            if (!seen.add(name)) continue;
            try (InputStream stream = Render2GameTests.class.getResourceAsStream(PKG + name + ".class")) {
                helper.assertTrue(stream != null, "Missing compiled renderer class " + name);
                helper.assertTrue(stream.readAllBytes().length > 100, "Renderer class " + name + " looks empty");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "render2_empty", batch = "render2")
    public static void registrationClassReferencesRenderers(GameTestHelper helper) throws IOException {
        byte[] bytes;
        try (InputStream stream = Render2GameTests.class.getResourceAsStream(PKG + "ClientRender2Client.class")) {
            helper.assertTrue(stream != null, "Missing ClientRender2Client.class");
            bytes = stream.readAllBytes();
        }
        String constants = new String(bytes, StandardCharsets.ISO_8859_1);
        helper.assertTrue(constants.contains("registerBlockEntityRenderer"), "ClientRender2Client does not register block entity renderers");
        helper.assertTrue(constants.contains("FMLConstructModEvent"), "ClientRender2Client has no construct self-registration");
        helper.assertTrue(constants.contains("Dist"), "ClientRender2Client is not dist-guarded");
        Set<String> renderers = new TreeSet<>();
        for (var entry : ClientRender2Mapping.ENTRIES) renderers.add(entry.portRenderer());
        for (String renderer : renderers) {
            helper.assertTrue(constants.contains(renderer), "ClientRender2Client does not reference " + renderer);
        }
        helper.succeed();
    }

    @GameTest(template = "render2_empty", batch = "render2")
    public static void assetsByteIdentical(GameTestHelper helper) throws IOException {
        for (Map.Entry<String, String> hash : HASHES.entrySet()) {
            String actual = sha256("/assets/hbm/" + hash.getKey());
            helper.assertTrue(hash.getValue().equals(actual),
                    "Asset " + hash.getKey() + " differs from the 1.7.10 original (expected " + hash.getValue() + ", got " + actual + ")");
        }
        helper.succeed();
    }

    @GameTest(template = "render2_empty", batch = "render2")
    public static void mappingResolvesAllIds(GameTestHelper helper) {
        helper.assertTrue(ClientRender2Mapping.ENTRIES.size() == 26,
                "Expected 26 renderer mappings, got " + ClientRender2Mapping.ENTRIES.size());
        for (var entry : ClientRender2Mapping.ENTRIES) {
            var type = ForgeRegistries.BLOCK_ENTITY_TYPES.getValue(
                    ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, entry.blockEntityId()));
            helper.assertTrue(type != null, "No block entity type hbm:" + entry.blockEntityId() + " for " + entry.portRenderer());
        }
        helper.assertTrue(Render2ItemSpecs.SPECS.size() == 53,
                "Expected 53 item specs, got " + Render2ItemSpecs.SPECS.size());
        Set<String> seen = new TreeSet<>();
        for (var spec : Render2ItemSpecs.SPECS) {
            helper.assertTrue(seen.add(spec.id()), "Duplicate item spec " + spec.id());
            var itemId = ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, spec.id());
            helper.assertTrue(ForgeRegistries.ITEMS.getValue(itemId) != null, "No item hbm:" + spec.id() + " for its spec");
            helper.assertTrue(ForgeRegistries.BLOCKS.getValue(itemId) != null, "No block hbm:" + spec.id() + " for its spec");
        }
        helper.succeed();
    }

    @GameTest(template = "render2_empty", batch = "render2")
    public static void mappingAssetsExist(GameTestHelper helper) {
        for (var entry : ClientRender2Mapping.ENTRIES) {
            helper.assertTrue(Render2GameTests.class.getResource("/assets/hbm/" + entry.model()) != null,
                    "Missing model " + entry.model() + " for " + entry.portRenderer());
            helper.assertTrue(Render2GameTests.class.getResource("/assets/hbm/" + entry.texture()) != null,
                    "Missing texture " + entry.texture() + " for " + entry.portRenderer());
        }
        for (var spec : Render2ItemSpecs.SPECS) {
            for (Object step : spec.common()) {
                if (step instanceof Render2ItemSpecs.Part part) {
                    helper.assertTrue(Render2GameTests.class.getResource("/assets/hbm/" + part.mesh()) != null,
                            "Missing spec model " + part.mesh() + " for " + spec.id());
                    helper.assertTrue(Render2GameTests.class.getResource("/assets/hbm/" + part.tex()) != null,
                            "Missing spec texture " + part.tex() + " for " + spec.id());
                }
            }
        }
        for (String asset : List.of(
                "textures/models/turrets/base.png", "textures/models/turrets/carriage.png",
                "textures/models/turrets/carriage_ciws.png", "textures/models/turrets/base_friendly.png",
                "textures/models/turrets/carriage_friendly.png", "textures/models/turrets/chekhov_barrels.png",
                "textures/models/turrets/jeremy.png", "textures/models/turrets/tauon.png",
                "textures/models/turrets/richard.png", "textures/models/turrets/howard.png",
                "textures/models/turrets/howard_barrels.png", "textures/models/turrets/maxwell.png",
                "textures/models/turrets/fritz.png", "textures/models/turrets/arty.png",
                "textures/models/turrets/himars.png", "textures/models/turrets/sentry_damaged.png",
                "textures/models/turrets/rusted/base.png", "textures/models/turrets/rusted/carriage_ciws.png",
                "textures/models/turrets/rusted/howard_barrels.png",
                "textures/models/projectiles/himars_single.png", "textures/models/projectiles/himars_single_tb.png",
                "textures/models/projectiles/himars_standard_he.png", "textures/models/projectiles/himars_standard_wp.png",
                "textures/models/projectiles/himars_standard_tb.png", "textures/models/projectiles/himars_standard_mini_nuke.png",
                "textures/models/projectiles/himars_standard_lava.png",
                "models/bombs/fleija.obj", "models/bombs/prototype.obj", "models/bombs/fat_man.obj",
                "models/bombs/ivymike.obj", "textures/models/lilboy.png", "textures/models/bombs/prototype.png",
                "textures/models/bombs/fleija.png", "textures/models/bombs/ufp.png", "textures/models/bombs/n2.png",
                "textures/models/bombs/fstbmb.png", "textures/models/bombs/gadget.png",
                "textures/models/bombs/ivymike.png", "textures/models/bombs/tsar.png")) {
            helper.assertTrue(Render2GameTests.class.getResource("/assets/hbm/" + asset) != null, "Missing asset " + asset);
        }
        helper.succeed();
    }

    @GameTest(template = "render2_empty", batch = "render2")
    public static void itemAndBlockModels(GameTestHelper helper) throws IOException {
        for (var spec : Render2ItemSpecs.SPECS) {
            var json = jsonOf("/assets/hbm/models/item/" + spec.id() + ".json");
            helper.assertTrue("minecraft:builtin/entity".equals(json.get("parent").getAsString()),
                    "Item model " + spec.id() + " parent is " + json.get("parent").getAsString() + ", expected builtin/entity");
            helper.assertTrue(spec.particle().equals(json.getAsJsonObject("textures").get("particle").getAsString()),
                    "Item model " + spec.id() + " particle differs from its spec");
        }
        // Items the original left without an item renderer keep their baked models.
        helper.assertTrue(Render2ItemSpecs.forId("turret_sentry_damaged") == null, "sentry_damaged unexpectedly has a spec");
        helper.assertTrue(Render2ItemSpecs.forId("machine_rtg") == null, "machine_rtg unexpectedly has a spec");
        helper.assertTrue(Render2ItemSpecs.forId("machine_lpw2") == null, "machine_lpw2 unexpectedly has a spec");
        helper.assertTrue(Render2ItemSpecs.forId("icf_controller") == null, "icf_controller unexpectedly has a spec");
        helper.assertTrue("hbm:block/tesr1_steel_cube".equals(jsonOf("/assets/hbm/models/item/machine_rtg.json").get("parent").getAsString()),
                "machine_rtg item should keep the steel cube fallback");
        helper.assertTrue("hbm:block/tesr1_steel_cube".equals(jsonOf("/assets/hbm/models/item/machine_lpw2.json").get("parent").getAsString()),
                "machine_lpw2 item should keep the steel cube fallback");
        helper.assertTrue("hbm:block/turret_rust_cube".equals(jsonOf("/assets/hbm/models/item/turret_sentry_damaged.json").get("parent").getAsString()),
                "turret_sentry_damaged item should keep the rust cube model");
        // BER block models are the empty TESR model.
        for (String id : List.of("turret_steel", "turret_rust", "machine_precass",
                "nuke_gadget", "nuke_boy", "nuke_man", "nuke_mike", "nuke_custom", "nuke_fleija",
                "nuke_tsar", "nuke_prototype", "nuke_solinium", "nuke_n2", "nuke_fstbmb")) {
            String parent = jsonOf("/assets/hbm/models/block/" + id + ".json").get("parent").getAsString();
            helper.assertTrue("minecraft:block/block".equals(parent),
                    "Block model " + id + " parent is " + parent + ", expected the empty TESR model");
        }
        helper.succeed();
    }

    @GameTest(template = "render2_empty", batch = "render2")
    public static void turretSyncRoundTrip(GameTestHelper helper) {
        // Placed entities (level-bound) so clientTick runs; all synchronous in one tick.
        var chekhovState = TurretRegistration.TURRET_CHEKHOV.get().defaultBlockState();
        helper.setBlock(new BlockPos(1, 1, 1), chekhovState);
        helper.setBlock(new BlockPos(3, 1, 1), chekhovState);
        var server = (TurretChekhovEntity) helper.getBlockEntity(new BlockPos(1, 1, 1));
        var client = (TurretChekhovEntity) helper.getBlockEntity(new BlockPos(3, 1, 1));
        helper.assertTrue(server != null && client != null, "Placed Chekhov block entities missing");
        server.rotationYaw = 1.25D;
        server.rotationPitch = -0.5D;
        server.tPos = new Vec3(3, 4, 5);
        CompoundTag tag = server.getUpdateTag();
        helper.assertTrue(tag.getDouble("rotationYaw") == 1.25D, "Update tag lost rotationYaw");
        helper.assertTrue(tag.getBoolean("hasTPos"), "Update tag lost the target position flag");
        client.load(tag);
        helper.assertTrue(client.syncRotationYaw == 1.25D && client.syncRotationPitch == -0.5D,
                "Client sync holders not fed from the update tag");
        helper.assertTrue(client.rotationYaw == 0D, "Client rotation moved before clientTick");
        helper.assertTrue(client.tPos != null && client.tPos.equals(new Vec3(3, 4, 5)), "Client tPos not synced");
        client.clientTick();
        helper.assertTrue(client.rotationYaw == 1.25D && client.rotationPitch == -0.5D, "clientTick did not approach the sync rotation");
        helper.assertTrue(client.lastRotationYaw == 0D, "clientTick did not keep the previous yaw");
        helper.assertTrue(client.spin > 0F, "Chekhov spin did not advance with a synced target");
        // Sentry recoil pulse: server flag -> update tag -> client retracting flag -> barrel motion.
        var sentryState = com.hbm.port.machine.turret.Turret2Registration.TURRET_SENTRY.get().defaultBlockState();
        helper.setBlock(new BlockPos(1, 2, 2), sentryState);
        helper.setBlock(new BlockPos(3, 2, 2), sentryState);
        var sentry = (TurretSentryEntity) helper.getBlockEntity(new BlockPos(1, 2, 2));
        var sentryClient = (TurretSentryEntity) helper.getBlockEntity(new BlockPos(3, 2, 2));
        helper.assertTrue(sentry != null && sentryClient != null, "Placed Sentry block entities missing");
        sentry.didJustShootLeft = true;
        sentryClient.load(sentry.getUpdateTag());
        helper.assertTrue(sentryClient.retractingLeft, "Sentry retractingLeft not fed from the pulse");
        sentryClient.clientTick();
        helper.assertTrue(sentryClient.barrelLeftPos > 0D, "Sentry barrel did not retract on the client");
        helper.succeed();
    }

    @GameTest(template = "render2_empty", batch = "render2", timeoutTicks = 60)
    public static void precassClientAnimation(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 1, 1), OrbusPrecassRegistration.MACHINE_PRECASS.get().defaultBlockState());
        helper.succeedWhen(() -> {
            var entity = (PrecAssEntity) helper.getBlockEntity(new BlockPos(1, 1, 1));
            helper.assertTrue(entity != null, "PrecAss block entity missing after ticking");
            // Update-tag round trip of the process flag the client animation keys off.
            entity.didProcess = true;
            var copy = new PrecAssEntity(BlockPos.ZERO, entity.getBlockState());
            copy.load(entity.getUpdateTag());
            helper.assertTrue(copy.didProcess, "didProcess did not survive the update tag");
            // Drive the client choreography: arms are already in the working pose, so the
            // striker cycle must fire and prev values must track.
            entity.didProcess = true;
            entity.ring = entity.ringTarget;
            entity.ringDelay = 0;
            for (int i = 0; i < 40; i++) entity.clientTick();
            boolean struck = false;
            for (double s : entity.strikers) struck |= s != 0D;
            for (double s : entity.prevStrikers) struck |= s != 0D;
            helper.assertTrue(struck, "No striker moved during the client animation");
            helper.assertTrue(entity.prevArmAngles[0] == entity.armAngles[0], "Prev arm angles not tracked");
            helper.assertTrue(entity.ringTarget != entity.ring || entity.ringDelay >= 0, "Ring state inconsistent");
        });
    }

    @GameTest(template = "render2_empty", batch = "render2", timeoutTicks = 60)
    public static void coreBlocksTickWithoutRenderer(GameTestHelper helper) {
        var sentry = ForgeRegistries.BLOCKS.getValue(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "turret_sentry"));
        var gadget = ForgeRegistries.BLOCKS.getValue(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "nuke_gadget"));
        var balefire = ForgeRegistries.BLOCKS.getValue(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "nuke_fstbmb"));
        helper.assertTrue(sentry != null && gadget != null && balefire != null, "Test blocks missing from registry");
        helper.setBlock(new BlockPos(1, 1, 1), sentry.defaultBlockState());
        helper.setBlock(new BlockPos(3, 1, 1), gadget.defaultBlockState());
        helper.setBlock(new BlockPos(5, 1, 1), balefire.defaultBlockState());
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getBlockEntity(new BlockPos(1, 1, 1)) != null, "Sentry block entity missing after ticking");
            helper.assertTrue(helper.getBlockEntity(new BlockPos(3, 1, 1)) != null, "Gadget block entity missing after ticking");
            helper.assertTrue(helper.getBlockEntity(new BlockPos(5, 1, 1)) != null, "Balefire block entity missing after ticking");
        });
    }

    @GameTest(template = "render2_empty", batch = "render2")
    public static void serverSafeClassesLoad(GameTestHelper helper) throws Exception {
        helper.assertTrue(Class.forName("com.hbm.port.client.tesr.ClientRender2Mapping") != null,
                "ClientRender2Mapping did not load on the server");
        helper.assertTrue(Class.forName("com.hbm.port.client.tesr.Render2ItemSpecs") != null,
                "Render2ItemSpecs did not load on the server");
        helper.assertTrue(Class.forName("com.hbm.port.client.tesr.Render2BlockItem") != null,
                "Render2BlockItem did not load on the server");
        byte[] specBytes;
        try (InputStream stream = Render2GameTests.class.getResourceAsStream(PKG + "Render2ItemSpecs.class")) {
            helper.assertTrue(stream != null, "Missing Render2ItemSpecs.class");
            specBytes = stream.readAllBytes();
        }
        helper.assertTrue(!new String(specBytes, StandardCharsets.ISO_8859_1).contains("net/minecraft/client"),
                "Render2ItemSpecs references client classes and is not server-safe");
        // RenderICFMultiblock's target is the struct core (TileEntityICFStruct in the original).
        helper.assertTrue(ForgeRegistries.BLOCK_ENTITY_TYPES.containsKey(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "struct_icf_core")),
                "struct_icf_core block entity type missing (RenderICFMultiblock target)");
        helper.assertTrue(ForgeRegistries.BLOCKS.containsKey(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "icf_component")),
                "icf_component blocks missing (the multiblock is built from them)");
        helper.succeed();
    }

    @GameTest(template = "render2_empty", batch = "render2")
    public static void specSpotValues(GameTestHelper helper) {
        var chekhov = Render2ItemSpecs.forId("turret_chekhov");
        helper.assertTrue(chekhov != null && chekhov.inv().size() == 2, "turret_chekhov spec missing");
        var boy = Render2ItemSpecs.forId("nuke_boy");
        helper.assertTrue(boy != null && boy.inv().size() == 1, "nuke_boy spec missing");
        var satlink = Render2ItemSpecs.forId("machine_satlink");
        helper.assertTrue(satlink != null && satlink.common().size() == 8, "machine_satlink spec shape changed");
        helper.assertTrue(Render2ItemSpecs.forId("turret_sentry") != null, "turret_sentry spec missing");
        helper.assertTrue(Render2ItemSpecs.forId("machine_precass") != null, "machine_precass spec missing");
        helper.succeed();
    }

    @GameTest(template = "render2_empty", batch = "render2")
    public static void langFragmentsArePresent(GameTestHelper helper) {
        String[] codes = {"de_de", "en_us", "fr_fr", "it_it", "ja_jp",
                "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"};
        Path base = null;
        for (Path candidate : new Path[] {
                Path.of("merge", "render2"), Path.of("..", "merge", "render2"),
                Path.of("..", "..", "merge", "render2")}) {
            if (Files.isDirectory(candidate)) { base = candidate; break; }
        }
        if (base == null) {
            helper.fail("merge/render2 directory not found from " + Path.of("").toAbsolutePath()); return;
        }
        for (String code : codes) {
            Path file = base.resolve("lang_" + code + ".json");
            try {
                if (!Files.exists(file)) { helper.fail("Missing lang fragment " + file); return; }
                String text = Files.readString(file).trim();
                if (!text.startsWith("{") || !text.endsWith("}")) {
                    helper.fail("Lang fragment " + file + " is not a JSON object"); return;
                }
            } catch (Exception e) {
                helper.fail("Could not read lang fragment " + file + ": " + e); return;
            }
        }
        helper.succeed();
    }

    private static String sha256(String path) throws IOException {
        try (InputStream stream = Render2GameTests.class.getResourceAsStream(path)) {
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

    private static com.google.gson.JsonObject jsonOf(String path) throws IOException {
        try (InputStream stream = Render2GameTests.class.getResourceAsStream(path)) {
            if (stream == null) throw new IOException("Missing resource " + path);
            return JsonParser.parseReader(new java.io.InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
