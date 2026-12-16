package com.hbm.port.item.armorfood;

import com.hbm.port.material.armor.ArmorAbilities;
import com.hbm.port.material.armor.ArmorSetRegistration;
import com.hbm.port.material.armor.HbmArmorItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ArmorHat} / {@code ArmorModel} for {@code nossy_hat} (the original field is
 * {@code hat} with unlocalized name {@code nossy_hat}): alloy helmet material (durability factor
 * 40, defense 3/8/6/3, enchantability 12, no repair item), stack 1, the original {@code +2 DT}
 * tooltip and dropped-item removal ({@code onEntityItemUpdate} sets the item entity dead). The
 * {@code -2} damage reduction and the {@code <= 2} hit cancellation live in
 * {@link ArmorFoodEvents}, the original {@code IAttackHandler}/{@code IDamageHandler} hooks.
 */
public class NossyHatItem extends HbmArmorItem {
    public NossyHatItem() {
        super(ArmorSetRegistration.ALLOY, ArmorItem.Type.HELMET,
                "hbm:textures/models/capes/capeunknown.png", ArmorAbilities.NONE,
                new Properties().stacksTo(1));
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        entity.discard();
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("+2 DT").withStyle(ChatFormatting.BLUE));
    }
}
