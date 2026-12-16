package com.hbm.port.item.kits;

import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.armor.ArmorModItem;
import com.hbm.port.material.armor.powered.PoweredArmorHandler;
import com.hbm.port.sound.HbmSounds;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Port of {@code com.hbm.items.armor.jetpack.JetpackModular}. The part flags, fuel, mode and
 * cooldown use the original NBT keys ({@code p0}..{@code p8}, {@code fuel}, {@code mode},
 * {@code cooldown}); tank/fuel/exhaust physics, part installation, fluid filling and mode gating
 * follow the original. The presentation fields of {@code HbmPlayerProps} (wing extension, first
 * person animation, gun-primary fire) and the per-mode fine-grained flight models are simplified
 * to one thrust/glide model, documented in {@code merge/kits1/NOTES.md}.
 */
public class ModularJetpackItem extends ArmorModItem implements FueledJetpack {
    public static final String KEY_FUEL = "fuel";
    public static final String KEY_MODE = "mode";
    public static final String KEY_COOLDOWN = "cooldown";

    public enum JetpackMode {
        TILT_CONTROLS, TILT_HOVER, STABILIZER_HOVER, STABILIZER, POWERED_GLIDER, GLIDE
    }

    public ModularJetpackItem() {
        super(ArmorModHandler.plate_only, false, true, false, false);
    }

    @Override
    public void modUpdate(LivingEntity entity, ItemStack armor) {
        if (!(entity instanceof Player player)) return;
        ItemStack jetpack = ArmorModHandler.pryMod(armor, ArmorModHandler.plate_only);
        if (jetpack == null) return;
        onArmorTick(player, jetpack);
        ArmorModHandler.applyMod(armor, jetpack);
    }

    public void onArmorTick(Player player, ItemStack stack) {
        int cooldown = getCooldown(stack);
        if (cooldown > 1) setCooldown(stack, cooldown - 1);
        if (player.isPassenger()) return;

        JetpackMode mode = getMode(stack);
        if (!PoweredArmorHandler.isJetpackEnabled(player)) return;
        boolean active = PoweredArmorHandler.isJetpackActive(player);
        boolean hasFuel = hasFuel(stack);
        JetpackPartType tank = getInstalledTank(stack);
        JetpackPartType thruster = getInstalledThruster(stack);

        boolean used = handleFlight(player, mode, stack, hasFuel, active, thruster, tank);
        if (used && hasFuel) setFuel(stack, getFuel(stack) - getFuelConsumption(stack));
    }

    private static boolean handleFlight(Player player, JetpackMode mode, ItemStack stack, boolean hasFuel,
            boolean active, JetpackPartType thruster, JetpackPartType tank) {
        Vec3 motion = player.getDeltaMovement();
        if (mode == JetpackMode.GLIDE) {
            glide(player, motion);
            return false;
        }
        if (mode == JetpackMode.POWERED_GLIDER) {
            if (!active || !hasFuel || thruster == null) {
                glide(player, motion);
                return false;
            }
            player.resetFallDistance();
            double push = 0.1D * (0.5D + thruster.velocity * 2.0D) * (tank == null ? 1D : tank.velocity);
            double y = Math.min(motion.y + push, 0.4D);
            player.setDeltaMovement(motion.x, y, motion.z);
            HbmSounds.playAt(player, "weapon.flamethrowerShoot", 0.25F, 1.5F);
            return true;
        }
        if (!active || !hasFuel || thruster == null) return false;
        player.resetFallDistance();
        double power = thruster.velocity * (tank == null ? 1D : tank.velocity);
        double lift = Math.min(0.1D + power * 0.35D, 0.6D);
        double y = motion.y < 0.4D ? Math.min(motion.y + lift, 0.4D) : motion.y;
        if (mode == JetpackMode.TILT_HOVER || mode == JetpackMode.STABILIZER_HOVER) {
            y = Math.max(-0.1D, y);
        }
        player.setDeltaMovement(motion.x, y, motion.z);
        HbmSounds.playAt(player, "weapon.flamethrowerShoot", 0.25F, 1.5F);
        return true;
    }

    private static void glide(Player player, Vec3 motion) {
        player.resetFallDistance();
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
    }

    /** {@code JetpackModular.getInstalledParts}. */
    public static boolean[] getInstalledParts(ItemStack stack) {
        boolean[] parts = new boolean[JetpackPartType.values().length];
        CompoundTag tag = stack.getTag();
        if (tag != null) for (int i = 0; i < parts.length; i++) parts[i] = tag.getBoolean("p" + i);
        return parts;
    }

    public static boolean isPartInstalled(ItemStack stack, JetpackPartType part) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean("p" + part.ordinal());
    }

    public static void togglePart(ItemStack stack, JetpackPartType part, boolean enable) {
        stack.getOrCreateTag().putBoolean("p" + part.ordinal(), enable);
        if (!supportsMode(stack, getMode(stack))) setMode(stack, JetpackMode.TILT_CONTROLS);
    }

    public static JetpackPartType getInstalledTank(ItemStack stack) {
        if (isPartInstalled(stack, JetpackPartType.TANK_JETFUEL)) return JetpackPartType.TANK_JETFUEL;
        if (isPartInstalled(stack, JetpackPartType.TANK_KEROSENE)) return JetpackPartType.TANK_KEROSENE;
        if (isPartInstalled(stack, JetpackPartType.TANK_COALGAS)) return JetpackPartType.TANK_COALGAS;
        return null;
    }

    public static JetpackPartType getInstalledFlightModel(ItemStack stack) {
        if (isPartInstalled(stack, JetpackPartType.STABILIZER)) return JetpackPartType.STABILIZER;
        if (isPartInstalled(stack, JetpackPartType.WINGS)) return JetpackPartType.WINGS;
        if (isPartInstalled(stack, JetpackPartType.WINGS_LMG)) return JetpackPartType.WINGS_LMG;
        return null;
    }

    public static JetpackPartType getInstalledThruster(ItemStack stack) {
        if (isPartInstalled(stack, JetpackPartType.THRUSTER_LARGE)) return JetpackPartType.THRUSTER_LARGE;
        if (isPartInstalled(stack, JetpackPartType.THRUSTERS)) return JetpackPartType.THRUSTERS;
        return null;
    }

    public static int getFuelConsumption(ItemStack stack) {
        JetpackPartType thruster = getInstalledThruster(stack);
        if (thruster == null) return 0;
        return (int) Math.ceil(1_000D * thruster.fuelUsageMult);
    }

    public static boolean hasFuel(ItemStack stack) {
        return fuelOf(stack) >= getFuelConsumption(stack);
    }

    private static int fuelOf(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getInt(KEY_FUEL);
    }

    @Override
    public int getFuel(ItemStack stack) {
        return fuelOf(stack);
    }

    @Override
    public void setFuel(ItemStack stack, int fuel) {
        stack.getOrCreateTag().putInt(KEY_FUEL, fuel);
    }

    @Override
    public int getMaxFuel(ItemStack stack) {
        JetpackPartType tank = getInstalledTank(stack);
        if (tank == null) return 0;
        return tank.tankSize + (isPartInstalled(stack, JetpackPartType.EXTENSION_TANKS)
                ? JetpackPartType.EXTENSION_TANKS.tankSize : 0);
    }

    @Override
    public boolean acceptsFluid(HbmFluid fluid, ItemStack stack) {
        JetpackPartType tank = getInstalledTank(stack);
        return tank != null && tank.tankFluid == fluid;
    }

    @Override
    public int tryFill(HbmFluid fluid, int amount, ItemStack stack) {
        if (!acceptsFluid(fluid, stack)) return amount;
        int fillMB = (int) Math.ceil(getFuel(stack) / 1000D);
        int req = (getMaxFuel(stack) / 1000) - fillMB;
        int toFill = Math.min(amount, req);
        if (toFill <= 0) return amount;
        setFuel(stack, getFuel(stack) + toFill * 1000);
        return amount - toFill;
    }

    public static JetpackMode getMode(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null) return JetpackMode.TILT_CONTROLS;
        int ordinal = tag.getInt(KEY_MODE);
        JetpackMode[] values = JetpackMode.values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : JetpackMode.TILT_CONTROLS;
    }

    public static void setMode(ItemStack stack, JetpackMode mode) {
        stack.getOrCreateTag().putInt(KEY_MODE, mode.ordinal());
    }

    public static int getCooldown(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getInt(KEY_COOLDOWN);
    }

    public static void setCooldown(ItemStack stack, int cooldown) {
        stack.getOrCreateTag().putInt(KEY_COOLDOWN, cooldown);
    }

    public static boolean supportsMode(ItemStack jetpack, JetpackMode mode) {
        JetpackPartType model = getInstalledFlightModel(jetpack);
        if (mode == JetpackMode.STABILIZER_HOVER || mode == JetpackMode.STABILIZER) {
            return model == JetpackPartType.STABILIZER;
        }
        if (mode == JetpackMode.POWERED_GLIDER || mode == JetpackMode.GLIDE) {
            return model != null && model.isWings();
        }
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        JetpackPartType tank = getInstalledTank(stack);
        if (tank != null) {
            tooltip.add(Component.literal(Component.translatable(tank.tankFluid.getUnlocalizedName()).getString()
                    + ": " + (int) Math.ceil(getFuel(stack) / 1000D) + "mB / "
                    + getMaxFuel(stack) / 1000 + "mB").withStyle(ChatFormatting.AQUA));
            tooltip.add(Component.empty());
        }
        super.appendHoverText(stack, level, tooltip, flag);
    }
}
