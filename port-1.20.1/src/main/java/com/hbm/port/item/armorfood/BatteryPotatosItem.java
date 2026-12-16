package com.hbm.port.item.armorfood;

import com.hbm.port.item.battery.ItemBattery;
import com.hbm.port.sound.HbmSounds;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemPotatos} ({@code battery_potatos}, "PotatOS"): a 500,000 HE battery
 * (charge rate 0, discharge rate 100, stack 1) whose {@code onUpdate} plays the original
 * {@code potatos.random} sound while held. The timer lives in the {@code timer} stack tag:
 * while above zero it counts down one per tick; at zero, if the stack is the player's held main
 * hand item, the sound pitch is {@code charge / maxCharge * 0.5 + 0.5} and the timer resets to
 * {@code 200 + rand(100)}.
 */
public class BatteryPotatosItem extends ItemBattery {
    public static final long MAX_CHARGE = 500_000L;
    public static final int DISCHARGE_RATE = 100;

    public BatteryPotatosItem() {
        super(MAX_CHARGE, 0L, DISCHARGE_RATE, new Item.Properties().stacksTo(1));
    }

    private static int getTimer(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().contains("timer") ? stack.getTag().getInt("timer") : 0;
    }

    private static void setTimer(ItemStack stack, int timer) {
        stack.getOrCreateTag().putInt("timer", timer);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide) return;
        if (getCharge(stack) == 0L) return;
        if (getTimer(stack) > 0) {
            setTimer(stack, getTimer(stack) - 1);
            return;
        }
        if (!(entity instanceof Player player)) return;
        if (player.getMainHandItem() != stack) return;
        float pitch = (float) getCharge(stack) / (float) getMaxCharge(stack) * 0.5F + 0.5F;
        HbmSounds.playAt(player, "potatos.random", 1.0F, pitch);
        setTimer(stack, 200 + player.getRandom().nextInt(100));
    }
}
