package com.hbm.port.radiation.source;

import com.hbm.port.HbmPort;
import com.hbm.port.block.radiation.SellafiteBlock;
import com.hbm.port.item.rbmkpellet.RbmkPelletItem;
import com.hbm.port.machine.rbmk.RbmkFuelRodItem;
import com.hbm.port.radiation.ItemRadiation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * Port of the RADIATION values in {@code com.hbm.hazard.HazardRegistry}, limited to the materials
 * that have registered blocks or items in this port.
 *
 * <p>The isotope constants are copied verbatim from the original (lines 74-110): {@code th232}
 * 0.1, {@code u} 0.35, {@code u233} 5, {@code u235} 1, {@code u238} 0.25, {@code np237} 2.5,
 * {@code npf} 1.5, {@code pu} 7.5, {@code purg} 6.25, {@code pu238} 10, {@code pu239} 5,
 * {@code pu240} 7.5, {@code pu241} 25, {@code am241} 8.5, {@code am242} 9.5, {@code amrg} 9,
 * {@code sa326} 15, {@code sa327} 17.5, {@code po210} 75, {@code ra226} 7.5, {@code tc99} 2.75,
 * {@code co60} 30, {@code sr90} 15, plus the uranium, thorium, plutonium and MOX fuel constants
 * ({@code uf} 0.5, {@code thf} 1.75, {@code puf} 4.25, {@code mox} 2.5).</p>
 *
 * <p>The item shape factors are the original {@code DictFrame} multipliers: nugget 0.1, ingot 1,
 * billet 0.5, powder 3 and ore 1. Block items use the original {@code HazardRegistry.block = 10}
 * multiplier, so {@code block_uranium} reads 3.5 and its {@code BlockHazard.rad} is 0.35 per
 * 20 ticks, exactly the literal 1.7.10 result.</p>
 *
 * <p>This class only exposes the values. It also holds the nuclear waste constants of the
 * original ({@code wst} 15, {@code wstv} 7.5) and the waste item lookups, including the hot
 * {@code ItemDepletedFuel} values. Item-in-inventory radiation and the {@code BlockOutgas}
 * radon source are not part of this slice.</p>
 */
public final class HazardRegistry {
    /** {@code HazardRegistry.nugget}. */
    public static final float NUGGET = 0.1F;
    /** {@code HazardRegistry.ingot}. */
    public static final float INGOT = 1.0F;
    /** {@code HazardRegistry.billet}. */
    public static final float BILLET = 0.5F;
    /** {@code HazardRegistry.powder}. */
    public static final float POWDER = 3.0F;
    /** {@code HazardRegistry.powder_tiny}: the dustSmall shape factor. */
    public static final float POWDER_TINY = 0.3F;
    /** {@code HazardRegistry.crystal = block}; the original refined-crystal hazard multiplier. */
    public static final float CRYSTAL = 10.0F;
    /** {@code HazardRegistry.ore}. */
    public static final float ORE = 1.0F;
    /** {@code HazardRegistry.plate}. */
    public static final float PLATE = 1.0F;
    /** {@code HazardRegistry.plateCast = plate * 3}. */
    public static final float PLATE_CAST = PLATE * 3.0F;
    /** {@code HazardRegistry.rod}, the 0.5 factor of the dual/quad multipliers. */
    public static final float ROD = 0.5F;
    /** {@code HazardRegistry.rod_dual = rod * 2}. */
    public static final float ROD_DUAL = ROD * 2;
    /** {@code HazardRegistry.rod_quad = rod * 4}. */
    public static final float ROD_QUAD = ROD * 4;
    /** {@code HazardRegistry.rod_rbmk = rod * 8}. */
    public static final float ROD_RBMK = ROD * 8;
    /** {@code HazardRegistry.block}; kept for reference, see the class note. */
    public static final float BLOCK = 10.0F;

    public static final float TH232 = 0.1F;
    public static final float U = 0.35F;
    public static final float U233 = 5.0F;
    public static final float U235 = 1.0F;
    public static final float U238 = 0.25F;
    public static final float UF = 0.5F;
    public static final float THF = 1.75F;
    public static final float NP237 = 2.5F;
    public static final float NPF = 1.5F;
    public static final float PU = 7.5F;
    public static final float PURG = 6.25F;
    public static final float PU238 = 10.0F;
    public static final float PU239 = 5.0F;
    public static final float PU240 = 7.5F;
    public static final float PU241 = 25.0F;
    public static final float PUF = 4.25F;
    public static final float AM241 = 8.5F;
    public static final float AM242 = 9.5F;
    public static final float AMRG = 9.0F;
    public static final float MOX = 2.5F;
    public static final float SA326 = 15.0F;
    public static final float SA327 = 17.5F;
    public static final float PO210 = 75.0F;
    public static final float RA226 = 7.5F;
    public static final float TC99 = 2.75F;
    public static final float CO60 = 30.0F;
    public static final float SR90 = 15.0F;
    public static final float AC227 = 30.0F;
    public static final float I131 = 150.0F;
    public static final float CS137 = 20.0F;
    public static final float AT209 = 7_500.0F;
    public static final float GH336 = 5.0F;
    /** {@code HazardRegistry.uzh}: uranium zirconium hydride fuel material. */
    public static final float UZH = 0.125F;
    /** {@code HazardRegistry.amf}: americium fuel material. */
    public static final float AMF = 4.75F;
    /** {@code HazardRegistry.saf}: schrabidium fuel material. */
    public static final float SAF = 5.85F;
    /** {@code HazardRegistry.bf}: balefire material. */
    public static final float BF = 300_000.0F;
    public static final float AU198 = 500.0F;
    public static final float PB209 = 10_000.0F;
    /** {@code HazardRegistry.xe135}: extra inventory radiation per full xenon nugget. */
    public static final float XE135 = 1_250.0F;
    /** {@code HazardRegistry.radsource_mult}: neutron-source multiplier. */
    public static final float RADSOURCE_MULT = 3.0F;
    public static final float PO210BE = PO210 * RADSOURCE_MULT;
    public static final float RA226BE = RA226 * RADSOURCE_MULT;
    public static final float PU238BE = PU238 * RADSOURCE_MULT;

    /** HOT hazard added to every hot PWR fuel rod in {@code registerPWRFuel}. */
    public static final float PWR_HOT = 5.0F;
    /** {@code HazardRegistry.wst}: radiation of one ingot's worth of nuclear waste. */
    public static final float WASTE = 15.0F;
    /** {@code HazardRegistry.wstv}: vitrified waste, kept for reference; no vitrified item in this slice. */
    public static final float WASTE_VITRIFIED = 7.5F;
    public static final float TRINITITE = 0.1F;
    public static final float TRIXITE = 25.0F;
    public static final float RADGEM = 25.0F;
    private static final float[] SELLAFITE = {0.5F, 1F, 2.5F, 4F, 5F, 10F};
    /** Value of the original {@code HOT} entry on cooling fuel and fresh short-lived waste. */
    public static final float WASTE_HEAT = 5.0F;
    /** Location prefixes of the original ore block ids; the ore dict material follows them. */
    private static final String[] ORE_PREFIXES = {"nether_", "gneiss_", "depth_", "sellafield_"};
    /** Suffix of the explosion-converted ore variants of the original. */
    private static final String SCORCHED = "_scorched";

    /**
     * Radiation hazard of the block item; the original {@code DictFrame.block} applies ×10 to the
     * storage blocks and {@code DictFrame.ore} applies ×1 to every ore form, including the nether,
     * schist, depth and sellafield variants whose ids carry a location prefix and the
     * {@code _scorched} suffix. Uranium and thorium ores are explicitly exempt from carried-item
     * hazards in the original. Uranium ore outgassing is independent of this lookup.
     */
    public static float getBlockRadiation(Block block) {
        if (block == null) return 0F;
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(block);
        if (key == null || !HbmPort.MOD_ID.equals(key.getNamespace())) return 0F;
        String path = key.getPath();
        if (path.equals("ancient_scrap")) return 150F;
        if (path.equals("block_yellowcake") || path.equals("block_fallout")) return U * BLOCK * POWDER;
        if (path.equals("sellafield")) return SELLAFITE[0];
        if (path.equals("block_corium") || path.equals("block_corium_cobble")) return 150F;
        if (path.equals("block_waste") || path.equals("block_waste_painted")) return WASTE * BLOCK;
        if (path.equals("block_waste_vitrified")) return WASTE_VITRIFIED * BLOCK;
        if (path.equals("block_trinitite")) return TRINITITE * BLOCK;
        if (path.equals("lamp_demon")) return 100_000F;
        if (path.startsWith("block_")) return getMaterialRadiation(path.substring(6)) * BLOCK;
        if (!path.startsWith("ore_")) return 0F;
        String material = oreMaterial(path.substring(4));
        if (material.equals("uranium") || material.equals("thorium")) return 0F;
        if (path.equals("ore_sellafield_radgem")) return RADGEM;
        return getMaterialRadiation(material) * ORE;
    }

    /** {@code ore_gneiss_uranium_scorched} → {@code uranium}, the ore dict material of the original. */
    private static String oreMaterial(String path) {
        for (String prefix : ORE_PREFIXES) {
            if (!path.startsWith(prefix)) continue;
            path = path.substring(prefix.length());
            break;
        }
        if (path.endsWith(SCORCHED)) path = path.substring(0, path.length() - SCORCHED.length());
        return path;
    }

    /** Intrinsic hazard plus the original per-item NBT radiation, also supported on non-HBM items. */
    public static float getRadiation(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return 0F;
        // HazardSystem checked the raw-ore blacklist before running any transformer, including NBT.
        if (stack.getItem() instanceof BlockItem blockItem) {
            ResourceLocation key = BuiltInRegistries.BLOCK.getKey(blockItem.getBlock());
            if (key != null && HbmPort.MOD_ID.equals(key.getNamespace()) && key.getPath().startsWith("ore_")) {
                String material = oreMaterial(key.getPath().substring(4));
                if (material.equals("uranium") || material.equals("thorium")) return 0F;
            }
        }
        return getIntrinsicRadiation(stack) + ItemRadiation.get(stack);
    }

    private static float getIntrinsicRadiation(ItemStack stack) {
        if (stack.getItem() instanceof BlockItem blockItem) {
            if (blockItem.getBlock() instanceof SellafiteBlock) return SELLAFITE[SellafiteBlock.stage(stack)];
            return getBlockRadiation(blockItem.getBlock());
        }
        if (stack.getItem() instanceof RbmkPelletItem pellet) return pellet.radiation(stack);
        if (stack.getItem() instanceof RbmkFuelRodItem rod) return rod.radiation(stack);
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (key == null || !HbmPort.MOD_ID.equals(key.getNamespace())) return 0F;
        return getItemRadiation(key.getPath());
    }

    /** Radiation hazard of a material name as used by the port's item and block ids. */
    public static float getMaterialRadiation(String material) {
        return switch (material) {
            case "th232", "thorium" -> TH232;
            case "uranium" -> U;
            case "u233" -> U233;
            case "u235" -> U235;
            case "u238" -> U238;
            case "uranium_fuel" -> UF;
            case "thorium_fuel" -> THF;
            case "neptunium" -> NP237;
            case "plutonium" -> PU;
            case "pu_mix" -> PURG;
            case "pu238" -> PU238;
            case "pu239" -> PU239;
            case "pu240" -> PU240;
            case "pu241" -> PU241;
            case "plutonium_fuel" -> PUF;
            case "am241" -> AM241;
            case "am242" -> AM242;
            case "am_mix" -> AMRG;
            case "mox_fuel" -> MOX;
            case "polonium" -> PO210;
            case "ra226" -> RA226;
            case "schrabidium" -> SA326;
            case "schrabidate", "schraranium" -> SA326 * 0.1F;
            case "solinium" -> SA327;
            case "schrabidium_fuel" -> 5.85F;
            case "yellowcake" -> U;
            case "technetium" -> TC99;
            case "co60" -> CO60;
            case "sr90" -> SR90;
            case "au198" -> AU198;
            case "i131" -> I131;
            case "xe135" -> XE135;
            case "cs137" -> CS137;
            case "at209" -> AT209;
            case "pb209" -> PB209;
            case "gh336" -> GH336;
            case "uzh" -> UZH;
            case "balefire_gold" -> AU198;
            case "po210be" -> PO210BE;
            case "pu238be" -> PU238BE;
            case "ra226be" -> RA226BE;
            case "hes", "les" -> SAF;
            case "americium_fuel" -> AMF;
            case "neptunium_fuel" -> NPF;
            case "flashlead" -> PB209 * 1.25F;
            case "actinium" -> AC227;
            case "nuclear_waste" -> WASTE;
            default -> 0F;
        };
    }

    private static float getItemRadiation(String path) {
        if (path.equals("gem_rad")) return RADGEM;
        if (path.startsWith("crystal_")) {
            return switch (path) {
                case "crystal_uranium" -> U * CRYSTAL;
                case "crystal_thorium" -> TH232 * CRYSTAL;
                case "crystal_plutonium" -> PU * CRYSTAL;
                case "crystal_schraranium" -> SA326 * 0.1F * CRYSTAL;
                case "crystal_schrabidium" -> SA326 * CRYSTAL;
                case "crystal_trixite" -> TRIXITE * CRYSTAL;
                default -> 0F;
            };
        }
        if (path.equals("trinitite")) return TRINITITE * INGOT;
        if (path.equals("insert_polonium")) return 100.0F;
        if (path.equals("demon_core_open")) return 5.0F;
        if (path.equals("demon_core_closed")) return 100_000.0F;
        if (path.startsWith("pwr_fuel_hot_")) return getPwrFuelRadiation(path.substring(13)) * 10F;
        if (path.startsWith("pwr_fuel_depleted_")) return getPwrFuelRadiation(path.substring(18)) * 10F;
        if (path.startsWith("pwr_fuel_")) return getPwrFuelRadiation(path.substring(9));
        if (path.startsWith("ingot_")) return getMaterialRadiation(path.substring(6)) * INGOT;
        if (path.startsWith("nugget_")) return getMaterialRadiation(path.substring(7)) * NUGGET;
        if (path.startsWith("billet_")) return getMaterialRadiation(path.substring(7)) * BILLET;
        if (path.startsWith("plate_cast_")) return getMaterialRadiation(path.substring(11)) * PLATE_CAST;
        if (path.startsWith("plate_")) return getMaterialRadiation(path.substring(6)) * PLATE;
        // Explicit original registration: balefire powder is 500 RAD/s regardless of any material.
        if (path.equals("powder_balefire")) return 500.0F;
        if (path.startsWith("powder_")) {
            boolean tiny = path.endsWith("_tiny");
            String material = path.substring(7, tiny ? path.length() - 5 : path.length());
            return getMaterialRadiation(material) * (tiny ? POWDER_TINY : POWDER);
        }
        if (path.startsWith("rod_quad_")) return getBreedingRodRadiation(path.substring(9)) * ROD_QUAD;
        if (path.startsWith("rod_dual_")) return getBreedingRodRadiation(path.substring(9)) * ROD_DUAL;
        if (path.startsWith("rod_")) return getBreedingRodRadiation(path.substring(4));
        if (path.equals("nuclear_waste")) return WASTE * INGOT;
        if (path.equals("nuclear_waste_tiny")) return WASTE * NUGGET;
        if (path.startsWith("nuclear_waste_long")) return getLongWasteRadiation(path);
        if (path.startsWith("nuclear_waste_short")) return getShortWasteRadiation(path);
        if (path.startsWith("waste_")) return getDepletedFuelRadiation(path);
        return 0F;
    }

    /**
     * Original {@code HazardRegistry.registerBreedingRodRadiation}: the base RADIATION value of
     * the 14 listed {@code BreedingRodType}s. {@code LITHIUM}, {@code CO} and {@code LEAD} were
     * not registered in the original and therefore return zero.
     */
    private static float getBreedingRodRadiation(String type) {
        return switch (type) {
            case "tritium" -> 0.001F;
            case "co60" -> CO60;
            case "ra226" -> RA226;
            case "ac227" -> AC227;
            case "th232" -> TH232;
            case "thf" -> THF;
            case "u235" -> U235;
            case "np237" -> NP237;
            case "u238" -> U238;
            case "pu238" -> PU238;
            case "pu239" -> PU239;
            case "rgp" -> PURG;
            case "waste" -> WASTE;
            case "uranium" -> U;
            default -> 0F;
        };
    }

    /**
     * Original {@code HazardRegistry} lines 197-204: every subtype of a waste family shares one
     * item-wide value, so the values only depend on the family and the tiny/depleted shape.
     */
    private static float getLongWasteRadiation(String path) {
        if (path.startsWith("nuclear_waste_long_depleted_tiny_")) return 0.05F;
        if (path.startsWith("nuclear_waste_long_depleted_")) return 0.5F;
        if (path.startsWith("nuclear_waste_long_tiny_")) return 0.5F;
        return 5.0F;
    }

    private static float getShortWasteRadiation(String path) {
        if (path.startsWith("nuclear_waste_short_depleted_tiny_")) return 0.3F;
        if (path.startsWith("nuclear_waste_short_depleted_")) return 3.0F;
        if (path.startsWith("nuclear_waste_short_tiny_")) return 3.0F;
        return 30.0F;
    }

    /**
     * {@code HazardRegistry.registerOtherWaste}: metadata 0 is the base value times 0.075,
     * metadata 1 is the full base value. The port keeps metadata 0 on the original id and moves
     * metadata 1 to {@code <id>_hot}.
     */
    private static float getDepletedFuelRadiation(String path) {
        boolean hot = path.endsWith("_hot");
        String base = hot ? path.substring(0, path.length() - 4) : path;
        float factor = switch (base) {
            case "waste_natural_uranium" -> 11.5F;
            case "waste_uranium", "waste_mox", "waste_u233" -> 10.0F;
            case "waste_thorium" -> 7.5F;
            case "waste_plutonium" -> 12.5F;
            case "waste_u235" -> 11.0F;
            case "waste_schrabidium" -> 15.0F;
            case "waste_zfb_mox" -> 5.0F;
            default -> 0F;
        };
        float radiation = WASTE * BILLET * factor;
        return hot ? radiation : radiation * 0.075F;
    }

    /**
     * Original {@code HOT} hazard entry on the hot depleted-fuel value, {@code nuclear_waste_short}
     * and {@code nuclear_waste_short_tiny}. The port has no hot-hazard consumer yet, so this is
     * exposed as data only.
     */
    public static float getWasteHeat(String path) {
        if (path == null) return 0F;
        if (path.endsWith("_hot")) return WASTE_HEAT;
        if (path.startsWith("nuclear_waste_short_tiny_")) return WASTE_HEAT;
        if (path.startsWith("nuclear_waste_short_") && !path.startsWith("nuclear_waste_short_depleted")) return WASTE_HEAT;
        return 0F;
    }

    /**
     * Base RADIATION hazard of a fresh PWR fuel rod, copied from
     * {@code HazardRegistry.registerPWRFuel}: {@code material * billet * 2}, except the two BFB
     * rods which use one billet. The material is the lower-case {@code EnumPWRFuel} name.
     */
    public static float getPwrFuelRadiation(String fuel) {
        return switch (fuel) {
            case "meu" -> UF * BILLET * 2;
            case "heu233" -> U233 * BILLET * 2;
            case "heu235" -> U235 * BILLET * 2;
            case "men" -> NPF * BILLET * 2;
            case "hen237" -> NP237 * BILLET * 2;
            case "mox" -> MOX * BILLET * 2;
            case "mep" -> PURG * BILLET * 2;
            case "hep239" -> PU239 * BILLET * 2;
            case "hep241" -> PU241 * BILLET * 2;
            case "mea" -> AMRG * BILLET * 2;
            case "hea242" -> AM242 * BILLET * 2;
            case "hes326" -> SA326 * BILLET * 2;
            case "hes327" -> SA327 * BILLET * 2;
            case "bfb_am_mix" -> AMRG * BILLET;
            case "bfb_pu241" -> PU241 * BILLET;
            default -> 0F;
        };
    }

    private HazardRegistry() { }
}
