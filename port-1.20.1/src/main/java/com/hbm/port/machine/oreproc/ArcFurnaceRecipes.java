package com.hbm.port.machine.oreproc;

import com.hbm.port.machine.foundry.FoundryRegistration;
import com.hbm.port.machine.foundry.ItemScraps;
import com.hbm.port.machine.foundry.MoltenMaterial;
import com.hbm.port.machine.foundry.MoltenMaterials;
import com.hbm.port.machine.foundry.MoltenStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

/**
 * Port of the lookup half of {@code ArcFurnaceRecipes}.
 *
 * <p>The original registered its solid and liquid entries with an "occupied" set so that each
 * input maps to exactly one solid and one liquid recipe. The port keeps that rule inside the mode
 * filters: {@link #findSolid} only sees entries with a solid output and {@link #findLiquid} only
 * entries with a molten output.</p>
 *
 * <p>Liquid recipes can also be produced by the original autogen pass: every smeltable material
 * contributed one entry for each ore-dictionary shape. The port derives the same data from the
 * foundry's material table and the {@code forge:<shape>/<material>} item tags, which is the
 * 1.20.1 replacement for the 1.7.10 ore dictionary. Only materials defined by
 * {@link MoltenMaterials} participate; no material is invented.</p>
 */
public final class ArcFurnaceRecipes {
    private static final Map<Item, Optional<ArcFurnaceRecipe>> AUTOGEN = new HashMap<>();

    private ArcFurnaceRecipes() { }

    /** {@code ArcFurnaceRecipes.getOutput(stack, liquid)}, restricted to the selected mode. */
    @Nullable
    public static ArcFurnaceRecipe getOutput(Level level, ItemStack stack, boolean liquid) {
        return liquid ? findLiquid(level, stack) : findSolid(level, stack);
    }

    @Nullable
    public static ArcFurnaceRecipe findSolid(Level level, ItemStack stack) {
        if (level == null || stack.isEmpty()) return null;
        for (ArcFurnaceRecipe recipe : level.getRecipeManager().getAllRecipesFor(OreProcRegistration.ARC_FURNACE_TYPE.get())) {
            if (!recipe.hasSolid()) continue;
            if (recipe.input().test(stack)) return recipe;
        }
        return null;
    }

    @Nullable
    public static ArcFurnaceRecipe findLiquid(Level level, ItemStack stack) {
        if (level == null || stack.isEmpty()) return null;
        for (ArcFurnaceRecipe recipe : level.getRecipeManager().getAllRecipesFor(OreProcRegistration.ARC_FURNACE_TYPE.get())) {
            if (!recipe.hasLiquid()) continue;
            if (recipe.input().test(stack)) return recipe;
        }

        // The original getOutput special-cases scraps before any recipe lookup.
        if (stack.is(FoundryRegistration.SCRAPS)) {
            MoltenStack scrap = ItemScraps.getMats(stack);
            if (scrap == null || scrap.material.behavior() != MoltenMaterial.SmeltingBehavior.SMELTABLE) return null;
            return new ArcFurnaceRecipe(new ResourceLocation("hbm", "arc_furnace/scrap_autogen"),
                    Ingredient.of(stack), ItemStack.EMPTY, List.of(scrap));
        }

        return AUTOGEN.computeIfAbsent(stack.getItem(), item -> Optional.ofNullable(autogen(stack))).orElse(null);
    }

    /** The original material autogen, resolved through the foundry's tag-to-material table. */
    @Nullable
    private static ArcFurnaceRecipe autogen(ItemStack stack) {
        List<MoltenStack> fluids = new ArrayList<>();
        for (MoltenStack entry : MoltenMaterials.getSmeltingMaterials(stack)) {
            if (entry.material.behavior() != MoltenMaterial.SmeltingBehavior.SMELTABLE) continue;
            if (entry.amount <= 0) continue;
            fluids.add(entry);
        }
        if (fluids.isEmpty()) return null;

        ResourceLocation id = new ResourceLocation("hbm", "arc_furnace/autogen_" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
        return new ArcFurnaceRecipe(id, Ingredient.of(stack), ItemStack.EMPTY, fluids);
    }

    /** The original {@code getStackAmount}. */
    public static int getStackAmount(List<MoltenStack> stacks) {
        int amount = 0;
        for (MoltenStack stack : stacks) amount += stack.amount;
        return amount;
    }
}
