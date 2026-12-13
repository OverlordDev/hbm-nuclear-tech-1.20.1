"""Writes the catalog game test from the generated rows."""
import json

T = json.load(open(r'merge\fluids\added_fluids.json', encoding='utf-8'))
rows = open(r'merge\fluids\gen_test_rows.txt', encoding='utf-8').read().rstrip('\n')

EXISTING = ['NONE', 'AIRBLAST', 'FLUE', 'WATER', 'STEAM', 'SPENTSTEAM', 'OIL', 'GAS', 'DIESEL', 'HOTOIL',
            'HEAVYOIL', 'NAPHTHA', 'LIGHTOIL', 'PETROLEUM', 'HYDROGEN', 'OXYGEN', 'NITRIC_ACID', 'FRACKSOL',
            'BITUMEN', 'SMEAR', 'AROMATICS', 'UNSATURATEDS', 'KEROSENE', 'CRACKOIL', 'PEROXIDE', 'PAIN',
            'CARBONDIOXIDE', 'SUPERHOTSTEAM', 'COOLANT', 'COOLANT_HOT', 'UF6', 'PUF6', 'HOTSTEAM',
            'ULTRAHOTSTEAM', 'TRITIUM', 'PERFLUOROMETHYL', 'PERFLUOROMETHYL_COLD', 'PERFLUOROMETHYL_HOT',
            'AIR', 'DEUTERIUM', 'HELIUM3', 'HELIUM4', 'CHLORINE', 'DHC', 'BALEFIRE', 'AMAT', 'STELLAR_FLUX',
            'SMOKE', 'SMOKE_LEADED', 'SMOKE_POISON', 'BLOOD', 'OIL_COKER', 'NAPHTHA_COKER', 'GAS_COKER',
            'COALCREOSOTE', 'WOODOIL', 'MERCURY', 'LYE', 'SODIUM', 'ETHANOL']

FAMILIES = [
    ('vanilla', 'NONE AIR AIRBLAST WATER HEAVYWATER HEAVYWATER_HOT LAVA'),
    ('steams', 'STEAM HOTSTEAM SUPERHOTSTEAM ULTRAHOTSTEAM SPENTSTEAM'),
    ('coolants', 'CARBONDIOXIDE COOLANT COOLANT_HOT PERFLUOROMETHYL PERFLUOROMETHYL_COLD PERFLUOROMETHYL_HOT '
                 'CRYOGEL MUG MUG_HOT BLOOD BLOOD_HOT SODIUM SODIUM_HOT LEAD LEAD_HOT '
                 'THORIUM_SALT THORIUM_SALT_HOT THORIUM_SALT_DEPLETED'),
    ('elements', 'HYDROGEN DEUTERIUM TRITIUM HELIUM3 HELIUM4 OXYGEN XENON CHLORINE MERCURY'),
    ('oilsAndFuels', 'OIL OIL_DS CRACKOIL CRACKOIL_DS COALOIL OIL_COKER HOTOIL HOTOIL_DS HOTCRACKOIL '
                     'HOTCRACKOIL_DS HEAVYOIL HEAVYOIL_VACUUM NAPHTHA NAPHTHA_DS NAPHTHA_CRACK NAPHTHA_COKER '
                     'REFORMATE LIGHTOIL LIGHTOIL_DS LIGHTOIL_CRACK LIGHTOIL_VACUUM BITUMEN SMEAR HEATINGOIL '
                     'HEATINGOIL_VACUUM RECLAIMED LUBRICANT FLUE GAS GAS_COKER PETROLEUM SOURGAS LPG SYNGAS '
                     'OXYHYDROGEN AROMATICS UNSATURATEDS XYLENE REFORMGAS DIESEL DIESEL_REFORM DIESEL_CRACK '
                     'DIESEL_CRACK_REFORM KEROSENE KEROSENE_REFORM PETROIL PETROIL_LEADED GASOLINE '
                     'GASOLINE_LEADED COALGAS COALGAS_LEADED COALCREOSOTE WOODOIL BIOGAS BIOFUEL ETHANOL '
                     'FISHOIL SUNFLOWEROIL NITAN DHC BALEFIRE'),
    ('processing', 'SALIENT SEEDSLURRY COLLOID VITRIOL SLOP IONGEL PEROXIDE SULFURIC_ACID NITRIC_ACID SOLVENT '
                   'RADIOSOLVENT SCHRABIDIC UF6 PUF6 SAS3 PAIN DEATH WATZ REDMUD FULLERENE EGG CHOLESTEROL '
                   'CHLOROCALCITE_SOLUTION CHLOROCALCITE_MIX CHLOROCALCITE_CLEANED POTASSIUM_CHLORIDE '
                   'CALCIUM_CHLORIDE CALCIUM_SOLUTION SODIUM_ALUMINATE BAUXITE_SOLUTION ALUMINA '
                   'TITANIUM_TETRACHLORIDE CONCRETE'),
    ('solutions', 'FRACKSOL LYE'),
    ('toxins', 'PHOSGENE MUSTARDGAS ESTRADIOL NITROGLYCERIN'),
    ('antimatter', 'AMAT ASCHRAB'),
    ('waste', 'WASTEFLUID WASTEGAS'),
    ('garbage', 'XPJUICE ENDERJUICE'),
    ('stellar', 'STELLAR_FLUX'),
    ('plasma', 'PLASMA_DT PLASMA_HD PLASMA_HT PLASMA_DH3 PLASMA_XM PLASMA_BF'),
    ('smoke', 'SMOKE SMOKE_LEADED SMOKE_POISON'),
    ('pheromones', 'PHEROMONE PHEROMONE_M'),
]
family_lines = []
for i, (name, names) in enumerate(FAMILIES):
    text = '%s "%s:%s;"' % ('private static final String FAMILIES =' if i == 0 else '        +',
                            name, names.replace(' ', ','))
    family_lines.append(text)
family_block = '\n'.join(family_lines)

content = '''package com.hbm.port.api.fluid;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.trait.FT_Combustible;
import com.hbm.port.api.fluid.trait.FT_Coolable;
import com.hbm.port.api.fluid.trait.FT_Corrosive;
import com.hbm.port.api.fluid.trait.FT_Flammable;
import com.hbm.port.api.fluid.trait.FT_Heatable;
import com.hbm.port.api.fluid.trait.FT_Pheromone;
import com.hbm.port.api.fluid.trait.FT_Poison;
import com.hbm.port.api.fluid.trait.FT_Polluting;
import com.hbm.port.api.fluid.trait.FT_PWRModerator;
import com.hbm.port.api.fluid.trait.FT_VentRadiation;
import com.hbm.port.api.fluid.trait.FluidTrait;
import com.hbm.port.api.fluid.trait.PollutionType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the complete original {@code Fluids} table. The first test pins the sixty
 * ids the earlier slices already used; the second checks id, name, colour, temperature, the
 * gaseous flag and the exact trait class set of every one of the 97 appended fluids; the third
 * round-trips them through {@code fromId}/{@code fromName}; the fourth pins the values inside the
 * ported traits; the fifth is the family count table.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class HbmFluidCatalogGameTests {
    private static final String[] EXISTING_NAMES = {
%s
    };

    /** Original metaOrder family table: {@code family:NAME,NAME,...}. */
    %s;

    @GameTest(template = "empty")
    public static void existingIdsStayUnchanged(GameTestHelper helper) {
        if (HbmFluids.all().size() != 157) {
            helper.fail("The registry has " + HbmFluids.all().size() + " fluids instead of the original 157");
            return;
        }
        for (int id = 0; id < EXISTING_NAMES.length; id++) {
            HbmFluid fluid = HbmFluids.fromId(id);
            if (!fluid.getName().equals(EXISTING_NAMES[id]) || HbmFluids.all().get(id) != fluid) {
                helper.fail("Id " + id + " is " + fluid.getName() + ", expected " + EXISTING_NAMES[id]);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void appendedFluidTableMatchesTheOriginal(GameTestHelper helper) {
%s
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void appendedFluidsResolveByNameAndId(GameTestHelper helper) {
        for (int id = 60; id < 157; id++) {
            HbmFluid fluid = HbmFluids.all().get(id);
            if (HbmFluids.fromId(id) != fluid || HbmFluids.fromName(fluid.getName()) != fluid
                    || !fluid.getUnlocalizedName().equals("hbmfluid." + fluid.getName().toLowerCase(java.util.Locale.US))) {
                helper.fail("Id " + id + " (" + fluid.getName() + ") does not round-trip through the registry");
                return;
            }
        }
        if (HbmFluids.fromId(157) != HbmFluids.NONE || HbmFluids.fromName("NOT_A_FLUID") != HbmFluids.NONE) {
            helper.fail("An unknown id or name does not resolve to NONE");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void traitValuesKeepTheOriginalNumbers(GameTestHelper helper) {
        expectInt(helper, "LAVA temperature", HbmFluids.LAVA.getTemperature(), 1_200);
        expectInt(helper, "CRYOGEL temperature", HbmFluids.CRYOGEL.getTemperature(), -170);
        expectInt(helper, "BLOOD_HOT temperature", HbmFluids.BLOOD_HOT.getTemperature(), 666);
        expectInt(helper, "TITANIUM_TETRACHLORIDE id", HbmFluids.TITANIUM_TETRACHLORIDE.getId(), 156);

        expectLong(helper, "HEATINGOIL flammable", HbmFluids.HEATINGOIL.getTrait(FT_Flammable.class).getHeatEnergy(), 150_000L);
        expectLong(helper, "NITAN flammable", HbmFluids.NITAN.getTrait(FT_Flammable.class).getHeatEnergy(), 2_000_000L);
        FT_Combustible nitan = HbmFluids.NITAN.getTrait(FT_Combustible.class);
        if (nitan.getGrade() != FT_Combustible.FuelGrade.HIGH || nitan.getCombustionEnergy() != 5_000_000L) {
            helper.fail("NITAN combustion is not HIGH/5,000,000"); return;
        }
        expectInt(helper, "DEATH corrosive rating", HbmFluids.DEATH.getTrait(FT_Corrosive.class).getRating(), 80);
        expectInt(helper, "SCHRABIDIC corrosive rating", HbmFluids.SCHRABIDIC.getTrait(FT_Corrosive.class).getRating(), 75);
        FT_Poison death = HbmFluids.DEATH.getTrait(FT_Poison.class);
        if (!death.isWithering() || death.getLevel() != 4) { helper.fail("DEATH poison is not withering level 4"); return; }
        FT_Poison schrabidic = HbmFluids.SCHRABIDIC.getTrait(FT_Poison.class);
        if (!schrabidic.isWithering() || schrabidic.getLevel() != 2) { helper.fail("SCHRABIDIC poison is not withering level 2"); return; }

        expectFloat(helper, "SAS3 vent radiation", HbmFluids.SAS3.getTrait(FT_VentRadiation.class).getRadPerMB(), 1F);
        expectFloat(helper, "UF6-free WASTEFLUID vent radiation", HbmFluids.WASTEFLUID.getTrait(FT_VentRadiation.class).getRadPerMB(), 0.5F);

        FT_Polluting leaded = HbmFluids.GASOLINE_LEADED.getTrait(FT_Polluting.class);
        if (leaded.burnMap.size() != 2 || leaded.releaseMap.size() != 2) {
            helper.fail("GASOLINE_LEADED does not have the two burn and two release entries"); return;
        }
        expectFloat(helper, "GASOLINE_LEADED burn HEAVYMETAL", leaded.burnMap.get(PollutionType.HEAVYMETAL), 0.0005F);
        expectFloat(helper, "GASOLINE_LEADED release HEAVYMETAL", leaded.releaseMap.get(PollutionType.HEAVYMETAL), 0.0005F * 0.1F);
        FT_Polluting sourgas = HbmFluids.SOURGAS.getTrait(FT_Polluting.class);
        expectFloat(helper, "SOURGAS burn SOOT", sourgas.burnMap.get(PollutionType.SOOT), 0.0002F);
        expectFloat(helper, "SOURGAS release POISON", sourgas.releaseMap.get(PollutionType.POISON), 0.0005F);
        FT_Polluting redmud = HbmFluids.REDMUD.getTrait(FT_Polluting.class);
        if (redmud.releaseMap.size() != 1 || redmud.releaseMap.get(PollutionType.POISON) == null) {
            helper.fail("REDMUD does not release POISON"); return;
        }
        expectFloat(helper, "REDMUD release POISON", redmud.releaseMap.get(PollutionType.POISON), 0.0005F);

        FT_Heatable lead = HbmFluids.LEAD.getTrait(FT_Heatable.class);
        if (lead.getSteps().size() != 1 || lead.getFirstStep().heatReq != 800
                || lead.getFirstStep().typeProduced != HbmFluids.LEAD_HOT) {
            helper.fail("LEAD does not heat to LEAD_HOT at 800 TU"); return;
        }
        expectDouble(helper, "LEAD PWR efficiency", lead.getEfficiency(FT_Heatable.HeatingType.PWR), 0.75D);
        expectDouble(helper, "LEAD ICF efficiency", lead.getEfficiency(FT_Heatable.HeatingType.ICF), 4.0D);
        expectDouble(helper, "LEAD moderator", HbmFluids.LEAD.getTrait(FT_PWRModerator.class).getMultiplier(), 0.75D);
        FT_Heatable oilDs = HbmFluids.OIL_DS.getTrait(FT_Heatable.class);
        if (oilDs.getFirstStep().heatReq != 10 || oilDs.getFirstStep().typeProduced != HbmFluids.HOTOIL_DS) {
            helper.fail("OIL_DS does not heat to HOTOIL_DS at 10 TU"); return;
        }
        FT_Coolable bloodHot = HbmFluids.BLOOD_HOT.getTrait(FT_Coolable.class);
        if (bloodHot.coolsTo != HbmFluids.BLOOD || bloodHot.amountReq != 1 || bloodHot.amountProduced != 1
                || bloodHot.heatEnergy != 500) {
            helper.fail("BLOOD_HOT does not cool into BLOOD at 500 TU"); return;
        }
        FT_Coolable thorium = HbmFluids.THORIUM_SALT_HOT.getTrait(FT_Coolable.class);
        if (thorium.coolsTo != HbmFluids.THORIUM_SALT_DEPLETED || thorium.heatEnergy != 400) {
            helper.fail("THORIUM_SALT_HOT does not cool into the depleted salt at 400 TU"); return;
        }
        expectDouble(helper, "HEAVYWATER moderator", HbmFluids.HEAVYWATER.getTrait(FT_PWRModerator.class).getMultiplier(), 1.25D);
        expectDouble(helper, "MUG moderator", HbmFluids.MUG.getTrait(FT_PWRModerator.class).getMultiplier(), 1.15D);
        expectInt(helper, "PHEROMONE type", HbmFluids.PHEROMONE.getTrait(FT_Pheromone.class).getType(), 1);
        expectInt(helper, "PHEROMONE_M type", HbmFluids.PHEROMONE_M.getTrait(FT_Pheromone.class).getType(), 2);

        for (HbmFluid acid : new HbmFluid[]{HbmFluids.SCHRABIDIC, HbmFluids.WATZ, HbmFluids.DEATH,
                HbmFluids.SULFURIC_ACID, HbmFluids.SOURGAS, HbmFluids.SODIUM_ALUMINATE, HbmFluids.BAUXITE_SOLUTION}) {
            if (!acid.isAcid()) { helper.fail(acid.getName() + " lost its acid flag"); return; }
        }
        if (HbmFluids.LAVA.isAcid() || HbmFluids.LEAD.isAcid()) {
            helper.fail("A non-acid fluid reports the acid flag"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void familyCountTableCoversTheWholeRegistry(GameTestHelper helper) {
        Map<String, Integer> expected = new HashMap<>();
        int total = 0;
        for (String family : FAMILIES.split(";")) {
            int split = family.indexOf(':');
            int count = family.substring(split + 1).split(",").length;
            expected.put(family.substring(0, split), count);
            total += count;
        }
        if (total != 157) { helper.fail("The family table lists " + total + " fluids instead of 157"); return; }
        List<String> names = new ArrayList<>();
        for (HbmFluid fluid : HbmFluids.all()) names.add(fluid.getName());
        int listed = 0;
        for (Map.Entry<String, Integer> entry : expected.entrySet()) {
            int found = 0;
            for (String family : FAMILIES.split(";")) {
                if (!family.startsWith(entry.getKey() + ":")) continue;
                for (String name : family.substring(family.indexOf(':') + 1).split(",")) {
                    if (!names.contains(name)) { helper.fail(entry.getKey() + " lists unknown " + name); return; }
                    found++;
                }
            }
            if (found != entry.getValue()) { helper.fail(entry.getKey() + " count is " + found); return; }
            listed += found;
        }
        if (listed != HbmFluids.all().size()) {
            helper.fail("The family table covers " + listed + " of " + HbmFluids.all().size() + " fluids"); return;
        }
        helper.succeed();
    }

    private static void expectFluid(GameTestHelper helper, int id, HbmFluid fluid, String name, int color,
            int temperature, boolean gaseous, String traits) {
        if (fluid.getId() != id || !fluid.getName().equals(name) || fluid.getColor() != color
                || fluid.getTemperature() != temperature) {
            helper.fail(name + " is id/name/colour/temp " + fluid.getId() + "/" + fluid.getName() + "/"
                    + Integer.toHexString(fluid.getColor()) + "/" + fluid.getTemperature()); return;
        }
        if (fluid.hasTrait(com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Gaseous.class) != gaseous) {
            helper.fail(name + " gaseous flag is " + !gaseous); return;
        }
        String actual = traitNames(fluid);
        if (!actual.equals(traits)) {
            helper.fail(name + " has [" + actual + "], expected [" + traits + "]");
        }
    }

    private static String traitNames(HbmFluid fluid) {
        String[] names = new String[fluid.getTraits().size()];
        int index = 0;
        for (FluidTrait trait : fluid.getTraits()) names[index++] = trait.getClass().getSimpleName();
        Arrays.sort(names);
        return String.join(",", names);
    }

    private static void expectInt(GameTestHelper helper, String what, int actual, int expected) {
        if (actual != expected) helper.fail(what + " is " + actual + ", expected " + expected);
    }

    private static void expectLong(GameTestHelper helper, String what, long actual, long expected) {
        if (actual != expected) helper.fail(what + " is " + actual + ", expected " + expected);
    }

    private static void expectFloat(GameTestHelper helper, String what, Float actual, float expected) {
        if (actual == null || Float.compare(actual, expected) != 0) {
            helper.fail(what + " is " + actual + ", expected " + expected);
        }
    }

    private static void expectDouble(GameTestHelper helper, String what, double actual, double expected) {
        if (Double.compare(actual, expected) != 0) helper.fail(what + " is " + actual + ", expected " + expected);
    }
}
''' % (',\n'.join('        "%s"' % n for n in EXISTING), family_block, rows)

open(r'port-1.20.1\src\main\java\com\hbm\port\api\fluid\HbmFluidCatalogGameTests.java', 'w',
     encoding='utf-8', newline='\n').write(content)
print('wrote test, rows', len(T))
