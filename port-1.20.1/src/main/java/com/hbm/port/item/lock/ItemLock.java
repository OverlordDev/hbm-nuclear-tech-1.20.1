package com.hbm.port.item.lock;

import com.hbm.port.machine.keyforgemisc.ItemKeyPin;
import com.hbm.port.sound.HbmSounds;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;

/**
 * Port of {@code com.hbm.items.tool.ItemLock}: a padlock that installs itself on a lockable
 * block entity (through {@code CompatExternal.getCoreFromPos}).
 *
 * <p>Requires a non-zero pin configuration. A locked target refuses the padlock; an unlocked
 * one takes the padlock's pins, locks, and adopts this padlock's {@link #lockMod} pick
 * multiplier (rusty 1.0, standard 0.1, reinforced 0.02, unbreakable 0). On success the
 * padlock plays {@code hbm:block.lockHang} and one padlock is consumed, exactly like the
 * original {@code stackSize--}.</p>
 */
public class ItemLock extends ItemKeyPin {
    /** {@code ItemLock.lockMod}: the pick chance multiplier installed with this padlock. */
    public final double lockMod;

    public ItemLock(Properties properties, double lockMod) {
        super(properties, true);
        this.lockMod = lockMod;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;

        ItemStack stack = context.getItemInHand();
        if (getPins(stack) == 0) return InteractionResult.PASS;

        ILockable lockable = LockResolver.resolve(context.getLevel(), context.getClickedPos());
        if (lockable == null || lockable.isLocked()) return InteractionResult.PASS;
        if (context.getLevel().isClientSide) return InteractionResult.sidedSuccess(true);

        lockable.setPins(getPins(stack));
        lockable.lock();
        lockable.setMod(lockMod);
        HbmSounds.playAt(player, "block.lockHang", 1.0F, 1.0F);
        stack.shrink(1);
        player.swing(context.getHand());
        return InteractionResult.CONSUME;
    }
}
