package com.hbm.port.machine.reactorlegacy;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.inventory.recipes.BreederRecipes} (the ten {@code setRecipe} rows).
 *
 * <p>The original registers each base row for the single rod with the given flux, the dual rod
 * with {@code flux * 2} and the quad rod with {@code flux * 3}. All thirty values are reproduced
 * below; the eleventh original entry, {@code meteorite_sword_etched -> meteorite_sword_bred}
 * (flux 1000), is omitted because neither meteorite sword exists in the port.</p>
 */
public final class BreederRecipes {
    /** {@code BreederRecipes.BreederRecipe}. */
    public record Recipe(Item output, int flux) { }

    private record Base(BreedingRodItem.Type input, BreedingRodItem.Type output, int flux) { }

    private static final Base[] BASE = {
            new Base(BreedingRodItem.Type.LITHIUM, BreedingRodItem.Type.TRITIUM, 200),
            new Base(BreedingRodItem.Type.CO, BreedingRodItem.Type.CO60, 100),
            new Base(BreedingRodItem.Type.RA226, BreedingRodItem.Type.AC227, 300),
            new Base(BreedingRodItem.Type.TH232, BreedingRodItem.Type.THF, 500),
            new Base(BreedingRodItem.Type.U235, BreedingRodItem.Type.NP237, 300),
            new Base(BreedingRodItem.Type.NP237, BreedingRodItem.Type.PU238, 200),
            new Base(BreedingRodItem.Type.PU238, BreedingRodItem.Type.PU239, 1000),
            new Base(BreedingRodItem.Type.U238, BreedingRodItem.Type.RGP, 300),
            new Base(BreedingRodItem.Type.URANIUM, BreedingRodItem.Type.RGP, 200),
            new Base(BreedingRodItem.Type.RGP, BreedingRodItem.Type.WASTE, 200)
    };

    private static Map<Item, Recipe> recipes;

    private BreederRecipes() { }

    private static Map<Item, Recipe> recipes() {
        if (recipes == null) {
            Map<Item, Recipe> map = new LinkedHashMap<>();
            for (Base base : BASE) {
                put(map, base, BreedingRodItem.Size.SINGLE, 1);
                put(map, base, BreedingRodItem.Size.DUAL, 2);
                put(map, base, BreedingRodItem.Size.QUAD, 3);
            }
            Item etched = com.hbm.port.item.miscitems.MiscItemsRegistration.item("meteorite_sword_etched");
            Item bred = com.hbm.port.item.miscitems.MiscItemsRegistration.item("meteorite_sword_bred");
            if (etched != null && bred != null) map.put(etched, new Recipe(bred, 1000));
            recipes = map;
        }
        return recipes;
    }

    private static void put(Map<Item, Recipe> map, Base base, BreedingRodItem.Size size, int multiplier) {
        Item input = ReactorLegacyRegistration.rod(base.input(), size);
        Item output = ReactorLegacyRegistration.rod(base.output(), size);
        if (input != null && output != null) map.put(input, new Recipe(output, base.flux() * multiplier));
    }

    /** {@code BreederRecipes.getOutput}: null for empty stacks and for every non-recipe item. */
    public static Recipe getOutput(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        return recipes().get(stack.getItem());
    }

    /** All thirty recipes in registration order, for tests and documentation. */
    public static Map<Item, Recipe> all() {
        return Collections.unmodifiableMap(recipes());
    }
}
