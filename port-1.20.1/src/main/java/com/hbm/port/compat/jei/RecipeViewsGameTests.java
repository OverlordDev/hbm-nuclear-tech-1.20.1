package com.hbm.port.compat.jei;

import com.hbm.port.HbmPort;
import com.hbm.port.compat.jei.RecipeViews.Category;
import com.hbm.port.compat.jei.RecipeViews.Part;
import com.hbm.port.compat.jei.RecipeViews.View;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class RecipeViewsGameTests {
    /** Categories backed by one datapack recipe type each: nothing may be dropped on the way. */
    private static final String[] DATAPACK = {
            "assembly_factory", "shredder", "centrifuge", "crystallizer", "chemical_plant", "mixer", "refinery",
            "fraction", "cracking", "reforming", "coker", "pyro_oven", "liquefactor", "solidifier", "arc_welder",
            "soldering", "rotary_furnace", "arc_furnace", "electrolyser_fluid", "electrolyser_metal", "purex",
            "blast_furnace"
    };

    @GameTest(template = "empty")
    public static void everyMachineRecipeHasARecipeViewerEntry(GameTestHelper helper) {
        var result = RecipeViews.build(helper.getLevel());
        if (!result.failures().isEmpty()) { helper.fail("categories failed to build: " + result.failures()); return; }

        Map<String, Integer> sizes = new TreeMap<>();
        for (Category category : result.categories()) {
            sizes.put(category.id(), category.views().size());
            if (category.machines().isEmpty()) { helper.fail(category.id() + " has no machine"); return; }
            for (String machine : category.machines()) {
                if (BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", machine)) == Items.AIR) {
                    helper.fail(category.id() + " names a missing machine item: " + machine); return;
                }
            }
            for (View view : category.views()) {
                if (view.inputs().isEmpty() || view.outputs().isEmpty()) {
                    helper.fail(category.id() + " has a recipe without inputs or outputs: " + view); return;
                }
                for (Part part : view.inputs()) if (broken(part)) { helper.fail(category.id() + " bad input " + part); return; }
                for (Part part : view.outputs()) if (broken(part)) { helper.fail(category.id() + " bad output " + part); return; }
            }
        }

        var recipes = helper.getLevel().getRecipeManager().getRecipes();
        for (String type : DATAPACK) {
            long loaded = recipes.stream()
                    .filter(r -> new ResourceLocation("hbm", type).equals(BuiltInRegistries.RECIPE_TYPE.getKey(r.getType())))
                    .count();
            if (loaded == 0 || sizes.getOrDefault(type, 0) != loaded) {
                helper.fail(type + ": " + loaded + " recipes loaded, " + sizes.getOrDefault(type, 0) + " shown"); return;
            }
        }
        long assembly = recipes.stream().filter(r -> {
            ResourceLocation id = BuiltInRegistries.RECIPE_TYPE.getKey(r.getType());
            return new ResourceLocation("hbm", "assembly").equals(id) || new ResourceLocation("hbm", "pile_assembly").equals(id);
        }).count();
        if (sizes.getOrDefault("assembly", 0) != assembly) {
            helper.fail("assembly: " + assembly + " recipes loaded, " + sizes.get("assembly") + " shown"); return;
        }
        for (String table : new String[]{"anvil_construction", "anvil_smithing", "press", "crucible", "cyclotron", "silex",
                "gas_centrifuge", "exposure_chamber", "compressor", "radiolysis", "combination", "rock_mill",
                "precision_assembly", "ammo_press", "breeding_reactor", "rbmk_outgasser", "fusion", "fusion_breeder",
                "plasma_forge", "hydrotreating"}) {
            if (!sizes.containsKey(table)) { helper.fail("no recipes shown for " + table); return; }
        }
        helper.succeed();
    }

    private static boolean broken(Part part) {
        if (part.fluid() != null) return part.fluid().fluid() == null || part.fluid().fluid().isNone();
        return part.items().isEmpty() || part.items().stream().anyMatch(stack -> stack.isEmpty());
    }
}
