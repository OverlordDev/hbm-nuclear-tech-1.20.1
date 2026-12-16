package com.hbm.port.armor;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemModIron} ({@code cladding_iron}): cladding slot, applies to every piece and
 * gives the original +0.5 knockback resistance with the {@link ArmorModHandler#UUIDs} entry of
 * the armor type. {@link ArmorModEvents} applies it while worn, as the original tick did.
 */
public class IronCladdingItem extends ArmorModItem {
    /** {@code ItemModIron.getModifiers}: +0.5 knockback resistance. */
    public static final double KNOCKBACK_RESISTANCE = 0.5D;

    public IronCladdingItem() {
        super(ArmorModHandler.cladding, true, true, true, true);
    }

    public double knockbackResistance() {
        return KNOCKBACK_RESISTANCE;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("+0.5 knockback resistance").withStyle(ChatFormatting.WHITE));
        lines.add(Component.literal(""));
        super.appendHoverText(stack, level, lines, flag);
    }

    @Override
    public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
        // The original spelling "resistence" is kept verbatim.
        lines.add(Component.literal("  " + stack.getHoverName().getString() + " (+0.5 knockback resistence)")
                .withStyle(ChatFormatting.WHITE));
    }

    @Override
    public Multimap<String, AttributeModifier> getModifiers(ItemStack armor) {
        Multimap<String, AttributeModifier> multimap = ArrayListMultimap.create();
        if (armor.getItem() instanceof ArmorItem armorItem) {
            int index = switch (armorItem.getType()) {
                case HELMET -> 0;
                case CHESTPLATE -> 1;
                case LEGGINGS -> 2;
                case BOOTS -> 3;
            };
            multimap.put(Attributes.KNOCKBACK_RESISTANCE.getDescriptionId(),
                    new AttributeModifier(ArmorModHandler.UUIDs[index], "NTM Armor Mod Knockback",
                            KNOCKBACK_RESISTANCE, AttributeModifier.Operation.ADDITION));
        }
        return multimap;
    }
}
