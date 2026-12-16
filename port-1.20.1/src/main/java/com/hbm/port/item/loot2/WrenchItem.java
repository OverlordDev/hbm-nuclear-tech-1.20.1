package com.hbm.port.item.loot2;

import com.hbm.port.material.tool.HbmSwordItem;
import com.hbm.port.material.tool.ToolRegistration;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.items.tool.ItemWrench(new tMatSteel)}: a sword-class item on the steel
 * material (750 uses, total attack damage 6, enchantability 10), stack size 1. The original
 * {@code hitEntity} knocks the victim along the attacker's look vector (0.5 per axis) and plays
 * the anvil sound at 3.0 / 0.75 without wearing the tool; the port does the same. The original
 * pipe-anchor linking used 1.7.10 {@code TileEntityPipelineBase}, which the port does not have
 * (the port's fluid network is the duct layer), so right-click is a no-op and the pipe-start NBT
 * is only read for the tooltip if another source sets {@code x}/{@code y}/{@code z}.
 */
public class WrenchItem extends HbmSwordItem {
    public WrenchItem() {
        super(ToolRegistration.STEEL, 5.0F, ToolRegistration.SWORD_SPEED);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return InteractionResultHolder.pass(player.getItemInHand(hand));
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        Vec3 look = attacker.getLookAngle();
        target.setDeltaMovement(target.getDeltaMovement().add(look.x * 0.5D, look.y * 0.5D, look.z * 0.5D));
        target.hurtMarked = true;
        target.level().playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ANVIL_LAND,
                SoundSource.PLAYERS, 3.0F, 0.75F);
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains("x")) {
            tooltip.add(Component.literal("Pipe start x: " + tag.getInt("x")).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("Pipe start y: " + tag.getInt("y")).withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("Pipe start z: " + tag.getInt("z")).withStyle(ChatFormatting.GRAY));
        } else {
            tooltip.add(Component.literal("Right-click anchor to connect").withStyle(ChatFormatting.GRAY));
        }
    }
}
