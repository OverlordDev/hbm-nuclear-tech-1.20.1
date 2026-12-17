package com.hbm.port.client.tesr;

import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.bomb.ExplosivesRegistration;
import com.hbm.port.block.bomb.PrimedExplosiveEntity;
import com.hbm.port.block.bomb.nuke.NukeBomb2Registration;
import com.hbm.port.block.bomb.nuke.NukeCloud;
import com.hbm.port.block.bomb.nuke.NukeCustomNuke;
import com.hbm.port.block.bomb.nuke.NukeFallingBomb;
import com.hbm.port.machine.chemical.ChemicalPlantEntity;
import com.hbm.port.machine.chemical.ChemicalPlantRegistration;
import com.hbm.port.machine.mixer.MixerEntity;
import com.hbm.port.machine.mixer.MixerRegistration;
import com.hbm.port.machine.oil.LiquefactorEntity;
import com.hbm.port.machine.oil.LiquefactorRegistration;
import com.hbm.port.machine.oil.RefineryEntity;
import com.hbm.port.machine.oil.RefineryRegistration;
import com.hbm.port.machine.oil.SolidifierEntity;
import com.hbm.port.machine.sawmill.SawmillEntity;
import com.hbm.port.machine.sawmill.SawmillItem;
import com.hbm.port.machine.sawmill.SawmillRegistration;
import com.hbm.port.machine.welder.ArcWelderEntity;
import com.hbm.port.machine.welder.WelderRegistration;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Dedicated-server contract tests for the render3 slice (fourteen machine TESR targets and
 * five entity renderer targets). As with clienttesr1/render2, the renderer classes are
 * client-only and verified from compiled bytes and assets; the newly synced block entity
 * state, the entity data sync and the client tick choreography are driven directly through
 * the real classes. Live in-client rendering cannot be exercised by this suite.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Render3GameTests {
    private static final String PKG = "/com/hbm/port/client/tesr/";

    private static final Map<String, String> HASHES = new LinkedHashMap<>();

    static {
        HASHES.put("models/machines/silex.obj", "8287873fbe5a25db4bf576aa37ec1cfb46261786932da9f7600cb61bc7e52c0b");
        HASHES.put("textures/models/machines/silex.png", "c578dc1d960682596c7a3ab4db1cdc20fa2f2f8ba941be1fcfb271e8d4eb2ad2");
        HASHES.put("models/machines/gascent.obj", "f9c08c7b59c6e7fcc26af1f30aab79e0b0838fe31a28a4e572e097f9984ba22c");
        HASHES.put("textures/models/machines/gascent.png", "329a4ba967effbc6768f5edd398b04ae7835aec94bd100efba211dd03bb0e48d");
        HASHES.put("models/machines/electrolyser.obj", "cfb15d873d15e30c3de58ae1ed581b2ccd67d68ced5dbb5de918423fefa30056");
        HASHES.put("textures/models/machines/electrolyser.png", "6f97739b3d72225e4a40db14740b09a4598355c603726509775a228cf2d0d8d9");
        HASHES.put("models/machines/arc_welder.obj", "8c8f76e65ebf31d602a966ed046a67e810ba7c9de2ca9a76fc177b87b2a1c55c");
        HASHES.put("textures/models/machines/arc_welder.png", "18f793ff4c7254f00f3541a90df342c0ed1de6994d37574c028d3818ef39119d");
        HASHES.put("models/machines/mixer.obj", "323d0f8496ebbc33ceee0f426fc3c76d8eff48c3e37c69b8e32d07ed4ce0bff2");
        HASHES.put("textures/models/machines/mixer.png", "725e27ba5a16e753765df3e05649f77058e4ab4af3bf50c2063dea16500eb03e");
        HASHES.put("models/machines/liquefactor.obj", "4d5c13ec307028bba1054fb0b3f7023728bdb37ade2da986afd0bb82e4f29a55");
        HASHES.put("textures/models/machines/liquefactor.png", "9e59dc7331958cfedac9b07293e887e67b3732e3785fc7a250e291d49425f0cb");
        HASHES.put("models/machines/solidifier.obj", "5bdb083d08f16010acf42a2d7718df0841820fcba8895062e13ef3c77781573d");
        HASHES.put("textures/models/machines/solidifier.png", "65bb688957628bfc456b9d128eca57c0a0ebdfedb188a3c6f0e9944cb895b764");
        HASHES.put("models/machines/chemical_plant.obj", "58eba19d66083c169d8037c1d3861b4db0d0a3d3229668d2b227d2b6baf7bb29");
        HASHES.put("textures/models/machines/chemical_plant.png", "91c008b0ee54d6656ea2bff424b66dade01feac51103c99d1b8d119d17a61f7c");
        HASHES.put("textures/models/machines/chemical_plant_fluid.png", "aa175d27d6c7d91abf5461ddaea8ad5b59b1072f93e01be66917c6cc9bdafe38");
        HASHES.put("models/refinery.obj", "56cc4460c6e3afad47e32c1be3e51f761db3e43c34c43efbe1d85740ff130c12");
        HASHES.put("models/refinery_exploded.obj", "5dad32cd64d300c9c713f93888ce2ac8d72592586eaaa072c8879514c24e7a73");
        HASHES.put("textures/models/refinery.png", "478e6c1dee583808eec49b77e264de3840ab6c1386198fe63e6a98f466d9012c");
        HASHES.put("models/machines/catalytic_cracker.obj", "59fe62d0381a7bd696a988b4b15dade02aa3e57cbe0d70b35a8fea5016389700");
        HASHES.put("textures/models/machines/catalytic_cracker.png", "d5d2db4ce940a364d7cc621c365ca3493bb4410a83191b78a3ab3b27105b2dfe");
        HASHES.put("models/machines/fraction_tower.obj", "63892db368dc578a7c75daf61322ba643dc29a0d637390f0c8bfa940587ba951");
        HASHES.put("textures/models/machines/fraction_tower.png", "454f92d2ad26bf2dd7ea85c9f7ace7ee077abe1ce788056e4b7cc5ec6e677806");
        HASHES.put("models/sphere_new.obj", "1f14fd50cf98c72f08f4ddceceb689620be80675aeadfe500f2d9dfdd44e263d");
        HASHES.put("models/sphere.obj", "6f5b81d13eaaa18b85a3927a12560eb7d1f927e465c1aa6e02dffe890bde8bf0");
        HASHES.put("models/machines/centrifuge.obj", "0c6b172e47eb30b8b2cb63a7eda0e94a1023fec683b6bc52a8c6fe67882748e2");
        HASHES.put("textures/models/machines/centrifuge.png", "28f39a5bbe7634f55b9b1d171e904972fba0d8dda86d1919f894c3e75c871444");
        HASHES.put("models/machines/arc_furnace.obj", "fcd3e0f0266e501a88eae7ebaef5a6491314521cb161ebf90bd56a89eae68a31");
        HASHES.put("textures/models/machines/arc_furnace.png", "bd959d2cda4ebffcfabaa6dc5b14d57e9174c2f3775fc35dc9f28cae190dd543");
        HASHES.put("models/machines/sawmill.obj", "3f78f3430f634356314305529efdb0f5442b0580a1ec80b936780f47863e9d0f");
        HASHES.put("textures/models/machines/sawmill.png", "aec501871f8d8cb4f68d6f2ca0247068a8762ca7246a665a41daf8b56ceac271");
    }

    private static final List<String> SUPPLEMENTARY_ASSETS = List.of(
            "textures/models/machines/chemical_plant_fluid.png",
            "models/refinery_exploded.obj",
            "models/sphere_new.obj",
            "models/sphere.obj",
            "models/lilboy1.obj",
            "textures/models/customnuke.png");

    private static final List<String> BLOCK_IDS = List.of(
            "machine_silex", "machine_centrifuge", "machine_gascent", "machine_electrolyser",
            "machine_arc_welder", "machine_mixer", "machine_liquefactor", "machine_solidifier",
            "machine_chemical_plant", "machine_arc_furnace", "machine_refinery",
            "machine_catalytic_cracker", "machine_fraction_tower", "machine_sawmill");

    private static final Map<String, String> BLOCK_PARTICLES = Map.ofEntries(
            Map.entry("machine_silex", "hbm:block/block_steel"),
            Map.entry("machine_centrifuge", "hbm:block/block_steel"),
            Map.entry("machine_gascent", "hbm:block/block_steel"),
            Map.entry("machine_electrolyser", "hbm:block/block_steel_machine"),
            Map.entry("machine_arc_welder", "hbm:block/block_steel"),
            Map.entry("machine_mixer", "hbm:block/block_steel"),
            Map.entry("machine_liquefactor", "hbm:block/block_steel_machine"),
            Map.entry("machine_solidifier", "hbm:block/block_steel_machine"),
            Map.entry("machine_chemical_plant", "hbm:block/block_steel"),
            Map.entry("machine_arc_furnace", "hbm:block/block_steel"),
            Map.entry("machine_refinery", "hbm:block/machine_refinery"),
            Map.entry("machine_catalytic_cracker", "hbm:block/block_steel"),
            Map.entry("machine_fraction_tower", "hbm:block/block_steel"),
            Map.entry("machine_sawmill", "hbm:block/block_steel"));

    private static final List<String> ITEM_FORM_IDS = List.of(
            "machine_centrifuge", "machine_gascent", "machine_electrolyser", "machine_mixer",
            "machine_arc_welder", "machine_chemical_plant", "machine_arc_furnace", "machine_sawmill",
            "machine_assembly_machine", "machine_annihilator", "machine_assembly_factory",
            "machine_catalytic_cracker", "machine_catalytic_reformer", "machine_diesel", "machine_fel",
            "machine_flare", "machine_fracking_tower", "machine_fraction_tower", "machine_large_turbine",
            "machine_liquefactor", "machine_lpw2", "machine_pumpjack", "machine_radar_large", "machine_refinery",
            "machine_rtg", "machine_silex", "machine_soldering_station", "machine_solidifier", "machine_zirnox");

    private static boolean objHasGroup(String mesh, String group) {
        try (InputStream stream = Render3GameTests.class.getResourceAsStream("/assets/hbm/" + mesh)) {
            if (stream == null) return false;
            for (String line : new String(stream.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] fields = line.trim().split("\\s+");
                if (fields.length > 1 && (fields[0].equals("o") || fields[0].equals("g")) && fields[1].equals(group)) return true;
            }
            return false;
        } catch (IOException e) {
            return false;
        }
    }

    @GameTest(template = "empty", batch = "render3")
    public static void rendererClassBytesPresent(GameTestHelper helper) throws IOException {
        List<String> names = new ArrayList<>(List.of("Render3BaseRenderer", "ClientRender3Client",
                "ClientRender3Mapping", "Render3ItemSpecs", "Render3Items", "Render3ItemRenderer",
                "Render3BlockItem"));
        for (var entry : ClientRender3Mapping.ENTRIES) names.add(entry.portRenderer());
        for (var entry : ClientRender3Mapping.ENTITIES) names.add(entry.portRenderer());
        Set<String> seen = new TreeSet<>();
        for (String name : names) {
            if (!seen.add(name)) continue;
            try (InputStream stream = Render3GameTests.class.getResourceAsStream(PKG + name + ".class")) {
                helper.assertTrue(stream != null, "Missing compiled renderer class " + name);
                helper.assertTrue(stream.readAllBytes().length > 100, "Renderer class " + name + " looks empty");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "render3")
    public static void registrationClassReferencesRenderers(GameTestHelper helper) throws IOException {
        String constants = classText("ClientRender3Client.class");
        helper.assertTrue(constants.contains("registerBlockEntityRenderer"), "ClientRender3Client does not register block entity renderers");
        helper.assertTrue(constants.contains("registerEntityRenderer"), "ClientRender3Client does not register entity renderers");
        helper.assertTrue(constants.contains("FMLConstructModEvent"), "ClientRender3Client has no construct self-registration");
        helper.assertTrue(constants.contains("Dist"), "ClientRender3Client is not dist-guarded");
        helper.assertTrue(constants.contains("register"), "ClientRender3Client has no merge entry point");
        Set<String> renderers = new TreeSet<>();
        for (var entry : ClientRender3Mapping.ENTRIES) renderers.add(entry.portRenderer());
        for (var entry : ClientRender3Mapping.ENTITIES) renderers.add(entry.portRenderer());
        for (String renderer : renderers) {
            helper.assertTrue(constants.contains(renderer), "ClientRender3Client does not reference " + renderer);
        }
        for (var entry : ClientRender3Mapping.ENTRIES) {
            helper.assertTrue(constants.contains(entry.blockEntityId()), "ClientRender3Client does not reference " + entry.blockEntityId());
        }
        for (var entry : ClientRender3Mapping.ENTITIES) {
            helper.assertTrue(constants.contains(entry.entityId()), "ClientRender3Client does not reference " + entry.entityId());
        }
        helper.assertTrue(ClientRender3Mapping.ENTRIES.size() == 14, "Expected 14 block entity mappings, got " + ClientRender3Mapping.ENTRIES.size());
        helper.assertTrue(ClientRender3Mapping.ENTITIES.size() == 5, "Expected 5 entity mappings, got " + ClientRender3Mapping.ENTITIES.size());
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "render3")
    public static void assetsByteIdentical(GameTestHelper helper) throws IOException {
        for (var hash : HASHES.entrySet()) {
            String actual = sha256("/assets/hbm/" + hash.getKey());
            helper.assertTrue(hash.getValue().equals(actual),
                    "Asset " + hash.getKey() + " differs from the 1.7.10 original (expected " + hash.getValue() + ", got " + actual + ")");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "render3")
    public static void mappingResolvesIds(GameTestHelper helper) {
        Set<String> seenBlocks = new TreeSet<>();
        for (var entry : ClientRender3Mapping.ENTRIES) {
            helper.assertTrue(seenBlocks.add(entry.blockEntityId()), "Duplicate block entity id " + entry.blockEntityId());
            var type = ForgeRegistries.BLOCK_ENTITY_TYPES.getValue(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, entry.blockEntityId()));
            helper.assertTrue(type != null, "No block entity type hbm:" + entry.blockEntityId() + " for " + entry.portRenderer());
            helper.assertTrue(ForgeRegistries.BLOCKS.getValue(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, entry.blockEntityId())) != null,
                    "No block hbm:" + entry.blockEntityId());
            helper.assertTrue(ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, entry.blockEntityId())) != null,
                    "No item hbm:" + entry.blockEntityId());
        }
        for (var entry : ClientRender3Mapping.ENTITIES) {
            var type = ForgeRegistries.ENTITY_TYPES.getValue(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, entry.entityId()));
            helper.assertTrue(type != null, "No entity type hbm:" + entry.entityId() + " for " + entry.portRenderer());
        }
        helper.assertTrue(Render3ItemSpecs.SPECS.size() == 37, "Expected 37 item specs, got " + Render3ItemSpecs.SPECS.size());
        for (var spec : Render3ItemSpecs.SPECS) {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, spec.id());
            helper.assertTrue(ForgeRegistries.ITEMS.getValue(id) != null, "No item hbm:" + spec.id() + " for its spec");
            helper.assertTrue(ForgeRegistries.BLOCKS.getValue(id) != null, "No block hbm:" + spec.id() + " for its spec");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "render3")
    public static void mappingAssetsExist(GameTestHelper helper) {
        for (var entry : ClientRender3Mapping.ENTRIES) {
            helper.assertTrue(Render3GameTests.class.getResource("/assets/hbm/" + entry.model()) != null,
                    "Missing model " + entry.model() + " for " + entry.portRenderer());
            helper.assertTrue(Render3GameTests.class.getResource("/assets/hbm/" + entry.texture()) != null,
                    "Missing texture " + entry.texture() + " for " + entry.portRenderer());
        }
        for (var entry : ClientRender3Mapping.ENTITIES) {
            if (entry.model() != null) {
                helper.assertTrue(Render3GameTests.class.getResource("/assets/hbm/" + entry.model()) != null,
                        "Missing model " + entry.model() + " for " + entry.portRenderer());
            }
            if (entry.texture() != null) {
                helper.assertTrue(Render3GameTests.class.getResource("/assets/hbm/" + entry.texture()) != null,
                        "Missing texture " + entry.texture() + " for " + entry.portRenderer());
            }
        }
        for (var spec : Render3ItemSpecs.SPECS) {
            for (Object step : spec.common()) {
                if (step instanceof Render3ItemSpecs.Part part) {
                    helper.assertTrue(Render3GameTests.class.getResource("/assets/hbm/" + part.mesh()) != null,
                            "Missing spec model " + part.mesh() + " for " + spec.id());
                    helper.assertTrue(Render3GameTests.class.getResource("/assets/hbm/" + part.tex()) != null,
                            "Missing spec texture " + part.tex() + " for " + spec.id());
                    helper.assertTrue(part.part() == null || objHasGroup(part.mesh(), part.part()),
                            "No group " + part.part() + " in " + part.mesh() + " for " + spec.id());
                }
            }
        }
        for (String asset : SUPPLEMENTARY_ASSETS) {
            helper.assertTrue(Render3GameTests.class.getResource("/assets/hbm/" + asset) != null, "Missing asset " + asset);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "render3")
    public static void itemAndBlockModels(GameTestHelper helper) throws IOException {
        for (String id : BLOCK_IDS) {
            var block = jsonOf("/assets/hbm/models/block/" + id + ".json");
            helper.assertTrue("minecraft:block/block".equals(block.get("parent").getAsString()),
                    "Block model " + id + " parent is " + block.get("parent").getAsString() + ", expected the empty TESR model");
            helper.assertTrue(BLOCK_PARTICLES.get(id).equals(block.getAsJsonObject("textures").get("particle").getAsString()),
                    "Block model " + id + " particle differs from its original texture");
        }
        for (var spec : Render3ItemSpecs.SPECS) {
            var json = jsonOf("/assets/hbm/models/item/" + spec.id() + ".json");
            helper.assertTrue("minecraft:builtin/entity".equals(json.get("parent").getAsString()),
                    "Item model " + spec.id() + " parent is " + json.get("parent").getAsString() + ", expected builtin/entity");
            helper.assertTrue(spec.particle().equals(json.getAsJsonObject("textures").get("particle").getAsString()),
                    "Item model " + spec.id() + " particle differs from its spec");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "render3")
    public static void blockEntitiesAndItemHooks(GameTestHelper helper) {
        for (String id : ITEM_FORM_IDS) {
            var item = ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, id));
            helper.assertTrue(item instanceof Render3BlockItem, "Item hbm:" + id + " is not a Render3BlockItem");
        }
        helper.assertTrue(ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "machine_sawmill")) instanceof SawmillItem,
                "machine_sawmill is not a SawmillItem");
        // Machine cores placed server-side tick with their block entities present (no renderer).
        helper.setBlock(new BlockPos(1, 1, 1), MixerRegistration.MACHINE_MIXER.get().defaultBlockState());
        helper.setBlock(new BlockPos(3, 1, 1), com.hbm.port.machine.centrifuge.CentrifugeRegistration.CENTRIFUGE.get().defaultBlockState());
        helper.setBlock(new BlockPos(5, 1, 1), SawmillRegistration.SAWMILL.get().defaultBlockState());
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getBlockEntity(new BlockPos(1, 1, 1)) instanceof MixerEntity, "Mixer block entity missing after ticking");
            helper.assertTrue(helper.getBlockEntity(new BlockPos(3, 1, 1)) instanceof com.hbm.port.machine.centrifuge.CentrifugeEntity,
                    "Centrifuge block entity missing after ticking");
            helper.assertTrue(helper.getBlockEntity(new BlockPos(5, 1, 1)) instanceof SawmillEntity, "Sawmill block entity missing after ticking");
        });
    }

    @GameTest(template = "empty", batch = "render3")
    public static void renderSyncRoundTrips(GameTestHelper helper) {
        // Mixer: wasOn + three tanks in the update tag, client rotation (+20/tick, wrap).
        BlockState mixerState = MixerRegistration.MACHINE_MIXER.get().defaultBlockState();
        MixerEntity mixer = new MixerEntity(BlockPos.ZERO, mixerState);
        mixer.wasOn = true;
        mixer.tanks[0].setTankType(HbmFluids.WATER);
        mixer.tanks[0].setFill(1000);
        mixer.tanks[2].setTankType(HbmFluids.WATER);
        mixer.tanks[2].setFill(500);
        CompoundTag mixerTag = mixer.getUpdateTag();
        MixerEntity mixerClient = new MixerEntity(BlockPos.ZERO, mixerState);
        mixerClient.handleUpdateTag(mixerTag);
        helper.assertTrue(mixerClient.wasOn, "Mixer wasOn not synced");
        helper.assertTrue(mixerClient.tanks[0].getFill() == 1000 && mixerClient.tanks[2].getFill() == 500
                && mixerClient.tanks[2].getTankType() == HbmFluids.WATER, "Mixer tanks not synced");
        mixerClient.clientTick();
        helper.assertTrue(mixerClient.rotation == 20F && mixerClient.prevRotation == 0F, "Mixer rotation did not advance 20 degrees");
        mixerClient.rotation = 350F;
        mixerClient.prevRotation = 0F;
        mixerClient.clientTick();
        helper.assertTrue(mixerClient.rotation == 10F && mixerClient.prevRotation == -10F, "Mixer rotation wrap differs");
        MixerEntity mixerLoaded = new MixerEntity(BlockPos.ZERO, mixerState);
        mixerLoaded.load(mixerTag);
        helper.assertTrue(mixerLoaded.wasOn && mixerLoaded.tanks[2].getFill() == 500, "Mixer load path lost render sync fields");

        // Sawmill: heat sync drives the client spin; wrap mirrors the original branch.
        BlockState sawState = SawmillRegistration.SAWMILL.get().defaultBlockState();
        SawmillEntity saw = new SawmillEntity(BlockPos.ZERO, sawState);
        saw.heat = 300;
        CompoundTag sawTag = saw.getUpdateTag();
        SawmillEntity sawClient = new SawmillEntity(BlockPos.ZERO, sawState);
        sawClient.load(sawTag);
        helper.assertTrue(sawClient.hasBlade && sawClient.heat == 300, "Sawmill heat/hasBlade not synced");
        sawClient.clientTick();
        helper.assertTrue(sawClient.spin == 25F && sawClient.lastSpin == 0F, "Sawmill spin momentum differs");
        sawClient.spin = 350F;
        sawClient.lastSpin = 0F;
        sawClient.heat = 300;
        sawClient.clientTick();
        helper.assertTrue(sawClient.spin == 15F && sawClient.lastSpin == -10F, "Sawmill spin wrap differs");

        // Chemical plant: didProcess + averaged recipe colour sync, client anim++.
        BlockState chemState = ChemicalPlantRegistration.MACHINE_CHEMICAL_PLANT.get().defaultBlockState();
        ChemicalPlantEntity chem = new ChemicalPlantEntity(BlockPos.ZERO, chemState);
        chem.didProcess = true;
        chem.renderColorR = 10;
        chem.renderColorG = 20;
        chem.renderColorB = 30;
        chem.renderColors = 2;
        CompoundTag chemTag = chem.getUpdateTag();
        ChemicalPlantEntity chemClient = new ChemicalPlantEntity(BlockPos.ZERO, chemState);
        chemClient.handleUpdateTag(chemTag);
        helper.assertTrue(chemClient.didProcess && chemClient.renderColors == 2
                && chemClient.renderColorR == 10 && chemClient.renderColorG == 20 && chemClient.renderColorB == 30,
                "Chemical plant render sync fields not fed from the update tag");
        chemClient.clientTick();
        helper.assertTrue(chemClient.prevAnim == 0 && chemClient.anim == 1, "Chemical plant anim did not start while didProcess");
        chemClient.clientTick();
        helper.assertTrue(chemClient.prevAnim == 1 && chemClient.anim == 2, "Chemical plant anim did not continue");
        chemClient.didProcess = false;
        chemClient.clientTick();
        helper.assertTrue(chemClient.prevAnim == 2 && chemClient.anim == 2, "Chemical plant anim moved while idle");
        ChemicalPlantEntity chemLoaded = new ChemicalPlantEntity(BlockPos.ZERO, chemState);
        chemLoaded.load(chemTag);
        helper.assertTrue(chemLoaded.didProcess && chemLoaded.renderColors == 2 && chemLoaded.renderColorB == 30,
                "Chemical plant load path lost render sync fields");

        // Arc welder: display item sync + clearing when no recipe is present.
        BlockState welderState = WelderRegistration.MACHINE_ARC_WELDER.get().defaultBlockState();
        ArcWelderEntity welder = new ArcWelderEntity(BlockPos.ZERO, welderState);
        welder.renderDisplay = new ItemStack(Items.IRON_INGOT, 1);
        CompoundTag welderTag = welder.getUpdateTag();
        ArcWelderEntity welderClient = new ArcWelderEntity(BlockPos.ZERO, welderState);
        welderClient.handleUpdateTag(welderTag);
        helper.assertTrue(welderClient.renderDisplay.is(Items.IRON_INGOT) && welderClient.renderDisplay.getCount() == 1,
                "Arc welder display item not synced");
        ArcWelderEntity welderLoaded = new ArcWelderEntity(BlockPos.ZERO, welderState);
        welderLoaded.load(welderTag);
        helper.assertTrue(welderLoaded.renderDisplay.is(Items.IRON_INGOT), "Arc welder load path lost display item");

        // Refinery: explode flag survives the full save/update tag.
        BlockState refineryState = RefineryRegistration.MACHINE_REFINERY.get().defaultBlockState();
        RefineryEntity refinery = new RefineryEntity(BlockPos.ZERO, refineryState);
        refinery.explode();
        helper.assertTrue(refinery.hasExploded && refinery.onFire, "Refinery explode did not set flags");
        RefineryEntity refineryClient = new RefineryEntity(BlockPos.ZERO, refineryState);
        refineryClient.load(refinery.getUpdateTag());
        helper.assertTrue(refineryClient.hasExploded && refineryClient.onFire, "Refinery exploded state not synced");

        // Liquefactor / solidifier: tank type + fill sync.
        BlockState liqState = LiquefactorRegistration.MACHINE_LIQUEFACTOR.get().defaultBlockState();
        LiquefactorEntity liq = new LiquefactorEntity(BlockPos.ZERO, liqState);
        liq.tank.setTankType(HbmFluids.WATER);
        liq.tank.setFill(4321);
        CompoundTag liqTag = liq.getUpdateTag();
        LiquefactorEntity liqClient = new LiquefactorEntity(BlockPos.ZERO, liqState);
        liqClient.handleUpdateTag(liqTag);
        helper.assertTrue(liqClient.tank.getTankType() == HbmFluids.WATER && liqClient.tank.getFill() == 4321,
                "Liquefactor tank not synced");
        LiquefactorEntity liqLoaded = new LiquefactorEntity(BlockPos.ZERO, liqState);
        liqLoaded.load(liqTag);
        helper.assertTrue(liqLoaded.tank.getFill() == 4321, "Liquefactor load path lost tank sync");

        BlockState solState = LiquefactorRegistration.MACHINE_SOLIDIFIER.get().defaultBlockState();
        SolidifierEntity solidifier = new SolidifierEntity(BlockPos.ZERO, solState);
        solidifier.tank.setTankType(HbmFluids.WATER);
        solidifier.tank.setFill(1234);
        CompoundTag solTag = solidifier.getUpdateTag();
        SolidifierEntity solidClient = new SolidifierEntity(BlockPos.ZERO, solState);
        solidClient.handleUpdateTag(solTag);
        helper.assertTrue(solidClient.tank.getTankType() == HbmFluids.WATER && solidClient.tank.getFill() == 1234,
                "Solidifier tank not synced");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "render3")
    public static void entitySyncRoundTrips(GameTestHelper helper) {
        var level = helper.getLevel();
        // Falling nuke: original pitch drop + facing entity-data sync + NBT round trip.
        NukeFallingBomb falling = new NukeFallingBomb(level,
                new NukeCustomNuke.Levels(1F, 0F, 0F, 0F, 0F, 0F, 0F));
        helper.assertTrue(falling.getXRot() == 90F && falling.getYRot() == 90F, "Falling nuke did not start at pitch/yaw 90");
        falling.rotation();
        helper.assertTrue(falling.xRotO == 90F && falling.getXRot() == 88F, "Falling nuke pitch did not drop 2 degrees");
        falling.setFacing(4);
        helper.assertTrue(falling.getFacing() == 4, "Falling nuke facing not stored in entity data");
        CompoundTag fallingTag = falling.saveWithoutId(new CompoundTag());
        NukeFallingBomb fallingRestored = new NukeFallingBomb(NukeBomb2Registration.FALLING_BOMB.get(), level);
        fallingRestored.load(fallingTag);
        helper.assertTrue(fallingRestored.getFacing() == 4, "Falling nuke facing not restored from NBT");
        falling.discard();
        fallingRestored.discard();

        // Nuke cloud: synced type/maxAge + client-visible age/scale markers.
        NukeCloud cloud = new NukeCloud(NukeBomb2Registration.CLOUD_FLEIJA.get(), level);
        cloud.setCloudType(NukeCloud.CloudType.SOLINIUM);
        cloud.setMaxAge(42);
        CompoundTag cloudTag = cloud.saveWithoutId(new CompoundTag());
        NukeCloud cloudRestored = new NukeCloud(NukeBomb2Registration.CLOUD_SOLINIUM.get(), level);
        cloudRestored.load(cloudTag);
        helper.assertTrue(cloudRestored.getCloudType() == NukeCloud.CloudType.SOLINIUM && cloudRestored.getMaxAge() == 42,
                "Nuke cloud type/maxAge not round-tripped");
        NukeCloud fleija = new NukeCloud(NukeBomb2Registration.CLOUD_FLEIJA.get(), level);
        fleija.setCloudType(NukeCloud.CloudType.FLEIJA);
        fleija.setMaxAge(42);
        fleija.tick();
        helper.assertTrue(fleija.getAge() == 1 && fleija.getScale() == 1, "Nuke cloud age/scale markers did not advance");
        fleija.discard();
        cloud.discard();
        cloudRestored.discard();

        // Primed explosive: fuse synced through entity data every server tick.
        PrimedExplosiveEntity primed = new PrimedExplosiveEntity(level, 0.5D, 120D, 0.5D, null,
                ExplosivesRegistration.C4.get());
        primed.fuse = 10;
        primed.tick();
        helper.assertTrue(primed.fuse == 9 && primed.getSyncedFuse() == 9,
                "Primed explosive fuse was not synced through entity data");
        primed.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "render3")
    public static void serverSafeClassesLoad(GameTestHelper helper) throws Exception {
        helper.assertTrue(Class.forName("com.hbm.port.client.tesr.ClientRender3Mapping") != null,
                "ClientRender3Mapping did not load on the server");
        helper.assertTrue(Class.forName("com.hbm.port.client.tesr.Render3ItemSpecs") != null,
                "Render3ItemSpecs did not load on the server");
        helper.assertTrue(Class.forName("com.hbm.port.client.tesr.Render3BlockItem") != null,
                "Render3BlockItem did not load on the server");
        String specText = classText("Render3ItemSpecs.class");
        helper.assertTrue(!specText.contains("net/minecraft/client"), "Render3ItemSpecs references client classes");
        String mappingText = classText("ClientRender3Mapping.class");
        helper.assertTrue(!mappingText.contains("net/minecraft/client"), "ClientRender3Mapping references client classes");
        helper.assertTrue(ClientRender3Mapping.ENTRIES.stream().map(ClientRender3Mapping.Entry::originalRenderer).distinct().count() == 13,
                "Original block renderer names are not 13 distinct classes");
        helper.assertTrue(ClientRender3Mapping.ENTITIES.stream().map(ClientRender3Mapping.EntityEntry::originalRenderer).distinct().count() == 5,
                "Original entity renderer names are not 5 distinct classes");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "render3")
    public static void specSpotValues(GameTestHelper helper) {
        var centrifuge = Render3ItemSpecs.forId("machine_centrifuge");
        helper.assertTrue(centrifuge != null && centrifuge.inv().size() == 2 && centrifuge.common().size() == 1,
                "machine_centrifuge spec shape changed");
        var gascent = Render3ItemSpecs.forId("machine_gascent");
        helper.assertTrue(gascent != null && gascent.common().size() == 1
                && ((Render3ItemSpecs.Part) gascent.common().get(0)).part().equals("Centrifuge"),
                "machine_gascent spec should draw the Centrifuge group");
        var electrolyser = Render3ItemSpecs.forId("machine_electrolyser");
        helper.assertTrue(electrolyser != null && electrolyser.particle().equals("hbm:block/block_steel_machine"),
                "machine_electrolyser particle changed");
        var mixer = Render3ItemSpecs.forId("machine_mixer");
        helper.assertTrue(mixer != null && mixer.common().size() == 3, "machine_mixer spec shape changed");
        var plant = Render3ItemSpecs.forId("machine_chemical_plant");
        helper.assertTrue(plant != null && plant.common().size() == 6, "machine_chemical_plant spec shape changed");
        var furnace = Render3ItemSpecs.forId("machine_arc_furnace");
        helper.assertTrue(furnace != null && furnace.common().size() == 12, "machine_arc_furnace spec shape changed");
        var sawmill = Render3ItemSpecs.forId("machine_sawmill");
        helper.assertTrue(sawmill != null && sawmill.inv().size() == 2 && sawmill.common().size() == 1,
                "machine_sawmill spec shape changed");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "render3")
    public static void langFragmentsArePresent(GameTestHelper helper) {
        String[] codes = {"de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"};
        Path base = null;
        for (Path candidate : new Path[] {
                Path.of("merge", "render3"), Path.of("..", "merge", "render3"), Path.of("..", "..", "merge", "render3")}) {
            if (Files.isDirectory(candidate)) { base = candidate; break; }
        }
        if (base == null) {
            helper.fail("merge/render3 directory not found from " + Path.of("").toAbsolutePath()); return;
        }
        for (String code : codes) {
            Path file = base.resolve("lang_" + code + ".json");
            try {
                if (!Files.exists(file)) { helper.fail("Missing lang fragment " + file); return; }
                String text = Files.readString(file).trim();
                if (!text.startsWith("{") || !text.endsWith("}")) {
                    helper.fail("Lang fragment " + file + " is not a JSON object"); return;
                }
                JsonParser.parseString(text);
            } catch (Exception e) {
                helper.fail("Could not read lang fragment " + file + ": " + e); return;
            }
        }
        helper.succeed();
    }

    private static String classText(String name) throws IOException {
        try (InputStream stream = Render3GameTests.class.getResourceAsStream(PKG + name)) {
            if (stream == null) throw new IOException("Missing " + name);
            return new String(stream.readAllBytes(), StandardCharsets.ISO_8859_1);
        }
    }

    private static String sha256(String path) throws IOException {
        try (InputStream stream = Render3GameTests.class.getResourceAsStream(path)) {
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
        try (InputStream stream = Render3GameTests.class.getResourceAsStream(path)) {
            if (stream == null) throw new IOException("Missing resource " + path);
            return JsonParser.parseReader(new java.io.InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
