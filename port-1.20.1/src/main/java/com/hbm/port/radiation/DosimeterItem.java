package com.hbm.port.radiation;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemDosimeter}. Same chat readout as the original; the geiger sound loop is
 * omitted with the rest of the HBM sound events.
 */
public class DosimeterItem extends Item {
    public DosimeterItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide) RadiationContamination.printDosimeterData(player);
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }
}
