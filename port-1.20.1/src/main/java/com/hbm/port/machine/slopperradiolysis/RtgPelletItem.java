package com.hbm.port.machine.slopperradiolysis;

import com.hbm.port.config.HbmConfig;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.machine.ItemRTGPellet}: a heat source for the radiolysis chamber.
 *
 * <p>The heat is an item property, the stack size is 1 and the decay counter lives in the original
 * {@code PELLET_DEPLETION} long tag. The RTG config gates are wired through
 * {@code com.hbm.port.config.HbmConfig} with the original semantics: {@code scaleRTGPower()}
 * (528 mode or {@code 9.00_scaleRTGPower}, default off) scales the power by the remaining
 * lifespan, and {@code rtgDecay()} (528 mode or {@code 9.01_doRTGsDecay}, default on) controls
 * both the decay itself and the gold/lead heat values (200/600 with decay, 100/200 without,
 * exactly the original {@code ModItems} conditional). The "did you know" chat message of the
 * plain Pu-238 pellet is not ported.</p>
 */
public class RtgPelletItem extends Item {
    public static final String TAG_DEPLETION = "PELLET_DEPLETION";

    private final short heat;
    private final short heatNoDecay;
    private final long lifespan;
    @Nullable private final RtgPelletDepletedItem.DepletedRtgMaterial decayMaterial;

    public RtgPelletItem(Properties properties, int heat, @Nullable RtgPelletDepletedItem.DepletedRtgMaterial decayMaterial,
            long lifespan) {
        this(properties, heat, heat, decayMaterial, lifespan);
    }

    public RtgPelletItem(Properties properties, int heat, int heatNoDecay,
            @Nullable RtgPelletDepletedItem.DepletedRtgMaterial decayMaterial, long lifespan) {
        super(properties);
        this.heat = (short) heat;
        this.heatNoDecay = (short) heatNoDecay;
        this.decayMaterial = decayMaterial;
        this.lifespan = decayMaterial == null ? 0L : lifespan;
    }

    /** {@code ItemRTGPellet.getHeat} at the current config: gold/lead drop to 100/200 when decay is off. */
    public short heat() {
        return HbmConfig.rtgDecay() ? this.heat : this.heatNoDecay;
    }

    /** The stored decay-mode heat, before the no-decay config value is applied. */
    public short decayHeat() {
        return this.heat;
    }

    public long maxLifespan() {
        return this.lifespan;
    }

    public boolean decays() {
        return this.decayMaterial != null;
    }

    @Nullable
    public ItemStack decayItem() {
        return this.decayMaterial == null ? null : RtgPelletDepletedItem.make(this.decayMaterial);
    }

    /** {@code ItemRTGPellet.getLifespan}: reads the tag, initialising it to the full life if absent. */
    public long lifespan(ItemStack stack) {
        if (!this.decays()) return 0L;
        if (stack.hasTag() && stack.getTag().contains(TAG_DEPLETION)) return stack.getTag().getLong(TAG_DEPLETION);
        stack.getOrCreateTag().putLong(TAG_DEPLETION, this.lifespan);
        return this.lifespan;
    }

    /** {@code ItemRTGPellet.decay}: one tick of the counter per RTG update. */
    public void decay(ItemStack stack) {
        if (!this.decays()) return;
        stack.getOrCreateTag().putLong(TAG_DEPLETION, Math.max(this.lifespan(stack) - 1L, 0L));
    }

    /**
     * {@code ItemRTGPellet.handleDecay}: with RTG decay off the pellet never depletes and is
     * never replaced; otherwise the updated stack, or the depleted item once the life is used up.
     */
    public ItemStack update(ItemStack stack) {
        if (!this.decays() || !HbmConfig.rtgDecay()) return stack;
        if (this.lifespan(stack) <= 0L) return this.decayItem();
        this.decay(stack);
        return stack;
    }

    /**
     * {@code RTGUtil.getPower}: scaled by the remaining lifespan when
     * {@code VersatileConfig.scaleRTGPower()} holds ({@code ItemRTGPellet.getScaledPower}:
     * {@code ceil(heat * lifespan / maxLifespan)}), otherwise the full effective heat.
     */
    public int power(ItemStack stack) {
        int heat = this.heat();
        if (!this.decays() || !HbmConfig.scaleRTGPower()) return heat;
        return (short) Math.ceil(heat * ((double) this.lifespan(stack) / (double) Math.max(this.lifespan, 1L)));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return this.decays() && this.lifespan(stack) != this.lifespan;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F - 13.0F * (1.0F - (float) this.lifespan(stack) / (float) Math.max(this.lifespan, 1L)));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Mth.hsvToRgb(0.5F, 1.0F, 1.0F);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable(this.getDescriptionId(stack) + ".desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("desc.item.rtgHeat", this.power(stack)).withStyle(ChatFormatting.GRAY));
        if (this.decays()) {
            ItemStack depleted = this.decayItem();
            if (depleted != null) {
                tooltip.add(Component.translatable("desc.item.rtgDecay", depleted.getHoverName()).withStyle(ChatFormatting.GRAY));
            }
            tooltip.add(Component.literal(String.format(java.util.Locale.US, "%.1f%%", 100D * this.lifespan(stack) / Math.max(this.lifespan, 1L)))
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
