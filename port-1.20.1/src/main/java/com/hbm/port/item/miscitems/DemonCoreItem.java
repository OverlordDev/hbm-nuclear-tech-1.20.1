package com.hbm.port.item.miscitems;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemDemonCore} for {@code demon_core_open}: a dropped open core that touches the
 * ground becomes {@code demon_core_closed} and ejects a screwdriver item entity at the same spot.
 */
public class DemonCoreItem extends Item {
    public DemonCoreItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (entity == null || entity.level().isClientSide || !entity.onGround() || entity.isRemoved()) return false;
        ItemStack closed = new ItemStack(MiscItemsRegistration.existing("demon_core_closed"));
        ItemStack screwdriver = new ItemStack(MiscItemsRegistration.existing("screwdriver"));
        entity.setItem(closed);
        Level level = entity.level();
        level.addFreshEntity(new ItemEntity(level, entity.getX(), entity.getY(), entity.getZ(), screwdriver));
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("[").withStyle(ChatFormatting.RED)
                .append(Component.translatable("trait.drop").withStyle(ChatFormatting.RED))
                .append(Component.literal("]").withStyle(ChatFormatting.RED)));
    }
}
