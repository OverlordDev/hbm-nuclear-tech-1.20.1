package com.hbm.port.machine.pyrocoker;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.api.fluid.trait.FT_Flammable;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Gaseous;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Liquid;
import com.hbm.port.machine.oil.CrackerEntity;
import com.hbm.port.machine.oil.CrackerRegistration;
import com.hbm.port.machine.oil.CrackingRecipe;
import com.hbm.port.machine.oil.FractionRecipe;
import com.hbm.port.machine.oil.FractionRegistration;
import com.hbm.port.machine.oil.LiquefactionRecipe;
import com.hbm.port.machine.oil.LiquefactorRegistration;
import com.hbm.port.machine.oil.RefineryEntity;
import com.hbm.port.machine.oil.RefineryRecipe;
import com.hbm.port.machine.oil.RefineryRegistration;
import com.hbm.port.machine.oil.SolidificationRecipe;
import com.hbm.port.machine.slopperradiolysis.SlopperRadiolysisRegistration;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Contract tests for the pyrofluids1 slice: the fluid types that were missing when the pyro oven,
 * coker, cracker, fraction tower, refinery, liquefactor and solidifier slices were ported (they
 * are registered in the shared {@code HbmFluids} catalog since the fluid-table slice), and every
 * recipe those slices skipped solely for those fluids. Amounts follow the original registration
 * maths on the port's constructor trait table where a fluid has one, and on the original
 * {@code registerCalculatedFuel} values where it does not (see {@code merge/pyrofluids1/NOTES.md}).
 * The 30 bedrock-ore pyro entries were ported by the later bedrock1 slice (70 loaded, 0 skipped).
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class PyroFluids1GameTests {

    @GameTest(template = "empty", batch = "pyrofluids1")
    public static void pyroFamilyFluidsKeepOriginalIdentity(GameTestHelper helper) {
        if (HbmFluids.all().size() != 157) {
            helper.fail("The fluid catalog has " + HbmFluids.all().size() + " entries instead of 157"); return;
        }
        expectFluid(helper, HbmFluids.HEATINGOIL, 61, 0x211806, true);
        expectFluid(helper, HbmFluids.RECLAIMED, 62, 0x332B22, true);
        expectFluid(helper, HbmFluids.PETROIL, 63, 0x44413D, true);
        expectFluid(helper, HbmFluids.LPG, 65, 0x4747EA, true);
        expectFluid(helper, HbmFluids.BIOFUEL, 67, 0xEEF274, true);
        expectFluid(helper, HbmFluids.COALGAS, 78, 0x445772, true);
        expectFluid(helper, HbmFluids.NAPHTHA_CRACK, 89, 0x595744, true);
        expectFluid(helper, HbmFluids.LIGHTOIL_CRACK, 90, 0x8C7451, true);
        expectFluid(helper, HbmFluids.DIESEL_CRACK, 91, 0xF2EED5, true);
        expectFluid(helper, HbmFluids.SYNGAS, 104, 0x131313, false);
        expectFluid(helper, HbmFluids.HEAVYOIL_VACUUM, 107, 0x131214, true);
        expectFluid(helper, HbmFluids.REFORMATE, 108, 0x835472, true);
        expectFluid(helper, HbmFluids.LIGHTOIL_VACUUM, 109, 0x8C8851, true);
        expectFluid(helper, HbmFluids.SOURGAS, 110, 0xC9BE0D, false);
        expectFluid(helper, HbmFluids.XYLENE, 111, 0x5C4E76, true);
        expectFluid(helper, HbmFluids.HEATINGOIL_VACUUM, 112, 0x211D06, true);
        expectFluid(helper, HbmFluids.DIESEL_REFORM, 113, 0xCDC3C6, true);
        expectFluid(helper, HbmFluids.DIESEL_CRACK_REFORM, 114, 0xCDC3CC, true);
        expectFluid(helper, HbmFluids.KEROSENE_REFORM, 115, 0xFFA5F3, true);
        expectFluid(helper, HbmFluids.REFORMGAS, 116, 0x6362AE, false);
        expectFluid(helper, HbmFluids.FISHOIL, 124, 0x4B4A45, true);
        expectFluid(helper, HbmFluids.SUNFLOWEROIL, 125, 0xCBAD45, true);
        expectFluid(helper, HbmFluids.NAPHTHA_DS, 146, 0x63614E, true);
        expectFluid(helper, HbmFluids.LIGHTOIL_DS, 147, 0x63543E, true);
        expectFluid(helper, HbmFluids.TITANIUM_TETRACHLORIDE, 156, 0xDBF796, true);
        expectFlammable(helper, HbmFluids.HEATINGOIL, 150_000L);
        expectFlammable(helper, HbmFluids.RECLAIMED, 100_000L);
        expectFlammable(helper, HbmFluids.PETROIL, 125_000L);
        expectFlammable(helper, HbmFluids.NAPHTHA_CRACK, 125_000L);
        expectFlammable(helper, HbmFluids.DIESEL_CRACK, 200_000L);
        expectFlammable(helper, HbmFluids.LIGHTOIL_CRACK, 200_000L);
        expectFlammable(helper, HbmFluids.LPG, 200_000L);
        expectFlammable(helper, HbmFluids.BIOFUEL, 150_000L);
        if (!HbmFluids.SOURGAS.isAcid() || HbmFluids.TITANIUM_TETRACHLORIDE.isAcid()) {
            helper.fail("The acid flags differ from the original EnumSymbol table"); return;
        }
        if (!"hbmfluid.heatingoil".equals(HbmFluids.HEATINGOIL.getUnlocalizedName())
                || !"hbmfluid.titanium_tetrachloride".equals(HbmFluids.TITANIUM_TETRACHLORIDE.getUnlocalizedName())) {
            helper.fail("The fluid lang keys differ from the original hbmfluid.* keys"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pyrofluids1")
    public static void pyroOvenSolidFuelTableIsExact(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        expectPyroSF(helper, level, "heatingoil", HbmFluids.HEATINGOIL, 4_800);
        expectPyroSF(helper, level, "heatingoil_vacuum", HbmFluids.HEATINGOIL_VACUUM, 520);
        expectPyroSF(helper, level, "reclaimed", HbmFluids.RECLAIMED, 7_200);
        expectPyroSF(helper, level, "petroil", HbmFluids.PETROIL, 5_700);
        expectPyroSF(helper, level, "naphtha_crack", HbmFluids.NAPHTHA_CRACK, 5_700);
        expectPyroSF(helper, level, "diesel_reform", HbmFluids.DIESEL_REFORM, 520);
        expectPyroSF(helper, level, "diesel_crack", HbmFluids.DIESEL_CRACK, 3_600);
        expectPyroSF(helper, level, "diesel_crack_reform", HbmFluids.DIESEL_CRACK_REFORM, 560);
        expectPyroSF(helper, level, "lightoil_crack", HbmFluids.LIGHTOIL_CRACK, 3_600);
        expectPyroSF(helper, level, "lightoil_vacuum", HbmFluids.LIGHTOIL_VACUUM, 240);
        expectPyroSF(helper, level, "kerosene_reform", HbmFluids.KEROSENE_REFORM, 110);
        expectPyroSF(helper, level, "sourgas", HbmFluids.SOURGAS, 2_800);
        expectPyroSF(helper, level, "reformgas", HbmFluids.REFORMGAS, 68);
        expectPyroSF(helper, level, "lpg", HbmFluids.LPG, 3_600);
        expectPyroSF(helper, level, "biofuel", HbmFluids.BIOFUEL, 4_800);
        expectPyroSF(helper, level, "reformate", HbmFluids.REFORMATE, 300);
        expectPyroSF(helper, level, "xylene", HbmFluids.XYLENE, 220);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pyrofluids1")
    public static void pyroOvenExplicitEntriesAreExact(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        expectPyro(helper, level, "syngas_from_steam_coal_gem", 100, HbmFluids.STEAM, 500, "gems/coal", 1, null, 0, HbmFluids.SYNGAS, 1_000);
        expectPyro(helper, level, "syngas_from_steam_coal_dust", 100, HbmFluids.STEAM, 500, "dusts/coal", 1, null, 0, HbmFluids.SYNGAS, 1_000);
        expectPyro(helper, level, "syngas_from_steam_any_coke", 100, HbmFluids.STEAM, 250, "any_coke", 1, null, 0, HbmFluids.SYNGAS, 1_000);
        expectPyro(helper, level, "syngas_from_biomass", 100, null, 0, "hbm:biomass", 4, "minecraft:charcoal", 1, HbmFluids.SYNGAS, 1_000);
        expectPyro(helper, level, "tungsten_carbide_from_syngas", 300, HbmFluids.SYNGAS, 2_000, "dusts/tungsten", 1, "hbm:ingot_tungsten_carbide", 1, HbmFluids.SPENTSTEAM, 1_000);
        expectPyro(helper, level, "coalgas_from_heavyoil_coal_gem", 50, HbmFluids.HEAVYOIL, 500, "gems/coal", 1, null, 0, HbmFluids.COALGAS, 1_000);
        expectPyro(helper, level, "coalgas_from_heavyoil_coal_dust", 50, HbmFluids.HEAVYOIL, 500, "dusts/coal", 1, null, 0, HbmFluids.COALGAS, 1_000);
        expectPyro(helper, level, "coalgas_from_heavyoil_any_coke", 50, HbmFluids.HEAVYOIL, 500, "any_coke", 1, null, 0, HbmFluids.COALGAS, 1_000);
        expectPyro(helper, level, "reformgas_from_coker_gas", 60, HbmFluids.GAS_COKER, 4_000, null, 0, null, 0, HbmFluids.REFORMGAS, 100);
        expectPyro(helper, level, "titanium_from_tetrachloride", 60, HbmFluids.TITANIUM_TETRACHLORIDE, 1_000, null, 0, "hbm:ingot_titanium", 5, HbmFluids.CHLORINE, 125);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pyrofluids1")
    public static void cokerTableIsCompleteAndExact(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        expectCoker(helper, level, "heavyoil_vacuum", HbmFluids.HEAVYOIL_VACUUM, 3_500, "hbm:coke_petroleum", 1, HbmFluids.REFORMATE, 350);
        expectCoker(helper, level, "coalcreosote", HbmFluids.COALCREOSOTE, 3_200, "hbm:coke_petroleum", 1, HbmFluids.NAPHTHA_COKER, 320);
        expectCoker(helper, level, "heatingoil", HbmFluids.HEATINGOIL, 5_400, "hbm:coke_petroleum", 1, HbmFluids.OIL_COKER, 540);
        expectCoker(helper, level, "heatingoil_vacuum", HbmFluids.HEATINGOIL_VACUUM, 470, "hbm:coke_petroleum", 1, HbmFluids.OIL_COKER, 47);
        expectCoker(helper, level, "reclaimed", HbmFluids.RECLAIMED, 4_100, "hbm:coke_petroleum", 1, HbmFluids.NAPHTHA_COKER, 410);
        expectCoker(helper, level, "naphtha_ds", HbmFluids.NAPHTHA_DS, 2_400, "hbm:coke_petroleum", 1, HbmFluids.NAPHTHA_COKER, 240);
        expectCoker(helper, level, "naphtha_crack", HbmFluids.NAPHTHA_CRACK, 4_100, "hbm:coke_petroleum", 1, HbmFluids.NAPHTHA_COKER, 410);
        expectCoker(helper, level, "diesel_reform", HbmFluids.DIESEL_REFORM, 230, "hbm:coke_petroleum", 1, HbmFluids.NAPHTHA_COKER, 23);
        expectCoker(helper, level, "diesel_crack", HbmFluids.DIESEL_CRACK, 1_800, "hbm:coke_petroleum", 1, HbmFluids.GAS_COKER, 180);
        expectCoker(helper, level, "diesel_crack_reform", HbmFluids.DIESEL_CRACK_REFORM, 250, "hbm:coke_petroleum", 1, HbmFluids.GAS_COKER, 25);
        expectCoker(helper, level, "lightoil_ds", HbmFluids.LIGHTOIL_DS, 180, "hbm:coke_petroleum", 1, HbmFluids.GAS_COKER, 18);
        expectCoker(helper, level, "lightoil_crack", HbmFluids.LIGHTOIL_CRACK, 1_600, "hbm:coke_petroleum", 1, HbmFluids.GAS_COKER, 160);
        expectCoker(helper, level, "lightoil_vacuum", HbmFluids.LIGHTOIL_VACUUM, 180, "hbm:coke_petroleum", 1, HbmFluids.GAS_COKER, 18);
        expectCoker(helper, level, "biofuel", HbmFluids.BIOFUEL, 2_000, "hbm:coke_petroleum", 1, HbmFluids.GAS_COKER, 200);
        expectCoker(helper, level, "reformate", HbmFluids.REFORMATE, 130, "hbm:coke_petroleum", 1, HbmFluids.GAS_COKER, 13);
        expectCoker(helper, level, "xylene", HbmFluids.XYLENE, 100, "hbm:coke_petroleum", 1, HbmFluids.GAS_COKER, 10);
        expectCoker(helper, level, "fishoil", HbmFluids.FISHOIL, 10_000, "hbm:coke_petroleum", 1, HbmFluids.MERCURY, 1_000);
        expectCoker(helper, level, "sunfloweroil", HbmFluids.SUNFLOWEROIL, 16_000, "hbm:coke_petroleum", 1, HbmFluids.GAS_COKER, 1_600);
        expectCoker(helper, level, "woodoil", HbmFluids.WOODOIL, 3_000, "minecraft:charcoal", 1, HbmFluids.GAS_COKER, 300);
        expectCoker(helper, level, "lubricant", HbmFluids.LUBRICANT, 12_000, "hbm:coke_petroleum", 1, HbmFluids.OIL_COKER, 1_200);
        expectCoker(helper, level, "sourgas", HbmFluids.SOURGAS, 1_000, "hbm:sulfur", 1, HbmFluids.GAS_COKER, 150);
        expectCoker(helper, level, "slop", HbmFluids.SLOP, 1_000, "hbm:powder_limestone", 1, HbmFluids.COLLOID, 250);
        expectCoker(helper, level, "vitriol", HbmFluids.VITRIOL, 4_000, "hbm:powder_iron", 1, HbmFluids.SULFURIC_ACID, 500);
        expectCoker(helper, level, "calcium_solution", HbmFluids.CALCIUM_SOLUTION, 125, "hbm:powder_calcium", 1, HbmFluids.SPENTSTEAM, 100);
        expectCoker(helper, level, "redmud", HbmFluids.REDMUD, 450, "minecraft:iron_ingot", 1, HbmFluids.MERCURY, 50);
        CokerRecipe watz = byKey(helper, level, "coker/watz", CokerRecipe.class);
        if (watz == null || watz.input() != HbmFluids.WATZ || watz.inputAmount() != 4_000 || watz.hasByproduct()
                || !watz.output().is(item("hbm:ingot_mud")) || watz.output().getCount() != 4) {
            helper.fail("The WATZ coker entry is not the original 4,000 mB -> 4 ingot_mud with no byproduct"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pyrofluids1")
    public static void crackingFractionRefineryTablesAreExact(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        expectCracking(helper, level, "diesel_crack", HbmFluids.DIESEL_CRACK, HbmFluids.KEROSENE, 40, HbmFluids.PETROLEUM, 30);
        expectCracking(helper, level, "woodoil", HbmFluids.WOODOIL, HbmFluids.HEATINGOIL, 40, HbmFluids.AROMATICS, 10);
        expectCracking(helper, level, "xylene", HbmFluids.XYLENE, HbmFluids.AROMATICS, 80, HbmFluids.PETROLEUM, 20);
        expectCracking(helper, level, "heatingoil_vacuum", HbmFluids.HEATINGOIL_VACUUM, HbmFluids.HEATINGOIL, 80, HbmFluids.REFORMGAS, 20);
        expectCracking(helper, level, "reformate", HbmFluids.REFORMATE, HbmFluids.UNSATURATEDS, 40, HbmFluids.REFORMGAS, 60);
        expectCracking(helper, level, "biogas", HbmFluids.BIOGAS, HbmFluids.PETROLEUM, 20, HbmFluids.AROMATICS, 20);

        expectFraction(helper, level, "heavyoil_vacuum", HbmFluids.HEAVYOIL_VACUUM, HbmFluids.SMEAR, 40, HbmFluids.HEATINGOIL_VACUUM, 60);
        expectFraction(helper, level, "smear", HbmFluids.SMEAR, HbmFluids.HEATINGOIL, 60, HbmFluids.LUBRICANT, 40);
        expectFraction(helper, level, "naphtha", HbmFluids.NAPHTHA, HbmFluids.HEATINGOIL, 40, HbmFluids.DIESEL, 60);
        expectFraction(helper, level, "naphtha_ds", HbmFluids.NAPHTHA_DS, HbmFluids.XYLENE, 60, HbmFluids.DIESEL_REFORM, 40);
        expectFraction(helper, level, "naphtha_crack", HbmFluids.NAPHTHA_CRACK, HbmFluids.HEATINGOIL, 30, HbmFluids.DIESEL_CRACK, 70);
        expectFraction(helper, level, "lightoil", HbmFluids.LIGHTOIL, HbmFluids.DIESEL, 40, HbmFluids.KEROSENE, 60);
        expectFraction(helper, level, "lightoil_ds", HbmFluids.LIGHTOIL_DS, HbmFluids.DIESEL_REFORM, 60, HbmFluids.KEROSENE_REFORM, 40);
        expectFraction(helper, level, "lightoil_crack", HbmFluids.LIGHTOIL_CRACK, HbmFluids.KEROSENE, 70, HbmFluids.PETROLEUM, 30);
        expectFraction(helper, level, "coaloil", HbmFluids.COALOIL, HbmFluids.COALGAS, 30, HbmFluids.OIL, 70);
        expectFraction(helper, level, "coalcreosote", HbmFluids.COALCREOSOTE, HbmFluids.COALOIL, 10, HbmFluids.BITUMEN, 90);
        expectFraction(helper, level, "reformate", HbmFluids.REFORMATE, HbmFluids.AROMATICS, 40, HbmFluids.XYLENE, 60);
        expectFraction(helper, level, "lightoil_vacuum", HbmFluids.LIGHTOIL_VACUUM, HbmFluids.KEROSENE, 70, HbmFluids.REFORMGAS, 30);
        expectFraction(helper, level, "egg", HbmFluids.EGG, HbmFluids.CHOLESTEROL, 50, HbmFluids.RADIOSOLVENT, 50);
        expectFraction(helper, level, "oil_coker", HbmFluids.OIL_COKER, HbmFluids.CRACKOIL, 30, HbmFluids.HEATINGOIL, 70);
        expectFraction(helper, level, "naphtha_coker", HbmFluids.NAPHTHA_COKER, HbmFluids.NAPHTHA_CRACK, 75, HbmFluids.LIGHTOIL_CRACK, 25);
        expectFraction(helper, level, "gas_coker", HbmFluids.GAS_COKER, HbmFluids.AROMATICS, 25, HbmFluids.CARBONDIOXIDE, 75);
        expectFraction(helper, level, "chlorocalcite_mix", HbmFluids.CHLOROCALCITE_MIX, HbmFluids.CHLOROCALCITE_CLEANED, 50, HbmFluids.COLLOID, 50);
        expectFraction(helper, level, "bauxite_solution", HbmFluids.BAUXITE_SOLUTION, HbmFluids.REDMUD, 50, HbmFluids.SODIUM_ALUMINATE, 50);

        expectRefinery(helper, level, "hotcrackoil_to_fractions", HbmFluids.HOTCRACKOIL,
                new HbmFluid[]{HbmFluids.NAPHTHA_CRACK, HbmFluids.LIGHTOIL_CRACK, HbmFluids.AROMATICS, HbmFluids.UNSATURATEDS},
                new int[]{40, 30, 15, 15}, "hbm:oil_tar_crack");
        expectRefinery(helper, level, "hotoil_ds_to_fractions", HbmFluids.HOTOIL_DS,
                new HbmFluid[]{HbmFluids.HEAVYOIL, HbmFluids.NAPHTHA_DS, HbmFluids.LIGHTOIL_DS, HbmFluids.UNSATURATEDS},
                new int[]{30, 35, 20, 15}, "hbm:oil_tar_paraffin");
        expectRefinery(helper, level, "hotcrackoil_ds_to_fractions", HbmFluids.HOTCRACKOIL_DS,
                new HbmFluid[]{HbmFluids.NAPHTHA_DS, HbmFluids.LIGHTOIL_DS, HbmFluids.AROMATICS, HbmFluids.UNSATURATEDS},
                new int[]{35, 35, 15, 15}, "hbm:oil_tar_paraffin");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pyrofluids1")
    public static void solidifierLiquefactorTablesAreExact(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        expectSolidifier(helper, level, "lava_to_obsidian", HbmFluids.LAVA, 1_000, Items.OBSIDIAN, 1);
        expectSolidifier(helper, level, "mercury_to_ingot_mercury", HbmFluids.MERCURY, 125, item("hbm:ingot_mercury"), 1);
        expectSolidifier(helper, level, "biogas_to_biomass_compressed", HbmFluids.BIOGAS, 250, item("hbm:biomass_compressed"), 4);
        expectSolidifier(helper, level, "salient_to_bio_wafer", HbmFluids.SALIENT, 1_280, item("hbm:bio_wafer"), 8);
        expectSolidifier(helper, level, "enderjuice_to_ender_pearl", HbmFluids.ENDERJUICE, 100, Items.ENDER_PEARL, 1);
        expectSolidifier(helper, level, "watz_to_ingot_mud", HbmFluids.WATZ, 1_000, item("hbm:ingot_mud"), 1);
        expectSolidifier(helper, level, "redmud_to_iron_ingot", HbmFluids.REDMUD, 450, Items.IRON_INGOT, 1);
        expectSolidifier(helper, level, "sodium_to_powder_sodium", HbmFluids.SODIUM, 100, item("hbm:powder_sodium"), 1);
        expectSolidifier(helper, level, "lead_to_ingot_lead", HbmFluids.LEAD, 100, item("hbm:ingot_lead"), 1);
        expectSolidifier(helper, level, "slop_to_ore_oil_sand", HbmFluids.SLOP, 250, item("hbm:ore_oil_sand"), 1);
        expectSolidifier(helper, level, "diesel_to_solid_fuel", HbmFluids.DIESEL, 9_000, item("hbm:solid_fuel"), 1);
        expectSolidifier(helper, level, "heatingoil_vacuum_to_solid_fuel", HbmFluids.HEATINGOIL_VACUUM, 1_300, item("hbm:solid_fuel"), 1);
        expectSolidifier(helper, level, "syngas_to_solid_fuel", HbmFluids.SYNGAS, 1_000, item("hbm:solid_fuel"), 1);
        expectSolidifier(helper, level, "balefire_to_solid_fuel_bf", HbmFluids.BALEFIRE, 30_000, item("hbm:solid_fuel_bf"), 1);

        expectLiquefaction(helper, level, "coal_gem_to_coaloil", Items.COAL, HbmFluids.COALOIL, 250);
        expectLiquefaction(helper, level, "coal_dust_to_coaloil", item("hbm:powder_coal"), HbmFluids.COALOIL, 250);
        expectLiquefaction(helper, level, "oil_tar_to_bitumen", item("hbm:oil_tar"), HbmFluids.BITUMEN, 75);
        expectLiquefaction(helper, level, "crack_tar_to_bitumen", item("hbm:oil_tar_crack"), HbmFluids.BITUMEN, 100);
        expectLiquefaction(helper, level, "coal_tar_to_bitumen", item("hbm:oil_tar_coal"), HbmFluids.BITUMEN, 50);
        expectLiquefaction(helper, level, "log_to_mug", Items.OAK_LOG, HbmFluids.MUG, 100);
        expectLiquefaction(helper, level, "sodium_dust_to_sodium", item("hbm:powder_sodium"), HbmFluids.SODIUM, 100);
        expectLiquefaction(helper, level, "lead_block_to_lead", item("hbm:block_lead"), HbmFluids.LEAD, 900);
        expectLiquefaction(helper, level, "netherrack_to_lava", Items.NETHERRACK, HbmFluids.LAVA, 250);
        expectLiquefaction(helper, level, "obsidian_to_lava", Items.OBSIDIAN, HbmFluids.LAVA, 500);
        expectLiquefaction(helper, level, "ender_pearl_to_enderjuice", Items.ENDER_PEARL, HbmFluids.ENDERJUICE, 100);
        expectLiquefaction(helper, level, "ore_oil_sand_to_bitumen", item("hbm:ore_oil_sand"), HbmFluids.BITUMEN, 100);
        expectLiquefaction(helper, level, "biomass_to_biogas", item("hbm:biomass"), HbmFluids.BIOGAS, 125);
        expectLiquefaction(helper, level, "glyphid_gland_to_biogas", item("hbm:glyphid_gland_empty"), HbmFluids.BIOGAS, 2_000);
        expectLiquefaction(helper, level, "fish_to_fishoil", Items.COD, HbmFluids.FISHOIL, 100);
        expectLiquefaction(helper, level, "sunflower_to_sunfloweroil", Items.SUNFLOWER, HbmFluids.SUNFLOWEROIL, 100);
        expectLiquefaction(helper, level, "wheat_seeds_to_seedslurry", Items.WHEAT_SEEDS, HbmFluids.SEEDSLURRY, 50);
        expectLiquefaction(helper, level, "vine_to_seedslurry", Items.VINE, HbmFluids.SEEDSLURRY, 100);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pyrofluids1")
    public static void pyroOvenRunsSyngasAndSolidFuelRecipes(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, PyroCokerRegistration.MACHINE_PYROOVEN.get());
        if (!(helper.getBlockEntity(pos) instanceof PyroOvenEntity oven)) {
            helper.fail("The pyro oven core was not created"); return;
        }
        oven.tanks[0].setTankType(HbmFluids.STEAM);
        oven.tanks[0].setFill(500);
        oven.setItem(PyroOvenEntity.SLOT_INPUT, new ItemStack(Items.COAL));
        oven.power = PyroOvenEntity.MAX_POWER;
        for (int tick = 0; tick < 101; tick++) oven.tick();
        if (oven.tanks[0].getFill() != 0 || !oven.getItem(PyroOvenEntity.SLOT_INPUT).isEmpty()
                || oven.tanks[1].getTankType() != HbmFluids.SYNGAS || oven.tanks[1].getFill() != 1_000) {
            helper.fail("500 mB STEAM + coal did not make 1,000 mB SYNGAS: in=" + oven.tanks[0].getFill()
                    + " item=" + oven.getItem(PyroOvenEntity.SLOT_INPUT) + " out=" + oven.tanks[1].getTankType()
                    + "/" + oven.tanks[1].getFill()); return;
        }

        oven.tanks[0].setTankType(HbmFluids.HEATINGOIL);
        oven.tanks[0].setFill(4_800);
        oven.tanks[1].setTankType(HbmFluids.NONE);
        oven.tanks[1].setFill(0);
        oven.power = PyroOvenEntity.MAX_POWER;
        int ticks = 0;
        while (ticks < 80 && oven.getItem(PyroOvenEntity.SLOT_OUTPUT).isEmpty()) {
            oven.tick();
            ticks++;
        }
        if (oven.tanks[0].getFill() != 0 || !oven.getItem(PyroOvenEntity.SLOT_OUTPUT).is(item("hbm:solid_fuel"))) {
            helper.fail("4,800 mB HEATINGOIL did not make one solid fuel within 80 ticks: in=" + oven.tanks[0].getFill()
                    + " out=" + oven.getItem(PyroOvenEntity.SLOT_OUTPUT)); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pyrofluids1")
    public static void cokerRunsHeatingOilRecipe(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, PyroCokerRegistration.MACHINE_COKER.get());
        if (!(helper.getBlockEntity(pos) instanceof CokerEntity coker)) {
            helper.fail("The coker core was not created"); return;
        }
        coker.tanks[0].setTankType(HbmFluids.HEATINGOIL);
        coker.tanks[0].setFill(5_400);
        coker.heat = CokerEntity.MAX_HEAT;
        coker.progress = 19_500;
        coker.tick();
        if (coker.tanks[0].getFill() != 0 || coker.tanks[1].getTankType() != HbmFluids.OIL_COKER
                || coker.tanks[1].getFill() != 540
                || !coker.getItem(CokerEntity.SLOT_OUTPUT).is(item("hbm:coke_petroleum"))) {
            helper.fail("5,400 mB HEATINGOIL did not coke into petroleum coke + 540 mB OIL_COKER: in="
                    + coker.tanks[0].getFill() + " out=" + coker.tanks[1].getTankType() + "/" + coker.tanks[1].getFill()
                    + " item=" + coker.getItem(CokerEntity.SLOT_OUTPUT)); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pyrofluids1")
    public static void crackerRunsDieselCrackRecipe(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, CrackerRegistration.MACHINE_CRACKER.get());
        if (!(helper.getBlockEntity(pos) instanceof CrackerEntity cracker)) {
            helper.fail("The cracker core was not created"); return;
        }
        cracker.tanks[0].setTankType(HbmFluids.DIESEL_CRACK);
        cracker.tanks[0].setFill(1_000);
        cracker.tanks[1].setTankType(HbmFluids.STEAM);
        cracker.tanks[1].setFill(2_000);
        for (int tick = 0; tick < 5; tick++) cracker.tick();
        if (cracker.tanks[0].getFill() != 800 || cracker.tanks[1].getFill() != 1_600
                || cracker.tanks[2].getTankType() != HbmFluids.KEROSENE || cracker.tanks[2].getFill() != 80
                || cracker.tanks[3].getTankType() != HbmFluids.PETROLEUM || cracker.tanks[3].getFill() != 60
                || cracker.tanks[4].getFill() != 4) {
            helper.fail("DIESEL_CRACK did not crack 40/30 per operation: in=" + cracker.tanks[0].getFill() + "/"
                    + cracker.tanks[1].getFill() + " kero=" + cracker.tanks[2].getTankType() + "/" + cracker.tanks[2].getFill()
                    + " petro=" + cracker.tanks[3].getFill() + " spent=" + cracker.tanks[4].getFill()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pyrofluids1")
    public static void refineryRunsHotcrackoilRecipe(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, RefineryRegistration.MACHINE_REFINERY.get());
        if (!(helper.getBlockEntity(pos) instanceof RefineryEntity refinery)) {
            helper.fail("The refinery core was not created"); return;
        }
        refinery.tanks[0].setTankType(HbmFluids.HOTCRACKOIL);
        refinery.tanks[0].setFill(1_000);
        refinery.power = 1_000L;
        refinery.tick();
        HbmFluid[] expected = {HbmFluids.NAPHTHA_CRACK, HbmFluids.LIGHTOIL_CRACK, HbmFluids.AROMATICS, HbmFluids.UNSATURATEDS};
        int[] amounts = {40, 30, 15, 15};
        for (int i = 0; i < 4; i++) {
            if (refinery.tanks[i + 1].getTankType() != expected[i] || refinery.tanks[i + 1].getFill() != amounts[i]) {
                helper.fail("HOTCRACKOIL output " + i + " is " + refinery.tanks[i + 1].getTankType() + "/"
                        + refinery.tanks[i + 1].getFill() + " instead of " + expected[i] + "/" + amounts[i]); return;
            }
        }
        if (refinery.tanks[0].getFill() != 900 || refinery.power != 995L) {
            helper.fail("One HOTCRACKOIL operation did not consume 100 mB and 5 HE: in=" + refinery.tanks[0].getFill()
                    + " power=" + refinery.power); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "pyrofluids1")
    public static void loadedAndSkippedCountsAreExact(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        expectCount(helper, level, PyroCokerRegistration.PYRO_OVEN_TYPE.get(), 70, "pyro_oven");
        expectCount(helper, level, PyroCokerRegistration.COKER_TYPE.get(), 33, "coker");
        expectCount(helper, level, CrackerRegistration.CRACKING_TYPE.get(), 12, "cracking");
        expectCount(helper, level, FractionRegistration.FRACTION_TYPE.get(), 19, "fraction");
        expectCount(helper, level, RefineryRegistration.REFINERY_TYPE.get(), 4, "refinery");
        expectCount(helper, level, LiquefactorRegistration.LIQUEFACTOR_TYPE.get(), 34, "liquefactor");
        expectCount(helper, level, LiquefactorRegistration.SOLIDIFIER_TYPE.get(), 47, "solidifier");
        // The 30 bedrock-ore pyro entries (bedrock1 slice): BASE light roasts into BASE_ROASTED
        // light + 50 mB VITRIOL in 10 ticks, and no other pyro recipe accepts that variant.
        ItemStack bedrockBase = com.hbm.port.machine.slopperradiolysis.BedrockOreItem.make(
                com.hbm.port.machine.slopperradiolysis.BedrockOreGrade.BASE,
                com.hbm.port.machine.slopperradiolysis.BedrockOreType.LIGHT_METAL);
        int bedrockMatches = 0;
        for (Recipe<?> recipe : level.getRecipeManager().getRecipes()) {
            if (recipe instanceof PyroOvenRecipe pyro && pyro.hasInputItem() && pyro.inputItem().test(bedrockBase)) {
                bedrockMatches++;
                if (pyro.duration() != 10 || pyro.outputFluid() == null
                        || pyro.outputFluid().fluid() != HbmFluids.VITRIOL || pyro.outputFluid().amount() != 50) {
                    helper.fail("The BASE light bedrock roast is not 10 t -> roasted + 50 VITRIOL: " + pyro.getId()); return;
                }
            }
        }
        if (bedrockMatches != 1) {
            helper.fail("Expected exactly one pyro recipe for BASE light bedrock ore, found " + bedrockMatches); return;
        }
        helper.succeed();
    }

    /// HELPERS ///

    private static Item item(String id) {
        return ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
    }

    private static <T extends Recipe<?>> T byKey(GameTestHelper helper, ServerLevel level, String path, Class<T> type) {
        T recipe = level.getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, path))
                .filter(type::isInstance).map(type::cast).orElse(null);
        if (recipe == null) helper.fail("Missing recipe hbm:" + path);
        return recipe;
    }

    private static void expectFluid(GameTestHelper helper, HbmFluid fluid, int id, int color, boolean liquid) {
        if (fluid.getId() != id || fluid.getColor() != color || fluid.getTemperature() != HbmFluid.ROOM_TEMPERATURE) {
            helper.fail(fluid.getName() + " is id " + fluid.getId() + " colour " + Integer.toHexString(fluid.getColor())
                    + " temp " + fluid.getTemperature() + " instead of id " + id + " colour " + Integer.toHexString(color)
                    + " room temperature"); return;
        }
        if (!fluid.hasTrait(liquid ? FT_Liquid.class : FT_Gaseous.class)) {
            helper.fail(fluid.getName() + " is not the original " + (liquid ? "LIQUID" : "GASEOUS") + " fluid");
        }
    }

    private static void expectFlammable(GameTestHelper helper, HbmFluid fluid, long energy) {
        FT_Flammable trait = fluid.getTrait(FT_Flammable.class);
        if (trait == null || trait.getHeatEnergy() != energy) {
            helper.fail(fluid.getName() + " flammable energy is " + (trait == null ? "absent" : trait.getHeatEnergy())
                    + " instead of " + energy); return;
        }
    }

    private static void expectPyroSF(GameTestHelper helper, ServerLevel level, String slug, HbmFluid fluid, int amount) {
        PyroOvenRecipe recipe = byKey(helper, level, "pyro_oven/solid_fuel_" + slug, PyroOvenRecipe.class);
        if (recipe == null) return;
        if (recipe.duration() != 60 || !recipe.hasInputFluid() || recipe.inputFluid().fluid() != fluid
                || recipe.inputFluid().amount() != amount || recipe.hasInputItem() || recipe.hasOutputFluid()
                || !recipe.outputItem().is(item("hbm:solid_fuel")) || recipe.outputItem().getCount() != 1) {
            helper.fail("solid_fuel_" + slug + " is not 60t of " + amount + " mB " + fluid + " -> 1 solid_fuel"); return;
        }
    }

    private static void expectPyro(GameTestHelper helper, ServerLevel level, String name, int duration,
            HbmFluid inFluid, int inAmount, String inTag, int inCount, String outItem, int outCount,
            HbmFluid outFluid, int outAmount) {
        PyroOvenRecipe recipe = byKey(helper, level, "pyro_oven/" + name, PyroOvenRecipe.class);
        if (recipe == null) return;
        boolean ok = recipe.duration() == duration;
        ok &= inFluid == null ? !recipe.hasInputFluid()
                : recipe.hasInputFluid() && recipe.inputFluid().fluid() == inFluid && recipe.inputFluid().amount() == inAmount;
        ok &= inTag == null ? !recipe.hasInputItem()
                : recipe.hasInputItem() && recipe.inputItemCount() == inCount
                        && recipe.inputItem().toJson().toString().contains(inTag);
        ok &= outItem == null ? !recipe.hasOutputItem()
                : recipe.hasOutputItem() && recipe.outputItem().is(item(outItem)) && recipe.outputItem().getCount() == outCount;
        ok &= outFluid == null ? !recipe.hasOutputFluid()
                : recipe.hasOutputFluid() && recipe.outputFluid().fluid() == outFluid && recipe.outputFluid().amount() == outAmount;
        if (!ok) helper.fail("The pyro entry " + name + " does not keep its original values");
    }

    private static void expectCoker(GameTestHelper helper, ServerLevel level, String name, HbmFluid input, int amount,
            String output, int outputCount, HbmFluid byproduct, int byproductAmount) {
        CokerRecipe recipe = byKey(helper, level, "coker/" + name, CokerRecipe.class);
        if (recipe == null) return;
        if (recipe.input() != input || recipe.inputAmount() != amount || !recipe.hasOutput()
                || !recipe.output().is(item(output)) || recipe.output().getCount() != outputCount
                || !recipe.hasByproduct() || recipe.byproduct().fluid() != byproduct
                || recipe.byproduct().amount() != byproductAmount) {
            helper.fail("The coker entry " + name + " is not " + amount + " mB " + input + " -> " + outputCount + " " + output
                    + " + " + byproductAmount + " mB " + byproduct);
        }
    }

    private static void expectCracking(GameTestHelper helper, ServerLevel level, String name, HbmFluid input,
            HbmFluid out1, int amount1, HbmFluid out2, int amount2) {
        CrackingRecipe recipe = byKey(helper, level, "cracking/" + name, CrackingRecipe.class);
        if (recipe == null) return;
        if (recipe.input() != input || recipe.output1().fluid() != out1 || recipe.output1().amount() != amount1
                || recipe.output2().fluid() != out2 || recipe.output2().amount() != amount2) {
            helper.fail("The cracking entry " + name + " does not keep its original pair");
        }
    }

    private static void expectFraction(GameTestHelper helper, ServerLevel level, String name, HbmFluid input,
            HbmFluid out1, int amount1, HbmFluid out2, int amount2) {
        FractionRecipe recipe = byKey(helper, level, "fraction/" + name, FractionRecipe.class);
        if (recipe == null) return;
        if (recipe.input() != input || recipe.inputAmount() != 100
                || recipe.output1().fluid() != out1 || recipe.output1().amount() != amount1
                || recipe.output2().fluid() != out2 || recipe.output2().amount() != amount2) {
            helper.fail("The fraction entry " + name + " does not keep its original split");
        }
    }

    private static void expectRefinery(GameTestHelper helper, ServerLevel level, String name, HbmFluid input,
            HbmFluid[] outputs, int[] amounts, String solid) {
        RefineryRecipe recipe = byKey(helper, level, "refinery/" + name, RefineryRecipe.class);
        if (recipe == null) return;
        boolean ok = recipe.input() == input && recipe.inputAmount() == 100 && recipe.solid().is(item(solid));
        for (int i = 0; i < outputs.length && ok; i++) {
            ok = recipe.output(i).fluid() == outputs[i] && recipe.output(i).amount() == amounts[i];
        }
        if (!ok) helper.fail("The refinery entry " + name + " does not keep its original fractions");
    }

    private static void expectSolidifier(GameTestHelper helper, ServerLevel level, String name, HbmFluid input,
            int amount, Item output, int count) {
        SolidificationRecipe recipe = byKey(helper, level, "solidifier/" + name, SolidificationRecipe.class);
        if (recipe == null) return;
        if (recipe.input() != input || recipe.amount() != amount || !recipe.output().is(output)
                || recipe.output().getCount() != count) {
            helper.fail("The solidifier entry " + name + " is not " + amount + " mB " + input + " -> " + count + "x " + output);
        }
    }

    private static void expectLiquefaction(GameTestHelper helper, ServerLevel level, String name, Item input,
            HbmFluid fluid, int amount) {
        LiquefactionRecipe recipe = byKey(helper, level, "liquefactor/" + name, LiquefactionRecipe.class);
        if (recipe == null) return;
        if (!recipe.input().test(new ItemStack(input)) || recipe.fluid() != fluid || recipe.amount() != amount) {
            helper.fail("The liquefaction entry " + name + " is not " + input + " -> " + amount + " mB " + fluid);
        }
    }

    private static void expectCount(GameTestHelper helper, ServerLevel level, Object type, int expected, String label) {
        long count = level.getRecipeManager().getRecipes().stream().filter(recipe -> recipe.getType() == type).count();
        if (count != expected) {
            helper.fail("Loaded " + count + " hbm:" + label + " recipes instead of " + expected);
        }
    }
}
