package com.hbm.port.item.loot2;

import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Port of the three special {@code ItemConserve.EnumFoodType} entries the food slice skipped:
 * {@code canned_bhole} (10/1.0), {@code canned_fist} (6/0.75) and {@code canned_recursion}
 * (1/1.0). Every conserve gives one {@code can_key} when eaten and prints its original
 * {@code .desc} line. FIST deals the original 2 points of magic damage; RECURSION has the
 * original 9-in-10 chance to add a fresh can to the inventory. BHOLE spawned a shrinking
 * no-break {@code EntityVortex}; the port has no black-hole/vortex entity (the exp slice
 * documents the same omission for singularities), so only the food, can_key and tooltip are
 * active for it.
 */
public class CannedItem extends Item {
    public enum Type {
        BHOLE("canned_bhole", 10, 1.0F),
        FIST("canned_fist", 6, 0.75F),
        RECURSION("canned_recursion", 1, 1.0F);

        final String id;
        final int nutrition;
        final float saturation;

        Type(String id, int nutrition, float saturation) {
            this.id = id;
            this.nutrition = nutrition;
            this.saturation = saturation;
        }
    }

    private final Type type;

    public CannedItem(Type type) {
        super(new Item.Properties().food(new FoodProperties.Builder()
                .nutrition(type.nutrition).saturationMod(type.saturation).build()));
        this.type = type;
    }

    public Type type() {
        return this.type;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (entity instanceof Player player && !level.isClientSide) {
            give(player, "can_key");
            switch (this.type) {
                case FIST -> player.hurt(player.damageSources().magic(), 2F);
                case RECURSION -> {
                    if (level.random.nextInt(10) > 0) give(player, "canned_recursion");
                }
                case BHOLE -> {
                    // EntityVortex (0.5, shrink 0.01, noBreak) is not ported; see class javadoc.
                }
            }
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        String key = "item.hbm." + this.type.id + ".desc";
        Language language = Language.getInstance();
        if (!language.has(key)) return;
        for (String line : language.getOrDefault(key).split("\\$")) tooltip.add(Component.literal(line));
    }

    private static void give(Player player, String path) {
        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", path));
        if (item == null || item == net.minecraft.world.item.Items.AIR) return;
        ItemStack stack = new ItemStack(item);
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }
}
