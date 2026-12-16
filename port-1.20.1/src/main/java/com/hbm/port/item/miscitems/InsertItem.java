package com.hbm.port.item.miscitems;

import com.google.common.collect.ArrayListMultimap;
import com.google.common.collect.Multimap;
import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.armor.ArmorModItem;
import com.hbm.port.radiation.EntityRadiation;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

/**
 * Port of {@code ItemModInsert}: one kevlar-slot armor insert with durability and damage,
 * projectile, explosion and speed modifiers. The armor mod NBT stores the insert's damage value;
 * when it reaches the item maximum it is removed from the armor. The doxium-style "+400% damage"
 * tooltip, the duplicate explosionMod guard for the speed description and the era explosion are
 * the original ones.
 */
public class InsertItem extends ArmorModItem {
    public final float damageMod;
    public final float projectileMod;
    public final float explosionMod;
    public final float speed;

    public InsertItem(int durability, float damageMod, float projectileMod, float explosionMod, float speed) {
        super(ArmorModHandler.kevlar, false, true, false, false,
                new Item.Properties().stacksTo(1).durability(durability));
        this.damageMod = damageMod;
        this.projectileMod = projectileMod;
        this.explosionMod = explosionMod;
        this.speed = speed;
    }

    private boolean isPolonium() {
        return this == MiscItemsRegistration.item("insert_polonium");
    }

    private boolean isEra() {
        return this == MiscItemsRegistration.item("insert_era");
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (damageMod != 1F) {
            tooltip.add(Component.literal((damageMod < 1 ? "-" : "+")
                    + Math.abs(Math.round((1F - damageMod) * 100)) + "% damage").withStyle(ChatFormatting.RED));
        }
        if (projectileMod != 1F) {
            tooltip.add(Component.literal("-" + Math.round((1F - projectileMod) * 100) + "% projectile damage")
                    .withStyle(ChatFormatting.YELLOW));
        }
        if (explosionMod != 1F) {
            tooltip.add(Component.literal("-" + Math.round((1F - explosionMod) * 100) + "% explosion damage")
                    .withStyle(ChatFormatting.YELLOW));
        }
        if (speed != 1F) {
            tooltip.add(Component.literal("-" + Math.round((1F - speed) * 100) + "% speed")
                    .withStyle(ChatFormatting.BLUE));
        }
        if (isPolonium()) {
            tooltip.add(Component.literal("+100 RAD/s").withStyle(ChatFormatting.DARK_RED));
        }
        tooltip.add(Component.literal((stack.getMaxDamage() - stack.getDamageValue()) + "/"
                + stack.getMaxDamage() + "HP"));
        tooltip.add(Component.literal(""));
        super.appendHoverText(stack, level, tooltip, flag);
    }

    @Override
    public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
        List<String> desc = new ArrayList<>();
        if (damageMod != 1F) {
            desc.add((damageMod < 1 ? "-" : "+") + Math.abs(Math.round((1F - damageMod) * 100)) + "% dmg");
        }
        if (projectileMod != 1F) desc.add("-" + Math.round((1F - projectileMod) * 100) + "% proj");
        if (explosionMod != 1F) desc.add("-" + Math.round((1F - explosionMod) * 100) + "% exp");
        // Original quirk: the speed description is guarded by explosionMod != 1F.
        if (explosionMod != 1F) desc.add("-" + Math.round((1F - speed) * 100) + "% speed");
        if (isPolonium()) desc.add("+100 RAD/s");
        String join = String.join(" / ", desc);
        lines.add(Component.literal("  " + stack.getHoverName().getString() + " (" + join + " / "
                + (stack.getMaxDamage() - stack.getDamageValue()) + "HP)").withStyle(ChatFormatting.DARK_PURPLE));
    }

    @Override
    public void modDamage(LivingHurtEvent event, ItemStack armor) {
        event.setAmount(event.getAmount() * damageMod);
        if (event.getSource().is(DamageTypeTags.IS_PROJECTILE)) event.setAmount(event.getAmount() * projectileMod);
        if (event.getSource().is(DamageTypeTags.IS_EXPLOSION)) event.setAmount(event.getAmount() * explosionMod);
        ItemStack insert = ArmorModHandler.pryMods(armor)[ArmorModHandler.kevlar];
        if (insert == null) return;
        insert.setDamageValue(insert.getDamageValue() + 1);
        LivingEntity entity = event.getEntity();
        if (entity != null && !entity.level().isClientSide && isEra()) {
            entity.level().explode(entity, entity.getX(), entity.getY() + entity.getBbHeight() * 0.5D,
                    entity.getZ(), 0.05F, false, Level.ExplosionInteraction.NONE);
        }
        if (insert.getDamageValue() >= insert.getMaxDamage()) {
            ArmorModHandler.removeMod(armor, ArmorModHandler.kevlar);
        } else {
            ArmorModHandler.applyMod(armor, insert);
        }
    }

    @Override
    public void modUpdate(LivingEntity entity, ItemStack armor) {
        if (!entity.level().isClientSide && isPolonium()) {
            EntityRadiation.incrementRadiation(entity, 100F);
        }
    }

    @Override
    public Multimap<String, AttributeModifier> getModifiers(ItemStack armor) {
        if (speed == 1F) return null;
        Multimap<String, AttributeModifier> multimap = ArrayListMultimap.create();
        if (armor.getItem() instanceof ArmorItem armorItem) {
            int index = switch (armorItem.getType()) {
                case HELMET -> 0;
                case CHESTPLATE -> 1;
                case LEGGINGS -> 2;
                case BOOTS -> 3;
            };
            multimap.put(Attributes.MOVEMENT_SPEED.getDescriptionId(),
                    new AttributeModifier(ArmorModHandler.UUIDs[index], "NTM Armor Mod Speed", -1F + speed,
                            AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
        return multimap;
    }
}
