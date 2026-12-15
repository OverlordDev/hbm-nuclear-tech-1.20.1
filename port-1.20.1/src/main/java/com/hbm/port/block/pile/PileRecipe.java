package com.hbm.port.block.pile;

import com.google.gson.JsonObject;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import java.util.stream.IntStream;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

final class PileRecipe extends AssemblyRecipe {
    private PileRecipe(AssemblyRecipe r) {
        super(r.getId(), r.getIngredients(), IntStream.range(0, r.inputCount()).map(r::count).toArray(),
                r.output(), r.duration(), r.power(), r.pool(), r.group(),
                r.inputFluid(), r.inputFluidAmount(), r.outputFluid(), r.outputFluidAmount(),
                r.inputFluidEx(), r.inputFluidExAmount());
    }

    @Override public RecipeType<?> getType() { return PileRegistration.ASSEMBLY.get(); }
    @Override public RecipeSerializer<?> getSerializer() { return PileRegistration.SERIALIZER.get(); }

    static final class Serializer extends AssemblyRecipe.Serializer {
        @Override public AssemblyRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new PileRecipe(super.fromJson(id, json));
        }

        @Override public AssemblyRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            return new PileRecipe(super.fromNetwork(id, buffer));
        }
    }
}
