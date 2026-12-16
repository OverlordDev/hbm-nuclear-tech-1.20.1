package com.hbm.port.item.armorfood;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.armor.ArmorModItem;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemModCloud} ({@code bottled_cloud}, "Cloud in a Bottle"): chestplate-only
 * mod granting the original fixed {@code +0.125} total movement-speed modifier (UUID
 * {@code 1d11e63e-28c4-4e14-b09f-fe0bd1be708f}, "CLOUD SPEED", operation multiply-total), the
 * white tooltip and the red "(Dashes)" description. The dash count 3 ({@code IArmorModDash}) is
 * kept as data because the port has no {@code HbmPlayerProps} stamina/dash keybind system.
 */
public class BottledCloudItem extends ArmorModItem {
    public static final UUID SPEED_ID = UUID.fromString("1d11e63e-28c4-4e14-b09f-fe0bd1be708f");
    public static final double SPEED_BONUS = 0.125D;

    public BottledCloudItem() {
        super(ArmorModHandler.plate_only, false, true, false, false);
    }

    public int getDashes() {
        return 3;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Grants horizontal dashes").withStyle(ChatFormatting.WHITE));
        lines.add(Component.literal(""));
        super.appendHoverText(stack, level, lines, flag);
    }

    @Override
    public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
        lines.add(Component.literal("  " + stack.getHoverName().getString() + " (Dashes)")
                .withStyle(ChatFormatting.RED));
    }

    @Override
    public Multimap<String, AttributeModifier> getModifiers(ItemStack armor) {
        Multimap<String, AttributeModifier> multimap = ArrayListMultimap.create();
        multimap.put(Attributes.MOVEMENT_SPEED.getDescriptionId(),
                new AttributeModifier(SPEED_ID, "CLOUD SPEED", SPEED_BONUS,
                        AttributeModifier.Operation.MULTIPLY_TOTAL));
        return multimap;
    }
}
