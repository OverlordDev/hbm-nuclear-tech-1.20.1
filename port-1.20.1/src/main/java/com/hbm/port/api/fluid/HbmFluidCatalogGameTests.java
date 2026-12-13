package com.hbm.port.api.fluid;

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
        "NONE",
        "AIRBLAST",
        "FLUE",
        "WATER",
        "STEAM",
        "SPENTSTEAM",
        "OIL",
        "GAS",
        "DIESEL",
        "HOTOIL",
        "HEAVYOIL",
        "NAPHTHA",
        "LIGHTOIL",
        "PETROLEUM",
        "HYDROGEN",
        "OXYGEN",
        "NITRIC_ACID",
        "FRACKSOL",
        "BITUMEN",
        "SMEAR",
        "AROMATICS",
        "UNSATURATEDS",
        "KEROSENE",
        "CRACKOIL",
        "PEROXIDE",
        "PAIN",
        "CARBONDIOXIDE",
        "SUPERHOTSTEAM",
        "COOLANT",
        "COOLANT_HOT",
        "UF6",
        "PUF6",
        "HOTSTEAM",
        "ULTRAHOTSTEAM",
        "TRITIUM",
        "PERFLUOROMETHYL",
        "PERFLUOROMETHYL_COLD",
        "PERFLUOROMETHYL_HOT",
        "AIR",
        "DEUTERIUM",
        "HELIUM3",
        "HELIUM4",
        "CHLORINE",
        "DHC",
        "BALEFIRE",
        "AMAT",
        "STELLAR_FLUX",
        "SMOKE",
        "SMOKE_LEADED",
        "SMOKE_POISON",
        "BLOOD",
        "OIL_COKER",
        "NAPHTHA_COKER",
        "GAS_COKER",
        "COALCREOSOTE",
        "WOODOIL",
        "MERCURY",
        "LYE",
        "SODIUM",
        "ETHANOL"
    };

    /** Original metaOrder family table: {@code family:NAME,NAME,...}. */
    private static final String FAMILIES = "vanilla:NONE,AIR,AIRBLAST,WATER,HEAVYWATER,HEAVYWATER_HOT,LAVA;"
        + "steams:STEAM,HOTSTEAM,SUPERHOTSTEAM,ULTRAHOTSTEAM,SPENTSTEAM;"
        + "coolants:CARBONDIOXIDE,COOLANT,COOLANT_HOT,PERFLUOROMETHYL,PERFLUOROMETHYL_COLD,PERFLUOROMETHYL_HOT,CRYOGEL,MUG,MUG_HOT,BLOOD,BLOOD_HOT,SODIUM,SODIUM_HOT,LEAD,LEAD_HOT,THORIUM_SALT,THORIUM_SALT_HOT,THORIUM_SALT_DEPLETED;"
        + "elements:HYDROGEN,DEUTERIUM,TRITIUM,HELIUM3,HELIUM4,OXYGEN,XENON,CHLORINE,MERCURY;"
        + "oilsAndFuels:OIL,OIL_DS,CRACKOIL,CRACKOIL_DS,COALOIL,OIL_COKER,HOTOIL,HOTOIL_DS,HOTCRACKOIL,HOTCRACKOIL_DS,HEAVYOIL,HEAVYOIL_VACUUM,NAPHTHA,NAPHTHA_DS,NAPHTHA_CRACK,NAPHTHA_COKER,REFORMATE,LIGHTOIL,LIGHTOIL_DS,LIGHTOIL_CRACK,LIGHTOIL_VACUUM,BITUMEN,SMEAR,HEATINGOIL,HEATINGOIL_VACUUM,RECLAIMED,LUBRICANT,FLUE,GAS,GAS_COKER,PETROLEUM,SOURGAS,LPG,SYNGAS,OXYHYDROGEN,AROMATICS,UNSATURATEDS,XYLENE,REFORMGAS,DIESEL,DIESEL_REFORM,DIESEL_CRACK,DIESEL_CRACK_REFORM,KEROSENE,KEROSENE_REFORM,PETROIL,PETROIL_LEADED,GASOLINE,GASOLINE_LEADED,COALGAS,COALGAS_LEADED,COALCREOSOTE,WOODOIL,BIOGAS,BIOFUEL,ETHANOL,FISHOIL,SUNFLOWEROIL,NITAN,DHC,BALEFIRE;"
        + "processing:SALIENT,SEEDSLURRY,COLLOID,VITRIOL,SLOP,IONGEL,PEROXIDE,SULFURIC_ACID,NITRIC_ACID,SOLVENT,RADIOSOLVENT,SCHRABIDIC,UF6,PUF6,SAS3,PAIN,DEATH,WATZ,REDMUD,FULLERENE,EGG,CHOLESTEROL,CHLOROCALCITE_SOLUTION,CHLOROCALCITE_MIX,CHLOROCALCITE_CLEANED,POTASSIUM_CHLORIDE,CALCIUM_CHLORIDE,CALCIUM_SOLUTION,SODIUM_ALUMINATE,BAUXITE_SOLUTION,ALUMINA,TITANIUM_TETRACHLORIDE,CONCRETE;"
        + "solutions:FRACKSOL,LYE;"
        + "toxins:PHOSGENE,MUSTARDGAS,ESTRADIOL,NITROGLYCERIN;"
        + "antimatter:AMAT,ASCHRAB;"
        + "waste:WASTEFLUID,WASTEGAS;"
        + "garbage:XPJUICE,ENDERJUICE;"
        + "stellar:STELLAR_FLUX;"
        + "plasma:PLASMA_DT,PLASMA_HD,PLASMA_HT,PLASMA_DH3,PLASMA_XM,PLASMA_BF;"
        + "smoke:SMOKE,SMOKE_LEADED,SMOKE_POISON;"
        + "pheromones:PHEROMONE,PHEROMONE_M;";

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
        expectFluid(helper, 60, HbmFluids.LAVA, "LAVA", 0xFF3300, 1_200, false, "FT_Liquid,FT_Viscous");
        expectFluid(helper, 61, HbmFluids.HEATINGOIL, "HEATINGOIL", 0x211806, HbmFluid.ROOM_TEMPERATURE, false, "FT_Combustible,FT_Flammable,FT_Liquid,FT_Polluting,FT_Viscous");
        expectFluid(helper, 62, HbmFluids.RECLAIMED, "RECLAIMED", 0x332B22, HbmFluid.ROOM_TEMPERATURE, false, "FT_Combustible,FT_Flammable,FT_Liquid,FT_Polluting,FT_Viscous");
        expectFluid(helper, 63, HbmFluids.PETROIL, "PETROIL", 0x44413D, HbmFluid.ROOM_TEMPERATURE, false, "FT_Combustible,FT_Flammable,FT_Liquid,FT_Polluting");
        expectFluid(helper, 64, HbmFluids.LUBRICANT, "LUBRICANT", 0x606060, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid,FT_Polluting");
        expectFluid(helper, 65, HbmFluids.LPG, "LPG", 0x4747EA, HbmFluid.ROOM_TEMPERATURE, false, "FT_Combustible,FT_Flammable,FT_Liquid,FT_Polluting");
        expectFluid(helper, 66, HbmFluids.BIOGAS, "BIOGAS", 0xBFD37C, HbmFluid.ROOM_TEMPERATURE, true, "FT_Flammable,FT_Gaseous,FT_Polluting");
        expectFluid(helper, 67, HbmFluids.BIOFUEL, "BIOFUEL", 0xEEF274, HbmFluid.ROOM_TEMPERATURE, false, "FT_Combustible,FT_Flammable,FT_Liquid,FT_Polluting");
        expectFluid(helper, 68, HbmFluids.NITAN, "NITAN", 0x8018AD, HbmFluid.ROOM_TEMPERATURE, false, "FT_Combustible,FT_Flammable,FT_Liquid,FT_Polluting");
        expectFluid(helper, 69, HbmFluids.SAS3, "SAS3", 0x4FFFFC, HbmFluid.ROOM_TEMPERATURE, false, "FT_Corrosive,FT_Liquid,FT_VentRadiation");
        expectFluid(helper, 70, HbmFluids.SCHRABIDIC, "SCHRABIDIC", 0x006B6B, HbmFluid.ROOM_TEMPERATURE, false, "FT_Corrosive,FT_Liquid,FT_Poison,FT_VentRadiation");
        expectFluid(helper, 71, HbmFluids.ASCHRAB, "ASCHRAB", 0xB50000, HbmFluid.ROOM_TEMPERATURE, true, "FT_Amat,FT_Gaseous");
        expectFluid(helper, 72, HbmFluids.WATZ, "WATZ", 0x86653E, HbmFluid.ROOM_TEMPERATURE, false, "FT_Corrosive,FT_Liquid,FT_Polluting,FT_VentRadiation,FT_Viscous");
        expectFluid(helper, 73, HbmFluids.CRYOGEL, "CRYOGEL", 0x32FFFF, -170, false, "FT_Liquid,FT_Viscous");
        expectFluid(helper, 74, HbmFluids.XENON, "XENON", 0xBA45E8, HbmFluid.ROOM_TEMPERATURE, true, "FT_Gaseous");
        expectFluid(helper, 75, HbmFluids.WASTEFLUID, "WASTEFLUID", 0x544400, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid,FT_NoContainer,FT_VentRadiation,FT_Viscous");
        expectFluid(helper, 76, HbmFluids.WASTEGAS, "WASTEGAS", 0xB8B8B8, HbmFluid.ROOM_TEMPERATURE, true, "FT_Gaseous,FT_NoContainer,FT_VentRadiation");
        expectFluid(helper, 77, HbmFluids.GASOLINE, "GASOLINE", 0x445772, HbmFluid.ROOM_TEMPERATURE, false, "FT_Combustible,FT_Flammable,FT_Liquid,FT_Polluting");
        expectFluid(helper, 78, HbmFluids.COALGAS, "COALGAS", 0x445772, HbmFluid.ROOM_TEMPERATURE, false, "FT_Combustible,FT_Flammable,FT_Liquid,FT_Polluting");
        expectFluid(helper, 79, HbmFluids.PLASMA_DT, "PLASMA_DT", 0xF7AFDE, 3_250, false, "FT_NoContainer,FT_NoID,FT_Plasma");
        expectFluid(helper, 80, HbmFluids.PLASMA_HD, "PLASMA_HD", 0xF0ADF4, 2_500, false, "FT_NoContainer,FT_NoID,FT_Plasma");
        expectFluid(helper, 81, HbmFluids.PLASMA_HT, "PLASMA_HT", 0xD1ABF2, 3_000, false, "FT_NoContainer,FT_NoID,FT_Plasma");
        expectFluid(helper, 82, HbmFluids.PLASMA_XM, "PLASMA_XM", 0xC6A5FF, 4_250, false, "FT_NoContainer,FT_NoID,FT_Plasma");
        expectFluid(helper, 83, HbmFluids.PLASMA_BF, "PLASMA_BF", 0xA7F1A3, 8_500, false, "FT_NoContainer,FT_NoID,FT_Plasma");
        expectFluid(helper, 84, HbmFluids.PLASMA_DH3, "PLASMA_DH3", 0xFF83AA, 3_480, false, "FT_NoContainer,FT_NoID,FT_Plasma");
        expectFluid(helper, 85, HbmFluids.DEATH, "DEATH", 0x717A88, 300, false, "FT_Corrosive,FT_LeadContainer,FT_Liquid,FT_Poison,FT_Viscous");
        expectFluid(helper, 86, HbmFluids.HEAVYWATER, "HEAVYWATER", 0x00A0B0, HbmFluid.ROOM_TEMPERATURE, false, "FT_Heatable,FT_Liquid,FT_PWRModerator");
        expectFluid(helper, 87, HbmFluids.COALOIL, "COALOIL", 0x020202, HbmFluid.ROOM_TEMPERATURE, false, "FT_Flammable,FT_Liquid,FT_Polluting,FT_Viscous");
        expectFluid(helper, 88, HbmFluids.HOTCRACKOIL, "HOTCRACKOIL", 0x300900, 350, false, "FT_Coolable,FT_Liquid,FT_Polluting,FT_Viscous");
        expectFluid(helper, 89, HbmFluids.NAPHTHA_CRACK, "NAPHTHA_CRACK", 0x595744, HbmFluid.ROOM_TEMPERATURE, false, "FT_Combustible,FT_Flammable,FT_Liquid,FT_Polluting,FT_Viscous");
        expectFluid(helper, 90, HbmFluids.LIGHTOIL_CRACK, "LIGHTOIL_CRACK", 0x8C7451, HbmFluid.ROOM_TEMPERATURE, false, "FT_Combustible,FT_Flammable,FT_Liquid,FT_Polluting");
        expectFluid(helper, 91, HbmFluids.DIESEL_CRACK, "DIESEL_CRACK", 0xF2EED5, HbmFluid.ROOM_TEMPERATURE, false, "FT_Combustible,FT_Flammable,FT_Liquid,FT_Polluting");
        expectFluid(helper, 92, HbmFluids.SALIENT, "SALIENT", 0x457F2D, HbmFluid.ROOM_TEMPERATURE, false, "FT_Delicious,FT_Liquid,FT_Viscous");
        expectFluid(helper, 93, HbmFluids.XPJUICE, "XPJUICE", 0xBBFF09, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid,FT_Viscous");
        expectFluid(helper, 94, HbmFluids.ENDERJUICE, "ENDERJUICE", 0x127766, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid");
        expectFluid(helper, 95, HbmFluids.PETROIL_LEADED, "PETROIL_LEADED", 0x44413D, HbmFluid.ROOM_TEMPERATURE, false, "FT_Combustible,FT_Flammable,FT_Liquid,FT_Polluting");
        expectFluid(helper, 96, HbmFluids.GASOLINE_LEADED, "GASOLINE_LEADED", 0x445772, HbmFluid.ROOM_TEMPERATURE, false, "FT_Combustible,FT_Flammable,FT_Liquid,FT_Polluting");
        expectFluid(helper, 97, HbmFluids.COALGAS_LEADED, "COALGAS_LEADED", 0x445772, HbmFluid.ROOM_TEMPERATURE, false, "FT_Combustible,FT_Flammable,FT_Liquid,FT_Polluting");
        expectFluid(helper, 98, HbmFluids.SULFURIC_ACID, "SULFURIC_ACID", 0xB0AA64, HbmFluid.ROOM_TEMPERATURE, false, "FT_Corrosive,FT_Liquid");
        expectFluid(helper, 99, HbmFluids.MUG, "MUG", 0x4B2D28, HbmFluid.ROOM_TEMPERATURE, false, "FT_Delicious,FT_Heatable,FT_Liquid,FT_PWRModerator");
        expectFluid(helper, 100, HbmFluids.MUG_HOT, "MUG_HOT", 0x6B2A20, 500, false, "FT_Coolable,FT_Delicious,FT_Liquid");
        expectFluid(helper, 101, HbmFluids.SEEDSLURRY, "SEEDSLURRY", 0x7CC35E, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid,FT_Viscous");
        expectFluid(helper, 102, HbmFluids.SOLVENT, "SOLVENT", 0xE4E3EF, HbmFluid.ROOM_TEMPERATURE, false, "FT_Corrosive,FT_Liquid");
        expectFluid(helper, 103, HbmFluids.BLOOD_HOT, "BLOOD_HOT", 0xF22419, 666, false, "FT_Coolable,FT_Liquid,FT_Viscous");
        expectFluid(helper, 104, HbmFluids.SYNGAS, "SYNGAS", 0x131313, HbmFluid.ROOM_TEMPERATURE, true, "FT_Gaseous");
        expectFluid(helper, 105, HbmFluids.OXYHYDROGEN, "OXYHYDROGEN", 0x483FC1, HbmFluid.ROOM_TEMPERATURE, true, "FT_Gaseous");
        expectFluid(helper, 106, HbmFluids.RADIOSOLVENT, "RADIOSOLVENT", 0xA4D7DD, HbmFluid.ROOM_TEMPERATURE, false, "FT_Corrosive,FT_Liquid");
        expectFluid(helper, 107, HbmFluids.HEAVYOIL_VACUUM, "HEAVYOIL_VACUUM", 0x131214, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid,FT_Polluting,FT_Viscous");
        expectFluid(helper, 108, HbmFluids.REFORMATE, "REFORMATE", 0x835472, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid,FT_Polluting,FT_Viscous");
        expectFluid(helper, 109, HbmFluids.LIGHTOIL_VACUUM, "LIGHTOIL_VACUUM", 0x8C8851, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid,FT_Polluting");
        expectFluid(helper, 110, HbmFluids.SOURGAS, "SOURGAS", 0xC9BE0D, HbmFluid.ROOM_TEMPERATURE, true, "FT_Corrosive,FT_Gaseous,FT_Poison,FT_Polluting");
        expectFluid(helper, 111, HbmFluids.XYLENE, "XYLENE", 0x5C4E76, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid,FT_Polluting,FT_Viscous");
        expectFluid(helper, 112, HbmFluids.HEATINGOIL_VACUUM, "HEATINGOIL_VACUUM", 0x211D06, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid,FT_Polluting,FT_Viscous");
        expectFluid(helper, 113, HbmFluids.DIESEL_REFORM, "DIESEL_REFORM", 0xCDC3C6, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid,FT_Polluting");
        expectFluid(helper, 114, HbmFluids.DIESEL_CRACK_REFORM, "DIESEL_CRACK_REFORM", 0xCDC3CC, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid,FT_Polluting");
        expectFluid(helper, 115, HbmFluids.KEROSENE_REFORM, "KEROSENE_REFORM", 0xFFA5F3, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid,FT_Polluting");
        expectFluid(helper, 116, HbmFluids.REFORMGAS, "REFORMGAS", 0x6362AE, HbmFluid.ROOM_TEMPERATURE, true, "FT_Gaseous,FT_Polluting");
        expectFluid(helper, 117, HbmFluids.COLLOID, "COLLOID", 0x787878, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid,FT_Viscous");
        expectFluid(helper, 118, HbmFluids.PHOSGENE, "PHOSGENE", 0xCFC4A4, HbmFluid.ROOM_TEMPERATURE, true, "FT_Gaseous,FT_Polluting");
        expectFluid(helper, 119, HbmFluids.MUSTARDGAS, "MUSTARDGAS", 0xBAB572, HbmFluid.ROOM_TEMPERATURE, true, "FT_Gaseous,FT_Polluting");
        expectFluid(helper, 120, HbmFluids.IONGEL, "IONGEL", 0xB8FFFF, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid,FT_Viscous");
        expectFluid(helper, 121, HbmFluids.EGG, "EGG", 0xD2C273, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid");
        expectFluid(helper, 122, HbmFluids.CHOLESTEROL, "CHOLESTEROL", 0xD6D2BD, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid");
        expectFluid(helper, 123, HbmFluids.ESTRADIOL, "ESTRADIOL", 0xCDD5D8, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid");
        expectFluid(helper, 124, HbmFluids.FISHOIL, "FISHOIL", 0x4B4A45, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid,FT_Polluting");
        expectFluid(helper, 125, HbmFluids.SUNFLOWEROIL, "SUNFLOWEROIL", 0xCBAD45, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid,FT_Polluting");
        expectFluid(helper, 126, HbmFluids.NITROGLYCERIN, "NITROGLYCERIN", 0x92ACA6, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid");
        expectFluid(helper, 127, HbmFluids.REDMUD, "REDMUD", 0xD85638, HbmFluid.ROOM_TEMPERATURE, false, "FT_Corrosive,FT_Flammable,FT_LeadContainer,FT_Liquid,FT_Polluting,FT_Viscous");
        expectFluid(helper, 128, HbmFluids.CHLOROCALCITE_SOLUTION, "CHLOROCALCITE_SOLUTION", 0x808080, HbmFluid.ROOM_TEMPERATURE, false, "FT_Corrosive,FT_Liquid,FT_NoContainer");
        expectFluid(helper, 129, HbmFluids.CHLOROCALCITE_MIX, "CHLOROCALCITE_MIX", 0x808080, HbmFluid.ROOM_TEMPERATURE, false, "FT_Corrosive,FT_Liquid,FT_NoContainer");
        expectFluid(helper, 130, HbmFluids.CHLOROCALCITE_CLEANED, "CHLOROCALCITE_CLEANED", 0x808080, HbmFluid.ROOM_TEMPERATURE, false, "FT_Corrosive,FT_Liquid,FT_NoContainer");
        expectFluid(helper, 131, HbmFluids.POTASSIUM_CHLORIDE, "POTASSIUM_CHLORIDE", 0x808080, HbmFluid.ROOM_TEMPERATURE, false, "FT_Corrosive,FT_Liquid,FT_NoContainer");
        expectFluid(helper, 132, HbmFluids.CALCIUM_CHLORIDE, "CALCIUM_CHLORIDE", 0x808080, HbmFluid.ROOM_TEMPERATURE, false, "FT_Corrosive,FT_Liquid,FT_NoContainer");
        expectFluid(helper, 133, HbmFluids.CALCIUM_SOLUTION, "CALCIUM_SOLUTION", 0x808080, HbmFluid.ROOM_TEMPERATURE, false, "FT_Corrosive,FT_Liquid,FT_NoContainer");
        expectFluid(helper, 134, HbmFluids.HEAVYWATER_HOT, "HEAVYWATER_HOT", 0x4D007B, 600, false, "FT_Coolable,FT_Liquid,FT_Viscous");
        expectFluid(helper, 135, HbmFluids.SODIUM_HOT, "SODIUM_HOT", 0xE2ADC1, 1_200, false, "FT_Coolable,FT_Liquid,FT_Viscous");
        expectFluid(helper, 136, HbmFluids.THORIUM_SALT, "THORIUM_SALT", 0x7A5542, 800, false, "FT_Corrosive,FT_Heatable,FT_Liquid,FT_PWRModerator,FT_Viscous");
        expectFluid(helper, 137, HbmFluids.THORIUM_SALT_HOT, "THORIUM_SALT_HOT", 0x3E3627, 1_600, false, "FT_Coolable,FT_Corrosive,FT_Liquid,FT_Viscous");
        expectFluid(helper, 138, HbmFluids.THORIUM_SALT_DEPLETED, "THORIUM_SALT_DEPLETED", 0x302D1C, 800, false, "FT_Corrosive,FT_Liquid,FT_Viscous");
        expectFluid(helper, 139, HbmFluids.FULLERENE, "FULLERENE", 0xFF7FED, HbmFluid.ROOM_TEMPERATURE, false, "FT_Corrosive,FT_Liquid,FT_Polluting");
        expectFluid(helper, 140, HbmFluids.PHEROMONE, "PHEROMONE", 0x5FA6E8, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid,FT_Pheromone");
        expectFluid(helper, 141, HbmFluids.PHEROMONE_M, "PHEROMONE_M", 0x48C9B0, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid,FT_Pheromone");
        expectFluid(helper, 142, HbmFluids.OIL_DS, "OIL_DS", 0x121212, HbmFluid.ROOM_TEMPERATURE, false, "FT_Heatable,FT_Liquid,FT_Polluting,FT_Viscous");
        expectFluid(helper, 143, HbmFluids.HOTOIL_DS, "HOTOIL_DS", 0x3F180F, 350, false, "FT_Coolable,FT_Liquid,FT_Polluting,FT_Viscous");
        expectFluid(helper, 144, HbmFluids.CRACKOIL_DS, "CRACKOIL_DS", 0x2A1C11, HbmFluid.ROOM_TEMPERATURE, false, "FT_Heatable,FT_Liquid,FT_Polluting,FT_Viscous");
        expectFluid(helper, 145, HbmFluids.HOTCRACKOIL_DS, "HOTCRACKOIL_DS", 0x3A1A28, 350, false, "FT_Coolable,FT_Liquid,FT_Polluting,FT_Viscous");
        expectFluid(helper, 146, HbmFluids.NAPHTHA_DS, "NAPHTHA_DS", 0x63614E, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid,FT_Polluting,FT_Viscous");
        expectFluid(helper, 147, HbmFluids.LIGHTOIL_DS, "LIGHTOIL_DS", 0x63543E, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid,FT_Polluting");
        expectFluid(helper, 148, HbmFluids.VITRIOL, "VITRIOL", 0x6E5222, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid,FT_Viscous");
        expectFluid(helper, 149, HbmFluids.SLOP, "SLOP", 0x929D45, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid,FT_Viscous");
        expectFluid(helper, 150, HbmFluids.LEAD, "LEAD", 0x666672, 350, false, "FT_Heatable,FT_Liquid,FT_PWRModerator,FT_Viscous");
        expectFluid(helper, 151, HbmFluids.LEAD_HOT, "LEAD_HOT", 0x776563, 1_500, false, "FT_Coolable,FT_Liquid,FT_Viscous");
        expectFluid(helper, 152, HbmFluids.SODIUM_ALUMINATE, "SODIUM_ALUMINATE", 0xFFD191, HbmFluid.ROOM_TEMPERATURE, false, "FT_Corrosive,FT_Liquid");
        expectFluid(helper, 153, HbmFluids.BAUXITE_SOLUTION, "BAUXITE_SOLUTION", 0xE2560F, HbmFluid.ROOM_TEMPERATURE, false, "FT_Corrosive,FT_Liquid,FT_Viscous");
        expectFluid(helper, 154, HbmFluids.ALUMINA, "ALUMINA", 0xDDFFFF, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid");
        expectFluid(helper, 155, HbmFluids.CONCRETE, "CONCRETE", 0xA2A2A2, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid");
        expectFluid(helper, 156, HbmFluids.TITANIUM_TETRACHLORIDE, "TITANIUM_TETRACHLORIDE", 0xDBF796, HbmFluid.ROOM_TEMPERATURE, false, "FT_Liquid");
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
