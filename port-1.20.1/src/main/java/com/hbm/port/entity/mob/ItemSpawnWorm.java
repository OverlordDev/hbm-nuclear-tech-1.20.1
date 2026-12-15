package com.hbm.port.entity.mob;

import com.hbm.port.entity.mob.botprime.EntityBOTPrimeHead;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Port of the {@code spawn_worm} branch of {@code com.hbm.items.special.ItemChopper}
 * ({@code ModItems.spawn_worm = new ItemChopper()}): the Balls-O-Tron Prime summoning item.
 *
 * <p>Behaviour kept: using it on a block spawns a fresh {@code EntityBOTPrimeHead} (which spawns
 * its 74 body segments) at the clicked face, a named stack names the head, survival use consumes
 * one, right-clicking a liquid block also spawns, and the four tooltip lines are the original
 * {@code addInformation} literals. The chopper, UFO and duck branches of the shared original
 * item belong to unported entities and are not registered here.</p>
 */
public class ItemSpawnWorm extends Item {
    public ItemSpawnWorm() {
        super(new Item.Properties().stacksTo(1));
    }

    /** {@code ItemChopper.spawnCreature} for the worm: head first, segments via finalizeSpawn. */
    @Nullable
    public static EntityBOTPrimeHead spawnWorm(Level level, double x, double y, double z, ItemStack stack) {
        EntityBOTPrimeHead head = MobRegistration.BOT_HEAD.get().create(level);
        if (head == null) return null;
        head.moveTo(x, y, z, level.random.nextFloat() * 360.0F, 0.0F);
        head.yRotO = head.getYRot();
        head.xRotO = head.getXRot();
        if (stack.hasCustomHoverName()) {
            head.setCustomName(stack.getHoverName());
        }
        level.addFreshEntity(head);
        if (level instanceof ServerLevel server) {
            head.finalizeSpawn(server, server.getCurrentDifficultyAt(head.blockPosition()),
                    MobSpawnType.SPAWN_EGG, null, null);
        }
        return head;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        Player player = context.getPlayer();
        var hit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(),
                context.getClickedPos(), false);
        var pos = hit.getBlockPos().relative(hit.getDirection());
        ItemStack stack = context.getItemInHand();
        EntityBOTPrimeHead head = spawnWorm(level, pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D, stack);
        if (head != null && player != null && !player.isCreative()) {
            stack.shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.pass(stack);
        HitResult hit = player.pick(5.0D, 0.0F, false);
        if (hit instanceof BlockHitResult blockHit
                && level.getBlockState(blockHit.getBlockPos()).getBlock() instanceof LiquidBlock) {
            var pos = blockHit.getBlockPos();
            EntityBOTPrimeHead head = spawnWorm(level, pos.getX(), pos.getY(), pos.getZ(), stack);
            if (head != null && !player.isCreative()) {
                stack.shrink(1);
            }
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal("Without a player in survival mode"));
        tooltip.add(Component.literal("to target, he struggles around a lot."));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("He's doing his best so please show him"));
        tooltip.add(Component.literal("some consideration."));
    }
}
