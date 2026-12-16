package com.hbm.port.item.breedrod;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.mojang.authlib.GameProfile;
import com.hbm.port.block.bomb.nuke.NukeBomb2Registration;
import com.hbm.port.item.bobmazon.BobmazonOffers;
import com.hbm.port.item.kits.MagicBookRecipes;
import com.hbm.port.machine.reactorlegacy.BreederRecipes;
import com.hbm.port.machine.reactorlegacy.BreedingReactorEntity;
import com.hbm.port.machine.reactorlegacy.BreedingRodItem;
import com.hbm.port.machine.reactorlegacy.ReactorLegacyRegistration;
import com.hbm.port.machine.reactorlegacy.ResearchReactorEntity;
import com.hbm.port.material.missing2.MissingItems2Registration;
import com.hbm.port.material.zirnox.ZirnoxRodRegistration;
import com.hbm.port.radiation.source.HazardRegistry;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Slice breedrod1: the complete original breeding-rod family, its crafting table, the breeder
 * recipe table and a real breeding-reactor run, the original rod RADIATION values, the one real
 * missing {@code ModItems.rod_of_discord} item, and the 71 lang-only legacy rod names that are
 * not items in the 1.7.10 original.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class BreedRodGameTests {
    private static final String TEMPLATE = "empty";
    private static final Path ROOT = Files.isDirectory(Path.of("merge")) ? Path.of("") : Path.of("..");
    private static final List<String> LOCALES = List.of("de_de", "en_us", "fr_fr", "it_it", "ja_jp",
            "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn");
    private static final String[][] BILLETS = {
            {"co", "billet_cobalt"}, {"co60", "billet_co60"}, {"ra226", "billet_ra226"},
            {"ac227", "billet_actinium"}, {"th232", "billet_th232"}, {"thf", "billet_thorium_fuel"},
            {"u235", "billet_u235"}, {"np237", "billet_neptunium"}, {"u238", "billet_u238"},
            {"pu238", "billet_pu238"}, {"pu239", "billet_pu239"}, {"rgp", "billet_pu_mix"},
            {"waste", "billet_nuclear_waste"}, {"uranium", "billet_uranium"}
    };
    private static final Map<String, String> ROD_OF_DISCORD_LANG = Map.of(
            "de_de", "Rute der Zwietracht",
            "en_us", "Rod of Discord",
            "fr_fr", "Rod of Discord",
            "it_it", "Rod of Discord",
            "ja_jp", "不和の棒",
            "pl_pl", "Rod of Discord",
            "pt_br", "Vara da Discórdia",
            "ru_ru", "Жезл раздора",
            "uk_ua", "Жезл розбрату",
            "zh_cn", "混沌传送杖");

    private record RodRecipeSpec(String id, List<String> ingredients, String result, int count, boolean shaped) { }

    private static void check(GameTestHelper h, boolean condition, String message) {
        if (!condition) h.fail(message);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, path);
    }

    private static byte[] resource(String path) throws Exception {
        try (InputStream in = BreedRodGameTests.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("Missing resource " + path);
            return in.readAllBytes();
        }
    }

    private static JsonObject jsonResource(String path) throws Exception {
        return JsonParser.parseString(new String(resource(path), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static JsonObject jsonFile(Path path) throws Exception {
        return JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static String sha256(byte[] bytes) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        StringBuilder hex = new StringBuilder();
        for (byte b : digest.digest(bytes)) hex.append(String.format("%02x", b));
        return hex.toString();
    }

    private static RodRecipeSpec shapeless(String id, List<String> ingredients, String result, int count) {
        return new RodRecipeSpec(id, ingredients, result, count, false);
    }

    private static RodRecipeSpec shapeless(String id, String result, int count, String... ingredients) {
        return new RodRecipeSpec(id, List.of(ingredients), result, count, false);
    }

    private static List<RodRecipeSpec> breedingRodRecipes() {
        List<RodRecipeSpec> specs = new ArrayList<>();
        List<String> emptyRod = new ArrayList<>();
        for (int i = 0; i < 6; i++) emptyRod.add("plate_steel");
        emptyRod.add("plate_lead");
        emptyRod.add("plate_lead");
        specs.add(new RodRecipeSpec("rod_empty", emptyRod, "rod_empty", 16, true));
        specs.add(shapeless("rod_empty_from_rod_dual_empty", "rod_empty", 2, "rod_dual_empty"));
        specs.add(shapeless("rod_dual_empty_from_rod_empty", "rod_dual_empty", 1, "rod_empty", "rod_empty"));
        specs.add(shapeless("rod_empty_from_rod_quad_empty", "rod_empty", 4, "rod_quad_empty"));
        specs.add(shapeless("rod_quad_empty_from_rod_empty", "rod_quad_empty", 1,
                "rod_empty", "rod_empty", "rod_empty", "rod_empty"));
        specs.add(shapeless("rod_quad_empty_from_rod_dual_empty", "rod_quad_empty", 1,
                "rod_dual_empty", "rod_dual_empty"));

        String[] sizeNames = {"single", "dual", "quad"};
        String[] emptyIds = {"rod_empty", "rod_dual_empty", "rod_quad_empty"};
        int[] itemCounts = {1, 2, 4};
        for (int si = 0; si < sizeNames.length; si++) {
            String size = sizeNames[si];
            String empty = emptyIds[si];
            int n = itemCounts[si];
            String prefix = size.equals("single") ? "rod_" : "rod_" + size + "_";
            List<String> lithiumLoad = new ArrayList<>();
            lithiumLoad.add(empty);
            for (int i = 0; i < n; i++) lithiumLoad.add("lithium");
            specs.add(shapeless("rod_" + size + "_lithium_from_lithium", lithiumLoad, prefix + "lithium", 1));
            specs.add(shapeless("lithium_from_rod_" + size + "_lithium", "lithium", n, prefix + "lithium"));
            for (String[] pair : BILLETS) {
                String type = pair[0];
                String billet = pair[1];
                List<String> load = new ArrayList<>();
                load.add(empty);
                for (int i = 0; i < n; i++) load.add(billet);
                specs.add(shapeless("rod_" + size + "_" + type + "_from_billet", load, prefix + type, 1));
                specs.add(shapeless(billet + "_from_rod_" + size + "_" + type, billet, n, prefix + type));
            }
        }

        specs.add(shapeless("rod_single_lead_from_lead", "rod_lead", 1,
                "rod_empty", "nugget_lead", "nugget_lead", "nugget_lead", "nugget_lead", "nugget_lead", "nugget_lead"));
        specs.add(shapeless("rod_dual_lead_from_lead", "rod_dual_lead", 1,
                "rod_dual_empty", "ingot_lead", "nugget_lead", "nugget_lead", "nugget_lead"));
        specs.add(shapeless("rod_quad_lead_from_lead", "rod_quad_lead", 1,
                "rod_quad_empty", "ingot_lead", "ingot_lead", "nugget_lead", "nugget_lead",
                "nugget_lead", "nugget_lead", "nugget_lead", "nugget_lead"));
        specs.add(shapeless("lead_from_rod_lead", "nugget_lead", 6, "rod_lead"));
        specs.add(shapeless("lead_from_rod_dual_lead", "nugget_lead", 12, "rod_dual_lead"));
        specs.add(shapeless("lead_from_rod_quad_lead", "nugget_lead", 24, "rod_quad_lead"));

        specs.add(shapeless("cell_tritium_from_rod_tritium", "cell_tritium", 1, "rod_tritium", "cell_empty"));
        specs.add(shapeless("cell_tritium_from_rod_dual_tritium", "cell_tritium", 2,
                "rod_dual_tritium", "cell_empty", "cell_empty"));
        specs.add(shapeless("cell_tritium_from_rod_quad_tritium", "cell_tritium", 4,
                "rod_quad_tritium", "cell_empty", "cell_empty", "cell_empty", "cell_empty"));
        return specs;
    }

    private static void checkRodRecipe(GameTestHelper h, RodRecipeSpec spec) {
        Recipe<?> recipe = h.getLevel().getRecipeManager().byKey(id(spec.id())).orElse(null);
        check(h, recipe instanceof CraftingRecipe, "Missing original rod recipe " + spec.id());
        CraftingRecipe crafting = (CraftingRecipe) recipe;
        ItemStack result = crafting.getResultItem(h.getLevel().registryAccess());
        Item expected = BuiltInRegistries.ITEM.get(id(spec.result()));
        check(h, expected != Items.AIR && result.is(expected) && result.getCount() == spec.count(),
                "Recipe " + spec.id() + " produces " + result + " instead of " + spec.count() + " " + spec.result());
        if (spec.shaped()) {
            check(h, recipe instanceof ShapedRecipe shaped && shaped.getWidth() == 3 && shaped.getHeight() == 3,
                    spec.id() + " is not the original 3x3 shaped recipe");
        } else {
            check(h, recipe instanceof ShapelessRecipe, spec.id() + " is not a shapeless recipe");
        }
        List<String> actual = new ArrayList<>();
        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient.isEmpty()) continue;
            ItemStack[] stacks = ingredient.getItems();
            check(h, stacks.length == 1, spec.id() + " has a multi-item ingredient " + Arrays.toString(stacks));
            ResourceLocation key = BuiltInRegistries.ITEM.getKey(stacks[0].getItem());
            check(h, HbmPort.MOD_ID.equals(key.getNamespace()), spec.id() + " ingredient outside hbm: " + key);
            actual.add(key.getPath());
        }
        List<String> expectedIngredients = new ArrayList<>(spec.ingredients());
        Collections.sort(actual);
        Collections.sort(expectedIngredients);
        check(h, actual.equals(expectedIngredients),
                spec.id() + " ingredients " + actual + " expected " + expectedIngredients);
    }

    /** Original {@code HazardRegistry.registerBreedingRodRadiation} base values. */
    private static float originalRodBase(BreedingRodItem.Type type) {
        return switch (type) {
            case TRITIUM -> 0.001F;
            case CO60 -> 30.0F;
            case RA226 -> 7.5F;
            case AC227 -> 30.0F;
            case TH232 -> 0.1F;
            case THF -> 1.75F;
            case U235 -> 1.0F;
            case NP237 -> 2.5F;
            case U238 -> 0.25F;
            case PU238 -> 10.0F;
            case PU239 -> 5.0F;
            case RGP -> 6.25F;
            case WASTE -> 15.0F;
            case URANIUM -> 0.35F;
            default -> 0F;
        };
    }

    @GameTest(template = TEMPLATE, batch = "breedrod1")
    public static void rodRegistrationVariantsStatsAndAssets(GameTestHelper h) throws Exception {
        String[] expectedTypes = {"lithium", "tritium", "co", "co60", "th232", "thf", "u235", "np237",
                "u238", "pu238", "pu239", "rgp", "waste", "lead", "uranium", "ra226", "ac227"};
        BreedingRodItem.Type[] types = BreedingRodItem.Type.values();
        check(h, types.length == 17, "BreedingRodType count " + types.length);
        for (int i = 0; i < expectedTypes.length; i++) {
            check(h, types[i].id().equals(expectedTypes[i]), "BreedingRodType order changed at " + i);
        }
        check(h, ReactorLegacyRegistration.RODS.size() == 51, "RODS size " + ReactorLegacyRegistration.RODS.size());
        check(h, ZirnoxRodRegistration.rodItems().size() == 22,
                "ZIRNOX rod map size " + ZirnoxRodRegistration.rodItems().size());
        String[] emptyIds = {"rod_empty", "rod_dual_empty", "rod_quad_empty"};
        for (String emptyId : emptyIds) {
            Item empty = MissingItems2Registration.item(emptyId);
            check(h, empty != null, "Missing " + emptyId);
            check(h, new ItemStack(empty).getMaxStackSize() == 64, emptyId + " stack size");
            check(h, new ItemStack(empty).getCraftingRemainingItem().isEmpty(), emptyId + " must have no remainder");
        }

        int checked = 0;
        for (BreedingRodItem.Type type : types) {
            for (BreedingRodItem.Size size : BreedingRodItem.Size.values()) {
                String itemId = size.id(type);
                Item item = ReactorLegacyRegistration.rod(type, size);
                check(h, item != null, "Missing rod " + itemId);
                check(h, ReactorLegacyRegistration.item(itemId) == item, "Item map mismatch " + itemId);
                check(h, BuiltInRegistries.ITEM.getKey(item).equals(id(itemId)), "Registry id " + itemId);
                check(h, item instanceof BreedingRodItem, itemId + " is not a BreedingRodItem");
                BreedingRodItem rod = (BreedingRodItem) item;
                check(h, rod.type() == type && rod.size() == size, itemId + " wrong type/size");
                check(h, item.getMaxStackSize() == 64, itemId + " stack size " + item.getMaxStackSize());
                String emptyId = switch (size) {
                    case SINGLE -> "rod_empty";
                    case DUAL -> "rod_dual_empty";
                    case QUAD -> "rod_quad_empty";
                };
                check(h, new ItemStack(item).getCraftingRemainingItem().is(MissingItems2Registration.item(emptyId)),
                        itemId + " crafting remainder is not " + emptyId);
                check(h, item.getCraftingRemainingItem() == MissingItems2Registration.item(emptyId),
                        itemId + " no-arg remainder is not " + emptyId);
                check(h, new ItemStack(item).getDescriptionId().equals("item.hbm." + itemId),
                        itemId + " description id " + new ItemStack(item).getDescriptionId());

                String origPrefix = switch (size) {
                    case SINGLE -> "rod.";
                    case DUAL -> "rod_dual.";
                    case QUAD -> "rod_quad.";
                };
                byte[] portTexture = resource("/assets/hbm/textures/item/" + itemId + ".png");
                byte[] originalTexture = Files.readAllBytes(ROOT.resolve(
                        "../src/main/resources/assets/hbm/textures/items/" + origPrefix + type.id() + ".png"));
                check(h, Arrays.equals(portTexture, originalTexture),
                        itemId + " texture is not byte-identical to the original metadata texture");
                JsonObject model = jsonResource("/assets/hbm/models/item/" + itemId + ".json");
                check(h, model.getAsJsonObject("textures").get("layer0").getAsString().equals("hbm:item/" + itemId),
                        itemId + " model texture reference");
                for (String locale : LOCALES) {
                    JsonObject lang = jsonFile(ROOT.resolve("src/main/resources/assets/hbm/lang/" + locale + ".json"));
                    check(h, lang.has("item.hbm." + itemId) && !lang.get("item.hbm." + itemId).getAsString().isBlank(),
                            itemId + " missing " + locale + " lang key");
                }
                checked++;
            }
        }
        check(h, checked == 51, "Checked " + checked + " breeding rods");
        check(h, NukeBomb2Registration.ROD_QUAD_LEAD.get() == ReactorLegacyRegistration.rod(
                BreedingRodItem.Type.LEAD, BreedingRodItem.Size.QUAD), "NukeBomb2 LEAD quad mismatch");
        check(h, NukeBomb2Registration.ROD_QUAD_URANIUM.get() == ReactorLegacyRegistration.rod(
                BreedingRodItem.Type.URANIUM, BreedingRodItem.Size.QUAD), "NukeBomb2 URANIUM quad mismatch");
        check(h, NukeBomb2Registration.ROD_QUAD_NP237.get() == ReactorLegacyRegistration.rod(
                BreedingRodItem.Type.NP237, BreedingRodItem.Size.QUAD), "NukeBomb2 NP237 quad mismatch");
        for (Map.Entry<String, ?> entry : ZirnoxRodRegistration.rodItems().entrySet()) {
            check(h, BuiltInRegistries.ITEM.getOptional(id(entry.getKey())).isPresent(),
                    "Existing ZIRNOX rod disappeared: " + entry.getKey());
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "breedrod1")
    public static void legacyRodLangKeysAreOrphansNotItems(GameTestHelper h) throws Exception {
        Path originalLang = ROOT.resolve("../src/main/resources/assets/hbm/lang/en_US.lang");
        List<String> keys = new ArrayList<>();
        for (String line : Files.readAllLines(originalLang, StandardCharsets.UTF_8)) {
            if (line.startsWith("item.rod") && line.contains(".name=")) {
                keys.add(line.substring(5, line.indexOf(".name=")));
            }
        }
        check(h, keys.size() == 178, "Original rod lang key count " + keys.size());
        List<String> dotKeys = new ArrayList<>();
        List<String> flatKeys = new ArrayList<>();
        for (String key : keys) {
            if (key.indexOf('.') >= 0) dotKeys.add(key);
            else flatKeys.add(key);
        }
        check(h, dotKeys.size() == 51, "Original metadata rod lang keys " + dotKeys.size());
        check(h, flatKeys.size() == 127, "Original flat rod lang keys " + flatKeys.size());

        Set<String> realFlat = new HashSet<>();
        for (BreedingRodItem.Type type : BreedingRodItem.Type.values()) {
            for (BreedingRodItem.Size size : BreedingRodItem.Size.values()) realFlat.add(size.id(type));
        }
        realFlat.addAll(List.of("rod_empty", "rod_dual_empty", "rod_quad_empty", "rod_of_discord"));
        realFlat.addAll(ZirnoxRodRegistration.rodItems().keySet());
        check(h, realFlat.size() == 77, "Real rod id count " + realFlat.size());
        List<String> orphans = new ArrayList<>();
        for (String key : flatKeys) if (!realFlat.contains(key)) orphans.add(key);
        check(h, orphans.size() == 71, "Expected 71 legacy-only orphan rod keys, got " + orphans.size());
        check(h, !orphans.contains("rod_of_discord"), "rod_of_discord is a real original item");
        check(h, flatKeys.contains("rod_of_discord"), "rod_of_discord key missing from original lang");
        String modItems = Files.readString(ROOT.resolve("../src/main/java/com/hbm/items/ModItems.java"),
                StandardCharsets.UTF_8);
        for (String orphan : orphans) {
            check(h, !modItems.contains("\"" + orphan + "\""), orphan + " unexpectedly registered in original ModItems");
            check(h, !Files.exists(ROOT.resolve("../src/main/resources/assets/hbm/textures/items/" + orphan + ".png")),
                    orphan + " unexpectedly has an original texture");
            check(h, BuiltInRegistries.ITEM.getOptional(id(orphan)).isEmpty(),
                    orphan + " must remain absent from the port registry");
        }
        check(h, Files.exists(ROOT.resolve("../src/main/java/com/hbm/items/machine/ItemBreedingRod.java")),
                "original ItemBreedingRod.java missing");
        check(h, !Files.exists(ROOT.resolve("../src/main/java/com/hbm/items/machine/ItemReactorRod.java")),
                "original ItemReactorRod.java unexpectedly exists");
        check(h, modItems.contains(".setUnlocalizedName(\"rod_of_discord\")"),
                "original ModItems has no rod_of_discord declaration");
        check(h, orphans.size() + 1 == 72, "71 orphan keys + rod_of_discord must account for the 72 audit ids");
        for (String locale : LOCALES) {
            Path fragment = ROOT.resolve("merge/breedrod1/lang_" + locale + ".json");
            check(h, Files.exists(fragment), "Missing lang fragment " + locale);
            JsonObject object = jsonFile(fragment);
            check(h, object.size() == 1 && object.has("item.hbm.rod_of_discord")
                    && object.get("item.hbm.rod_of_discord").getAsString().equals(ROD_OF_DISCORD_LANG.get(locale)),
                    "Bad lang fragment " + locale + ": " + object);
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "breedrod1")
    public static void rodCraftingRecipesMatchOriginalTable(GameTestHelper h) {
        List<RodRecipeSpec> specs = breedingRodRecipes();
        check(h, specs.size() == 105, "Expected 105 breeding-rod recipes, built " + specs.size());
        Set<String> ids = new HashSet<>();
        for (RodRecipeSpec spec : specs) {
            check(h, ids.add(spec.id()), "Duplicate recipe id " + spec.id());
            checkRodRecipe(h, spec);
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "breedrod1")
    public static void threeMissingWasteUnloadRecipesMatchOriginal(GameTestHelper h) throws Exception {
        String[][] expected = {
                {"billet_nuclear_waste_from_rod_single_waste", "rod_waste", "1"},
                {"billet_nuclear_waste_from_rod_dual_waste", "rod_dual_waste", "2"},
                {"billet_nuclear_waste_from_rod_quad_waste", "rod_quad_waste", "4"}
        };
        for (String[] row : expected) {
            JsonObject data = jsonFile(ROOT.resolve("src/main/resources/data/hbm/recipes/" + row[0] + ".json"));
            check(h, data.get("type").getAsString().equals("minecraft:crafting_shapeless"),
                    row[0] + " recipe type");
            check(h, data.getAsJsonArray("ingredients").size() == 1
                    && data.getAsJsonArray("ingredients").get(0).getAsJsonObject().get("item").getAsString()
                    .equals("hbm:" + row[1]), row[0] + " input");
            JsonObject result = data.getAsJsonObject("result");
            int resultCount = result.has("count") ? result.get("count").getAsInt() : 1;
            check(h, result.get("item").getAsString().equals("hbm:billet_nuclear_waste")
                    && resultCount == Integer.parseInt(row[2]), row[0] + " result");
            checkRodRecipe(h, shapeless(row[0], "billet_nuclear_waste", Integer.parseInt(row[2]), row[1]));
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "breedrod1")
    public static void breedingRodHazardsMatchOriginal(GameTestHelper h) {
        check(h, HazardRegistry.ROD == 0.5F && HazardRegistry.ROD_DUAL == 1.0F
                && HazardRegistry.ROD_QUAD == 2.0F && HazardRegistry.ROD_RBMK == 4.0F,
                "Original rod factor constants changed");
        int nonzero = 0;
        for (BreedingRodItem.Type type : BreedingRodItem.Type.values()) {
            float base = originalRodBase(type);
            for (BreedingRodItem.Size size : BreedingRodItem.Size.values()) {
                float factor = switch (size) {
                    case SINGLE -> 1.0F;
                    case DUAL -> HazardRegistry.ROD_DUAL;
                    case QUAD -> HazardRegistry.ROD_QUAD;
                };
                float expected = base * factor;
                float actual = HazardRegistry.getRadiation(new ItemStack(ReactorLegacyRegistration.rod(type, size)));
                check(h, Math.abs(actual - expected) < 1.0E-7F, type + " " + size + " radiation " + actual
                        + " expected " + expected);
                if (expected > 0F) nonzero++;
            }
        }
        check(h, nonzero == 42, "Expected 42 nonzero breeding rod hazards, got " + nonzero);
        for (String emptyId : List.of("rod_empty", "rod_dual_empty", "rod_quad_empty")) {
            check(h, HazardRegistry.getRadiation(new ItemStack(MissingItems2Registration.item(emptyId))) == 0F,
                    emptyId + " must not be radioactive");
        }
        check(h, HazardRegistry.getRadiation(new ItemStack(BreedRodRegistration.ROD_OF_DISCORD.get())) == 0F,
                "rod_of_discord has no original radiation entry");
        check(h, HazardRegistry.getRadiation(new ItemStack(ReactorLegacyRegistration.rod(
                BreedingRodItem.Type.LITHIUM, BreedingRodItem.Size.QUAD))) == 0F, "lithium rods have no hazard entry");
        check(h, HazardRegistry.getRadiation(new ItemStack(ReactorLegacyRegistration.rod(
                BreedingRodItem.Type.CO, BreedingRodItem.Size.QUAD))) == 0F, "cobalt rods have no hazard entry");
        check(h, HazardRegistry.getRadiation(new ItemStack(ReactorLegacyRegistration.rod(
                BreedingRodItem.Type.LEAD, BreedingRodItem.Size.QUAD))) == 0F, "lead rods have no hazard entry");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "breedrod1")
    public static void breederRecipeTableAndOmittedSwordRow(GameTestHelper h) throws Exception {
        Map<Item, BreederRecipes.Recipe> recipes = BreederRecipes.all();
        check(h, recipes.size() == 31, "Breeder recipe count " + recipes.size());
        Object[][] rows = {
                {BreedingRodItem.Type.LITHIUM, BreedingRodItem.Type.TRITIUM, 200},
                {BreedingRodItem.Type.CO, BreedingRodItem.Type.CO60, 100},
                {BreedingRodItem.Type.RA226, BreedingRodItem.Type.AC227, 300},
                {BreedingRodItem.Type.TH232, BreedingRodItem.Type.THF, 500},
                {BreedingRodItem.Type.U235, BreedingRodItem.Type.NP237, 300},
                {BreedingRodItem.Type.NP237, BreedingRodItem.Type.PU238, 200},
                {BreedingRodItem.Type.PU238, BreedingRodItem.Type.PU239, 1000},
                {BreedingRodItem.Type.U238, BreedingRodItem.Type.RGP, 300},
                {BreedingRodItem.Type.URANIUM, BreedingRodItem.Type.RGP, 200},
                {BreedingRodItem.Type.RGP, BreedingRodItem.Type.WASTE, 200}
        };
        for (Object[] row : rows) {
            BreedingRodItem.Type inputType = (BreedingRodItem.Type) row[0];
            BreedingRodItem.Type outputType = (BreedingRodItem.Type) row[1];
            int base = (Integer) row[2];
            for (BreedingRodItem.Size size : BreedingRodItem.Size.values()) {
                int multiplier = switch (size) {
                    case SINGLE -> 1;
                    case DUAL -> 2;
                    case QUAD -> 3;
                };
                Item input = ReactorLegacyRegistration.rod(inputType, size);
                Item output = ReactorLegacyRegistration.rod(outputType, size);
                BreederRecipes.Recipe recipe = recipes.get(input);
                check(h, input != null && output != null && recipe != null
                        && recipe.output() == output && recipe.flux() == base * multiplier,
                        size + " breeder recipe " + inputType + " -> " + outputType + " expected " + (base * multiplier));
                check(h, recipe.output() instanceof BreedingRodItem outputRod
                        && outputRod.type() == outputType && outputRod.size() == size,
                        size + " breeder output stats " + outputType);
                check(h, BreederRecipes.getOutput(new ItemStack(input)) == recipe,
                        size + " getOutput mismatch for " + inputType);
            }
        }
        check(h, BreederRecipes.getOutput(ItemStack.EMPTY) == null, "empty stack has a breeder recipe");
        check(h, BreederRecipes.getOutput(new ItemStack(Items.DIRT)) == null, "dirt has a breeder recipe");
        check(h, BreederRecipes.getOutput(new ItemStack(MissingItems2Registration.item("rod_empty"))) == null,
                "empty rod has a breeder recipe");
        check(h, BreederRecipes.getOutput(new ItemStack(ReactorLegacyRegistration.rod(
                BreedingRodItem.Type.LEAD, BreedingRodItem.Size.QUAD))) == null, "lead has no breeder row");
        check(h, BreederRecipes.getOutput(new ItemStack(ReactorLegacyRegistration.rod(
                BreedingRodItem.Type.TRITIUM, BreedingRodItem.Size.SINGLE))) == null, "tritium is output-only");
        check(h, BreederRecipes.getOutput(new ItemStack(BreedRodRegistration.ROD_OF_DISCORD.get())) == null,
                "rod_of_discord must not have a breeder recipe");
        Item etched = BuiltInRegistries.ITEM.get(id("meteorite_sword_etched"));
        Item bred = BuiltInRegistries.ITEM.get(id("meteorite_sword_bred"));
        check(h, etched != Items.AIR && bred != Items.AIR
                && BreederRecipes.getOutput(new ItemStack(etched)) != null
                && BreederRecipes.getOutput(new ItemStack(etched)).output() == bred
                && BreederRecipes.getOutput(new ItemStack(etched)).flux() == 1000,
                "The 11th breeder row items/recipe are missing");
        String original = Files.readString(
                ROOT.resolve("../src/main/java/com/hbm/inventory/recipes/BreederRecipes.java"), StandardCharsets.UTF_8);
        check(h, original.contains("meteorite_sword_etched") && original.contains("meteorite_sword_bred"),
                "Original BreederRecipes source does not carry the documented 11th row");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "breedrod1")
    public static void breedingReactorRunSpotCheck(GameTestHelper h) {
        BlockPos breederPos = new BlockPos(2, 1, 2);
        BlockPos researchPos = breederPos.east();
        BlockState breederState = build(h, breederPos, ReactorLegacyRegistration.MACHINE_REACTOR.get());
        check(h, breederState != null, "Could not place breeding reactor");
        BlockState researchState = build(h, researchPos, ReactorLegacyRegistration.MACHINE_REACTOR_SMALL.get());
        check(h, researchState != null, "Could not place research reactor");
        check(h, h.getBlockEntity(breederPos) instanceof BreedingReactorEntity
                && h.getBlockEntity(researchPos) instanceof ResearchReactorEntity,
                "Reactor block entities missing");
        BreedingReactorEntity breeder = (BreedingReactorEntity) h.getBlockEntity(breederPos);
        ResearchReactorEntity research = (ResearchReactorEntity) h.getBlockEntity(researchPos);
        Item quadPu238 = ReactorLegacyRegistration.rod(BreedingRodItem.Type.PU238, BreedingRodItem.Size.QUAD);
        Item quadPu239 = ReactorLegacyRegistration.rod(BreedingRodItem.Type.PU239, BreedingRodItem.Size.QUAD);

        research.totalFlux = 3000;
        breeder.setItem(BreedingReactorEntity.SLOT_INPUT, new ItemStack(quadPu238));
        breeder.tick();
        check(h, breeder.flux == 3000, "Breeder summed flux " + breeder.flux + " expected 3000");
        check(h, Math.abs(breeder.progress - 0.0025F) < 1.0E-7F, "First tick progress " + breeder.progress);
        for (int i = 0; i < 399; i++) breeder.tick();
        check(h, breeder.getItem(BreedingReactorEntity.SLOT_OUTPUT).isEmpty(),
                "Quad recipe produced before the original float-accumulation 401st tick");
        breeder.tick();
        ItemStack output = breeder.getItem(BreedingReactorEntity.SLOT_OUTPUT);
        check(h, output.is(quadPu239) && output.getCount() == 1 && output.getItem() instanceof BreedingRodItem,
                "Quad PU238 -> PU239 did not output one quad rod: " + output);
        check(h, breeder.getItem(BreedingReactorEntity.SLOT_INPUT).isEmpty() && breeder.progress == 0F,
                "Breeder did not consume the input / reset progress");

        // A second run stacks into the matching output item.
        breeder.setItem(BreedingReactorEntity.SLOT_INPUT, new ItemStack(quadPu238));
        for (int i = 0; i < 401; i++) breeder.tick();
        check(h, breeder.getItem(BreedingReactorEntity.SLOT_OUTPUT).getCount() == 2,
                "Breeder did not stack the second quad output");

        // Dual recipe threshold: flux 1999 is below 2000*1, flux 2000 starts progress.
        breeder.setItem(BreedingReactorEntity.SLOT_OUTPUT, ItemStack.EMPTY);
        Item dualPu238 = ReactorLegacyRegistration.rod(BreedingRodItem.Type.PU238, BreedingRodItem.Size.DUAL);
        Item dualPu239 = ReactorLegacyRegistration.rod(BreedingRodItem.Type.PU239, BreedingRodItem.Size.DUAL);
        breeder.setItem(BreedingReactorEntity.SLOT_INPUT, new ItemStack(dualPu238));
        research.totalFlux = 1999;
        breeder.tick();
        check(h, breeder.progress == 0F && breeder.getItem(BreedingReactorEntity.SLOT_OUTPUT).isEmpty()
                && breeder.flux == 1999, "Flux 1999 must not progress the 2000-flux dual recipe");
        research.totalFlux = 2000;
        breeder.tick();
        check(h, Math.abs(breeder.progress - 0.0025F) < 1.0E-7F,
                "Flux 2000 dual progress " + breeder.progress);
        breeder.tick();
        for (int i = 0; i < 399; i++) breeder.tick();
        ItemStack dualOutput = breeder.getItem(BreedingReactorEntity.SLOT_OUTPUT);
        check(h, dualOutput.is(dualPu239) && dualOutput.getCount() == 1,
                "Dual PU238 -> PU239 did not output one dual rod: " + dualOutput);

        // A mismatched output item blocks processing and resets progress.
        breeder.setItem(BreedingReactorEntity.SLOT_OUTPUT, new ItemStack(
                ReactorLegacyRegistration.rod(BreedingRodItem.Type.CO, BreedingRodItem.Size.DUAL)));
        breeder.setItem(BreedingReactorEntity.SLOT_INPUT, new ItemStack(dualPu238));
        research.totalFlux = 2000;
        breeder.tick();
        check(h, breeder.progress == 0F && breeder.getItem(BreedingReactorEntity.SLOT_INPUT).is(dualPu238)
                && breeder.getItem(BreedingReactorEntity.SLOT_OUTPUT).is(
                ReactorLegacyRegistration.rod(BreedingRodItem.Type.CO, BreedingRodItem.Size.DUAL)),
                "Mismatched output did not block the breeder recipe");
        h.succeed();
    }

    private static BlockState build(GameTestHelper h, BlockPos pos, Block block) {
        h.setBlock(pos, block);
        BlockState state = h.getBlockState(pos);
        block.setPlacedBy(h.getLevel(), h.absolutePos(pos), state, h.makeMockPlayer(), ItemStack.EMPTY);
        return state;
    }

    @GameTest(template = TEMPLATE, batch = "breedrod1")
    public static void rodOfDiscordRegistrationAssetsTooltipsAndUse(GameTestHelper h) throws Exception {
        Item item = BreedRodRegistration.ROD_OF_DISCORD.get();
        check(h, item instanceof DiscordRodItem, "rod_of_discord is not a DiscordRodItem");
        check(h, BuiltInRegistries.ITEM.getKey(item).equals(id("rod_of_discord")), "rod_of_discord registry id");
        check(h, BreedRodRegistration.item("rod_of_discord") == item && BreedRodRegistration.item("rod_single_lithium") == null,
                "BreedRodRegistration.item lookup");
        check(h, BreedRodRegistration.creativeItems().equals(List.of(item)), "creative list");
        ItemStack stack = new ItemStack(item);
        check(h, stack.getMaxStackSize() == 1, "rod_of_discord stack size " + stack.getMaxStackSize());
        check(h, item.getRarity(stack) == net.minecraft.world.item.Rarity.COMMON, "rod_of_discord rarity");
        check(h, stack.getDescriptionId().equals("item.hbm.rod_of_discord"),
                "rod_of_discord description id " + stack.getDescriptionId());
        check(h, !item.hasCraftingRemainingItem(stack) && stack.getCraftingRemainingItem().isEmpty(),
                "rod_of_discord must have no crafting remainder");
        check(h, !item.canBeDepleted() && stack.getMaxDamage() == 0, "rod_of_discord must not be damageable");

        byte[] texture = resource("/assets/hbm/textures/item/rod_of_discord.png");
        byte[] original = Files.readAllBytes(ROOT.resolve(
                "../src/main/resources/assets/hbm/textures/items/rod_of_discord.png"));
        check(h, texture.length == 384 && Arrays.equals(texture, original),
                "rod_of_discord texture is not the byte-identical original");
        check(h, sha256(texture).equals("f13ad89ac3765bf9ca31a5cf6fb1afa5e091b7918c6cfd37cd638074f1b99a6b"),
                "rod_of_discord texture SHA-256 changed");
        JsonObject model = jsonResource("/assets/hbm/models/item/rod_of_discord.json");
        check(h, model.get("parent").getAsString().equals("minecraft:item/handheld"),
                "rod_of_discord model must preserve setFull3D as handheld");
        check(h, model.getAsJsonObject("textures").get("layer0").getAsString().equals("hbm:item/rod_of_discord"),
                "rod_of_discord model texture");

        List<Component> lines = new ArrayList<>();
        item.appendHoverText(stack, h.getLevel(), lines, TooltipFlag.Default.NORMAL);
        check(h, lines.size() == 8, "rod_of_discord tooltip line count " + lines.size());
        String[] texts = {
                "I've seen the Rod of Discord and honestly", "it's not as amazing as people say.", "",
                "Rod of Discord is crucial in so many boss fights.", "Imagine getting coiled by worm bosses.", "",
                "Oh, you mean the Terraria item.", "Idk about that thing."
        };
        ChatFormatting[] colors = {ChatFormatting.YELLOW, ChatFormatting.YELLOW, null,
                ChatFormatting.RED, ChatFormatting.RED, null, ChatFormatting.YELLOW, ChatFormatting.YELLOW};
        for (int i = 0; i < texts.length; i++) {
            check(h, lines.get(i).getString().equals(texts[i]), "Tooltip line " + i + " text: " + lines.get(i).getString());
            if (colors[i] != null) {
                check(h, TextColor.fromLegacyFormat(colors[i]).equals(lines.get(i).getStyle().getColor())
                        && Boolean.TRUE.equals(lines.get(i).getStyle().isItalic()),
                        "Tooltip line " + i + " colour/italic mismatch");
            }
        }

        boolean anyRecipe = false;
        for (Recipe<?> recipe : h.getLevel().getRecipeManager().getRecipes()) {
            if (recipe instanceof CraftingRecipe crafting
                    && crafting.getResultItem(h.getLevel().registryAccess()).is(item)) anyRecipe = true;
        }
        check(h, !anyRecipe, "rod_of_discord must have no crafting-table recipe (original used MagicRecipes)");
        check(h, BuiltInRegistries.ITEM.getOptional(id("book_of_")).isPresent(),
                "book_of_ is ported by kits1; MagicRecipes are now reachable through BookMenu");
        check(h, MagicBookRecipes.all().stream().anyMatch(r -> r.output().equals("hbm:rod_of_discord")),
                "rod_of_discord MagicRecipe missing");
        check(h, h.getLevel().getRecipeManager().byKey(id("rod_of_discord")).isEmpty(),
                "rod_of_discord recipe JSON must not be invented");

        // Real right-click behaviour with a controlled block hit: the item must call
        // pick(100, 1, false) and teleport to hit + face.step with the original y - 1 offset.
        BlockPos hitBlock = new BlockPos(10, 20, 30);
        BlockHitResult blockHit = new BlockHitResult(new Vec3(10.0D, 20.5D, 30.5D), Direction.WEST, hitBlock, false);
        ArrayList<Object> pickCalls = new ArrayList<>();
        HitResult[] nextHit = {blockHit};
        Player player = new Player(h.getLevel(), BlockPos.ZERO, 0.0F,
                new GameProfile(UUID.randomUUID(), "test-rod-of-discord-player")) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return true; }
            @Override public HitResult pick(double distance, float partialTicks, boolean fluids) {
                pickCalls.add(distance);
                pickCalls.add(partialTicks);
                pickCalls.add(fluids);
                return nextHit[0];
            }
        };
        player.setPos(5.5D, 64.0D, 5.5D);
        player.fallDistance = 12.0F;
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        InteractionResultHolder<ItemStack> used = item.use(h.getLevel(), player, InteractionHand.MAIN_HAND);
        check(h, pickCalls.size() == 3 && pickCalls.get(0).equals(100.0D)
                        && pickCalls.get(1).equals(1.0F) && pickCalls.get(2).equals(false),
                "rod_of_discord pick call arguments changed: " + pickCalls);
        check(h, used.getResult().consumesAction(), "rod_of_discord use result " + used.getResult());
        check(h, Math.abs(player.getX() - 9.0D) < 1.0E-6D,
                "rod_of_discord target X " + player.getX() + " expected 9.0");
        check(h, Math.abs(player.getY() - 19.5D) < 1.0E-6D,
                "rod_of_discord target Y " + player.getY() + " expected 19.5");
        check(h, Math.abs(player.getZ() - 30.5D) < 1.0E-6D,
                "rod_of_discord target Z " + player.getZ() + " expected 30.5");
        check(h, player.fallDistance == 0.0F, "rod_of_discord did not reset fall distance");

        // A miss keeps the position unchanged and still returns the original stack result.
        nextHit[0] = BlockHitResult.miss(new Vec3(15.0D, 25.0D, 35.0D), Direction.UP, hitBlock);
        double beforeX = player.getX(), beforeY = player.getY(), beforeZ = player.getZ();
        InteractionResultHolder<ItemStack> missed = item.use(h.getLevel(), player, InteractionHand.MAIN_HAND);
        check(h, missed.getResult().consumesAction() && player.getX() == beforeX && player.getY() == beforeY
                && player.getZ() == beforeZ, "rod_of_discord miss moved the player");
        check(h, pickCalls.size() == 6, "rod_of_discord did not ray-trace on the miss");
        h.succeed();
    }

    @GameTest(template = TEMPLATE, batch = "breedrod1")
    public static void countsAndStillBlockedBoundaries(GameTestHelper h) throws Exception {
        int rodIds = 0;
        for (ResourceLocation key : BuiltInRegistries.ITEM.keySet()) {
            if (HbmPort.MOD_ID.equals(key.getNamespace()) && key.getPath().startsWith("rod_")) rodIds++;
        }
        check(h, rodIds == 77, "Expected 77 hbm rod_* item ids (51 rods + 3 empty + 22 ZIRNOX + rod_of_discord), got " + rodIds);
        check(h, breedingRodRecipes().size() == 105, "Breeding rod recipe count");
        for (RodRecipeSpec spec : breedingRodRecipes()) {
            check(h, Files.exists(ROOT.resolve("src/main/resources/data/hbm/recipes/" + spec.id() + ".json")),
                    "Recipe JSON missing " + spec.id());
        }
        check(h, !Files.exists(ROOT.resolve("src/main/resources/data/hbm/recipes/rod_of_discord.json")),
                "No crafting-table recipe JSON may exist for rod_of_discord");

        BobmazonOffers.Skipped nutBucket = null;
        for (BobmazonOffers.Skipped skipped : BobmazonOffers.SPECIAL_SKIPPED) {
            if (skipped.sourceIndex() == 53) nutBucket = skipped;
        }
        check(h, nutBucket == null, "Bobmazon special source index 53 is now restored by kits1");
        check(h, BobmazonOffers.SPECIAL_SKIPPED.isEmpty()
                        && BobmazonOffers.SPECIAL.stream().anyMatch(o -> o.sourceIndex() == 53
                        && o.itemId().equals("hbm:kit_custom") && o.variant().equals("nut_bucket")),
                "Bobmazon 53 Nut Bucket offer is not the restored kit_custom offer");
        check(h, BuiltInRegistries.ITEM.getOptional(id("canned_conserve")).isEmpty()
                        && BuiltInRegistries.ITEM.getOptional(id("pipe_lead")).isEmpty()
                        && BuiltInRegistries.ITEM.getOptional(id("canned_slime")).isPresent()
                        && BuiltInRegistries.ITEM.getOptional(id("weapon_pipe_lead")).isPresent(),
                "Bobmazon 53 flattened ingredients changed");

        String notes = Files.readString(ROOT.resolve("merge/breedrod1/NOTES.md"), StandardCharsets.UTF_8);
        for (String needle : List.of("71", "72", "105", "rod_of_discord", "billet_nuclear_waste_from_rod_single_waste",
                "billet_nuclear_waste_from_rod_dual_waste", "billet_nuclear_waste_from_rod_quad_waste",
                "ItemReactorRod", "legacy lang", "meteorite_sword_etched")) {
            check(h, notes.contains(needle), "NOTES.md missing " + needle);
        }
        h.succeed();
    }
}
