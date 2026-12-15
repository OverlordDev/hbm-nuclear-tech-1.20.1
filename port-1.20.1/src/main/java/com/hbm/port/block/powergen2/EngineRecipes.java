package com.hbm.port.block.powergen2;

import com.hbm.port.machine.anvil.AnvilIngredient;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilConstructionRecipe;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilOutput;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public final class EngineRecipes {
    private static ItemStack stack(String name, int count) {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", name)), count);
    }

    public static void appendTo(List<AnvilConstructionRecipe> recipes) {
        AnvilIngredient gear = new AnvilIngredient(stack("gear_large", 1));
        AnvilIngredient copper = new AnvilIngredient(stack("coil_copper", 4));
        recipes.add(new AnvilConstructionRecipe(new AnvilIngredient[]{AnvilIngredient.tag("minecraft:planks", 16),
                AnvilIngredient.tag("forge:plates/steel", 6), AnvilIngredient.tag("forge:ingots/copper", 8), copper, gear},
                new AnvilOutput(new ItemStack(Machine.STIRLING.block()))).setTier(2));
        recipes.add(new AnvilConstructionRecipe(new AnvilIngredient[]{AnvilIngredient.tag("forge:plates/steel", 16),
                AnvilIngredient.tag("forge:ingots/beryllium", 6), AnvilIngredient.tag("forge:ingots/copper", 4),
                new AnvilIngredient(stack("coil_gold", 8)), new AnvilIngredient(stack("gear_large_steel", 1))},
                new AnvilOutput(new ItemStack(Machine.STEEL.block()))).setTier(2));
        recipes.add(new AnvilConstructionRecipe(new AnvilIngredient[]{new AnvilIngredient(stack("reinforced_stone", 16)),
                AnvilIngredient.tag("forge:plates/steel", 12), AnvilIngredient.tag("forge:shells/steel", 2), copper, gear},
                new AnvilOutput(new ItemStack(Machine.STEAM.block()))).setTier(2));
        for (Machine kind : List.of(Machine.STIRLING, Machine.STEEL)) {
            recycle(recipes, kind, false);
            recycle(recipes, kind, true);
        }
    }

    private static void recycle(List<AnvilConstructionRecipe> recipes, Machine kind, boolean missing) {
        boolean steel = kind == Machine.STEEL;
        ItemStack input = new ItemStack(kind.block());
        if (missing) input.getOrCreateTag().putBoolean("MissingCog", true);
        AnvilIngredient ingredient = new AnvilIngredient(input);
        List<AnvilOutput> outputs = new ArrayList<>();
        outputs.add(new AnvilOutput(stack("plate_steel", steel ? 16 : 6)));
        if (steel) outputs.add(new AnvilOutput(stack("ingot_beryllium", 6)));
        outputs.add(new AnvilOutput(stack("ingot_copper", steel ? 4 : 8)));
        outputs.add(new AnvilOutput(stack(steel ? "coil_gold" : "coil_copper", steel ? 8 : 4)));
        if (!missing) outputs.add(new AnvilOutput(stack(steel ? "gear_large_steel" : "gear_large", 1)));
        recipes.add(new AnvilConstructionRecipe(ingredient, outputs.toArray(AnvilOutput[]::new)).setTier(2));
    }
}
