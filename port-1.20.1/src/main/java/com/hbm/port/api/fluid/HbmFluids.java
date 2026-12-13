package com.hbm.port.api.fluid;

import com.hbm.port.api.fluid.trait.FT_Combustible;
import com.hbm.port.api.fluid.trait.FT_Combustible.FuelGrade;
import com.hbm.port.api.fluid.trait.FT_Coolable;
import com.hbm.port.api.fluid.trait.FT_Coolable.CoolingType;
import com.hbm.port.api.fluid.trait.FT_Corrosive;
import com.hbm.port.api.fluid.trait.FT_Flammable;
import com.hbm.port.api.fluid.trait.FT_Heatable;
import com.hbm.port.api.fluid.trait.FT_Heatable.HeatingType;
import com.hbm.port.api.fluid.trait.FT_Poison;
import com.hbm.port.api.fluid.trait.FT_Polluting;
import com.hbm.port.api.fluid.trait.FT_VentRadiation;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Gaseous;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Gaseous_ART;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Liquid;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_NoContainer;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Unsiphonable;
import com.hbm.port.api.fluid.trait.FluidTraitSimple.FT_Viscous;
import com.hbm.port.api.fluid.trait.PollutionType;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Registry of the types used by the UNINOS fluid network: port of the type table and the trait
 * pass of {@code com.hbm.inventory.fluid.Fluids}, restricted to the fluids stage 1 needs.
 *
 * <p>{@link #NONE}, {@link #AIRBLAST}, {@link #FLUE}, {@link #WATER}, {@link #STEAM},
 * {@link #SPENTSTEAM}, {@link #OIL}, {@link #GAS}, {@link #DIESEL} and the five oil fractions
 * {@link #HOTOIL}, {@link #HEAVYOIL}, {@link #NAPHTHA}, {@link #LIGHTOIL} and {@link #PETROLEUM}
 * exist, plus the three electrolyser fluids {@link #HYDROGEN}, {@link #OXYGEN} and
 * {@link #NITRIC_ACID}, the mixer output {@link #FRACKSOL}, the two fractioning tower products
 * {@link #BITUMEN} and {@link #SMEAR} and the four catalytic cracking fluids
 * {@link #AROMATICS}, {@link #UNSATURATEDS}, {@link #KEROSENE} and {@link #CRACKOIL}, the two
 * ZIRNOX fluids {@link #CARBONDIOXIDE} and {@link #SUPERHOTSTEAM}, the RBMK steam stages
 * {@link #HOTSTEAM} and {@link #ULTRAHOTSTEAM}, the outgasser gas {@link #TRITIUM} and the
 * perfluoromethyl coolant trio {@link #PERFLUOROMETHYL}, {@link #PERFLUOROMETHYL_COLD} and
 * {@link #PERFLUOROMETHYL_HOT}. Adding the
 * full 1.7.10 table would
 * register ~150 ids that no ported machine can use yet; further fluids are added together with the
 * machines that consume them. Ids are assigned in declaration order and never reused, so
 * {@link #NONE} is 0, {@link #AIRBLAST} is
 * 1, {@link #FLUE} is 2, {@link #WATER} is 3, {@link #STEAM} is 4, {@link #SPENTSTEAM} is 5,
 * {@link #OIL} is 6, {@link #GAS} is 7, {@link #DIESEL} is 8, {@link #HOTOIL} is 9,
 * {@link #HEAVYOIL} is 10, {@link #NAPHTHA} is 11, {@link #LIGHTOIL} is 12, {@link #PETROLEUM} is
 * 13, {@link #HYDROGEN} is 14, {@link #OXYGEN} is 15, {@link #NITRIC_ACID} is 16,
 * {@link #FRACKSOL} is 17, {@link #BITUMEN} is 18, {@link #SMEAR} is 19,
 * {@link #AROMATICS} is 20, {@link #UNSATURATEDS} is 21, {@link #KEROSENE} is 22,
 * {@link #CRACKOIL} is 23, {@link #PEROXIDE} is 24, {@link #PAIN} is 25,
 * {@link #CARBONDIOXIDE} is 26, {@link #SUPERHOTSTEAM} is 27, {@link #COOLANT} is 28,
 * {@link #COOLANT_HOT} is 29, {@link #UF6} is 30, {@link #PUF6} is 31, {@link #HOTSTEAM} is 32,
 * {@link #ULTRAHOTSTEAM} is 33, {@link #TRITIUM} is 34, {@link #PERFLUOROMETHYL} is 35,
 * {@link #PERFLUOROMETHYL_COLD} is 36 and {@link #PERFLUOROMETHYL_HOT} is 37. DIESEL, the oil
 * fractions, the electrolyser fluids, the fractioning products and the cracking fluids are
 * appended instead of taking their original table slots so the ids of the already-ported fluids
 * stay stable; the two ZIRNOX coolant types are appended after PAIN for the same reason.
 * The fusion fluids appended by the fusion slice are {@link #AIR} 38, {@link #DEUTERIUM} 39,
 * {@link #HELIUM3} 40, {@link #HELIUM4} 41, {@link #CHLORINE} 42, {@link #DHC} 43,
 * {@link #BALEFIRE} 44, {@link #AMAT} 45 and {@link #STELLAR_FLUX} 46. The three smoke-buffer
 * types appended for the pollution slice are {@link #SMOKE} 47, {@link #SMOKE_LEADED} 48 and
 * {@link #SMOKE_POISON} 49. The turbofan's gore tank uses {@link #BLOOD}, appended as id 50.</p>
 *
 * <p>Traits are applied from the original constructor table and the later {@code setupCustom}
 * pass, with the original values. Water keeps its {@code eff_steam_boil} 1.0 and
 * {@code eff_steam_heatex} 0.25 and steam its {@code eff_steam_turbine} 1.0 and
 * {@code eff_steam_cool} 0.5. The three higher-pressure WATER heating steps remain out of the
 * trait table because the ported heat-boiler contract expects exactly one step; the RBMK boiler
 * performs those stages with its own original compressor arithmetic instead. The HOTSTEAM,
 * SUPERHOTSTEAM and ULTRAHOTSTEAM cooling steps and the perfluoromethyl heating/cooling steps are
 * present with the original values. OIL now heats to HOTOIL (10 TU per 1 mB, 1 mB out) and HOTOIL
 * cools back to OIL in the heat exchanger, because the refinery needs the hot crude type.
 * AIRBLAST itself is only GASEOUS in the original; the 5 TU/1 mB AIR -> AIRBLAST heating step
 * belongs to {@code Fluids.AIR}, which is not ported.</p>
 *
 * <p>This is not the Forge fluid registry. {@code com.hbm.port.fluid.HbmFluids} registers the
 * Forge {@code Fluid}/{@code FluidType} objects used by the blast furnace and by external pipes;
 * this class is the internal id used by {@link com.hbm.port.fluid.HbmFluidTank}, the network keys
 * and the duct NBT. The two layers are intentionally independent until a barrel/machine bridge
 * maps one onto the other.</p>
 */
public final class HbmFluids {
    private static final List<HbmFluid> FLUIDS = new ArrayList<>();
    private static final Map<Integer, HbmFluid> BY_ID = new HashMap<>();
    private static final Map<String, HbmFluid> BY_NAME = new HashMap<>();

    /** {@code Fluids.NONE}, colour and all; networks are never created for it. */
    public static final HbmFluid NONE = create("NONE", 0x888888, HbmFluid.ROOM_TEMPERATURE);
    /** {@code Fluids.AIRBLAST}: hot blast air for the blast furnace, GASEOUS. */
    public static final HbmFluid AIRBLAST = create("AIRBLAST", 0xFFDADA, 1_200);
    /** {@code Fluids.FLUE}: flue gas leaving the blast furnace. */
    public static final HbmFluid FLUE = create("FLUE", 0x131313, HbmFluid.ROOM_TEMPERATURE);
    /** {@code Fluids.WATER}: LIQUID, UNSIPHONABLE and the boiler/exchanger heating steps. */
    public static final HbmFluid WATER = create("WATER", 0x3333FF, HbmFluid.ROOM_TEMPERATURE);
    /** {@code Fluids.STEAM}: 100 C, GASEOUS, UNSIPHONABLE, coolable into SPENTSTEAM. */
    public static final HbmFluid STEAM = create("STEAM", 0xE5E5E5, 100);
    /**
     * {@code Fluids.SPENTSTEAM}: colour 0x445772, room temperature, NOCON and GASEOUS in the
     * original ({@code new FluidType("SPENTSTEAM", 0x445772, 2, 0, 0, NONE)} with no
     * {@code setTemp}, so it keeps {@code FluidType.ROOM_TEMPERATURE}).
     */
    public static final HbmFluid SPENTSTEAM = create("SPENTSTEAM", 0x445772, HbmFluid.ROOM_TEMPERATURE);
    /** {@code Fluids.OIL}: FT_Flammable(10,000), LIQUID, VISCOUS, P_OIL, heating to HOTOIL. */
    public static final HbmFluid OIL = create("OIL", 0x020202, HbmFluid.ROOM_TEMPERATURE);
    /** {@code Fluids.GAS}: FT_Flammable(10,000), GASEOUS and P_GAS. */
    public static final HbmFluid GAS = create("GAS", 0xFFFEED, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.DIESEL}: colour 0xf2eed5, room temperature, FT_Flammable(200,000),
     * FT_Combustible(HIGH, 500,000), LIQUID and P_FUEL. Appended after GAS, id 8.
     */
    public static final HbmFluid DIESEL = create("DIESEL", 0xF2EED5, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.HOTOIL}: colour 0x300900, 350 K, LIQUID, VISCOUS, P_OIL and the
     * {@code FT_Coolable(OIL, 1, 1, 10)} heat-exchanger step. Id 9, appended after DIESEL so the
     * ids of the earlier fluids stay stable.
     */
    public static final HbmFluid HOTOIL = create("HOTOIL", 0x300900, 350);
    /**
     * {@code Fluids.HEAVYOIL}: colour 0x141312, room temperature, FT_Flammable(50,000),
     * FT_Combustible(LOW, 25,000), LIQUID, VISCOUS and P_OIL. Id 10.
     */
    public static final HbmFluid HEAVYOIL = create("HEAVYOIL", 0x141312, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.NAPHTHA}: colour 0x595744, room temperature, FT_Flammable(125,000),
     * FT_Combustible(MEDIUM, 200,000), LIQUID, VISCOUS and P_FUEL. Id 11.
     */
    public static final HbmFluid NAPHTHA = create("NAPHTHA", 0x595744, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.LIGHTOIL}: colour 0x8c7451, room temperature, FT_Flammable(200,000),
     * FT_Combustible(MEDIUM, 500,000), LIQUID and P_FUEL. Id 12.
     */
    public static final HbmFluid LIGHTOIL = create("LIGHTOIL", 0x8C7451, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.PETROLEUM}: colour 0x7cb7c9, room temperature, FT_Flammable(25,000), GASEOUS
     * and P_GAS. Id 13.
     */
    public static final HbmFluid PETROLEUM = create("PETROLEUM", 0x7CB7C9, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.HYDROGEN}: colour 0x4286f4, temperature -260, FT_Flammable(5,000),
     * FT_Combustible(HIGH, 10,000), LIQUID and EVAP. Id 14, appended after PETROLEUM.
     */
    public static final HbmFluid HYDROGEN = create("HYDROGEN", 0x4286F4, -260);
    /**
     * {@code Fluids.OXYGEN}: colour 0x98bdf9, temperature -100, LIQUID and EVAP. Id 15.
     */
    public static final HbmFluid OXYGEN = create("OXYGEN", 0x98BDF9, -100);
    /**
     * {@code Fluids.NITRIC_ACID}: colour 0xBB7A1E, room temperature, LIQUID, FT_Corrosive(60) and
     * FT_Polluting().release(POISON, POISON_EXTREME). Id 16.
     */
    public static final HbmFluid NITRIC_ACID = create("NITRIC_ACID", 0xBB7A1E, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.FRACKSOL}: colour 0x798A6B, room temperature, the original
     * {@code EnumSymbol.ACID}, FT_Corrosive(15), FT_Poison(false, 0), LIQUID and VISCOUS. Id 17,
     * appended after NITRIC_ACID; it is the industrial mixer's only ported output.
     */
    public static final HbmFluid FRACKSOL = create("FRACKSOL", 0x798A6B, HbmFluid.ROOM_TEMPERATURE).withAcid();
    /**
     * {@code Fluids.BITUMEN}: colour 0x1f2426, room temperature, LIQUID, VISCOUS and P_OIL. Id 18,
     * the heavy output of the fractioning tower. The original canister colour 0x5A5877 belongs to
     * the unported container item layer.
     */
    public static final HbmFluid BITUMEN = create("BITUMEN", 0x1F2426, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.SMEAR}: colour 0x190f01, room temperature, FT_Flammable(50,000), LIQUID,
     * VISCOUS and P_OIL. Id 19, the light output of the fractioning tower. The constructor value
     * 50,000 is used, like HEAVYOIL in this port; the later {@code registerCalculatedFuel} pass,
     * which would replace it with 82,500/103,000, is omitted together with the unported fuel
     * registry. The original canister colour 0x624F3B belongs to the unported container layer.
     */
    public static final HbmFluid SMEAR = create("SMEAR", 0x190F01, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.AROMATICS}: colour 0x68A09A, room temperature, FT_Flammable(25,000), LIQUID,
     * VISCOUS and P_GAS. Id 20, the light product of the BITUMEN cracking pair. The original
     * {@code CD_Gastank} colour pair (0x68A09A, 0xEDCF27) belongs to the unported container layer.
     */
    public static final HbmFluid AROMATICS = create("AROMATICS", 0x68A09A, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.UNSATURATEDS}: colour 0x628FAE, room temperature, FT_Flammable(1,000,000),
     * GASEOUS and P_GAS. Id 21, the light product of the GAS cracking pair. The original comment
     * notes that acetylene burns as hot as satan's asshole; the constructor value 1,000,000 is the
     * one carried here, the later {@code registerCalculatedFuel} pass is omitted with the unported
     * fuel registry.
     */
    public static final HbmFluid UNSATURATEDS = create("UNSATURATEDS", 0x628FAE, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.KEROSENE}: colour 0xffa5d2, room temperature, FT_Flammable(300,000),
     * FT_Combustible(AERO, 1,250,000), LIQUID and P_FUEL. Id 22, the light product of the DIESEL
     * cracking pair and the input of the single-output KEROSENE entry.
     */
    public static final HbmFluid KEROSENE = create("KEROSENE", 0xFFA5D2, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.CRACKOIL}: colour 0x020202, room temperature, FT_Flammable(10,000), LIQUID,
     * VISCOUS and P_OIL. Id 23, the heavy product of the OIL cracking pair. The original
     * {@code setupCustom} pass adds an {@code FT_Heatable} step to HOTCRACKOIL
     * ({@code 10 TU, 1 mB in, 1 mB out}); that target fluid is not ported, so the step is omitted
     * like the other steps whose produced fluid does not exist yet.
     */
    public static final HbmFluid CRACKOIL = create("CRACKOIL", 0x020202, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.PEROXIDE}: colour 0xfff7aa, room temperature, the original
     * {@code EnumSymbol.OXIDIZER}, FT_Corrosive(40) and LIQUID. Id 24, the acid used by the coltan
     * cleaning and crystal steps.
     */
    public static final HbmFluid PEROXIDE = create("PEROXIDE", 0xFFF7AA, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.PAIN}: colour 0x938541, temperature 300, the original {@code EnumSymbol.ACID},
     * FT_Corrosive(30), FT_Poison(true, 2), LIQUID and VISCOUS. Id 25, the tantalite solution of
     * {@code chem.coltanpain}.
     */
    public static final HbmFluid PAIN = create("PAIN", 0x938541, 300).withAcid();
    /**
     * {@code Fluids.CARBONDIOXIDE}: colour 0x404040, room temperature, the original
     * {@code EnumSymbol.ASPHYXIANT}, GASEOUS and FT_Polluting(POISON, POISON_MINOR). Id 26, the
     * heat-transfer medium of the ZIRNOX reactor.
     */
    public static final HbmFluid CARBONDIOXIDE = create("CARBONDIOXIDE", 0x404040, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.SUPERHOTSTEAM}: colour 0xE7B7B7, 450 K, GASEOUS, UNSIPHONABLE and the
     * {@code FT_Coolable(HOTSTEAM, 1, 10, 18)} turbine/heat-exchanger step. Id 27, the ZIRNOX
     * reactor's steam output and the third RBMK boiler stage.
     */
    public static final HbmFluid SUPERHOTSTEAM = create("SUPERHOTSTEAM", 0xE7B7B7, 450);
    /**
     * {@code Fluids.COOLANT}: colour 0xd8fcff, LIQUID and the original
     * {@code FT_Heatable} with PWR, heat-exchanger and ICF efficiencies of 1.0 and the
     * 300 TU / 1 mB step to COOLANT_HOT. Id 28, appended after SUPERHOTSTEAM so the earlier ids
     * stay stable. This is the PWR controller's default cold coolant.
     */
    public static final HbmFluid COOLANT = create("COOLANT", 0xD8FCFF, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.COOLANT_HOT}: colour 0x99525E, 600 K, LIQUID and the original
     * {@code FT_Coolable(COOLANT, 1, 1, 300)} heat-exchanger step. Id 29; the PWR controller's
     * default hot output.
     */
    public static final HbmFluid COOLANT_HOT = create("COOLANT_HOT", 0x99525E, 600);
    /**
     * {@code Fluids.UF6}: colour 0xD1CEBE, room temperature, GASEOUS, FT_VentRadiation(0.2) and
     * FT_Corrosive(15). Id 30, the chemical plant's uranium hexafluoride output. The original
     * constructor's radiation symbol and 0..5 severity values have no consumer in the port.
     */
    public static final HbmFluid UF6 = create("UF6", 0xD1CEBE, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.PUF6}: colour 0x4C4C4C, room temperature, GASEOUS, FT_VentRadiation(0.1) and
     * FT_Corrosive(15). Id 31, the chemical plant's plutonium hexafluoride output.
     */
    public static final HbmFluid PUF6 = create("PUF6", 0x4C4C4C, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.HOTSTEAM}: colour 0xE7D6D6, 300 K, GASEOUS and UNSIPHONABLE. Id 32, the second
     * pressurization stage of the RBMK steam channel.
     */
    public static final HbmFluid HOTSTEAM = create("HOTSTEAM", 0xE7D6D6, 300);
    /**
     * {@code Fluids.ULTRAHOTSTEAM}: colour 0xE39393, 600 K, GASEOUS and UNSIPHONABLE. Id 33, the
     * fourth and last pressurization stage of the RBMK steam channel.
     */
    public static final HbmFluid ULTRAHOTSTEAM = create("ULTRAHOTSTEAM", 0xE39393, 600);
    /**
     * {@code Fluids.TRITIUM}: colour 0x000099, room temperature, FT_Flammable(5,000),
     * FT_Combustible(HIGH, 10,000), GASEOUS and FT_VentRadiation(0.001). Id 34, the outgasser's
     * gas tank type.
     */
    public static final HbmFluid TRITIUM = create("TRITIUM", 0x000099, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.PERFLUOROMETHYL}: colour 0xBDC8DC, 15 K, LIQUID and the original FT_Heatable
     * (heat exchanger/PWR/ICF efficiency 1.0, 300 TU / 1 mB to PERFLUOROMETHYL_HOT). Id 35, the
     * warmed output of the RBMK cooler.
     */
    public static final HbmFluid PERFLUOROMETHYL = create("PERFLUOROMETHYL", 0xBDC8DC, 15);
    /**
     * {@code Fluids.PERFLUOROMETHYL_COLD}: colour 0x99DADE, -150 K, LIQUID and the original
     * FT_Heatable(PA 1.0, 300 TU / 1 mB to PERFLUOROMETHYL). Id 36, the RBMK cooler's input.
     */
    public static final HbmFluid PERFLUOROMETHYL_COLD = create("PERFLUOROMETHYL_COLD", 0x99DADE, -150);
    /**
     * {@code Fluids.PERFLUOROMETHYL_HOT}: colour 0xB899DE, 250 K, LIQUID and the original
     * FT_Coolable(PERFLUOROMETHYL, 1, 1, 300). Id 37.
     */
    public static final HbmFluid PERFLUOROMETHYL_HOT = create("PERFLUOROMETHYL_HOT", 0xB899DE, 250);

    /**
     * {@code Fluids.AIR}: colour 0xE7EAEB, room temperature and GASEOUS. Id 38. Appended for the
     * fusion klystron's compressed-air cooling tank (the original AIR -> AIRBLAST heating step is
     * not ported, see the class comment).
     */
    public static final HbmFluid AIR = create("AIR", 0xE7EAEB, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.DEUTERIUM}: colour 0x0000FF, room temperature, FT_Flammable(5,000),
     * FT_Combustible(HIGH, 10,000) and GASEOUS. Id 39, the fusion torus fuel.
     */
    public static final HbmFluid DEUTERIUM = create("DEUTERIUM", 0x0000FF, HbmFluid.ROOM_TEMPERATURE);
    /** {@code Fluids.HELIUM3}: colour 0xFCF0C4, room temperature and GASEOUS. Id 40. */
    public static final HbmFluid HELIUM3 = create("HELIUM3", 0xFCF0C4, HbmFluid.ROOM_TEMPERATURE);
    /** {@code Fluids.HELIUM4}: colour 0xE54B0A, room temperature and GASEOUS. Id 41. */
    public static final HbmFluid HELIUM4 = create("HELIUM4", 0xE54B0A, HbmFluid.ROOM_TEMPERATURE);
    /** {@code Fluids.CHLORINE}: colour 0xBAB572, room temperature, GASEOUS and FT_Corrosive(25). Id 42. */
    public static final HbmFluid CHLORINE = create("CHLORINE", 0xBAB572, HbmFluid.ROOM_TEMPERATURE);
    /** {@code Fluids.DHC}: colour 0xD2AFFF, room temperature and GASEOUS. Id 43. */
    public static final HbmFluid DHC = create("DHC", 0xD2AFFF, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.BALEFIRE}: colour 0x28e02e, 1,500 K, FT_Corrosive(50), FT_Flammable(1,000,000),
     * FT_Combustible(HIGH, 2,500,000), LIQUID, VISCOUS and P_FUEL. Id 44.
     */
    public static final HbmFluid BALEFIRE = create("BALEFIRE", 0x28E02E, 1_500);
    /**
     * {@code Fluids.AMAT}: colour 0x010101, room temperature and GASEOUS. Id 45. The original
     * antimatter trait ({@code Fluids.ANTI}) is not ported, so only the gas trait is applied.
     */
    public static final HbmFluid AMAT = create("AMAT", 0x010101, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.STELLAR_FLUX}: colour 0xE300FF, room temperature and GASEOUS. Id 46. The
     * original antimatter trait is not ported, like {@link #AMAT}.
     */
    public static final HbmFluid STELLAR_FLUX = create("STELLAR_FLUX", 0xE300FF, HbmFluid.ROOM_TEMPERATURE);

    /**
     * {@code Fluids.SMOKE}: colour 0x808080, room temperature, GASEOUS and NOCON. Id 47, the
     * soot buffer of {@code TileEntityMachinePolluting}. The original {@code NOID} trait has no
     * consumer in the port.
     */
    public static final HbmFluid SMOKE = create("SMOKE", 0x808080, HbmFluid.ROOM_TEMPERATURE);
    /** {@code Fluids.SMOKE_LEADED}: colour 0x808080, room temperature, GASEOUS and NOCON. Id 48. */
    public static final HbmFluid SMOKE_LEADED = create("SMOKE_LEADED", 0x808080, HbmFluid.ROOM_TEMPERATURE);
    /** {@code Fluids.SMOKE_POISON}: colour 0x808080, room temperature, GASEOUS and NOCON. Id 49. */
    public static final HbmFluid SMOKE_POISON = create("SMOKE_POISON", 0x808080, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.BLOOD}: colour 0xB22424, room temperature, LIQUID and VISCOUS. Id 50, the
     * turbofan's 24,000 mB gore tank. The original {@code DELICIOUS} trait has no consumer in the
     * port and is omitted, like the other food-related traits.
     */
    public static final HbmFluid BLOOD = create("BLOOD", 0xB22424, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.OIL_COKER}: colour 0x001802, room temperature, LIQUID, VISCOUS and P_OIL.
     * Id 51, the coker's heavy byproduct. Appended after BLOOD so every earlier id stays stable.
     */
    public static final HbmFluid OIL_COKER = create("OIL_COKER", 0x001802, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.NAPHTHA_COKER}: colour 0x495944, room temperature, LIQUID, VISCOUS and
     * P_OIL. Id 52, the coker's naphtha byproduct.
     */
    public static final HbmFluid NAPHTHA_COKER = create("NAPHTHA_COKER", 0x495944, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.GAS_COKER}: colour 0xDEF4CA, room temperature, GASEOUS and P_GAS. Id 53, the
     * coker's gaseous byproduct and the pyro oven's {@code GAS_COKER -> REFORMGAS} input.
     */
    public static final HbmFluid GAS_COKER = create("GAS_COKER", 0xDEF4CA, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.COALCREOSOTE}: colour 0x51694F, room temperature, LIQUID, VISCOUS and P_OIL.
     * Id 54, the combination oven's coal byproduct. Appended after GAS_COKER so every earlier id
     * stays stable.
     */
    public static final HbmFluid COALCREOSOTE = create("COALCREOSOTE", 0x51694F, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.WOODOIL}: colour 0x847D54, room temperature, LIQUID, VISCOUS and P_OIL. Id 55,
     * the combination oven's wood byproduct.
     */
    public static final HbmFluid WOODOIL = create("WOODOIL", 0x847D54, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.MERCURY}: colour 0x808080, room temperature, LIQUID and the deprecated
     * {@code FT_Poison(false, 2)}. Id 56, the cinnabar byproduct.
     */
    public static final HbmFluid MERCURY = create("MERCURY", 0x808080, HbmFluid.ROOM_TEMPERATURE);
    /**
     * {@code Fluids.LYE}: colour 0xFFECCC, room temperature, LIQUID, {@code FT_Corrosive(40)} and
     * the original {@code EnumSymbol.ACID}. Id 57, the cryolite byproduct.
     */
    public static final HbmFluid LYE = create("LYE", 0xFFECCC, HbmFluid.ROOM_TEMPERATURE).withAcid();
    /**
     * {@code Fluids.SODIUM}: colour 0xCCD4D5, {@code setTemp(400)}, LIQUID and VISCOUS. Id 58, the
     * sodium dust byproduct.
     */
    public static final HbmFluid SODIUM = create("SODIUM", 0xCCD4D5, 400);
    /**
     * {@code Fluids.ETHANOL}: colour 0xE0FFFF, room temperature, {@code FT_Flammable(75,000)},
     * {@code FT_Combustible(HIGH, 200,000)}, LIQUID and P_FUEL. Id 59, the sugar cane byproduct.
     */
    public static final HbmFluid ETHANOL = create("ETHANOL", 0xE0FFFF, HbmFluid.ROOM_TEMPERATURE);

    /// Shared trait singletons, names from {@code Fluids}. ///
    public static final FT_Liquid LIQUID = new FT_Liquid();
    public static final FT_Viscous VISCOUS = new FT_Viscous();
    public static final FT_Gaseous_ART EVAP = new FT_Gaseous_ART();
    public static final FT_Gaseous GASEOUS = new FT_Gaseous();
    public static final FT_NoContainer NOCON = new FT_NoContainer();
    public static final FT_Unsiphonable UNSIPHONABLE = new FT_Unsiphonable();

    /// Pollution rates from {@code PollutionHandler}, and the trait instances derived from them. ///
    private static final float SOOT_PER_SECOND = 1F / 25F;
    private static final float POISON_PER_SECOND = 1F / 50F;
    private static final float SOOT_UNREFINED_OIL = SOOT_PER_SECOND * 0.1F;
    private static final float SOOT_REFINED_OIL = SOOT_PER_SECOND * 0.025F;
    private static final float SOOT_GAS = SOOT_PER_SECOND * 0.005F;
    private static final float POISON_OIL = POISON_PER_SECOND * 0.0025F;
    /** {@code Fluids.POISON_EXTREME}: {@code POISON_PER_SECOND * 0.025F}. */
    private static final float POISON_EXTREME = POISON_PER_SECOND * 0.025F;
    /** {@code Fluids.POISON_MINOR}: {@code POISON_PER_SECOND * 0.001F}. */
    private static final float POISON_MINOR = POISON_PER_SECOND * 0.001F;

    public static final FT_Polluting P_OIL =
            new FT_Polluting().burn(PollutionType.SOOT, SOOT_UNREFINED_OIL).release(PollutionType.POISON, POISON_OIL);
    public static final FT_Polluting P_FUEL =
            new FT_Polluting().burn(PollutionType.SOOT, SOOT_REFINED_OIL).release(PollutionType.POISON, POISON_OIL);
    public static final FT_Polluting P_GAS =
            new FT_Polluting().burn(PollutionType.SOOT, SOOT_GAS).release(PollutionType.POISON, POISON_OIL);

    static {
        // Fluids constructor table.
        AIRBLAST.addTrait(GASEOUS);
        FLUE.addTraits(new FT_Flammable(25_000), GASEOUS,
                new FT_Polluting().burn(PollutionType.SOOT, SOOT_GAS).release(PollutionType.SOOT, SOOT_GAS * 5));
        WATER.addTraits(LIQUID, UNSIPHONABLE);
        STEAM.addTraits(GASEOUS, UNSIPHONABLE);
        SPENTSTEAM.addTraits(NOCON, GASEOUS);
        OIL.addTraits(new FT_Flammable(10_000), LIQUID, VISCOUS, P_OIL);
        GAS.addTraits(new FT_Flammable(10_000), GASEOUS, P_GAS);
        DIESEL.addTraits(new FT_Flammable(200_000), new FT_Combustible(FuelGrade.HIGH, 500_000), LIQUID, P_FUEL);

        HOTOIL.addTraits(LIQUID, VISCOUS, P_OIL);
        HEAVYOIL.addTraits(new FT_Flammable(50_000), new FT_Combustible(FuelGrade.LOW, 25_000), LIQUID, VISCOUS, P_OIL);
        NAPHTHA.addTraits(new FT_Flammable(125_000), new FT_Combustible(FuelGrade.MEDIUM, 200_000), LIQUID, VISCOUS, P_FUEL);
        LIGHTOIL.addTraits(new FT_Flammable(200_000), new FT_Combustible(FuelGrade.MEDIUM, 500_000), LIQUID, P_FUEL);
        PETROLEUM.addTraits(new FT_Flammable(25_000), GASEOUS, P_GAS);

        // Electrolyser fluids, appended after the oil table.
        HYDROGEN.addTraits(new FT_Flammable(5_000), new FT_Combustible(FuelGrade.HIGH, 10_000), LIQUID, EVAP);
        OXYGEN.addTraits(LIQUID, EVAP);
        NITRIC_ACID.addTraits(LIQUID, new FT_Corrosive(60), new FT_Polluting().release(PollutionType.POISON, POISON_EXTREME));

        // Mixer fluids, appended after NITRIC_ACID.
        FRACKSOL.addTraits(new FT_Corrosive(15), new FT_Poison(false, 0), LIQUID, VISCOUS);

        // Fractioning tower products, appended after FRACKSOL.
        BITUMEN.addTraits(LIQUID, VISCOUS, P_OIL);
        SMEAR.addTraits(new FT_Flammable(50_000), LIQUID, VISCOUS, P_OIL);

        // Catalytic cracking tower fluids, appended after SMEAR.
        AROMATICS.addTraits(new FT_Flammable(25_000), LIQUID, VISCOUS, P_GAS);
        UNSATURATEDS.addTraits(new FT_Flammable(1_000_000), GASEOUS, P_GAS);
        KEROSENE.addTraits(new FT_Flammable(300_000), new FT_Combustible(FuelGrade.AERO, 1_250_000), LIQUID, P_FUEL);
        CRACKOIL.addTraits(new FT_Flammable(10_000), LIQUID, VISCOUS, P_OIL);

        // Coltan chain fluids, appended after CRACKOIL.
        PEROXIDE.addTraits(new FT_Corrosive(40), LIQUID);
        PAIN.addTraits(new FT_Corrosive(30), new FT_Poison(true, 2), LIQUID, VISCOUS);

        // ZIRNOX coolant/output fluids, appended after PAIN.
        CARBONDIOXIDE.addTraits(GASEOUS, new FT_Polluting().release(PollutionType.POISON, POISON_MINOR));
        SUPERHOTSTEAM.addTraits(GASEOUS, UNSIPHONABLE);

        // PWR coolant pair, appended after the ZIRNOX fluids (Fluids.setupCustom values).
        COOLANT.addTraits(LIQUID, new FT_Heatable().setEff(HeatingType.HEATEXCHANGER, 1.0D)
                .setEff(HeatingType.PWR, 1.0D).setEff(HeatingType.ICF, 1.0D)
                .addStep(300, 1, COOLANT_HOT, 1));
        COOLANT_HOT.addTraits(LIQUID, new FT_Coolable(COOLANT, 1, 1, 300)
                .setEff(CoolingType.HEATEXCHANGER, 1.0D));

        // Uranium fuel chain fluids, appended after the PWR coolant pair.
        UF6.addTraits(new FT_VentRadiation(0.2F), new FT_Corrosive(15), GASEOUS);
        PUF6.addTraits(new FT_VentRadiation(0.1F), new FT_Corrosive(15), GASEOUS);

        // RBMK auxiliary fluids, appended after the uranium fuel chain fluids.
        HOTSTEAM.addTraits(GASEOUS, UNSIPHONABLE);
        ULTRAHOTSTEAM.addTraits(GASEOUS, UNSIPHONABLE);
        TRITIUM.addTraits(new FT_Flammable(5_000), new FT_Combustible(FuelGrade.HIGH, 10_000),
                GASEOUS, new FT_VentRadiation(0.001F));
        PERFLUOROMETHYL.addTraits(LIQUID, new FT_Heatable().setEff(HeatingType.HEATEXCHANGER, 1.0D)
                .setEff(HeatingType.PWR, 1.0D).setEff(HeatingType.ICF, 1.0D)
                .addStep(300, 1, PERFLUOROMETHYL_HOT, 1));
        PERFLUOROMETHYL_COLD.addTraits(LIQUID, new FT_Heatable().setEff(HeatingType.PA, 1.0D)
                .addStep(300, 1, PERFLUOROMETHYL, 1));
        PERFLUOROMETHYL_HOT.addTraits(LIQUID, new FT_Coolable(PERFLUOROMETHYL, 1, 1, 300)
                .setEff(CoolingType.HEATEXCHANGER, 1.0D));

        // Fusion fluids, appended after the perfluoromethyl coolant trio so the ids above stay
        // stable. Original constructor-table traits, except the antimatter trait which is not ported.
        AIR.addTraits(GASEOUS);
        DEUTERIUM.addTraits(new FT_Flammable(5_000), new FT_Combustible(FuelGrade.HIGH, 10_000), GASEOUS);
        HELIUM3.addTraits(GASEOUS);
        HELIUM4.addTraits(GASEOUS);
        CHLORINE.addTraits(GASEOUS, new FT_Corrosive(25));
        DHC.addTraits(GASEOUS);
        BALEFIRE.addTraits(new FT_Corrosive(50), new FT_Flammable(1_000_000),
                new FT_Combustible(FuelGrade.HIGH, 2_500_000), LIQUID, VISCOUS, P_FUEL);
        AMAT.addTraits(GASEOUS);
        STELLAR_FLUX.addTraits(GASEOUS);

        // Smoke-buffer types appended for the pollution slice, original traits.
        SMOKE.addTraits(GASEOUS, NOCON);
        SMOKE_LEADED.addTraits(GASEOUS, NOCON);
        SMOKE_POISON.addTraits(GASEOUS, NOCON);

        // Turbofan gore fluid, appended after the smoke buffers.
        BLOOD.addTraits(LIQUID, VISCOUS);

        // Coker byproducts, appended after the turbofan gore fluid (original constructor table).
        OIL_COKER.addTraits(LIQUID, VISCOUS, P_OIL);
        NAPHTHA_COKER.addTraits(LIQUID, VISCOUS, P_OIL);
        GAS_COKER.addTraits(GASEOUS, P_GAS);

        // Combination oven byproducts, appended after the coker byproducts (original constructor
        // table: Fluids.COALCREOSOTE, WOODOIL, MERCURY, LYE, SODIUM and ETHANOL).
        COALCREOSOTE.addTraits(LIQUID, VISCOUS, P_OIL);
        WOODOIL.addTraits(LIQUID, VISCOUS, P_OIL);
        MERCURY.addTraits(LIQUID, new FT_Poison(false, 2));
        LYE.addTraits(LIQUID, new FT_Corrosive(40));
        SODIUM.addTraits(LIQUID, VISCOUS);
        ETHANOL.addTraits(new FT_Flammable(75_000), new FT_Combustible(FuelGrade.HIGH, 200_000), LIQUID, P_FUEL);

        // Fluids.setupCustom heating/cooling pass.
        double effSteamBoil = 1.0D;
        double effSteamHeatEx = 0.25D;
        WATER.addTrait(new FT_Heatable().setEff(HeatingType.BOILER, effSteamBoil)
                .setEff(HeatingType.HEATEXCHANGER, effSteamHeatEx)
                .addStep(200, 1, STEAM, 100));
        // The original also lists 220/1 -> HOTSTEAM/10, 238/1 -> SUPERHOTSTEAM/1 and
        // 2500/10 -> ULTRAHOTSTEAM/1 on WATER. Those steps stay out of the trait table because the
        // ported heat boiler contract expects exactly one step and the RBMK boiler performs the
        // pressurization with its own original compressor arithmetic.

        double effSteamTurbine = 1.0D;
        double effSteamCool = 0.5D;
        STEAM.addTrait(new FT_Coolable(SPENTSTEAM, 100, 1, 200)
                .setEff(CoolingType.TURBINE, effSteamTurbine)
                .setEff(CoolingType.HEATEXCHANGER, effSteamCool));
        HOTSTEAM.addTrait(new FT_Coolable(STEAM, 1, 10, 2)
                .setEff(CoolingType.TURBINE, effSteamTurbine)
                .setEff(CoolingType.HEATEXCHANGER, effSteamCool));
        SUPERHOTSTEAM.addTrait(new FT_Coolable(HOTSTEAM, 1, 10, 18)
                .setEff(CoolingType.TURBINE, effSteamTurbine)
                .setEff(CoolingType.HEATEXCHANGER, effSteamCool));
        ULTRAHOTSTEAM.addTrait(new FT_Coolable(SUPERHOTSTEAM, 1, 10, 120)
                .setEff(CoolingType.TURBINE, effSteamTurbine)
                .setEff(CoolingType.HEATEXCHANGER, effSteamCool));

        OIL.addTrait(new FT_Heatable().setEff(HeatingType.BOILER, 1.0D)
                .setEff(HeatingType.HEATEXCHANGER, 1.0D)
                .addStep(10, 1, HOTOIL, 1));
        HOTOIL.addTrait(new FT_Coolable(OIL, 1, 1, 10).setEff(CoolingType.HEATEXCHANGER, 1.0D));
    }

    private HbmFluids() { }

    private static HbmFluid create(String name, int color, int temperature) {
        if (BY_NAME.containsKey(name)) throw new IllegalStateException("Duplicate fluid name " + name);
        HbmFluid fluid = new HbmFluid(FLUIDS.size(), name, color, temperature);
        FLUIDS.add(fluid);
        BY_ID.put(fluid.getId(), fluid);
        BY_NAME.put(name, fluid);
        return fluid;
    }

    /** {@code Fluids.fromID}: unknown ids resolve to {@link #NONE}. */
    public static HbmFluid fromId(int id) {
        return BY_ID.getOrDefault(id, NONE);
    }

    /** {@code Fluids.fromName}: unknown names resolve to {@link #NONE}. */
    public static HbmFluid fromName(String name) {
        if (name == null) return NONE;
        return BY_NAME.getOrDefault(name, NONE);
    }

    public static List<HbmFluid> all() {
        return Collections.unmodifiableList(FLUIDS);
    }
}
