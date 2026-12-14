package com.hbm.port.material.armor.powered;

import com.hbm.port.material.armor.ArmorAbilities;
import com.hbm.port.material.armor.HbmArmorMaterial;

/**
 * The immutable per-set data of a 1.7.10 {@code ArmorFSBPowered} set: the four energy fields of
 * {@code ArmorFSBPowered}, the {@code ArmorFSB} abilities of the set and the extra tick behaviour
 * of the few sets that override {@code onArmorTick}.
 *
 * <p>The values are the arguments {@code ModItemsArmor} passed to each constructor and the
 * {@code ArmorFSB} setters chained after it; none of them is re-derived. The original clone
 * {@code getMaxCharge} multiplied {@code maxPower} by the battery armor mod; this port has no
 * armor-mod system, so the capacity is the plain {@code maxPower} the original item had without
 * a battery mod.</p>
 */
public record PoweredArmorSet(String id, HbmArmorMaterial material, long maxPower, long chargeRate,
        long consumption, long drain, ArmorAbilities abilities, Behavior behavior, double sprintSpeed) {

    /** The original subclasses that did something on top of the per-tick drain. */
    public enum Behavior {
        /** Plain {@code ArmorFSBPowered}. */
        STANDARD,
        /** {@code ArmorBJ}: radx effect, lunar helmet quirk. */
        BJ,
        /** {@code ArmorDNT}: damage immunity, sprint speed, jetpack glider. */
        DNT,
        /** {@code ArmorEnvsuit}: water breathing, night vision, sprint speed. */
        ENVSUIT,
        /** {@code ArmorNCRPA}: night vision HUD, sprint speed. */
        NCRPA
    }
}
