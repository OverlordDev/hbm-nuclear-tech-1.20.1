package com.hbm.port.item.armorfood;

import com.hbm.port.block.gases.GasExposure;
import com.hbm.port.material.armor.ArmorAbilities;
import com.hbm.port.material.armor.ArmorRegistration;
import com.hbm.port.material.armor.HbmArmorItem;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ArmorNo9} ({@code no9}, "Mining Helmet"): steel helmet material (the original
 * {@code setMaxDamage(0)} makes it undamageable), stack 1, the original {@code +0.5 DT} and
 * "Lets you breathe coal, neat!" tooltips. The server half of {@code onArmorTick} is ported:
 * the black-lung counter is capped at 90% of the maximum and drains by one while at or above 25%.
 * The {@code -0.5} damage reduction and {@code <= 0.5} hit cancellation are in
 * {@link ArmorFoodEvents}. The HUD-driven {@code isOn} NBT sync and the client light-up recursion
 * depend on the unported {@code HbmPlayerProps} HUD keybind and client light updates.
 */
public class No9ArmorItem extends HbmArmorItem {
    public No9ArmorItem() {
        super(ArmorRegistration.STEEL, ArmorItem.Type.HELMET,
                "hbm:textures/models/capes/capeunknown.png", ArmorAbilities.NONE,
                new Properties().stacksTo(1));
    }

    @Override
    public boolean canBeDepleted() {
        return false;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player player)) return;
        if (!ItemStack.isSameItemSameTags(stack, player.getItemBySlot(EquipmentSlot.HEAD))) return;
        int blackLung = GasExposure.getBlackLung(player);
        int cap = (int) (GasExposure.MAX_BLACKLUNG * 0.9D);
        if (blackLung > cap) {
            GasExposure.setBlackLung(player, cap);
            blackLung = cap;
        }
        if (blackLung >= GasExposure.MAX_BLACKLUNG * 0.25D) {
            GasExposure.setBlackLung(player, blackLung - 1);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("+0.5 DT").withStyle(ChatFormatting.BLUE));
        lines.add(Component.literal("Lets you breathe coal, neat!").withStyle(ChatFormatting.YELLOW));
    }
}
