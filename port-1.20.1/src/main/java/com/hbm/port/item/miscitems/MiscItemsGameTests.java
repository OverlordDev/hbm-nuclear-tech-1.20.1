package com.hbm.port.item.miscitems;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.armor.ArmorModItem;
import com.hbm.port.block.bomb.BombBlock;
import com.hbm.port.block.rad2.Digamma;
import com.hbm.port.block.legacy2.LegacyBlastRecipes;
import com.hbm.port.energy.EnergyRegistration;
import com.hbm.port.item.loot2.HotItem;
import com.hbm.port.machine.anvil.AnvilRecipePortGameTests;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.machine.anvil.AnvilSmithingHotRecipe;
import com.hbm.port.machine.anvil.AnvilIngredient;
import com.hbm.port.machine.assembly.AssemblyRecipes;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.machine.bedrock.BedrockOreGeneration;
import com.hbm.port.machine.oreproc.CrystallizerRecipe;
import com.hbm.port.machine.oreproc.CrystallizerRecipes;
import com.hbm.port.machine.oreproc.OreProcRegistration;
import com.hbm.port.machine.press.PressRecipes;
import com.hbm.port.machine.shredder.ShredderRecipes;
import com.hbm.port.machine.shredder.ShredderRegistration;
import com.hbm.port.machine.slopperradiolysis.BedrockOreType;
import com.hbm.port.machine.turret.TurretMaxwellEntity;
import com.hbm.port.machine.turret.TurretRegistration;
import com.hbm.port.machine.utilmachines.CombinationRecipe;
import com.hbm.port.machine.utilmachines.CombinationRecipes;
import com.hbm.port.machine.zirnox.ZirnoxEntity;
import com.hbm.port.machine.zirnox.ZirnoxRegistration;
import com.hbm.port.material.armor.ArmorAbilities;
import com.hbm.port.material.armor.HbmArmorItem;
import com.hbm.port.material.hazmat.HazmatRegistration;
import com.hbm.port.radiation.EntityRadiation;
import com.hbm.port.radiation.source.HazardRegistry;
import com.hbm.port.recipe.BlastFurnaceRecipe;
import com.hbm.port.sound.HbmSounds;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Contract tests for the miscitems1 slice: registrations, assets, recipes and behaviours. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class MiscItemsGameTests {
    private static final String[] LOCALES = {"de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru",
            "uk_ua", "zh_cn"};

    private static Item item(String name) {
        Item item = MiscItemsRegistration.item(name);
        if (item == null) throw new IllegalStateException("Missing miscitems1 item " + name);
        return item;
    }

    private static ItemStack stack(String name) { return new ItemStack(item(name)); }

    private static List<Component> rawTooltip(ItemStack stack, Player player) {
        List<Component> lines = new java.util.ArrayList<>();
        stack.getItem().appendHoverText(stack, player.level(), lines, TooltipFlag.NORMAL);
        return lines;
    }

    private static Path root() {
        return Files.isDirectory(Path.of("merge")) ? Path.of("") : Path.of("..");
    }

    private static String readResource(String path) {
        try (InputStream in = MiscItemsGameTests.class.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return null;
        }
    }

    private static byte[] readResourceBytes(String path) {
        try (InputStream in = MiscItemsGameTests.class.getResourceAsStream(path)) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException e) {
            return null;
        }
    }

    private static String textureFor(String id) {
        if (id.startsWith("briquette_")) return "briquette." + id.substring("briquette_".length());
        if (id.startsWith("scrap_plastic_")) return "scrap_plastic";
        if (id.startsWith("circuit_star_piece_")) return "circuit_star_piece." + id.substring("circuit_star_piece_".length());
        if (id.startsWith("circuit_star_component_")) return "circuit_star_component." + id.substring("circuit_star_component_".length());
        if (id.startsWith("chemical_dye_")) return "chemical_dye";
        if (id.startsWith("meteorite_sword")) return "meteorite_sword";
        if (id.equals("toolbox")) return "kit_toolbox";
        return id;
    }

    @GameTest(template = "blast_layout", batch = "miscitems1")
    public static void itemsTexturesModelsAndLangFragments(GameTestHelper helper) throws IOException {
        Path root = root();
        int expectedCount = 4 + 24 + 24 + 4 + 16 + 3 + 9 + 6 + 11 + 7 + 1 + 1 + 6 + 1 + 1 + 1 + 12 + 1;
        if (MiscItemsRegistration.items().size() != expectedCount) {
            helper.fail("miscitems1 registered " + MiscItemsRegistration.items().size() + " items instead of "
                    + expectedCount); return;
        }
        String[] stack64 = {"ingot_meteorite", "ingot_meteorite_forged", "blade_meteorite", "rag",
                "demon_core_open", "particle_digamma", "crystal_horn", "crystal_charred",
                "syringe_mkunicorn", "scrap_plastic_board_blank", "circuit_star_piece_board_blank",
                "circuit_star_component_cpu", "chemical_dye_black",
                "briquette_coal"};
        for (Map.Entry<String, ?> entry : MiscItemsRegistration.items().entrySet()) {
            String id = entry.getKey();
            Item registered = BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, id));
            Item expected = MiscItemsRegistration.item(id);
            if (registered != expected || registered == Items.AIR) {
                helper.fail("Missing/mismatched item hbm:" + id); return;
            }
            if (!registered.getDescriptionId().equals("item.hbm." + id)) {
                helper.fail("Unexpected description id " + registered.getDescriptionId()); return;
            }
            String modelJson = readResource("/assets/hbm/models/item/" + id + ".json");
            if (modelJson == null) { helper.fail("Missing item model for " + id); return; }
            JsonObject model = JsonParser.parseString(modelJson).getAsJsonObject();
            boolean sword = id.startsWith("meteorite_sword");
            if (!model.get("parent").getAsString().equals(sword ? "minecraft:item/handheld" : "minecraft:item/generated")) {
                helper.fail("Wrong model parent for " + id); return;
            }
            JsonObject textures = model.getAsJsonObject("textures");
            String expectedLayer0 = "hbm:item/" + textureFor(id);
            if (!textures.get("layer0").getAsString().equals(expectedLayer0)) {
                helper.fail("Wrong layer0 for " + id + ": " + textures.get("layer0")); return;
            }
            if (id.startsWith("chemical_dye_") && (!textures.has("layer1")
                    || !textures.get("layer1").getAsString().equals("hbm:item/chemical_dye_overlay"))) {
                helper.fail("Chemical dye needs the overlay layer"); return;
            }
            String tex = textureFor(id);
            byte[] ported = readResourceBytes("/assets/hbm/textures/item/" + tex + ".png");
            Path original = root.resolve("../src/main/resources/assets/hbm/textures/items/" + tex + ".png");
            if (ported == null || !Files.isRegularFile(original)
                    || !Arrays.equals(ported, Files.readAllBytes(original))) {
                helper.fail("Texture not byte-identical for " + id + " (" + tex + ")"); return;
            }
            if (id.startsWith("meteorite_sword") || id.equals("goggles") || id.equals("ashglasses")
                    || id.equals("wings_limp") || id.equals("cladding_obsidian")
                    || id.equals("upgrade_screm") || id.equals("gas_tester")) {
                if (new ItemStack(registered).getMaxStackSize() != 1) {
                    helper.fail(id + " must stack to one"); return;
                }
            }
            for (String check64 : stack64) {
                if (id.equals(check64) && new ItemStack(registered).getMaxStackSize() != 64) {
                    helper.fail(id + " must stack to 64"); return;
                }
            }
        }
        if (new ItemStack(item("cigarette")).getMaxStackSize() != 16
                || new ItemStack(item("stick_dynamite_fishing")).getMaxStackSize() != 16) {
            helper.fail("Cigarettes and fishing dynamite must stack to 16"); return;
        }
        if (!(item("goggles") instanceof HbmArmorItem goggles) || goggles.getType() != ArmorItem.Type.HELMET
                || goggles.getMaterial() != ArmorMaterials.IRON
                || !goggles.getAbilities().hazardClasses().containsAll(java.util.Set.of(
                        ArmorAbilities.HazardClass.LIGHT, ArmorAbilities.HazardClass.SAND))
                || !goggles.getArmorTexture(new ItemStack(goggles), null, net.minecraft.world.entity.EquipmentSlot.HEAD, null)
                        .equals("hbm:textures/armor/goggles.png")) {
            helper.fail("Goggles armor values mismatch"); return;
        }
        if (!(item("ashglasses") instanceof HbmArmorItem ash)
                || !ash.getArmorTexture(new ItemStack(ash), null, net.minecraft.world.entity.EquipmentSlot.HEAD, null)
                        .equals("minecraft:textures/models/armor/iron_layer_1.png")) {
            helper.fail("Ash goggles armor values mismatch"); return;
        }
        for (String extra : new String[]{"textures/gui/gui_toolbox.png", "textures/armor/goggles.png"}) {
            if (readResourceBytes("/assets/hbm/" + extra) == null) {
                helper.fail("Missing copied texture " + extra); return;
            }
        }
        Path merge = root.resolve("merge/miscitems1");
        JsonObject en = null;
        for (String code : LOCALES) {
            Path file = merge.resolve("lang_" + code + ".json");
            if (!Files.isRegularFile(file)) { helper.fail("Missing lang fragment " + code); return; }
            JsonObject lang = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            if (lang.size() != 174) { helper.fail(code + " lang key count " + lang.size()); return; }
            for (String key : lang.keySet()) {
                if (lang.get(key).getAsString().isBlank()) {
                    helper.fail(code + " has blank lang key " + key); return;
                }
            }
            if (code.equals("en_us")) en = lang;
        }
        if (en == null || !en.get("item.hbm.cigarette").getAsString().equals("FFI-Brand Cigarette")
                || !en.get("item.hbm.briquette_coal").getAsString().equals("Coal Briquette")
                || !en.get("item.hbm.scrap_plastic_board_blank").getAsString().equals("Plastic Scraps")
                || !en.get("item.hbm.circuit_star_piece_cpu_cache").getAsString().equals("SC - CPU Cache")
                || !en.get("item.hbm.crystal_horn.desc").getAsString().equals("Not an actual horn.")
                || !en.get("item.rag.desc").getAsString().contains("$")
                || !en.get("item.hbm.meteorite_sword.desc").getAsString().contains("$")
                || !en.get("trait.hlParticle").getAsString().contains("%s")
                || !en.get("container.toolBox").getAsString().equals("Toolbox")) {
            helper.fail("English lang fragment content mismatch"); return;
        }
        JsonObject ja = JsonParser.parseString(Files.readString(merge.resolve("lang_ja_jp.json"))).getAsJsonObject();
        JsonObject fr = JsonParser.parseString(Files.readString(merge.resolve("lang_fr_fr.json"))).getAsJsonObject();
        if (ja.get("item.hbm.cigarette").getAsString().equals(en.get("item.hbm.cigarette").getAsString())
                || !fr.get("item.hbm.cigarette").getAsString().equals(en.get("item.hbm.cigarette").getAsString())) {
            helper.fail("Localized / fallback lang values mismatch"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout", batch = "miscitems1")
    public static void recipeCountsAndMappings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        if (CombinationRecipes.count() != 53 || PressRecipes.recipeCount() != 40
                || PressRecipes.recipeCount(com.hbm.port.item.ItemStamp.StampType.FLAT) != 11
                || level.getRecipeManager().getAllRecipesFor(OreProcRegistration.CRYSTALLIZER_TYPE.get()).size() != 329
                || level.getRecipeManager().getAllRecipesFor(ShredderRegistration.SHREDDER_TYPE.get()).size() != 165
                || LegacyBlastRecipes.recipeCount() != 13
                || AnvilRecipes.getConstruction().size() != 161 || AnvilRecipes.getSmithing().size() != 21
                || AssemblyRecipes.all(level).size() != 558
                || AssemblyRecipes.available(level, AssemblyRecipes.POOL_PLATES).size() != 555
                || com.hbm.port.machine.reactorlegacy.BreederRecipes.all().size() != 31) {
            helper.fail("Recipe totals mismatch: combination=" + CombinationRecipes.count()
                    + " press=" + PressRecipes.recipeCount() + " cryst=" + level.getRecipeManager()
                    .getAllRecipesFor(OreProcRegistration.CRYSTALLIZER_TYPE.get()).size() + " shred="
                    + level.getRecipeManager().getAllRecipesFor(ShredderRegistration.SHREDDER_TYPE.get()).size()
                    + " anvil=" + AnvilRecipes.getConstruction().size() + "/" + AnvilRecipes.getSmithing().size()
                    + " assembly=" + AssemblyRecipes.all(level).size() + "/"
                    + AssemblyRecipes.available(level, AssemblyRecipes.POOL_PLATES).size()); return;
        }
        // Combination briquette rows.
        Object[][] comb = {{"briquette_coal", "coke_coal", HbmFluids.COALCREOSOTE, 150},
                {"briquette_lignite", "coke_lignite", HbmFluids.COALCREOSOTE, 100},
                {"briquette_wood", "minecraft:charcoal", HbmFluids.WOODOIL, 500}};
        for (Object[] row : comb) {
            CombinationRecipe recipe = CombinationRecipes.find(stack((String) row[0]));
            if (recipe == null || !recipe.exact() || !recipe.hasOutput() || !recipe.output().is(itemById((String) row[1]))
                    || recipe.fluid() != row[2] || recipe.fluidAmount() != (int) row[3]) {
                helper.fail("Combination briquette row wrong for " + row[0]); return;
            }
        }
        // Press FLAT rows.
        if (!PressRecipes.getOutput(stack("meteorite_sword_reforged"), new ItemStack(
                com.hbm.port.item.HbmStamps.STAMP_IRON_FLAT.get())).is(item("meteorite_sword_hardened"))
                || !PressRecipes.getOutput(new ItemStack(item("powder_sawdust")), new ItemStack(
                        com.hbm.port.item.HbmStamps.STAMP_IRON_FLAT.get())).is(item("briquette_wood"))
                || !PressRecipes.getOutput(new ItemStack(item("powder_coal")), new ItemStack(
                        com.hbm.port.item.HbmStamps.STAMP_IRON_FLAT.get())).is(item("briquette_coal"))) {
            helper.fail("New press FLAT rows mismatch"); return;
        }
        // Crystallizer rows.
        CrystallizerRecipe scrap = CrystallizerRecipes.getOutput(level, stack("scrap_plastic_cpu_cache"),
                HbmFluids.PEROXIDE);
        if (scrap == null || !scrap.output().is(item("circuit_star_piece_cpu_cache")) || scrap.acidAmount() != 500
                || scrap.duration() != 600 || scrap.output().getCount() != 1) {
            helper.fail("Scrap plastic crystallizer row mismatch"); return;
        }
        CrystallizerRecipe sword = CrystallizerRecipes.getOutput(level, stack("meteorite_sword_treated"),
                HbmFluids.PEROXIDE);
        if (sword == null || !sword.output().is(item("meteorite_sword_etched")) || sword.duration() != 600
                || sword.acidAmount() != 500) { helper.fail("Meteorite sword crystallizer row mismatch"); return; }
        CrystallizerRecipe blue = CrystallizerRecipes.getOutput(level, stack("powder_cobalt"), HbmFluids.FISHOIL);
        if (blue == null || !blue.output().is(item("chemical_dye_blue")) || blue.output().getCount() != 4
                || blue.duration() != 20 || blue.acidAmount() != 100 || blue.productivity() != 0.15F) {
            helper.fail("Chemical dye crystallizer row mismatch"); return;
        }
        // Shredder sample rows.
        Object[][] bobbles = {{"bobblehead", "scrap_plastic_board_blank"},
                {"bobblehead_strength", "scrap_plastic_bridge_bios"},
                {"bobblehead_wolf", "scrap_plastic_graphical_card"},
                {"bobblehead_bluehat", "scrap_plastic_mem_16k_a"},
                {"bobblehead_abel", "scrap_plastic_cpu_register"}};
        for (Object[] row : bobbles) {
            ItemStack out = ShredderRecipes.getShredderResult(level, stack((String) row[0]));
            if (out == null || !out.is(item((String) row[1])) || out.getCount() != 1) {
                helper.fail("Bobblehead shredder row wrong: " + row[0]); return;
            }
        }
        // Legacy blast table rows (three newly active/added).
        if (!LegacyBlastRecipes.getOutput(stack("powder_meteorite"), stack("ingot_cobalt"))
                .is(item("ingot_meteorite"))
                || !LegacyBlastRecipes.getOutput(stack("ingot_meteorite"), stack("ingot_saturnite"))
                        .is(item("ingot_starmetal"))
                || !LegacyBlastRecipes.getOutput(stack("meteorite_sword_hardened"), stack("ingot_cobalt"))
                        .is(item("meteorite_sword_alloyed"))) {
            helper.fail("Legacy blast meteorite rows mismatch"); return;
        }
        BlastFurnaceRecipe blast = (BlastFurnaceRecipe) level.getRecipeManager()
                .byKey(new ResourceLocation("hbm", "blast_meteor_sword")).orElse(null);
        if (blast == null || blast.duration() != 1200 || !blast.getResultItem(level.registryAccess())
                .is(item("meteorite_sword_alloyed"))) {
            helper.fail("New blast_meteor_sword JSON row mismatch"); return;
        }
        if (((BlastFurnaceRecipe) level.getRecipeManager().byKey(new ResourceLocation("hbm", "blast_meteor"))
                .orElseThrow()).duration() != 600
                || ((BlastFurnaceRecipe) level.getRecipeManager().byKey(new ResourceLocation("hbm", "blast_starmetal"))
                        .orElseThrow()).duration() != 600) {
            helper.fail("New blast_meteor/blast_starmetal rows mismatch"); return;
        }
        // Assembly recipe and ingredient counts.
        com.hbm.port.machine.assembly.AssemblyRecipe xen = null;
        for (var candidate : AssemblyRecipes.all(level)) {
            if (candidate.getId().equals(new ResourceLocation("hbm", "assembly/satellite_xenium_resonator"))) xen = candidate;
        }
        if (xen == null || !xen.output().is(item("satellite_xenium_resonator")) || xen.duration() != 1200
                || xen.power() != 25_000L || xen.inputCount() != 6 || xen.count(0) != 16 || xen.count(2) != 1
                || xen.count(3) != 24 || xen.count(4) != 4 || xen.count(5) != 1) {
            helper.fail("satellite_xenium_resonator assembly recipe mismatch"); return;
        }
        // Breeder sword row.
        var breed = com.hbm.port.machine.reactorlegacy.BreederRecipes.getOutput(stack("meteorite_sword_etched"));
        if (breed == null || breed.output() != item("meteorite_sword_bred") || breed.flux() != 1000) {
            helper.fail("Breeder sword row mismatch"); return;
        }
        helper.succeed();
    }

    private static Item itemById(String id) {
        ResourceLocation key = id.contains(":") ? new ResourceLocation(id) : new ResourceLocation(HbmPort.MOD_ID, id);
        Item item = BuiltInRegistries.ITEM.get(key);
        return item == null ? Items.AIR : item;
    }

    @SuppressWarnings("unchecked")
    private static CraftingRecipe crafting(GameTestHelper helper, String id, Item result, int count) {
        var recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, id)).orElse(null);
        if (!(recipe instanceof CraftingRecipe crafting)) {
            helper.fail("Missing crafting recipe " + id); return null;
        }
        ItemStack out = crafting.getResultItem(helper.getLevel().registryAccess());
        if (!out.is(result) || out.getCount() != count) {
            helper.fail("Crafting recipe " + id + " gave " + out + " instead of " + count + "x " + result); return null;
        }
        return crafting;
    }

    private static void smeltCheck(GameTestHelper helper, ItemStack input, Item result, int count, float exp) {
        SmeltingRecipe recipe = helper.getLevel().getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new net.minecraft.world.SimpleContainer(input), helper.getLevel()).orElse(null);
        if (recipe == null) { helper.fail("Missing smelting recipe for " + input); return; }
        ItemStack out = recipe.getResultItem(helper.getLevel().registryAccess());
        if (!out.is(result) || out.getCount() != count || Math.abs(recipe.getExperience() - exp) > 1.0E-4F) {
            helper.fail("Smelting mismatch for " + input + ": " + out + " xp=" + recipe.getExperience());
        }
    }

    @GameTest(template = "blast_layout", batch = "miscitems1")
    public static void craftingSmeltingAndCrystallizerRows(GameTestHelper helper) {
        Object[][] shaped = {
                {"upgrade_nullifier", "upgrade_nullifier", 1}, {"upgrade_smelter", "upgrade_smelter", 1},
                {"upgrade_shredder", "upgrade_shredder", 1}, {"upgrade_centrifuge", "upgrade_centrifuge", 1},
                {"upgrade_crystallizer", "upgrade_crystallizer", 1}, {"upgrade_screm", "upgrade_screm", 1},
                {"crystal_xen", "crystal_xen", 1}, {"crystal_virus", "crystal_virus", 1},
                {"crystal_pulsar", "crystal_pulsar", 32}, {"plushie_yomi", "plushie_yomi", 1},
                {"plushie_numbernine", "plushie_numbernine", 1}, {"rag", "rag", 4},
                {"robes_helmet", "robes_helmet", 1}, {"robes_plate", "robes_plate", 1},
                {"robes_legs", "robes_legs", 1}, {"robes_boots", "robes_boots", 1},
                {"bismuth_helmet", "bismuth_helmet", 1}, {"bismuth_plate", "bismuth_plate", 1},
                {"bismuth_legs", "bismuth_legs", 1}, {"liquidator_helmet", "liquidator_helmet", 1},
                {"liquidator_plate", "liquidator_plate", 1}, {"liquidator_legs", "liquidator_legs", 1},
                {"liquidator_boots", "liquidator_boots", 1}, {"cladding_paint", "cladding_paint", 1},
                {"cladding_rubber", "cladding_rubber", 1}, {"cladding_lead", "cladding_lead", 1},
                {"cladding_desh", "cladding_desh", 1}, {"cladding_ghiorsium", "cladding_ghiorsium", 1},
                {"cladding_obsidian", "cladding_obsidian", 1}, {"cladding_iron", "cladding_iron", 1},
                {"insert_steel", "insert_steel", 1}, {"insert_du", "insert_du", 1},
                {"insert_ghiorsium", "insert_ghiorsium", 1}, {"insert_polonium", "insert_polonium", 1},
                {"insert_era", "insert_era", 1}, {"insert_kevlar", "insert_kevlar", 1},
                {"insert_sapi", "insert_sapi", 1}, {"insert_esapi", "insert_esapi", 1},
                {"insert_xsapi", "insert_xsapi", 1}, {"insert_yharonite", "insert_yharonite", 1},
                {"gas_tester", "gas_tester", 1}, {"goggles", "goggles", 1}, {"ashglasses", "ashglasses", 1},
                {"cigarette", "cigarette", 16}, {"meteorite_sword", "meteorite_sword", 1},
                {"oil_detector", "oil_detector", 1}, {"survey_scanner", "survey_scanner", 1},
                {"ore_density_scanner", "ore_density_scanner", 1}, {"power_net_tool", "power_net_tool", 1},
                {"analysis_tool", "analysis_tool", 1}, {"toolbox", "toolbox", 1},
                {"detonator_deadman", "detonator_deadman", 1}, {"stick_dynamite_fishing", "stick_dynamite_fishing", 1}};
        for (Object[] row : shaped) {
            if (crafting(helper, (String) row[0], item((String) row[1]), (int) row[2]) == null) return;
        }
        for (String shapeless : new String[]{"upgrade_5g", "crystal_horn", "crystal_charred", "rune_isa",
                "digamma_diagnostic", "detonator_deadman", "stick_dynamite_fishing"}) {
            var recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, shapeless))
                    .orElse(null);
            if (!(recipe instanceof net.minecraft.world.item.crafting.ShapelessRecipe)) {
                helper.fail(shapeless + " is not a shapeless recipe"); return;
            }
        }
        smeltCheck(helper, stack("briquette_coal"), item("coke_coal"), 1, 1.0F);
        smeltCheck(helper, stack("briquette_lignite"), item("coke_lignite"), 1, 1.0F);
        smeltCheck(helper, stack("briquette_wood"), Items.CHARCOAL, 1, 1.0F);
        smeltCheck(helper, stack("rag_damp"), item("rag"), 1, 0.1F);
        smeltCheck(helper, stack("rag_piss"), item("rag"), 1, 0.1F);
        smeltCheck(helper, stack("scrap_plastic_graphical_card"), item("ingot_polymer"), 1, 0.1F);
        for (String[] pair : new String[][]{{"meteorite_sword", "meteorite_sword_seared"},
                {"ingot_meteorite", "ingot_meteorite"}, {"ingot_meteorite_forged", "ingot_meteorite_forged"},
                {"blade_meteorite", "blade_meteorite"}}) {
            SmeltingRecipe recipe = helper.getLevel().getRecipeManager()
                    .getRecipeFor(RecipeType.SMELTING, new net.minecraft.world.SimpleContainer(stack(pair[0])), helper.getLevel())
                    .orElse(null);
            if (recipe == null) { helper.fail("Missing heated smelting recipe for " + pair[0]); return; }
            ItemStack out = recipe.getResultItem(helper.getLevel().registryAccess());
            if (!out.is(item(pair[1])) || out.getTag() == null || out.getTag().getInt("heat") != 200) {
                helper.fail("Heated smelting result wrong for " + pair[0] + ": " + out);
                return;
            }
        }
        // Count all 24 scrap plastic crystallizer entries and 18 dye entries.
        int scrapRows = 0, dyeRows = 0;
        for (CrystallizerRecipe recipe : helper.getLevel().getRecipeManager()
                .getAllRecipesFor(OreProcRegistration.CRYSTALLIZER_TYPE.get())) {
            String id = recipe.getId().getPath();
            if (id.contains("scrap_plastic_") && id.contains("_to_circuit_star_piece_")) scrapRows++;
            if (id.contains("chemical_dye_")) dyeRows++;
        }
        if (scrapRows != 24 || dyeRows != 18) {
            helper.fail("Crystallizer new family counts are " + scrapRows + "/" + dyeRows + " instead of 24/18");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout", batch = "miscitems1")
    public static void hotSmithingBreederAndMachineHooks(GameTestHelper helper) {
        HotItem meteor = (HotItem) item("ingot_meteorite");
        if (meteor.maxHeat() != 200 || HotItem.getMaxHeat(stack("ingot_meteorite_forged")) != 200
                || HotItem.getMaxHeat(stack("blade_meteorite")) != 200) {
            helper.fail("Meteorite hot items must have max heat 200"); return;
        }
        ItemStack hot = HotItem.heatUp(stack("ingot_meteorite"));
        if (HotItem.getHeat(hot) != 1D || hot.getTag().getInt(HotItem.TAG_HEAT) != 200) {
            helper.fail("HotItem.heatUp(200) mismatch"); return;
        }
        hot.setCount(1);
        hot.inventoryTick(helper.getLevel(), null, 0, false);
        if (hot.getTag().getInt(HotItem.TAG_HEAT) != 199) { helper.fail("HotItem decay mismatch"); return; }
        AnvilSmithingHotRecipe hotRecipe = null;
        for (var recipe : AnvilRecipes.getSmithing()) {
            if (recipe instanceof AnvilSmithingHotRecipe hr && recipe.getSimpleOutput().is(item("ingot_meteorite_forged"))) {
                hotRecipe = hr;
            }
        }
        if (hotRecipe == null) { helper.fail("Missing hot smithing recipe for forged meteorite"); return; }
        ItemStack cold = stack("ingot_meteorite");
        ItemStack warm = HotItem.heatUp(stack("ingot_meteorite"), 0.5D);
        ItemStack warmer = HotItem.heatUp(stack("ingot_meteorite"), 1D);
        if (hotRecipe.matches(cold, warm) || !hotRecipe.matches(warm, warm)) {
            helper.fail("Hot smithing must require >= 0.5 heat"); return;
        }
        ItemStack out = hotRecipe.getOutput(warm, warmer);
        if (!out.is(item("ingot_meteorite_forged")) || Math.abs(HotItem.getHeat(out) - 0.75D) > 1.0E-6D) {
            helper.fail("Hot smithing must average both input heats: " + HotItem.getHeat(out)); return;
        }
        boolean wings = false, core = false, fau = false;
        for (var recipe : AnvilRecipes.getConstruction()) {
            if (recipe.output.size() != 1) continue;
            ItemStack o = recipe.output.get(0).stack;
            if (o.is(item("wings_limp"))) { wings = recipe.tierLower == 2 && recipe.input.size() == 3; }
            if (o.is(item("demon_core_open"))) { core = recipe.tierLower == 3 && recipe.input.size() == 3; }
            if (o.is(item("plate_armor_fau"))) { fau = recipe.tierLower == 6 && recipe.input.size() == 3; }
        }
        if (!wings || !core || !fau) { helper.fail("Anvil construction rows for wings/core/fau mismatch"); return; }

        // Zirnox: sword bred -> irradiated in any rod slot while on.
        BlockPos pos = new BlockPos(3, 2, 3);
        helper.setBlock(pos, ZirnoxRegistration.MACHINE_ZIRNOX.get());
        if (!(helper.getBlockEntity(pos) instanceof ZirnoxEntity zirnox)) {
            helper.fail("Zirnox block entity missing"); return;
        }
        zirnox.isOn = true;
        zirnox.setItem(0, stack("meteorite_sword_bred"));
        zirnox.tick();
        if (!zirnox.getItem(0).is(item("meteorite_sword_irradiated"))) {
            helper.fail("Zirnox did not irradiate the bred sword: " + zirnox.getItem(0)); return;
        }

        // Fusion breeder: irradiated -> fused when output empty.
        BlockPos fpos = new BlockPos(2, 2, 3);
        helper.setBlock(fpos, com.hbm.port.machine.fusion.FusionStage2Registration.FUSION_BREEDER.get());
        if (!(helper.getBlockEntity(fpos) instanceof com.hbm.port.machine.fusion.FusionBreederEntity breeder)) {
            helper.fail("Fusion breeder block entity missing"); return;
        }
        breeder.setItem(com.hbm.port.machine.fusion.FusionBreederEntity.SLOT_INPUT, stack("meteorite_sword_irradiated"));
        if (!breeder.canProcessSolid()) { helper.fail("Fusion breeder rejects irradiated sword"); return; }
        breeder.neutronEnergy = com.hbm.port.machine.fusion.FusionBreederEntity.CAPACITY + 1D;
        breeder.doProgress();
        if (!breeder.getItem(com.hbm.port.machine.fusion.FusionBreederEntity.SLOT_OUTPUT)
                .is(item("meteorite_sword_fused"))) {
            helper.fail("Fusion breeder did not fuse the irradiated sword"); return;
        }

        // Maxwell turret upgrade scan.
        BlockPos tpos = new BlockPos(4, 2, 3);
        helper.setBlock(tpos, TurretRegistration.TURRET_MAXWELL.get());
        if (!(helper.getBlockEntity(tpos) instanceof TurretMaxwellEntity turret)) {
            helper.fail("Maxwell turret block entity missing"); return;
        }
        Player player = helper.makeMockPlayer();
        // Turret uses its own slots; set them through the container interface.
        turret.setItem(1, stack("upgrade_5g"));
        turret.setItem(2, stack("upgrade_screm"));
        turret.scanUpgrades();
        if (!turret.fiveG || !turret.screm) { helper.fail("Maxwell turret did not scan 5G/screm upgrades"); return; }

        // Assembly battery-slot alloyed -> machined conversion.
        BlockPos apos = new BlockPos(4, 2, 4);
        helper.setBlock(apos, AssemblyRegistration.ASSEMBLY_MACHINE.get());
        if (helper.getBlockEntity(apos) instanceof com.hbm.port.machine.assembly.AssemblyEntity assembly) {
            assembly.setItem(com.hbm.port.machine.assembly.AssemblyEntity.SLOT_BATTERY,
                    stack("meteorite_sword_alloyed"));
            assembly.tick();
            if (!assembly.getItem(com.hbm.port.machine.assembly.AssemblyEntity.SLOT_BATTERY)
                    .is(item("meteorite_sword_machined"))) {
                helper.fail("Assembly battery slot did not machine the alloyed sword"); return;
            }
        } else {
            helper.fail("Assembly block entity missing"); return;
        }
        ServerLevel server = helper.getLevel();
        server.removeBlock(helper.absolutePos(pos), false);
        server.removeBlock(helper.absolutePos(fpos), false);
        server.removeBlock(helper.absolutePos(tpos), false);
        server.removeBlock(helper.absolutePos(apos), false);
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "blast_layout", batch = "miscitems1")
    public static void claddingInsertsHazardsAndSensors(GameTestHelper helper) {
        ItemStack chest = new ItemStack(Items.IRON_CHESTPLATE);
        ItemStack cladding = stack("cladding_lead");
        if (!(cladding.getItem() instanceof ArmorModItem mod) || mod.type != ArmorModHandler.cladding
                || !ArmorModHandler.isApplicable(chest, cladding)) {
            helper.fail("Lead cladding applicability mismatch"); return;
        }
        ArmorModHandler.applyMod(chest, cladding);
        if (Math.abs(HazmatRegistration.getRadiationResistance(chest) - 0.1D) > 1.0E-9D) {
            helper.fail("Lead cladding hazmat bonus is " + HazmatRegistration.getRadiationResistance(chest)); return;
        }
        List<Component> tooltip = rawTooltip(cladding, helper.makeMockPlayer());
        if (tooltip.stream().noneMatch(c -> c.getString().equals("+0.1 rad-resistance"))
                || tooltip.stream().noneMatch(c -> c.getString().contains("Slot:"))) {
            helper.fail("Cladding tooltip mismatch: " + tooltip); return;
        }
        ItemStack obsidian = stack("cladding_obsidian");
        if (rawTooltip(obsidian, helper.makeMockPlayer()).stream().noneMatch(
                c -> c.getString().equals("Makes dropped armor indestructible"))) {
            helper.fail("Obsidian cladding tooltip mismatch"); return;
        }
        if (HazardRegistry.getRadiation(stack("insert_polonium")) != 100F
                || HazardRegistry.getRadiation(stack("demon_core_open")) != 5F
                || HazardRegistry.getRadiation(stack("demon_core_closed")) != 100_000F) {
            helper.fail("Item radiation constants mismatch"); return;
        }
        if (!(stack("insert_kevlar").getItem() instanceof InsertItem kevlar)
                || kevlar.getMaxDamage(stack("insert_kevlar")) != 1500
                || kevlar.projectileMod != 0.9F || kevlar.explosionMod != 1F || kevlar.speed != 1F
                || !(stack("insert_doxium").getItem() instanceof InsertItem dox)
                || dox.damageMod != 5F || dox.getMaxDamage(stack("insert_doxium")) != 9999) {
            helper.fail("Insert values mismatch"); return;
        }
        List<Component> insertTooltip = rawTooltip(stack("insert_steel"), helper.makeMockPlayer());
        if (insertTooltip.stream().noneMatch(c -> c.getString().equals("-5% projectile damage"))
                || insertTooltip.stream().noneMatch(c -> c.getString().equals("-25% explosion damage"))
                || insertTooltip.stream().noneMatch(c -> c.getString().equals("-5% speed"))
                || insertTooltip.stream().noneMatch(c -> c.getString().equals("1000/1000HP"))) {
            helper.fail("Insert tooltip mismatch: " + insertTooltip); return;
        }
        ItemStack armor = new ItemStack(Items.IRON_CHESTPLATE);
        ItemStack insert = stack("insert_du");
        ArmorModHandler.applyMod(armor, insert);
        LivingHurtEvent hurt = new LivingHurtEvent(helper.makeMockPlayer(), helper.getLevel().damageSources().magic(), 10F);
        ((InsertItem) insert.getItem()).modDamage(hurt, armor);
        if (Math.abs(hurt.getAmount() - 9F) > 1.0E-4F) { helper.fail("Insert damage modifier mismatch: " + hurt.getAmount()); return; }
        ItemStack after = ArmorModHandler.pryMod(armor, ArmorModHandler.kevlar);
        if (after == null || after.getDamageValue() != 1) { helper.fail("Insert did not take one damage"); return; }
        var speedMods = ((InsertItem) stack("insert_steel").getItem()).getModifiers(armor);
        if (((InsertItem) stack("insert_kevlar").getItem()).getModifiers(armor) != null) {
            helper.fail("No-speed inserts must return null modifiers"); return;
        }
        var steelMods = ((InsertItem) stack("insert_steel").getItem()).getModifiers(new ItemStack(Items.IRON_CHESTPLATE));
        var entry = steelMods.entries().iterator().next();
        if (!entry.getKey().equals(Attributes.MOVEMENT_SPEED.getDescriptionId())
                || Math.abs(entry.getValue().getAmount() - -0.05F) > 1.0E-5F
                || entry.getValue().getOperation() != net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_TOTAL
                || !entry.getValue().getId().equals(ArmorModHandler.UUIDs[1])) {
            helper.fail("Insert movement speed modifier mismatch: " + entry); return;
        }
        // Obsidian cladding drop event.
        Player player = helper.makeMockPlayer();
        ItemStack droppedArmor = new ItemStack(Items.IRON_CHESTPLATE);
        ArmorModHandler.applyMod(droppedArmor, stack("cladding_obsidian"));
        ItemEntity drop = new ItemEntity(helper.getLevel(), helper.absolutePos(BlockPos.ZERO).getX() + 0.5D,
                helper.absolutePos(BlockPos.ZERO).getY() + 1D, helper.absolutePos(BlockPos.ZERO).getZ() + 0.5D,
                droppedArmor);
        MinecraftForge.EVENT_BUS.post(new ItemTossEvent(drop, player));
        if (!drop.isInvulnerable()) { helper.fail("Obsidian cladding did not make dropped armor invulnerable"); return; }

        // Gas sensor detection + sound.
        ItemStack sensorStack = stack("gas_tester");
        if (!(sensorStack.getItem() instanceof SensorItem sensor)) { helper.fail("gas_tester class mismatch"); return; }
        if (rawTooltip(sensorStack, player).stream().noneMatch(
                c -> c.getString().equals("Beeps near hazardous gasses"))) {
            helper.fail("Gas sensor tooltip mismatch"); return;
        }
        if (!ArmorModHandler.isApplicable(chest, sensorStack)
                || sensorStack.getItem() instanceof ArmorModItem am && am.type != ArmorModHandler.extra) {
            helper.fail("Gas sensor slot mismatch"); return;
        }
        BlockPos gasAbs = helper.absolutePos(new BlockPos(2, 2, 2));
        player.setPos(gasAbs.getX() + 0.5D, gasAbs.getY(), gasAbs.getZ() + 0.5D);
        long delay = (20L - (helper.getLevel().getGameTime() % 20L)) % 20L;
        if (delay == 0L) checkSensorBeep(helper, sensor, player, gasAbs);
        else helper.runAfterDelay(delay, () -> checkSensorBeep(helper, sensor, player, gasAbs));
    }

    private static void checkSensorBeep(GameTestHelper helper, SensorItem sensor, Player player, BlockPos gasAbs) {
        Block gas = BuiltInRegistries.BLOCK.get(new ResourceLocation("hbm", "gas_asbestos"));
        helper.getLevel().setBlockAndUpdate(gasAbs.offset(2, 1, 0), gas.defaultBlockState());
        HbmSounds.startRecording();
        try {
            sensor.modUpdate(player, null);
            if (helper.getLevel().getGameTime() % 20L != 0L
                    || HbmSounds.recorded().stream().noneMatch(p -> p.key().equals("item.techBoop")
                            && p.volume() == 2F && p.pitch() == 1.5F)) {
                helper.fail("Gas sensor did not beep for asbestos gas: gameTime="
                        + helper.getLevel().getGameTime() + " sounds=" + HbmSounds.recorded());
                return;
            }
        } finally {
            HbmSounds.stopRecording();
        }
        helper.getLevel().setBlockAndUpdate(gasAbs.offset(2, 1, 0), Blocks.AIR.defaultBlockState());
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "blast_layout", batch = "miscitems1")
    public static void consumablesDigammaAndMkunicorn(GameTestHelper helper) throws IOException {
        Player player = helper.makeMockPlayer();
        // Rag transforms in water and urinates on right click.
        BlockPos waterPos = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.getLevel().setBlockAndUpdate(waterPos, Blocks.WATER.defaultBlockState());
        ItemEntity ragEntity = new ItemEntity(helper.getLevel(), waterPos.getX() + 0.5D, waterPos.getY() + 0.2D,
                waterPos.getZ() + 0.5D, new ItemStack(item("rag"), 3));
        ItemStack ragStack = ragEntity.getItem();
        ((RagItem) ragStack.getItem()).onEntityItemUpdate(ragStack, ragEntity);
        if (!ragEntity.getItem().is(item("rag_damp")) || ragEntity.getItem().getCount() != 3) {
            helper.fail("Rag in water did not become 3 damp rags: " + ragEntity.getItem()); return;
        }
        ItemStack ragUse = new ItemStack(item("rag"), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, ragUse);
        ((RagItem) ragUse.getItem()).use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        if (ragUse.getCount() != 1 || countItem(player, "rag_piss") != 1) {
            helper.fail("Rag use did not spend one and add rag_piss"); return;
        }
        if (com.google.gson.JsonParser.parseString(Files.readString(root().resolve(
                "merge/miscitems1/lang_en_us.json"))).getAsJsonObject().get("item.rag.desc").getAsString()
                .split("\\$").length != 2) {
            helper.fail("Rag lang description must contain two $-separated lines"); return;
        }
        // Cigarette finish: shrink, +100 RAD, cough sound, four tooltips.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.AIR));
        EntityRadiation.setRadiation(player, 0F);
        ItemStack cig = new ItemStack(item("cigarette"), 2);
        HbmSounds.startRecording();
        try {
            ((CigaretteItem) cig.getItem()).finishUsingItem(cig, helper.getLevel(), player);
            if (cig.getCount() != 1 || EntityRadiation.getRadiation(player) != 100F
                    || HbmSounds.recorded().stream().noneMatch(p -> p.key().equals("player.cough")
                            && p.volume() == 1F && p.pitch() == 1F)) {
                helper.fail("Cigarette finish mismatch: count=" + cig.getCount() + " rad="
                        + EntityRadiation.getRadiation(player) + " sounds=" + HbmSounds.recorded()); return;
            }
        } finally {
            HbmSounds.stopRecording();
        }
        if (cig.getUseDuration() != 30 || cig.getUseAnimation() != net.minecraft.world.item.UseAnim.BOW
                || rawTooltip(cig, player).stream().filter(c -> c.getString().startsWith("✓")).count() != 4) {
            helper.fail("Cigarette use/tooltip values mismatch"); return;
        }
        // Digamma particle.
        ItemStack digamma = stack("particle_digamma");
        if (!(digamma.getItem() instanceof DigammaParticleItem particle)
                || !particle.hasCraftingRemainingItem(digamma)
                || !particle.getCraftingRemainingItem(digamma).is(MiscItemsRegistration.existing("particle_empty"))) {
            helper.fail("Digamma particle container item mismatch"); return;
        }
        List<Component> digammaLines = rawTooltip(digamma, player);
        if (digammaLines.size() != 6
                || digammaLines.get(0).getString().isBlank() || digammaLines.get(1).getString().isBlank()
                || !digammaLines.get(4).getString().equals("333.3mDRX/s")
                || digammaLines.get(5).getString().isBlank()) {
            helper.fail("Digamma particle tooltip mismatch: " + digammaLines); return;
        }
        LivingEntity cow = helper.spawnWithNoFreeWill(EntityType.COW, new BlockPos(2, 1, 2));
        Digamma.applyData(cow, 0.5F);
        if (Digamma.get(cow) != 0.5F) { helper.fail("Digamma.applyData did not increment 0.5"); return; }
        if (player.tickCount < 200) {
            Digamma.applyData(player, 0.25F);
            if (Digamma.get(player) != 0F) { helper.fail("New player join grace was ignored"); return; }
        }
        ItemEntity digammaEntity = new ItemEntity(helper.getLevel(), helper.absolutePos(BlockPos.ZERO).getX() + 0.5,
                helper.absolutePos(BlockPos.ZERO).getY() + 1, helper.absolutePos(BlockPos.ZERO).getZ() + 0.5,
                stack("particle_digamma"));
        digammaEntity.setOnGround(true);
        particle.onEntityItemUpdate(digammaEntity.getItem(), digammaEntity);
        if (!digammaEntity.isRemoved()) { helper.fail("Dropped digamma particle was not removed"); return; }
        // Digamma diagnostic.
        Digamma.set(cow, 2.0F);
        ItemStack diagnostic = new ItemStack(item("digamma_diagnostic"), 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, diagnostic);
        HbmSounds.startRecording();
        try {
            ((DigammaDiagnosticItem) diagnostic.getItem()).use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            if (HbmSounds.recorded().stream().noneMatch(p -> p.key().equals("item.techBoop"))) {
                helper.fail("Digamma diagnostic did not play techBoop"); return;
            }
        } finally {
            HbmSounds.stopRecording();
        }
        // MKUNICORN syringe: contagion 216000 ticks, shrink, syringe sound, ? tooltip.
        LivingEntity target = helper.spawnWithNoFreeWill(EntityType.SHEEP, new BlockPos(3, 1, 2));
        ItemStack mku = new ItemStack(item("syringe_mkunicorn"), 1);
        HbmSounds.startRecording();
        try {
            boolean result = ((MkunicornItem) mku.getItem()).hurtEnemy(mku, target, player);
            if (result || !mku.isEmpty() || Contagion.getContagion(target) != 216000
                    || HbmSounds.recorded().stream().noneMatch(p -> p.key().equals("item.syringe")
                            && p.volume() == 1F && p.pitch() == 1F)) {
                helper.fail("MKUNICORN behaviour mismatch: result=" + result + " left=" + mku.getCount()
                        + " contagion=" + Contagion.getContagion(target) + " sounds=" + HbmSounds.recorded()); return;
            }
        } finally {
            HbmSounds.stopRecording();
        }
        if (rawTooltip(stack("syringe_mkunicorn"), player).stream().noneMatch(
                c -> c.getString().equals("?"))) {
            helper.fail("MKUNICORN tooltip must be ?"); return;
        }
        ragEntity.discard();
        cow.discard();
        target.discard();
        player.discard();
        helper.getLevel().setBlockAndUpdate(waterPos, Blocks.AIR.defaultBlockState());
        helper.succeed();
    }

    private static int countItem(Player player, String id) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(item(id))) count += player.getInventory().getItem(i).getCount();
        }
        return count;
    }

    @GameTest(template = "blast_layout", batch = "miscitems1")
    public static void crystalToolsPowerAndFishing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer();
        player.setPos(helper.absolutePos(BlockPos.ZERO).getX() + 0.5D, helper.absolutePos(BlockPos.ZERO).getY(),
                helper.absolutePos(BlockPos.ZERO).getZ() + 0.5D);
        // Tools tooltips.
        if (rawTooltip(stack("oil_detector"), player).size() != 2
                || rawTooltip(stack("power_net_tool"), player).size() != 7) {
            helper.fail("Tool tooltip line count mismatch: oil="
                    + rawTooltip(stack("oil_detector"), player).size() + " power="
                    + rawTooltip(stack("power_net_tool"), player).size()); return;
        }
        // Crystal xen floater moves a block up one with height 1.
        BlockPos base = helper.absolutePos(new BlockPos(2, 3, 2));
        level.setBlockAndUpdate(base, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(base.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(base.above(2), Blocks.AIR.defaultBlockState());
        CrystalXenItem.floater(level, base.getX(), base.getY(), base.getZ(), 2, 1);
        if (!level.getBlockState(base.above(2)).is(Blocks.STONE) || !level.getBlockState(base).isAir()) {
            helper.fail("CrystalXen floater did not lift the block by the requested height: "
                    + level.getBlockState(base) + "/" + level.getBlockState(base.above()) + "/"
                    + level.getBlockState(base.above(2))); return;
        }
        // Dead man's detonator: sneak-use stores position and plays techBoop; dropped item detonates and disappears.
        player.setShiftKeyDown(true);
        ItemStack deadman = new ItemStack(item("detonator_deadman"));
        player.setItemInHand(InteractionHand.MAIN_HAND, deadman);
        BlockPos clicked = helper.absolutePos(new BlockPos(2, 2, 2));
        UseOnContext ctx = new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(clicked), net.minecraft.core.Direction.UP, clicked, false));
        HbmSounds.startRecording();
        try {
            var result = deadman.getItem().useOn(ctx);
            CompoundTag tag = deadman.getTag();
            if (!result.consumesAction() || tag == null || tag.getInt("x") != clicked.getX()
                    || tag.getInt("y") != clicked.getY() || tag.getInt("z") != clicked.getZ()
                    || HbmSounds.recorded().stream().noneMatch(p -> p.key().equals("item.techBoop")
                            && p.volume() == 2F && p.pitch() == 1F)) {
                helper.fail("Dead man's detonator useOn mismatch: " + result + " tag=" + tag
                        + " sounds=" + HbmSounds.recorded()); return;
            }
        } finally {
            HbmSounds.stopRecording();
        }
        List<Component> deadmanLines = rawTooltip(deadman, player);
        if (deadmanLines.size() != 4
                || !deadmanLines.get(0).getString().equals("Shift right-click to set position,")
                || !deadmanLines.get(1).getString().equals("drop to detonate!")
                || !deadmanLines.get(2).getString().startsWith("Set pos to ")
                || !deadmanLines.get(3).getString().startsWith("[")) {
            helper.fail("Dead man's detonator tooltip mismatch: " + deadmanLines); return;
        }
        ItemEntity dead = new ItemEntity(level, clicked.getX() + 0.5D, clicked.getY() + 2D, clicked.getZ() + 0.5D,
                deadman.copy());
        // Point at empty air so only the zero-radius removal explosion runs.
        dead.getItem().getOrCreateTag().putInt("x", clicked.getX());
        dead.getItem().getOrCreateTag().putInt("y", clicked.getY() - 2);
        dead.getItem().getOrCreateTag().putInt("z", clicked.getZ());
        dead.getItem().getItem().onEntityItemUpdate(dead.getItem(), dead);
        if (!dead.isRemoved()) { helper.fail("Dropped dead man's detonator did not discard"); return; }
        player.setShiftKeyDown(false);
        // Oil detector / survey scanner use callable without crashing.
        player.setItemInHand(InteractionHand.MAIN_HAND, stack("oil_detector"));
        stack("oil_detector").getItem().use(level, player, InteractionHand.MAIN_HAND);
        stack("survey_scanner").getItem().use(level, player, InteractionHand.MAIN_HAND);
        if (OreDensityScannerItem.scanLines(player).size() != 7
                || !OreDensityScannerItem.translateDensity(0.05D).equals("item.ore_density_scanner.verypoor")
                || !OreDensityScannerItem.translateDensity(0.5D).equals("item.ore_density_scanner.low")
                || !OreDensityScannerItem.translateDensity(1.0D).equals("item.ore_density_scanner.moderate")
                || !OreDensityScannerItem.translateDensity(1.5D).equals("item.ore_density_scanner.high")
                || !OreDensityScannerItem.translateDensity(2.0D).equals("item.ore_density_scanner.excellent")
                || OreDensityScannerItem.getColor(0.05D) != net.minecraft.ChatFormatting.DARK_RED
                || OreDensityScannerItem.getColor(2.1D) != net.minecraft.ChatFormatting.LIGHT_PURPLE
                || OreDensityScannerItem.getColor(2.0D) != net.minecraft.ChatFormatting.AQUA) {
            helper.fail("Ore density scanner thresholds mismatch"); return;
        }
        // Analysis tool PASS on an unanalyzable block; power net tool SUCCESS on a cable, PASS on stone.
        BlockPos stone = helper.absolutePos(new BlockPos(3, 2, 3));
        UseOnContext stoneCtx = new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(stone), net.minecraft.core.Direction.UP, stone, false));
        if (AnalysisToolItem.class != null && stack("analysis_tool").getItem().useOn(stoneCtx)
                .consumesAction()) {
            helper.fail("Analysis tool must pass on ordinary blocks"); return;
        }
        BlockPos cablePos = new BlockPos(3, 2, 3);
        helper.setBlock(cablePos, EnergyRegistration.RED_CABLE.get());
        BlockPos absCable = helper.absolutePos(cablePos);
        UseOnContext cableCtx = new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absCable), net.minecraft.core.Direction.UP, absCable, false));
        if (!stack("power_net_tool").getItem().useOn(cableCtx).consumesAction()) {
            helper.fail("Power net tool must succeed on a cable block"); return;
        }
        // Fishing dynamite loot and spawn flag.
        ItemStack fishLoot = FishingDynamite.randomLoot(level, 0, 64, 0, new java.util.Random(1234L));
        if (fishLoot.isEmpty()) { helper.fail("Fishing loot table produced nothing"); return; }
        ItemStack fishingItem = new ItemStack(item("stick_dynamite_fishing"), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, fishingItem);
        var used = ((FishingDynamiteItem) fishingItem.getItem()).use(level, player, InteractionHand.MAIN_HAND);
        List<com.hbm.port.item.deton.DynamiteStickEntity> spawned = level.getEntitiesOfClass(
                com.hbm.port.item.deton.DynamiteStickEntity.class, new AABB(helper.absolutePos(BlockPos.ZERO))
                        .inflate(8D), e -> e.isFishing());
        if (!used.getResult().consumesAction() || fishingItem.getCount() != 1 || spawned.isEmpty()) {
            helper.fail("Fishing dynamite use did not spawn one fishing entity and shrink the stack: "
                    + spawned.size()); return;
        }
        spawned.forEach(com.hbm.port.item.deton.DynamiteStickEntity::discard);
        level.setBlockAndUpdate(base.above(2), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(base.above(), Blocks.AIR.defaultBlockState());
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "blast_layout", batch = "miscitems1")
    public static void toolboxInventoryMenuAndRotation(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        helper.getLevel();
        player.setPos(helper.absolutePos(BlockPos.ZERO).getX() + 0.5D, helper.absolutePos(BlockPos.ZERO).getY(), helper.absolutePos(BlockPos.ZERO).getZ() + 0.5D);
        ItemStack box = new ItemStack(item("toolbox"));
        com.hbm.port.item.miscitems.ToolboxItem toolbox = (com.hbm.port.item.miscitems.ToolboxItem) box.getItem();
        if (box.getMaxStackSize() != 1) { helper.fail("Toolbox must stack to one"); return; }
        if (rawTooltip(box, player).size() != 2) {
            helper.fail("Toolbox tooltip lines mismatch: " + rawTooltip(box, player)); return;
        }
        // Fill hotbar: selected 0 holds the toolbox, slots 1/2 hold items.
        for (int i = 0; i < 9; i++) player.getInventory().setItem(i, ItemStack.EMPTY);
        player.getInventory().selected = 0;
        player.getInventory().setItem(0, box);
        player.getInventory().setItem(1, new ItemStack(Items.APPLE, 3));
        player.getInventory().setItem(2, new ItemStack(Items.STONE, 5));
        toolbox.moveRows(box, player);
        ItemStack[] stored = com.hbm.port.item.miscitems.ToolboxItem.readStacks(box, 24);
        if (stored == null || !stored[0].is(Items.APPLE) || stored[0].getCount() != 3
                || !stored[1].is(Items.STONE) || stored[1].getCount() != 5
                || !player.getInventory().getItem(0).is(item("toolbox"))
                || !player.getInventory().getItem(1).isEmpty() || !player.getInventory().getItem(2).isEmpty()) {
            helper.fail("Toolbox first moveRows did not box the hotbar"); return;
        }
        ListTag items = box.getTag().getList("items", Tag.TAG_COMPOUND);
        if (items.size() != 2 || items.getCompound(0).getByte("slot") != 0
                || !items.getCompound(0).getString("id").equals("minecraft:apple")) {
            helper.fail("Toolbox NBT format mismatch: " + box.getTag()); return;
        }
        toolbox.moveRows(box, player);
        if (!player.getInventory().getItem(1).is(Items.APPLE)
                || !player.getInventory().getItem(2).is(Items.STONE)
                || !com.hbm.port.item.miscitems.ToolboxItem.readStacks(box, 24)[0].isEmpty()) {
            helper.fail("Toolbox second moveRows did not rotate the box back to hotbar"); return;
        }
        // Extra hotbar toolbox is rejected and dropped.
        player.getInventory().setItem(4, new ItemStack(item("toolbox")));
        toolbox.moveRows(box, player);
        if (!player.getInventory().getItem(4).isEmpty()) { helper.fail("Extra toolbox was not removed from hotbar"); return; }
        // Container save/validation and menu layout.
        ItemStack box2 = new ItemStack(item("toolbox"));
        com.hbm.port.item.miscitems.ToolboxInventory inventory =
                new com.hbm.port.item.miscitems.ToolboxInventory(player, box2);
        inventory.setItem(5, new ItemStack(Items.DIAMOND, 4));
        ItemStack[] reread = com.hbm.port.item.miscitems.ToolboxItem.readStacks(box2, 24);
        if (reread == null || !reread[5].is(Items.DIAMOND) || reread[5].getCount() != 4
                || inventory.canPlaceItem(0, new ItemStack(item("toolbox")))
                || !inventory.canPlaceItem(0, new ItemStack(Items.APPLE))) {
            helper.fail("Toolbox inventory save or slot filter mismatch"); return;
        }
        com.hbm.port.item.miscitems.ToolboxMenu menu = new com.hbm.port.item.miscitems.ToolboxMenu(
                1, player.getInventory(), inventory);
        if (menu.slots.size() != 60 || menu.getSlot(0).x != 17 || menu.getSlot(0).y != 49
                || menu.getSlot(23).x != 143 || menu.getSlot(23).y != 85
                || menu.getSlot(24).x != 8 || menu.getSlot(24).y != 129
                || menu.getSlot(51).x != 8 || menu.getSlot(51).y != 187
                || !menu.getSlot(0).mayPlace(new ItemStack(Items.APPLE))
                || menu.getSlot(0).mayPlace(new ItemStack(item("toolbox")))) {
            helper.fail("Toolbox menu layout/filter mismatch: slots=" + menu.slots.size()
                    + " s0=" + menu.getSlot(0).x + "," + menu.getSlot(0).y
                    + " s23=" + menu.getSlot(23).x + "," + menu.getSlot(23).y
                    + " s24=" + menu.getSlot(24).x + "," + menu.getSlot(24).y
                    + " s51=" + menu.getSlot(51).x + "," + menu.getSlot(51).y
                    + " apple=" + menu.getSlot(0).mayPlace(new ItemStack(Items.APPLE))
                    + " toolbox=" + menu.getSlot(0).mayPlace(new ItemStack(item("toolbox")))); return;
        }
        if (!menu.quickMoveStack(player, 5).is(Items.DIAMOND) || !inventory.getItem(5).isEmpty()) {
            helper.fail("Toolbox menu shift-click out of box failed"); return;
        }
        box2.getOrCreateTag().putBoolean("isOpen", true);
        inventory.stopOpen(player);
        if (box2.getTag().contains("isOpen") || !box2.getTag().contains("rand")) {
            helper.fail("Toolbox close did not clear isOpen and set rand"); return;
        }
        // Compression helper exceeds 6000 for a large synthetic tag.
        CompoundTag big = new CompoundTag();
        ListTag pages = new ListTag();
        for (int i = 0; i < 400; i++) pages.add(net.minecraft.nbt.StringTag.valueOf(java.util.UUID.randomUUID().toString()));
        big.put("pages", pages);
        if (com.hbm.port.item.miscitems.ToolboxItem.compressedSize(big) <= 6000) {
            helper.fail("Synthetic huge tag was smaller than 6000 compressed bytes"); return;
        }
        BlockPos absZero = helper.absolutePos(BlockPos.ZERO);
        helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absZero).inflate(4D),
                e -> e.getItem().is(item("toolbox"))).forEach(ItemEntity::discard);
        player.discard();
        helper.succeed();
    }
}
