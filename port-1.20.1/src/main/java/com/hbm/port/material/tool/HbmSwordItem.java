package com.hbm.port.material.tool;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;

/**
 * {@link SwordItem} with the exact float attack damage of the original
 * {@code ItemSwordAbility}. The 1.20.1 sword constructor accepts the damage as an {@code int},
 * but the original titanium sword total is 6.5, so the constructor keeps the vanilla path and the
 * main-hand attack damage modifier is rebuilt from the stored float.
 *
 * <p>The constructor argument is the 1.20.1 attack damage modifier (total minus the player's
 * base 1). No movement speed modifier is emitted, matching the original {@code movement = 0}.</p>
 */
public class HbmSwordItem extends SwordItem {
    private final float attackDamageModifier;
    private final float attackSpeedModifier;

    public HbmSwordItem(Tier tier, float attackDamageModifier, float attackSpeedModifier) {
        super(tier, (int) attackDamageModifier, attackSpeedModifier, new Item.Properties());
        this.attackDamageModifier = attackDamageModifier;
        this.attackSpeedModifier = attackSpeedModifier;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) return super.getDefaultAttributeModifiers(slot);
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier",
                attackDamageModifier, AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier",
                attackSpeedModifier, AttributeModifier.Operation.ADDITION));
        return builder.build();
    }
}
