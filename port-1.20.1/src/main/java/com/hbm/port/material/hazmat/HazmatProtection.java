package com.hbm.port.material.hazmat;

import com.hbm.port.material.medical.MedicalRegistration;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;

/**
 * Radiation protection carried by the hazmat suits, taken from the original
 * {@code HazmatRegistry} entries rather than from an {@code ArmorFSB} field: the 1.7.10 suits
 * never called {@code setRadResist}, they were registered with a full-set coefficient multiplied
 * by the per-slot shares below. The radiation slice reads the four worn pieces through
 * {@link #getRadiationResistance(Player)} and turns the total
 * into the original {@code 10^-resistance} contamination multiplier.
 *
 * <p>{@code HazmatRegistry.getResistance} added a flat 0.2 while {@code HbmPotion.radx} was
 * active; the ported {@link MedicalRegistration#RADX_EFFECT} contributes the same
 * {@link MedicalRegistration#RADX_RESISTANCE} here.</p>
 */
public interface HazmatProtection {
    /** {@code HazmatRegistry.helmet}. */
    double HELMET_SHARE = 0.2D;
    /** {@code HazmatRegistry.chest}. */
    double CHEST_SHARE = 0.4D;
    /** {@code HazmatRegistry.legs}. */
    double LEGS_SHARE = 0.3D;
    /** {@code HazmatRegistry.boots}. */
    double BOOTS_SHARE = 0.1D;

    /** The resistance this piece contributes, i.e. full-set coefficient times its slot share. */
    double getRadiationResistance();

    static double share(ArmorItem.Type type) {
        return switch (type) {
            case HELMET -> HELMET_SHARE;
            case CHESTPLATE -> CHEST_SHARE;
            case LEGGINGS -> LEGS_SHARE;
            case BOOTS -> BOOTS_SHARE;
        };
    }

    /** Sum of the four worn armour pieces, i.e. the original {@code HazmatRegistry.getResistance}. */
    static double getRadiationResistance(Player player) {
        double resistance = 0D;
        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            resistance += HazmatRegistration.getRadiationResistance(player.getItemBySlot(slot));
        }
        if (player.hasEffect(MedicalRegistration.RADX_EFFECT.get())) {
            resistance += MedicalRegistration.RADX_RESISTANCE;
        }
        return resistance;
    }
}
