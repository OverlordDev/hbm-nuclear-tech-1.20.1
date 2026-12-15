package com.hbm.port.block.rails;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/** Carries the original {@code RailGeneric.addInformation} tooltip lines. */
public final class RailGenericBlockItem extends BlockItem {
    private final RailGenericBlock rail;

    public RailGenericBlockItem(RailGenericBlock block, Properties properties) {
        super(block, properties);
        this.rail = block;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        float speed = rail.maxSpeed / RailGenericBlock.BASE_SPEED;
        if (speed != 1.0F) {
            tooltip.add(Component.literal("Speed: " + (int) (speed * 100.0F) + "%")
                    .withStyle(speed > 1.0F ? ChatFormatting.BLUE : ChatFormatting.RED));
        }
        if (!rail.flexible) {
            tooltip.add(Component.literal("Cannot be used for turns!").withStyle(ChatFormatting.RED));
        }
        if (!rail.slopable) {
            tooltip.add(Component.literal("Cannot be used for slopes!").withStyle(ChatFormatting.RED));
        }
    }
}
