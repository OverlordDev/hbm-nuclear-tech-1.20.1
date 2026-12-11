package com.hbm.port.block.deco;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of com.hbm.blocks.generic.BlockWriting. The original extended BlockPillar and printed the
 * ten red warning lines of the Waste Isolation Pilot Plant marker when used without sneaking; the
 * pillar icon layout is kept by the block model (brick_concrete on the ends, brick_concrete_marked
 * on the sides) and the chat lines are unchanged.
 */
public class WritingBlock extends Block {
    private static final String[] MESSAGE = {
            "You should not have come here.",
            "This is not a place of honor. No great deed is commemorated here.",
            "Nothing of value is here.",
            "What is here is dangerous and repulsive.",
            "We considered ourselves a powerful culture. We harnessed the hidden fire, and used it for our own purposes.",
            "Then we saw the fire could burn within living things, unnoticed until it destroyed them.",
            "And we were afraid.",
            "We built great tombs to hold the fire for one hundred thousand years, after which it would no longer kill.",
            "If this place is opened, the fire will not be isolated from the world, and we will have failed to protect you.",
            "Leave this place and never come back."
    };

    public WritingBlock(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        for (String line : MESSAGE) {
            player.displayClientMessage(Component.literal(line).withStyle(ChatFormatting.RED), false);
        }
        return InteractionResult.SUCCESS;
    }

    public static String[] message() {
        return MESSAGE.clone();
    }
}
