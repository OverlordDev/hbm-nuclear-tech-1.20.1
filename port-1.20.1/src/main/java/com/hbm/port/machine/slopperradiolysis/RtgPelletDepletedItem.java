package com.hbm.port.machine.slopperradiolysis;

import java.util.Locale;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.items.machine.ItemRTGPelletDepleted}. The original kept the six decay
 * products in one metadata item and named them through
 * {@code item.pellet_rtg_depleted.<material>.name}; 1.20.1 has no item metadata, so the subtype is
 * the stack tag {@value #TAG_MATERIAL} plus a {@code CustomModelData} value that selects the
 * original per-material model. The item id and every translation key stay the original ones.
 */
public class RtgPelletDepletedItem extends Item {
    public static final String TAG_MATERIAL = "DepletedRTGMaterial";
    /** Original {@code ItemRTGPelletDepleted.DepletedRTGMaterial}, in declaration order. */
    public enum DepletedRtgMaterial {
        BISMUTH,
        MERCURY,
        NEPTUNIUM,
        LEAD,
        ZIRCONIUM,
        NICKEL
    }

    public RtgPelletDepletedItem(Properties properties) {
        super(properties);
    }

    public static ItemStack make(DepletedRtgMaterial material) {
        return make(material, 1);
    }

    public static ItemStack make(DepletedRtgMaterial material, int count) {
        ItemStack stack = new ItemStack(SlopperRadiolysisRegistration.PELLET_RTG_DEPLETED.get(), count);
        if (material.ordinal() != 0) {
            stack.getOrCreateTag().putInt(TAG_MATERIAL, material.ordinal());
            stack.getOrCreateTag().putInt("CustomModelData", material.ordinal());
        }
        return stack;
    }

    public static DepletedRtgMaterial material(ItemStack stack) {
        int ordinal = stack.hasTag() ? stack.getTag().getInt(TAG_MATERIAL) : 0;
        DepletedRtgMaterial[] values = DepletedRtgMaterial.values();
        return values[Math.floorMod(ordinal, values.length)];
    }

    /** {@code item.pellet_rtg_depleted.<material>.name}. */
    @Override
    public String getDescriptionId(ItemStack stack) {
        return "item.pellet_rtg_depleted." + material(stack).name().toLowerCase(Locale.US);
    }
}
