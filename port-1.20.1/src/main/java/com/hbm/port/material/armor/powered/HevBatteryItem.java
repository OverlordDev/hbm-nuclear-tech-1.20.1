package com.hbm.port.material.armor.powered;

import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.machine.battery.BatteryFormat;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemFusionCore} as the {@code hev_battery}: {@code 150,000} HE per use, stack
 * size four, consumed only when a full electric set is worn.
 *
 * <p>The original required {@code ArmorFSB.hasFSBArmorIgnoreCharge} and a powered chestplate, then
 * added the charge to every worn piece that implements {@code IBatteryItem}, capped at each
 * piece's maximum. That is exactly what {@link #chargeWornArmor(Player)} does. The suit battery
 * sound ({@code hbm:item.battery}) is not in this port's sound set, so the original
 * {@code playSoundAtEntity} call is omitted; everything else is server-authoritative, the client
 * only gets the item-cooldown swing.</p>
 */
public class HevBatteryItem extends Item {
    /** {@code ModItems.hev_battery = new ItemFusionCore(150000)}. */
    public static final long CHARGE = 150_000L;
    /** {@code ModItems.fusion_core = new ItemFusionCore(2500000)}, the same item with a bigger charge. */
    public static final long FUSION_CORE_CHARGE = 2_500_000L;

    private final long charge;

    public HevBatteryItem(Properties properties) {
        this(CHARGE, properties);
    }

    public HevBatteryItem(long charge, Properties properties) {
        super(properties);
        this.charge = charge;
    }

    public long charge() {
        return charge;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && chargeWornArmor(player)) stack.shrink(1);
        return InteractionResultHolder.success(stack);
    }

    /** The body of {@code ItemFusionCore.onItemRightClick}; returns whether the set accepted the charge. */
    public boolean chargeWornArmor(Player player) {
        if (PoweredArmorHandler.wornSetIgnoreCharge(player) == null) return false;
        boolean charged = false;
        for (EquipmentSlot slot : PoweredArmorHandler.SLOTS) {
            ItemStack armor = player.getItemBySlot(slot);
            if (!(armor.getItem() instanceof IBatteryItem battery)) continue;
            long max = battery.getMaxCharge(armor);
            battery.setCharge(armor, Math.min(battery.getCharge(armor) + this.charge, max));
            charged = true;
        }
        return charged;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Charges all worn armor pieces by " + BatteryFormat.shortNumber(this.charge)
                + "HE").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("[Requires full electric set to be worn]").withStyle(ChatFormatting.GRAY));
    }
}
