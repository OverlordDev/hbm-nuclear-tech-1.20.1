package com.hbm.port.item.ammobag;

import com.hbm.port.weapon.ItemAmmo;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

/**
 * Port of {@code ItemAmmoBag}: eight slots that guns pull rounds from, as if they were in the inventory. The infinite
 * bag never runs out. Only plain rounds without NBT fit ({@code ammo_standard} and {@code ammo_secret} of the
 * original; the 240mm shells are their own item and stay out). The durability bar shows how full the bag is.
 */
public class AmmoBagItem extends Item {
    public final boolean infinite;

    public AmmoBagItem(boolean infinite) {
        super(new Item.Properties().stacksTo(1));
        this.infinite = infinite;
    }

    public static boolean accepts(ItemStack stack) {
        if (stack.isEmpty() || stack.hasTag() || !(stack.getItem() instanceof ItemAmmo)) return false;
        return !BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().startsWith("ammo_shell");
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, new net.minecraft.world.SimpleMenuProvider((id, inv, p) ->
                    new BagMenu(AmmoBagRegistration.AMMO_MENU.get(), id, inv, AmmoBags.ammo(p.getItemInHand(hand)), true),
                    Component.translatable("container.ammoBag")), buf -> buf.writeBoolean(hand == InteractionHand.OFF_HAND));
        }
        return InteractionResultHolder.success(stack);
    }

    /** Filled fraction as the original durability computation: empty slots count 64, filled ones their stack size. */
    public static float fill(ItemStack stack) {
        if (!stack.hasTag()) return 0F;
        BagInventory inv = AmmoBags.ammo(stack);
        int capacity = 0;
        int rounds = 0;
        for (ItemStack slot : inv.slots) {
            if (slot.isEmpty()) {
                capacity += 64;
            } else {
                capacity += slot.getMaxStackSize();
                rounds += slot.getCount();
            }
        }
        return capacity == 0 ? 0F : (float) rounds / capacity;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return !this.infinite && (!stack.hasTag() || fill(stack) != 1F);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13F * fill(stack));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb(fill(stack) / 3F, 1F, 1F);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, net.minecraft.world.item.TooltipFlag flag) {
        tooltip.add(Component.literal("Guns take ammo from the bag as if it were in your inventory."));
    }
}
