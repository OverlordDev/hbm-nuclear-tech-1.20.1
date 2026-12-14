package com.hbm.port.machine.orbusprecass;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.BrokenItem}: one item that stores the item it used to be in its
 * NBT ({@code itemID}) and reports the original {@code .prefix} name, "Broken %s".
 *
 * <p>The 1.7.10 item rendered the stored item icon under its own broken overlay through two render
 * passes. 1.20 item models cannot sample a second item, so the port keeps the single
 * {@code broken_item} sprite and lists the stored item in the tooltip instead; see
 * {@code merge/orbusprecass/NOTES.md}.</p>
 */
public class BrokenItem extends Item {
    public static final String TAG_ITEM = "itemID";
    public static final String TAG_META = "itemMeta";

    public BrokenItem(Properties properties) {
        super(properties);
    }

    /** {@code BrokenItem.make(ItemStack)}: the same count and the source item's registry name. */
    public static ItemStack make(ItemStack target) {
        if (target.isEmpty()) return ItemStack.EMPTY;
        ItemStack broken = new ItemStack(OrbusPrecassRegistration.BROKEN_ITEM.get(), target.getCount());
        CompoundTag tag = broken.getOrCreateTag();
        tag.putString(TAG_ITEM, BuiltInRegistries.ITEM.getKey(target.getItem()).toString());
        tag.putInt(TAG_META, 0);
        return broken;
    }

    /** The stored source stack, or {@code null} when the tag is missing or names an unknown item. */
    @Nullable
    public static ItemStack target(ItemStack broken) {
        if (broken.isEmpty() || !broken.hasTag()) return null;
        String id = broken.getTag().getString(TAG_ITEM);
        if (id.isEmpty()) return null;
        ResourceLocation key = ResourceLocation.tryParse(id);
        if (key == null || !BuiltInRegistries.ITEM.containsKey(key)) return null;
        return new ItemStack(BuiltInRegistries.ITEM.get(key), 1);
    }

    /** NBTStack matching: the broken stack must have been made from exactly this item. */
    public static boolean isBrokenOf(ItemStack broken, ItemStack target) {
        if (broken.isEmpty() || broken.getItem() != OrbusPrecassRegistration.BROKEN_ITEM.get()) return false;
        ItemStack stored = target(broken);
        return stored != null && stored.getItem() == target.getItem();
    }

    @Override
    public Component getName(ItemStack stack) {
        ItemStack stored = target(stack);
        if (stored == null) return super.getName(stack);
        return Component.translatable(getDescriptionId() + ".prefix", stored.getHoverName());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        ItemStack stored = target(stack);
        if (stored != null) tooltip.add(stored.getHoverName().copy().withStyle(ChatFormatting.GRAY));
    }
}
