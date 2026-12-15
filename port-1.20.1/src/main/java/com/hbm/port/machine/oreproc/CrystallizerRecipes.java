package com.hbm.port.machine.oreproc;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.block.barbwire.BarbwireRegistration;
import com.hbm.port.block.deco.Deco2Registration;
import com.hbm.port.block.pile.PileRegistration;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

/** Port of the lookup half of {@code CrystallizerRecipes}. */
public final class CrystallizerRecipes {
    private CrystallizerRecipes() { }

    /**
     * {@code CrystallizerRecipes.getOutput(stack, tankType)}: the first recipe whose ingredient
     * matches the stack and whose acid equals the tank type. The original also fell back to the
     * ore dictionary; the port's ingredients carry the tag form directly.
     */
    @Nullable
    public static CrystallizerRecipe getOutput(Level level, ItemStack stack, HbmFluid type) {
        if (level == null || stack.isEmpty() || type == null || type.isNone()) return null;
        for (CrystallizerRecipe recipe : level.getRecipeManager().getAllRecipesFor(OreProcRegistration.CRYSTALLIZER_TYPE.get())) {
            if (recipe.acid() != type) continue;
            if (recipe.input().test(stack)) return recipe;
        }
        // Allow datapacks to override the built-in concrete filling operation.
        if (type == HbmFluids.CONCRETE && stack.is(BarbwireRegistration.REBAR.get().asItem())) {
            return new CrystallizerRecipe(ResourceLocation.parse("hbm:crystallizer/rebar_to_concrete_rebar"),
                    Ingredient.of(BarbwireRegistration.REBAR.get()), type, 1000, 1, 1, 0,
                    new ItemStack(Deco2Registration.CONCRETE_REBAR.get()));
        }
        if (type == HbmFluids.PEROXIDE && stack.is(net.minecraft.world.item.Items.COAL_BLOCK)) {
            return PileRegistration.graphiteRecipe();
        }
        return null;
    }
}
