package com.hbm.port.item.kits;

import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.armor.ArmorModItem;
import com.hbm.port.material.armor.powered.PoweredArmorHandler;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.items.armor.WingsMurk} ({@code wings_limp} and {@code wings_murk}),
 * the two glider {@code JetpackBase} subclasses. The limp wings clamp fall speed and add
 * sneak-glide momentum; murky wings hover with the original vertical damping and horizontal
 * sprint/strafe mobility. The per-player {@code HbmPlayerProps} flight flags map to
 * {@link PoweredArmorHandler#isJetpackActive}/{@link PoweredArmorHandler#isJetpackEnabled}.
 */
public class WingsItem extends ArmorModItem {
    private final boolean murky;

    public WingsItem(boolean murky) {
        super(ArmorModHandler.plate_only, false, true, false, false);
        this.murky = murky;
    }

    public boolean murky() { return this.murky; }

    @Override
    public void modUpdate(LivingEntity entity, ItemStack armor) {
        if (!(entity instanceof Player player)) return;
        ItemStack wings = ArmorModHandler.pryMod(armor, ArmorModHandler.plate_only);
        if (wings == null) return;
        onArmorTick(player, wings);
        ArmorModHandler.applyMod(armor, wings);
    }

    public void onArmorTick(Player player, ItemStack stack) {
        if (player.onGround()) return;
        if (player.fallDistance > 0F) player.resetFallDistance();
        Vec3 motion = player.getDeltaMovement();

        if (!this.murky) {
            double y = motion.y;
            if (y < -0.4D) y = -0.4D;
            if (player.isShiftKeyDown() && y < -0.08D) {
                double boost = y * -0.2D;
                y += boost;
                Vec3 look = player.getLookAngle();
                player.setDeltaMovement(motion.x + look.x * boost, y + look.y * boost, motion.z + look.z * boost);
                return;
            }
            player.setDeltaMovement(motion.x, y, motion.z);
            return;
        }

        boolean enabled = PoweredArmorHandler.isJetpackEnabled(player);
        boolean active = PoweredArmorHandler.isJetpackActive(player);
        double x = motion.x, y = motion.y, z = motion.z;
        if (active) {
            if (player.isShiftKeyDown()) {
                if (y < -1D) y += 0.4D;
                else if (y < -0.1D) y += 0.2D;
                else if (y < 0D) y = 0D;
                else if (y > 1D) y -= 0.4D;
                else if (y > 0.1D) y -= 0.2D;
                else if (y > 0D) y = 0D;
            } else {
                if (y < 0.6D) y += 0.2D;
                else y = 0.8D;
            }
        } else if (enabled && !player.isShiftKeyDown()) {
            if (y < -1D) y += 0.4D;
            else if (y < -0.1D) y += 0.2D;
            else if (y < 0D) y = 0D;
        }

        if (enabled) {
            Vec3 look = player.getLookAngle();
            Vec3 horizontal = new Vec3(look.x, 0D, look.z);
            if (horizontal.lengthSqr() > 1.0E-7D) horizontal = horizontal.normalize();
            double mod = player.isSprinting() ? 1D : 0.25D;
            if (player.zza != 0F) {
                x += horizontal.x * 0.35D * player.zza * mod;
                z += horizontal.z * 0.35D * player.zza * mod;
            }
            if (player.xxa != 0F) {
                x += horizontal.z * 0.15D * player.xxa * mod;
                z += -horizontal.x * 0.15D * player.xxa * mod;
            }
        }
        player.setDeltaMovement(x, y, z);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.literal("Can be worn on its own!").withStyle(ChatFormatting.GOLD));
    }
}
