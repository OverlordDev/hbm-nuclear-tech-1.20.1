package com.hbm.port.block.deco2;

import com.hbm.port.machine.anvil.AnvilIngredient;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilConstructionRecipe;
import com.hbm.port.machine.anvil.AnvilRecipes.AnvilOutput;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public final class PropRecycling {
    private static ItemStack stack(String name, int count) {
        return new ItemStack(ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("hbm", name)), count);
    }

    private static AnvilOutput out(String name, int count) { return new AnvilOutput(stack(name, count)); }
    private static AnvilOutput out(String name, int count, float chance) { return new AnvilOutput(stack(name, count), chance); }

    private static AnvilConstructionRecipe recycle(String name, int tier, AnvilOutput... outputs) {
        return new AnvilConstructionRecipe(new AnvilIngredient(stack(name, 1)), outputs).setTier(tier);
    }

    public static List<AnvilConstructionRecipe> recipes() {
        List<AnvilConstructionRecipe> recipes = new ArrayList<>();
        recipes.add(recycle("deco_computer", 2, out("crt_display", 1), out("scrap", 3), out("wire_fine_copper", 4),
                out("circuit_pcb", 2), out("circuit_vacuum_tube", 1, .5F), out("circuit_capacitor", 1, .75F),
                out("circuit_capacitor", 1, .5F), out("circuit_analog", 1, .1F)));
        for (String suffix : List.of("", "_broken", "_blinking", "_bsod")) {
            recipes.add(recycle("deco_crt" + suffix, 2, out("crt_display", 1), out("scrap", 2), out("wire_fine_copper", 2),
                    out("wire_fine_gold", 2, .25F), out("circuit_vacuum_tube", 1, .25F)));
        }
        recipes.add(recycle("filing_cabinet", 1, out("plate_steel", 2), out("plate_steel", 2, .5F),
                out("plate_polymer", 2, .25F), out("scrap", 1)));
        // AnvilRecipes 803-811 and 812-818: radio and tape recorder recycling, tier 2.
        recipes.add(recycle("radiorec", 2, out("plate_steel", 4), out("wire_fine_copper", 1),
                out("circuit_vacuum_tube", 1, .5F), out("ingot_polymer", 1, .25F)));
        recipes.add(recycle("tape_recorder", 2, out("ingot_steel", 1), out("ingot_tungsten", 1, .25F)));
        return recipes;
    }
}
