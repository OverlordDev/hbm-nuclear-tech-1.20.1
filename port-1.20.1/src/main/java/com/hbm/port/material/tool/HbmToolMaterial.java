package com.hbm.port.material.tool;

import java.util.Locale;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * A 1.20.1 port of the 1.7.10 {@code ToolMaterial} values from {@code MainRegistry}.
 *
 * <p>The old material stored harvest level, uses, efficiency, damage versus entities and
 * enchantability. 1.20.1 splits the damage into the item class plus {@link #getAttackDamageBonus()};
 * the original material values (2.0 for steel, 2.5 for titanium, 2.5 for cobalt) are not used as a
 * tier bonus because {@code ItemToolAbility}/{@code ItemSwordAbility} overwrote the final damage
 * with their constructor value. The bonus is therefore 0 and the exact original totals live on the
 * item classes, so no damage is counted twice.</p>
 *
 * <p>Repair uses the {@code forge:ingots/<material>} item tag, matching the tag the recipes consume.
 * The tiers are intentionally not added to {@code TierSortingRegistry}: an unsorted tier falls back
 * to the vanilla harvest-level comparison, which is exactly the 1.7.10 {@code harvestLevel} rule.</p>
 */
public final class HbmToolMaterial implements Tier {
    private final String name;
    private final int uses;
    private final float speed;
    private final int enchantmentValue;
    private final int harvestLevel;
    private final TagKey<Item> repairTag;

    public HbmToolMaterial(String name, int uses, float speed, int enchantmentValue, int harvestLevel) {
        this.name = name;
        this.uses = uses;
        this.speed = speed;
        this.enchantmentValue = enchantmentValue;
        this.harvestLevel = harvestLevel;
        this.repairTag = ItemTags.create(new ResourceLocation("forge", "ingots/" + name));
    }

    @Override public int getUses() { return uses; }
    @Override public float getSpeed() { return speed; }
    @Override public float getAttackDamageBonus() { return 0F; }
    @Override public int getLevel() { return harvestLevel; }
    @Override public int getEnchantmentValue() { return enchantmentValue; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.of(repairTag); }

    public String materialName() { return name; }
    public TagKey<Item> repairTag() { return repairTag; }

    @Override public String toString() { return "HBM_" + name.toUpperCase(Locale.ROOT); }
}
