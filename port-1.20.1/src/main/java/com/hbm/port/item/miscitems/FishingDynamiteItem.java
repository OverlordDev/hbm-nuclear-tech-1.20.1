package com.hbm.port.item.miscitems;

import com.hbm.port.item.deton.DetonRegistration;
import com.hbm.port.item.deton.DynamiteStickEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Port of {@code ItemGrenadeFishing(3)}: same throw/fuse as stick dynamite, fishing explosion. */
public class FishingDynamiteItem extends Item {
    public FishingDynamiteItem() {
        super(new Item.Properties().stacksTo(16));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        DynamiteStickEntity spawned = new DynamiteStickEntity(level, player);
        spawned.setFishing(true);
        level.addFreshEntity(spawned);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT,
                SoundSource.PLAYERS, 0.5F, 0.4F / (player.getRandom().nextFloat() * 0.4F + 0.8F));
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResultHolder.success(stack);
    }
}
