package com.hbm.port.material.armor;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;

/**
 * Plain vanilla-behaviour armor that keeps the 1.7.10 armor layer textures.
 *
 * <p>1.7.10 resolved {@code hbm:textures/armor/<material>_1.png} for helmet, chestplate and
 * boots and {@code <material>_2.png} for leggings. The 1.20.1 Forge hook keeps the original
 * files instead of the {@code textures/models/armor/*_layer_*.png} layout.</p>
 *
 * <p>The old {@code ArmorFSB} extras (potion effects, HUD overlay, step/jump/fall sounds,
 * geiger, VATS/thermal, dash, hard landing, radiation/hazard class and part hiding) are not
 * ported: steel, titanium and cobalt left every one of those fields at its default in
 * {@code ModItemsArmor}, so these items are deliberately plain {@link ArmorItem}s.</p>
 */
public class HbmArmorItem extends ArmorItem {
    private final String outerTexture;
    private final String innerTexture;

    public HbmArmorItem(ArmorMaterial material, ArmorItem.Type type, String outerTexture, String innerTexture,
            Properties properties) {
        super(material, type, properties);
        this.outerTexture = outerTexture;
        this.innerTexture = innerTexture;
    }

    /**
     * Armor whose 1.7.10 {@code ArmorFSB} carried one texture path for every slot, including the
     * leggings. Several original sets (bismuth, liquidator, zirconium) do exactly that, so the
     * per-slot outer/inner split must not be applied to them.
     */
    public HbmArmorItem(ArmorMaterial material, ArmorItem.Type type, String texture, Properties properties) {
        this(material, type, texture, texture, properties);
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return slot == EquipmentSlot.LEGS ? innerTexture : outerTexture;
    }
}
