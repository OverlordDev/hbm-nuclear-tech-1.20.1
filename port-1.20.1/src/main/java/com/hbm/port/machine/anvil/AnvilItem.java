package com.hbm.port.machine.anvil;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Port of NTMAnvil.addInformation: a gold "Tier N Anvil" tooltip line. */
public class AnvilItem extends BlockItem {
    public AnvilItem(AnvilBlock block, Properties properties) {
        super(block, properties);
    }

    @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        AnvilBlock block = (AnvilBlock) this.getBlock();
        tooltip.add(Component.literal("Tier " + block.tier() + " Anvil").withStyle(ChatFormatting.GOLD));
    }
}
