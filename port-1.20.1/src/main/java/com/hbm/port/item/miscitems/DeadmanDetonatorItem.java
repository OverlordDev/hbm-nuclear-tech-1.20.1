package com.hbm.port.item.miscitems;

import com.hbm.port.block.bomb.BombBlock;
import com.hbm.port.sound.HbmSounds;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of the {@code detonator_deadman} branches of {@code ItemDrop} and {@code ItemDetonator}:
 * sneak-use stores the clicked block position, dropping the item on the ground detonates the
 * stored {@link BombBlock} (when present) with the original zero-radius flaming explosion and
 * removes the item.
 */
public class DeadmanDetonatorItem extends Item {
    public DeadmanDetonatorItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || !player.isShiftKeyDown()) return InteractionResult.PASS;
        ItemStack stack = context.getItemInHand();
        BlockPos pos = context.getClickedPos();
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt("x", pos.getX());
        tag.putInt("y", pos.getY());
        tag.putInt("z", pos.getZ());
        Level level = context.getLevel();
        if (!level.isClientSide) {
            player.sendSystemMessage(Component.literal("Position set!"));
            HbmSounds.play(level, player.getX(), player.getY(), player.getZ(), "item.techBoop", 2.0F, 1.0F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (entity == null || entity.level().isClientSide) return false;
        if (entity.isRemoved()) return true;
        Level level = entity.level();
        CompoundTag tag = stack.getTag();
        if (tag != null) {
            BlockPos pos = new BlockPos(tag.getInt("x"), tag.getInt("y"), tag.getInt("z"));
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof BombBlock bomb) bomb.explode(level, pos);
        }
        level.explode(entity, entity.getX(), entity.getY(), entity.getZ(), 0.0F, true,
                Level.ExplosionInteraction.TNT);
        entity.discard();
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Shift right-click to set position,"));
        tooltip.add(Component.literal("drop to detonate!"));
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            tooltip.add(Component.literal("No position set!").withStyle(ChatFormatting.RED));
        } else {
            tooltip.add(Component.literal("Set pos to " + tag.getInt("x") + ", " + tag.getInt("y") + ", "
                    + tag.getInt("z")));
        }
        tooltip.add(Component.literal("[").withStyle(ChatFormatting.RED)
                .append(Component.translatable("trait.drop").withStyle(ChatFormatting.RED))
                .append(Component.literal("]").withStyle(ChatFormatting.RED)));
    }
}
