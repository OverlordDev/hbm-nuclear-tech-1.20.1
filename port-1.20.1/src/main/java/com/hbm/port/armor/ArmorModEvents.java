package com.hbm.port.armor;

import com.google.common.collect.Multimap;
import com.hbm.port.HbmPort;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The armor-mod event dispatch of the original {@code ModEventHandler} (living tick, hurt) and
 * {@code ModEventHandlerClient.drawTooltip} (item tooltip), restricted to the armor-mod and
 * damage-resistance lines this slice owns.
 *
 * <p>Tick semantics mirror the original: {@code modUpdate} runs every tick for every fitted mod,
 * and attribute modifiers are removed from the previous piece and applied to the new one only
 * when the worn stack in a slot changed ({@code ItemStack.areItemStacksEqual}). The previous
 * worn stacks are kept per entity here because 1.20.1 has no {@code previousEquipment} array;
 * they are held weakly so dead entities do not leak. Damage dispatch runs in the original slot
 * order (boots to helmet is the 1.7.10 equipment order 1..4; the port walks HEAD..FEET in enum
 * order, which only matters if two mods both mutate the same event - none ported do).
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ArmorModEvents {
    private static final Map<LivingEntity, ItemStack[]> PREVIOUS =
            Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private ArmorModEvents() { }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        tickArmorMods(event.getEntity());
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        dispatchModDamage(event);
    }

    /** {@code modUpdate} plus modifier apply/remove for every worn armor mod of the entity. */
    public static void tickArmorMods(LivingEntity entity) {
        if (entity == null) return;
        ItemStack[] previous;
        synchronized (PREVIOUS) {
            previous = PREVIOUS.get(entity);
        }
        ItemStack[] current = new ItemStack[4];
        for (int i = 0; i < 4; i++) {
            ItemStack armor = entity.getItemBySlot(ARMOR_SLOTS[i]);
            current[i] = armor;
            // First tick (no tracked previous armor) reapplies, matching the original's
            // non-null previousEquipment array of empty slots at spawn.
            boolean reapply = previous == null || !ItemStack.matches(previous[i], armor);
            if (previous != null && reapply && previous[i] != null && ArmorModHandler.hasMods(previous[i])) {
                removeModifiers(entity, previous[i]);
            }
            if (armor != null && !armor.isEmpty() && ArmorModHandler.hasMods(armor)) {
                for (ItemStack mod : ArmorModHandler.pryMods(armor)) {
                    if (mod != null && mod.getItem() instanceof ArmorModItem armorMod) {
                        armorMod.modUpdate(entity, armor);
                        // The original also fed the mod into HazardSystem here; the port's hazard
                        // system reads worn stacks directly, so there is nothing to feed.
                        if (reapply) applyModifiers(entity, armorMod.getModifiers(armor));
                    }
                }
            }
        }
        synchronized (PREVIOUS) {
            PREVIOUS.put(entity, current);
        }
    }

    /** {@code modDamage} for every fitted mod, in slot order. */
    public static void dispatchModDamage(LivingHurtEvent event) {
        LivingEntity entity = event.getEntity();
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack armor = entity.getItemBySlot(slot);
            if (armor == null || armor.isEmpty() || !ArmorModHandler.hasMods(armor)) continue;
            for (ItemStack mod : ArmorModHandler.pryMods(armor)) {
                if (mod != null && mod.getItem() instanceof ArmorModItem armorMod) {
                    armorMod.modDamage(event, armor);
                }
            }
        }
    }

    /**
     * The armor-mod and damage-resistance sections of the original client tooltip handler.
     * {@code expanded} is the LSHIFT (or armor-table GUI) state, computed by the client adapter;
     * the original loop only ever shows slots 0..7, so a battery-slot (8) mod stays hidden.
     */
    public static void applyTooltip(ItemTooltipEvent event, boolean expanded) {
        ItemStack stack = event.getItemStack();
        List lines = event.getToolTip();
        DamageResistanceHandler.addInfo(stack, lines);
        if (stack != null && !stack.isEmpty() && stack.getItem() instanceof net.minecraft.world.item.ArmorItem
                && ArmorModHandler.hasMods(stack)) {
            if (!expanded) {
                lines.add(Component.literal("Hold <").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC)
                        .append(Component.literal("LSHIFT").withStyle(ChatFormatting.YELLOW, ChatFormatting.ITALIC))
                        .append(Component.literal("> to display installed armor mods")
                                .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC)));
            } else {
                lines.add(Component.literal("Mods:").withStyle(ChatFormatting.YELLOW));
                ItemStack[] mods = ArmorModHandler.pryMods(stack);
                for (int i = 0; i < 8; i++) {
                    if (mods[i] != null && mods[i].getItem() instanceof ArmorModItem armorMod) {
                        armorMod.addDesc(lines, mods[i], stack);
                    }
                }
            }
        }
    }

    static void applyModifiers(LivingEntity entity, Multimap<String, AttributeModifier> modifiers) {
        if (modifiers == null) return;
        for (Map.Entry<String, AttributeModifier> entry : modifiers.entries()) {
            Attribute attribute = resolveAttribute(entry.getKey());
            if (attribute == null) continue;
            AttributeInstance instance = entity.getAttribute(attribute);
            if (instance == null) continue;
            instance.removeModifier(entry.getValue().getId());
            instance.addPermanentModifier(entry.getValue());
        }
    }

    static void removeModifiers(LivingEntity entity, ItemStack armor) {
        for (ItemStack mod : ArmorModHandler.pryMods(armor)) {
            if (mod == null || !(mod.getItem() instanceof ArmorModItem armorMod)) continue;
            Multimap<String, AttributeModifier> modifiers = armorMod.getModifiers(armor);
            if (modifiers == null) continue;
            for (Map.Entry<String, AttributeModifier> entry : modifiers.entries()) {
                Attribute attribute = resolveAttribute(entry.getKey());
                if (attribute == null) continue;
                AttributeInstance instance = entity.getAttribute(attribute);
                if (instance != null) instance.removeModifier(entry.getValue().getId());
            }
        }
    }

    /** Original keys were attribute unlocalized names; the port accepts those and registry ids. */
    static Attribute resolveAttribute(String key) {
        if (key == null) return null;
        ResourceLocation id = ResourceLocation.tryParse(key);
        if (id != null) {
            Attribute attribute = BuiltInRegistries.ATTRIBUTE.get(id);
            if (attribute != null) return attribute;
        }
        for (Attribute attribute : BuiltInRegistries.ATTRIBUTE) {
            if (attribute.getDescriptionId().equals(key)) return attribute;
        }
        return null;
    }

    /** Test/maintenance hook: forgets the tracked previous armor of one entity. */
    public static void clearTracked(LivingEntity entity) {
        synchronized (PREVIOUS) {
            PREVIOUS.remove(entity);
        }
    }
}
