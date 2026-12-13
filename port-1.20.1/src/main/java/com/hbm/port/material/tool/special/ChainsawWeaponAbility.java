package com.hbm.port.material.tool.special;

import com.hbm.port.HbmPort;
import com.hbm.port.material.tool.ability.IWeaponAbility;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Port of {@code IWeaponAbility.CHAINSAW}, the weapon modifier of the chainsaw
 * ({@code ModItems.initializeItem2}: {@code addAbility(IWeaponAbility.CHAINSAW, 1)}).
 *
 * <p>The original dropped {@code ceil(maxHealth / divider)} small nitra pieces (capped at 250) and
 * one experience orb per piece when the victim died. Level 0 divides by 15, level 1 by 10; the
 * chainsaw uses level 1, exactly like 1.7.10. The visual {@code ConfettiUtil.gib} burst and the
 * {@code hbm:weapon.chainsaw} sound are not ported (no confetti renderer and no sound registration
 * for that id in this slice); the drops are the functional part and are kept.</p>
 */
public final class ChainsawWeaponAbility implements IWeaponAbility {
    public static final ChainsawWeaponAbility CHAINSAW = new ChainsawWeaponAbility();

    /** Original {@code dividerAtLevel}. */
    private static final int[] DIVIDER_AT_LEVEL = {15, 10};

    private ChainsawWeaponAbility() { }

    @Override public String getName() { return "weapon.ability.chainsaw"; }
    @Override public int levels() { return DIVIDER_AT_LEVEL.length; }
    @Override public String getExtension(int level) { return " (1:" + DIVIDER_AT_LEVEL[level] + ")"; }
    @Override public int sortOrder() { return SORT_ORDER_BASE + 7; }

    @Override
    public void onHit(int level, Level world, Player player, Entity victim, Item tool) {
        if (!(victim instanceof LivingEntity living) || living.getHealth() > 0.0F) return;

        Item nitra = BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, "nitra_small"));
        int divider = DIVIDER_AT_LEVEL[Math.max(0, Math.min(level, DIVIDER_AT_LEVEL.length - 1))];
        int count = Math.min((int) Math.ceil(living.getMaxHealth() / divider), 250);

        for (int i = 0; i < count; i++) {
            if (nitra != Items.AIR) living.spawnAtLocation(new ItemStack(nitra), 1.0F);
            if (world instanceof ServerLevel serverLevel) {
                world.addFreshEntity(new ExperienceOrb(serverLevel, living.getX(), living.getY(), living.getZ(), 1));
            }
        }
    }
}
