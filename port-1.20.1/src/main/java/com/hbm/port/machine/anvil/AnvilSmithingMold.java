package com.hbm.port.machine.anvil;

import com.hbm.port.machine.foundry.ItemMold;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Port of {@code AnvilSmithingMold}: a sample of the wanted shape on the left and a blank on the
 * right. The sample must be the exact count and is not consumed.
 */
public class AnvilSmithingMold extends AnvilSmithingRecipe {
    public AnvilSmithingMold(int mold, AnvilIngredient sample) {
        super(1, ItemMold.stackFor(ItemMold.moldById(mold)), sample,
                new AnvilIngredient(new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", "mold_base")))));
    }

    @Override
    public int matchesInt(ItemStack left, ItemStack right) {
        return left.getCount() == left().stacksize ? super.matchesInt(left, right) : -1;
    }

    @Override
    public int amountConsumed(int index, boolean mirrored) {
        return index == 1 ? 1 : 0;
    }
}
