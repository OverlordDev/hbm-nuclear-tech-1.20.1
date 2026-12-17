package com.hbm.port.client.tesr;

import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.assembly.AssemblyRecipes;
import com.hbm.port.machine.fluidutil.CompressorCompactEntity;
import com.hbm.port.machine.fluidutil.CompressorNormalEntity;
import com.hbm.port.machine.fluidutil.CompressorRecipes;
import com.hbm.port.machine.fluidutil.FluidUtilRegistration;
import com.hbm.port.machine.fel.FelEntity;
import com.hbm.port.machine.fel.FelWavelength;
import com.hbm.port.machine.silex.SilexRegistration;
import com.hbm.port.machine.flare.FlareRegistration;
import com.hbm.port.machine.fusion.FusionKlystronCreativeEntity;
import com.hbm.port.machine.fusion.FusionKlystronEntity;
import com.hbm.port.machine.fusion.FusionMhdtEntity;
import com.hbm.port.machine.fusion.FusionRegistration;
import com.hbm.port.machine.fusion.FusionStage2Registration;
import com.hbm.port.machine.fusion.FusionTorusEntity;
import com.hbm.port.machine.oil.OilRegistration;
import com.hbm.port.machine.oil.PumpjackEntity;
import com.hbm.port.machine.oreproc.CrystallizerEntity;
import com.hbm.port.machine.oreproc.OreProcRegistration;
import com.hbm.port.machine.press.PressRecipes;
import com.hbm.port.machine.turbine.IndustrialTurbineEntity;
import com.hbm.port.machine.turbine.TurbineRegistration;
import com.hbm.port.machine.workshop.RotaryFurnaceEntity;
import com.hbm.port.machine.workshop.WorkshopRegistration;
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
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Dedicated-server contract tests for the tesr4 slice. Renderer classes are client-only and
 * verified from compiled bytes and assets; the synced block-entity state, client tick
 * choreography and server-safe construction are driven directly through the real classes.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Tesr4GameTests {
    private static final String PKG = "/com/hbm/port/client/tesr/";

    private static final Map<String, String> HASHES = new LinkedHashMap<>();

    static {
        HASHES.put("models/machines/acidizer.obj", "36a1a7342648d8eb62c862528ca70632c182c8fbfd06e251c294f601e8719f35");
        HASHES.put("textures/models/machines/acidizer.png", "49166a022c4c65a61c09bfbaf3d8fd06bbb9379e1dd8bdc0c06eaa6ad0600284");
        HASHES.put("models/machines/pumpjack.obj", "73b01c8dd5b890be19b6ee1130a6d937d5a2722c454553cbee6ed5e2d0967ffa");
        HASHES.put("textures/models/machines/pumpjack.png", "0e6ee570947ac7eea9a9eaebb276729519b1f2f41a8abebf3392e90f07d33716");
        HASHES.put("models/machines/compressor.obj", "79e4f90feb78a4fe34cad4401ae7b2a8960b441ff7453870bf3ef25ca9a8b02c");
        HASHES.put("textures/models/machines/compressor.png", "baab7eb634271e26ee006d7a5dbd2656893ae8bf642118f88481f4302581024a");
        HASHES.put("models/machines/compressor_compact.obj", "71a9291a5d404f39a41634602980c6078192725ec87622f8f328b0f042592551");
        HASHES.put("textures/models/machines/compressor_compact.png", "5d8a57f8f488d36449f6dd817a883ed1c84d8505e18af14c171f0291b1c43bfa");
        HASHES.put("models/machines/turbine.obj", "4fe10c606ffb800a69e3dce1bc90def628e6a246f110ac7b09e7ea540b92a5b1");
        HASHES.put("textures/models/machines/turbine.png", "ad316c64899bd357479775a786d13c8dbd75cf7b10f8bedaafe0632761c604c9");
        HASHES.put("textures/models/turbofan_blades.png", "abc78231750ac90aeda91e6a65a57666c73a316c16645e08b837f17fa8f86c88");
        HASHES.put("models/machines/industrial_turbine.obj", "d1b9f7ac0241131b580d0fbb93f260fd8a2ab3d9da68653d8b622607aab9e580");
        HASHES.put("textures/models/machines/industrial_turbine.png", "6163d0bc58b37ec61169dd593a625c840f03319e833c4891741754a6db62c974");
        HASHES.put("models/machines/rotary_furnace.obj", "d98de3d85f2d8f5a31a6b3f68208c271d24fd5967bf7a638b07cfde7d1b98582");
        HASHES.put("textures/models/machines/rotary_furnace.png", "67a147edd4eef3d4d48c6a7e744712b5d8f07167c030bbda25d912857cdbc863");
        HASHES.put("models/machines/fel.obj", "31c8f81dcfa031a10ab7fcc236126ba79c2e79494118a3c0a83d731488368886");
        HASHES.put("textures/models/machines/fel.png", "4c7e3eb12af412b3c2bc7526eb0354918b23b6266763abc501e94735f882de19");
        HASHES.put("models/machines/flare_stack.obj", "91a08aded5f658aab4e88eaaabd86252da3053273d95e75b823b069a2d076d25");
        HASHES.put("textures/models/machines/flare_stack.png", "e86219db1fae20d4302fececc1b0a8f89ba15e0486da684ee6b0951558b0c5fd");
        HASHES.put("models/fusion/klystron.obj", "4d6be792a567da65e65f33c4b7bef304a3fb782729deb210186c84fbac572640");
        HASHES.put("textures/models/fusion/klystron.png", "f7511850c9b09d52c4dc01df287550c54fc8bb06cb527dae0489a5c041dc9180");
        HASHES.put("textures/models/fusion/klystron_creative.png", "24425baa434eea8a320bc04f59e336bfa19e218211bb5032e3e321cf400063f8");
        HASHES.put("models/fusion/breeder.obj", "dcee465fffc878f4d15204bbe8fb06d77a2a065451f92b7e95e6eb46229d8a78");
        HASHES.put("models/fusion/collector.obj", "437ff7bbe2994e5589dbf16c8cecfc685538e35c9f205d483848e159bf314a7a");
        HASHES.put("models/fusion/boiler.obj", "d0ddabf6acd4130cde1d98d7c30d3b45f1eebe46bb517e4c32b62e6d1b3c1567");
        HASHES.put("models/fusion/mhdt.obj", "58e06e835dc7bad50ed9e48fca92ee8bad109c579e4da3ec85bd7cfb12dd7ae4");
        HASHES.put("models/fusion/coupler.obj", "aff22aced666c17bbf4fc0dbaa2a18ea60a66328f8454cd4b1847d66f6f203f6");
        HASHES.put("models/fusion/torus.obj", "3c8697cec03a60d1d23ed97034930155fdb76408bbf077b3ee73d150b19e90cd");
        HASHES.put("textures/models/fusion/breeder.png", "603e6bac33eb357953041711f605333167e430d94ae4c102efb4cee984509006");
        HASHES.put("textures/models/fusion/collector.png", "a20b94cce54d1d04ca5551de273155640ddcd80096d2ed102ae80eaf60ef5414");
        HASHES.put("textures/models/fusion/boiler.png", "3adce0fa3c9f3e55fce3906ebe97f3c1b300d7596337c1d495d6058c66b7a79f");
        HASHES.put("textures/models/fusion/mhdt.png", "e53a2e98c5a2b2140b3a00289ce4099e56415e840940f5df28de43388c340c23");
        HASHES.put("textures/models/fusion/coupler.png", "98250c895f6e5104de91cf19d0244deb6c958878ff058e8ffc0626773a3e1932");
        HASHES.put("textures/models/fusion/torus.png", "c6e7509750e813d27c2a938ec52efbcebfeaa32fb45b3d28db310c159bb63a87");
        HASHES.put("textures/models/fusion/plasma.png", "4276acb170b1a327ccd65edf2bfe81dc39eabf095a770bad9f96bd39da2493ce");
        HASHES.put("textures/models/fusion/plasma_glow.png", "5c77727742c12a350a7ae46bd10c78958b05414a1d8d3b365710d2ab0585f772");
        HASHES.put("textures/models/fusion/plasma_sparkle.png", "5fb774b2571ed02fb3e64ad4880c131e4293420a28ade2d612e9d24aa8ea7853");
        HASHES.put("models/machines/derrick.obj", "19a44f354d71a562f43f3fcd2120f1e8775bd7197e2b890b77c69a50cda2c34c");
        HASHES.put("textures/models/machines/derrick.png", "b754c610d10f0ae6dafa48c34d724e9ba494be1b201edb5f7e5bff4393db785a");
        HASHES.put("models/blocks/geiger_counter.obj", "bd6d996c30877596f69d67429ae1b481aedc1e57ebb7626aee60794139911d90");
        HASHES.put("textures/blocks/geiger.png", "6b40dcf51e075585956e6e284a2d8f705b80d18d1bc37bdc092cfa4605fb2502");
        HASHES.put("textures/gui/fluids/peroxide.png", "5a91bb90ecee7419b82325bcde94a1e69ba20afd28940aceec2ff1744a20993a");
    }

    private static final Map<String, String> BLOCK_PARTICLES = Map.ofEntries(
            Map.entry("machine_crystallizer", "hbm:block/machine_crystallizer"),
            Map.entry("machine_compressor", "hbm:block/block_steel_machine"),
            Map.entry("machine_compressor_compact", "hbm:block/block_steel_machine"),
            Map.entry("machine_pumpjack", "hbm:block/block_steel"),
            Map.entry("machine_large_turbine", "hbm:block/machine_large_turbine"),
            Map.entry("machine_industrial_turbine", "hbm:block/block_steel"),
            Map.entry("machine_rotary_furnace", "hbm:block/brick_fire"),
            Map.entry("machine_fel", "hbm:block/block_steel"),
            Map.entry("machine_flare", "hbm:block/block_steel"),
            Map.entry("fusion_klystron", "hbm:block/block_steel"),
            Map.entry("fusion_klystron_creative", "hbm:block/block_steel"),
            Map.entry("fusion_mhdt", "hbm:block/block_steel"),
            Map.entry("fusion_breeder", "hbm:block/block_steel"),
            Map.entry("fusion_collector", "hbm:block/block_steel"),
            Map.entry("fusion_boiler", "hbm:block/block_steel"),
            Map.entry("fusion_coupler", "hbm:block/block_steel"),
            Map.entry("fusion_torus", "hbm:block/block_steel"),
            Map.entry("machine_well", "hbm:block/utility/derrick"),
            Map.entry("geiger", "hbm:block/geiger"));

    private static final List<String> RENDER3_ITEM_IDS = List.of(
            "machine_pumpjack", "machine_large_turbine", "machine_fel", "machine_flare");

    @GameTest(template = "empty", batch = "tesr4")
    public static void rendererClassBytesPresent(GameTestHelper helper) throws IOException {
        List<String> names = new ArrayList<>(List.of("ClientRender4Client", "ClientRender4Mapping",
                "Render4ItemSpecs", "Render4Items", "Render4ItemRenderer", "Render4BlockItem"));
        for (var entry : ClientRender4Mapping.ENTRIES) names.add(entry.portRenderer());
        Set<String> seen = new TreeSet<>();
        for (String name : names) {
            if (!seen.add(name)) continue;
            try (InputStream stream = Tesr4GameTests.class.getResourceAsStream(PKG + name + ".class")) {
                helper.assertTrue(stream != null, "Missing compiled renderer class " + name);
                helper.assertTrue(stream.readAllBytes().length > 100, "Renderer class " + name + " looks empty");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "tesr4")
    public static void registrationReferencesAllRenderers(GameTestHelper helper) throws IOException {
        String constants = classText("ClientRender4Client.class");
        helper.assertTrue(constants.contains("registerBlockEntityRenderer"), "no block entity renderer registration");
        helper.assertTrue(constants.contains("FMLConstructModEvent"), "no construct self-registration");
        helper.assertTrue(constants.contains("Dist"), "not dist-guarded");
        helper.assertTrue(constants.contains("register"), "no merge entry point");
        Set<String> renderers = new TreeSet<>();
        Set<String> originals = new TreeSet<>();
        for (var entry : ClientRender4Mapping.ENTRIES) {
            renderers.add(entry.portRenderer());
            originals.add(entry.originalRenderer());
            helper.assertTrue(constants.contains(entry.portRenderer()), "client class does not reference " + entry.portRenderer());
            helper.assertTrue(constants.contains(entry.blockEntityId()), "client class does not reference " + entry.blockEntityId());
        }
        helper.assertTrue(ClientRender4Mapping.ENTRIES.size() == 19, "Expected 19 registrations, got " + ClientRender4Mapping.ENTRIES.size());
        helper.assertTrue(renderers.size() == 18, "Expected 18 renderer classes, got " + renderers.size());
        helper.assertTrue(originals.size() == 19, "Expected 19 original renderer classes, got " + originals.size());
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "tesr4")
    public static void assetsByteIdentical(GameTestHelper helper) throws IOException {
        for (var hash : HASHES.entrySet()) {
            String actual = sha256("/assets/hbm/" + hash.getKey());
            helper.assertTrue(hash.getValue().equals(actual),
                    "Asset " + hash.getKey() + " differs from the 1.7.10 original (expected " + hash.getValue() + ", got " + actual + ")");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "tesr4")
    public static void mappingResolvesIdsAndAssets(GameTestHelper helper) {
        Set<String> seen = new TreeSet<>();
        for (var entry : ClientRender4Mapping.ENTRIES) {
            helper.assertTrue(seen.add(entry.blockEntityId()), "Duplicate block entity id " + entry.blockEntityId());
            var type = ForgeRegistries.BLOCK_ENTITY_TYPES.getValue(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, entry.blockEntityId()));
            helper.assertTrue(type != null, "No block entity type hbm:" + entry.blockEntityId() + " for " + entry.portRenderer());
            helper.assertTrue(ForgeRegistries.BLOCKS.getValue(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, entry.blockEntityId())) != null,
                    "No block hbm:" + entry.blockEntityId());
            helper.assertTrue(ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, entry.blockEntityId())) != null,
                    "No item hbm:" + entry.blockEntityId());
            helper.assertTrue(Tesr4GameTests.class.getResource("/assets/hbm/" + entry.model()) != null,
                    "Missing model " + entry.model() + " for " + entry.portRenderer());
            helper.assertTrue(Tesr4GameTests.class.getResource("/assets/hbm/" + entry.texture()) != null,
                    "Missing texture " + entry.texture() + " for " + entry.portRenderer());
        }
        for (String asset : ClientRender4Mapping.EXTRA_ASSETS) {
            helper.assertTrue(Tesr4GameTests.class.getResource("/assets/hbm/" + asset) != null, "Missing extra asset " + asset);
        }
        helper.assertTrue(Render4ItemSpecs.SPECS.size() == 15, "Expected 15 item specs, got " + Render4ItemSpecs.SPECS.size());
        for (var spec : Render4ItemSpecs.SPECS) {
            helper.assertTrue(ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, spec.id())) != null,
                    "No item hbm:" + spec.id() + " for its spec");
            for (Object step : spec.common()) {
                if (step instanceof Render4ItemSpecs.Part part) {
                    helper.assertTrue(Tesr4GameTests.class.getResource("/assets/hbm/" + part.mesh()) != null,
                            "Missing spec model " + part.mesh() + " for " + spec.id());
                    helper.assertTrue(Tesr4GameTests.class.getResource("/assets/hbm/" + part.tex()) != null,
                            "Missing spec texture " + part.tex() + " for " + spec.id());
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "tesr4")
    public static void blockAndItemModelsReplaced(GameTestHelper helper) throws IOException {
        for (var entry : ClientRender4Mapping.ENTRIES) {
            String id = entry.blockEntityId();
            var block = jsonOf("/assets/hbm/models/block/" + id + ".json");
            helper.assertTrue("minecraft:block/block".equals(block.get("parent").getAsString()),
                    "Block model " + id + " parent is " + block.get("parent").getAsString());
            helper.assertTrue(BLOCK_PARTICLES.get(id).equals(block.getAsJsonObject("textures").get("particle").getAsString()),
                    "Block model " + id + " particle differs");
            var item = jsonOf("/assets/hbm/models/item/" + id + ".json");
            var spec = Render4ItemSpecs.forId(id);
            if (spec != null) {
                helper.assertTrue("minecraft:builtin/entity".equals(item.get("parent").getAsString()),
                        "Item model " + id + " parent is " + item.get("parent").getAsString());
                helper.assertTrue(spec.particle().equals(item.getAsJsonObject("textures").get("particle").getAsString()),
                        "Item model " + id + " particle differs from its spec");
            } else {
                helper.assertTrue(RENDER3_ITEM_IDS.contains(id), id + " unexpectedly has no item spec");
                helper.assertTrue("minecraft:builtin/entity".equals(item.get("parent").getAsString()),
                        "Item model " + id + " parent is " + item.get("parent").getAsString());
            }
        }
        for (String id : RENDER3_ITEM_IDS) {
            helper.assertTrue(Render4ItemSpecs.forId(id) == null, id + " unexpectedly has an item spec");
            var item = jsonOf("/assets/hbm/models/item/" + id + ".json");
            helper.assertTrue(Render3ItemSpecs.forId(id) != null, id + " should have a render3 item spec");
            helper.assertTrue("minecraft:builtin/entity".equals(item.get("parent").getAsString()),
                    "Item model " + id + " should be drawn by its render3 spec");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "tesr4")
    public static void blockEntitiesConstructServerSafe(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        for (var entry : ClientRender4Mapping.ENTRIES) {
            var block = ForgeRegistries.BLOCKS.getValue(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, entry.blockEntityId()));
            helper.assertTrue(block instanceof EntityBlock, "Block " + entry.blockEntityId() + " is not an EntityBlock");
            BlockState state = block.defaultBlockState();
            BlockEntity be = ((EntityBlock) block).newBlockEntity(pos, state);
            helper.assertTrue(be != null, "Block " + entry.blockEntityId() + " did not construct a block entity");
            var type = ForgeRegistries.BLOCK_ENTITY_TYPES.getValue(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, entry.blockEntityId()));
            helper.assertTrue(type != null && type.isValid(state), "Block entity type does not accept " + entry.blockEntityId());
            var item = ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, entry.blockEntityId()));
            if (RENDER3_ITEM_IDS.contains(entry.blockEntityId())) {
                helper.assertTrue(item != null && !(item instanceof Render4BlockItem),
                        "Item " + entry.blockEntityId() + " should not be a Render4BlockItem");
            } else {
                helper.assertTrue(item instanceof Render4BlockItem, "Item " + entry.blockEntityId() + " is not a Render4BlockItem");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "tesr4")
    public static void crystallizerCompressorSync(GameTestHelper helper) {
        BlockState crysState = OreProcRegistration.MACHINE_CRYSTALLIZER.get().defaultBlockState();
        CrystallizerEntity crys = new CrystallizerEntity(BlockPos.ZERO, crysState);
        crys.isOn = true;
        crys.cycleCount = 3;
        crys.tank.setTankType(HbmFluids.PEROXIDE);
        crys.tank.setFill(4321);
        CompoundTag crysTag = crys.getUpdateTag();
        CrystallizerEntity crysClient = new CrystallizerEntity(BlockPos.ZERO, crysState);
        crysClient.handleUpdateTag(crysTag);
        helper.assertTrue(crysClient.isOn && crysClient.cycleCount == 3
                && crysClient.tank.getTankType() == HbmFluids.PEROXIDE && crysClient.tank.getFill() == 4321,
                "Crystallizer render sync fields not fed from the update tag");
        crysClient.tickClientAnimation();
        helper.assertTrue(crysClient.prevAngle == 0F && crysClient.angle == 15F, "Crystallizer angle did not advance 5*cycles");
        crysClient.angle = 350F;
        crysClient.prevAngle = 0F;
        crysClient.tickClientAnimation();
        helper.assertTrue(crysClient.angle == 5F && crysClient.prevAngle == -10F, "Crystallizer angle wrap differs");
        crysClient.isOn = false;
        crysClient.tickClientAnimation();
        helper.assertTrue(crysClient.angle == 5F && crysClient.prevAngle == 5F, "Crystallizer spun while idle");

        BlockState compState = FluidUtilRegistration.MACHINE_COMPRESSOR.get().defaultBlockState();
        CompressorNormalEntity comp = new CompressorNormalEntity(BlockPos.ZERO, compState);
        comp.isOn = true;
        CompoundTag compTag = comp.getUpdateTag();
        CompressorNormalEntity compClient = new CompressorNormalEntity(BlockPos.ZERO, compState);
        compClient.handleUpdateTag(compTag);
        helper.assertTrue(compClient.isOn, "Compressor isOn not synced");
        compClient.fanSpin = 345F;
        compClient.prevFanSpin = 0F;
        compClient.piston = 1F;
        compClient.prevPiston = 0F;
        helper.assertTrue(compClient.fanSpin == 345F && compClient.piston == 1F, "Compressor animation fields missing");
        CompressorCompactEntity compact = new CompressorCompactEntity(BlockPos.ZERO,
                FluidUtilRegistration.MACHINE_COMPRESSOR_COMPACT.get().defaultBlockState());
        helper.assertTrue(compact.getType() == FluidUtilRegistration.MACHINE_COMPRESSOR_COMPACT_ENTITY.get(),
                "Compact compressor entity type differs");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "tesr4")
    public static void pumpjackTurbineSync(GameTestHelper helper) {
        BlockState pjState = OilRegistration.MACHINE_PUMPJACK.get().defaultBlockState();
        PumpjackEntity pj = new PumpjackEntity(BlockPos.ZERO, pjState);
        pj.indicator = 0;
        pj.speed = 17.5F;
        CompoundTag pjTag = pj.getUpdateTag();
        PumpjackEntity pjClient = new PumpjackEntity(BlockPos.ZERO, pjState);
        pjClient.handleUpdateTag(pjTag);
        helper.assertTrue(pjClient.indicator == 0 && pjClient.speed == 17.5F, "Pumpjack indicator/speed not synced");
        pjClient.tickClientAnimation();
        helper.assertTrue(pjClient.prevRot == 0F && pjClient.rot == 17.5F, "Pumpjack rotor did not advance");
        pjClient.rot = 350F;
        pjClient.prevRot = 0F;
        pjClient.tickClientAnimation();
        helper.assertTrue(pjClient.rot == 7.5F && pjClient.prevRot == -10F, "Pumpjack rotor wrap differs");
        pjClient.indicator = 2;
        float frozen = pjClient.rot;
        pjClient.tickClientAnimation();
        helper.assertTrue(pjClient.rot == frozen, "Pumpjack rotated while indicator stopped");

        BlockState turbineState = TurbineRegistration.MACHINE_INDUSTRIAL_TURBINE.get().defaultBlockState();
        IndustrialTurbineEntity turbine = new IndustrialTurbineEntity(BlockPos.ZERO, turbineState);
        turbine.spin = 0.5D;
        turbine.tanks[0].setTankType(HbmFluids.WATER);
        turbine.tanks[0].setFill(1234);
        CompoundTag turbineTag = turbine.getUpdateTag();
        IndustrialTurbineEntity turbineClient = new IndustrialTurbineEntity(BlockPos.ZERO, turbineState);
        turbineClient.handleUpdateTag(turbineTag);
        helper.assertTrue(turbineClient.spin == 0.5D && turbineClient.tanks[0].getTankType() == HbmFluids.WATER
                && turbineClient.tanks[0].getFill() == 1234, "Industrial turbine spin/tank not synced");
        turbineClient.tickClientAnimation();
        helper.assertTrue(turbineClient.lastRotor == 0F && turbineClient.rotor == 30F, "Industrial turbine rotor did not reach 30 deg");
        turbineClient.rotor = 350F;
        turbineClient.lastRotor = 0F;
        turbineClient.tickClientAnimation();
        helper.assertTrue(turbineClient.rotor == 20F && turbineClient.lastRotor == -10F, "Industrial turbine wrap differs");
        turbineClient.spin = 0.125D;
        turbineClient.rotor = 0F;
        turbineClient.lastRotor = 0F;
        turbineClient.tickClientAnimation();
        float expected = (float) (Math.pow(0.125D * 2D, 0.5D) * 30D);
        helper.assertTrue(Math.abs(turbineClient.rotor - expected) < 1e-4F, "Industrial turbine spool speed differs");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "tesr4")
    public static void rotaryFurnaceSync(GameTestHelper helper) {
        BlockState state = WorkshopRegistration.ROTARY_FURNACE.get().defaultBlockState();
        RotaryFurnaceEntity furnace = new RotaryFurnaceEntity(BlockPos.ZERO, state);
        furnace.isProgressing = true;
        furnace.animSpeed = 3;
        CompoundTag tag = furnace.getUpdateTag();
        RotaryFurnaceEntity client = new RotaryFurnaceEntity(BlockPos.ZERO, state);
        client.handleUpdateTag(tag);
        helper.assertTrue(client.isProgressing && client.animSpeed == 3, "Rotary furnace progressing/animSpeed not synced");
        client.tickClientAnimation();
        helper.assertTrue(client.lastAnim == 0 && client.anim == 3, "Rotary furnace anim did not advance by animSpeed");
        client.tickClientAnimation();
        helper.assertTrue(client.lastAnim == 3 && client.anim == 6, "Rotary furnace anim did not continue");
        client.isProgressing = false;
        client.tickClientAnimation();
        helper.assertTrue(client.lastAnim == 6 && client.anim == 6, "Rotary furnace anim moved while idle");

        BlockState felState = SilexRegistration.MACHINE_FEL.get().defaultBlockState();
        FelEntity fel = new FelEntity(BlockPos.ZERO, felState);
        fel.mode = FelWavelength.UV;
        fel.isOn = true;
        fel.power = 123_456L;
        fel.distance = 17;
        CompoundTag felTag = fel.getUpdateTag();
        FelEntity felClient = new FelEntity(BlockPos.ZERO, felState);
        felClient.handleUpdateTag(felTag);
        helper.assertTrue(felClient.mode == FelWavelength.UV && felClient.isOn && felClient.power == 123_456L
                && felClient.distance == 17, "FEL render inputs not synced");
        helper.assertTrue(FelWavelength.UV.ordinal() == 3 && FelWavelength.UV.powerRequirement() == 1250 * 27
                && FelWavelength.POWER_REQUIREMENT == 1250, "FEL wavelength table changed");

        BlockState flareState = FlareRegistration.MACHINE_FLARE.get().defaultBlockState();
        helper.assertTrue(new com.hbm.port.machine.flare.FlareEntity(BlockPos.ZERO, flareState).getType()
                == FlareRegistration.MACHINE_FLARE_ENTITY.get(), "Flare entity type differs");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "tesr4")
    public static void fusionKlystronAndMhdtSync(GameTestHelper helper) {
        BlockState klState = FusionRegistration.FUSION_KLYSTRON.get().defaultBlockState();
        FusionKlystronEntity kl = new FusionKlystronEntity(BlockPos.ZERO, klState);
        kl.outputTarget = 1000L;
        kl.output = 400L;
        CompoundTag klTag = kl.getUpdateTag();
        FusionKlystronEntity klClient = new FusionKlystronEntity(BlockPos.ZERO, klState);
        klClient.handleUpdateTag(klTag);
        helper.assertTrue(klClient.outputTarget == 1000L && klClient.output == 400L, "Klystron output/target not synced");
        klClient.tickClientAnimation();
        helper.assertTrue(Math.abs(klClient.fanSpeed - 0.1F) < 1e-5F && Math.abs(klClient.fan - 0.1F) < 1e-5F
                && klClient.prevFan == 0F, "Klystron fan acceleration differs");
        klClient.fan = 359.95F;
        klClient.prevFan = 0F;
        klClient.fanSpeed = 0F;
        klClient.tickClientAnimation();
        helper.assertTrue(klClient.fan < 1F && klClient.fan > 0F && klClient.prevFan < 0F, "Klystron fan wrap differs");

        BlockState creativeState = FusionRegistration.FUSION_KLYSTRON_CREATIVE.get().defaultBlockState();
        FusionKlystronCreativeEntity creative = new FusionKlystronCreativeEntity(BlockPos.ZERO, creativeState);
        creative.isConnected = true;
        CompoundTag creativeTag = creative.getUpdateTag();
        FusionKlystronCreativeEntity creativeClient = new FusionKlystronCreativeEntity(BlockPos.ZERO, creativeState);
        creativeClient.handleUpdateTag(creativeTag);
        helper.assertTrue(creativeClient.isConnected, "Creative klystron isConnected not synced");
        creativeClient.tickClientAnimation();
        helper.assertTrue(Math.abs(creativeClient.fanSpeed - 0.125F) < 1e-5F
                && Math.abs(creativeClient.fan - 0.125F) < 1e-5F, "Creative klystron fan acceleration differs");

        BlockState mhdtState = FusionStage2Registration.FUSION_MHDT.get().defaultBlockState();
        FusionMhdtEntity mhdt = new FusionMhdtEntity(BlockPos.ZERO, mhdtState);
        mhdt.tanks[0].setFill(100);
        mhdt.tanks[1].setFill(0);
        mhdt.plasmaEnergySync = 6_000_000L;
        mhdt.plasmaEnergy = 6_000_000L;
        CompoundTag mhdtTag = mhdt.getUpdateTag();
        FusionMhdtEntity mhdtClient = new FusionMhdtEntity(BlockPos.ZERO, mhdtState);
        mhdtClient.handleUpdateTag(mhdtTag);
        helper.assertTrue(mhdtClient.plasmaEnergy == 6_000_000L && mhdtClient.isCool(),
                "MHDT plasma/coolant not synced");
        mhdtClient.tickClientAnimation();
        helper.assertTrue(Math.abs(mhdtClient.rotorSpeed - 0.125F) < 1e-5F
                && Math.abs(mhdtClient.rotor - 0.125F) < 1e-5F && mhdtClient.prevRotor == 0F,
                "MHDT rotor acceleration differs");
        mhdtClient.plasmaEnergy = 4_000_000L;
        mhdtClient.rotorSpeed = 20F;
        mhdtClient.tickClientAnimation();
        helper.assertTrue(mhdtClient.rotorSpeed == 10F, "MHDT low-plasma rotor cap differs");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "tesr4")
    public static void fusionTorusSyncAndClientTick(GameTestHelper helper) {
        BlockState state = FusionRegistration.FUSION_TORUS.get().defaultBlockState();
        FusionTorusEntity torus = new FusionTorusEntity(BlockPos.ZERO, state);
        torus.connections[1] = true;
        torus.connections[3] = true;
        torus.didProcess = true;
        torus.recipe = "fus.dd";
        torus.power = FusionTorusEntity.MAX_POWER;
        torus.plasmaEnergy = 123L;
        CompoundTag tag = torus.getUpdateTag();
        FusionTorusEntity client = new FusionTorusEntity(BlockPos.ZERO, state);
        client.handleUpdateTag(tag);
        helper.assertTrue(client.connections[1] && client.connections[3] && !client.connections[0] && !client.connections[2],
                "Torus connections not synced");
        helper.assertTrue(client.didProcess && client.recipe.equals("fus.dd") && client.plasmaEnergy == 123L
                && client.power == FusionTorusEntity.MAX_POWER, "Torus display state not synced");
        client.tickClientAnimation();
        helper.assertTrue(client.timeOffset >= 0, "Torus plasma time offset not seeded");
        helper.assertTrue(Math.abs(client.magnetSpeed - 0.25F) < 1e-5F && Math.abs(client.magnet - 0.25F) < 1e-5F
                && client.prevMagnet == 0F, "Torus magnet acceleration differs");
        client.magnet = 359.9F;
        client.prevMagnet = 0F;
        client.magnetSpeed = 0F;
        client.tickClientAnimation();
        helper.assertTrue(Math.abs(client.magnet - 0.15F) < 1e-4F && Math.abs(client.prevMagnet + 0.1F) < 1e-4F,
                "Torus magnet wrap differs");

        // Static fusion stage 2 entities construct with the expected types.
        helper.assertTrue(new com.hbm.port.machine.fusion.FusionBreederEntity(BlockPos.ZERO,
                FusionStage2Registration.FUSION_BREEDER.get().defaultBlockState()).getType()
                == FusionStage2Registration.FUSION_BREEDER_ENTITY.get(), "Breeder entity type differs");
        helper.assertTrue(new com.hbm.port.machine.fusion.FusionCollectorEntity(BlockPos.ZERO,
                FusionStage2Registration.FUSION_COLLECTOR.get().defaultBlockState()).getType()
                == FusionStage2Registration.FUSION_COLLECTOR_ENTITY.get(), "Collector entity type differs");
        helper.assertTrue(new com.hbm.port.machine.fusion.FusionBoilerEntity(BlockPos.ZERO,
                FusionStage2Registration.FUSION_BOILER.get().defaultBlockState()).getType()
                == FusionStage2Registration.FUSION_BOILER_ENTITY.get(), "Boiler entity type differs");
        helper.assertTrue(new com.hbm.port.machine.fusion.FusionCouplerEntity(BlockPos.ZERO,
                FusionStage2Registration.FUSION_COUPLER.get().defaultBlockState()).getType()
                == FusionStage2Registration.FUSION_COUPLER_ENTITY.get(), "Coupler entity type differs");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "tesr4")
    public static void serverSafeClassesLoad(GameTestHelper helper) throws Exception {
        helper.assertTrue(Class.forName("com.hbm.port.client.tesr.ClientRender4Mapping") != null,
                "ClientRender4Mapping did not load on the server");
        helper.assertTrue(Class.forName("com.hbm.port.client.tesr.Render4ItemSpecs") != null,
                "Render4ItemSpecs did not load on the server");
        helper.assertTrue(Class.forName("com.hbm.port.client.tesr.Render4BlockItem") != null,
                "Render4BlockItem did not load on the server");
        String mappingText = classText("ClientRender4Mapping.class");
        helper.assertTrue(!mappingText.contains("net/minecraft/client"), "ClientRender4Mapping references client classes");
        String specText = classText("Render4ItemSpecs.class");
        helper.assertTrue(!specText.contains("net/minecraft/client"), "Render4ItemSpecs references client classes");
        String clientText = classText("ClientRender4Client.class");
        helper.assertTrue(clientText.contains("net/minecraftforge/api/distmarker/Dist"), "registration class lost its dist guard");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "tesr4")
    public static void langFragmentsAndRecipeCounts(GameTestHelper helper) throws IOException {
        String[] codes = {"de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"};
        Path base = null;
        for (Path candidate : new Path[] {
                Path.of("merge", "tesr4"), Path.of("..", "merge", "tesr4"), Path.of("..", "..", "merge", "tesr4")}) {
            if (Files.isDirectory(candidate)) { base = candidate; break; }
        }
        if (base == null) { helper.fail("merge/tesr4 directory not found from " + Path.of("").toAbsolutePath()); return; }
        for (String code : codes) {
            Path file = base.resolve("lang_" + code + ".json");
            if (!Files.exists(file)) { helper.fail("Missing lang fragment " + file); return; }
            String text = Files.readString(file).trim();
            if (!text.startsWith("{") || !text.endsWith("}")) { helper.fail("Lang fragment " + file + " is not a JSON object"); return; }
            JsonParser.parseString(text);
        }
        if (AssemblyRecipes.all(helper.getLevel()).size() != 564
                || AssemblyRecipes.available(helper.getLevel(), AssemblyRecipes.POOL_PLATES).size() != 561) {
            helper.fail("Assembly counts changed from 564/561"); return;
        }
        if (helper.getLevel().getRecipeManager().getAllRecipesFor(OreProcRegistration.CRYSTALLIZER_TYPE.get()).size() != 329) {
            helper.fail("Crystallizer recipe count changed from 329"); return;
        }
        if (PressRecipes.recipeCount() != 40) { helper.fail("Press count changed from 40"); return; }
        if (CompressorRecipes.RECIPES.size() != 5) { helper.fail("Compressor recipe count changed from 5"); return; }
        helper.succeed();
    }

    private static String classText(String name) throws IOException {
        try (InputStream stream = Tesr4GameTests.class.getResourceAsStream(PKG + name)) {
            if (stream == null) throw new IOException("Missing " + name);
            return new String(stream.readAllBytes(), StandardCharsets.ISO_8859_1);
        }
    }

    private static String sha256(String path) throws IOException {
        try (InputStream stream = Tesr4GameTests.class.getResourceAsStream(path)) {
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
        try (InputStream stream = Tesr4GameTests.class.getResourceAsStream(path)) {
            if (stream == null) throw new IOException("Missing resource " + path);
            return JsonParser.parseReader(new java.io.InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
