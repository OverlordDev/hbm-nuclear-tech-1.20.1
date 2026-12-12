package com.hbm.port.material.pwr;

import com.hbm.port.material.pwr.Function.FunctionLogarithmic;
import com.hbm.port.material.pwr.Function.FunctionSqrt;
import com.hbm.port.radiation.source.HazardRegistry;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The complete PWR fuel table, copied from {@code ItemPWRFuel.EnumPWRFuel} (heat, yield and
 * reactivity) and {@code HazardRegistry.registerPWRFuel} (radiation).
 *
 * <p>The original stored all fifteen rods in one metadata item, {@code pwr_fuel}; this port
 * follows the mod's per-subtype item registration pattern, so each row also names its fresh,
 * hot and depleted items. Item order is the original enum order and is preserved because the
 * reactor and fuel-pool recipes used the enum ordinal.</p>
 *
 * <p>The two BFB rods are the only rows with a yield other than one billion: 250,000,000.</p>
 */
public final class PwrFuels {
    public static final List<PwrFuel> ALL = List.of(
            new PwrFuel("MEU", "pwr_fuel_meu", "pwr_fuel_hot_meu", "pwr_fuel_depleted_meu",
                    5.0D, 1_000_000_000D, new FunctionLogarithmic(20 * 30).withDiv(2_500),
                    HazardRegistry.getPwrFuelRadiation("meu")),
            new PwrFuel("HEU233", "pwr_fuel_heu233", "pwr_fuel_hot_heu233", "pwr_fuel_depleted_heu233",
                    7.5D, 1_000_000_000D, new FunctionSqrt(25),
                    HazardRegistry.getPwrFuelRadiation("heu233")),
            new PwrFuel("HEU235", "pwr_fuel_heu235", "pwr_fuel_hot_heu235", "pwr_fuel_depleted_heu235",
                    7.5D, 1_000_000_000D, new FunctionSqrt(22.5),
                    HazardRegistry.getPwrFuelRadiation("heu235")),
            new PwrFuel("MEN", "pwr_fuel_men", "pwr_fuel_hot_men", "pwr_fuel_depleted_men",
                    7.5D, 1_000_000_000D, new FunctionLogarithmic(22.5 * 30).withDiv(2_500),
                    HazardRegistry.getPwrFuelRadiation("men")),
            new PwrFuel("HEN237", "pwr_fuel_hen237", "pwr_fuel_hot_hen237", "pwr_fuel_depleted_hen237",
                    7.5D, 1_000_000_000D, new FunctionSqrt(27.5),
                    HazardRegistry.getPwrFuelRadiation("hen237")),
            new PwrFuel("MOX", "pwr_fuel_mox", "pwr_fuel_hot_mox", "pwr_fuel_depleted_mox",
                    7.5D, 1_000_000_000D, new FunctionLogarithmic(20 * 30).withDiv(2_500),
                    HazardRegistry.getPwrFuelRadiation("mox")),
            new PwrFuel("MEP", "pwr_fuel_mep", "pwr_fuel_hot_mep", "pwr_fuel_depleted_mep",
                    7.5D, 1_000_000_000D, new FunctionLogarithmic(22.5 * 30).withDiv(2_500),
                    HazardRegistry.getPwrFuelRadiation("mep")),
            new PwrFuel("HEP239", "pwr_fuel_hep239", "pwr_fuel_hot_hep239", "pwr_fuel_depleted_hep239",
                    10.0D, 1_000_000_000D, new FunctionSqrt(22.5),
                    HazardRegistry.getPwrFuelRadiation("hep239")),
            new PwrFuel("HEP241", "pwr_fuel_hep241", "pwr_fuel_hot_hep241", "pwr_fuel_depleted_hep241",
                    10.0D, 1_000_000_000D, new FunctionSqrt(25),
                    HazardRegistry.getPwrFuelRadiation("hep241")),
            new PwrFuel("MEA", "pwr_fuel_mea", "pwr_fuel_hot_mea", "pwr_fuel_depleted_mea",
                    7.5D, 1_000_000_000D, new FunctionLogarithmic(25 * 30).withDiv(2_500),
                    HazardRegistry.getPwrFuelRadiation("mea")),
            new PwrFuel("HEA242", "pwr_fuel_hea242", "pwr_fuel_hot_hea242", "pwr_fuel_depleted_hea242",
                    10.0D, 1_000_000_000D, new FunctionSqrt(25),
                    HazardRegistry.getPwrFuelRadiation("hea242")),
            new PwrFuel("HES326", "pwr_fuel_hes326", "pwr_fuel_hot_hes326", "pwr_fuel_depleted_hes326",
                    12.5D, 1_000_000_000D, new FunctionSqrt(27.5),
                    HazardRegistry.getPwrFuelRadiation("hes326")),
            new PwrFuel("HES327", "pwr_fuel_hes327", "pwr_fuel_hot_hes327", "pwr_fuel_depleted_hes327",
                    12.5D, 1_000_000_000D, new FunctionSqrt(30),
                    HazardRegistry.getPwrFuelRadiation("hes327")),
            new PwrFuel("BFB_AM_MIX", "pwr_fuel_bfb_am_mix", "pwr_fuel_hot_bfb_am_mix",
                    "pwr_fuel_depleted_bfb_am_mix", 2.5D, 250_000_000D, new FunctionSqrt(15),
                    HazardRegistry.getPwrFuelRadiation("bfb_am_mix")),
            new PwrFuel("BFB_PU241", "pwr_fuel_bfb_pu241", "pwr_fuel_hot_bfb_pu241",
                    "pwr_fuel_depleted_bfb_pu241", 2.5D, 250_000_000D, new FunctionSqrt(15),
                    HazardRegistry.getPwrFuelRadiation("bfb_pu241")));

    public static final Map<String, PwrFuel> BY_ID;
    public static final Map<String, PwrFuel> BY_ITEM;
    public static final Map<String, PwrFuel> BY_HOT_ITEM;
    public static final Map<String, PwrFuel> BY_DEPLETED_ITEM;

    static {
        Map<String, PwrFuel> byId = new LinkedHashMap<>();
        Map<String, PwrFuel> byItem = new LinkedHashMap<>();
        Map<String, PwrFuel> byHotItem = new LinkedHashMap<>();
        Map<String, PwrFuel> byDepletedItem = new LinkedHashMap<>();
        for (PwrFuel fuel : ALL) {
            byId.put(fuel.id(), fuel);
            byItem.put(fuel.item(), fuel);
            byHotItem.put(fuel.hotItem(), fuel);
            byDepletedItem.put(fuel.depletedItem(), fuel);
        }
        BY_ID = Collections.unmodifiableMap(byId);
        BY_ITEM = Collections.unmodifiableMap(byItem);
        BY_HOT_ITEM = Collections.unmodifiableMap(byHotItem);
        BY_DEPLETED_ITEM = Collections.unmodifiableMap(byDepletedItem);
    }

    private PwrFuels() { }

    public static PwrFuel get(String id) {
        return BY_ID.get(id);
    }

    /** Row for the original enum ordinal, or {@code null} when out of range. */
    public static PwrFuel byIndex(int index) {
        return index < 0 || index >= ALL.size() ? null : ALL.get(index);
    }
}
