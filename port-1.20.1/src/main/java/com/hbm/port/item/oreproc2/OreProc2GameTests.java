package com.hbm.port.item.oreproc2;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.item.chemblk.ChunkType;
import com.hbm.port.machine.anvil.AnvilRecipes;
import com.hbm.port.machine.centrifuge.CentrifugeRecipes;
import com.hbm.port.machine.centrifuge.CentrifugeRegistration;
import com.hbm.port.machine.cyclotron.CyclotronRecipes;
import com.hbm.port.machine.cyclotron.PurexRecipe;
import com.hbm.port.machine.cyclotron.PurexRecipes;
import com.hbm.port.machine.epresschamber.ExposureChamberRecipes;
import com.hbm.port.machine.fusion.FusionForgeRecipes;
import com.hbm.port.machine.oreproc.CrystallizerRecipe;
import com.hbm.port.machine.oreproc.OreProcRegistration;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Oreproc2 batch: the chunk variants, the new plain items, the centrifuge ore/crystal and
 * crystallizer ore-to-crystal tables, the unblocked PUREX/plasma/exposure/anvil rows and the
 * rows that stay skipped (cyclotron phosphorus, PUREX naquadria, ore blocks the ore slices
 * keep out, the scrap-plastic/chemical-dye/sword crystallizer families).
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class OreProc2GameTests {

    @GameTest(template = "empty", batch = "oreproc2")
    public static void chunkVariantsKeepOriginalIdsTagsAndAssets(GameTestHelper helper) {
        String[][] expected = {
                {"RARE", "chunk_rare"}, {"MALACHITE", "chunk_malachite"}, {"CRYOLITE", "chunk_cryolite"},
                {"MOONSTONE", "chunk_moonstone"}, {"ILMENITE", "chunk_ilmenite"}};
        for (int i = 0; i < expected.length; i++) {
            String[] row = expected[i];
            ChunkType type = ChunkType.valueOf(row[0]);
            Item item = registryItem(row[1]);
            if (item == Items.AIR || !type.id().equals(row[1]) || type.meta() != i) {
                helper.fail("Missing chunk variant " + row[1]);
                return;
            }
            if (!item.getDescriptionId().equals("item.hbm." + row[1])) {
                helper.fail("Chunk variant " + row[1] + " lost its original lang key");
                return;
            }
            if (!isPng("/assets/hbm/textures/item/" + row[1] + ".png")
                    || readText("/assets/hbm/models/item/" + row[1] + ".json") == null) {
                helper.fail("Chunk variant " + row[1] + " is missing its model or texture");
                return;
            }
        }
        if (registryItem("chunk_ore") != Items.AIR || OreProc2Registration.ids().contains("chunk_rare")) {
            helper.fail("A meta chunk_ore item was invented or a chunk variant re-registered");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "oreproc2")
    public static void newItemsKeepOriginalIdsStacksRaritiesAndAssets(GameTestHelper helper) {
        Object[][] expected = {
                {"ingot_euphemium", 64, Rarity.EPIC}, {"nugget_euphemium", 64, Rarity.EPIC},
                {"ingot_schraranium", 64, Rarity.COMMON}, {"ingot_u238m2", 64, Rarity.COMMON},
                {"schrabidium_hammer", 1, Rarity.COMMON}, {"nuclear_waste_vitrified", 64, Rarity.COMMON},
                {"ash_fullerene", 64, Rarity.COMMON}};
        if (OreProc2Registration.ids().size() != 7) {
            helper.fail("Expected 7 oreproc2 items, got " + OreProc2Registration.ids().size());
            return;
        }
        for (Object[] row : expected) {
            String id = (String) row[0];
            Item item = registryItem(id);
            if (item == Items.AIR || item != OreProc2Registration.item(id)) {
                helper.fail("Missing oreproc2 item " + id);
                return;
            }
            ItemStack stack = new ItemStack(item);
            if (stack.getMaxStackSize() != (Integer) row[1] || stack.getRarity() != (Rarity) row[2]) {
                helper.fail("Wrong stack size or rarity for " + id);
                return;
            }
            if (!item.getDescriptionId().equals("item.hbm." + id)) {
                helper.fail("Item " + id + " lost its original lang key");
                return;
            }
            if (!isPng("/assets/hbm/textures/item/" + id + ".png")
                    || readText("/assets/hbm/models/item/" + id + ".json") == null) {
                helper.fail("Item " + id + " is missing its model or texture");
                return;
            }
        }
        if (OreProc2Registration.creativeItems().size() != 5
                || OreProc2Registration.creativeItems().contains(registryItem("ingot_u238m2"))
                || OreProc2Registration.creativeItems().contains(registryItem("schrabidium_hammer"))) {
            helper.fail("Creative entries do not follow the original tabs (u238m2 and the hammer sit in none)");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "oreproc2")
    public static void centrifugeOreRecipesMatchOriginal(GameTestHelper helper) {
        if (!checkCentrifuge(helper, stack("chunk_rare"), new Object[]{
                "powder_cobalt_tiny", 2, "powder_boron_tiny", 2, "powder_niobium_tiny", 2, "nugget_zirconium", 3})) return;
        if (!checkCentrifuge(helper, new ItemStack(Items.IRON_ORE), new Object[]{
                "powder_iron", 1, "powder_iron", 1, "powder_iron", 1, "minecraft:gravel", 1})) return;
        if (!checkCentrifuge(helper, stack("ore_titanium"), new Object[]{
                "powder_titanium", 1, "chunk_ilmenite", 2, "powder_iron", 1, "minecraft:gravel", 1})) return;
        if (!checkCentrifuge(helper, stack("ore_aluminium"), new Object[]{
                "chunk_cryolite", 2, "powder_titanium", 1, "powder_iron", 1, "minecraft:gravel", 1})) return;
        if (!checkCentrifuge(helper, stack("block_euphemium_cluster"), new Object[]{
                "nugget_euphemium", 7, "powder_schrabidium", 4, "ingot_starmetal", 2, "nugget_solinium", 2})) return;
        ItemStack[] ash = CentrifugeRecipes.getOutput(helper.getLevel(), stack("ash_coal"));
        if (ash == null || !ash[0].is(item("powder_coal_tiny")) || ash[0].getCount() != 2
                || !ash[1].is(item("powder_boron_tiny")) || ash[1].getCount() != 1
                || !ash[2].is(item("dust_tiny")) || ash[2].getCount() != 6 || !ash[3].isEmpty()) {
            helper.fail("ash_coal centrifuge row does not keep the original three outputs");
            return;
        }
        int total = helper.getLevel().getRecipeManager()
                .getAllRecipesFor(CentrifugeRegistration.CENTRIFUGE_TYPE.get()).size();
        if (total != 152) {
            helper.fail("Centrifuge total is " + total + " instead of 152 (105 + 44 oreproc2 + 3 oreworld1)");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "oreproc2")
    public static void centrifugeCrystalRecipesMatchOriginal(GameTestHelper helper) {
        if (!checkCentrifuge(helper, stack("crystal_aluminium"), new Object[]{
                "chunk_cryolite", 3, "powder_titanium", 1, "powder_iron", 1, "powder_lithium_tiny", 1})) return;
        if (!checkCentrifuge(helper, stack("crystal_schraranium"), new Object[]{
                "nugget_schrabidium", 2, "nugget_schrabidium", 2, "nugget_uranium", 2, "nugget_neptunium", 2})) return;
        if (!checkCentrifuge(helper, stack("crystal_rare"), new Object[]{
                "powder_desh_mix", 1, "powder_desh_mix", 1, "nugget_zirconium", 2, "nugget_zirconium", 2})) return;
        if (!checkCentrifuge(helper, stack("crystal_redstone"), new Object[]{
                "minecraft:redstone", 3, "minecraft:redstone", 3, "minecraft:redstone", 3, "ingot_mercury", 3})) return;
        if (!checkCentrifuge(helper, stack("crystal_phosphorus"), new Object[]{
                "powder_fire", 3, "powder_fire", 3, "ingot_phosphorus", 2, "minecraft:blaze_powder", 2})) return;
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "oreproc2")
    public static void crystallizerOreToCrystalRecipesMatchOriginal(GameTestHelper helper) {
        CrystallizerRecipe coal = crystallizer(helper, "coal_ore_to_crystal_coal");
        if (coal == null || !coal.input().test(new ItemStack(Items.COAL_ORE))
                || !coal.output().is(item("crystal_coal")) || coal.output().getCount() != 1
                || coal.acid() != HbmFluids.PEROXIDE || coal.acidAmount() != 500 || coal.duration() != 600
                || coal.itemAmount() != 1 || Float.compare(coal.productivity(), 0.05F) != 0) {
            helper.fail("coal ore -> crystal_coal does not keep the original values");
            return;
        }
        CrystallizerRecipe uranium = crystallizer(helper, "uranium_ore_to_crystal_uranium");
        if (uranium == null || !uranium.input().test(stack("ore_uranium"))
                || !uranium.output().is(item("crystal_uranium"))
                || uranium.acid() != HbmFluids.SULFURIC_ACID || uranium.acidAmount() != 500
                || uranium.duration() != 600 || Float.compare(uranium.productivity(), 0.05F) != 0) {
            helper.fail("uranium ore -> crystal_uranium does not keep the original values");
            return;
        }
        CrystallizerRecipe schraranium = crystallizer(helper, "schraranium_ingot_to_crystal_schraranium");
        if (schraranium == null || !schraranium.input().test(stack("ingot_schraranium"))
                || !schraranium.output().is(item("crystal_schraranium"))
                || schraranium.acid() != HbmFluids.PEROXIDE || schraranium.duration() != 600) {
            helper.fail("schraranium ingot -> crystal_schraranium does not keep the original values");
            return;
        }
        CrystallizerRecipe schrabidium = crystallizer(helper, "schrabidium_ore_to_crystal_schrabidium");
        if (schrabidium == null || !schrabidium.input().test(stack("ore_schrabidium"))
                || !schrabidium.output().is(item("crystal_schrabidium"))
                || schrabidium.acid() != HbmFluids.SULFURIC_ACID) {
            helper.fail("schrabidium ore -> crystal_schrabidium does not keep the original values");
            return;
        }
        int total = helper.getLevel().getRecipeManager()
                .getAllRecipesFor(OreProcRegistration.CRYSTALLIZER_TYPE.get()).size();
        if (total != 329) {
            helper.fail("Crystallizer total is " + total + " instead of 329 (227 + 56 oreproc2 + 3 oreworld1 + 43 miscitems1)");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "oreproc2")
    public static void crystallizerUtilityRecipesMatchOriginal(GameTestHelper helper) {
        CrystallizerRecipe cement = crystallizer(helper, "powder_calcium_to_powder_cement");
        if (cement == null || !cement.input().test(stack("powder_calcium"))
                || !cement.output().is(item("powder_cement")) || cement.output().getCount() != 8
                || cement.acid() != HbmFluids.REDMUD || cement.acidAmount() != 75 || cement.duration() != 100
                || Float.compare(cement.productivity(), 0.1F) != 0) {
            helper.fail("powder_calcium -> powder_cement does not keep the original values");
            return;
        }
        CrystallizerRecipe moonstone = crystallizer(helper, "moon_turf_to_chunk_moonstone");
        if (moonstone == null || !moonstone.input().test(stack("moon_turf"))
                || !moonstone.output().is(item("chunk_moonstone")) || moonstone.output().getCount() != 1
                || moonstone.acid() != HbmFluids.PEROXIDE || moonstone.acidAmount() != 500
                || moonstone.duration() != 1200 || moonstone.itemAmount() != 16) {
            helper.fail("moon_turf -> chunk_moonstone does not keep the original values");
            return;
        }
        CrystallizerRecipe fullerene = crystallizer(helper, "ash_fullerene_to_ingot_cft");
        if (fullerene == null || !fullerene.input().test(stack("ash_fullerene"))
                || !fullerene.output().is(item("ingot_cft"))
                || fullerene.acid() != HbmFluids.XYLENE || fullerene.acidAmount() != 1000
                || fullerene.duration() != 600 || fullerene.itemAmount() != 4
                || Float.compare(fullerene.productivity(), 0.1F) != 0) {
            helper.fail("ash fullerene -> ingot_cft does not keep the original values");
            return;
        }
        CrystallizerRecipe wax = crystallizer(helper, "oil_tar_crack_to_oil_tar_wax");
        if (wax == null || !wax.input().test(stack("oil_tar_crack"))
                || !wax.output().is(item("oil_tar_wax"))
                || wax.acid() != HbmFluids.CHLORINE || wax.acidAmount() != 100 || wax.duration() != 20) {
            helper.fail("crack tar -> wax does not keep the original values");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "oreproc2")
    public static void purexOreProc2RecipesMatchOriginal(GameTestHelper helper) {
        PurexRecipe hes326 = PurexRecipes.byName(helper.getLevel(), "purex.pwrhes326");
        if (hes326 == null || hes326.duration() != 100 || hes326.power() != 2_500L
                || !"autoswitch.pwr".equals(hes326.autoSwitch()) || !"purex.recycle".equals(hes326.nameWrapper())
                || !hes326.itemInput(0).ingredient().test(stack("pwr_fuel_depleted_hes326"))
                || hes326.fluidInput(0).fluid() != HbmFluids.KEROSENE || hes326.fluidInput(0).amount() != 500
                || hes326.fluidInput(1).fluid() != HbmFluids.NITRIC_ACID || hes326.fluidInput(1).amount() != 250
                || hes326.itemOutputCount() != 4 || !hes326.itemOutput(0).stack().is(item("nugget_solinium"))
                || hes326.itemOutput(0).stack().getCount() != 3
                || !hes326.itemOutput(2).stack().is(item("nugget_euphemium"))
                || hes326.itemOutput(2).stack().getCount() != 1
                || !hes326.itemOutput(3).stack().is(item("nuclear_waste_tiny"))
                || hes326.itemOutput(3).stack().getCount() != 6) {
            helper.fail("purex.pwrhes326 does not keep the original values");
            return;
        }
        PurexRecipe watzschrab = PurexRecipes.byName(helper.getLevel(), "purex.watzschrab");
        if (watzschrab == null || watzschrab.duration() != 60 || watzschrab.power() != 10_000L
                || !"autoswitch.watz".equals(watzschrab.autoSwitch())
                || !watzschrab.itemInput(0).ingredient().test(stack("watz_pellet_depleted_schrabidium"))
                || watzschrab.fluidOutput(0).fluid() != HbmFluids.WATZ || watzschrab.fluidOutput(0).amount() != 1_000
                || watzschrab.itemOutput(0).stack().getCount() != 15
                || !watzschrab.itemOutput(1).stack().is(item("nugget_euphemium"))
                || watzschrab.itemOutput(1).stack().getCount() != 3) {
            helper.fail("purex.watzschrab does not keep the original values");
            return;
        }
        PurexRecipe vitliquid = PurexRecipes.byName(helper.getLevel(), "purex.vitliquid");
        if (vitliquid == null || vitliquid.duration() != 100 || vitliquid.power() != 1_000L
                || vitliquid.autoSwitch() != null || vitliquid.nameWrapper() != null
                || !vitliquid.itemInput(0).ingredient().test(stack("sand_mix_lead"))
                || vitliquid.fluidInput(0).fluid() != HbmFluids.WASTEFLUID || vitliquid.fluidInput(0).amount() != 1_000
                || !vitliquid.itemOutput(0).stack().is(item("nuclear_waste_vitrified"))) {
            helper.fail("purex.vitliquid does not keep the original values");
            return;
        }
        PurexRecipe vitsolid = PurexRecipes.byName(helper.getLevel(), "purex.vitsolid");
        if (vitsolid == null || vitsolid.duration() != 300 || vitsolid.power() != 1_000L
                || vitsolid.fluidInputCount() != 0 || vitsolid.itemInputCount() != 2
                || !vitsolid.itemInput(1).ingredient().test(stack("nuclear_waste"))
                || vitsolid.itemInput(1).count() != 4
                || !vitsolid.itemOutput(0).stack().is(item("nuclear_waste_vitrified"))
                || vitsolid.itemOutput(0).stack().getCount() != 4) {
            helper.fail("purex.vitsolid does not keep the original values");
            return;
        }
        PurexRecipe schraranium = PurexRecipes.byName(helper.getLevel(), "purex.schraranium");
        if (schraranium == null || schraranium.duration() != 200 || schraranium.power() != 1_000L
                || !"purex.schrab".equals(schraranium.nameWrapper())
                || !schraranium.itemInput(0).ingredient().test(stack("ingot_schraranium"))
                || schraranium.fluidInput(0).amount() != 2_000 || schraranium.fluidInput(1).amount() != 1_000
                || !schraranium.itemOutput(0).stack().is(item("nugget_schrabidium"))
                || schraranium.itemOutput(0).stack().getCount() != 3
                || !schraranium.itemOutput(2).stack().is(item("nugget_neptunium"))) {
            helper.fail("purex.schraranium does not keep the original values");
            return;
        }
        if (PurexRecipes.all(helper.getLevel()).size() != 50 || PurexRecipes.SKIPPED_NAMES.size() != 2
                || PurexRecipes.group(helper.getLevel(), "autoswitch.pwr").size() != 15
                || PurexRecipes.group(helper.getLevel(), "autoswitch.watz").size() != 10) {
            helper.fail("PUREX totals are not 50 loaded / 2 skipped / 15 PWR / 10 watz");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "oreproc2")
    public static void plasmaOreProc2RecipesMatchOriginal(GameTestHelper helper) {
        FusionForgeRecipes.Recipe plate = FusionForgeRecipes.byName("plsm.plateeuphemium");
        if (plate == null || plate.ignitionTemp() != 1_000_000L || plate.duration() != 600 || plate.power() != 10_000_000L
                || !plate.output().is(item("plate_euphemium")) || plate.output().getCount() != 4
                || plate.inputs().size() != 5 || !plate.inputs().get(0).stack().is(item("ingot_euphemium"))
                || plate.inputs().get(0).count() != 4 || !plate.inputs().get(1).stack().is(item("powder_astatine"))
                || plate.inputs().get(1).count() != 3 || !plate.inputs().get(2).stack().is(item("powder_bismuth"))
                || !plate.inputs().get(3).stack().is(item("gem_volcanic"))
                || !plate.inputs().get(4).stack().is(item("ingot_osmiridium")) || plate.hasFluidInput()) {
            helper.fail("plsm.plateeuphemium does not keep the original values");
            return;
        }
        FusionForgeRecipes.Recipe hammer = FusionForgeRecipes.byName("plsm.schrabhammer");
        if (hammer == null || hammer.ignitionTemp() != 25_000_000L || hammer.duration() != 6_000
                || hammer.power() != 10_000_000L || !hammer.output().is(item("schrabidium_hammer"))
                || hammer.inputs().size() != 12 || !hammer.inputs().get(0).stack().is(item("block_schrabidium"))
                || hammer.inputs().get(0).count() != 35 || !hammer.inputs().get(3).stack().is(item("coin_ufo"))
                || !hammer.inputs().get(11).stack().is(item("fragment_meteorite"))
                || hammer.inputs().get(11).count() != 64) {
            helper.fail("plsm.schrabhammer does not keep the original values");
            return;
        }
        FusionForgeRecipes.Recipe fensusan = FusionForgeRecipes.byName("ass.fensusan");
        if (fensusan == null || fensusan.ignitionTemp() != 50_000_000L || fensusan.duration() != 6_000
                || fensusan.power() != 50_000_000L || !fensusan.output().is(item("machine_battery_redd"))
                || fensusan.inputs().size() != 12
                || !fensusan.inputs().get(1).stack().is(item("battery_pack_battery_quantum"))
                || !fensusan.inputs().get(9).stack().is(item("ingot_u238m2"))
                || fensusan.inputs().get(9).count() != 1
                || !fensusan.inputs().get(11).stack().is(item("ingot_cft"))) {
            helper.fail("ass.fensusan does not keep the original values");
            return;
        }
        if (FusionForgeRecipes.all().size() != 51
                || FusionForgeRecipes.inGroup(FusionForgeRecipes.GROUP_PLATES).size() != 11) {
            helper.fail("Plasma totals are not 51 with an 11-recipe weld group");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "oreproc2")
    public static void chunkObtainingExposureAndAnvilMatchOriginal(GameTestHelper helper) {
        Recipe<?> rareSmelt = helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation(HbmPort.MOD_ID, "chunk_rare_from_ore_meteor_rareearth")).orElse(null);
        if (!(rareSmelt instanceof SmeltingRecipe smelting) || Float.compare(smelting.getExperience(), 10.0F) != 0
                || smelting.getCookingTime() != 200
                || !smelting.getResultItem(helper.getLevel().registryAccess()).is(item("chunk_rare"))
                || smelting.getResultItem(helper.getLevel().registryAccess()).getCount() != 16
                || !smelting.getIngredients().get(0).test(stack("ore_meteor_rareearth"))) {
            helper.fail("ore_meteor_rareearth smelting does not keep the original values");
            return;
        }
        Recipe<?> euphSmelt = helper.getLevel().getRecipeManager()
                .byKey(new ResourceLocation(HbmPort.MOD_ID, "ingot_euphemium_from_smelting")).orElse(null);
        if (!(euphSmelt instanceof SmeltingRecipe euph) || Float.compare(euph.getExperience(), 10.0F) != 0
                || !euph.getResultItem(helper.getLevel().registryAccess()).is(item("ingot_euphemium"))) {
            helper.fail("powder_euphemium smelting does not keep the original values");
            return;
        }
        if (ExposureChamberRecipes.recipeCount() != 4) {
            helper.fail("Exposure chamber does not have the four original recipes");
            return;
        }
        ExposureChamberRecipes.Recipe schraranium = ExposureChamberRecipes.getRecipe(
                stack("particle_higgs"), stack("ingot_uranium"));
        if (schraranium == null
                || !ExposureChamberRecipes.output(schraranium).is(item("ingot_schraranium"))) {
            helper.fail("particle_higgs + uranium ingot does not produce ingot_schraranium");
            return;
        }
        ExposureChamberRecipes.Recipe euphemium = ExposureChamberRecipes.getRecipe(
                stack("particle_dark"), stack("ingot_plutonium"));
        if (euphemium == null
                || !ExposureChamberRecipes.output(euphemium).is(item("ingot_euphemium"))) {
            helper.fail("particle_dark + plutonium ingot does not produce ingot_euphemium");
            return;
        }
        AnvilRecipes.AnvilConstructionRecipe chunkRecipe = null;
        for (AnvilRecipes.AnvilConstructionRecipe recipe : AnvilRecipes.getConstruction()) {
            if (!recipe.input.isEmpty() && recipe.input.size() == 1
                    && recipe.input.get(0).matches(stack("chunk_rare"))) {
                chunkRecipe = recipe;
                break;
            }
        }
        if (chunkRecipe == null || chunkRecipe.tierLower != 2 || chunkRecipe.output.size() != 8
                || !chunkRecipe.output.get(0).stack.is(item("fragment_boron"))
                || Float.compare(chunkRecipe.output.get(0).chance, 1.0F) != 0
                || Float.compare(chunkRecipe.output.get(1).chance, 0.5F) != 0
                || !chunkRecipe.output.get(2).stack.is(item("fragment_lanthanium"))
                || Float.compare(chunkRecipe.output.get(2).chance, 0.1F) != 0
                || Float.compare(chunkRecipe.output.get(7).chance, 0.5F) != 0) {
            helper.fail("Anvil chunk_rare recycling does not keep the original values");
            return;
        }
        if (AnvilRecipes.getConstruction().size() != 161) {
            helper.fail("Anvil construction total is not 161");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "oreproc2")
    public static void stillSkippedRowsStayAbsent(GameTestHelper helper) {
        // Cyclotron phosphorus targets: the original ore-dict name dustPhosphorus has no
        // HBM item (P_WHITE.dust is never assigned; P_RED.dust is powder_fire under
        // dustRedPhosphorus), so both rows stay skipped with that reason.
        if (CyclotronRecipes.portedCount() != 40 || CyclotronRecipes.skippedCount() != 2
                || CyclotronRecipes.skippedReasons().getOrDefault("dustPhosphorus", 0) != 2
                || registryItem("powder_phosphorus") != Items.AIR) {
            helper.fail("Cyclotron phosphorus rows changed unexpectedly");
            return;
        }
        // PUREX naquadria rows: conditional on the external nuggetNaquadria ore-dict entry
        // in the original; HBM defines no naquadria item.
        if (PurexRecipes.byName(helper.getLevel(), "purex.watznaqadah") != null
                || PurexRecipes.byName(helper.getLevel(), "purex.watznaqadria") != null
                || !PurexRecipes.SKIPPED_NAMES.equals(java.util.List.of("purex.watznaqadah", "purex.watznaqadria"))) {
            helper.fail("PUREX naquadria rows are not the two remaining skips");
            return;
        }
        // The four ore blocks the ore slices previously kept out are now registered by the
        // oreworld1 slice and their centrifuge rows are loaded, so the skip list has no ore rows.
        for (String block : new String[]{"ore_tikite", "ore_nether_fire", "ore_rare", "ore_gneiss_rare"}) {
            if (registryItem(block) == Items.AIR) {
                helper.fail("Ore-world ore block is not registered: " + block);
                return;
            }
        }
        for (String recipe : new String[]{"centrifuge_ore_tikite", "centrifuge_rareearth_ore",
                "centrifuge_ore_nether_fire"}) {
            if (helper.getLevel().getRecipeManager()
                    .byKey(new ResourceLocation(HbmPort.MOD_ID, recipe)).isEmpty()) {
                helper.fail("New ore centrifuge recipe is missing: " + recipe);
                return;
            }
        }
        // Miscitems1 loaded the scrap plastic, chemical dye and meteorite sword families.
        for (String presentRecipe : new String[]{
                "crystallizer/meteorite_sword_treated_to_meteorite_sword_etched",
                "crystallizer/scrap_plastic_board_blank_to_circuit_star_piece_board_blank",
                "crystallizer/chemical_dye_black_from_coal_woodoil"}) {
            if (helper.getLevel().getRecipeManager()
                    .byKey(new ResourceLocation(HbmPort.MOD_ID, presentRecipe)).isEmpty()) {
                helper.fail("Miscitems1 crystallizer recipe is missing: " + presentRecipe);
                return;
            }
        }
        helper.succeed();
    }

    /// HELPERS ///

    private static boolean checkCentrifuge(GameTestHelper helper, ItemStack input, Object[] expected) {
        ItemStack[] outputs = CentrifugeRecipes.getOutput(helper.getLevel(), input);
        if (outputs == null) {
            helper.fail("No centrifuge recipe for " + input);
            return false;
        }
        for (int i = 0; i < 4; i++) {
            String id = (String) expected[i * 2];
            Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(id.contains(":") ? id : HbmPort.MOD_ID + ":" + id));
            int count = (Integer) expected[i * 2 + 1];
            if (!outputs[i].is(item) || outputs[i].getCount() != count) {
                helper.fail("Wrong centrifuge output " + i + " for " + input + ": " + outputs[i]);
                return false;
            }
        }
        return true;
    }

    @Nullable
    private static CrystallizerRecipe crystallizer(GameTestHelper helper, String path) {
        return helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, "crystallizer/" + path))
                .filter(CrystallizerRecipe.class::isInstance).map(CrystallizerRecipe.class::cast).orElse(null);
    }

    private static Item registryItem(String path) {
        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, path));
        return item;
    }

    private static Item item(String path) { return registryItem(path); }

    private static ItemStack stack(String path) { return new ItemStack(registryItem(path)); }

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, new ResourceLocation("forge", path));
    }

    private static boolean isPng(String path) {
        byte[] header = new byte[8];
        try (InputStream in = OreProc2GameTests.class.getResourceAsStream(path)) {
            if (in == null || in.read(header) != 8) return false;
        } catch (IOException exception) {
            return false;
        }
        return Arrays.equals(header, new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
    }

    @Nullable
    private static String readText(String path) {
        try (InputStream in = OreProc2GameTests.class.getResourceAsStream(path)) {
            return in == null ? null : new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (IOException exception) {
            return null;
        }
    }
}
