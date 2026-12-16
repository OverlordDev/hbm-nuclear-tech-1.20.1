package com.hbm.port.item.armorfood;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ModItems.med_schizophrenia = new ItemLemon(0, 0, false)}: food 0 / 0, stack 64,
 * not always edible, no on-eat effect. The original name lang key has the typo
 * {@code item.med_schiziphrenia.name}, mapped to {@code item.hbm.med_schizophrenia}; the desc
 * key keeps the original {@code item.med_schizophrenia.desc} lines.
 */
public class MedSchizophreniaItem extends Item {
    public MedSchizophreniaItem() {
        super(new Item.Properties().stacksTo(64).food(new FoodProperties.Builder()
                .nutrition(0).saturationMod(0F).build()));
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        ArmorFoodTooltips.addDesc(lines, "item.hbm.med_schizophrenia.desc");
    }
}
