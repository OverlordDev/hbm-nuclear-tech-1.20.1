package com.hbm.port.item.rbmkpellet;

import com.hbm.port.radiation.source.HazardRegistry;
import java.util.HashMap;
import java.util.Map;

/**
 * The 32 RBMK pellet families of 1.7.10 {@code ModItems.rbmk_pellet_*}, in original declaration
 * order, with the {@code ItemRBMKPellet} full name, xenon enable flag and the exact
 * {@code HazardRegistry.registerRBMKPellet} base/depleted radiation values.
 *
 * <p>{@code baseRadiation} is the fresh (damage 0) radiation; {@code depletedRadiation} is the
 * hazard modifier target reached at damage state 4. States 5..9 repeat the same depletion
 * interpolation and add {@code xe135 * nugget} (125) radiation, exactly like the original
 * {@code HazardModifierRBMKRadiation}. The original {@code linear} argument passed for the five
 * source/flash pellets is ignored by the pellet branch of that modifier, so the interpolation is
 * linear for every family. {@code digamma} is the fourth argument of the original
 * {@code registerRBMKPellet} call: only {@code rbmk_pellet_drx} has a non-zero value (1/24);
 * every pellet has blinding 0. The port has no digamma consumer yet, so this is data only.
 * The five families with {@code disableXenon()} ({@code po210be}, {@code ra226be},
 * {@code balefire_gold}, {@code flashlead}, {@code balefire}) only list states 0..4 in creative
 * and have no state 5..9 SILEX recipes.</p>
 */
public enum RbmkPelletType {
    UEU("rbmk_pellet_ueu", "Unenriched Uranium", true,
            HazardRegistry.U * HazardRegistry.BILLET, HazardRegistry.WASTE * HazardRegistry.BILLET * 20F, 0F),
    MEU("rbmk_pellet_meu", "Medium Enriched Uranium-235", true,
            HazardRegistry.UF * HazardRegistry.BILLET, HazardRegistry.WASTE * HazardRegistry.BILLET * 21.5F, 0F),
    HEU233("rbmk_pellet_heu233", "Highly Enriched Uranium-233", true,
            HazardRegistry.U233 * HazardRegistry.BILLET, HazardRegistry.WASTE * HazardRegistry.BILLET * 31F, 0F),
    HEU235("rbmk_pellet_heu235", "Highly Enriched Uranium-235", true,
            HazardRegistry.U235 * HazardRegistry.BILLET, HazardRegistry.WASTE * HazardRegistry.BILLET * 30F, 0F),
    UZH("rbmk_pellet_uzh", "Uranium Zirconium Hydride", true,
            HazardRegistry.UZH * HazardRegistry.BILLET, HazardRegistry.WASTE * HazardRegistry.BILLET * 20F, 0F),
    THMEU("rbmk_pellet_thmeu", "Thorium with MEU Driver Fuel", true,
            HazardRegistry.THF * HazardRegistry.BILLET, HazardRegistry.WASTE * HazardRegistry.BILLET * 17.5F, 0F),
    LEP("rbmk_pellet_lep", "Low Enriched Plutonium-239", true,
            HazardRegistry.PUF * HazardRegistry.BILLET, HazardRegistry.WASTE * HazardRegistry.BILLET * 25F, 0F),
    MEP("rbmk_pellet_mep", "Medium Enriched Plutonium-239", true,
            HazardRegistry.PURG * HazardRegistry.BILLET, HazardRegistry.WASTE * HazardRegistry.BILLET * 30F, 0F),
    HEP239("rbmk_pellet_hep239", "Highly Enriched Plutonium-239", true,
            HazardRegistry.PU239 * HazardRegistry.BILLET, HazardRegistry.WASTE * HazardRegistry.BILLET * 32.5F, 0F),
    HEP241("rbmk_pellet_hep241", "Highly Enriched Plutonium-241", true,
            HazardRegistry.PU241 * HazardRegistry.BILLET, HazardRegistry.WASTE * HazardRegistry.BILLET * 35F, 0F),
    LEA("rbmk_pellet_lea", "Low Enriched Americium-242", true,
            HazardRegistry.AMF * HazardRegistry.BILLET, HazardRegistry.WASTE * HazardRegistry.BILLET * 26F, 0F),
    MEA("rbmk_pellet_mea", "Medium Enriched Americium-242", true,
            HazardRegistry.AMRG * HazardRegistry.BILLET, HazardRegistry.WASTE * HazardRegistry.BILLET * 30.5F, 0F),
    HEA241("rbmk_pellet_hea241", "Highly Enriched Americium-241", true,
            HazardRegistry.AM241 * HazardRegistry.BILLET, HazardRegistry.WASTE * HazardRegistry.BILLET * 33.5F, 0F),
    HEA242("rbmk_pellet_hea242", "Highly Enriched Americium-242", true,
            HazardRegistry.AM242 * HazardRegistry.BILLET, HazardRegistry.WASTE * HazardRegistry.BILLET * 34F, 0F),
    MEN("rbmk_pellet_men", "Medium Enriched Neptunium-237", true,
            HazardRegistry.NPF * HazardRegistry.BILLET, HazardRegistry.WASTE * HazardRegistry.BILLET * 22.5F, 0F),
    HEN("rbmk_pellet_hen", "Highly Enriched Neptunium-237", true,
            HazardRegistry.NP237 * HazardRegistry.BILLET, HazardRegistry.WASTE * HazardRegistry.BILLET * 30F, 0F),
    MOX("rbmk_pellet_mox", "Mixed MEU & LEP Oxide", true,
            HazardRegistry.MOX * HazardRegistry.BILLET, HazardRegistry.WASTE * HazardRegistry.BILLET * 25.5F, 0F),
    LES("rbmk_pellet_les", "Low Enriched Schrabidium-326", true,
            HazardRegistry.SAF * HazardRegistry.BILLET, HazardRegistry.WASTE * HazardRegistry.BILLET * 24.5F, 0F),
    MES("rbmk_pellet_mes", "Medium Enriched Schrabidium-326", true,
            HazardRegistry.SAF * HazardRegistry.BILLET, HazardRegistry.WASTE * HazardRegistry.BILLET * 30F, 0F),
    HES("rbmk_pellet_hes", "Highly Enriched Schrabidium-326", true,
            HazardRegistry.SAF * HazardRegistry.BILLET, HazardRegistry.WASTE * HazardRegistry.BILLET * 50F, 0F),
    LEAUS("rbmk_pellet_leaus", "Low Enriched Australium (Tasmanite)", true,
            0F, HazardRegistry.WASTE * HazardRegistry.BILLET * 37.5F, 0F),
    HEAUS("rbmk_pellet_heaus", "Highly Enriched Australium (Ayerite)", true,
            0F, HazardRegistry.WASTE * HazardRegistry.BILLET * 32.5F, 0F),
    PO210BE("rbmk_pellet_po210be", "Polonium-210 & Beryllium Neutron Source", false,
            HazardRegistry.PO210BE * HazardRegistry.BILLET, HazardRegistry.PO210BE * HazardRegistry.BILLET * 0.1F, 0F),
    RA226BE("rbmk_pellet_ra226be", "Radium-226 & Beryllium Neutron Source", false,
            HazardRegistry.RA226BE * HazardRegistry.BILLET, HazardRegistry.RA226BE * HazardRegistry.BILLET * 0.4F, 0F),
    PU238BE("rbmk_pellet_pu238be", "Plutonium-238 & Beryllium Neutron Source", true,
            HazardRegistry.PU238BE * HazardRegistry.BILLET, HazardRegistry.WASTE * 1.5F, 0F),
    BALEFIRE_GOLD("rbmk_pellet_balefire_gold", "Antihydrogen in a Magnetized Gold-198 Lattice", false,
            HazardRegistry.AU198 * HazardRegistry.BILLET, HazardRegistry.BF * HazardRegistry.BILLET * 0.5F, 0F),
    FLASHLEAD("rbmk_pellet_flashlead", "Antihydrogen confined by a Magnetized Gold-198 and Lead-209 Lattice", false,
            HazardRegistry.PB209 * 1.25F * HazardRegistry.BILLET, HazardRegistry.PB209 * HazardRegistry.NUGGET * 0.05F, 0F),
    BALEFIRE("rbmk_pellet_balefire", "Draconic Flames", false,
            HazardRegistry.BF * HazardRegistry.BILLET, HazardRegistry.BF * HazardRegistry.BILLET * 100F, 0F),
    ZFB_BISMUTH("rbmk_pellet_zfb_bismuth", "Zirconium Fast Breeder - LEU/HEP-241#Bi", true,
            HazardRegistry.PU241 * HazardRegistry.BILLET * 0.1F, HazardRegistry.WASTE * HazardRegistry.BILLET * 5F, 0F),
    ZFB_PU241("rbmk_pellet_zfb_pu241", "Zirconium Fast Breeder - HEU-235/HEP-240#Pu-241", true,
            HazardRegistry.PU239 * HazardRegistry.BILLET * 0.1F, HazardRegistry.WASTE * HazardRegistry.BILLET * 7.5F, 0F),
    ZFB_AM_MIX("rbmk_pellet_zfb_am_mix", "Zirconium Fast Breeder - HEP-241#MEA", true,
            HazardRegistry.PU241 * HazardRegistry.BILLET * 0.1F, HazardRegistry.WASTE * HazardRegistry.BILLET * 10F, 0F),
    DRX("rbmk_pellet_drx", "\u00a7kcan't you hear, can't you hear the thunder?", true,
            HazardRegistry.BF * HazardRegistry.BILLET, HazardRegistry.BF * HazardRegistry.BILLET * 100F, 1F / 24F);

    private static final Map<String, RbmkPelletType> BY_ID = new HashMap<>();

    static {
        for (RbmkPelletType type : values()) BY_ID.put(type.id, type);
    }

    public final String id;
    public final String fullName;
    public final boolean xenonEnabled;
    public final float baseRadiation;
    public final float depletedRadiation;
    public final float digamma;

    RbmkPelletType(String id, String fullName, boolean xenonEnabled, float baseRadiation,
                   float depletedRadiation, float digamma) {
        this.id = id;
        this.fullName = fullName;
        this.xenonEnabled = xenonEnabled;
        this.baseRadiation = baseRadiation;
        this.depletedRadiation = depletedRadiation;
        this.digamma = digamma;
    }

    /** Number of damage states in the original creative tab list (10 with xenon, else 5). */
    public int creativeStates() {
        return this.xenonEnabled ? 10 : 5;
    }

    public static RbmkPelletType byId(String id) {
        return BY_ID.get(id);
    }
}
