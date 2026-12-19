package com.hbm.port.client.items1;

import com.hbm.port.HbmPort;
import com.hbm.port.missile.assembly.ItemCustomMissilePart;
import com.hbm.port.weapon.ItemGunBase;
import com.hbm.port.weapon.ItemGunB92;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the clientitems1 slice: the gun/custom-missile spec tables resolve
 * to the ported items, the client renderer classes are present in the compiled output
 * (client classes cannot load on the dedicated server, so they are verified from class
 * bytes, following {@code MobGameTests}), the copied original assets are byte-identical
 * (size + SHA-256 prefix), the mask items and overlay textures resolve, the spec tables
 * carry no client references, and the shared item classes carry the renderer hooks.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ClientItems1GameTests {
    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static Item item(String path) {
        return BuiltInRegistries.ITEM.getOptional(id(path)).orElse(null);
    }

    private static String classText(String resource) throws Exception {
        try (InputStream stream = ClientItems1GameTests.class.getResourceAsStream(resource)) {
            if (stream == null) return null;
            return new String(stream.readAllBytes(), StandardCharsets.ISO_8859_1);
        }
    }

    @GameTest(template = "empty", batch = "clientitems1")
    public static void gunSpecsResolveToPortedGuns(GameTestHelper helper) {
        if (GunSpecs.count() != 73) {
            helper.fail("Expected 73 gun specs, got " + GunSpecs.count()); return;
        }
        for (String gunId : GunSpecs.all().keySet()) {
            Item gunItem = item(gunId);
            if (gunItem == null) { helper.fail("Gun spec item is not registered: " + gunId); return; }
            if (!(gunItem instanceof ItemGunBase)) {
                helper.fail("Gun spec item is not an ItemGunBase: " + gunId + " (" + gunItem.getClass().getSimpleName() + ")"); return;
            }
        }
        var tau = GunSpecs.forItem(item("gun_tau"));
        if (tau == null || tau.fpScale != 0.75F || tau.aimAx != -1.4F || tau.invScale != 2F) {
            helper.fail("gun_tau spec does not carry the original Tau transforms"); return;
        }
        var pepperbox = GunSpecs.forId("gun_pepperbox");
        if (pepperbox == null || pepperbox.fpZ != 1.5F) {
            helper.fail("gun_pepperbox spec does not carry the original first-person offset"); return;
        }
        if (GunSpecs.forId("gun_pa_ranged") != null || GunSpecs.forId("gun_b92") != null) {
            helper.fail("gun_pa_ranged/gun_b92 must not be in the Sedna spec table (no original renderer / box model)"); return;
        }
        if (!(item("gun_b92") instanceof ItemGunB92)) {
            helper.fail("gun_b92 is not registered as the B92 gun item"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientitems1")
    public static void clientRendererClassesPresent(GameTestHelper helper) {
        try {
            String gun = classText("/com/hbm/port/client/items1/ItemObjRenderer$Gun.class");
            if (gun == null || !gun.contains("renderByItem") || !gun.contains("GunSpec")) {
                helper.fail("Gun BEWLR class bytes are missing or do not carry the renderer wiring"); return;
            }
            String base = classText("/com/hbm/port/client/items1/ItemObjRenderer.class");
            if (base == null || !base.contains("BlockEntityWithoutLevelRenderer") || !base.contains("drawSprite")) {
                helper.fail("ItemObjRenderer base class bytes do not carry the BEWLR wiring"); return;
            }
            String client = classText("/com/hbm/port/client/items1/ClientItems1Client.class");
            if (client == null || !client.contains("registerLayers") || !client.contains("addLayers")
                    || !client.contains("registerOverlays") || !client.contains("ObjTesterRenderer")) {
                helper.fail("ClientItems1Client.class does not carry the registrations"); return;
            }
            for (String name : new String[] {
                    "ItemObjRenderer", "ClientItemObjMesh", "B92Model", "B92ItemRenderer",
                    "OtherRenderers$Grenade", "OtherRenderers$Missile", "OtherRenderers$Battery",
                    "OtherRenderers$Boltgun", "OtherRenderers$Chainsaw", "OtherRenderers$Transformer",
                    "CustomMissileRenderers$Part", "CustomMissileRenderers$Assembled",
                    "MaskArmorLayer", "MaskModels$MaskModel", "ObjTesterRenderer", "ObjTesterRenderer$Item",
                    "ClientItems1", "GunSpec", "GunSpecs", "MissilePartSpecs"}) {
                if (classText("/com/hbm/port/client/items1/" + name + ".class") == null) {
                    helper.fail("Missing clientitems1 class " + name); return;
                }
            }
            String missile = classText("/com/hbm/port/client/items1/OtherRenderers$Missile.class");
            if (missile == null || !missile.contains("missile_doomsday_rusted") || !missile.contains("missile_atlas_doomsday_weathered")) {
                helper.fail("Missile renderer class does not carry the generic missile table"); return;
            }
            helper.succeed();
        } catch (Exception e) {
            helper.fail("Could not read client class bytes: " + e);
        }
    }

    @GameTest(template = "empty", batch = "clientitems1")
    public static void copiedAssetsAreByteIdentical(GameTestHelper helper) {
        String[][] files = {
                {"models/weapons/tau.obj", "164406", "caaaff8032dccf9e"},
                {"models/weapons/grenades.obj", "138479", "6d1fd26b46c27f78"},
                {"models/dropship.obj", "23782", "80c8bc561b8c4c3c"},
                {"models/weapons/pepperbox.obj", "110643", "e2e51094d4c9e7b4"},
                {"textures/models/weapons/tau.png", "13978", "120ca367fb326a3d"},
                {"textures/models/gasmask.png", "511", "df096530851bbb9e"},
                {"textures/models/modelm65.png", "883", "c4a6dab19725b784"},
                {"textures/misc/overlay_gasmask_0.png", "26177", "dc64d761b123d5b8"},
                {"textures/misc/overlay_hazmat.png", "29584", "5aec1737045223f3"},
                {"models/missile_v2.obj", "15366", "26f198c58d332ef3"},
                {"textures/models/missile/missile_v2.png", "885", "08bc01a73be5a8d6"},
                {"models/missile_parts/mp_t_10_kerosene.obj", "11731", "798373f16e1fb713"},
                {"textures/models/grenades/frag.png", "1262", "ae79453dc54ebd6c"},
                {"models/machines/battery.obj", "35649", "735d399e477bddac"},
                {"textures/models/modelb92sm.png", "1740", "c8f66312216861b0"},
                {"models/soyuz_module.obj", "220333", "a8de84ba810e9bff"}};
        for (String[] file : files) {
            String resource = "/assets/hbm/" + file[0];
            try (InputStream stream = ClientItems1GameTests.class.getResourceAsStream(resource)) {
                if (stream == null) { helper.fail("Missing asset " + resource); return; }
                byte[] bytes = stream.readAllBytes();
                String hash = hex(MessageDigest.getInstance("SHA-256").digest(bytes));
                if (bytes.length != Integer.parseInt(file[1]) || !hash.startsWith(file[2])) {
                    helper.fail("Asset differs from the original: " + file[0]
                            + " (" + bytes.length + " bytes, " + hash.substring(0, 16) + ")"); return;
                }
            } catch (Exception e) {
                helper.fail("Could not read asset " + resource + ": " + e); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientitems1")
    public static void equipPivotsMatchTheOriginalRenderers(GameTestHelper helper) {
        if (!java.util.Arrays.equals(com.hbm.port.weapon.GunPartAnimation.equipPivot("gun_minigun"), new double[]{0, 3, -6})
                || !java.util.Arrays.equals(com.hbm.port.weapon.GunPartAnimation.equipPivot("gun_minigun_hell"), new double[]{0, 3, -6})
                || !java.util.Arrays.equals(com.hbm.port.weapon.GunPartAnimation.equipPivot("gun_carbine"), new double[]{0, -1, -2})
                || !java.util.Arrays.equals(com.hbm.port.weapon.GunPartAnimation.equipPivot("gun_uzi"), new double[]{0, 0, 0})
                || !java.util.Arrays.equals(com.hbm.port.weapon.GunPartAnimation.equipPivot("gun_maresleg"), new double[]{0, 0, -4})
                || !java.util.Arrays.equals(com.hbm.port.weapon.GunPartAnimation.liftPivot("gun_maresleg_akimbo"), new double[]{0, 0, -4})
                || !java.util.Arrays.equals(com.hbm.port.weapon.GunPartAnimation.liftPivot("gun_carbine"), new double[]{0, 0, -2})
                || !java.util.Arrays.equals(com.hbm.port.weapon.GunPartAnimation.liftPivot("gun_uzi"), new double[]{0, 0, 0})
                || !java.util.Arrays.equals(com.hbm.port.weapon.GunPartAnimation.equipPivot("gun_am180"), new double[]{0, -2, -6})
                || com.hbm.port.weapon.GunPartAnimation.equipAxis("gun_lag") != 2
                || com.hbm.port.weapon.GunPartAnimation.equipSign("gun_lag") != -1D
                || !java.util.Arrays.equals(com.hbm.port.weapon.GunPartAnimation.liftPivot("gun_henry"), new double[]{0, -4, 4})) {
            helper.fail("equip pivots changed");
            return;
        }
        helper.succeed();
    }

    private static String hex(byte[] bytes) {
        StringBuilder out = new StringBuilder();
        for (byte b : bytes) out.append(String.format("%02x", b));
        return out.toString();
    }

    @GameTest(template = "empty", batch = "clientitems1")
    public static void missilePartSpecsResolveToPortedItems(GameTestHelper helper) {
        if (MissilePartSpecs.count() != 117) {
            helper.fail("Expected 117 missile-part specs, got " + MissilePartSpecs.count()); return;
        }
        for (String partId : MissilePartSpecs.all().keySet()) {
            Item part = item(partId);
            if (part == null) { helper.fail("Missile part spec item is not registered: " + partId); return; }
            if (!(part instanceof ItemCustomMissilePart)) {
                helper.fail("Missile part spec item is not an ItemCustomMissilePart: " + partId); return;
            }
        }
        var thruster = MissilePartSpecs.forId("mp_thruster_10_kerosene");
        if (thruster == null || !thruster.type().equals("THRUSTER") || thruster.height() != 1F
                || !thruster.model().equals("models/missile_parts/mp_t_10_kerosene.obj")) {
            helper.fail("mp_thruster_10_kerosene spec does not match MissilePart.registerAllParts"); return;
        }
        if (MissilePartSpecs.forId("mp_s_20") == null) {
            helper.fail("mp_s_20 (original mp_stability_20_flat) spec is missing"); return;
        }
        for (String missileId : new String[] {
                "missile_test", "missile_generic", "missile_strong", "missile_burst",
                "missile_nuclear", "missile_doomsday_rusted", "missile_custom"}) {
            if (item(missileId) == null) { helper.fail("Missile item is not registered: " + missileId); return; }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientitems1")
    public static void maskItemsAndOverlaysResolve(GameTestHelper helper) {
        for (String maskId : new String[] {
                "gas_mask", "gas_mask_m65", "gas_mask_mono", "gas_mask_olde",
                "hazmat_helmet", "hazmat_paa_helmet", "asbestos_helmet"}) {
            if (item(maskId) == null) { helper.fail("Mask item is not registered: " + maskId); return; }
        }
        for (String tex : new String[] {
                "textures/models/gasmask.png", "textures/models/modelm65.png",
                "textures/models/modelm65mono.png", "textures/armor/mask_olde.png",
                "textures/misc/overlay_hazmat.png", "textures/misc/overlay_asbestos.png"}) {
            try (InputStream stream = ClientItems1GameTests.class.getResourceAsStream("/assets/hbm/" + tex)) {
                if (stream == null) { helper.fail("Missing mask asset " + tex); return; }
            } catch (Exception e) {
                helper.fail("Could not read mask asset " + tex + ": " + e); return;
            }
        }
        for (int i = 0; i <= 5; i++) {
            for (String prefix : new String[] {"overlay_gasmask_", "overlay_goggles_"}) {
                String tex = "textures/misc/" + prefix + i + ".png";
                try (InputStream stream = ClientItems1GameTests.class.getResourceAsStream("/assets/hbm/" + tex)) {
                    if (stream == null) { helper.fail("Missing blur overlay " + tex); return; }
                } catch (Exception e) {
                    helper.fail("Could not read blur overlay " + tex + ": " + e); return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientitems1")
    public static void specTablesCarryNoClientReferences(GameTestHelper helper) {
        try {
            for (String name : new String[] {"GunSpec", "GunSpecs", "MissilePartSpecs"}) {
                String bytes = classText("/com/hbm/port/client/items1/" + name + ".class");
                if (bytes == null) { helper.fail("Missing spec class " + name); return; }
                if (bytes.contains("net/minecraft/client")) {
                    helper.fail("Spec class " + name + " references client-only code and would crash the dedicated server"); return;
                }
            }
            helper.succeed();
        } catch (Exception e) {
            helper.fail("Could not read spec class bytes: " + e);
        }
    }

    @GameTest(template = "empty", batch = "clientitems1")
    public static void objTesterAndBoltgunItemsResolve(GameTestHelper helper) {
        var testerItem = item("obj_tester");
        if (testerItem == null || !testerItem.getClass().getSimpleName().equals("ObjTesterItem")) {
            helper.fail("hbm:obj_tester is not the ObjTesterItem block item"); return;
        }
        if (BuiltInRegistries.BLOCK.getOptional(id("obj_tester")).isEmpty()
                || BuiltInRegistries.BLOCK_ENTITY_TYPE.getOptional(id("obj_tester")).isEmpty()) {
            helper.fail("hbm:obj_tester block or block entity type does not resolve"); return;
        }
        var boltgun = item("boltgun");
        if (boltgun == null || !boltgun.getClass().getSimpleName().equals("BoltgunItem")) {
            helper.fail("hbm:boltgun is not the BoltgunItem"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientitems1")
    public static void sharedItemClassesCarryRendererHooks(GameTestHelper helper) {
        try {
            String[][] hooks = {
                    {"/com/hbm/port/weapon/ItemGunBase.class", "gun base"},
                    {"/com/hbm/port/missile/MissileItem.class", "missile item"},
                    {"/com/hbm/port/weapon/grenade/ItemGrenadeUniversal.class", "grenade"},
                    {"/com/hbm/port/item/battpack/ItemBatteryPack.class", "battery pack"},
                    {"/com/hbm/port/material/tool/special/ChainsawItem.class", "chainsaw"},
                    {"/com/hbm/port/material/tool/HbmSwordItem.class", "sword"},
                    {"/com/hbm/port/missile/assembly/ItemCustomMissilePart.class", "missile part"},
                    {"/com/hbm/port/missile/assembly/ItemCustomMissile.class", "custom missile"}};
            for (String[] hook : hooks) {
                String bytes = classText(hook[0]);
                if (bytes == null || !bytes.contains("initializeClient") || !bytes.contains("ClientItems1")) {
                    helper.fail("The " + hook[1] + " class does not carry the clientitems1 initializeClient hook"); return;
                }
            }
            helper.succeed();
        } catch (Exception e) {
            helper.fail("Could not read hook class bytes: " + e);
        }
    }

    @GameTest(template = "empty", batch = "clientitems1")
    public static void missingAssetFallbackIsWired(GameTestHelper helper) {
        try {
            String mesh = classText("/com/hbm/port/client/items1/ClientItemObjMesh.class");
            if (mesh == null || !mesh.contains("isEmpty")) {
                helper.fail("ClientItemObjMesh does not carry the empty-mesh fallback"); return;
            }
            String gun = classText("/com/hbm/port/client/items1/ItemObjRenderer$Gun.class");
            if (gun == null || !gun.contains("drawSprite")) {
                helper.fail("Gun renderer does not carry the sprite fallback"); return;
            }
            // Every gun/missile-part spec model must actually ship, so the fallback stays dormant.
            Set<String> paths = new java.util.HashSet<>();
            for (GunSpec spec : GunSpecs.all().values()) paths.add(spec.model);
            for (MissilePartSpecs.Part part : MissilePartSpecs.all().values()) paths.add(part.model());
            for (String path : paths) {
                try (InputStream stream = ClientItems1GameTests.class.getResourceAsStream("/assets/hbm/" + path)) {
                    if (stream == null) { helper.fail("Spec model asset is missing: " + path); return; }
                }
            }
            helper.succeed();
        } catch (Exception e) {
            helper.fail("Fallback check failed: " + e);
        }
    }

    @GameTest(template = "empty", batch = "clientitems1")
    public static void builtinEntityModelsAreInstalled(GameTestHelper helper) {
        String[] ids = {"gun_tau", "gun_b92", "grenade_universal", "chainsaw", "boltgun", "obj_tester",
                "missile_custom", "missile_generic", "battery_pack", "mp_thruster_10_kerosene", "steel_sword"};
        for (String modelId : ids) {
            try (InputStream stream = ClientItems1GameTests.class.getResourceAsStream(
                    "/assets/hbm/models/item/" + modelId + ".json")) {
                if (stream == null) { helper.fail("Missing item model " + modelId); return; }
                String json = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
                if (!json.contains("minecraft:builtin/entity")) {
                    helper.fail("Item model " + modelId + " is not a builtin/entity (custom renderer) model"); return;
                }
            } catch (Exception e) {
                helper.fail("Could not read item model " + modelId + ": " + e); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "clientitems1")
    public static void langFragmentsArePresent(GameTestHelper helper) {
        String[] codes = {"de_de", "en_us", "fr_fr", "it_it", "ja_jp",
                "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"};
        Path base = null;
        for (Path candidate : new Path[] {
                Path.of("merge", "clientitems1"), Path.of("..", "merge", "clientitems1"),
                Path.of("..", "..", "merge", "clientitems1")}) {
            if (Files.isDirectory(candidate)) { base = candidate; break; }
        }
        if (base == null) {
            helper.fail("merge/clientitems1 directory not found from " + Path.of("").toAbsolutePath()); return;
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
}
