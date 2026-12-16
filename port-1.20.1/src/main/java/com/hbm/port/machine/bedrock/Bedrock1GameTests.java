package com.hbm.port.machine.bedrock;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.legacy3.Legacy3PatternMatcher;
import com.hbm.port.machine.centrifuge.CentrifugeEntity;
import com.hbm.port.machine.centrifuge.CentrifugeRecipes;
import com.hbm.port.machine.centrifuge.CentrifugeRegistration;
import com.hbm.port.machine.electrolyser.ElectrolyserMetalRecipe;
import com.hbm.port.machine.electrolyser.ElectrolyserRegistration;
import com.hbm.port.machine.foundry.MoltenMaterials;
import com.hbm.port.machine.oreproc.ArcFurnaceRecipes;
import com.hbm.port.machine.oreproc.CrystallizerRecipes;
import com.hbm.port.machine.oreproc.OreProcRegistration;
import com.hbm.port.machine.pyrocoker.PyroCokerRegistration;
import com.hbm.port.machine.pyrocoker.PyroOvenRecipe;
import com.hbm.port.machine.shredder.ShredderRecipes;
import com.hbm.port.machine.shredder.ShredderRegistration;
import com.hbm.port.machine.slopperradiolysis.BedrockOreBaseItem;
import com.hbm.port.machine.slopperradiolysis.BedrockOreGrade;
import com.hbm.port.machine.slopperradiolysis.BedrockOreItem;
import com.hbm.port.machine.slopperradiolysis.BedrockOreOutput;
import com.hbm.port.machine.slopperradiolysis.BedrockOreType;
import com.hbm.port.machine.slopperradiolysis.SlopperRadiolysisRegistration;
import com.hbm.port.machine.utilmachines.CombinationRecipes;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Contract tests for the bedrock1 slice: the 156 {@code ItemBedrockOreNew} variants on the
 * single {@code hbm:bedrock_ore} item, the fragment items, the Perlin ore amounts and the
 * bedrock recipes of the pyro oven, combination oven, centrifuge, crystallizer, arc furnace,
 * electrolyser (metal) and shredder, with the original counts and values.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Bedrock1GameTests {

    @GameTest(template = "empty", batch = "bedrock1")
    public static void variantMetaAndIdentity(GameTestHelper helper) {
        Item item = SlopperRadiolysisRegistration.BEDROCK_ORE.get();
        if (!"hbm:bedrock_ore".equals(ForgeRegistries.ITEMS.getKey(item).toString())) {
            helper.fail("The bedrock ore item lost its original id"); return;
        }
        if (BedrockOreGrade.values().length != 26 || BedrockOreType.values().length != 6) {
            helper.fail("The grade/type tables are not 26 x 6"); return;
        }
        for (BedrockOreGrade grade : BedrockOreGrade.values()) {
            for (BedrockOreType type : BedrockOreType.values()) {
                ItemStack stack = BedrockOreItem.make(grade, type, 3);
                int expected = grade.ordinal() << 4 | type.ordinal();
                if (stack.getCount() != 3 || BedrockOreItem.meta(stack) != expected
                        || BedrockOreItem.grade(stack) != grade || BedrockOreItem.type(stack) != type
                        || stack.getTag().getInt("CustomModelData") != expected) {
                    helper.fail("Variant " + grade + "/" + type + " does not keep meta " + expected + ": " + stack); return;
                }
            }
        }
        ItemStack plain = new ItemStack(item);
        if (BedrockOreItem.meta(plain) != 0 || BedrockOreItem.grade(plain) != BedrockOreGrade.BASE
                || BedrockOreItem.type(plain) != BedrockOreType.LIGHT_METAL) {
            helper.fail("A tagless stack is not BASE light metal"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "bedrock1")
    public static void namesAndTooltips(GameTestHelper helper) {
        Item item = SlopperRadiolysisRegistration.BEDROCK_ORE.get();
        if (!checkName(helper, BedrockOreItem.make(BedrockOreGrade.BASE, BedrockOreType.LIGHT_METAL),
                "item.bedrock_ore.grade.base.name", "item.bedrock_ore.type.light.name")) return;
        if (!checkName(helper, BedrockOreItem.make(BedrockOreGrade.SULFURIC_ARC, BedrockOreType.ACTINIDE),
                "item.bedrock_ore.grade.sulfuric_arc.name", "item.bedrock_ore.type.actinide.name")) return;
        if (!checkName(helper, BedrockOreItem.make(BedrockOreGrade.RAD_WASHED, BedrockOreType.CRYSTALLINE),
                "item.bedrock_ore.grade.rad_washed.name", "item.bedrock_ore.type.crystal.name")) return;

        List<Component> tooltip = new ArrayList<>();
        item.appendHoverText(BedrockOreItem.make(BedrockOreGrade.PRIMARY_NOSULFURIC, BedrockOreType.HEAVY_METAL),
                helper.getLevel(), tooltip, TooltipFlag.Default.NORMAL);
        if (tooltip.size() != 2 || !keyOf(tooltip.get(0)).equals("item.bedrock_ore.trait.centrifuged")
                || !keyOf(tooltip.get(1)).equals("item.bedrock_ore.trait.sulfuric")) {
            helper.fail("PRIMARY_NOSULFURIC traits are not centrifuged+sulfuric: " + tooltip); return;
        }
        tooltip.clear();
        item.appendHoverText(BedrockOreItem.make(BedrockOreGrade.BASE, BedrockOreType.RARE_EARTH),
                helper.getLevel(), tooltip, TooltipFlag.Default.NORMAL);
        if (!tooltip.isEmpty()) { helper.fail("BASE has invented trait lines: " + tooltip); return; }

        ItemStack fragment = BedrockOreItem.extract(BedrockOreType.LIGHT_METAL.primary1, 1);
        Component name = fragment.getItem().getName(fragment);
        if (!(name.getContents() instanceof TranslatableContents contents)
                || !contents.getKey().equals("item.bedrock_ore_fragment.name")
                || !(contents.getArgs()[0] instanceof Component arg)
                || !keyOf(arg).equals("hbmmat.iron")) {
            helper.fail("The iron fragment name is not the original two-part form: " + name); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "bedrock1")
    public static void assetsExistForEveryVariant(GameTestHelper helper) {
        for (BedrockOreGrade grade : BedrockOreGrade.values()) {
            for (BedrockOreType type : BedrockOreType.values()) {
                if (!exists("textures/item/" + textureName(grade, type) + ".png")) {
                    helper.fail("Missing variant texture " + textureName(grade, type)); return;
                }
                if (!exists("models/item/" + modelName(grade, type) + ".json")) {
                    helper.fail("Missing variant model " + modelName(grade, type)); return;
                }
            }
        }
        for (BedrockMaterial material : BedrockMaterial.values()) {
            if (!exists("models/item/" + material.fragmentId() + ".json")
                    || !exists("textures/item/" + material.fragmentId() + ".png")) {
                helper.fail("Missing fragment assets for " + material); return;
            }
        }
        String main = readResource("models/item/bedrock_ore.json");
        if (main == null || !main.contains("\"custom_model_data\": 405") || !main.contains("\"custom_model_data\": 176")) {
            helper.fail("bedrock_ore.json does not override the last variant metas"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "bedrock1")
    public static void fragmentItemsAndExtract(GameTestHelper helper) {
        if (BedrockMaterial.values().length != 43 || BedrockRegistration.FRAGMENTS.size() != 43) {
            helper.fail("Expected 43 fragment materials, got " + BedrockMaterial.values().length); return;
        }
        for (BedrockMaterial material : BedrockMaterial.values()) {
            Item item = BedrockRegistration.fragment(material);
            if (!material.fragmentId().equals(ForgeRegistries.ITEMS.getKey(item).getPath())
                    || !(item instanceof BedrockFragmentItem fragment) || fragment.material != material) {
                helper.fail("Fragment item for " + material + " is not bedrock_ore_fragment_" + material.tag); return;
            }
        }
        ItemStack iron = BedrockOreItem.extract(BedrockOreOutput.o(BedrockMaterial.IRON, 9), 1);
        if (!iron.is(BedrockRegistration.fragment(BedrockMaterial.IRON)) || iron.getCount() != 9) {
            helper.fail("extract(iron 9, 1) is not 9 iron fragments: " + iron); return;
        }
        ItemStack coal = BedrockOreItem.extract(BedrockOreType.NON_METAL.primary1, 8);
        if (!coal.is(BedrockRegistration.fragment(BedrockMaterial.COAL)) || coal.getCount() != 64) {
            helper.fail("extract(coal 9, 8) is not capped at 64: " + coal); return;
        }
        var moltenIron = BedrockOreItem.toFluid(BedrockOreType.LIGHT_METAL.primary1, 5);
        if (moltenIron == null || moltenIron.material != MoltenMaterials.IRON || moltenIron.amount != 360) {
            helper.fail("toFluid(iron 9, 5) is not 360 quanta of iron: " + moltenIron); return;
        }
        var moltenCoal = BedrockOreItem.toFluid(BedrockOreType.NON_METAL.primary1, 5);
        if (moltenCoal != null) { helper.fail("Non-smeltable coal produced a molten output"); return; }
        var moltenGold = BedrockOreItem.toFluid(BedrockOreOutput.o(BedrockMaterial.GOLD, 2), 3);
        if (moltenGold == null || moltenGold.material != MoltenMaterials.GOLD || moltenGold.amount != 48) {
            helper.fail("toFluid(gold 2, 3) is not 48 quanta of gold: " + moltenGold); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "bedrock1")
    public static void oreAmountAndLevelBehaviour(GameTestHelper helper) {
        Map<BedrockOreType, Double> amounts = new LinkedHashMap<>();
        amounts.put(BedrockOreType.LIGHT_METAL, 1.25D);
        amounts.put(BedrockOreType.CRYSTALLINE, 0.5D);
        ItemStack stack = BedrockOreBaseItem.make(amounts);
        if (BedrockOreBaseItem.getOreAmount(stack, BedrockOreType.LIGHT_METAL) != 1.25D
                || BedrockOreBaseItem.getOreAmount(stack, BedrockOreType.CRYSTALLINE) != 0.5D
                || BedrockOreBaseItem.getOreAmount(stack, BedrockOreType.HEAVY_METAL) != 0D
                || BedrockOreBaseItem.getOreAmount(new ItemStack(Items.STONE), BedrockOreType.LIGHT_METAL) != 0D) {
            helper.fail("The base ore amounts do not round-trip under the suffix keys"); return;
        }
        for (BedrockOreType type : BedrockOreType.values()) {
            double a = BedrockOreBaseItem.getOreLevel(100, -50, type);
            double b = BedrockOreBaseItem.getOreLevel(100, -50, type);
            double snapped = BedrockOreBaseItem.getOreLevel(96 + 7, -64 + 3, type);
            if (a != b || a != snapped || a < 0D || a > 2D) {
                helper.fail("Level for " + type + " is not deterministic, chunk-snapped and clamped: " + a + "/" + snapped); return;
            }
        }
        ItemStack sampled = new ItemStack(SlopperRadiolysisRegistration.BEDROCK_ORE_BASE.get());
        BedrockOreBaseItem.setOreAmount(sampled, 100, -50, 2D);
        double expected = BedrockOreBaseItem.getOreLevel(100, -50, BedrockOreType.RARE_EARTH) * 2D;
        if (BedrockOreBaseItem.getOreAmount(sampled, BedrockOreType.RARE_EARTH) != expected) {
            helper.fail("setOreAmount(x, z, 2) did not store level*2"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "bedrock1")
    public static void pyroBedrockRecipesAreExact(GameTestHelper helper) {
        if (helper.getLevel().getRecipeManager().getAllRecipesFor(PyroCokerRegistration.PYRO_OVEN_TYPE.get()).size() != 70) {
            helper.fail("The pyro oven does not have 70 loaded entries (40 + 30 bedrock)"); return;
        }
        BedrockOreGrade[][] pairs = {
                {BedrockOreGrade.BASE, BedrockOreGrade.BASE_ROASTED},
                {BedrockOreGrade.PRIMARY, BedrockOreGrade.PRIMARY_ROASTED},
                {BedrockOreGrade.SULFURIC_BYPRODUCT, BedrockOreGrade.SULFURIC_ROASTED},
                {BedrockOreGrade.SOLVENT_BYPRODUCT, BedrockOreGrade.SOLVENT_ROASTED},
                {BedrockOreGrade.RAD_BYPRODUCT, BedrockOreGrade.RAD_ROASTED}};
        for (BedrockOreType type : BedrockOreType.values()) {
            for (BedrockOreGrade[] pair : pairs) {
                String id = "pyro_oven/bedrock_roast_" + pair[0].name().toLowerCase(java.util.Locale.US) + "_" + type.suffix;
                PyroOvenRecipe recipe = byKey(helper, id, PyroOvenRecipe.class);
                if (recipe == null) return;
                if (recipe.duration() != 10 || !recipe.hasInputItem() || recipe.inputItemCount() != 1
                        || recipe.hasInputFluid() || !recipe.inputItem().test(BedrockOreItem.make(pair[0], type))
                        || recipe.inputItem().test(BedrockOreItem.make(pair[1], type))
                        || recipe.outputFluid() == null || recipe.outputFluid().fluid() != HbmFluids.VITRIOL
                        || recipe.outputFluid().amount() != 50
                        || !recipe.hasOutputItem() || recipe.outputItem().getCount() != 1
                        || BedrockOreItem.meta(recipe.outputItem()) != type.meta(pair[1])) {
                    helper.fail("Pyro bedrock recipe " + id + " does not keep the original values"); return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "bedrock1")
    public static void combinationBedrockRecipesAreExact(GameTestHelper helper) {
        if (CombinationRecipes.count() != 53) {
            helper.fail("The combination table has " + CombinationRecipes.count() + " entries instead of 53"); return;
        }
        BedrockOreGrade[][] pairs = {
                {BedrockOreGrade.BASE, BedrockOreGrade.BASE_ROASTED},
                {BedrockOreGrade.PRIMARY, BedrockOreGrade.PRIMARY_ROASTED},
                {BedrockOreGrade.SULFURIC_BYPRODUCT, BedrockOreGrade.SULFURIC_ROASTED},
                {BedrockOreGrade.SOLVENT_BYPRODUCT, BedrockOreGrade.SOLVENT_ROASTED},
                {BedrockOreGrade.RAD_BYPRODUCT, BedrockOreGrade.RAD_ROASTED}};
        for (BedrockOreType type : BedrockOreType.values()) {
            for (BedrockOreGrade[] pair : pairs) {
                var recipe = CombinationRecipes.find(BedrockOreItem.make(pair[0], type));
                if (recipe == null || !recipe.exact() || recipe.fluid() != HbmFluids.VITRIOL || recipe.fluidAmount() != 50
                        || recipe.output().getCount() != 1 || BedrockOreItem.meta(recipe.output()) != type.meta(pair[1])) {
                    helper.fail("Combination roast " + pair[0] + "/" + type + " is wrong: " + recipe); return;
                }
            }
        }
        if (CombinationRecipes.find(BedrockOreItem.make(BedrockOreGrade.BASE_WASHED, BedrockOreType.LIGHT_METAL)) != null
                || CombinationRecipes.find(new ItemStack(Items.DIAMOND)) != null) {
            helper.fail("A non-roast bedrock grade matched a combination recipe"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "bedrock1")
    public static void centrifugeBedrockRecipesAreExact(GameTestHelper helper) {
        if (helper.getLevel().getRecipeManager().getAllRecipesFor(CentrifugeRegistration.CENTRIFUGE_TYPE.get()).size() != 152) {
            helper.fail("The centrifuge does not have 152 loaded entries (9 + 44 oreproc2 + 96 bedrock + 3 oreworld1)"); return;
        }
        if (!centrifugeOutputs(helper, BedrockOreGrade.BASE_WASHED, BedrockOreType.RARE_EARTH,
                new Object[]{BedrockOreType.RARE_EARTH, BedrockOreGrade.PRIMARY, 1, BedrockOreType.RARE_EARTH, BedrockOreGrade.PRIMARY, 1, Items.GRAVEL, 1})) return;
        if (!centrifugeOutputs(helper, BedrockOreGrade.PRIMARY_FIRST, BedrockOreType.ACTINIDE,
                new Object[]{BedrockMaterial.URANIUM, 4, BedrockMaterial.URANIUM, 4, BedrockMaterial.THORIUM, 4, BedrockOreType.ACTINIDE, BedrockOreGrade.CRUMBS, 1})) return;
        if (!centrifugeOutputs(helper, BedrockOreGrade.PRIMARY_SULFURIC, BedrockOreType.CRYSTALLINE,
                new Object[]{BedrockOreType.CRYSTALLINE, BedrockOreGrade.PRIMARY_NOSULFURIC, 2, BedrockOreType.CRYSTALLINE, BedrockOreGrade.SULFURIC_BYPRODUCT, 2})) return;
        if (!centrifugeOutputs(helper, BedrockOreGrade.SULFURIC_WASHED, BedrockOreType.LIGHT_METAL,
                new Object[]{BedrockMaterial.ILMENITE, 6, BedrockMaterial.BAUXITE, 9, BedrockMaterial.CRYOLITE, 3, BedrockOreType.LIGHT_METAL, BedrockOreGrade.CRUMBS, 1})) return;
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "bedrock1")
    public static void crystallizerBedrockRecipesAreExact(GameTestHelper helper) {
        if (helper.getLevel().getRecipeManager().getAllRecipesFor(OreProcRegistration.CRYSTALLIZER_TYPE.get()).size() != 329) {
            helper.fail("The crystallizer does not have 329 loaded entries (5 + 56 oreproc2 + 222 bedrock + 3 oreworld1 + 43 miscitems1)"); return;
        }
        var washed = CrystallizerRecipes.getOutput(helper.getLevel(),
                BedrockOreItem.make(BedrockOreGrade.BASE, BedrockOreType.LIGHT_METAL), HbmFluids.WATER);
        if (washed == null || washed.duration() != 100 || washed.itemAmount() != 1 || washed.acidAmount() != 250
                || Float.compare(washed.productivity(), 0F) != 0
                || BedrockOreItem.meta(washed.output()) != BedrockOreType.LIGHT_METAL.meta(BedrockOreGrade.BASE_WASHED)) {
            helper.fail("BASE light washing does not keep the original values"); return;
        }
        var sulfWash = CrystallizerRecipes.getOutput(helper.getLevel(),
                BedrockOreItem.make(BedrockOreGrade.SULFURIC_BYPRODUCT, BedrockOreType.HEAVY_METAL), HbmFluids.WATER);
        if (sulfWash == null || sulfWash.itemAmount() != 4 || sulfWash.duration() != 100
                || BedrockOreItem.meta(sulfWash.output()) != BedrockOreType.HEAVY_METAL.meta(BedrockOreGrade.SULFURIC_WASHED)) {
            helper.fail("Sulfuric byproduct washing does not require 4"); return;
        }
        var crumbs = CrystallizerRecipes.getOutput(helper.getLevel(),
                BedrockOreItem.make(BedrockOreGrade.CRUMBS, BedrockOreType.CRYSTALLINE), HbmFluids.SLOP);
        if (crumbs == null || crumbs.itemAmount() != 64 || crumbs.acidAmount() != 1000 || crumbs.duration() != 200
                || BedrockOreItem.meta(crumbs.output()) != BedrockOreType.CRYSTALLINE.meta(BedrockOreGrade.BASE)) {
            helper.fail("Crumbs recycling does not keep req 64 / 1000 SLOP / 200 t"); return;
        }
        var first = CrystallizerRecipes.getOutput(helper.getLevel(),
                BedrockOreItem.make(BedrockOreGrade.PRIMARY_NOSOLVENT, BedrockOreType.ACTINIDE), HbmFluids.HYDROGEN);
        if (first == null || first.duration() != 200 || first.acidAmount() != 250
                || BedrockOreItem.meta(first.output()) != BedrockOreType.ACTINIDE.meta(BedrockOreGrade.PRIMARY_FIRST)) {
            helper.fail("PRIMARY_NOSOLVENT + hydrogen does not yield PRIMARY_FIRST"); return;
        }
        if (CrystallizerRecipes.getOutput(helper.getLevel(),
                BedrockOreItem.make(BedrockOreGrade.BASE, BedrockOreType.LIGHT_METAL), HbmFluids.SULFURIC_ACID) != null) {
            helper.fail("BASE light washed with sulfuric acid"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "bedrock1")
    public static void arcFurnaceBedrockRecipesAreExact(GameTestHelper helper) {
        if (helper.getLevel().getRecipeManager().getAllRecipesFor(OreProcRegistration.ARC_FURNACE_TYPE.get()).size() != 77) {
            helper.fail("The arc furnace does not have 77 loaded entries (11 + 66 bedrock)"); return;
        }
        var solid = ArcFurnaceRecipes.findSolid(helper.getLevel(),
                BedrockOreItem.make(BedrockOreGrade.SULFURIC_ROASTED, BedrockOreType.RARE_EARTH));
        if (solid == null || !solid.hasSolid() || solid.solidOutput().getCount() != 4
                || BedrockOreItem.meta(solid.solidOutput()) != BedrockOreType.RARE_EARTH.meta(BedrockOreGrade.SULFURIC_ARC)) {
            helper.fail("Roasted sulfuric rare does not arc into 4 SULFURIC_ARC"); return;
        }
        var liquid = ArcFurnaceRecipes.findLiquid(helper.getLevel(),
                BedrockOreItem.make(BedrockOreGrade.PRIMARY_FIRST, BedrockOreType.LIGHT_METAL));
        if (liquid == null || !liquid.hasLiquid() || liquid.fluidOutput().size() != 2
                || liquid.fluidOutput().get(0).material != MoltenMaterials.IRON || liquid.fluidOutput().get(0).amount != 360
                || liquid.fluidOutput().get(1).material != MoltenMaterials.COPPER || liquid.fluidOutput().get(1).amount != 144) {
            helper.fail("PRIMARY_FIRST light liquid is not 360 iron + 144 copper"); return;
        }
        var rareLiquid = ArcFurnaceRecipes.findLiquid(helper.getLevel(),
                BedrockOreItem.make(BedrockOreGrade.PRIMARY_FIRST, BedrockOreType.RARE_EARTH));
        if (rareLiquid == null || rareLiquid.fluidOutput().size() != 1
                || rareLiquid.fluidOutput().get(0).material != MoltenMaterials.COBALT
                || rareLiquid.fluidOutput().get(0).amount != 200) {
            helper.fail("PRIMARY_FIRST rare liquid is not 200 cobalt only"); return;
        }
        if (ArcFurnaceRecipes.findLiquid(helper.getLevel(),
                BedrockOreItem.make(BedrockOreGrade.PRIMARY_FIRST, BedrockOreType.NON_METAL)) != null
                || ArcFurnaceRecipes.findLiquid(helper.getLevel(),
                BedrockOreItem.make(BedrockOreGrade.SULFURIC_WASHED, BedrockOreType.LIGHT_METAL)) != null) {
            helper.fail("A dead all-non-smeltable arc liquid recipe was invented"); return;
        }
        if (ArcFurnaceRecipes.findSolid(helper.getLevel(),
                BedrockOreItem.make(BedrockOreGrade.PRIMARY_FIRST, BedrockOreType.LIGHT_METAL)) != null) {
            helper.fail("PRIMARY_FIRST light invented a solid arc recipe"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "bedrock1")
    public static void electrolyserMetalBedrockRecipesAreExact(GameTestHelper helper) {
        if (helper.getLevel().getRecipeManager().getAllRecipesFor(ElectrolyserRegistration.ELECTROLYSER_METAL_TYPE.get()).size() != 36) {
            helper.fail("The electrolyser metal table does not have 36 entries (18 bedrock + 18 crystal)"); return;
        }
        var light = ElectrolyserMetalRecipe.find(helper.getLevel(),
                BedrockOreItem.make(BedrockOreGrade.PRIMARY_FIRST, BedrockOreType.LIGHT_METAL));
        if (light == null || light.duration() != 20 || light.output1() == null || !light.output1().material().equals("Iron")
                || light.output1().amount() != 576 || light.output2() == null || !light.output2().material().equals("Copper")
                || light.output2().amount() != 288 || light.byproducts().size() != 1
                || BedrockOreItem.meta(light.byproducts().get(0)) != BedrockOreType.LIGHT_METAL.meta(BedrockOreGrade.CRUMBS)) {
            helper.fail("PRIMARY_FIRST light electrolyser values are wrong"); return;
        }
        var nonmetal = ElectrolyserMetalRecipe.find(helper.getLevel(),
                BedrockOreItem.make(BedrockOreGrade.PRIMARY_FIRST, BedrockOreType.NON_METAL));
        if (nonmetal == null || nonmetal.output1() == null || !nonmetal.output1().material().equals("Slag")
                || nonmetal.output1().amount() != 144 || nonmetal.output2() != null || nonmetal.byproducts().size() != 3
                || !nonmetal.byproducts().get(0).is(BedrockRegistration.fragment(BedrockMaterial.COAL))
                || nonmetal.byproducts().get(0).getCount() != 64
                || !nonmetal.byproducts().get(1).is(BedrockRegistration.fragment(BedrockMaterial.SULFUR))
                || nonmetal.byproducts().get(1).getCount() != 36) {
            helper.fail("PRIMARY_FIRST nonmetal electrolyser values are wrong"); return;
        }
        var crumbs = ElectrolyserMetalRecipe.find(helper.getLevel(),
                BedrockOreItem.make(BedrockOreGrade.CRUMBS, BedrockOreType.RARE_EARTH));
        if (crumbs == null || crumbs.output1() == null || !crumbs.output1().material().equals("Cobalt")
                || crumbs.output1().amount() != 80 || crumbs.output2() != null || crumbs.byproducts().size() != 1
                || !crumbs.byproducts().get(0).is(BedrockRegistration.fragment(BedrockMaterial.RAREEARTH))
                || crumbs.byproducts().get(0).getCount() != 10) {
            helper.fail("CRUMBS rare electrolyser values are wrong"); return;
        }
        if (ElectrolyserMetalRecipe.find(helper.getLevel(), new ItemStack(HbmPort.INGOT_STEEL.get())) != null) {
            helper.fail("A crystal electrolyser recipe was invented for steel"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "bedrock1")
    public static void shredderWildcardAndCentrifugeOperation(GameTestHelper helper) {
        if (helper.getLevel().getRecipeManager().getAllRecipesFor(ShredderRegistration.SHREDDER_TYPE.get()).size() != 165) {
            helper.fail("The shredder does not have 165 loaded entries (132 + 2 oreproc2 + 1 bedrock wildcard + 4 oreworld1 + 26 bobbleheads)"); return;
        }
        for (BedrockOreGrade grade : BedrockOreGrade.values()) {
            ItemStack[] outputs = ShredderRecipes.getOutputs(helper.getLevel(),
                    BedrockOreItem.make(grade, BedrockOreType.ACTINIDE));
            if (outputs == null || outputs.length != 1 || !outputs[0].is(Items.GRAVEL) || outputs[0].getCount() != 1) {
                helper.fail("Bedrock grade " + grade + " does not shred into one gravel"); return;
            }
        }
        if (ShredderRecipes.getOutputs(helper.getLevel(),
                new ItemStack(BedrockRegistration.fragment(BedrockMaterial.IRON))) != null) {
            helper.fail("A bedrock fragment matched the shredder wildcard"); return;
        }

        helper.setBlock(new BlockPos(1, 1, 1), CentrifugeRegistration.CENTRIFUGE.get());
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(1, 1, 1))) instanceof CentrifugeEntity centrifuge)) {
            helper.fail("The centrifuge core was not created"); return;
        }
        centrifuge.setItem(CentrifugeEntity.SLOT_INPUT, BedrockOreItem.make(BedrockOreGrade.BASE, BedrockOreType.LIGHT_METAL));
        centrifuge.power = 100_000L;
        for (int tick = 0; tick < 200; tick++) centrifuge.serverTick();
        ItemStack primary = centrifuge.getItem(CentrifugeEntity.SLOT_OUTPUT);
        ItemStack gravel = centrifuge.getItem(CentrifugeEntity.SLOT_OUTPUT + 1);
        if (!centrifuge.getItem(CentrifugeEntity.SLOT_INPUT).isEmpty()
                || primary.getCount() != 1 || BedrockOreItem.meta(primary) != BedrockOreType.LIGHT_METAL.meta(BedrockOreGrade.PRIMARY)
                || !gravel.is(Items.GRAVEL) || gravel.getCount() != 1) {
            helper.fail("The centrifuge did not turn BASE light into PRIMARY light + gravel: " + primary + " / " + gravel); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "bedrock1")
    public static void remainingSkipsStayAbsentAndPatternMatcher(GameTestHelper helper) {
        // The 18 crystal electrolyser entries were added by the bedrock2 slice (total 36); steel has none.
        if (ElectrolyserMetalRecipe.find(helper.getLevel(), new ItemStack(Items.IRON_INGOT)) != null) {
            helper.fail("A crystal electrolyser recipe was invented for iron"); return;
        }
        // CM bedrock pattern mode: same item + same grade, any type.
        Legacy3PatternMatcher matcher = new Legacy3PatternMatcher(1);
        ItemStack filter = BedrockOreItem.make(BedrockOreGrade.PRIMARY_SULFURIC, BedrockOreType.LIGHT_METAL);
        matcher.initPatternSmart(helper.getLevel(), filter, 0);
        if (!Legacy3PatternMatcher.MODE_BEDROCK.equals(matcher.modes[0])) {
            helper.fail("Bedrock ore did not initialise the bedrock pattern mode: " + matcher.modes[0]); return;
        }
        if (!matcher.isValidForFilter(filter, 0, BedrockOreItem.make(BedrockOreGrade.PRIMARY_SULFURIC, BedrockOreType.CRYSTALLINE))
                || matcher.isValidForFilter(filter, 0, BedrockOreItem.make(BedrockOreGrade.PRIMARY, BedrockOreType.LIGHT_METAL))
                || matcher.isValidForFilter(filter, 0, new ItemStack(Items.STONE))) {
            helper.fail("The bedrock pattern mode does not match on grade only"); return;
        }
        matcher.nextMode(helper.getLevel(), filter, 0);
        if (!Legacy3PatternMatcher.MODE_WILDCARD.equals(matcher.modes[0])) {
            helper.fail("The bedrock pattern mode does not cycle to wildcard"); return;
        }
        helper.succeed();
    }

    /// HELPERS ///

    private static boolean checkName(GameTestHelper helper, ItemStack stack, String gradeKey, String typeKey) {
        Component name = stack.getItem().getName(stack);
        if (!(name.getContents() instanceof TranslatableContents contents)
                || !contents.getKey().equals(gradeKey) || contents.getArgs().length != 1
                || !(contents.getArgs()[0] instanceof Component arg) || !keyOf(arg).equals(typeKey)) {
            helper.fail("Name of " + stack + " is not " + gradeKey + " with " + typeKey + ": " + name);
            return false;
        }
        return true;
    }

    private static String keyOf(Component component) {
        return component.getContents() instanceof TranslatableContents contents ? contents.getKey() : String.valueOf(component);
    }

    private static String textureName(BedrockOreGrade grade, BedrockOreType type) {
        if (grade == BedrockOreGrade.BASE) return "bedrock_ore_base_" + type.suffix;
        return "bedrock_ore_" + grade.name().toLowerCase(java.util.Locale.US) + "_" + type.suffix;
    }

    private static String modelName(BedrockOreGrade grade, BedrockOreType type) {
        // BASE keeps the slopper slice names: the main model for light, bedrock_ore_<type> otherwise.
        if (grade == BedrockOreGrade.BASE) return type == BedrockOreType.LIGHT_METAL ? "bedrock_ore" : "bedrock_ore_" + type.suffix;
        return "bedrock_ore_" + grade.name().toLowerCase(java.util.Locale.US) + "_" + type.suffix;
    }

    // Assets are client resources, which the dedicated test server does not pack; read them
    // from the dev classpath / source tree instead (both are present under runGameTestServer).
    private static boolean exists(String path) {
        return readResource(path) != null || streamResource(path) != null;
    }

    private static String readResource(String path) {
        for (String root : new String[]{"src/main/resources/assets/hbm/", "../src/main/resources/assets/hbm/"}) {
            java.nio.file.Path file = java.nio.file.Paths.get(root + path);
            if (java.nio.file.Files.exists(file)) {
                try {
                    return java.nio.file.Files.readString(file, StandardCharsets.UTF_8);
                } catch (java.io.IOException e) {
                    return "";
                }
            }
        }
        try (InputStream stream = streamResource(path)) {
            return stream == null ? null : new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            return null;
        }
    }

    private static InputStream streamResource(String path) {
        return Bedrock1GameTests.class.getResourceAsStream("/assets/hbm/" + path);
    }

    private static <T> T byKey(GameTestHelper helper, String path, Class<T> type) {
        T recipe = helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, path))
                .filter(type::isInstance).map(type::cast).orElse(null);
        if (recipe == null) helper.fail("Missing recipe hbm:" + path);
        return recipe;
    }

    /** Expected entries: bedrock (type, grade, count) triples, fragments (material, count) pairs, items (Item, count). */
    private static boolean centrifugeOutputs(GameTestHelper helper, BedrockOreGrade in, BedrockOreType type, Object[] expected) {
        ItemStack[] outputs = CentrifugeRecipes.getOutput(helper.getLevel(), BedrockOreItem.make(in, type));
        if (outputs == null) { helper.fail("No centrifuge recipe for " + in + "/" + type); return false; }
        int index = 0;
        for (int slot = 0; slot < 4; slot++) {
            ItemStack actual = outputs[slot];
            if (index >= expected.length) {
                if (!actual.isEmpty()) { helper.fail("Extra centrifuge output " + slot + " for " + in + ": " + actual); return false; }
                continue;
            }
            if (expected[index] instanceof BedrockMaterial) {
                BedrockMaterial material = (BedrockMaterial) expected[index];
                int count = (Integer) expected[index + 1];
                index += 2;
                if (!actual.is(BedrockRegistration.fragment(material)) || actual.getCount() != count) {
                    helper.fail("Centrifuge " + in + "/" + type + " output " + slot + " is not " + count + " fragment " + material + ": " + actual); return false;
                }
            } else if (expected[index] instanceof BedrockOreType) {
                BedrockOreType outType = (BedrockOreType) expected[index];
                BedrockOreGrade outGrade = (BedrockOreGrade) expected[index + 1];
                int count = (Integer) expected[index + 2];
                index += 3;
                if (actual.getCount() != count || BedrockOreItem.meta(actual) != outType.meta(outGrade)) {
                    helper.fail("Centrifuge " + in + "/" + type + " output " + slot + " is not bedrock " + outGrade + "/" + outType + ": " + actual); return false;
                }
            } else {
                Item item = (Item) expected[index];
                int count = (Integer) expected[index + 1];
                index += 2;
                if (!actual.is(item) || actual.getCount() != count) {
                    helper.fail("Centrifuge " + in + "/" + type + " output " + slot + " is not " + count + " " + item + ": " + actual); return false;
                }
            }
        }
        return true;
    }
}
