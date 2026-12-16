package com.hbm.port.material.armor.powered;

import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.item.armorfood.ArmorBatteryItem;
import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.machine.battery.BatteryFormat;
import com.hbm.port.material.armor.HbmArmorItem;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ArmorFSBPowered}: a full set armor piece whose charge is the item durability.
 *
 * <p>The {@code charge} NBT long, the full-capacity start, the {@code min(tag, max)} read, the
 * unclamped charging and the clamped discharge are the original. 1.20.1 gives a fresh damageable
 * stack a {@code {Damage:0}} tag immediately, so the original "no tag at all" test becomes "the
 * charge key is missing"; that keeps a fresh piece full instead of empty.</p>
 *
 * <p>{@code isArmorEnabled} is {@code getCharge > 0}, which is what breaks the full set when the
 * last piece runs dry. {@code setDamage} converted durability loss into {@code damage * consumption}
 * HE in 1.7.10; the 1.20.1 equivalent is the {@code IForgeItem.damageItem} / {@code setDamage}
 * hook, and both keep the durability untouched so the bar shows charge.</p>
 *
 * <p>The charge bar replaces the durability bar ({@code showDurabilityBar} /
 * {@code getDurabilityForDisplay} in 1.7.10) and the tooltip is the original
 * {@code "Charge: <current> / <max>"} line using {@code BobMathUtil.getShortNumber}.</p>
 */
public class PoweredArmorItem extends HbmArmorItem implements IBatteryItem {
    public static final String CHARGE_TAG = "charge";

    /** {@code ArmorBJJetpack} and {@code ArmorDNT} run their own flight code on the chestplate. */
    public enum FlightMode { NONE, BJ_JETPACK, DNT_GLIDER }

    private final PoweredArmorSet set;
    private final FlightMode flightMode;

    public PoweredArmorItem(PoweredArmorSet set, ArmorItem.Type type, String outerTexture, String innerTexture,
            FlightMode flightMode, Properties properties) {
        super(set.material(), type, outerTexture, innerTexture, set.abilities(), properties);
        this.set = set;
        this.flightMode = flightMode;
    }

    public PoweredArmorSet set() {
        return set;
    }

    public FlightMode flightMode() {
        return flightMode;
    }

    /** {@code ArmorFSBPowered.chargeBattery}: adds to the stored charge, no cap. */
    @Override
    public void chargeBattery(ItemStack stack, long amount) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putLong(CHARGE_TAG, tag.getLong(CHARGE_TAG) + amount);
    }

    /** {@code ArmorFSBPowered.setCharge}: stores the value as given. */
    @Override
    public void setCharge(ItemStack stack, long amount) {
        stack.getOrCreateTag().putLong(CHARGE_TAG, amount);
    }

    /**
     * {@code ArmorFSBPowered.dischargeBattery}: a stack whose charge was never initialised starts
     * at the full capacity and then loses the amount; the result never goes below zero.
     */
    @Override
    public void dischargeBattery(ItemStack stack, long amount) {
        CompoundTag tag = stack.getTag();
        long charge = tag != null && tag.contains(CHARGE_TAG) ? tag.getLong(CHARGE_TAG) : getMaxCharge(stack);
        stack.getOrCreateTag().putLong(CHARGE_TAG, Math.max(charge - amount, 0L));
    }

    /** {@code ArmorFSBPowered.getCharge}: a fresh stack becomes full, the read is capped. */
    @Override
    public long getCharge(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(CHARGE_TAG)) {
            stack.getOrCreateTag().putLong(CHARGE_TAG, getMaxCharge(stack));
            return getMaxCharge(stack);
        }
        return Math.min(tag.getLong(CHARGE_TAG), getMaxCharge(stack));
    }

    /** {@code ArmorFSBPowered.getMaxCharge}: maxPower times the 1.25/1.5/2.0 battery-slot armor mod. */
    @Override
    public long getMaxCharge(ItemStack stack) {
        if (ArmorModHandler.hasMods(stack)) {
            ItemStack mod = ArmorModHandler.pryMod(stack, ArmorModHandler.battery);
            if (mod != null && mod.getItem() instanceof ArmorBatteryItem battery) {
                return (long) (set.maxPower() * battery.multiplier());
            }
        }
        return set.maxPower();
    }

    @Override public long getChargeRate(ItemStack stack) { return set.chargeRate(); }
    @Override public long getDischargeRate(ItemStack stack) { return 0L; }
    @Override public boolean isArmorEnabled(ItemStack stack) { return getCharge(stack) > 0L; }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return getCharge(stack) < getMaxCharge(stack);
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        long max = Math.max(getMaxCharge(stack), 1L);
        return (int) Math.min(13L, Math.max(0L, getCharge(stack) * 13L / max));
    }

    /** {@code ArmorFSBPowered.setDamage}: durability damage is paid with {@code damage * consumption} HE. */
    @Override
    public <T extends LivingEntity> int damageItem(ItemStack stack, int amount, T entity, Consumer<T> onBroken) {
        dischargeBattery(stack, (long) amount * set.consumption());
        return 0;
    }

    @Override
    public void setDamage(ItemStack stack, int damage) {
        dischargeBattery(stack, (long) damage * set.consumption());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Charge: " + BatteryFormat.shortNumber(getCharge(stack)) + " / "
                + BatteryFormat.shortNumber(getMaxCharge(stack))).withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
