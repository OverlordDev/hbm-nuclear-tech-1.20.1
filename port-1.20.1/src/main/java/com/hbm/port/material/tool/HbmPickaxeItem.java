package com.hbm.port.material.tool;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tier;

/**
 * {@link PickaxeItem} with the exact float attack damage of the original
 * {@code ItemToolAbility}. The 1.20.1 pickaxe constructor accepts the damage as an {@code int},
 * but the original titanium pickaxe total is 4.5, so the main-hand attack damage modifier is
 * rebuilt from the stored float.
 *
 * <p>The constructor argument is the 1.20.1 attack damage modifier (total minus the player's
 * base 1). No movement speed modifier is emitted, matching the original {@code movement = 0}.</p>
 */
public class HbmPickaxeItem extends PickaxeItem {
    private final float attackDamageModifier;
    private final float attackSpeedModifier;

    public HbmPickaxeItem(Tier tier, float attackDamageModifier, float attackSpeedModifier) {
        super(tier, (int) attackDamageModifier, attackSpeedModifier, new Item.Properties());
        this.attackDamageModifier = attackDamageModifier;
        this.attackSpeedModifier = attackSpeedModifier;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) return super.getDefaultAttributeModifiers(slot);
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Tool modifier",
                attackDamageModifier, AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Tool modifier",
                attackSpeedModifier, AttributeModifier.Operation.ADDITION));
        return builder.build();
    }
}
