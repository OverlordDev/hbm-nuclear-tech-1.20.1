package com.hbm.port.item.armorfood;

import com.hbm.port.explosion.BlockAllocatorStandard;
import com.hbm.port.explosion.BlockProcessorStandard;
import com.hbm.port.explosion.EntityProcessorCross;
import com.hbm.port.explosion.ExplosionVNT;
import com.hbm.port.explosion.PlayerProcessorStandard;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.FakePlayer;

/**
 * Port of the {@code chocolate_milk} branch of {@code ItemEnergy}: 32-tick drink consumable
 * with no nutrition and no container. On finish (server) a FakePlayer detonates the original
 * 5-block vanilla explosion; a real player triggers the original
 * {@code ExplosionVNT(world, x, y + height / 2, z, 50)} with the 32-resolution standard block
 * allocator, no-drop block processor, {@code EntityProcessorCross(5)} and standard player
 * processor. The client-only {@code ExplosionCreator.composeEffectStandard} burst is omitted.
 */
public class ChocolateMilkItem extends Item {
    public ChocolateMilkItem() {
        super(new Item.Properties());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(entity instanceof Player player)) return stack;
        boolean creative = player.getAbilities().instabuild;
        if (!creative) stack.shrink(1);
        if (level.isClientSide) return stack;
        double x = player.getX();
        double y = player.getY() + player.getBbHeight() / 2D;
        double z = player.getZ();
        if (player instanceof FakePlayer) {
            level.explode(player, x, y, z, 5F, true, Level.ExplosionInteraction.TNT);
            return stack;
        }
        ExplosionVNT explosion = new ExplosionVNT(level, x, y, z, 50F);
        explosion.setBlockAllocator(new BlockAllocatorStandard(32));
        explosion.setBlockProcessor(new BlockProcessorStandard().setNoDrop());
        explosion.setEntityProcessor(new EntityProcessorCross(5D));
        explosion.setPlayerProcessor(new PlayerProcessorStandard());
        explosion.explode();
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Regular chocolate milk. Safe to drink."));
        lines.add(Component.literal("Totally not made from nitroglycerine."));
    }
}
