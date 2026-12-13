package com.hbm.port.material.tool.advanced;

import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * The two 1.7.10 {@code ToolMaterial}s of the advanced tool sets, with the original values:
 * CMB ({@code HBM_CMB}, level 3, 8500 uses, efficiency 40.0, enchantability 100) and desh
 * ({@code HBM_DESH}, level 2, 0 uses, efficiency 7.5, enchantability 10).
 *
 * <p>A desh tool's {@code ToolMaterial.getMaxUses()} is 0, which in 1.7.10 made the item
 * non-damageable and therefore unbreakable. 1.20.1 keeps that meaning ({@code maxDamage == 0}), but
 * also keeps the default stack size of 64, so every advanced item is built with
 * {@code Item.Properties().stacksTo(1)} like the original {@code ItemTool}/{@code ItemSword}
 * constructors.</p>
 *
 * <p>The repair item is an exact item, not an ore dictionary tag: the original called
 * {@code tMatCMB.setRepairItem(new ItemStack(ModItems.ingot_combine_steel))} and
 * {@code tMatDesh.setRepairItem(new ItemStack(ModItems.ingot_desh))}, and the port has no
 * {@code forge:ingots/cmb} or {@code forge:ingots/desh} tag.</p>
 */
public final class AdvancedToolMaterial implements Tier {
    private final String name;
    private final int uses;
    private final float speed;
    private final int enchantmentValue;
    private final int harvestLevel;
    private final Supplier<Item> repairItem;

    public AdvancedToolMaterial(String name, int uses, float speed, int enchantmentValue, int harvestLevel,
            Supplier<Item> repairItem) {
        this.name = name;
        this.uses = uses;
        this.speed = speed;
        this.enchantmentValue = enchantmentValue;
        this.harvestLevel = harvestLevel;
        this.repairItem = repairItem;
    }

    @Override public int getUses() { return uses; }
    @Override public float getSpeed() { return speed; }
    @Override public float getAttackDamageBonus() { return 0F; }
    @Override public int getLevel() { return harvestLevel; }
    @Override public int getEnchantmentValue() { return enchantmentValue; }

    @Override
    public Ingredient getRepairIngredient() {
        Item item = repairItem.get();
        return item == null ? Ingredient.EMPTY : Ingredient.of(new ItemStack(item));
    }

    /** The exact repair item, for tests and tooltips. */
    public Item repairItem() {
        return repairItem.get();
    }

    public String materialName() {
        return name;
    }

    @Override
    public String toString() {
        return "HBM_" + name.toUpperCase(Locale.ROOT);
    }
}
