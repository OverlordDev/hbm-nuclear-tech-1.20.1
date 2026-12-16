package com.hbm.port.block.jungle;

import com.hbm.port.material.armor.ArmorAbilities;
import com.hbm.port.material.armor.HbmArmorItem;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.armor.ArmorTrenchmaster}: an {@code ArmorFSB} piece.
 * The constructor's {@code setMaxDamage(0)} makes every piece undamageable; the worn
 * model's custom OBJ textures have no port renderer, so the pieces keep the original
 * starmetal armor layers through {@link HbmArmorItem}.
 */
public final class TrenchmasterArmorItem extends HbmArmorItem {
    public TrenchmasterArmorItem(net.minecraft.world.item.ArmorMaterial material, ArmorItem.Type type, String texture,
            ArmorAbilities abilities, Properties properties) {
        super(material, type, texture, abilities, properties);
    }

    @Override
    public boolean isDamageable(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("  ").append(Component.translatable("armor.moreAmmo")).withStyle(ChatFormatting.RED));
    }
}
