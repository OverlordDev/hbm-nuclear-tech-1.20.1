package com.hbm.port.machine.foundry;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Port of {@code com.hbm.inventory.recipes.CrucibleRecipe}. */
public final class CrucibleRecipe {
    public final String name;
    public final int frequency;
    public final ItemStack icon;
    public final MoltenStack[] input;
    public final MoltenStack[] output;

    CrucibleRecipe(String name, int frequency, ItemStack icon, MoltenStack[] input, MoltenStack[] output) {
        this.name = name;
        this.frequency = frequency;
        this.icon = icon;
        this.input = input;
        this.output = output;
    }

    public String internalName() { return name; }

    public int inputAmount() {
        int content = 0;
        for (MoltenStack stack : input) content += stack.amount;
        return content;
    }

    /** {@code CrucibleRecipe.print()}, trimmed to the two sections the tooltip needs. */
    public List<Component> print() {
        List<Component> list = new ArrayList<>();
        list.add(Component.translatable("gui.recipe.input").withStyle(ChatFormatting.BOLD));
        for (MoltenStack stack : input) {
            list.add(Component.translatable(stack.material.unlocalizedName())
                    .append(": " + MatsFormat.amount(stack.amount)));
        }
        list.add(Component.translatable("gui.recipe.output").withStyle(ChatFormatting.BOLD));
        for (MoltenStack stack : output) {
            list.add(Component.translatable(stack.material.unlocalizedName())
                    .append(": " + MatsFormat.amount(stack.amount)));
        }
        return list;
    }
}
