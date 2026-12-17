package com.hbm.port.material.coltan;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * {@code ItemColtanCompass}: the first time the server ticks the stack it stores the deposit centre ({@code colX} and
 * {@code colZ}, the same seed derivation as the world generator), and the client turns the needle towards it and shows
 * the distance while the compass is in hand.
 */
public class ColtanCompassItem extends Item {
    public static final String KEY_X = "colX";
    public static final String KEY_Z = "colZ";

    public ColtanCompassItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide) {
            if (selected && entity instanceof Player player && stack.hasTag() && stack.getTag().contains(KEY_X)) {
                double dx = player.getX() - stack.getTag().getInt(KEY_X);
                double dz = player.getZ() - stack.getTag().getInt(KEY_Z);
                player.displayClientMessage(Component.literal(((int) Math.sqrt(dx * dx + dz * dz)) + "m"), true);
            }
            return;
        }
        if (level instanceof ServerLevel server && (!stack.hasTag() || !stack.getTag().contains(KEY_X))) {
            int[] center = ColtanDeposit.center(server.getSeed());
            CompoundTag tag = stack.getOrCreateTag();
            tag.putInt(KEY_X, center[0]);
            tag.putInt(KEY_Z, center[1]);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Points towards the coltan deposit."));
        tooltip.add(Component.literal("The deposit is a large area where coltan ore spawns like standard ore,"));
        tooltip.add(Component.literal("it's not one large blob of ore on that exact location."));
    }
}
