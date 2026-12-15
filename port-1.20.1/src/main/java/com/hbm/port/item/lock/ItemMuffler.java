package com.hbm.port.item.lock;

import com.hbm.port.sound.HbmSounds;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

/**
 * Port of {@code com.hbm.items.machine.ItemMuffler} ({@code upgrade_muffler}): plugs a
 * muffler into the core block entity, consuming one upgrade and playing
 * {@code hbm:item.upgradePlug}. The original target was any
 * {@code TileEntityLoadedBase} not already muffled; in the port that is an
 * {@link IMuffled} core, so every other block refuses the plug.
 */
public class ItemMuffler extends Item {
    public ItemMuffler(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;

        IMuffled muffled = LockResolver.resolveMuffled(context.getLevel(), context.getClickedPos());
        if (muffled == null || muffled.isMuffled()) return InteractionResult.PASS;
        if (context.getLevel().isClientSide) return InteractionResult.sidedSuccess(true);

        muffled.setMuffled(true);
        HbmSounds.playAt(player, "item.upgradeplug", 1.0F, 1.0F);
        context.getItemInHand().shrink(1);
        player.swing(context.getHand());
        return InteractionResult.CONSUME;
    }
}
