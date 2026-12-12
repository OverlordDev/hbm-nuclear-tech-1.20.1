package com.hbm.port.weapon.grenade;

import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Port of {@code GrenadeCraftingHandler}: a special crafting recipe that combines exactly one shell,
 * one filling, one fuze and an optional extra into the universal grenade, writing the assembly NBT.
 *
 * <p>The original {@code matches} rules are kept: no foreign item, no more than four items, at most
 * one of each component and the filling must accept the shell. The recipe has no pattern in JSON
 * ({@code {"type": "hbm:grenade_assembly"}}), exactly like the original handler had no shape.</p>
 */
public class GrenadeAssemblyRecipe implements CraftingRecipe {
    public static final RecipeSerializer<GrenadeAssemblyRecipe> SERIALIZER =
            new SimpleCraftingRecipeSerializer<>(GrenadeAssemblyRecipe::new);

    private final ResourceLocation id;
    private final CraftingBookCategory category;

    public GrenadeAssemblyRecipe(ResourceLocation id, CraftingBookCategory category) {
        this.id = id;
        this.category = category;
    }

    @Override
    public boolean matches(CraftingContainer inv, Level level) {
        if (hasForeignObject(inv)) return false;
        GrenadeShell shell = shell(inv);
        GrenadeFilling filling = filling(inv);
        if (shell == null || filling == null || !filling.compatibleShells().contains(shell)) return false;
        return fuze(inv) != null;
    }

    @Override
    public ItemStack assemble(CraftingContainer inv, RegistryAccess access) {
        GrenadeShell shell = shell(inv);
        GrenadeFilling filling = filling(inv);
        GrenadeFuze fuze = fuze(inv);
        if (shell == null || filling == null || fuze == null) return ItemStack.EMPTY;
        GrenadeExtra extra = extra(inv);
        return ItemGrenadeUniversal.make(shell, filling, fuze, extra);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 4;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess access) {
        return new ItemStack(GrenadeRegistration.GRENADE_UNIVERSAL.get());
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.create();
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public CraftingBookCategory category() {
        return category;
    }

    /** {@code GrenadeCraftingHandler.hasForeignObject}. */
    public static boolean hasForeignObject(CraftingContainer inv) {
        int count = 0;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) continue;
            if (!isComponent(stack)) return true;
            if (++count > 4) return true;
        }
        return false;
    }

    public static boolean isComponent(ItemStack stack) {
        return stack.getItem() instanceof ItemGrenadeShell
                || stack.getItem() instanceof ItemGrenadeFilling
                || stack.getItem() instanceof ItemGrenadeFuze
                || stack.getItem() instanceof ItemGrenadeExtra;
    }

    /** {@code GrenadeCraftingHandler.getFirst} for shells: null when absent or duplicated. */
    public static GrenadeShell shell(CraftingContainer inv) {
        GrenadeShell found = null;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!(stack.getItem() instanceof ItemGrenadeShell shell)) continue;
            if (found != null) return null;
            found = shell.shell();
        }
        return found;
    }

    public static GrenadeFilling filling(CraftingContainer inv) {
        GrenadeFilling found = null;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!(stack.getItem() instanceof ItemGrenadeFilling filling)) continue;
            if (found != null) return null;
            found = filling.filling();
        }
        return found;
    }

    public static GrenadeFuze fuze(CraftingContainer inv) {
        GrenadeFuze found = null;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!(stack.getItem() instanceof ItemGrenadeFuze fuze)) continue;
            if (found != null) return null;
            found = fuze.fuze();
        }
        return found;
    }

    public static GrenadeExtra extra(CraftingContainer inv) {
        GrenadeExtra found = null;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!(stack.getItem() instanceof ItemGrenadeExtra extra)) continue;
            if (found != null) return null;
            found = extra.extra();
        }
        return found;
    }
}
