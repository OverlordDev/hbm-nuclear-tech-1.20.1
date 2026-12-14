package com.hbm.port.material.armor.mask;

import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * The filter slot of {@code ArmorUtil}: the fitted filter is stored as a full item stack in the
 * mask's {@code hfrFilter} tag. {@code ArmorModHandler} attachment recursion is not ported.
 */
public final class GasMaskFilters {
    /** {@code ArmorUtil.FILTERK_KEY}. */
    public static final String FILTER_KEY = "hfrFilter";

    private GasMaskFilters() { }

    public static void install(ItemStack mask, ItemStack filter) {
        if (mask == null || filter == null || filter.isEmpty()) return;
        CompoundTag attach = new CompoundTag();
        filter.save(attach);
        mask.getOrCreateTag().put(FILTER_KEY, attach);
    }

    public static void remove(ItemStack mask) {
        if (mask == null || !mask.hasTag()) return;
        mask.getTag().remove(FILTER_KEY);
    }

    /** The fitted filter, or {@code null} when the mask carries none. */
    public static ItemStack get(ItemStack mask) {
        if (mask == null || !mask.hasTag()) return null;
        ItemStack filter = ItemStack.of(mask.getTag().getCompound(FILTER_KEY));
        return filter.isEmpty() ? null : filter;
    }

    /** {@code ArmorUtil.damageGasMaskFilter(ItemStack, int)}: over-damaging empties the slot. */
    public static void damage(ItemStack mask, int damage) {
        ItemStack filter = get(mask);
        if (filter == null || filter.getMaxDamage() == 0) return;
        filter.setDamageValue(filter.getDamageValue() + damage);
        if (filter.getDamageValue() > filter.getMaxDamage()) remove(mask);
        else install(mask, filter);
    }

    /** Sneak-use removal of {@code ArmorGasMask}/{@code ArmorHazmatMask.onItemRightClick}. */
    public static boolean tryRemoveOnUse(ItemStack mask, Player player) {
        if (!player.isShiftKeyDown()) return false;
        ItemStack filter = get(mask);
        if (filter == null) return false;
        remove(mask);
        if (!player.getInventory().add(filter)) player.drop(filter, false);
        return true;
    }

    /** {@code ArmorUtil.addGasMaskTooltip} plus the blacklist lines of {@code ArmorGasMask}. */
    public static void addTooltip(ItemStack mask, Set<HazardClass> blacklist, List<Component> lines,
            Level level, TooltipFlag flag) {
        ItemStack filter = get(mask);
        if (filter == null) {
            lines.add(Component.literal("No filter installed!").withStyle(ChatFormatting.RED));
        } else {
            lines.add(Component.literal("Installed filter:").withStyle(ChatFormatting.GOLD));
            String suffix = filter.getMaxDamage() > 0
                    ? " (" + (filter.getMaxDamage() - filter.getDamageValue()) * 100 / filter.getMaxDamage() + "%)" : "";
            lines.add(Component.literal("  " + filter.getHoverName().getString() + suffix)
                    .withStyle(ChatFormatting.YELLOW));
            List<Component> lore = new ArrayList<>();
            filter.getItem().appendHoverText(filter, level, lore, flag);
            for (Component line : lore) lines.add(Component.literal("  " + line.getString()).withStyle(ChatFormatting.YELLOW));
        }
        if (!blacklist.isEmpty()) {
            lines.add(Component.translatable("hazard.neverProtects").withStyle(ChatFormatting.RED));
            for (HazardClass hazard : blacklist) {
                lines.add(Component.literal(" -").withStyle(ChatFormatting.DARK_RED)
                        .append(Component.translatable(langKey(hazard)).withStyle(ChatFormatting.DARK_RED)));
            }
        }
    }

    /** The {@code hazard.*} lang key of each original {@code HazardClass}. */
    public static String langKey(HazardClass hazard) {
        return switch (hazard) {
            case GAS_LUNG -> "hazard.gasChlorine";
            case GAS_MONOXIDE -> "hazard.gasMonoxide";
            case GAS_INERT -> "hazard.gasInert";
            case PARTICLE_COARSE -> "hazard.particleCoarse";
            case PARTICLE_FINE -> "hazard.particleFine";
            case BACTERIA -> "hazard.bacteria";
            case GAS_BLISTERING -> "hazard.corrosive";
            case SAND -> "hazard.sand";
            case LIGHT -> "hazard.light";
        };
    }
}
