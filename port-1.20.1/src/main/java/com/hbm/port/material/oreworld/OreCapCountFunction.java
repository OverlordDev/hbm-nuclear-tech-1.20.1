package com.hbm.port.material.oreworld;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * Small loot helper for the {@code ore_alexandrite} fortune cap: after {@code minecraft:ore_drops}
 * raises the count, this function clamps it back to the original {@code BlockDepthOre}
 * {@code if (quantity > 2) quantity = 2} maximum. The vanilla {@code minecraft:limit_count}
 * treats a scalar limit as an exact value rather than a maximum, so the slice ships this
 * three-line equivalent registered as {@code hbm:oreworld_cap_count}.
 */
final class OreCapCountFunction extends LootItemConditionalFunction {
    private static final LootItemCondition[] NONE = new LootItemCondition[0];
    private final int max;

    OreCapCountFunction(int max) {
        super(NONE);
        this.max = max;
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        if (stack.getCount() > this.max) stack.setCount(this.max);
        return stack;
    }

    @Override
    public LootItemFunctionType getType() {
        return OreWorldRegistration.LOOT_CAP_COUNT.get();
    }

    static final class FunctionSerializer implements net.minecraft.world.level.storage.loot.Serializer<OreCapCountFunction> {
        @Override
        public void serialize(JsonObject json, OreCapCountFunction value, JsonSerializationContext context) {
            json.addProperty("max", value.max);
        }

        @Override
        public OreCapCountFunction deserialize(JsonObject json, JsonDeserializationContext context) {
            return new OreCapCountFunction(GsonHelper.getAsInt(json, "max"));
        }
    }
}
