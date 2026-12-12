package com.hbm.port.machine.foundry;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.machine.ItemScraps}: a carrier for an arbitrary molten material
 * amount. The material id is stored in the item damage, the amount and the original {@code liquid}
 * flag in NBT. Scraps are the item form used by the crucible/channel/tank shovel action and by the
 * slag block drops, and they can be re-melted.
 */
public class ItemScraps extends Item {
    public ItemScraps(Properties properties) { super(properties); }

    public static ItemStack create(MoltenStack stack) { return create(stack, false); }

    public static ItemStack create(MoltenStack stack, boolean liquid) {
        if (stack == null || stack.material == null) return ItemStack.EMPTY;
        ItemStack scrap = new ItemStack(FoundryRegistration.SCRAPS);
        CompoundTag tag = new CompoundTag();
        tag.putInt("amount", stack.amount);
        if (liquid) tag.putBoolean("liquid", true);
        scrap.setTag(tag);
        scrap.setDamageValue(stack.material.id());
        return scrap;
    }

    public static MoltenStack getMats(ItemStack stack) {
        if (!(stack.getItem() instanceof ItemScraps)) return null;
        MoltenMaterial material = MoltenMaterials.byId(stack.getDamageValue());
        if (material == null) return null;
        int amount = MoltenShapes.INGOT.q(1);
        if (stack.hasTag() && stack.getTag().contains("amount")) amount = stack.getTag().getInt("amount");
        return new MoltenStack(material, amount);
    }

    @Override public Component getName(ItemStack stack) {
        MoltenStack contents = getMats(stack);
        if (contents == null) return super.getName(stack);
        return Component.translatable("item.hbm.scraps", Component.translatable(contents.material.unlocalizedName()));
    }

    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        MoltenStack contents = getMats(stack);
        if (contents == null) return;
        tooltip.add(Component.literal(MatsFormat.amount(contents.amount)).withStyle(ChatFormatting.GRAY));
        if (stack.hasTag() && stack.getTag().getBoolean("liquid")
                && contents.material.behavior() == MoltenMaterial.SmeltingBehavior.ADDITIVE) {
            tooltip.add(Component.translatable("foundry.additive").withStyle(ChatFormatting.DARK_RED));
        }
    }
}
