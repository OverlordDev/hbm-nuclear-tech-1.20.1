package com.hbm.port.radiation;

import com.hbm.port.sound.HbmSounds;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of the {@code ItemDosimeter} right-click readout and confirmation sound.
 */
public class DosimeterItem extends Item {
    public DosimeterItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide) {
            HbmSounds.playAt(player, "item.techBoop", 1F, 1F);
            RadiationContamination.printDosimeterData(player);
        }
        return InteractionResultHolder.success(player.getItemInHand(hand));
    }
}
