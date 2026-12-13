package com.hbm.port.material.tool.advanced;

import com.google.common.collect.Multimap;
import com.hbm.port.material.tool.HbmSwordItem;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tier;

/**
 * {@link HbmSwordItem} with the original construction values and a guaranteed stack size of one.
 * 1.20.1 derives the stack size from the durability, so the unbreakable desh sword (uses 0) would
 * otherwise stack to 64; the original {@code ItemSword} always set the stack size to one.
 */
public class AdvancedSwordItem extends HbmSwordItem {
    private final double movement;

    public AdvancedSwordItem(Tier tier, float attackDamageModifier, float attackSpeedModifier, double movement) {
        super(tier, attackDamageModifier, attackSpeedModifier, new Item.Properties().stacksTo(1));
        this.movement = movement;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return AdvancedAttributes.withMovement(super.getDefaultAttributeModifiers(slot), slot, movement);
    }
}
