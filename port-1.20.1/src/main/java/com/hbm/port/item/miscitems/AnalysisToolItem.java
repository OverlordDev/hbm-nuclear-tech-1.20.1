package com.hbm.port.item.miscitems;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of {@code ItemAnalysisTool}: right-clicking an {@link Analyzable} block or block entity
 * prints its debug lines to chat in yellow. The original BlockDummyable core lookup has no port
 * equivalent (dummyable port blocks use their own layout); only direct analyzable blocks and
 * block entities are handled.
 */
public class AnalysisToolItem extends Item {
    public AnalysisToolItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        List<String> debug = null;
        if (level.getBlockState(pos).getBlock() instanceof Analyzable analyzable) {
            debug = analyzable.getDebugInfo(level, pos);
        } else {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof Analyzable analyzable) debug = analyzable.getDebugInfo(level, pos);
        }
        if (debug == null && !(level.getBlockState(pos).getBlock() instanceof Analyzable)) {
            BlockEntity be = level.getBlockEntity(pos);
            if (!(be instanceof Analyzable)) return InteractionResult.PASS;
        }
        Player player = context.getPlayer();
        if (debug != null && !level.isClientSide && player != null) {
            for (String line : debug) {
                player.sendSystemMessage(Component.literal(line).withStyle(ChatFormatting.YELLOW));
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
