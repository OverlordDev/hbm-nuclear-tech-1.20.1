package com.hbm.port.machine.utilmachines;

import com.hbm.port.api.fluid.HbmFluid;
import javax.annotation.Nullable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * One entry of {@code CombinationRecipes}: an input ingredient, an optional item output and an
 * optional fluid byproduct with its amount in mB.
 *
 * <p>{@code exact} mirrors the original two-pass lookup: {@code CombinationRecipes.getOutput}
 * first looks the stack up as a {@code ComparableStack} (item + damage) and only then walks the ore
 * dictionary keys, so a direct item entry always wins over a tag entry. The port keeps that order.</p>
 */
public record CombinationRecipe(Ingredient input, boolean exact, ItemStack output,
        @Nullable HbmFluid fluid, int fluidAmount) {

    public boolean hasOutput() { return !this.output.isEmpty(); }
    public boolean hasFluid() { return this.fluid != null; }

    public CombinationRecipe {
        output = output == null ? ItemStack.EMPTY : output;
    }
}
