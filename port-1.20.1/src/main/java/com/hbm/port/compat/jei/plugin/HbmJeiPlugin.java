package com.hbm.port.compat.jei.plugin;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.compat.jei.RecipeViews;
import com.hbm.port.compat.jei.RecipeViews.Category;
import com.hbm.port.compat.jei.RecipeViews.FluidAmount;
import com.hbm.port.compat.jei.RecipeViews.View;
import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IModIngredientRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

/** Recipe viewer integration. JEI finds this class by annotation; nothing else references it. */
@JeiPlugin
public class HbmJeiPlugin implements IModPlugin {
    private List<Category> categories = List.of();

    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(HbmPort.MOD_ID, "jei");
    }

    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        Item scraps = ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, "scraps"));
        if (scraps != null && scraps != Items.AIR) registration.useNbtForSubtypes(scraps);
    }

    @Override
    public void registerIngredients(IModIngredientRegistration registration) {
        List<FluidAmount> fluids = HbmFluids.all().stream()
                .filter(fluid -> !fluid.isNone())
                .map(fluid -> new FluidAmount(fluid, 0, 0))
                .toList();
        registration.register(HbmFluidIngredient.TYPE, fluids, new HbmFluidIngredient.Helper(),
                new HbmFluidIngredient.Renderer());
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        categories = Minecraft.getInstance().level == null ? List.of()
                : RecipeViews.build(Minecraft.getInstance().level).categories();
        for (Category category : categories) {
            registration.addRecipeCategories(new ViewCategory(category, type(category),
                    registration.getJeiHelpers().getGuiHelper()));
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        for (Category category : categories) registration.addRecipes(type(category), category.views());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (Category category : categories) {
            for (ItemStack machine : machines(category)) registration.addRecipeCatalyst(machine, type(category));
        }
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        // JEI puts its tag listings ahead of mod categories, and nearly every HBM item is tagged:
        // without this, pressing R on a machine opens its block tags instead of its recipe.
        var recipes = runtime.getRecipeManager();
        recipes.createRecipeCategoryLookup().includeHidden().get()
                .map(category -> category.getRecipeType())
                .filter(t -> t.getUid().getPath().startsWith("tag_recipes"))
                .toList()
                .forEach(recipes::hideRecipeCategory);
    }

    static RecipeType<View> type(Category category) {
        return RecipeType.create(HbmPort.MOD_ID, category.id(), View.class);
    }

    static List<ItemStack> machines(Category category) {
        List<ItemStack> stacks = new ArrayList<>();
        for (String id : category.machines()) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, id));
            if (item != null && item != Items.AIR) stacks.add(new ItemStack(item));
        }
        return stacks;
    }
}
