package com.hbm.port.material.waste;

import java.util.Locale;

/**
 * The eight subtypes of 1.7.10's {@code ItemWasteShort.WasteClass}, in the original declaration order.
 *
 * <p>{@code name}, {@code liquid} and {@code gas} are the original values; the original enum only
 * stored them as data. The port registers one item per subtype, so {@link #id()} is the item id
 * suffix ({@code nuclear_waste_short_uranium235}, {@code nuclear_waste_short_tiny_uranium235}, ...).</p>
 */
public enum WasteShortClass {
    //all decayed versions include lead-types and classic nuclear waste
    URANIUM235("Uranium-235", 0, 100),          //fresh recycling makes iodine, caesium and technetium, depleted turns into neptunium
    URANIUM233("Uranium-233", 50, 100),         //fresh recycling makes iodine, caesium and technetium, depleted turns into u235
    NEPTUNIUM("Neptunium-237", 150, 500),       //funny fission fragments + polonium and pu238 and 239 / u235
    PLUTONIUM239("Plutonium-239", 250, 1000),   //funny fission fragments + pu240 and 241 / u238 (actually u236 but fuck you)
    PLUTONIUM240("Plutonium-240", 350, 1000),   //funny fission fragments + pu241 / u238  + lead
    PLUTONIUM241("Plutonium-241", 500, 1000),   //funny fission fragments + am241 / 242 / np237 + bismuth
    AMERICIUM242("Americium-242", 750, 1000),   //funny fission fragments + californium / np237 + pu241
    SCHRABIDIUM("Schrabidium-326", 1000, 1000); //funniest fission fragments

    /** Tooltip line and original {@code WasteClass.name}. */
    public final String name;
    /** Original {@code WasteClass.liquid}. */
    public final int liquid;
    /** Original {@code WasteClass.gas}. */
    public final int gas;

    WasteShortClass(String name, int liquid, int gas) {
        this.name = name;
        this.liquid = liquid;
        this.gas = gas;
    }

    /** Lowercase enum name; the 1.7.10 metadata index became this item suffix. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Original {@code ItemWasteShort.rectify}: metadata wrapped around the eight subtypes. */
    public static WasteShortClass byMetadata(int metadata) {
        return values()[Math.abs(metadata) % values().length];
    }
}
