package com.hbm.port.machine.rbmk;

import com.hbm.port.api.fluid.HbmFluid;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code com.hbm.inventory.recipes.OutgasserRecipes}, limited to the default recipes whose
 * input and output items exist in this port: the three thorium-232 forms into thorium fuel, the
 * vanilla potato into a poisonous potato, both mushrooms into glowing mushrooms and mushroom stew
 * into glowing mushroom stew. The lithium, gold, coal/tar and PVC recipes need items or fluids
 * that are not ported yet, so they are omitted instead of being replaced by a different recipe.
 */
public final class RbmkOutgasserRecipes {
    public record Recipe(ItemStack input, ItemStack solidOutput, @Nullable HbmFluid fluidOutput, int fluidAmount) {
        public Recipe(ItemStack input, ItemStack solidOutput) {
            this(input, solidOutput, null, 0);
        }
    }

    private static List<Recipe> recipes;

    private RbmkOutgasserRecipes() { }

    private static List<Recipe> recipes() {
        if (recipes != null) return recipes;
        List<Recipe> list = new ArrayList<>();
        add(list, "ingot_th232", "ingot_thorium_fuel");
        add(list, "nugget_th232", "nugget_thorium_fuel");
        add(list, "billet_th232", "billet_thorium_fuel");
        list.add(new Recipe(new ItemStack(Items.POTATO), new ItemStack(Items.POISONOUS_POTATO)));
        Item mushroom = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", "mush"));
        if (mushroom != null) {
            list.add(new Recipe(new ItemStack(Items.BROWN_MUSHROOM), new ItemStack(mushroom)));
            list.add(new Recipe(new ItemStack(Items.RED_MUSHROOM), new ItemStack(mushroom)));
        }
        Item stew = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", "glowing_stew"));
        if (stew != null) {
            list.add(new Recipe(new ItemStack(Items.MUSHROOM_STEW), new ItemStack(stew)));
        }
        recipes = List.copyOf(list);
        return recipes;
    }

    private static void add(List<Recipe> list, String input, String output) {
        Item in = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", input));
        Item out = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", output));
        if (in == null || out == null) return;
        list.add(new Recipe(new ItemStack(in), new ItemStack(out)));
    }

    /** {@code OutgasserRecipes.getOutput}: item and damage match, NBT and count are ignored. */
    @Nullable
    public static Recipe getOutput(ItemStack input) {
        if (input.isEmpty()) return null;
        for (Recipe recipe : recipes()) {
            if (ItemStack.isSameItemSameTags(recipe.input, input)) return recipe;
        }
        return null;
    }

    public static List<Recipe> all() {
        return recipes();
    }
}
