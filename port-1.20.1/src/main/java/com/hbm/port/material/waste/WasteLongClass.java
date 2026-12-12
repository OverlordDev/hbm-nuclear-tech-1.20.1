package com.hbm.port.material.waste;

import java.util.Locale;

/**
 * The five subtypes of 1.7.10's {@code ItemWasteLong.WasteClass}, in the original declaration order.
 *
 * <p>The port registers one item per subtype, so {@link #id()} is the item id suffix
 * ({@code nuclear_waste_long_uranium235}, {@code nuclear_waste_long_tiny_uranium235}, ...).
 * {@code name}, {@code liquid} and {@code gas} are copied verbatim from the original enum; the
 * original only stored them as data and never consumed them in {@code ItemWasteLong}, so they stay
 * data here as well.</p>
 */
public enum WasteLongClass {
    //all decayed versions include lead-types and classic nuclear waste
    URANIUM235("Uranium-235", 0, 0),      //plutonium 239 and 240, neptunium 237 / -
    URANIUM233("Uranium-233", 0, 50),     //uranium 235, plutonium 239, neptunium 237 / -
    NEPTUNIUM("Neptunium-237", 0, 100),   //plutonium 239 and uranium 238 / -
    THORIUM("Thorium-232", 0, 0),         //uranium 233 and uranium 235 / -
    SCHRABIDIUM("Schrabidium-326", 0, 250); //tantalum, neodymium, solinium, euphemium, ghiorsium-336 / -

    /** Tooltip line and original {@code WasteClass.name}. */
    public final String name;
    /** Original {@code WasteClass.liquid}. */
    public final int liquid;
    /** Original {@code WasteClass.gas}. */
    public final int gas;

    WasteLongClass(String name, int liquid, int gas) {
        this.name = name;
        this.liquid = liquid;
        this.gas = gas;
    }

    /** Lowercase enum name; the 1.7.10 metadata index became this item suffix. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Original {@code ItemWasteLong.rectify}: metadata wrapped around the five subtypes. */
    public static WasteLongClass byMetadata(int metadata) {
        return values()[Math.abs(metadata) % values().length];
    }
}
