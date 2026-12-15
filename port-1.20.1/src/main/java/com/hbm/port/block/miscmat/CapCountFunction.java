package com.hbm.port.block.miscmat;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

/**
 * {@code BlockCap.quantityDropped=128} and {@code BlockOre.quantityDroppedWithBonus}: with a
 * Fortune tool level {@code f > 0}, count is {@code 128 * (max(0, nextInt(f + 2) - 1) + 1)},
 * otherwise 128. The vanilla {@code set_count} function clamps at the 64 stack limit, so this
 * function sets the uncapped count and the loot table's stack splitter turns it into 64-stacks.
 */
final class CapCountFunction extends LootItemConditionalFunction {
    private static final LootItemCondition[] NONE = new LootItemCondition[0];

    CapCountFunction() {
        super(NONE);
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        ItemStack tool = context.getParamOrNull(LootContextParams.TOOL);
        int fortune = tool == null ? 0 : EnchantmentHelper.getItemEnchantmentLevel(Enchantments.BLOCK_FORTUNE, tool);
        int multiplier = 1;
        if (fortune > 0) multiplier = Math.max(context.getRandom().nextInt(fortune + 2) - 1, 0) + 1;
        stack.setCount(128 * multiplier);
        return stack;
    }

    @Override
    public LootItemFunctionType getType() {
        return MiscMatRegistration.CAP_COUNT.get();
    }

    static final class FunctionSerializer implements net.minecraft.world.level.storage.loot.Serializer<CapCountFunction> {
        @Override
        public void serialize(JsonObject json, CapCountFunction value, JsonSerializationContext context) { }

        @Override
        public CapCountFunction deserialize(JsonObject json, JsonDeserializationContext context) {
            return new CapCountFunction();
        }
    }
}
