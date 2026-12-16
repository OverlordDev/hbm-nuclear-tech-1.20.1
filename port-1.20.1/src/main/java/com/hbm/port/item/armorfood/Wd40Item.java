package com.hbm.port.item.armorfood;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.armor.ArmorModItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * Port of {@code ItemModWD40} ({@code wd40}, "VT-40"): extra-slot mod for every armor type.
 * The damage hook repairs one durability point in four out of five hits (when damaged, server
 * side), and {@code getModifiers} adds the original +4 max health (2 hearts) with the
 * armor-slot UUID of {@link ArmorModHandler#UUIDs}. The alternating blue/yellow tooltip colour
 * is the original {@code System.currentTimeMillis() % 1000 < 500} formula. The client red-dust
 * sparkle particles of {@code modUpdate} are visual-only and omitted.
 */
public class Wd40Item extends ArmorModItem {
    public Wd40Item() {
        super(ArmorModHandler.extra, true, true, true, true);
    }

    private static ChatFormatting color() {
        return System.currentTimeMillis() % 1000 < 500 ? ChatFormatting.BLUE : ChatFormatting.YELLOW;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Highly reduces damage taken by armor, +2 HP").withStyle(color()));
        lines.add(Component.literal(""));
        super.appendHoverText(stack, level, lines, flag);
    }

    @Override
    public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
        lines.add(Component.literal("  " + stack.getHoverName().getString() + " (-80% armor wear / +2 HP)")
                .withStyle(color()));
    }

    @Override
    public void modDamage(LivingHurtEvent event, ItemStack armor) {
        if (!event.getEntity().level().isClientSide && armor.getDamageValue() > 0
                && event.getEntity().getRandom().nextInt(5) != 0) {
            armor.setDamageValue(armor.getDamageValue() - 1);
        }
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
            multimap.put(Attributes.MAX_HEALTH.getDescriptionId(),
                    new AttributeModifier(ArmorModHandler.UUIDs[index], "NTM Armor Mod Health",
                            4D, AttributeModifier.Operation.ADDITION));
        }
        return multimap;
    }
}
