package com.hbm.port.machine.turret;

import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.crafting.handlers.CargoShellCraftingHandler}: combines one empty
 * {@code ammo_arty_cargo} (no NBT) with any one item that has no crafting container remainder and
 * writes the cargo item into the shell's original {@code cargo} NBT compound.
 */
public class CargoShellRecipe extends CustomRecipe {
    public CargoShellRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    private static boolean isEmptyCargoShell(ItemStack stack) {
        return stack.is(Turret2Registration.AMMO_ARTY_CARGO.get()) && stack.getTag() == null;
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        if (container.getWidth() != 3 || container.getHeight() != 3) return false;
        int itemCount = 0;
        int shellCount = 0;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) continue;
            if (stack.hasCraftingRemainingItem()) return false;
            itemCount++;
            if (isEmptyCargoShell(stack)) shellCount++;
        }
        return itemCount == 2 && shellCount == 1;
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess access) {
        ItemStack shell = ItemStack.EMPTY;
        ItemStack cargo = ItemStack.EMPTY;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = container.getItem(i);
            if (stack.isEmpty()) continue;
            if (isEmptyCargoShell(stack)) {
                shell = stack.copy();
                shell.setCount(1);
            } else {
                cargo = stack.copy();
                cargo.setCount(1);
            }
        }
        if (shell.isEmpty() || cargo.isEmpty()) return ItemStack.EMPTY;
        CompoundTag tag = shell.getOrCreateTag();
        tag.put("cargo", cargo.save(new CompoundTag()));
        return shell;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess access) {
        return new ItemStack(Turret2Registration.AMMO_ARTY_CARGO.get());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return TurretRegistration.CARGO_SHELL_RECIPE.get();
    }
}
