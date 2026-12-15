package com.hbm.port.block.machines4;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = "hbm")
public final class ArmorUpgrades {
    private static final String MODS = "ntm_armor_mods";
    static final int EXTRA = 7;
    private static final UUID CHEST = UUID.fromString("b1b7ee0e-1d14-4400-8037-f7f2e02f21ca");

    static boolean accepts(ItemStack armor, ItemStack mod, int index) {
        if (index != EXTRA || !(armor.getItem() instanceof ArmorItem piece) || mod.isEmpty()) return false;
        ResourceLocation key = ForgeRegistries.ITEMS.getKey(mod.getItem());
        if (key == null || !key.getNamespace().equals("hbm")) return false;
        return switch (key.getPath()) {
            case "serum" -> true;
            case "heart_piece" -> piece.getEquipmentSlot() == EquipmentSlot.CHEST;
            case "scrumpy" -> piece.getEquipmentSlot() == EquipmentSlot.LEGS;
            default -> false;
        };
    }

    static ItemStack read(ItemStack armor, int index) {
        CompoundTag mods = armor.getTagElement(MODS);
        return mods == null ? ItemStack.EMPTY : ItemStack.of(mods.getCompound("mod_slot_" + index));
    }

    static void write(ItemStack armor, int index, ItemStack mod) {
        String slot = "mod_slot_" + index;
        if (!mod.isEmpty()) armor.getOrCreateTagElement(MODS).put(slot, mod.save(new CompoundTag()));
        else {
            CompoundTag mods = armor.getTagElement(MODS);
            if (mods == null) return;
            mods.remove(slot);
            if (mods.isEmpty()) armor.removeTagKey(MODS);
        }
    }

    private static boolean has(ItemStack armor, String name) {
        CompoundTag mods = armor.getTagElement(MODS);
        return mods != null && mods.getCompound("mod_slot_7").getString("id").equals(name);
    }

    @SubscribeEvent public static void health(ItemAttributeModifierEvent event) {
        if (event.getSlotType() == EquipmentSlot.CHEST && has(event.getItemStack(), "hbm:heart_piece")) {
            event.addModifier(Attributes.MAX_HEALTH, new AttributeModifier(CHEST, "NTM Armor Mod Health", 5, AttributeModifier.Operation.ADDITION));
        }
    }

    @SubscribeEvent public static void serum(LivingEvent.LivingTickEvent event) {
        var entity = event.getEntity();
        if (entity.level().isClientSide || !entity.hasEffect(MobEffects.POISON)) return;
        for (ItemStack armor : entity.getArmorSlots()) {
            if (!has(armor, "hbm:serum")) continue;
            entity.removeEffect(MobEffects.POISON);
            entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 100, 4));
            return;
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST) public static void revive(LivingDeathEvent event) {
        var entity = event.getEntity();
        ItemStack legs = entity.getItemBySlot(EquipmentSlot.LEGS);
        if (!has(legs, "hbm:scrumpy")) return;
        write(legs, EXTRA, ItemStack.EMPTY);
        entity.setHealth(entity.getMaxHealth());
        entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 99));
        event.setCanceled(true);
    }
}
