package com.hbm.port.weapon;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.weapon.GunB92Cell}. The cell is not ammunition: while carried it
 * draws one charge per inventory tick out of a B92 that holds more than one charge, up to 25, and
 * flags itself full with damage value 1. Firing does not consume cell charge in the original, so
 * it does not here either; the cell is a charge store and the ingredient of the weaponized
 * starblaster cell. Capacity, transfer direction, threshold and the full flag are unchanged.
 */
public class GunB92CellItem extends Item {
    public static final int CAPACITY = 25;
    public static final int FULL_DAMAGE = 1;

    public GunB92CellItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    public static int getPower(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : Math.max(0, Math.min(CAPACITY, tag.getInt(MagazineEnergy.NBT_ENERGY)));
    }

    public static void setPower(ItemStack stack, int value) {
        stack.getOrCreateTag().putInt(MagazineEnergy.NBT_ENERGY, Math.max(0, Math.min(CAPACITY, value)));
    }

    /** {@code GunB92Cell.getFullCell()}: a full cell has damage value 1 and 25 charges. */
    public static ItemStack getFullCell() {
        ItemStack stack = new ItemStack(GunRegistration.GUN_B92_AMMO.get());
        stack.setDamageValue(FULL_DAMAGE);
        setPower(stack, CAPACITY);
        return stack.copy();
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player player)) return;
        if (getPower(stack) >= CAPACITY) return;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.items.size(); i++) {
            ItemStack gunStack = inventory.items.get(i);
            if (!(gunStack.getItem() instanceof ItemGunB92)) continue;
            int power = ItemGunB92.getEnergy(gunStack);
            if (power > 1) {
                ItemGunB92.setEnergy(gunStack, power - 1);
                setPower(stack, getPower(stack) + 1);
                if (getPower(stack) == CAPACITY) stack.setDamageValue(FULL_DAMAGE);
                return;
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Draws energy from the B92, allowing you to"));
        tooltip.add(Component.literal("reload it an additional 25 times."));
        tooltip.add(Component.literal("The cell will permanently hold its charge,"));
        tooltip.add(Component.literal("it is not meant to be used as a battery enhancement"));
        tooltip.add(Component.literal("for the B92, but rather as a bomb."));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("Charges: " + getPower(stack) + " / " + CAPACITY)
                .withStyle(getPower(stack) >= CAPACITY ? ChatFormatting.RED : ChatFormatting.GRAY));
    }
}
