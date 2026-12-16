package com.hbm.port.machine.turret;

import com.hbm.port.sound.HbmSounds;
import java.util.Arrays;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.machine.ItemTurretBiometry}: the name storage shared by the AI
 * chip (the original 1.7.10 class itself was only used through its {@code ItemTurretChip}
 * subclass; {@code turret_biometry} was never registered in {@code ModItems}). The NBT keys are
 * the original {@code playercount} and {@code player_<i>}.
 */
public class ItemTurretBiometry extends Item {
    public ItemTurretBiometry(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip,
            TooltipFlag flag) {
        String[] names = getNames(stack);
        if (names != null) {
            for (String name : names) {
                tooltip.add(Component.literal(name).withStyle(ChatFormatting.GRAY));
            }
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        addName(stack, player.getDisplayName().getString());
        if (level.isClientSide) {
            player.displayClientMessage(Component.literal("Added player data!"), false);
        }
        HbmSounds.playAt(player, "item.techBleep", 1.0F, 1.0F);
        player.swing(hand, true);
        return InteractionResultHolder.success(stack);
    }

    /** Original {@code ItemTurretBiometry.getNames}. */
    @Nullable
    public static String[] getNames(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) {
            stack.setTag(new CompoundTag());
            return null;
        }
        String[] names = new String[tag.getInt("playercount")];
        for (int i = 0; i < names.length; i++) {
            names[i] = tag.getString("player_" + i);
        }
        if (names.length == 0) return null;
        return names;
    }

    /** Original {@code ItemTurretBiometry.addName}. */
    public static void addName(ItemStack stack, String name) {
        if (stack.getTag() == null) stack.setTag(new CompoundTag());
        String[] names = getNames(stack);
        if (names != null && Arrays.asList(names).contains(name)) return;
        int count = names == null ? 0 : names.length;
        CompoundTag tag = stack.getTag();
        tag.putInt("playercount", count + 1);
        tag.putString("player_" + count, name);
    }

    /** Original {@code ItemTurretBiometry.clearNames}. */
    public static void clearNames(ItemStack stack) {
        if (stack.getTag() == null) stack.setTag(new CompoundTag());
        stack.getTag().putInt("playercount", 0);
    }
}
