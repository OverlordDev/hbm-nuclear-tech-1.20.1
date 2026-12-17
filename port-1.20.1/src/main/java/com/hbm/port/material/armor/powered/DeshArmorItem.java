package com.hbm.port.material.armor.powered;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.hbm.port.material.armor.ArmorAbilities;
import com.hbm.port.material.armor.FueledArmorItem;
import com.hbm.port.material.armor.HbmArmorMaterial;
import java.util.UUID;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;

/**
 * {@code ArmorDesh}: the steam suit is a fueled {@code ArmorFSBFueled} armor, not an electric
 * one. The tank is the original {@code Fluids.STEAM, 64_000, 500, 50, 1}; the fluid identity is
 * not enforced because the port's {@link FueledArmorItem} is fluid-agnostic, exactly like the
 * already-ported diesel suit.
 *
 * <p>The original {@code getItemAttributeModifiers} put a {@code -0.025} movement speed modifier
 * of operation 1 on every piece, keyed by {@code ArmorModHandler.fixedUUIDs[armorType]}. 1.20.1
 * operation 1 is {@link Operation#MULTIPLY_BASE}, and the per-slot UUID is kept so the four
 * pieces stack their four modifiers like they did in 1.7.10.</p>
 */
public class DeshArmorItem extends FueledArmorItem {
    private static final UUID[] SLOT_UUIDS = {
            UUID.fromString("e572caf4-3e65-4152-bc79-c4d4048cbd29"),
            UUID.fromString("bed30902-8a6a-4769-9f65-2a9b67469fff"),
            UUID.fromString("baebf7b3-1eda-4a14-b233-068e2493e9a2"),
            UUID.fromString("28016c1b-d992-4324-9409-a9f9f0ffb85c")};

    public DeshArmorItem(HbmArmorMaterial material, ArmorItem.Type type, String outerTexture, String innerTexture,
            ArmorAbilities abilities, int maxFuel, int fillRate, int consumption, int drain) {
        super(material, type, outerTexture, innerTexture, abilities, maxFuel, fillRate, consumption, drain);
    }

    @Override
    public boolean acceptsFuel(com.hbm.port.api.fluid.HbmFluid fluid) {
        return fluid == com.hbm.port.api.fluid.HbmFluids.STEAM;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        Multimap<Attribute, AttributeModifier> modifiers = HashMultimap.create(super.getDefaultAttributeModifiers(slot));
        if (slot == getEquipmentSlot()) {
            modifiers.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(SLOT_UUIDS[getType().ordinal()],
                    "Armor modifier", -0.025D, Operation.MULTIPLY_BASE));
        }
        return modifiers;
    }
}
