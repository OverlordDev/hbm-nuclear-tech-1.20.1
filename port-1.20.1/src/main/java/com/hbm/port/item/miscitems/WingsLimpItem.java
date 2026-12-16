package com.hbm.port.item.miscitems;

import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.armor.ArmorModItem;
import com.hbm.port.armor.ArmorUtil;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code wings_limp} through {@code WingsMurk}/{@code JetpackBase}: a chestplate-slot
 * armor mod (also usable alone in the chestplate slot) with the original limp-wing glide:
 * fall speed limited to -0.4, fall distance reset, and sneaking while falling below -0.08
 * redirects a fifth of the downward speed along the look vector. Worn model rendering and the
 * jetpack-active branch of {@code wings_murk} (not ported) are omitted.
 */
public class WingsLimpItem extends ArmorModItem {
    public WingsLimpItem() {
        super(ArmorModHandler.plate_only, false, true, false, false);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal("Can be worn on its own!").withStyle(ChatFormatting.GOLD));
    }

    @Override
    public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
        ItemStack jetpack = ArmorModHandler.pryMods(armor)[ArmorModHandler.plate_only];
        if (jetpack == null) return;
        lines.add(Component.literal("  " + stack.getHoverName().getString()).withStyle(ChatFormatting.RED));
    }

    @Override
    public void modUpdate(LivingEntity entity, ItemStack armor) {
        if (!(entity instanceof Player player)) return;
        ItemStack jetpack = ArmorModHandler.pryMods(armor)[ArmorModHandler.plate_only];
        if (jetpack == null) return;
        onArmorTick(player, jetpack);
        ArmorModHandler.applyMod(armor, jetpack);
    }

    /** {@code WingsMurk.onArmorTick} as it was for {@code wings_limp}. */
    public void onArmorTick(Player player, ItemStack stack) {
        if (player.onGround()) return;
        ArmorUtil.resetFlightTime(player);
        if (player.fallDistance > 0F) player.resetFallDistance();
        Vec3 motion = player.getDeltaMovement();
        double mx = motion.x, my = motion.y, mz = motion.z;
        if (my < -0.4D) my = -0.4D;
        if (player.isShiftKeyDown()) {
            if (my < -0.08D) {
                double mo = my * -0.2D;
                my += mo;
                Vec3 look = player.getLookAngle();
                mx += look.x * mo;
                my += look.y * mo;
                mz += look.z * mo;
            }
        }
        player.setDeltaMovement(mx, my, mz);
    }
}
