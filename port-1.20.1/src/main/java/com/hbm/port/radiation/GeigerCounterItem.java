package com.hbm.port.radiation;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemGeigerCounter}. The original played the HBM geiger sounds on a five-tick
 * timer and printed the chat readout on right click; the port keeps the readout and drops the
 * sound loop because the HBM sound events are not part of this slice.
 */
public class GeigerCounterItem extends Item {
    public GeigerCounterItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide) RadiationContamination.printGeigerData(player);
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }
}
