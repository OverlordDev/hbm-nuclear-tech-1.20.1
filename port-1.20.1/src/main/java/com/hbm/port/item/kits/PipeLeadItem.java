package com.hbm.port.item.kits;

import com.hbm.port.material.tool.HbmSwordItem;
import com.hbm.port.material.tool.advanced.AdvancedToolMaterial;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.tool.ModSword} for {@code ModItems.pipe_lead} (registered under
 * its original unlocalized id {@code weapon_pipe_lead}): the {@code PIPELEAD} tool material
 * (level 1, 250 uses, efficiency 1.5, damage 3, enchantability 25) gives the original steel-tier
 * sword total of 7, and the tooltip is the original "I'm going to attempt a manual override on
 * this wall." line.
 */
public class PipeLeadItem extends HbmSwordItem {
    public static final AdvancedToolMaterial PIPE_LEAD = new AdvancedToolMaterial("pipelead", 250, 1.5F, 25, 1,
            () -> null);

    public PipeLeadItem() {
        super(PIPE_LEAD, 6.0F, -2.4F, new net.minecraft.world.item.Item.Properties().stacksTo(1));
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("I'm going to attempt a manual override on this wall."));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
