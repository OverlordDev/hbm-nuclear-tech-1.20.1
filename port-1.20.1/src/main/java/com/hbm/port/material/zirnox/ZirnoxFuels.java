package com.hbm.port.material.zirnox;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The complete ZIRNOX fuel table, copied from {@code ItemZirnoxRod.EnumZirnoxType} (values)
 * and {@code TileEntityReactorZirnox.fuelMap} (depletion/breeding targets).
 *
 * <p>The original stored all eleven rods in one metadata item, {@code rod_zirnox}; this port
 * follows the mod's per-subtype item registration pattern, so each row also names its item.
 * Textures are the original {@code rod_zirnox_<subtype>} names. The depleted natural uranium
 * rod reuses {@code rod_zirnox_uranium_fuel_depleted}, exactly like {@code ModItems}.</p>
 */
public final class ZirnoxFuels {
    public static final String EMPTY_ROD = "rod_zirnox_empty";
    public static final String TRITIUM_ROD = "rod_zirnox_tritium";

    public static final List<ZirnoxFuel> ALL = List.of(
            new ZirnoxFuel("NATURAL_URANIUM_FUEL", "rod_zirnox_natural_uranium_fuel", 250_000, 30, false,
                    "rod_zirnox_natural_uranium_fuel", "rod_zirnox_natural_uranium_fuel_depleted", null),
            new ZirnoxFuel("URANIUM_FUEL", "rod_zirnox_uranium_fuel", 200_000, 50, false,
                    "rod_zirnox_uranium_fuel", "rod_zirnox_uranium_fuel_depleted", null),
            new ZirnoxFuel("TH232", "rod_zirnox_th232", 20_000, 0, true,
                    "rod_zirnox_th232", "rod_zirnox_thorium_fuel", "THORIUM_FUEL"),
            new ZirnoxFuel("THORIUM_FUEL", "rod_zirnox_thorium_fuel", 200_000, 40, false,
                    "rod_zirnox_thorium_fuel", "rod_zirnox_thorium_fuel_depleted", null),
            new ZirnoxFuel("MOX_FUEL", "rod_zirnox_mox_fuel", 165_000, 75, false,
                    "rod_zirnox_mox_fuel", "rod_zirnox_mox_fuel_depleted", null),
            new ZirnoxFuel("PLUTONIUM_FUEL", "rod_zirnox_plutonium_fuel", 175_000, 65, false,
                    "rod_zirnox_plutonium_fuel", "rod_zirnox_plutonium_fuel_depleted", null),
            new ZirnoxFuel("U233_FUEL", "rod_zirnox_u233_fuel", 150_000, 100, false,
                    "rod_zirnox_u233_fuel", "rod_zirnox_u233_fuel_depleted", null),
            new ZirnoxFuel("U235_FUEL", "rod_zirnox_u235_fuel", 165_000, 85, false,
                    "rod_zirnox_u235_fuel", "rod_zirnox_u235_fuel_depleted", null),
            new ZirnoxFuel("LES_FUEL", "rod_zirnox_les_fuel", 150_000, 150, false,
                    "rod_zirnox_les_fuel", "rod_zirnox_les_fuel_depleted", null),
            new ZirnoxFuel("LITHIUM", "rod_zirnox_lithium", 20_000, 0, true,
                    "rod_zirnox_lithium", TRITIUM_ROD, null),
            new ZirnoxFuel("ZFB_MOX", "rod_zirnox_zfb_mox", 50_000, 35, false,
                    "rod_zirnox_zfb_mox", "rod_zirnox_zfb_mox_depleted", null));

    public static final Map<String, ZirnoxFuel> BY_ID;
    public static final Map<String, ZirnoxFuel> BY_ITEM;
    /** Depleted rod item name to texture name, from the {@code ModItems} registrations. */
    public static final Map<String, String> DEPLETED_TEXTURES;

    static {
        Map<String, ZirnoxFuel> byId = new LinkedHashMap<>();
        Map<String, ZirnoxFuel> byItem = new LinkedHashMap<>();
        Map<String, String> depletedTextures = new LinkedHashMap<>();
        for (ZirnoxFuel fuel : ALL) {
            byId.put(fuel.id(), fuel);
            byItem.put(fuel.item(), fuel);
            if (fuel.breeding()) continue;
            depletedTextures.put(fuel.outputItem(), fuel.item() + "_depleted");
        }
        depletedTextures.put("rod_zirnox_natural_uranium_fuel_depleted", "rod_zirnox_uranium_fuel_depleted");
        BY_ID = Collections.unmodifiableMap(byId);
        BY_ITEM = Collections.unmodifiableMap(byItem);
        DEPLETED_TEXTURES = Collections.unmodifiableMap(depletedTextures);
    }

    private ZirnoxFuels() { }

    public static ZirnoxFuel get(String id) {
        return BY_ID.get(id);
    }

    public static ZirnoxFuel forItem(String itemName) {
        return BY_ITEM.get(itemName);
    }
}
