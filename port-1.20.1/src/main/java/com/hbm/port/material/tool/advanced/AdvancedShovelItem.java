package com.hbm.port.material.tool.advanced;

import com.google.common.collect.Multimap;
import com.hbm.port.material.tool.HbmShovelItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tier;

/** {@link HbmShovelItem} plus the original movement modifier and a stack size of one. */
public class AdvancedShovelItem extends HbmShovelItem {
    private final double movement;

    public AdvancedShovelItem(Tier tier, float attackDamage, float attackSpeed, double movement) {
        super(tier, attackDamage, attackSpeed, new Item.Properties().stacksTo(1));
        this.movement = movement;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return AdvancedAttributes.withMovement(super.getDefaultAttributeModifiers(slot), slot, movement);
    }
}
