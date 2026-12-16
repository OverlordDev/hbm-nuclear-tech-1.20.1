package com.hbm.port.item.breedrod;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.items.tool.ItemDiscord}: right-click ray-traces 100 blocks, teleports
 * the player onto the hit face's adjacent block with the original {@code y - 1} offset, plays
 * the enderman teleport sound at the old and new positions and emits 32 portal particles.
 *
 * <p>The 1.7.10 {@code Library.rayTrace(player, 100, 1)} call is {@code Player.pick(100, 1,
 * false)}: block outline collision, no fluids. The tooltip keeps the exact eight original lines
 * (yellow/yellow, blank, red/red, blank, yellow/yellow, all italic where coloured).</p>
 */
public class DiscordRodItem extends Item {
    public DiscordRodItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        HitResult hit = player.pick(100.0D, 1.0F, false);
        if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
            if (!level.isClientSide) {
                if (player.isPassenger()) player.stopRiding();
                Vec3 location = blockHit.getLocation();
                var dir = blockHit.getDirection();
                double x = location.x + dir.getStepX();
                double y = location.y + dir.getStepY() - 1.0D;
                double z = location.z + dir.getStepZ();
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
                player.teleportTo(x, y, z);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0F, 1.0F);
                player.fallDistance = 0.0F;
            }
            if (level instanceof ServerLevel server) {
                for (int i = 0; i < 32; ++i) {
                    server.sendParticles(ParticleTypes.PORTAL, player.getX(),
                            player.getY() + player.getRandom().nextDouble() * 2.0D, player.getZ(),
                            0, player.getRandom().nextGaussian(), 0.0D, player.getRandom().nextGaussian(), 1.0D);
                }
            } else {
                for (int i = 0; i < 32; ++i) {
                    level.addParticle(ParticleTypes.PORTAL, player.getX(),
                            player.getY() + player.getRandom().nextDouble() * 2.0D, player.getZ(),
                            player.getRandom().nextGaussian(), 0.0D, player.getRandom().nextGaussian());
                }
            }
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("I've seen the Rod of Discord and honestly")
                .withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC));
        tooltip.add(Component.literal("it's not as amazing as people say.")
                .withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC));
        tooltip.add(Component.empty());
        tooltip.add(Component.literal("Rod of Discord is crucial in so many boss fights.")
                .withStyle(ChatFormatting.RED, ChatFormatting.ITALIC));
        tooltip.add(Component.literal("Imagine getting coiled by worm bosses.")
                .withStyle(ChatFormatting.RED, ChatFormatting.ITALIC));
        tooltip.add(Component.empty());
        tooltip.add(Component.literal("Oh, you mean the Terraria item.")
                .withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC));
        tooltip.add(Component.literal("Idk about that thing.")
                .withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC));
    }
}
