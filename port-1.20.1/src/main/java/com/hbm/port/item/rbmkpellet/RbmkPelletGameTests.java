package com.hbm.port.item.rbmkpellet;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.machine.fel.FelWavelength;
import com.hbm.port.machine.rbmk.RbmkFuelRodItem;
import com.hbm.port.machine.rbmk.RbmkItems;
import com.hbm.port.machine.silex.SilexEntity;
import com.hbm.port.machine.silex.SilexGameTests;
import com.hbm.port.machine.silex.SilexKey;
import com.hbm.port.machine.silex.SilexRecipes;
import com.hbm.port.radiation.source.HazardRegistry;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * rbmkpellet1 batch: the 32 RBMK pellet families (ids, damage states, tooltips, hazards, assets,
 * language fragments), the original {@code RBMKFuelCraftingHandler} recycling recipe, all 255
 * SILEX pellet recipes across every family and damage state, real SILEX processing and NBT
 * persistence of pellet inputs, and the single still-skipped original SILEX row ({@code ore_tikite}).
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class RbmkPelletGameTests {
    private static final BlockPos CORE = new BlockPos(1, 1, 1);
    private static final Direction FACING = Direction.SOUTH;
    private static final Path ROOT = Files.isDirectory(Path.of("merge")) ? Path.of("") : Path.of("..");

    private static final String[] IDS = {
            "rbmk_pellet_ueu", "rbmk_pellet_meu", "rbmk_pellet_heu233", "rbmk_pellet_heu235",
            "rbmk_pellet_uzh", "rbmk_pellet_thmeu", "rbmk_pellet_lep", "rbmk_pellet_mep",
            "rbmk_pellet_hep239", "rbmk_pellet_hep241", "rbmk_pellet_lea", "rbmk_pellet_mea",
            "rbmk_pellet_hea241", "rbmk_pellet_hea242", "rbmk_pellet_men", "rbmk_pellet_hen",
            "rbmk_pellet_mox", "rbmk_pellet_les", "rbmk_pellet_mes", "rbmk_pellet_hes",
            "rbmk_pellet_leaus", "rbmk_pellet_heaus", "rbmk_pellet_po210be", "rbmk_pellet_ra226be",
            "rbmk_pellet_pu238be", "rbmk_pellet_balefire_gold", "rbmk_pellet_flashlead",
            "rbmk_pellet_balefire", "rbmk_pellet_zfb_bismuth", "rbmk_pellet_zfb_pu241",
            "rbmk_pellet_zfb_am_mix", "rbmk_pellet_drx"};

    private static final String[] LANG_NAMES = {
            "NU Fuel Pellet", "MEU Fuel Pellet", "HEU-233 Fuel Pellet", "HEU-235 Fuel Pellet",
            "UZrH Fuel Pellet", "ThMEU Fuel Pellet", "LEP Fuel Pellet", "MEP Fuel Pellet",
            "HEP-239 Fuel Pellet", "HEP-241 Fuel Pellet", "LEA Fuel Pellet", "MEA Fuel Pellet",
            "HEA-241 Fuel Pellet", "HEA-242 Fuel Pellet", "MEN Fuel Pellet", "HEN Fuel Pellet",
            "MOX Fuel Pellet", "LES Fuel Pellet", "MES Fuel Pellet", "HES Fuel Pellet",
            "LEAus Fuel Pellet", "HEAus Fuel Pellet", "Po210Be Neutron Source Pellet",
            "Ra226Be Neutron Source Pellet", "Pu238Be Neutron Source Pellet",
            "Flashgold Fuel Pellet", "Flashlead Fuel Pellet", "Balefire Fuel Pellet",
            "Bismuth ZFB Pellet", "Pu-241 ZFB Pellet", "Fuel Grade Americium ZFB Pellet",
            "\u00a7cDigamma Fuel Pellet\u00a7r"};

    private static final String[] FULL_NAMES = {
            "Unenriched Uranium", "Medium Enriched Uranium-235", "Highly Enriched Uranium-233",
            "Highly Enriched Uranium-235", "Uranium Zirconium Hydride", "Thorium with MEU Driver Fuel",
            "Low Enriched Plutonium-239", "Medium Enriched Plutonium-239", "Highly Enriched Plutonium-239",
            "Highly Enriched Plutonium-241", "Low Enriched Americium-242", "Medium Enriched Americium-242",
            "Highly Enriched Americium-241", "Highly Enriched Americium-242", "Medium Enriched Neptunium-237",
            "Highly Enriched Neptunium-237", "Mixed MEU & LEP Oxide", "Low Enriched Schrabidium-326",
            "Medium Enriched Schrabidium-326", "Highly Enriched Schrabidium-326",
            "Low Enriched Australium (Tasmanite)", "Highly Enriched Australium (Ayerite)",
            "Polonium-210 & Beryllium Neutron Source", "Radium-226 & Beryllium Neutron Source",
            "Plutonium-238 & Beryllium Neutron Source", "Antihydrogen in a Magnetized Gold-198 Lattice",
            "Antihydrogen confined by a Magnetized Gold-198 and Lead-209 Lattice", "Draconic Flames",
            "Zirconium Fast Breeder - LEU/HEP-241#Bi", "Zirconium Fast Breeder - HEU-235/HEP-240#Pu-241",
            "Zirconium Fast Breeder - HEP-241#MEA",
            "\u00a7kcan't you hear, can't you hear the thunder?"};

    private static final float[][] RADIATION = {
            {0.175F, 150F}, {0.25F, 161.25F}, {2.5F, 232.5F}, {0.5F, 225F},
            {0.0625F, 150F}, {0.875F, 131.25F}, {2.125F, 187.5F}, {3.125F, 225F},
            {2.5F, 243.75F}, {12.5F, 262.5F}, {2.375F, 195F}, {4.5F, 228.75F},
            {4.25F, 251.25F}, {4.75F, 255F}, {0.75F, 168.75F}, {1.25F, 225F},
            {1.25F, 191.25F}, {2.925F, 183.75F}, {2.925F, 225F}, {2.925F, 375F},
            {0F, 281.25F}, {0F, 243.75F}, {112.5F, 11.25F}, {11.25F, 4.5F},
            {15F, 22.5F}, {250F, 75000F}, {6250F, 50F}, {150000F, 15000000F},
            {1.25F, 37.5F}, {0.25F, 56.25F}, {1.25F, 75F}, {150000F, 15000000F}};

    private static final Set<String> NO_XENON = Set.of(
            "rbmk_pellet_po210be", "rbmk_pellet_ra226be", "rbmk_pellet_balefire_gold",
            "rbmk_pellet_flashlead", "rbmk_pellet_balefire");
    private static final Set<String> NO_SILEX = Set.of(
            "rbmk_pellet_lea", "rbmk_pellet_mea", "rbmk_pellet_hea241", "rbmk_pellet_hea242");

    private static final String[] BASE_TEXTURE_HASHES = {
            "cef138b44ee10fa9668bbc7fedca089c2829d6ab82878463cf6844945fae01a6",
            "810ff9eae9913c8381cdd0e483f04fc1fc1628d9d43797b6274b533d17ab0a04",
            "228ce9c0d97830d5eae10b7601de1179fdbc421eeac0d600f0032884da0dff26",
            "a8ffdd8879f4e4881e0b70d9b3fe3726aae1e249c4498f619a1d86a49d57874d",
            "9c7adb5ccd5146e9d4ad46ba9083a99365085487ba96d9405e4b93d7bc90a7b6",
            "96063b5077b263a8821383f644375bcc47cf49abdb6e6d2bd9675039a1d7834d",
            "07b4d018218d6447e8f167729ffd865baf93343c4d6ff8cd0d59e8b4b57ab31d",
            "39960323bb7e74fa44790100b0ca1f8b9f249d24a5730470e118146fe3719861",
            "a76253672618c7da0719a9966a7d1b5ec46722a686d2a1701fe6d1fea5b03e3c",
            "c23e24340c9237223d363ab485ba8c67bbb65c1276401c3bc38762a20efcb519",
            "6a15b008e1e0b4aed12f18008257c6d5c9ac1cbc7201c81a5b9444d1d60d5f32",
            "2736e5725d8c5f0f8c5b2e05823b17c2eacdb5d480637da6ced4ec3ba5900ef4",
            "ee2223392abc9b232957b761dcf46f7d13b09c31a2d58ff6bfda078cc250e606",
            "1ac1903c6a493a345abfcadba43f965d4598f001d2453fcafb3bae0d54306e26",
            "680a09313d1319570c3fcb6012e53bbd2eea9e0b05ed2cd21e0b7c5f01ca566d",
            "442b9daea64ccedab26a14b4ed31dd765d74f4516bc35875f5926c56fb45f428",
            "f605993e3bc7cb744dac63338176956ed2321bf4d90022076f1b07c817001ff5",
            "93181f6c3b92e371bef8640b0ada1787df71f786db869ea7d574ae1809f3e2fd",
            "227d817b747238f3ab9631fe119f2b3da802c77dbf87c25962248371697efc85",
            "cec71dde426333db9d7e3bcda86176738946aaf88a9fcca75a2626211f338291",
            "356ce8cd4f42e63e62e232e11ef0fddb2c2183baed82c5bbc5f1dc0ce1a8643e",
            "b33c0361d1fb4428544fdce4aa6c9976407004ae9d577efff7452f78b578bc7b",
            "b3f7e57de3e1fe3146797cc47a2f335127078bb6e4f2f5bd60978eb50901340f",
            "5a1ad076668d079564d6ec02ae5d257b553e21b085156c2bf91e3ef5e5b2bb7a",
            "869aad7dca73055c294ffcf0d03c992805d22d6a2e528099b51ca24bb47237cd",
            "32486c7819e6ce8ab92f1c9b1629ae9aa6ef238ec9beeabe25308c4ed2520293",
            "266a677d5a6bf142d2fc807dd908786f04653b849628c74a085bf699a4bdcc04",
            "e54df62790753fcf29d9ceb560e7384fdb1bcd6b56cfff5f700b4fcbe8045ebf",
            "a025c0d2e07fc08779f80f4a460007882e7df24cd8497e5cab4d0691a7e9532b",
            "62069f7129fa4ab898f6d4b571853e6b92ca339622a91ba5e5f02efaafae63b3",
            "b084a8a89faf461c84f4eb429acff202bb72888f7a0fb4194403a5720fbfcb67",
            "af25f7b7d0aab6d51227c811c214d1e22c441799ac2568ddb1fb579a0589b62b"};

    private static final String[] OVERLAY_TEXTURE_HASHES = {
            "c27e5c0c2aa3f38a6cd2ee9ff06763f21027c45c07c97716d5e6f37e4b57a93e",
            "6ad9ba53a57142325b0f0e3d3958a759f905ac2030e54b0b8b4ae6768c95151b",
            "d9006cb68784ccac466982f47ad8e6714f83f8d4522add2b5d48c8cdca4f9c5b",
            "48219a4fa218c556d77f904b7b0ec862ff28da2b441c04d783814d08caab05f7",
            "56c21f2bcf7c98f7e7db0427d165a4567b48b686442e4fc1a8ee3a352a8c6bef",
            "faf183c15550eb3e0a126dbb9448f23f11047ae0fc977d4e3d4ed9beafa62553"};

    @GameTest(template = "empty", batch = "rbmkpellet1")
    public static void pelletRegistrationIdsVariantsStacksAndCreativeTabMatchOriginal(GameTestHelper helper) {
        if (RbmkPelletType.values().length != 32 || RbmkPelletRegistration.ids().size() != 32
                || RbmkPelletRegistration.allItems().size() != 32) {
            helper.fail("Expected 32 registered RBMK pellet families"); return;
        }
        List<ItemStack> creative = RbmkPelletRegistration.creativeStacks();
        if (creative.size() != 295) {
            helper.fail("Expected the original 295 creative pellet stacks, got " + creative.size()); return;
        }
        int creativeIndex = 0;
        for (int index = 0; index < IDS.length; index++) {
            RbmkPelletType type = RbmkPelletType.values()[index];
            String id = IDS[index];
            if (!type.id.equals(id) || !RbmkPelletRegistration.ids().get(index).equals(id)) {
                helper.fail("Pellet " + index + " has id " + type.id + " instead of " + id); return;
            }
            Item item = RbmkPelletRegistration.item(type);
            if (item == null || BuiltInRegistries.ITEM.getKey(item).compareTo(new ResourceLocation(HbmPort.MOD_ID, id)) != 0) {
                helper.fail("Missing pellet item " + id); return;
            }
            if (!item.getDescriptionId().equals("item.hbm." + id)) {
                helper.fail("Pellet " + id + " lost its original description id"); return;
            }
            ItemStack fresh = new ItemStack(item);
            if (fresh.getMaxStackSize() != 64 || fresh.getRarity() != net.minecraft.world.item.Rarity.COMMON
                    || fresh.isDamageableItem() || RbmkPelletItem.state(fresh) != 0 || fresh.hasTag()) {
                helper.fail("Pellet " + id + " does not keep the original plain 64-stack item shape"); return;
            }
            boolean xenon = !NO_XENON.contains(id);
            if (type.xenonEnabled != xenon || type.creativeStates() != (xenon ? 10 : 5)) {
                helper.fail("Pellet " + id + " has the wrong xenon/state count"); return;
            }
            for (int state = 0; state < type.creativeStates(); state++) {
                ItemStack stack = RbmkPelletItem.make(type, state);
                if (!stack.is(item) || stack.getCount() != 1 || RbmkPelletItem.state(stack) != state) {
                    helper.fail("Pellet " + id + " state " + state + " was built incorrectly"); return;
                }
                if (state == 0) {
                    if (stack.hasTag()) { helper.fail("Pellet " + id + " state 0 should stay untagged"); return; }
                } else if (!stack.hasTag() || stack.getTag().getInt(RbmkPelletItem.TAG_DAMAGE) != state
                        || stack.getTag().getInt("CustomModelData") != state) {
                    helper.fail("Pellet " + id + " state " + state + " lost its tag/CustomModelData"); return;
                }
                ItemStack shown = creative.get(creativeIndex++);
                if (!shown.is(item) || RbmkPelletItem.state(shown) != state || shown.getCount() != 1) {
                    helper.fail("Creative list order is wrong at " + id + " state " + state); return;
                }
            }
        }
        if (RbmkPelletItem.rectify(-1) != 1 || RbmkPelletItem.rectify(12) != 2
                || !RbmkPelletItem.hasXenon(5) || RbmkPelletItem.hasXenon(4)) {
            helper.fail("The original rectify/hasXenon helpers changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "rbmkpellet1")
    public static void pelletTooltipsAndRadiationHazardsMatchOriginal(GameTestHelper helper) {
        String[] labels = {"Brand New", "Barely Depleted", "Moderately Depleted", "Highly Depleted", "Fully Depleted"};
        ChatFormatting[] colors = {ChatFormatting.GOLD, ChatFormatting.YELLOW, ChatFormatting.GREEN,
                ChatFormatting.DARK_GREEN, ChatFormatting.DARK_GRAY};
        for (int index = 0; index < IDS.length; index++) {
            RbmkPelletType type = RbmkPelletType.values()[index];
            Item item = RbmkPelletRegistration.item(type);
            if (Math.abs(type.baseRadiation - RADIATION[index][0]) > 1E-4F
                    || Math.abs(type.depletedRadiation - RADIATION[index][1]) > 1E-4F) {
                helper.fail("Pellet " + IDS[index] + " hazard constants changed"); return;
            }
            float expectedDigamma = IDS[index].equals("rbmk_pellet_drx") ? 1F / 24F : 0F;
            if (Math.abs(type.digamma - expectedDigamma) > 1E-6F) {
                helper.fail("Pellet " + IDS[index] + " digamma changed"); return;
            }
            if (Math.abs(HazardRegistry.getRadiation(new ItemStack(item)) - RADIATION[index][0]) > 1E-4F) {
                helper.fail("Fresh radiation of " + IDS[index] + " is wrong"); return;
            }
            for (int state = 0; state < type.creativeStates(); state++) {
                ItemStack stack = RbmkPelletItem.make(type, state);
                List<Component> lines = new ArrayList<>();
                item.appendHoverText(stack, helper.getLevel(), lines, TooltipFlag.NORMAL);
                int expectedLines = state >= 5 ? 4 : 3;
                if (lines.size() != expectedLines) {
                    helper.fail("Pellet " + IDS[index] + " state " + state + " has " + lines.size()
                            + " tooltip lines instead of " + expectedLines); return;
                }
                if (!lines.get(0).getString().equals(ChatFormatting.ITALIC + FULL_NAMES[index])) {
                    helper.fail("Pellet " + IDS[index] + " full-name line changed: " + lines.get(0).getString()); return;
                }
                if (!lines.get(1).getString().equals(ChatFormatting.DARK_GRAY + "" + ChatFormatting.ITALIC
                        + "Pellet for recycling")) {
                    helper.fail("Pellet " + IDS[index] + " recycling line changed"); return;
                }
                if (!lines.get(2).getString().equals(colors[state % 5] + labels[state % 5])) {
                    helper.fail("Pellet " + IDS[index] + " state label changed at state " + state); return;
                }
                if (state >= 5 && !lines.get(3).getString().equals(ChatFormatting.DARK_PURPLE + "High Xenon Poison")) {
                    helper.fail("Pellet " + IDS[index] + " xenon line changed"); return;
                }
                float base = RADIATION[index][0];
                float target = RADIATION[index][1];
                float expected = base + (target - base) * ((state % 5) / 4F);
                if (state >= 5) expected += HazardRegistry.XE135 * HazardRegistry.NUGGET;
                float actual = HazardRegistry.getRadiation(stack);
                float tolerance = Math.max(1E-4F, Math.abs(expected) * 2E-5F);
                if (Math.abs(actual - expected) > tolerance) {
                    helper.fail("Radiation of " + IDS[index] + " state " + state + " is " + actual
                            + " instead of " + expected); return;
                }
            }
        }
        if (Math.abs(HazardRegistry.getRadiation(RbmkPelletItem.make(RbmkPelletType.UEU, 5)) - 125.175F) > 1E-3F
                || Math.abs(HazardRegistry.getRadiation(RbmkPelletItem.make(RbmkPelletType.PU238BE, 0)) - 15F) > 1E-4F
                || Math.abs(HazardRegistry.getRadiation(RbmkPelletItem.make(RbmkPelletType.FLASHLEAD, 0)) - 6250F) > 1E-3F) {
            helper.fail("Named pellet hazard spot values do not match the original"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "rbmkpellet1")
    public static void pelletTexturesModelsAndLangFragmentsMatchOriginal(GameTestHelper helper) {
        for (int index = 0; index < IDS.length; index++) {
            String id = IDS[index];
            RbmkPelletType type = RbmkPelletType.values()[index];
            String baseHash = sha256("/assets/hbm/textures/item/" + id + ".png");
            if (!BASE_TEXTURE_HASHES[index].equals(baseHash)) {
                helper.fail("Base texture for " + id + " is missing or not byte-identical: " + baseHash); return;
            }
            for (int state = 0; state < type.creativeStates(); state++) {
                String modelId = state == 0 ? id : id + "_" + state;
                String text = readResource("/assets/hbm/models/item/" + modelId + ".json");
                if (text == null) { helper.fail("Missing model rbmk_pellet model " + modelId); return; }
                JsonObject model = JsonParser.parseString(text).getAsJsonObject();
                if (!"minecraft:item/generated".equals(model.get("parent").getAsString())) {
                    helper.fail("Model " + modelId + " is not item/generated"); return;
                }
                JsonObject textures = model.getAsJsonObject("textures");
                if (!("hbm:item/" + id).equals(textures.get("layer0").getAsString())
                        || !("hbm:item/rbmk_pellet_overlay_e" + (state % 5)).equals(textures.get("layer1").getAsString())) {
                    helper.fail("Model " + modelId + " has the wrong base/enrichment layers"); return;
                }
                if (state >= 5) {
                    if (!textures.has("layer2") || !"hbm:item/rbmk_pellet_overlay_xenon".equals(textures.get("layer2").getAsString())) {
                        helper.fail("Xenon model " + modelId + " lost the xenon overlay layer"); return;
                    }
                } else if (textures.has("layer2")) {
                    helper.fail("Non-xenon model " + modelId + " has an extra layer"); return;
                }
                if (state == 0 && type.creativeStates() > 1) {
                    var overrides = model.getAsJsonArray("overrides");
                    if (overrides == null || overrides.size() != type.creativeStates() - 1) {
                        helper.fail("Base model " + id + " has the wrong override count"); return;
                    }
                    for (int s = 1; s < type.creativeStates(); s++) {
                        JsonObject override = overrides.get(s - 1).getAsJsonObject();
                        if (override.getAsJsonObject("predicate").get("custom_model_data").getAsInt() != s
                                || !("hbm:item/" + id + "_" + s).equals(override.get("model").getAsString())) {
                            helper.fail("Base model " + id + " override " + s + " is wrong"); return;
                        }
                    }
                } else if (model.has("overrides")) {
                    helper.fail("Variant model " + modelId + " unexpectedly has overrides"); return;
                }
            }
        }
        String[] overlayNames = {"rbmk_pellet_overlay_e0.png", "rbmk_pellet_overlay_e1.png",
                "rbmk_pellet_overlay_e2.png", "rbmk_pellet_overlay_e3.png", "rbmk_pellet_overlay_e4.png",
                "rbmk_pellet_overlay_xenon.png"};
        for (int i = 0; i < overlayNames.length; i++) {
            if (!OVERLAY_TEXTURE_HASHES[i].equals(sha256("/assets/hbm/textures/item/" + overlayNames[i]))) {
                helper.fail("Overlay texture " + overlayNames[i] + " is missing or not byte-identical"); return;
            }
        }

        String[] codes = {"de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"};
        JsonObject en = null;
        for (String code : codes) {
            Path file = ROOT.resolve("merge/rbmkpellet1/lang_" + code + ".json");
            if (!Files.isRegularFile(file)) { helper.fail("Missing lang fragment " + file); return; }
            JsonObject lang;
            try {
                lang = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            } catch (IOException exception) {
                helper.fail("Cannot read lang fragment " + file); return;
            }
            if (lang.size() != 32) { helper.fail("Lang fragment " + code + " has " + lang.size() + " keys"); return; }
            for (String id : IDS) {
                String key = "item.hbm." + id;
                if (!lang.has(key) || lang.get(key).getAsString().isEmpty()) {
                    helper.fail("Lang fragment " + code + " is missing " + key); return;
                }
            }
            if (code.equals("en_us")) {
                en = lang;
                for (int i = 0; i < IDS.length; i++) {
                    if (!LANG_NAMES[i].equals(lang.get("item.hbm." + IDS[i]).getAsString())) {
                        helper.fail("en_us pellet name changed for " + IDS[i]); return;
                    }
                }
            }
        }
        if (en == null) { helper.fail("en_us fragment missing"); return; }
        JsonObject de = readMergeJson("merge/rbmkpellet1/lang_de_de.json", helper);
        JsonObject fr = readMergeJson("merge/rbmkpellet1/lang_fr_fr.json", helper);
        JsonObject it = readMergeJson("merge/rbmkpellet1/lang_it_it.json", helper);
        JsonObject pl = readMergeJson("merge/rbmkpellet1/lang_pl_pl.json", helper);
        if (de == null || fr == null || it == null || pl == null) return;
        if (!de.get("item.hbm.rbmk_pellet_flashlead").getAsString().equals(en.get("item.hbm.rbmk_pellet_flashlead").getAsString())
                || !it.get("item.hbm.rbmk_pellet_uzh").getAsString().equals(en.get("item.hbm.rbmk_pellet_uzh").getAsString())
                || !pl.get("item.hbm.rbmk_pellet_uzh").getAsString().equals(en.get("item.hbm.rbmk_pellet_uzh").getAsString())) {
            helper.fail("Missing locale keys did not fall back to en_US"); return;
        }
        for (String id : IDS) {
            if (!fr.get("item.hbm." + id).getAsString().equals(en.get("item.hbm." + id).getAsString())) {
                helper.fail("fr_fr fragment did not fall back to en_US for " + id); return;
            }
        }
        helper.succeed();
    }

    private static JsonObject readMergeJson(String path, GameTestHelper helper) {
        try {
            return JsonParser.parseString(Files.readString(ROOT.resolve(path))).getAsJsonObject();
        } catch (IOException exception) {
            helper.fail("Cannot read " + path);
            return null;
        }
    }

    @GameTest(template = "empty", batch = "rbmkpellet1")
    public static void rbmkFuelCraftingRecipeMatchesOriginal(GameTestHelper helper) {
        Recipe<?> recipe = helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation(HbmPort.MOD_ID, "rbmk_fuel_crafting")).orElse(null);
        if (!(recipe instanceof RbmkFuelCraftingRecipe recycling) || recipe.getType() != RecipeType.CRAFTING
                || !recipe.isSpecial()) {
            helper.fail("The RBMK fuel recycling recipe did not load as a special crafting recipe"); return;
        }
        int mapped = 0;
        for (Map.Entry<String, ?> entry : RbmkItems.RODS.entrySet()) {
            String rodId = entry.getKey();
            Item rodItem = (Item) ((net.minecraftforge.registries.RegistryObject<?>) entry.getValue()).get();
            RbmkPelletType expected = rodId.equals("rbmk_fuel_test") ? null
                    : RbmkPelletType.byId("rbmk_pellet_" + (rodId.equals("rbmk_fuel_hep") ? "hep239"
                    : rodId.substring("rbmk_fuel_".length())));
            if (RbmkFuelCraftingRecipe.pelletForRod(rodItem) != expected) {
                helper.fail("Wrong pellet binding for rod " + rodId); return;
            }
            if (expected == null) continue;
            mapped++;
            ItemStack rod = rodStack(rodItem, 0.5D, 0D);
            CraftingContainer grid = grid(rod);
            if (!recycling.matches(grid, helper.getLevel())) {
                helper.fail("Cooked rod " + rodId + " did not match the recycling recipe"); return;
            }
            ItemStack result = recycling.assemble(grid, helper.getLevel().registryAccess());
            if (!result.is(RbmkPelletRegistration.item(expected)) || result.getCount() != 8
                    || RbmkPelletItem.state(result) != 2) {
                helper.fail("Rod " + rodId + " did not recycle into 8 state-2 " + expected.id + " pellets"); return;
            }
        }
        if (mapped != 32 || RbmkItems.RODS.size() != 33) {
            helper.fail("Expected all 32 pellet rods mapped and only rbmk_fuel_test unmapped"); return;
        }
        Item ueuItem = RbmkItems.RBMK_FUEL_UEU.get();
        double[] enrichments = {0.95D, 0.7D, 0.5D, 0.3D, 0.1D};
        for (int i = 0; i < enrichments.length; i++) {
            ItemStack rod = rodStack(ueuItem, enrichments[i], 0D);
            CraftingContainer grid = grid(rod);
            if (!recycling.matches(grid, helper.getLevel())) { helper.fail("UEU enrichment row " + i + " did not match"); return; }
            ItemStack out = recycling.assemble(grid, helper.getLevel().registryAccess());
            if (!out.is(RbmkPelletRegistration.item(RbmkPelletType.UEU)) || out.getCount() != 8
                    || RbmkPelletItem.state(out) != i) {
                helper.fail("UEU enrichment " + enrichments[i] + " gave state " + RbmkPelletItem.state(out)
                        + " instead of " + i); return;
            }
        }
        ItemStack poisoned = rodStack(ueuItem, 0.7D, 50D);
        ItemStack poisonedOut = recycling.assemble(grid(poisoned), helper.getLevel().registryAccess());
        if (RbmkPelletItem.state(poisonedOut) != 6 || poisonedOut.getCount() != 8
                || poisonedOut.getTag().getInt("CustomModelData") != 6) {
            helper.fail("Poisoned rod did not produce xenon state 6"); return;
        }
        ItemStack nearly = rodStack(ueuItem, 0.7D, 49.999D);
        if (RbmkPelletItem.state(recycling.assemble(grid(nearly), helper.getLevel().registryAccess())) != 1) {
            helper.fail("Poison below 50 produced a xenon state"); return;
        }
        ItemStack fresh = new ItemStack(ueuItem);
        CraftingContainer freshGrid = grid(fresh);
        if (!recycling.matches(freshGrid, helper.getLevel())
                || !recycling.assemble(freshGrid, helper.getLevel().registryAccess()).isEmpty()) {
            helper.fail("Fresh rod must match but assemble to nothing (enrichment > 0.99)"); return;
        }
        ItemStack hotCore = rodStack(ueuItem, 0.5D, 0D);
        RbmkFuelRodItem.setCoreHeat(hotCore, 50D);
        ItemStack hotHull = rodStack(ueuItem, 0.5D, 0D);
        RbmkFuelRodItem.setHullHeat(hotHull, 50D);
        if (recycling.matches(grid(hotCore), helper.getLevel()) || recycling.matches(grid(hotHull), helper.getLevel())
                || !recycling.assemble(grid(hotCore), helper.getLevel().registryAccess()).isEmpty()) {
            helper.fail("Hot rod was accepted by the recycling recipe"); return;
        }
        if (recycling.matches(grid(new ItemStack(RbmkItems.RBMK_FUEL_TEST.get())), helper.getLevel())
                || recycling.matches(grid(rodStack(ueuItem, 0.5D, 0D), rodStack(ueuItem, 0.5D, 0D)), helper.getLevel())
                || recycling.matches(grid(new ItemStack(Items.IRON_INGOT)), helper.getLevel())) {
            helper.fail("Test rod, multiple stacks or a foreign item matched the recycling recipe"); return;
        }
        CraftingContainer recipeGrid = grid(rodStack(ueuItem, 0.5D, 0D));
        var selected = helper.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, recipeGrid, helper.getLevel());
        if (selected.isEmpty() || !selected.get().getId().equals(new ResourceLocation(HbmPort.MOD_ID, "rbmk_fuel_crafting"))) {
            helper.fail("Recipe manager did not select the RBMK recycling recipe"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "rbmkpellet1")
    public static void silexTableAccountsForAll295RecipesWithNoSkips(GameTestHelper helper) {
        if (SilexRecipes.ORIGINAL_RECIPES != 295 || SilexRecipes.ENUMERATED_RECIPES != 40
                || SilexRecipes.RBMK_RECIPES != 255 || SilexRecipes.RBMK_ENTRIES != 51
                || SilexRecipes.RBMK_DAMAGE_STATES != 5 || SilexRecipes.PROCESS_TIME != 100
                || SilexRecipes.PRIME != 137) {
            helper.fail("SILEX recipe constants changed"); return;
        }
        if (SilexRecipes.portedCount() != 295 || SilexRecipes.examinedCount() != 295
                || SilexRecipes.skippedCount() != 0 || SilexRecipes.entries().size() != 295) {
            helper.fail("SILEX counts are wrong: ported=" + SilexRecipes.portedCount()
                    + " examined=" + SilexRecipes.examinedCount() + " skipped=" + SilexRecipes.skippedCount()
                    + " entries=" + SilexRecipes.entries().size()); return;
        }
        Map<String, Integer> reasons = SilexRecipes.skippedReasons();
        if (!reasons.isEmpty()) {
            helper.fail("Expected no SILEX skip reasons, got " + reasons); return;
        }
        Set<String> pelletKeys = new HashSet<>();
        for (SilexRecipes.Entry entry : SilexRecipes.entries()) {
            if (entry.key().stack().getItem() instanceof RbmkPelletItem pellet) {
                String key = pellet.type().id + "@" + RbmkPelletItem.state(entry.key().stack());
                if (!pelletKeys.add(key)) { helper.fail("Duplicate SILEX pellet key " + key); return; }
            }
        }
        if (pelletKeys.size() != 255) {
            helper.fail("Expected 255 pellet SILEX entries, got " + pelletKeys.size()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "rbmkpellet1")
    public static void pelletSilexRecipesMatchOriginalForEveryFamilyAndDamageState(GameTestHelper helper) {
        int matched = 0;
        for (RbmkPelletType type : RbmkPelletType.values()) {
            Item item = RbmkPelletRegistration.item(type);
            for (int state = 0; state <= 9; state++) {
                Expected expected = expectedRecipe(type, state);
                ItemStack stack = RbmkPelletItem.make(type, state);
                SilexRecipes.SilexRecipe actual = SilexRecipes.getOutput(stack);
                if (expected == null) {
                    if (actual != null) {
                        helper.fail("Unexpected SILEX recipe for " + type.id + " state " + state); return;
                    }
                    continue;
                }
                matched++;
                if (actual == null) {
                    helper.fail("Missing SILEX recipe for " + type.id + " state " + state); return;
                }
                if (actual.fluidProduced != expected.produced || actual.fluidConsumed != expected.consumed
                        || actual.laserStrength != expected.mode || actual.outputs.size() != expected.ids.length) {
                    helper.fail("SILEX recipe header/output count wrong for " + type.id + " state " + state
                            + ": " + actual.fluidProduced + "/" + actual.fluidConsumed + "/" + actual.laserStrength
                            + "/" + actual.outputs.size()); return;
                }
                int total = 0;
                for (int k = 0; k < expected.ids.length; k++) {
                    SilexRecipes.WeightedOutput output = actual.outputs.get(k);
                    String actualId = BuiltInRegistries.ITEM.getKey(output.stack().getItem()).toString();
                    if (!actualId.equals(expected.ids[k]) || output.stack().getCount() != 1
                            || output.weight() != expected.weights[k]) {
                        helper.fail("SILEX output " + k + " wrong for " + type.id + " state " + state
                                + ": " + actualId + " x" + output.stack().getCount() + " w" + output.weight()
                                + " instead of " + expected.ids[k] + " x1 w" + expected.weights[k]); return;
                    }
                    total += output.weight();
                }
                if (actual.totalWeight() != total) {
                    helper.fail("SILEX total weight wrong for " + type.id + " state " + state); return;
                }
            }
            SilexRecipes.SilexRecipe fresh = SilexRecipes.getOutput(new ItemStack(item));
            Expected expectedFresh = expectedRecipe(type, 0);
            if (expectedFresh == null) {
                if (fresh != null) { helper.fail("Tagless fresh stack unexpectedly matched SILEX for " + type.id); return; }
            } else if (fresh == null || fresh != SilexRecipes.getOutput(RbmkPelletItem.make(type, 0))) {
                helper.fail("Tagless fresh stack did not resolve to the state-0 recipe for " + type.id); return;
            }
        }
        if (matched != 255) {
            helper.fail("Expected 255 matched pellet SILEX recipes, got " + matched); return;
        }
        SilexRecipes.SilexRecipe drx = SilexRecipes.getOutput(RbmkPelletItem.make(RbmkPelletType.DRX, 5));
        if (drx == null || drx.outputs.size() != 6 || drx.totalWeight() != 6
                || drx.laserStrength != FelWavelength.GAMMA) {
            helper.fail("The DRX recipe does not carry the six undefined picks at GAMMA"); return;
        }
        SilexRecipes.SilexRecipe balefire = SilexRecipes.getOutput(RbmkPelletItem.make(RbmkPelletType.BALEFIRE, 4));
        if (balefire == null || balefire.fluidProduced != 400 || balefire.laserStrength != FelWavelength.UV
                || balefire.outputs.get(0).weight() != 10 || balefire.outputs.get(1).weight() != 90) {
            helper.fail("The balefire recipe does not keep 400 mB / UV / 10+90 weights"); return;
        }
        if (SilexRecipes.getOutput(RbmkPelletItem.make(RbmkPelletType.LES, 7)) == null
                || SilexRecipes.getOutput(RbmkPelletItem.make(RbmkPelletType.MES, 7)).outputs.size() != 6
                || SilexRecipes.getOutput(RbmkPelletItem.make(RbmkPelletType.HES, 7)).outputs.size() != 6) {
            helper.fail("LES/MES/HES xenon states must exist without an extra xenon output"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "rbmkpellet1")
    public static void realSilexProcessesPortedPelletRecipes(GameTestHelper helper) {
        SilexEntity silex = SilexGameTests.buildSilex(helper, helper.absolutePos(CORE), FACING);
        if (silex == null) { helper.fail("SILEX core was not created"); return; }
        silex.tank.setFill(1_500);
        silex.setItem(SilexEntity.SLOT_INPUT, RbmkPelletItem.make(RbmkPelletType.UEU, 2));
        for (int i = 0; i < 20; i++) silex.tick();
        if (silex.currentFill != 0 || silex.getItem(SilexEntity.SLOT_INPUT).isEmpty()) {
            helper.fail("Pellet input was loaded before the 21-tick delay"); return;
        }
        silex.tick();
        if (silex.currentFill != 600 || silex.tank.getFill() != 900 || !silex.getItem(SilexEntity.SLOT_INPUT).isEmpty()) {
            helper.fail("Pellet did not load its original 600 mB PEROXIDE buffer: fill=" + silex.currentFill
                    + " tank=" + silex.tank.getFill()); return;
        }
        if (silex.current == null || silex.current.isFluid() || RbmkPelletItem.state(silex.current.stack()) != 2
                || !silex.current.stack().is(RbmkPelletRegistration.item(RbmkPelletType.UEU))) {
            helper.fail("SILEX lost the pellet item/damage state in its input key"); return;
        }
        tickWithMode(silex, FelWavelength.NULL, 10);
        if (silex.progress != 0 || silex.currentFill != 600) { helper.fail("NULL mode processed an IR pellet recipe"); return; }
        tickWithMode(silex, FelWavelength.IR, 99);
        if (silex.progress != 99 || silex.currentFill != 600) { helper.fail("IR pellet progress is not 1/tick"); return; }
        tickWithMode(silex, FelWavelength.IR, 1);
        if (silex.progress != 0 || silex.currentFill != 500 || silex.recipeIndex != SilexRecipes.PRIME) {
            helper.fail("Pellet craft did not consume 100 mB and reset progress: fill=" + silex.currentFill
                    + " progress=" + silex.progress + " index=" + silex.recipeIndex); return;
        }
        if (!silex.getItem(SilexEntity.SLOT_QUEUE).is(registryItem("nugget_uranium"))) {
            helper.fail("First UEU state-2 pick was not nugget_uranium: " + silex.getItem(SilexEntity.SLOT_QUEUE)); return;
        }
        if (!silex.getItem(SilexEntity.SLOT_INPUT).isEmpty()) {
            helper.fail("Pellet was not consumed by loading"); return;
        }

        for (int s = SilexEntity.SLOT_QUEUE; s < SilexEntity.SLOT_QUEUE + SilexEntity.QUEUE_SLOTS; s++) {
            silex.setItem(s, ItemStack.EMPTY);
        }
        silex.setItem(SilexEntity.SLOT_OUTPUT, ItemStack.EMPTY);
        silex.current = null;
        silex.currentFill = 0;
        silex.progress = 0;
        silex.recipeIndex = 0;
        silex.tank.setFill(1_500);
        silex.setItem(SilexEntity.SLOT_INPUT, RbmkPelletItem.make(RbmkPelletType.HEU233, 8));
        for (int i = 0; i < 21; i++) silex.tick();
        if (silex.currentFill != 600 || RbmkPelletItem.state(silex.current.stack()) != 8) {
            helper.fail("Xenon state-8 HEU233 pellet did not load"); return;
        }
        tickWithMode(silex, FelWavelength.IR, 100);
        if (!silex.getItem(SilexEntity.SLOT_QUEUE).is(registryItem("powder_xe135_tiny")) || silex.currentFill != 500) {
            helper.fail("Xenon pellet recipe first pick was not powder_xe135_tiny: "
                    + silex.getItem(SilexEntity.SLOT_QUEUE)); return;
        }

        for (int s = SilexEntity.SLOT_QUEUE; s < SilexEntity.SLOT_QUEUE + SilexEntity.QUEUE_SLOTS; s++) {
            silex.setItem(s, ItemStack.EMPTY);
        }
        silex.setItem(SilexEntity.SLOT_OUTPUT, ItemStack.EMPTY);
        silex.current = SilexKey.item(RbmkPelletItem.make(RbmkPelletType.PO210BE, 4));
        silex.currentFill = 600;
        silex.progress = 0;
        silex.recipeIndex = 0;
        tickWithMode(silex, FelWavelength.IR, 100);
        if (!silex.getItem(SilexEntity.SLOT_QUEUE).is(registryItem("nugget_polonium")) || silex.currentFill != 500) {
            helper.fail("Five-state disableXenon pellet state 4 did not process its first pick: "
                    + silex.getItem(SilexEntity.SLOT_QUEUE)); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "rbmkpellet1")
    public static void silexPersistsPelletDamageStateAcrossNbtRoundTrip(GameTestHelper helper) {
        SilexEntity silex = SilexGameTests.buildSilex(helper, helper.absolutePos(CORE), FACING);
        if (silex == null) { helper.fail("SILEX core was not created"); return; }
        silex.tank.setFill(1_234);
        silex.current = SilexKey.item(RbmkPelletItem.make(RbmkPelletType.UEU, 7));
        silex.currentFill = 600;
        silex.progress = 55;
        silex.recipeIndex = 274;
        CompoundTag tag = silex.saveWithoutMetadata();
        if (!tag.contains("stackTag") || !tag.getString("item").equals("hbm:rbmk_pellet_ueu")) {
            helper.fail("SILEX NBT did not save the pellet stack tag"); return;
        }
        SilexEntity loaded = new SilexEntity(helper.absolutePos(CORE).offset(30, 0, 0), silex.getBlockState());
        loaded.load(tag);
        if (loaded.current == null || loaded.current.isFluid()
                || !loaded.current.stack().is(RbmkPelletRegistration.item(RbmkPelletType.UEU))
                || RbmkPelletItem.state(loaded.current.stack()) != 7 || loaded.currentFill != 600
                || loaded.recipeIndex != 274) {
            helper.fail("SILEX NBT round trip lost the pellet damage state or buffer"); return;
        }
        SilexRecipes.SilexRecipe recipe = SilexRecipes.getOutput(loaded.current.stack());
        if (recipe == null || recipe.fluidProduced != 600 || recipe.outputs.size() != 5) {
            helper.fail("Loaded pellet state does not resolve its recipe"); return;
        }
        silex.load(tag);
        silex.progress = 0;
        silex.recipeIndex = 0;
        for (int i = 0; i < 25; i++) {
            silex.mode = FelWavelength.UV;
            silex.tick();
        }
        if (silex.currentFill != 500 || !silex.getItem(SilexEntity.SLOT_QUEUE).is(registryItem("powder_xe135_tiny"))) {
            helper.fail("Loaded SILEX did not process the persisted state-7 pellet: "
                    + silex.getItem(SilexEntity.SLOT_QUEUE) + " fill=" + silex.currentFill); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "rbmkpellet1")
    public static void noSkippedRowsRemainAndOreTikiteRowIsLoaded(GameTestHelper helper) {
        if (SilexRecipes.skippedCount() != 0 || !SilexRecipes.skippedReasons().isEmpty()) {
            helper.fail("SILEX remainder changed: " + SilexRecipes.skippedReasons()); return;
        }
        if (!BuiltInRegistries.BLOCK.containsKey(new ResourceLocation(HbmPort.MOD_ID, "ore_tikite"))
                || !BuiltInRegistries.ITEM.containsKey(new ResourceLocation(HbmPort.MOD_ID, "ore_tikite"))) {
            helper.fail("ore_tikite is not registered, so the SILEX ore_tikite row must be skipped"); return;
        }
        if (SilexRecipes.getOutput(new ItemStack(BuiltInRegistries.ITEM.get(
                new ResourceLocation(HbmPort.MOD_ID, "ore_tikite")))) == null) {
            helper.fail("The SILEX ore_tikite row is not loaded"); return;
        }
        for (String id : NO_SILEX) {
            RbmkPelletType type = RbmkPelletType.byId(id);
            if (type == null) { helper.fail("Missing no-recipe pellet family " + id); return; }
            for (int state = 0; state <= 9; state++) {
                if (SilexRecipes.getOutput(RbmkPelletItem.make(type, state)) != null) {
                    helper.fail("No-recipe original pellet " + id + " state " + state + " gained a SILEX recipe"); return;
                }
            }
        }
        Set<String> pelletKeys = new HashSet<>();
        for (SilexRecipes.Entry entry : SilexRecipes.entries()) {
            if (entry.key().stack().getItem() instanceof RbmkPelletItem pellet) {
                pelletKeys.add(pellet.type().id + "@" + RbmkPelletItem.state(entry.key().stack()));
            }
        }
        for (String id : NO_SILEX) {
            for (int state = 0; state <= 9; state++) {
                if (pelletKeys.contains(id + "@" + state)) {
                    helper.fail("Unexpected SILEX entry list item for " + id + " state " + state); return;
                }
            }
        }
        if (!pelletKeys.contains("rbmk_pellet_ueu@0") || !pelletKeys.contains("rbmk_pellet_drx@9")
                || !pelletKeys.contains("rbmk_pellet_po210be@4") || pelletKeys.contains("rbmk_pellet_po210be@5")) {
            helper.fail("Pellet SILEX entry set does not match the original 51x5 table"); return;
        }
        helper.succeed();
    }

    /// HELPERS ///

    private record Expected(int produced, int consumed, FelWavelength mode, String[] ids, int[] weights) { }

    private static Expected exp(int produced, int consumed, FelWavelength mode, Object... pairs) {
        String[] ids = new String[pairs.length / 2];
        int[] weights = new int[pairs.length / 2];
        for (int i = 0; i < ids.length; i++) {
            ids[i] = (String) pairs[i * 2];
            weights[i] = (Integer) pairs[i * 2 + 1];
        }
        return new Expected(produced, consumed, mode, ids, weights);
    }

    private static Expected expectedRecipe(RbmkPelletType type, int state) {
        if (state < 0 || state > 9) return null;
        if (state >= 5 && !type.xenonEnabled) return null;
        int i = state % 5;
        boolean x = state >= 5;
        return switch (type) {
            case UEU -> x ? exp(600, 100, FelWavelength.IR,
                    "hbm:powder_xe135_tiny", 1, "hbm:nugget_uranium", 86 - i * 11,
                    i < 2 ? "hbm:nugget_pu239" : "hbm:nugget_pu_mix", 10 + i * 3,
                    "hbm:nuclear_waste_long_tiny_uranium235", 2 + 3 * i,
                    "hbm:nuclear_waste_short_tiny_uranium235", 1 + 5 * i)
                    : exp(600, 100, FelWavelength.IR,
                    "hbm:nugget_uranium", 86 - i * 11,
                    i < 2 ? "hbm:nugget_pu239" : "hbm:nugget_pu_mix", 10 + i * 3,
                    "hbm:nuclear_waste_long_tiny_uranium235", 2 + 3 * i,
                    "hbm:nuclear_waste_short_tiny_uranium235", 2 + 5 * i);
            case MEU -> x ? exp(600, 100, FelWavelength.IR,
                    "hbm:powder_xe135_tiny", 1, "hbm:nugget_uranium_fuel", 83 - i * 16,
                    i < 1 ? "hbm:nugget_pu239" : "hbm:nugget_pu_mix", 6 + i * 4,
                    "hbm:nuclear_waste_long_tiny_uranium235", 4 + 5 * i,
                    "hbm:nuclear_waste_short_tiny_uranium235", 6 + 7 * i)
                    : exp(600, 100, FelWavelength.IR,
                    "hbm:nugget_uranium_fuel", 84 - i * 16,
                    i < 1 ? "hbm:nugget_pu239" : "hbm:nugget_pu_mix", 6 + i * 4,
                    "hbm:nuclear_waste_long_tiny_uranium235", 4 + 5 * i,
                    "hbm:nuclear_waste_short_tiny_uranium235", 6 + 7 * i);
            case HEU233 -> x ? exp(600, 100, FelWavelength.IR,
                    "hbm:powder_xe135_tiny", 1, "hbm:nugget_u233", 89 - i * 20,
                    "hbm:nuclear_waste_long_tiny_uranium233", 4 + 8 * i,
                    "hbm:nuclear_waste_short_tiny_uranium233", 6 + 12 * i)
                    : exp(600, 100, FelWavelength.IR,
                    "hbm:nugget_u233", 90 - i * 20,
                    "hbm:nuclear_waste_long_tiny_uranium233", 4 + 8 * i,
                    "hbm:nuclear_waste_short_tiny_uranium233", 6 + 12 * i);
            case HEU235 -> x ? exp(600, 100, FelWavelength.IR,
                    "hbm:powder_xe135_tiny", 1, "hbm:nugget_u235", 89 - i * 20,
                    "hbm:nuclear_waste_long_tiny_uranium235", 4 + 8 * i,
                    "hbm:nuclear_waste_short_tiny_uranium235", 6 + 12 * i)
                    : exp(600, 100, FelWavelength.IR,
                    "hbm:nugget_u235", 90 - i * 20,
                    "hbm:nuclear_waste_long_tiny_uranium235", 4 + 8 * i,
                    "hbm:nuclear_waste_short_tiny_uranium235", 6 + 12 * i);
            case UZH -> x ? exp(600, 100, FelWavelength.IR,
                    "hbm:powder_xe135_tiny", 1, "hbm:nugget_zirconium", 75,
                    "hbm:nugget_uranium_fuel", 19 - i * 4, "hbm:nugget_pu_mix", 3 + i * 3,
                    "hbm:nuclear_waste_long_tiny_uranium235", 1 + i,
                    "hbm:nuclear_waste_short_tiny_uranium235", 1 + i)
                    : exp(600, 100, FelWavelength.IR,
                    "hbm:nugget_zirconium", 75, "hbm:nugget_uranium_fuel", 20 - i * 4,
                    "hbm:nugget_pu_mix", 3 + i * 3,
                    "hbm:nuclear_waste_long_tiny_uranium235", 1 + i,
                    "hbm:nuclear_waste_short_tiny_uranium235", 1 + i);
            case THMEU -> x ? exp(600, 100, FelWavelength.IR,
                    "hbm:powder_xe135_tiny", 1, "hbm:nugget_thorium_fuel", 83 - i * 20,
                    "hbm:nugget_u233", 6 + i * 4, "hbm:nuclear_waste_long_tiny_thorium", 10 + 16 * i)
                    : exp(600, 100, FelWavelength.IR,
                    "hbm:nugget_thorium_fuel", 84 - i * 20, "hbm:nugget_u233", 6 + i * 4,
                    "hbm:nuclear_waste_long_tiny_thorium", 10 + 16 * i);
            case LEP -> x ? exp(600, 100, FelWavelength.IR,
                    "hbm:powder_xe135_tiny", 1, "hbm:nugget_plutonium_fuel", 83 - i * 14,
                    i < 1 ? "hbm:nugget_pu239" : "hbm:nugget_pu_mix", 6 + i * 2,
                    "hbm:nuclear_waste_short_tiny_plutonium239", 7 + 8 * i,
                    "hbm:nuclear_waste_short_tiny_plutonium240", 3 + 4 * i)
                    : exp(600, 100, FelWavelength.IR,
                    "hbm:nugget_plutonium_fuel", 84 - i * 14,
                    i < 1 ? "hbm:nugget_pu239" : "hbm:nugget_pu_mix", 6 + i * 2,
                    "hbm:nuclear_waste_short_tiny_plutonium239", 7 + 8 * i,
                    "hbm:nuclear_waste_short_tiny_plutonium240", 3 + 4 * i);
            case MEP -> x ? exp(600, 100, FelWavelength.IR,
                    "hbm:powder_xe135_tiny", 1, "hbm:nugget_pu_mix", 84 - i * 20,
                    "hbm:nuclear_waste_short_tiny_plutonium239", 10 + 10 * i,
                    "hbm:nuclear_waste_short_tiny_plutonium240", 5 + 5 * i)
                    : exp(600, 100, FelWavelength.IR,
                    "hbm:nugget_pu_mix", 85 - i * 20,
                    "hbm:nuclear_waste_short_tiny_plutonium239", 10 + 10 * i,
                    "hbm:nuclear_waste_short_tiny_plutonium240", 5 + 5 * i);
            case HEP239 -> x ? exp(600, 100, FelWavelength.IR,
                    "hbm:powder_xe135_tiny", 1, "hbm:nugget_pu239", 84 - i * 20,
                    "hbm:nuclear_waste_short_tiny_plutonium239", 15 + 20 * i)
                    : exp(600, 100, FelWavelength.IR,
                    "hbm:nugget_pu239", 85 - i * 20,
                    "hbm:nuclear_waste_short_tiny_plutonium239", 15 + 20 * i);
            case HEP241 -> x ? exp(600, 100, FelWavelength.VISIBLE,
                    "hbm:powder_xe135_tiny", 1, "hbm:nugget_pu241", 84 - i * 20,
                    "hbm:nuclear_waste_short_tiny_plutonium241", 15 + 20 * i)
                    : exp(600, 100, FelWavelength.VISIBLE,
                    "hbm:nugget_pu241", 85 - i * 20,
                    "hbm:nuclear_waste_short_tiny_plutonium241", 15 + 20 * i);
            case MEN -> x ? exp(600, 100, FelWavelength.IR,
                    "hbm:powder_xe135_tiny", 1, "hbm:nugget_neptunium_fuel", 83 - i * 14,
                    i < 1 ? "hbm:nugget_pu239" : "hbm:nugget_pu_mix", 6 + i * 2,
                    "hbm:nuclear_waste_long_tiny_neptunium", 4 + 5 * i,
                    "hbm:nuclear_waste_short_tiny_neptunium", 6 + 7 * i)
                    : exp(600, 100, FelWavelength.IR,
                    "hbm:nugget_neptunium_fuel", 84 - i * 14,
                    i < 1 ? "hbm:nugget_pu239" : "hbm:nugget_pu_mix", 6 + i * 2,
                    "hbm:nuclear_waste_long_tiny_neptunium", 4 + 5 * i,
                    "hbm:nuclear_waste_short_tiny_neptunium", 6 + 7 * i);
            case HEN -> x ? exp(600, 100, FelWavelength.IR,
                    "hbm:powder_xe135_tiny", 1, "hbm:nugget_neptunium", 89 - i * 20,
                    "hbm:nuclear_waste_long_tiny_neptunium", 4 + 8 * i,
                    "hbm:nuclear_waste_short_tiny_neptunium", 6 + 12 * i)
                    : exp(600, 100, FelWavelength.IR,
                    "hbm:nugget_neptunium", 90 - i * 20,
                    "hbm:nuclear_waste_long_tiny_neptunium", 4 + 8 * i,
                    "hbm:nuclear_waste_short_tiny_neptunium", 6 + 12 * i);
            case MOX -> x ? exp(600, 100, FelWavelength.IR,
                    "hbm:powder_xe135_tiny", 1, "hbm:nugget_mox_fuel", 83 - i * 20,
                    "hbm:nugget_pu_mix", 6 + i * 4,
                    "hbm:nuclear_waste_long_tiny_uranium235", 2 + 3 * i,
                    "hbm:nuclear_waste_short_tiny_uranium235", 3 + 5 * i,
                    "hbm:nuclear_waste_short_tiny_plutonium239", 5 + 8 * i)
                    : exp(600, 100, FelWavelength.IR,
                    "hbm:nugget_mox_fuel", 84 - i * 20, "hbm:nugget_pu_mix", 6 + i * 4,
                    "hbm:nuclear_waste_long_tiny_uranium235", 2 + 3 * i,
                    "hbm:nuclear_waste_short_tiny_uranium235", 3 + 5 * i,
                    "hbm:nuclear_waste_short_tiny_plutonium239", 5 + 8 * i);
            case LEAUS -> x ? exp(600, 100, FelWavelength.VISIBLE,
                    "hbm:powder_xe135_tiny", 1, "hbm:nugget_australium_lesser", 89 - i * 20,
                    "hbm:nugget_lead", 6 + 12 * i, "hbm:nugget_pb209", 4 + 8 * i)
                    : exp(600, 100, FelWavelength.VISIBLE,
                    "hbm:nugget_australium_lesser", 90 - i * 20, "hbm:nugget_lead", 6 + 12 * i,
                    "hbm:nugget_pb209", 4 + 8 * i);
            case HEAUS -> x ? exp(600, 100, FelWavelength.VISIBLE,
                    "hbm:powder_xe135_tiny", 1, "hbm:nugget_australium_greater", 89 - i * 20,
                    "hbm:nugget_au198", 5 + 10 * i, "minecraft:gold_nugget", 3 + 6 * i,
                    "hbm:nugget_pb209", 2 + 4 * i)
                    : exp(600, 100, FelWavelength.VISIBLE,
                    "hbm:nugget_australium_greater", 90 - i * 20, "hbm:nugget_au198", 5 + 10 * i,
                    "minecraft:gold_nugget", 3 + 6 * i, "hbm:nugget_pb209", 2 + 4 * i);
            case LES -> exp(600, 100, FelWavelength.VISIBLE,
                    "hbm:nugget_les", 90 - i * 20,
                    "hbm:nuclear_waste_long_tiny_neptunium", 2 + 3 * i,
                    "hbm:nuclear_waste_short_tiny_neptunium", 2 + 5 * i,
                    "hbm:nuclear_waste_long_tiny_schrabidium", 1 + 2 * i,
                    "hbm:nuclear_waste_short_tiny_schrabidium", 1 + 2 * i,
                    "hbm:powder_coal_tiny", 4 + 8 * i);
            case MES -> exp(600, 100, FelWavelength.VISIBLE,
                    "hbm:nugget_schrabidium_fuel", 90 - i * 20,
                    "hbm:nuclear_waste_long_tiny_neptunium", 1 + 3 * i,
                    "hbm:nuclear_waste_short_tiny_neptunium", 2 + 4 * i,
                    "hbm:nuclear_waste_long_tiny_schrabidium", 1 + 3 * i,
                    "hbm:nuclear_waste_short_tiny_schrabidium", 2 + 4 * i,
                    "hbm:powder_coal_tiny", 4 + 6 * i);
            case HES -> exp(600, 100, FelWavelength.VISIBLE,
                    "hbm:nugget_hes", 90 - i * 20,
                    "hbm:nuclear_waste_long_tiny_neptunium", 1 + 2 * i,
                    "hbm:nuclear_waste_short_tiny_neptunium", 1 + 3 * i,
                    "hbm:nuclear_waste_long_tiny_schrabidium", 2 + 5 * i,
                    "hbm:nuclear_waste_short_tiny_schrabidium", 4 + 6 * i,
                    "hbm:powder_coal_tiny", 2 + 4 * i);
            case BALEFIRE -> exp(400, 100, FelWavelength.UV,
                    "hbm:powder_balefire", 90 - i * 20, "hbm:nuclear_waste_tiny", 10 + 20 * i);
            case BALEFIRE_GOLD -> exp(600, 100, FelWavelength.VISIBLE,
                    "hbm:nugget_au198", 90 - 20 * i, "hbm:powder_balefire", 10 + 20 * i);
            case FLASHLEAD -> exp(600, 100, FelWavelength.VISIBLE,
                    "hbm:nugget_au198", 44 - 10 * i, "hbm:nugget_pb209", 44 - 10 * i,
                    "hbm:nugget_bismuth", 1 + 6 * i, "hbm:nugget_mercury", 1 + 6 * i,
                    "hbm:nugget_gh336", 10 + 8 * i);
            case PO210BE -> exp(600, 100, FelWavelength.IR,
                    "hbm:nugget_polonium", 45 - 10 * i, "hbm:nugget_beryllium", 45 - 10 * i,
                    "hbm:nugget_lead", 5 + 10 * i, "hbm:powder_coal_tiny", 5 + 10 * i);
            case PU238BE -> x ? exp(600, 100, FelWavelength.IR,
                    "hbm:powder_xe135_tiny", 1, "hbm:nugget_pu238", 44 - 10 * i,
                    "hbm:nugget_beryllium", 45 - 10 * i, "hbm:nugget_lead", 3 + 5 * i,
                    "hbm:nuclear_waste_tiny", 2 + 5 * i, "hbm:powder_coal_tiny", 5 + 10 * i)
                    : exp(600, 100, FelWavelength.IR,
                    "hbm:nugget_pu238", 45 - 10 * i, "hbm:nugget_beryllium", 45 - 10 * i,
                    "hbm:nugget_lead", 3 + 5 * i, "hbm:nuclear_waste_tiny", 2 + 5 * i,
                    "hbm:powder_coal_tiny", 5 + 10 * i);
            case RA226BE -> exp(600, 100, FelWavelength.IR,
                    "hbm:nugget_ra226", 45 - 10 * i, "hbm:nugget_beryllium", 45 - 10 * i,
                    "hbm:nugget_lead", 3 + 5 * i, "hbm:nugget_polonium", 2 + 5 * i,
                    "hbm:powder_coal_tiny", 5 + 10 * i);
            case DRX -> exp(600, 100, FelWavelength.GAMMA,
                    "hbm:undefined", 1, "hbm:undefined", 1, "hbm:undefined", 1,
                    "hbm:undefined", 1, "hbm:undefined", 1, "hbm:undefined", 1);
            case ZFB_BISMUTH -> x ? exp(600, 100, FelWavelength.VISIBLE,
                    "hbm:powder_xe135_tiny", 3, "hbm:nugget_uranium", 50 - i * 10,
                    "hbm:nugget_pu241", 50 - i * 10, "hbm:nugget_bismuth", 50 + i * 20,
                    "hbm:nugget_zirconium", 147)
                    : exp(600, 100, FelWavelength.VISIBLE,
                    "hbm:nugget_uranium", 50 - i * 10, "hbm:nugget_pu241", 50 - i * 10,
                    "hbm:nugget_bismuth", 50 + i * 20, "hbm:nugget_zirconium", 150);
            case ZFB_PU241 -> x ? exp(600, 100, FelWavelength.VISIBLE,
                    "hbm:powder_xe135_tiny", 3, "hbm:nugget_u235", 50 - i * 10,
                    "hbm:nugget_pu240", 50 - i * 10, "hbm:nugget_pu241", 50 + i * 20,
                    "hbm:nugget_zirconium", 147)
                    : exp(600, 100, FelWavelength.VISIBLE,
                    "hbm:nugget_u235", 50 - i * 10, "hbm:nugget_pu240", 50 - i * 10,
                    "hbm:nugget_pu241", 50 + i * 20, "hbm:nugget_zirconium", 150);
            case ZFB_AM_MIX -> x ? exp(600, 100, FelWavelength.VISIBLE,
                    "hbm:powder_xe135_tiny", 3, "hbm:nugget_pu241", 100 - i * 20,
                    "hbm:nugget_am_mix", 50 + i * 20, "hbm:nugget_zirconium", 147)
                    : exp(600, 100, FelWavelength.VISIBLE,
                    "hbm:nugget_pu241", 100 - i * 20, "hbm:nugget_am_mix", 50 + i * 20,
                    "hbm:nugget_zirconium", 150);
            case LEA, MEA, HEA241, HEA242 -> null;
        };
    }

    private static void tickWithMode(SilexEntity silex, FelWavelength mode, int ticks) {
        for (int i = 0; i < ticks; i++) {
            silex.mode = mode;
            silex.tick();
        }
    }

    private static Item registryItem(String path) {
        return BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, path));
    }

    private static TransientCraftingContainer grid(ItemStack... stacks) {
        AbstractContainerMenu menu = new AbstractContainerMenu(null, 0) {
            @Override public boolean stillValid(Player player) { return true; }
            @Override public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }
        };
        TransientCraftingContainer grid = new TransientCraftingContainer(menu, 3, 3);
        int slot = 0;
        for (ItemStack stack : stacks) {
            if (stack == null) continue;
            grid.setItem(slot++, stack);
        }
        return grid;
    }

    private static ItemStack rodStack(Item item, double enrichment, double poison) {
        ItemStack stack = new ItemStack(item);
        RbmkFuelRodItem rod = (RbmkFuelRodItem) item;
        RbmkFuelRodItem.setYield(stack, enrichment * rod.yield);
        if (poison != 0D) RbmkFuelRodItem.setPoison(stack, poison);
        return stack;
    }

    private static String readResource(String path) {
        try (InputStream in = RbmkPelletGameTests.class.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            return null;
        }
    }

    private static String sha256(String path) {
        try (InputStream in = RbmkPelletGameTests.class.getResourceAsStream(path)) {
            if (in == null) return null;
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(in.readAllBytes()));
        } catch (IOException | NoSuchAlgorithmException exception) {
            return null;
        }
    }
}
