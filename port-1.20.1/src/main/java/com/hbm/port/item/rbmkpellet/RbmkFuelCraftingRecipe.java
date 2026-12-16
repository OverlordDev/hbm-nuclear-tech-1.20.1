package com.hbm.port.item.rbmkpellet;

import com.hbm.port.machine.rbmk.RbmkFuelRodItem;
import com.hbm.port.machine.rbmk.RbmkItems;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.crafting.handlers.RBMKFuelCraftingHandler}: the shapeless special recipe
 * that recycles one cool RBMK fuel rod into eight fuel pellets.
 *
 * <p>The original rules are kept: the grid must hold exactly one non-empty stack; it must be an
 * RBMK fuel rod with a pellet family, hull heat below 50 and core heat below 50. Assembly returns
 * nothing when the rod enrichment is above 0.99; otherwise it returns eight pellets whose damage
 * state is {@code 4 - clamp(ceil(enrichment * 5 - 1), 0, 4)} plus 5 when the poison level is at
 * least 0.5. The 32 rod-to-pellet bindings are the original {@code ItemRBMKRod(pellet)}
 * constructor arguments; {@code rbmk_fuel_test} has no pellet. As in the original handler the
 * output metadata is not clamped to the pellet family's xenon flag.</p>
 */
public class RbmkFuelCraftingRecipe implements CraftingRecipe {
    public static final RecipeSerializer<RbmkFuelCraftingRecipe> SERIALIZER =
            new SimpleCraftingRecipeSerializer<>(RbmkFuelCraftingRecipe::new);

    private static Map<Item, RbmkPelletType> rodPellets;

    private final ResourceLocation id;
    private final CraftingBookCategory category;

    public RbmkFuelCraftingRecipe(ResourceLocation id, CraftingBookCategory category) {
        this.id = id;
        this.category = category;
    }

    /** Original {@code ItemRBMKRod.pellet}, keyed by the port's rod item. */
    public static synchronized RbmkPelletType pelletForRod(Item rod) {
        if (rodPellets == null) {
            Map<Item, RbmkPelletType> map = new HashMap<>();
            map.put(RbmkItems.RBMK_FUEL_UEU.get(), RbmkPelletType.UEU);
            map.put(RbmkItems.RBMK_FUEL_MEU.get(), RbmkPelletType.MEU);
            map.put(RbmkItems.RBMK_FUEL_HEU233.get(), RbmkPelletType.HEU233);
            map.put(RbmkItems.RBMK_FUEL_HEU235.get(), RbmkPelletType.HEU235);
            map.put(RbmkItems.RBMK_FUEL_UZH.get(), RbmkPelletType.UZH);
            map.put(RbmkItems.RBMK_FUEL_THMEU.get(), RbmkPelletType.THMEU);
            map.put(RbmkItems.RBMK_FUEL_LEP.get(), RbmkPelletType.LEP);
            map.put(RbmkItems.RBMK_FUEL_MEP.get(), RbmkPelletType.MEP);
            map.put(RbmkItems.RBMK_FUEL_HEP.get(), RbmkPelletType.HEP239);
            map.put(RbmkItems.RBMK_FUEL_HEP241.get(), RbmkPelletType.HEP241);
            map.put(RbmkItems.RBMK_FUEL_LEA.get(), RbmkPelletType.LEA);
            map.put(RbmkItems.RBMK_FUEL_MEA.get(), RbmkPelletType.MEA);
            map.put(RbmkItems.RBMK_FUEL_HEA241.get(), RbmkPelletType.HEA241);
            map.put(RbmkItems.RBMK_FUEL_HEA242.get(), RbmkPelletType.HEA242);
            map.put(RbmkItems.RBMK_FUEL_MEN.get(), RbmkPelletType.MEN);
            map.put(RbmkItems.RBMK_FUEL_HEN.get(), RbmkPelletType.HEN);
            map.put(RbmkItems.RBMK_FUEL_MOX.get(), RbmkPelletType.MOX);
            map.put(RbmkItems.RBMK_FUEL_LES.get(), RbmkPelletType.LES);
            map.put(RbmkItems.RBMK_FUEL_MES.get(), RbmkPelletType.MES);
            map.put(RbmkItems.RBMK_FUEL_HES.get(), RbmkPelletType.HES);
            map.put(RbmkItems.RBMK_FUEL_LEAUS.get(), RbmkPelletType.LEAUS);
            map.put(RbmkItems.RBMK_FUEL_HEAUS.get(), RbmkPelletType.HEAUS);
            map.put(RbmkItems.RBMK_FUEL_PO210BE.get(), RbmkPelletType.PO210BE);
            map.put(RbmkItems.RBMK_FUEL_RA226BE.get(), RbmkPelletType.RA226BE);
            map.put(RbmkItems.RBMK_FUEL_PU238BE.get(), RbmkPelletType.PU238BE);
            map.put(RbmkItems.RBMK_FUEL_BALEFIRE_GOLD.get(), RbmkPelletType.BALEFIRE_GOLD);
            map.put(RbmkItems.RBMK_FUEL_FLASHLEAD.get(), RbmkPelletType.FLASHLEAD);
            map.put(RbmkItems.RBMK_FUEL_BALEFIRE.get(), RbmkPelletType.BALEFIRE);
            map.put(RbmkItems.RBMK_FUEL_ZFB_BISMUTH.get(), RbmkPelletType.ZFB_BISMUTH);
            map.put(RbmkItems.RBMK_FUEL_ZFB_PU241.get(), RbmkPelletType.ZFB_PU241);
            map.put(RbmkItems.RBMK_FUEL_ZFB_AM_MIX.get(), RbmkPelletType.ZFB_AM_MIX);
            map.put(RbmkItems.RBMK_FUEL_DRX.get(), RbmkPelletType.DRX);
            rodPellets = map;
        }
        return rodPellets.get(rod);
    }

    private static ItemStack singleStack(CraftingContainer inv) {
        ItemStack found = null;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (stack.isEmpty()) continue;
            if (found != null) return null;
            found = stack;
        }
        return found;
    }

    @Override
    public boolean matches(CraftingContainer inv, Level level) {
        ItemStack stack = singleStack(inv);
        if (stack == null) return false;
        if (pelletForRod(stack.getItem()) == null) return false;
        return RbmkFuelRodItem.getHullHeat(stack) < 50D && RbmkFuelRodItem.getCoreHeat(stack) < 50D;
    }

    @Override
    public ItemStack assemble(CraftingContainer inv, RegistryAccess access) {
        ItemStack stack = singleStack(inv);
        if (stack == null) return ItemStack.EMPTY;
        RbmkPelletType pellet = pelletForRod(stack.getItem());
        if (pellet == null) return ItemStack.EMPTY;
        double enrichment = RbmkFuelRodItem.getEnrichment(stack);
        if (enrichment > 0.99D) return ItemStack.EMPTY;
        if (RbmkFuelRodItem.getHullHeat(stack) < 50D && RbmkFuelRodItem.getCoreHeat(stack) < 50D) {
            int depletion = 4 - Mth.clamp((int) Math.ceil(enrichment * 5D - 1D), 0, 4);
            int meta = depletion + (RbmkFuelRodItem.getPoisonLevel(stack) >= 0.5D ? 5 : 0);
            return RbmkPelletItem.make(pellet, meta, 8);
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 1;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess access) {
        return ItemStack.EMPTY;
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
}
