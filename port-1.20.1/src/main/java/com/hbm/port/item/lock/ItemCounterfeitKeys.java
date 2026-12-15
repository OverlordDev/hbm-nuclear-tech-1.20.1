package com.hbm.port.item.lock;

import com.hbm.port.machine.keyforgemisc.ItemKeyPin;
import com.hbm.port.machine.keyforgemisc.KeyForgeMiscRegistration;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Port of {@code com.hbm.items.tool.ItemCounterfeitKeys} ({@code key_kit}, texture
 * {@code key_pair}): use on a locked, cheesable lockable to make two counterfeit keys.
 *
 * <p>Unlike {@code ItemLock} the original reads the tile entity at the clicked position
 * directly (no core resolution). One {@code key_fake} replaces the held kit in the player's
 * hand slot, the second goes into the inventory or is dropped when full. A lock that is not
 * cheesable answers with the original two light-purple chat lines.</p>
 */
public class ItemCounterfeitKeys extends Item {
    public ItemCounterfeitKeys(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;

        BlockEntity entity = context.getLevel().getBlockEntity(context.getClickedPos());
        if (!(entity instanceof ILockable locked)) return InteractionResult.PASS;

        if (locked.isLocked() && locked.isCheesable()) {
            if (context.getLevel().isClientSide) return InteractionResult.sidedSuccess(true);
            ItemStack fake = new ItemStack(KeyForgeMiscRegistration.KEY_FAKE.get());
            ItemKeyPin.setPins(fake, locked.getPins());

            int slot = context.getHand() == InteractionHand.MAIN_HAND
                    ? player.getInventory().selected : 40;
            player.getInventory().setItem(slot, fake.copy());
            if (!player.getInventory().add(fake.copy())) {
                player.drop(fake.copy(), false);
            }
            player.swing(context.getHand());
            return InteractionResult.CONSUME;
        } else if (!locked.isCheesable()) {
            player.displayClientMessage(Component.literal(
                    "This lock is too elaborate for a counterfeit key to be made")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), false);
            player.displayClientMessage(Component.literal(
                    "Perhaps there is another way around here to unlock it")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), false);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Use on a locked container to create two counterfeit keys!"));
    }
}
