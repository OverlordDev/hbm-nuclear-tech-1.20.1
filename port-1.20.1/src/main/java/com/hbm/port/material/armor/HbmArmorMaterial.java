package com.hbm.port.material.armor;

import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * A 1.20.1 port of the 1.7.10 {@code ItemArmor.ArmorMaterial} values.
 *
 * <p>1.7.10 stored defense as {helmet, chestplate, leggings, boots}; 1.20.1 keys the same
 * numbers by {@link ArmorItem.Type}, so the original {@code {3, 8, 6, 3}} becomes helmet and
 * boots 3, leggings 6, chestplate 8. Durability uses the same vanilla type factors as 1.7.10
 * (helmet 11, chestplate 16, leggings 15, boots 13) applied to the original max-damage factor,
 * so steel 30 gives 330/480/450/390, titanium 25 gives 275/400/375/325 and cobalt 70 gives
 * 770/1120/1050/910, exactly as the old material did.</p>
 *
 * <p>The repair item is supplied lazily because the ingots live in other deferred registers
 * that may not be filled yet while this class is loaded during mod construction. A {@code null}
 * supplier means the original material never assigned {@code customCraftingMaterial}, so the
 * armor has no repair item at all; {@link #getRepairIngredient()} then returns an empty
 * ingredient, exactly like 1.7.10 {@code ItemArmor.getIsRepairable} falling through to
 * {@code Item.getIsRepairable} and returning false.</p>
 */
public final class HbmArmorMaterial implements ArmorMaterial {
    /** Vanilla per-type durability factors, identical to the 1.7.10 {@code maxDamageArray}. */
    private static final Map<ArmorItem.Type, Integer> DURABILITY_FACTOR = Map.of(
            ArmorItem.Type.HELMET, 11,
            ArmorItem.Type.CHESTPLATE, 16,
            ArmorItem.Type.LEGGINGS, 15,
            ArmorItem.Type.BOOTS, 13);

    private final String name;
    private final int durabilityMultiplier;
    private final Map<ArmorItem.Type, Integer> defense;
    private final int enchantmentValue;
    private final SoundEvent equipSound;
    private final Supplier<Item> repairItem;
    private final float toughness;
    private final float knockbackResistance;

    public HbmArmorMaterial(String name, int durabilityMultiplier, Map<ArmorItem.Type, Integer> defense,
            int enchantmentValue, SoundEvent equipSound, Supplier<Item> repairItem, float toughness,
            float knockbackResistance) {
        this.name = name;
        this.durabilityMultiplier = durabilityMultiplier;
        this.defense = Map.copyOf(defense);
        this.enchantmentValue = enchantmentValue;
        this.equipSound = equipSound;
        this.repairItem = repairItem;
        this.toughness = toughness;
        this.knockbackResistance = knockbackResistance;
    }

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        return durabilityMultiplier * DURABILITY_FACTOR.get(type);
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return defense.get(type);
    }

    @Override
    public int getEnchantmentValue() {
        return enchantmentValue;
    }

    @Override
    public SoundEvent getEquipSound() {
        return equipSound;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return repairItem == null ? Ingredient.EMPTY : Ingredient.of(repairItem.get());
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public float getToughness() {
        return toughness;
    }

    @Override
    public float getKnockbackResistance() {
        return knockbackResistance;
    }

    /** The original 1.7.10 max-damage factor, exposed for the game tests. */
    public int getDurabilityMultiplier() {
        return durabilityMultiplier;
    }
}
