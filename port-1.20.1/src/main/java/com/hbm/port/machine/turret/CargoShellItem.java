package com.hbm.port.machine.turret;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** The {@code ammo_arty_cargo} item: original cargo/Empty tooltip of {@code ItemAmmoArty}. */
public class CargoShellItem extends Item {
    public CargoShellItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
            TooltipFlag flag) {
        if (stack.hasTag() && stack.getTag().contains("cargo")) {
            ItemStack cargo = ItemStack.of(stack.getTag().getCompound("cargo"));
            if (!cargo.isEmpty()) {
                tooltip.add(cargo.getHoverName().copy().withStyle(ChatFormatting.YELLOW));
                return;
            }
        }
        tooltip.add(Component.literal("Empty").withStyle(ChatFormatting.RED));
    }
}
