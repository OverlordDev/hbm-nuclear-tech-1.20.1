package com.hbm.port.material.waste;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.machine.ItemDepletedFuel}: the {@code waste_*} billet-shaped fuels.
 *
 * <p>The original item had two metadata values: 0 is the cooled waste and 1 the freshly ejected,
 * still hot waste that tints to {@code 0xFFBFA5} and shows the gold {@code desc.item.wasteCooling}
 * line. Because 1.20.1 recipes cannot carry a metadata value, the port registers the hot value as
 * a separate {@code <id>_hot} item (see {@link WasteRegistration}); this class is shared by both and
 * only differs in {@link #hot()}.</p>
 */
public class DepletedFuelItem extends Item {
    /** Original tint for metadata 1. */
    public static final int HOT_TINT = 0xFFBFA5;

    private final boolean hot;

    public DepletedFuelItem(Properties properties, boolean hot) {
        super(properties);
        this.hot = hot;
    }

    /** Original {@code getItemDamage() > 0}. */
    public boolean hot() {
        return hot;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        if (hot) tooltip.add(Component.translatable("desc.item.wasteCooling").withStyle(ChatFormatting.GOLD));
    }
}
