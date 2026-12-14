package com.hbm.port.machine.ammopress;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code AmmoPressRecipes}.
 *
 * <p>The original table has 92 entries. Thirteen are ported here because every ingredient and the
 * output exist as items in the port. The remaining 79 need one of the {@code ModItems.casing}
 * subtypes (small, large, small steel, large steel, shotshell, buckshot, advanced buckshot), which
 * the port does not register; a fluid-dictionary ingredient (diesel, gas, balefire) for the
 * flamethrower fuel rounds; or an output item the guns slices did not port ({@code ammo_ct_hook},
 * {@code ammo_ct_mortar}). The skipped list is in {@code merge/ammopress/NOTES.md}.</p>
 *
 * <p>Original ore-dictionary ingredients are expanded to the concrete port items that belonged to
 * the same dictionary: {@code ANY_PLASTIC.ingot()} is polymer or bakelite, {@code ANY_SMOKELESS.dust()}
 * is ballistite or cordite and {@code ANY_HIGHEXPLOSIVE.ingot()} is TNT or TATB. Matching is by item
 * only, exactly like {@code AStack.matchesRecipe(stack, false)}, and the ingredient count is only
 * consumed, never used to reject a partial stack — the original {@code hasIngredients} did the same.</p>
 */
public final class AmmoPressRecipes {
    public static final int INPUT_SLOTS = 9;

    /** One press slot: any of the item ids, plus the original required count. */
    public record Ingredient(int count, String... ids) {
        public boolean matches(ItemStack stack) {
            if (stack.isEmpty()) return false;
            for (String id : ids) {
                Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", id));
                if (item != null && stack.is(item)) return true;
            }
            return false;
        }

        public ItemStack display() {
            for (String id : ids) {
                Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", id));
                if (item != null) return new ItemStack(item, Math.max(1, count));
            }
            return ItemStack.EMPTY;
        }
    }

    /** One recipe: the output item id and count, and the nine original input slots. */
    public record Recipe(String output, int outputCount, Ingredient[] input) {
        public Ingredient ingredient(int slot) {
            return slot < 0 || slot >= INPUT_SLOTS ? null : input[slot];
        }
    }

    private static final List<Recipe> RECIPES = List.of(
            /* 75: FLAME_NAPALM */
            recipe("ammo_flame_napalm", 1,
                    null, ing(1, "plate_steel"), null,
                    null, ing(1, "canister_napalm"), null,
                    null, ing(1, "plate_steel"), null),
            /* 78: CAPACITOR */
            recipe("ammo_capacitor", 4,
                    null, ing(1, "ingot_polymer", "ingot_bakelite"), null,
                    null, ing(4, "billet_silicon"), null,
                    null, ing(1, "ingot_polymer", "ingot_bakelite"), null),
            /* 79: CAPACITOR_OVERCHARGE */
            recipe("ammo_capacitor_overcharge", 4,
                    null, ing(1, "ingot_polymer", "ingot_bakelite"), null,
                    null, ing(6, "billet_silicon"), null,
                    null, ing(1, "ingot_polymer", "ingot_bakelite"), null),
            /* 80: CAPACITOR_IR */
            recipe("ammo_capacitor_ir", 4,
                    null, ing(1, "ingot_polymer", "ingot_bakelite"), null,
                    null, ing(1, "ingot_niobium"), null,
                    null, ing(1, "ingot_polymer", "ingot_bakelite"), null),
            /* 81: TAU_URANIUM */
            recipe("ammo_tau_uranium", 16,
                    null, ing(1, "plate_lead"), null,
                    null, ing(1, "ingot_u238"), null,
                    null, ing(1, "plate_lead"), null),
            /* 82: COIL_TUNGSTEN */
            recipe("ammo_coil_tungsten", 4,
                    null, null, null,
                    null, ing(1, "ingot_tungsten"), null,
                    null, null, null),
            /* 83: COIL_FERROURANIUM */
            recipe("ammo_coil_ferrouranium", 4,
                    null, null, null,
                    null, ing(1, "ingot_ferrouranium"), null,
                    null, null, null),
            /* 84: NUKE_STANDARD */
            recipe("ammo_nuke_standard", 1,
                    null, ing(1, "nugget_pu239"), null,
                    null, ing(1, "assembly_nuke"), null,
                    null, null, null),
            /* 85: NUKE_DEMO */
            recipe("ammo_nuke_demo", 1,
                    null, ing(2, "nugget_pu239"), null,
                    null, ing(1, "assembly_nuke"), null,
                    null, null, null),
            /* 86: NUKE_HIGH */
            recipe("ammo_nuke_high", 1,
                    null, ing(4, "nugget_pu239"), null,
                    null, ing(1, "assembly_nuke"), null,
                    null, null, null),
            /* 87: NUKE_TOTS */
            recipe("ammo_nuke_tots", 1,
                    null, ing(2, "nugget_pu239"), null,
                    null, ing(2, "ball_tatb"), null,
                    null, ing(4, "plate_steel"), null),
            /* 89: NUKE_BALEFIRE */
            recipe("ammo_nuke_balefire", 1,
                    null, ing(1, "egg_balefire_shard"), null,
                    null, ing(1, "assembly_nuke"), null,
                    null, null, null),
            /* 92: ammo_dgk */
            recipe("ammo_dgk", 1,
                    null, ing(5, "ingot_steel"), null,
                    null, ing(5, "ballistite", "cordite"), null,
                    null, ing(5, "plate_gunmetal"), null));

    private AmmoPressRecipes() { }

    private static Ingredient ing(int count, String... ids) {
        return new Ingredient(count, ids);
    }

    private static Recipe recipe(String output, int outputCount, Ingredient... input) {
        if (input.length != INPUT_SLOTS) throw new IllegalArgumentException("Ammo press recipe " + output + " needs 9 slots");
        return new Recipe(output, outputCount, input);
    }

    public static List<Recipe> recipes() { return RECIPES; }

    public static int recipeCount() { return RECIPES.size(); }

    public static Recipe get(int index) {
        return index < 0 || index >= RECIPES.size() ? null : RECIPES.get(index);
    }

    public static int indexOf(String outputId) {
        for (int i = 0; i < RECIPES.size(); i++) if (RECIPES.get(i).output().equals(outputId)) return i;
        return -1;
    }

    public static ItemStack output(Recipe recipe) {
        if (recipe == null) return ItemStack.EMPTY;
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", recipe.output()));
        return item == null ? ItemStack.EMPTY : new ItemStack(item, recipe.outputCount());
    }

    public static boolean matches(Recipe recipe, int slot, ItemStack stack) {
        Ingredient ingredient = recipe == null ? null : recipe.ingredient(slot);
        return ingredient != null && ingredient.matches(stack);
    }

    /** Original {@code hasIngredients}: empty slots must stay empty, filled slots only match the item. */
    public static boolean hasIngredients(Recipe recipe, Container container) {
        if (recipe == null) return false;
        for (int i = 0; i < INPUT_SLOTS; i++) {
            Ingredient ingredient = recipe.input()[i];
            ItemStack stack = container.getItem(i);
            if (ingredient == null) {
                if (!stack.isEmpty()) return false;
            } else if (!ingredient.matches(stack)) {
                return false;
            }
        }
        return true;
    }

    /** Original {@code produceAmmo} decrement loop; {@code shrink} clamps exactly like {@code decrStackSize}. */
    public static void consume(Recipe recipe, Container container) {
        if (recipe == null) return;
        for (int i = 0; i < INPUT_SLOTS; i++) {
            Ingredient ingredient = recipe.input()[i];
            if (ingredient == null) continue;
            ItemStack stack = container.getItem(i);
            stack.shrink(ingredient.count());
            if (stack.isEmpty()) container.setItem(i, ItemStack.EMPTY);
        }
        container.setChanged();
    }

    public static ItemStack displayIngredient(Recipe recipe, int slot) {
        Ingredient ingredient = recipe == null ? null : recipe.ingredient(slot);
        return ingredient == null ? ItemStack.EMPTY : ingredient.display();
    }
}
