package com.hbm.port.item.ammobag;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

/** Port of {@code ItemCasingBag}: collects half of the casings the player's guns spit out; fifteen slots, take-only. */
public class CasingBagItem extends Item {
    public CasingBagItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, new net.minecraft.world.SimpleMenuProvider((id, inv, p) ->
                    new BagMenu(AmmoBagRegistration.CASING_MENU.get(), id, inv,
                            new BagInventory(p.getItemInHand(hand), AmmoBags.CASING_SIZE, s -> false), false),
                    Component.translatable("container.casingBag")), buf -> buf.writeBoolean(hand == InteractionHand.OFF_HAND));
        }
        return InteractionResultHolder.success(stack);
    }
}
