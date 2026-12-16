package com.hbm.port.block.jungle;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/**
 * Port of {@code com.hbm.items.special.ItemClayTablet}: the clay tablet. The first
 * right click on the server stamps a {@code tabletSeed} long into the stack tag (the
 * original used {@code player.getRNG().nextLong()}); the client then opens
 * {@link ClayTabletScreen}, which picks the pedestal recipe from that seed.
 * The port's flattened clay tablet has no damage variants, so the screen always reads
 * meta 0 (50% reveal); meta 1 (25%) remains blocked with the variant item itself.
 */
public final class ClayTabletItem extends Item {
    public ClayTabletItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && !stack.hasTag()) {
            stack.getOrCreateTag().putLong("tabletSeed", player.getRandom().nextLong());
        }
        if (level.isClientSide) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClayTabletScreen.open(stack));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** The stamped seed, or {@code null} when the stack has never been used on a server. */
    public static Long seedOf(ItemStack stack) {
        if (!stack.hasTag() || !stack.getTag().contains("tabletSeed")) return null;
        return stack.getTag().getLong("tabletSeed");
    }
}
