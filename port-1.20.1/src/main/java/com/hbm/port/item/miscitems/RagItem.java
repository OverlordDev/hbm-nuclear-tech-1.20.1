package com.hbm.port.item.miscitems;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemRag}: an item entity in water turns into {@code rag_damp}; right click spends
 * one rag and adds {@code rag_piss}; tooltip is {@code item.rag.desc} split on {@code $}.
 */
public class RagItem extends Item {
    public RagItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (entity == null || entity.level().isClientSide || entity.isRemoved()) return false;
        boolean water = entity.level().getBlockState(entity.blockPosition()).getFluidState().is(FluidTags.WATER)
                || entity.isInWater();
        if (!water) return false;
        entity.setItem(new ItemStack(MiscItemsRegistration.existing("rag_damp"), stack.getCount()));
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            stack.shrink(1);
            player.getInventory().add(new ItemStack(MiscItemsRegistration.existing("rag_piss")));
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    net.minecraft.sounds.SoundEvents.PLAYER_SPLASH, SoundSource.PLAYERS, 0.4F, 1.0F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        String key = "item.rag.desc";
        Language language = Language.getInstance();
        if (!language.has(key)) return;
        for (String line : language.getOrDefault(key).split("\\$")) tooltip.add(Component.literal(line));
    }
}
