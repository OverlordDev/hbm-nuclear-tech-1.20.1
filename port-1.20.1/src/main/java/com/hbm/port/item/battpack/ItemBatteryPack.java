package com.hbm.port.item.battpack;

import com.hbm.port.api.energy.IBatteryItem;
import com.hbm.port.machine.battery.BatteryFormat;
import com.hbm.port.client.items1.ClientItems1;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Port of {@code com.hbm.items.machine.ItemBatteryPack}: the twelve-variant rechargeable
 * battery pack ({@code battery_pack} metadata 0..11 in 1.7.10).
 *
 * <p>One item instance exists per enum variant (port no-metadata rule). Capacity, charge rate
 * and discharge rate are the original {@code EnumBatteryPack} values, computed by the same
 * constructors: batteries last {@code discharge * 20 * 60 * 15} ticks and charge at
 * {@code discharge * 10}, capacitors last {@code discharge * 20 * 30} ticks and charge at
 * {@code discharge}; the quantum pack lasts {@code discharge * 20 * 60 * 60} ticks.</p>
 *
 * <p>Unlike {@code ItemBattery} (whose fresh stacks start full), a fresh pack stack starts
 * empty: the original {@code getCharge} initialises an untagged stack to {@code 0}. Its
 * tooltip nevertheless displays the full capacity for an untagged stack; both quirks are
 * kept. Charge is stored in the {@code charge} NBT long.</p>
 */
public class ItemBatteryPack extends Item implements IBatteryItem {
    private final Variant variant;

    public ItemBatteryPack(Variant variant, Properties properties) {
        super(properties);
        this.variant = variant;
    }

    public Variant variant() {
        return this.variant;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        if (FMLEnvironment.dist == Dist.CLIENT) ClientItems1.attach(this, consumer);
    }

    @Override public void chargeBattery(ItemStack stack, long amount) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putLong(this.getChargeTagName(), tag.getLong(this.getChargeTagName()) + amount);
    }

    @Override public void setCharge(ItemStack stack, long amount) {
        stack.getOrCreateTag().putLong(this.getChargeTagName(), amount);
    }

    @Override public void dischargeBattery(ItemStack stack, long amount) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(this.getChargeTagName())) {
            tag.putLong(this.getChargeTagName(), tag.getLong(this.getChargeTagName()) - amount);
        } else {
            // Original quirk: discharging an untagged stack writes 0, not -amount.
            stack.getOrCreateTag().putLong(this.getChargeTagName(), 0L);
        }
    }

    @Override public long getCharge(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag != null && tag.contains(this.getChargeTagName())) return tag.getLong(this.getChargeTagName());
        stack.getOrCreateTag().putLong(this.getChargeTagName(), 0L);
        return 0L;
    }

    /** Variant of the stack's item (the original derived it from the stack damage). */
    private Variant variantOf(ItemStack stack) {
        return stack.getItem() instanceof ItemBatteryPack pack ? pack.variant : this.variant;
    }

    @Override public long getMaxCharge(ItemStack stack) { return this.variantOf(stack).capacity; }
    @Override public long getChargeRate(ItemStack stack) { return this.variantOf(stack).chargeRate; }
    @Override public long getDischargeRate(ItemStack stack) { return this.variantOf(stack).dischargeRate; }

    @Override public boolean isBarVisible(ItemStack stack) {
        return this.storedCharge(stack) != this.variantOf(stack).capacity;
    }

    @Override public int getBarWidth(ItemStack stack) {
        long max = Math.max(this.variantOf(stack).capacity, 1L);
        return (int) Math.min(13L, Math.max(0L, this.storedCharge(stack) * 13L / max));
    }

    private long storedCharge(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(this.getChargeTagName()) ? tag.getLong(this.getChargeTagName()) : 0L;
    }

    @Override public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        Variant variant = this.variantOf(stack);
        long maxCharge = variant.capacity;
        long chargeRate = variant.chargeRate;
        long dischargeRate = variant.dischargeRate;
        long charge = stack.hasTag() ? this.getCharge(stack) : maxCharge;
        tooltip.add(Component.literal("Energy stored: " + BatteryFormat.shortNumber(charge) + "/"
                + BatteryFormat.shortNumber(maxCharge) + "HE (" + (charge * 1000L / maxCharge / 10D) + "%)")
                .withStyle(ChatFormatting.GREEN));
        tooltip.add(Component.literal("Charge rate: " + BatteryFormat.shortNumber(chargeRate) + "HE/t")
                .withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("Discharge rate: " + BatteryFormat.shortNumber(dischargeRate) + "HE/t")
                .withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("Time for full charge: " + (maxCharge / chargeRate / 20 / 60D) + "min")
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("Charge lasts for: " + (maxCharge / dischargeRate / 20 / 60D) + "min")
                .withStyle(ChatFormatting.GOLD));
    }

    /** Original {@code makeEmptyBattery}: writes {@code charge} 0 onto the passed stack. */
    public static ItemStack makeEmptyBattery(ItemStack stack) {
        stack.getOrCreateTag().putLong("charge", 0L);
        return stack;
    }

    /** Original {@code makeFullBattery}: writes the variant capacity onto the passed stack. */
    public static ItemStack makeFullBattery(ItemStack stack) {
        long max = ((ItemBatteryPack) stack.getItem()).getMaxCharge(stack);
        stack.getOrCreateTag().putLong("charge", max);
        return stack;
    }

    /**
     * {@code EnumBatteryPack} in original order. The second argument is the discharge rate;
     * capacities and charge rates follow from the original constructors (see class notes).
     * The texture name is the original {@code textures/models/machines/<name>.png} basename.
     */
    public enum Variant {
        BATTERY_REDSTONE("battery_pack", "battery_redstone", 100L, false),
        BATTERY_LEAD("battery_pack_battery_lead", "battery_lead", 1_000L, false),
        BATTERY_LITHIUM("battery_pack_battery_lithium", "battery_lithium", 10_000L, false),
        BATTERY_SODIUM("battery_pack_battery_sodium", "battery_sodium", 50_000L, false),
        BATTERY_SCHRABIDIUM("battery_pack_battery_schrabidium", "battery_schrabidium", 250_000L, false),
        BATTERY_QUANTUM("battery_pack_battery_quantum", "battery_quantum", 1_000_000L, 20L * 60L * 60L),
        CAPACITOR_COPPER("battery_pack_capacitor_copper", "capacitor_copper", 1_000L, true),
        CAPACITOR_GOLD("battery_pack_capacitor_gold", "capacitor_gold", 10_000L, true),
        CAPACITOR_NIOBIUM("battery_pack_capacitor_niobium", "capacitor_niobium", 100_000L, true),
        CAPACITOR_TANTALUM("battery_pack_capacitor_tantalum", "capacitor_tantalum", 500_000L, true),
        CAPACITOR_BISMUTH("battery_pack_capacitor_bismuth", "capacitor_bismuth", 2_500_000L, true),
        CAPACITOR_SPARK("battery_pack_capacitor_spark", "capacitor_spark", 10_000_000L, true);

        /** Port item id: metadata 0 is the unsuffixed {@code battery_pack}, others are {@code battery_pack_<enum lower case>}. */
        public final String id;
        /** Original texture basename under {@code textures/models/machines/}. */
        public final String texture;
        public final long capacity;
        public final long chargeRate;
        public final long dischargeRate;

        private Variant(String id, String texture, long dischargeRate, boolean capacitor) {
            this(id, texture,
                    capacitor ? dischargeRate * 20L * 30L : dischargeRate * 20L * 60L * 15L,
                    capacitor ? dischargeRate : dischargeRate * 10L,
                    dischargeRate);
        }

        private Variant(String id, String texture, long dischargeRate, long duration) {
            this(id, texture, dischargeRate * duration, dischargeRate * 10L, dischargeRate);
        }

        private Variant(String id, String texture, long capacity, long chargeRate, long dischargeRate) {
            this.id = id;
            this.texture = texture;
            this.capacity = capacity;
            this.chargeRate = chargeRate;
            this.dischargeRate = dischargeRate;
        }

        public boolean isCapacitor() { return this.ordinal() > BATTERY_QUANTUM.ordinal(); }
    }
}
