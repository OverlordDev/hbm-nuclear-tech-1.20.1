package com.hbm.port.armor;

import com.hbm.port.material.armor.ArmorAbilities.HazardClass;
import com.hbm.port.material.armor.mask.GasMask;
import com.hbm.port.material.armor.mask.GasMaskFilters;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.level.Level;

/**
 * Port of {@code ItemModGasmask} ({@code attachment_mask} / {@code attachment_mask_mono}): a
 * helmet-only armor mod that itself is a gas mask. The full mask carries SAND from
 * {@code ArmorUtil.register}; the mono variant has no base registration and the wider blacklist
 * (lung, blistering, bacteria instead of blistering alone). The worn M65 model is not ported.
 */
public class AttachmentMaskItem extends ArmorModItem implements GasMask {
    private final boolean mono;

    public AttachmentMaskItem(boolean mono) {
        super(ArmorModHandler.helmet_only, true, false, false, false);
        this.mono = mono;
    }

    public boolean isMono() {
        return mono;
    }

    @Override
    public Set<HazardClass> getBaseHazards() {
        return mono ? Set.of() : Set.of(HazardClass.SAND);
    }

    @Override
    public Set<HazardClass> getBlacklist() {
        return mono
                ? Set.of(HazardClass.GAS_LUNG, HazardClass.GAS_BLISTERING, HazardClass.BACTERIA)
                : Set.of(HazardClass.GAS_BLISTERING);
    }

    @Override @Nullable
    public ItemStack getFilter(ItemStack stack) {
        return GasMaskFilters.get(stack);
    }

    @Override
    public void installFilter(ItemStack stack, ItemStack filter) {
        GasMaskFilters.install(stack, filter);
    }

    @Override
    public void damageFilter(ItemStack stack, int damage) {
        GasMaskFilters.damage(stack, damage);
    }

    @Override
    public boolean isFilterApplicable(ItemStack stack, ItemStack filter) {
        return true;
    }

    /** Original {@code ItemModGasmask.addInformation}: gas line, base mod lines, filter, blacklist. */
    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Gas protection").withStyle(ChatFormatting.GREEN));
        lines.add(Component.literal(""));
        super.appendHoverText(stack, level, lines, flag);
        GasMaskFilters.addTooltip(stack, getBlacklist(), lines, level, flag);
    }

    /** Original {@code ItemModGasmask.addDesc}: green name line plus the filter tooltip. */
    @Override
    public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
        lines.add(Component.literal("  " + stack.getHoverName().getString() + " (gas protection)")
                .withStyle(ChatFormatting.GREEN));
        // The nested filter tooltip needs no world in the port (filter items ignore the level);
        // blacklist lines are not part of addDesc, matching the original.
        GasMaskFilters.addTooltip(stack, Set.of(), lines, null, TooltipFlag.Default.NORMAL);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && GasMaskFilters.tryRemoveOnUse(stack, player)) {
            return InteractionResultHolder.success(stack);
        }
        return InteractionResultHolder.pass(stack);
    }
}
