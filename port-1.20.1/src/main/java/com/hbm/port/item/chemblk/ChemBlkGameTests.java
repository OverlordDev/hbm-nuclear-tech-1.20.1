package com.hbm.port.item.chemblk;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.chemical.ChemicalPlantRecipe;
import com.hbm.port.machine.chemical.ChemicalPlantRecipes;
import com.hbm.port.machine.mixer.MixerRecipe;
import com.hbm.port.machine.mixer.MixerRecipes;
import com.hbm.port.machine.oil.SolidificationRecipe;
import com.hbm.port.machine.pyrocoker.PyroOvenRecipe;
import com.hbm.port.machine.shredder.ShredderRecipes;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Game tests for the chemblk items: registration, food values, tar tags, models/textures and the unblocked recipes. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ChemBlkGameTests {

    @GameTest(template = "empty", batch = "chemblk1")
    public static void itemsKeepOriginalIdsStacksAndMetas(GameTestHelper helper) {
        if (ChemBlkRegistration.ids().size() != 17) {
            helper.fail("Expected 17 chemblk items, got " + ChemBlkRegistration.ids().size());
            return;
        }
        for (String id : ChemBlkRegistration.ids()) {
            Item item = registryItem(id);
            if (item == Items.AIR || item != ChemBlkRegistration.item(id)) {
                helper.fail("Missing chemblk item " + id);
                return;
            }
            if (new ItemStack(item).getMaxStackSize() != 64) {
                helper.fail("Wrong stack size for " + id);
                return;
            }
            if (!ChemBlkRegistration.creativeItems().contains(item)) {
                helper.fail("Missing creative entry for " + id);
                return;
            }
        }
        if (!checkTar(helper, TarType.CRACK, "oil_tar_crack", 1)) return;
        if (!checkTar(helper, TarType.COAL, "oil_tar_coal", 2)) return;
        if (!checkTar(helper, TarType.WOOD, "oil_tar_wood", 3)) return;
        if (!checkTar(helper, TarType.WAX, "oil_tar_wax", 4)) return;
        if (!checkTar(helper, TarType.PARAFFIN, "oil_tar_paraffin", 5)) return;
        if (!checkBacteria(helper, BacteriaType.AGAR, "bacteria_agar", 0)) return;
        if (!checkBacteria(helper, BacteriaType.ANTHRAX_INERT, "bacteria_anthrax_inert", 1)) return;
        if (!checkBacteria(helper, BacteriaType.ANTHRAX_DEAD, "bacteria_anthrax_dead", 2)) return;
        if (!checkBacteria(helper, BacteriaType.ANTHRAX_MUTATED, "bacteria_anthrax_mutated", 3)) return;
        if (!checkChunk(helper, ChunkType.RARE, "chunk_rare", 0)) return;
        if (!checkChunk(helper, ChunkType.MOONSTONE, "chunk_moonstone", 3)) return;
        if (!checkChunk(helper, ChunkType.ILMENITE, "chunk_ilmenite", 4)) return;
        if (!checkFuel(helper, FuelAdditiveType.ANTIKNOCK, "fuel_additive_antiknock", 0)) return;
        if (!checkFuel(helper, FuelAdditiveType.DEICER, "fuel_additive_deicer", 1)) return;
        // Crude tar and the malachite/cryolite chunks keep their earlier registrations.
        if (ChemBlkRegistration.ids().contains("oil_tar") || ChemBlkRegistration.ids().contains("chunk_malachite")
                || ChemBlkRegistration.ids().contains("chunk_cryolite")) {
            helper.fail("Chemblk re-registered an existing variant");
            return;
        }
        if (registryItem("oil_tar") == Items.AIR || registryItem("chunk_malachite") == Items.AIR
                || registryItem("chunk_cryolite") == Items.AIR
                || ChemBlkRegistration.item(TarType.CRUDE) != registryItem("oil_tar")
                || ChemBlkRegistration.item(ChunkType.MALACHITE) != registryItem("chunk_malachite")
                || ChemBlkRegistration.item(ChunkType.CRYOLITE) != registryItem("chunk_cryolite")) {
            helper.fail("Existing crude tar / chunk variants do not resolve");
            return;
        }
        for (String invented : new String[]{"chunk_ore_rare", "bacteria", "fuel_additive", "oil_tar_crude_item"}) {
            if (registryItem(invented) != Items.AIR) {
                helper.fail("Invented chemblk item " + invented);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "chemblk1")
    public static void foodValuesKeepOriginalValues(GameTestHelper helper) {
        Item cement = registryItem("powder_cement");
        if (cement.getFoodProperties() == null || cement.getFoodProperties().getNutrition() != 2
                || Float.compare(cement.getFoodProperties().getSaturationModifier(), 0.5F) != 0
                || cement.getFoodProperties().canAlwaysEat()) {
            helper.fail("powder_cement is not ItemLemon(2, 0.5F, false)");
            return;
        }
        Item c4 = registryItem("ingot_c4");
        if (c4.getFoodProperties() == null || c4.getFoodProperties().getNutrition() != 4
                || Float.compare(c4.getFoodProperties().getSaturationModifier(), 5.0F) != 0
                || c4.getFoodProperties().canAlwaysEat()) {
            helper.fail("ingot_c4 is not ItemLemon(4, 5F, true)");
            return;
        }
        Item chocolate = registryItem("chocolate");
        if (!(chocolate instanceof ChocolateItem)) {
            helper.fail("chocolate is not the ItemPill port");
            return;
        }
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = new ItemStack(chocolate);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        chocolate.use(player.level(), player, InteractionHand.MAIN_HAND);
        if (player.getUseItemRemainingTicks() != 10) {
            helper.fail("chocolate use duration is not the ItemPill 10 ticks");
            return;
        }
        stack.finishUsingItem(player.level(), player);
        if (!stack.isEmpty() || !effectIs(player, MobEffects.DIG_SPEED, 1200, 3)
                || !effectIs(player, MobEffects.MOVEMENT_SPEED, 1200, 3)
                || !effectIs(player, MobEffects.JUMP, 1200, 3)) {
            helper.fail("chocolate did not consume one item with haste/speed/jump 1200t amp 3");
            return;
        }
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "chemblk1")
    public static void tarTagsMatchAnyTarGroup(GameTestHelper helper) {
        for (TarType type : TarType.values()) {
            if (!new ItemStack(ChemBlkRegistration.item(type)).is(tag("oil_tar/" + type.langName()))) {
                helper.fail("Missing per-subtype tar tag for " + type.id());
                return;
            }
            boolean inAny = new ItemStack(ChemBlkRegistration.item(type)).is(tag("oil_tar"));
            if (inAny != type.inAnyTar()) {
                helper.fail("Wrong ANY_TAR membership for " + type.id());
                return;
            }
        }
        if (new ItemStack(registryItem("oil_tar_wax")).is(tag("oil_tar"))
                || new ItemStack(registryItem("oil_tar_paraffin")).is(tag("oil_tar"))) {
            helper.fail("Wax/paraffin tar must stay out of the ANY_TAR aggregate");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "chemblk1")
    public static void modelsAndTexturesExist(GameTestHelper helper) throws IOException {
        String[][] plain = {{"powder_cement", "powder_cement"}, {"ingot_c4", "ingot_c4"}, {"chocolate", "chocolate"}};
        for (String[] entry : plain) {
            if (!checkModel(helper, entry[0], entry[1])) return;
        }
        for (FuelAdditiveType type : FuelAdditiveType.values()) {
            if (!checkModel(helper, type.id(), type.texture())) return;
        }
        for (BacteriaType type : BacteriaType.values()) {
            if (!checkModel(helper, type.id(), type.texture())) return;
        }
        for (ChunkType type : ChunkType.values()) {
            if (type.existing()) continue;
            if (!checkModel(helper, type.id(), type.texture())) return;
        }
        for (TarType type : TarType.values()) {
            if (type.existing()) continue;
            if (!checkModel(helper, type.id(), type.texture())) return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "chemblk1")
    public static void concreteAndC4RecipesKeepOriginalValues(GameTestHelper helper) {
        if (ChemicalPlantRecipes.all(helper.getLevel()).size() != 81) {
            helper.fail("Expected 81 chemical plant recipes, got " + ChemicalPlantRecipes.all(helper.getLevel()).size());
            return;
        }
        if (ChemicalPlantRecipes.SKIPPED_NAMES.size() != 1
                || !ChemicalPlantRecipes.SKIPPED_NAMES.contains("chem.mutateanthrax")) {
            helper.fail("Skip list is not the single chem.mutateanthrax entry");
            return;
        }
        if (!checkConcrete(helper, "chem.concrete", 100, 100L, 1, null, 0, "concrete_smooth", 16)) return;
        if (!checkConcrete(helper, "chem.concreteasbestos", 100, 100L, 4, "ingot_asbestos", 4, "concrete_asbestos", 16)) return;
        if (!checkConcrete(helper, "chem.ducrete", 150, 100L, 4, "ingot_ferrouranium", 1, "ducrete_smooth", 8)) return;
        ChemicalPlantRecipe liquid = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.liquidconk");
        if (liquid == null || liquid.duration() != 100 || liquid.power() != 100L || liquid.pool() != null
                || liquid.itemInputCount() != 3 || liquid.itemInput(0).count() != 1
                || !liquid.itemInput(0).ingredient().test(new ItemStack(registryItem("powder_cement")))
                || liquid.itemInput(1).count() != 8 || liquid.itemInput(2).count() != 8
                || liquid.itemOutputCount() != 0 || liquid.fluidOutputCount() != 1
                || liquid.fluidOutput(0).fluid() != HbmFluids.CONCRETE || liquid.fluidOutput(0).amount() != 16_000) {
            helper.fail("chem.liquidconk does not carry the original inputs/output");
            return;
        }
        if (!checkFluid(helper, liquid, 0, "WATER", 2000)) return;
        ChemicalPlantRecipe c4 = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.c4");
        if (c4 == null || c4.duration() != 100 || c4.power() != 1000L || c4.pool() != null
                || c4.itemInputCount() != 1 || c4.itemInput(0).count() != 1
                || !c4.itemInput(0).ingredient().test(new ItemStack(registryItem("niter")))
                || c4.itemOutputCount() != 1 || !c4.itemOutput(0).stack().is(registryItem("ingot_c4"))
                || c4.itemOutput(0).stack().getCount() != 4) {
            helper.fail("chem.c4 does not carry the original inputs/output");
            return;
        }
        if (c4.fluidInput(0).fluid() != HbmFluids.UNSATURATEDS || c4.fluidInput(0).amount() != 500
                || c4.fluidInput(0).pressure() != 1) {
            helper.fail("chem.c4 UNSATURATEDS is not 500 mB at the 528 default pressure 1");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "chemblk1")
    public static void ticTarAndFuelRecipesKeepOriginalValues(GameTestHelper helper) {
        ChemicalPlantRecipe ticl4 = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.ticl4");
        if (ticl4 == null || ticl4.duration() != 60 || ticl4.power() != 500L || ticl4.pool() != null
                || ticl4.itemInputCount() != 2 || ticl4.itemInput(0).count() != 4
                || !ticl4.itemInput(0).ingredient().test(new ItemStack(registryItem("chunk_ilmenite")))
                || ticl4.itemInput(1).count() != 1
                || !ticl4.itemInput(1).ingredient().test(new ItemStack(registryItem("coke_coal")))
                || !ticl4.itemInput(1).ingredient().test(new ItemStack(registryItem("coke_petroleum")))
                || ticl4.itemOutputCount() != 0 || ticl4.fluidOutputCount() != 1
                || ticl4.fluidOutput(0).fluid() != HbmFluids.fromName("TITANIUM_TETRACHLORIDE")
                || ticl4.fluidOutput(0).amount() != 4000) {
            helper.fail("chem.ticl4 does not carry the original inputs/output");
            return;
        }
        if (!checkFluid(helper, ticl4, 0, "CHLORINE", 500)) return;
        ChemicalPlantRecipe tarsand = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.tarsand");
        if (tarsand == null || tarsand.duration() != 200 || tarsand.power() != 100L || tarsand.pool() != null
                || tarsand.itemInputCount() != 2 || tarsand.itemInput(0).count() != 16
                || !tarsand.itemInput(0).ingredient().test(new ItemStack(registryItem("ore_oil_sand")))
                || tarsand.itemInput(1).count() != 1
                || !tarsand.itemInput(1).ingredient().test(new ItemStack(registryItem("oil_tar_wood")))
                || !tarsand.itemInput(1).ingredient().test(new ItemStack(registryItem("oil_tar")))
                || tarsand.itemInput(1).ingredient().test(new ItemStack(registryItem("oil_tar_wax")))
                || tarsand.itemOutputCount() != 1 || !tarsand.itemOutput(0).stack().is(Items.SAND)
                || tarsand.itemOutput(0).stack().getCount() != 16
                || tarsand.fluidOutputCount() != 1 || tarsand.fluidOutput(0).fluid() != HbmFluids.BITUMEN
                || tarsand.fluidOutput(0).amount() != 1000) {
            helper.fail("chem.tarsand does not carry the original inputs/output");
            return;
        }
        ChemicalPlantRecipe tel = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.tel");
        if (tel == null || tel.duration() != 40 || tel.power() != 100L || tel.pool() != null
                || tel.itemInputCount() != 2 || tel.itemInput(0).count() != 1
                || !tel.itemInput(0).ingredient().test(new ItemStack(registryItem("oil_tar_crack")))
                || tel.itemInput(1).count() != 1
                || !tel.itemInput(1).ingredient().test(new ItemStack(registryItem("powder_lead")))
                || tel.itemOutputCount() != 1
                || !tel.itemOutput(0).stack().is(registryItem("fuel_additive_antiknock"))
                || tel.itemOutput(0).stack().getCount() != 1) {
            helper.fail("chem.tel does not carry the original inputs/output");
            return;
        }
        if (!checkFluid(helper, tel, 0, "PETROLEUM", 100) || !checkFluid(helper, tel, 1, "STEAM", 1000)) return;
        ChemicalPlantRecipe deicer = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.deicer");
        if (deicer == null || deicer.duration() != 40 || deicer.power() != 100L || deicer.pool() != null
                || deicer.itemInputCount() != 0 || deicer.itemOutputCount() != 1
                || !deicer.itemOutput(0).stack().is(registryItem("fuel_additive_deicer"))
                || deicer.itemOutput(0).stack().getCount() != 1) {
            helper.fail("chem.deicer does not carry the original output");
            return;
        }
        if (!checkFluid(helper, deicer, 0, "GAS", 100) || !checkFluid(helper, deicer, 1, "HYDROGEN", 50)) return;
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "chemblk1")
    public static void methAndBacteriaRecipesKeepOriginalValues(GameTestHelper helper) {
        ChemicalPlantRecipe meth = ChemicalPlantRecipes.byName(helper.getLevel(), "chem.meth");
        if (meth == null || meth.duration() != 60 || meth.power() != 300L || meth.pool() != null
                || meth.itemInputCount() != 2 || meth.itemInput(0).count() != 1
                || !meth.itemInput(0).ingredient().test(new ItemStack(Items.WHEAT))
                || meth.itemInput(1).count() != 2
                || !meth.itemInput(1).ingredient().test(new ItemStack(Items.COCOA_BEANS))
                || meth.itemOutputCount() != 1 || !meth.itemOutput(0).stack().is(registryItem("chocolate"))
                || meth.itemOutput(0).stack().getCount() != 4) {
            helper.fail("chem.meth does not carry the original inputs/output");
            return;
        }
        if (!checkFluid(helper, meth, 0, "LUBRICANT", 400) || !checkFluid(helper, meth, 1, "PEROXIDE", 500)) return;
        if (!checkBacteriaRecipe(helper, "chem.agar", 100, 250L, new String[]{"minecraft:sugar", "hbm:powder_sawdust"},
                new int[]{1, 1}, "SALIENT", 1000, "bacteria_agar", 1)) return;
        if (!checkBacteriaRecipe(helper, "chem.anthraxrecycling", 100, 250L, new String[]{"hbm:bacteria_anthrax_dead"},
                new int[]{4}, "SALIENT", 250, "bacteria_agar", 1)) return;
        if (!checkBacteriaRecipe(helper, "chem.growinertanthrax", 600, 500L,
                new String[]{"hbm:bacteria_anthrax_inert", "hbm:bacteria_agar"}, new int[]{1, 1},
                "WATER", 4000, "bacteria_anthrax_inert", 2)) return;
        if (!checkBacteriaRecipe(helper, "chem.growmutatedanthrax", 600, 500L,
                new String[]{"hbm:bacteria_anthrax_mutated", "hbm:bacteria_agar"}, new int[]{1, 1},
                "WATER", 4000, "bacteria_anthrax_mutated", 2)) return;
        if (ChemicalPlantRecipes.byName(helper.getLevel(), "chem.mutateanthrax") != null
                || ChemicalPlantRecipes.byId(helper.getLevel(), "hbm:chemical_plant/chem_mutateanthrax") != null) {
            helper.fail("chem.mutateanthrax must stay absent (weighted ChanceOutputMulti)");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "chemblk1")
    public static void elsewhereRecipesUnblocked(GameTestHelper helper) {
        if (MixerRecipes.all(helper.getLevel()).size() != 48) {
            helper.fail("Expected 48 mixer recipes, got " + MixerRecipes.all(helper.getLevel()).size());
            return;
        }
        if (!checkLeaded(helper, "petroil_leaded", "PETROIL_LEADED", "PETROIL")) return;
        if (!checkLeaded(helper, "gasoline_leaded", "GASOLINE_LEADED", "GASOLINE")) return;
        if (!checkLeaded(helper, "coalgas_leaded", "COALGAS_LEADED", "COALGAS")) return;
        MixerRecipe bitumen = mixerRecipe(helper, "bitumen");
        if (bitumen == null || bitumen.solidInput() == null
                || !bitumen.solidInput().test(new ItemStack(registryItem("oil_tar_coal")))
                || !bitumen.solidInput().test(new ItemStack(registryItem("oil_tar")))
                || bitumen.solidInput().test(new ItemStack(registryItem("oil_tar_wax")))) {
            helper.fail("Mixer bitumen does not accept the full ANY_TAR group");
            return;
        }
        ItemStack[] slag = ShredderRecipes.getOutputs(helper.getLevel(), new ItemStack(registryItem("block_slag")));
        if (slag == null || slag.length != 1 || !slag[0].is(registryItem("powder_cement")) || slag[0].getCount() != 4) {
            helper.fail("Shredder block_slag -> 4 powder_cement is missing");
            return;
        }
        ItemStack[] rare = ShredderRecipes.getOutputs(helper.getLevel(), new ItemStack(registryItem("chunk_rare")));
        if (rare == null || rare.length != 1 || !rare[0].is(registryItem("powder_desh_mix")) || rare[0].getCount() != 1) {
            helper.fail("Shredder chunk_rare -> powder_desh_mix is missing");
            return;
        }
        if (!checkSolidifier(helper, "crackoil_to_oil_tar_crack", "CRACKOIL", 200, "oil_tar_crack")) return;
        if (!checkSolidifier(helper, "coaloil_to_oil_tar_coal", "COALOIL", 200, "oil_tar_coal")) return;
        if (!checkSolidifier(helper, "woodoil_to_oil_tar_wood", "WOODOIL", 1000, "oil_tar_wood")) return;
        if (!checkSolidifier(helper, "lubricant_to_oil_tar_paraffin", "LUBRICANT", 100, "oil_tar_paraffin")) return;
        if (!checkSolidifier(helper, "heavyoil_to_oil_tar", "HEAVYOIL", 150, "oil_tar")) return;
        PyroOvenRecipe soot = (PyroOvenRecipe) helper.getLevel().getRecipeManager()
                .byKey(id("pyro_oven/soot_from_tar")).filter(recipe -> recipe instanceof PyroOvenRecipe).orElse(null);
        if (soot == null || !soot.hasInputItem() || soot.inputItemCount() != 4
                || !soot.inputItem().test(new ItemStack(registryItem("oil_tar_crack")))
                || soot.inputItem().test(new ItemStack(registryItem("oil_tar_wax")))) {
            helper.fail("Pyro soot_from_tar does not accept the full ANY_TAR group");
            return;
        }
        helper.succeed();
    }

    private static boolean checkConcrete(GameTestHelper helper, String name, int duration, long power, int cementCount,
                                         String secondItem, int secondCount, String outputId, int outputCount) {
        ChemicalPlantRecipe recipe = ChemicalPlantRecipes.byName(helper.getLevel(), name);
        if (recipe == null || recipe.duration() != duration || recipe.power() != power || recipe.pool() != null
                || recipe.itemInputCount() != 3 || recipe.itemInput(0).count() != cementCount
                || !recipe.itemInput(0).ingredient().test(new ItemStack(registryItem("powder_cement")))
                || recipe.itemInput(1).count() != (secondItem == null ? 8 : secondCount)
                || recipe.itemInput(2).count() != 8 || recipe.itemInput(2).ingredient().test(new ItemStack(Items.GRAVEL))
                || recipe.fluidInputCount() != 1 || recipe.itemOutputCount() != 1
                || !recipe.itemOutput(0).stack().is(registryItem(outputId))
                || recipe.itemOutput(0).stack().getCount() != outputCount) {
            helper.fail(name + " does not carry the original inputs/output");
            return false;
        }
        if (secondItem == null) {
            if (!recipe.itemInput(1).ingredient().test(new ItemStack(Items.GRAVEL))) {
                helper.fail(name + " second input is not gravel x8");
                return false;
            }
        } else if (!recipe.itemInput(1).ingredient().test(new ItemStack(registryItem(secondItem)))) {
            helper.fail(name + " second input is not " + secondItem);
            return false;
        }
        return checkFluid(helper, recipe, 0, "WATER", 2000);
    }

    private static boolean checkBacteriaRecipe(GameTestHelper helper, String name, int duration, long power,
                                               String[] inputs, int[] counts, String fluid, int amount,
                                               String outputId, int outputCount) {
        ChemicalPlantRecipe recipe = ChemicalPlantRecipes.byName(helper.getLevel(), name);
        if (recipe == null || recipe.duration() != duration || recipe.power() != power || recipe.pool() != null
                || recipe.itemInputCount() != inputs.length || recipe.itemOutputCount() != 1
                || !recipe.itemOutput(0).stack().is(registryItem(outputId.substring(outputId.indexOf(':') + 1)))
                || recipe.itemOutput(0).stack().getCount() != outputCount) {
            helper.fail(name + " does not carry the original header/output");
            return false;
        }
        for (int i = 0; i < inputs.length; i++) {
            String itemId = inputs[i].contains(":") ? inputs[i] : "hbm:" + inputs[i];
            Item expected = BuiltInRegistries.ITEM.get(new ResourceLocation(itemId));
            if (recipe.itemInput(i).count() != counts[i]
                    || !recipe.itemInput(i).ingredient().test(new ItemStack(expected))) {
                helper.fail(name + " input " + i + " is not " + counts[i] + "x " + itemId);
                return false;
            }
        }
        return checkFluid(helper, recipe, 0, fluid, amount);
    }

    private static boolean checkLeaded(GameTestHelper helper, String id, String output, String input) {
        MixerRecipe recipe = mixerRecipe(helper, id);
        if (recipe == null || recipe.outputFluid() != HbmFluids.fromName(output) || recipe.outputAmount() != 12_000
                || recipe.duration() != 40 || recipe.input1() == null
                || recipe.input1().fluid() != HbmFluids.fromName(input) || recipe.input1().amount() != 10_000
                || recipe.solidInput() == null || recipe.solidCount() != 1
                || !recipe.solidInput().test(new ItemStack(registryItem("fuel_additive_antiknock")))) {
            helper.fail("Mixer leaded recipe " + id + " does not keep its original values");
            return false;
        }
        return true;
    }

    private static MixerRecipe mixerRecipe(GameTestHelper helper, String path) {
        String wanted = "hbm:mixer/" + path;
        return MixerRecipes.all(helper.getLevel()).stream()
                .filter(recipe -> recipe.getId().toString().equals(wanted)).findFirst().orElse(null);
    }

    private static boolean checkSolidifier(GameTestHelper helper, String path, String fluid, int amount, String output) {
        SolidificationRecipe recipe = (SolidificationRecipe) helper.getLevel().getRecipeManager()
                .byKey(id("solidifier/" + path)).filter(candidate -> candidate instanceof SolidificationRecipe).orElse(null);
        if (recipe == null || recipe.input() != HbmFluids.fromName(fluid) || recipe.amount() != amount
                || !recipe.output().is(registryItem(output)) || recipe.output().getCount() != 1) {
            helper.fail("Solidifier recipe " + path + " does not keep its original values");
            return false;
        }
        return true;
    }

    private static boolean checkModel(GameTestHelper helper, String id, String texture) throws IOException {
        if (!isPng("/assets/hbm/textures/item/" + texture + ".png")) {
            helper.fail("Missing texture " + texture + " for " + id);
            return false;
        }
        String model = readText("/assets/hbm/models/item/" + id + ".json");
        if (model == null || !model.contains("\"layer0\": \"hbm:item/" + texture + "\"")) {
            helper.fail("Wrong item model for " + id);
            return false;
        }
        return true;
    }

    private static boolean checkTar(GameTestHelper helper, TarType type, String id, int meta) {
        if (!type.id().equals(id) || type.meta() != meta || !type.texture().equals(id)
                || !type.langName().equals(type.name().toLowerCase(java.util.Locale.ROOT))) {
            helper.fail("Tar mapping changed for " + id);
            return false;
        }
        return true;
    }

    private static boolean checkBacteria(GameTestHelper helper, BacteriaType type, String id, int meta) {
        if (!type.id().equals(id) || type.meta() != meta || !type.texture().equals(id)) {
            helper.fail("Bacteria mapping changed for " + id);
            return false;
        }
        return true;
    }

    private static boolean checkChunk(GameTestHelper helper, ChunkType type, String id, int meta) {
        if (!type.id().equals(id) || type.meta() != meta || !type.texture().equals(id)) {
            helper.fail("Chunk mapping changed for " + id);
            return false;
        }
        return true;
    }

    private static boolean checkFuel(GameTestHelper helper, FuelAdditiveType type, String id, int meta) {
        if (!type.id().equals(id) || type.meta() != meta || !type.texture().equals(id)) {
            helper.fail("Fuel additive mapping changed for " + id);
            return false;
        }
        return true;
    }

    private static boolean checkFluid(GameTestHelper helper, ChemicalPlantRecipe recipe, int index, String fluid, int amount) {
        var input = recipe.fluidInput(index);
        if (input.fluid() != HbmFluids.fromName(fluid) || input.amount() != amount || input.pressure() != 0) {
            helper.fail("Wrong fluid input " + index + " for " + recipe.name());
            return false;
        }
        return true;
    }

    private static boolean effectIs(Player player, MobEffect effect, int duration, int amplifier) {
        MobEffectInstance instance = player.getEffect(effect);
        return instance != null && instance.getDuration() == duration && instance.getAmplifier() == amplifier;
    }

    private static Item registryItem(String path) {
        return BuiltInRegistries.ITEM.get(id(path));
    }

    private static boolean isPng(String path) throws IOException {
        byte[] header = new byte[8];
        try (InputStream in = ChemBlkGameTests.class.getResourceAsStream(path)) {
            if (in == null || in.read(header) != 8) return false;
        }
        return Arrays.equals(header, new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
    }

    private static String readText(String path) throws IOException {
        try (InputStream in = ChemBlkGameTests.class.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, new ResourceLocation("forge", path));
    }
}
