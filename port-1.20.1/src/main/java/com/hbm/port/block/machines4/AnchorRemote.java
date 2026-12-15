package com.hbm.port.block.machines4;

import com.hbm.port.item.battery.ItemBattery;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

final class AnchorRemote extends ItemBattery {
    AnchorRemote() { super(1_000_000, 10_000, 0, new Properties().stacksTo(1)); }

    @Override public long getCharge(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getLong("charge") : super.getCharge(stack);
    }

    @Override public InteractionResult useOn(UseOnContext ctx) {
        BlockPos pos = ctx.getClickedPos();
        if (!ctx.getLevel().getBlockState(pos).is(Machines4Registration.ANCHOR.get())) return InteractionResult.PASS;
        TeleLink.store(ctx.getItemInHand(), pos);
        return InteractionResult.sidedSuccess(ctx.getLevel().isClientSide);
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown() || !(level instanceof ServerLevel server)) return InteractionResultHolder.pass(stack);
        if (stack.hasTag() && getCharge(stack) >= 10_000) {
            BlockPos pos = TeleLink.read(stack.getTag());
            server.getChunkAt(pos);
            if (server.getBlockState(pos).is(Machines4Registration.ANCHOR.get())) {
                player.stopRiding();
                double x = pos.getX() + 0.5, y = pos.getY() + 1, z = pos.getZ() + 0.5;
                server.explode(player, x, y + player.getBbHeight() / 2, z, 2, false, Level.ExplosionInteraction.NONE);
                server.playSound(null, player, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1, 1);
                player.teleportTo(x, y, z);
                player.fallDistance = 0;
                for (int i = 0; i < 32; i++) server.sendParticles(ParticleTypes.PORTAL, x, y + player.getRandom().nextDouble() * 2,
                        z, 0, player.getRandom().nextGaussian(), 0, player.getRandom().nextGaussian(), 1);
                dischargeBattery(stack, 10_000);
                return InteractionResultHolder.consume(stack);
            }
        }
        server.playSound(null, player, SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.25F, 0.75F);
        return InteractionResultHolder.pass(stack);
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        int start = lines.size();
        super.appendHoverText(stack, level, lines, flag);
        lines.subList(start + 2, lines.size()).clear();
    }
}
