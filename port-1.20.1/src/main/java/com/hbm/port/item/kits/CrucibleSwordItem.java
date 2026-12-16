package com.hbm.port.item.kits;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.hbm.port.material.tool.HbmSwordItem;
import com.hbm.port.material.tool.advanced.AdvancedToolMaterial;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/**
 * Port of {@code com.hbm.items.weapon.ItemCrucible}: the three-charge Crucible sword.
 * Original values: CRUCIBLE material (level 10, 3 uses, efficiency 50, damage 100, enchant 0),
 * {@code new ItemCrucible(5000, 1F, matCrucible)}, stack 1, max damage 3. Damage values 0..3 are
 * the four charge levels (0 = full, 3 = depleted); the attack/movement attributes are only
 * present while {@code damage < maxDamage}, hits play the zombie wood-break sound, spawn red
 * dust particles on kills and advance the damage value without breaking the item, and a
 * depleted hit reports "Not enough energy.".
 */
public class CrucibleSwordItem extends HbmSwordItem {
    public static final AdvancedToolMaterial CRUCIBLE = new AdvancedToolMaterial("crucible", 3, 50.0F, 0, 10,
            () -> null);
    private static final UUID MOVEMENT_UUID = UUID.fromString("f8d5a0e2-0c2c-4e1e-9a33-4e0e8f6a7b21");
    private static final float ATTACK_MODIFIER = 4999.0F;
    private static final float ATTACK_SPEED = -2.4F;

    public CrucibleSwordItem() {
        super(CRUCIBLE, ATTACK_MODIFIER, ATTACK_SPEED, new net.minecraft.world.item.Item.Properties().stacksTo(1));
    }

    private static boolean active(ItemStack stack) {
        return stack.getDamageValue() < stack.getMaxDamage();
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        if (slot != EquipmentSlot.MAINHAND || !active(stack)) return ImmutableMultimap.of();
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier",
                ATTACK_MODIFIER, AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID, "Weapon modifier",
                ATTACK_SPEED, AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(MOVEMENT_UUID, "Tool modifier", 1.0D,
                AttributeModifier.Operation.ADDITION));
        return builder.build();
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!active(stack)) {
            if (!attacker.level().isClientSide && attacker instanceof Player player) {
                player.displayClientMessage(Component.literal("Not enough energy.").withStyle(ChatFormatting.RED), false);
            }
            return false;
        }
        Level level = attacker.level();
        if (!level.isClientSide) {
            level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR,
                    SoundSource.PLAYERS, 1.0F, 0.75F + target.getRandom().nextFloat() * 0.2F);
            if (!target.isAlive() && level instanceof ServerLevel server) {
                int count = Math.min((int) Math.ceil(target.getMaxHealth() / 3.0D), 250) * 4;
                server.sendParticles(new DustParticleOptions(new Vector3f(1.0F, 0.0F, 0.0F), 1.0F),
                        target.getX(), target.getY() + target.getBbHeight() * 0.5D, target.getZ(),
                        count, 0.1D, 0.1D, 0.1D, 0.1D);
            }
            if (attacker instanceof Player player && (player.getGameProfile().getName().equals("Tankish")
                    || player.getGameProfile().getName().equals("Tankish020"))) {
                return true;
            }
            level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.PLAYER_ATTACK_STRONG,
                    SoundSource.PLAYERS, 1.0F, 1.0F);
            stack.setDamageValue(Math.min(stack.getDamageValue() + 1, stack.getMaxDamage()));
        }
        return true;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        String charge = "§cCharge [";
        for (int i = 2; i >= 0; i--) {
            charge += stack.getDamageValue() <= i ? "||||||" : "   ";
        }
        charge += "]";
        tooltip.add(Component.literal(charge));
    }
}
