package com.hbm.port.material.armor;

import com.hbm.port.material.hazmat.HazmatProtection;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;

/**
 * Plain vanilla-behaviour armor that keeps the 1.7.10 armor layer textures and, since this slice,
 * the {@code ArmorFSB} full-set abilities of its set.
 *
 * <p>1.7.10 resolved {@code hbm:textures/armor/<material>_1.png} for helmet, chestplate and
 * boots and {@code <material>_2.png} for leggings. The 1.20.1 Forge hook keeps the original
 * files instead of the {@code textures/models/armor/*_layer_*.png} layout.</p>
 *
 * <p>Every piece carries the immutable {@link ArmorAbilities} of its set, the same values 1.7.10
 * cloned onto each {@code ArmorFSB} item; {@link ArmorAbilityHandler} reads the chestplate's copy
 * once the set is complete. Sets whose original left every field at its default (steel, titanium,
 * cobalt, alloy, robes, zirconium, security) carry {@link ArmorAbilities#NONE}. The per-piece
 * {@code HazmatProtection} value is {@code setRadResist * slot share}, which is how
 * {@code ArmorFSB.setRadResist} registered each piece in {@code HazmatRegistry}.</p>
 */
public class HbmArmorItem extends ArmorItem implements HazmatProtection {
    private final String outerTexture;
    private final String innerTexture;
    private final ArmorAbilities abilities;

    public HbmArmorItem(ArmorMaterial material, ArmorItem.Type type, String outerTexture, String innerTexture,
            Properties properties) {
        this(material, type, outerTexture, innerTexture, ArmorAbilities.NONE, properties);
    }

    /**
     * Armor whose 1.7.10 {@code ArmorFSB} carried one texture path for every slot, including the
     * leggings. Several original sets (bismuth, liquidator, zirconium) do exactly that, so the
     * per-slot outer/inner split must not be applied to them.
     */
    public HbmArmorItem(ArmorMaterial material, ArmorItem.Type type, String texture, Properties properties) {
        this(material, type, texture, texture, ArmorAbilities.NONE, properties);
    }

    public HbmArmorItem(ArmorMaterial material, ArmorItem.Type type, String texture, ArmorAbilities abilities,
            Properties properties) {
        this(material, type, texture, texture, abilities, properties);
    }

    public HbmArmorItem(ArmorMaterial material, ArmorItem.Type type, String outerTexture, String innerTexture,
            ArmorAbilities abilities, Properties properties) {
        super(material, type, properties);
        this.outerTexture = outerTexture;
        this.innerTexture = innerTexture;
        this.abilities = abilities;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return slot == EquipmentSlot.LEGS ? innerTexture : outerTexture;
    }

    public ArmorAbilities getAbilities() {
        return abilities;
    }

    /** {@code ArmorFSB.isArmorEnabled}: full-set detection skips a disabled piece. */
    public boolean isArmorEnabled(ItemStack stack) {
        return true;
    }

    @Override
    public double getRadiationResistance() {
        return abilities.resistanceFor(getType());
    }
}
