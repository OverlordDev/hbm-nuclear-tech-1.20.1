package com.hbm.port.material.tool.advanced;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import java.util.UUID;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Attribute plumbing for the advanced tools. 1.7.10 {@code ItemToolAbility}/{@code ItemSwordAbility}
 * put a movement-speed modifier of {@code -0.05} on the desh pickaxe, axe and shovel (operation 1,
 * multiply total). 1.20.1 has no movement UUID for tools, so a fixed one is used; only one main-hand
 * stack is active at a time.
 */
final class AdvancedAttributes {
    private static final UUID MOVEMENT_UUID = UUID.fromString("c3a2d9e4-6b1f-4a8c-9d2e-5f7a1b3c4d6e");

    static Multimap<Attribute, AttributeModifier> withMovement(Multimap<Attribute, AttributeModifier> modifiers,
            EquipmentSlot slot, double movement) {
        if (slot != EquipmentSlot.MAINHAND || movement == 0.0D) return modifiers;
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        modifiers.forEach(builder::put);
        builder.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(MOVEMENT_UUID, "Tool modifier", movement,
                AttributeModifier.Operation.MULTIPLY_TOTAL));
        return builder.build();
    }

    private AdvancedAttributes() { }
}
