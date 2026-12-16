package com.hbm.port.item.kits;

import com.hbm.port.sound.HbmSounds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.special.ItemKitNBT} plus the colour overlay pass of
 * {@code ItemKitCustom}. Both original classes use {@code ModItems.kit_custom}; the hidden
 * Bobmazon NBT kits ("The Nut Bucket", "Frenchie's Reward") and the custom colour kits
 * ("Fusion Man", "Maid's Cleaning Utensils") are stacks of this one item id, exactly as in
 * 1.7.10.
 *
 * <p>The NBT layout is the original one: an {@code items} list whose compounds carry the
 * {@code slot} byte followed by the item stack tags, the top-level {@code color1}/{@code color2}
 * integers of {@code ItemKitCustom}, and the standard {@code display.Name}/{@code display.Lore}
 * fields written by {@code setStackDisplayName} / {@code ItemStackUtil.addTooltipToStack}.
 * 1.20.1 stores display components as JSON strings, so the write helpers serialize the exact
 * literal text (including the original {@code §r} / {@code §r§7} prefixes).</p>
 */
public class KitCustomItem extends Item {
    public static final String TAG_ITEMS = "items";
    public static final String TAG_COLOR_1 = "color1";
    public static final String TAG_COLOR_2 = "color2";

    public KitCustomItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            for (ItemStack item : readStacks(stack)) {
                if (item.isEmpty()) continue;
                ItemStack copy = item.copy();
                player.getInventory().add(copy);
                if (!copy.isEmpty()) player.drop(copy, false);
            }
            HbmSounds.playAt(player, "item.unpack", 1.0F, 1.0F);
            stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        List<ItemStack> stacks = readStacks(stack);
        if (stack.hasTag() && stack.getTag().contains(TAG_ITEMS, Tag.TAG_LIST)) {
            tooltip.add(Component.literal("Contains:"));
            for (ItemStack item : stacks) {
                if (item == null) continue;
                String line = "-" + item.getHoverName().getString()
                        + (item.getCount() > 1 ? " x" + item.getCount() : "");
                tooltip.add(Component.literal(line));
            }
        }
    }

    /** {@code ItemStackUtil.addStacksToNBT}. */
    public static void writeStacks(ItemStack kit, ItemStack... contents) {
        ListTag list = new ListTag();
        for (int i = 0; i < contents.length; i++) {
            if (contents[i] == null) continue;
            CompoundTag entry = contents[i].save(new CompoundTag());
            entry.putByte("slot", (byte) i);
            list.add(entry);
        }
        kit.getOrCreateTag().put(TAG_ITEMS, list);
    }

    /** {@code ItemStackUtil.readStacksFromNBT}. */
    public static List<ItemStack> readStacks(ItemStack kit) {
        List<ItemStack> result = new ArrayList<>();
        CompoundTag tag = kit.getTag();
        if (tag == null || !tag.contains(TAG_ITEMS, Tag.TAG_LIST)) return result;
        ListTag list = tag.getList(TAG_ITEMS, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            ItemStack stack = ItemStack.of(entry);
            result.add(stack);
        }
        return result;
    }

    public static int getColor(ItemStack stack, int index) {
        CompoundTag tag = stack.getTag();
        if (tag == null) return 0;
        return tag.getInt(index == 1 ? TAG_COLOR_1 : TAG_COLOR_2);
    }

    public static void setColor(ItemStack stack, int color, int index) {
        stack.getOrCreateTag().putInt(index == 1 ? TAG_COLOR_1 : TAG_COLOR_2, color);
    }

    /** Client item tint: pass 0 is untinted, overlay 1/2 use the original {@code color1/color2}. */
    public static int tint(ItemStack stack, int layer) {
        if (layer == 1) return getColor(stack, 1);
        if (layer == 2) return getColor(stack, 2);
        return 0xFFFFFF;
    }

    /** {@code ItemKitCustom.create}. */
    public static ItemStack createCustom(String name, String lore, int color1, int color2, ItemStack... contents) {
        ItemStack stack = new ItemStack(KitRegistration.KIT_CUSTOM.get());
        setColor(stack, color1, 1);
        setColor(stack, color2, 2);
        CompoundTag display = stack.getOrCreateTagElement("display");
        display.putString("Name", Component.Serializer.toJson(Component.literal("§r" + name)));
        if (lore != null) {
            ListTag loreTag = new ListTag();
            for (String line : lore.split("\\$")) {
                loreTag.add(net.minecraft.nbt.StringTag.valueOf(Component.Serializer.toJson(
                        Component.literal("§r§7" + line))));
            }
            display.put("Lore", loreTag);
        }
        writeStacks(stack, contents);
        return stack;
    }

    /** {@code ItemKitNBT.create}; the caller may still apply {@code setStackDisplayName}. */
    public static ItemStack createNbt(ItemStack... contents) {
        ItemStack stack = new ItemStack(KitRegistration.KIT_CUSTOM.get());
        writeStacks(stack, contents);
        return stack;
    }

    public static ItemStack withDisplayName(ItemStack stack, String name) {
        stack.setHoverName(Component.literal(name));
        return stack;
    }
}
