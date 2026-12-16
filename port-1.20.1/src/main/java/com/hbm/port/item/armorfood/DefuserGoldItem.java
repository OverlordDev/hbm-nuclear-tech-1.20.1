package com.hbm.port.item.armorfood;

import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.armor.ArmorModItem;
import com.hbm.port.HbmPort;
import com.hbm.port.sound.HbmSounds;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Port of {@code ItemModDefuser} ({@code defuser_gold}, "Golden Wire Cutter"): extra-slot mod
 * for every armor type. Every 20 server ticks the original found creepers in the wearer's
 * 5-block-expanded bounding box and ran {@code castrateCreeper(creeper, entity, true)}: stop the
 * swell, remove the swell AI goal, play {@code item.pinBreak}, drop one {@code safety_fuse},
 * deal 1 mob-attack damage, apply weakness 0/200 and set {@code hfr_defused}. The static helper
 * mirrors the ported {@code DefuserItem.castrateCreeper} including the goal-selector reflection.
 */
public class DefuserGoldItem extends ArmorModItem {
    public DefuserGoldItem() {
        super(ArmorModHandler.extra, true, true, true, true);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.literal("Defuses nearby creepers").withStyle(ChatFormatting.YELLOW));
        lines.add(Component.literal(""));
        super.appendHoverText(stack, level, lines, flag);
    }

    @Override
    public void addDesc(List<Component> lines, ItemStack stack, ItemStack armor) {
        lines.add(Component.literal("  " + stack.getHoverName().getString() + " (Defuses creepers)")
                .withStyle(ChatFormatting.YELLOW));
    }

    @Override
    public void modUpdate(LivingEntity entity, ItemStack armor) {
        if (entity.level().isClientSide || entity.level().getGameTime() % 20L != 0L) return;
        AABB box = entity.getBoundingBox().inflate(5D, 5D, 5D);
        for (Creeper creeper : entity.level().getEntitiesOfClass(Creeper.class, box)) {
            castrateCreeper(creeper, entity, true);
        }
    }

    /** {@code ItemModDefuser.castrateCreeper(creeper, entity, dropItem)}. */
    public static boolean castrateCreeper(Creeper creeper, LivingEntity entity, boolean dropItem) {
        creeper.setSwellDir(-1);
        creeper.getPersistentData().putByte("hfr_defused", (byte) 1);
        if (creeper.level().isClientSide) return false;
        if (!removeSwellGoal(creeper)) return false;
        if (dropItem) {
            HbmSounds.play(creeper.level(), creeper.getX(), creeper.getY(), creeper.getZ(),
                    "item.pinBreak", 1.0F, 1.0F);
            creeper.level().addFreshEntity(new ItemEntity(creeper.level(), creeper.getX(), creeper.getY(),
                    creeper.getZ(), new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, "safety_fuse")))));
            creeper.hurt(entity != null ? creeper.damageSources().mobAttack(entity)
                    : creeper.damageSources().magic(), 1.0F);
            creeper.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 0, 200));
        }
        return true;
    }

    private static boolean removeSwellGoal(Creeper creeper) {
        List<Field> candidates = new ArrayList<>();
        try {
            candidates.add(Mob.class.getDeclaredField("goalSelector"));
        } catch (NoSuchFieldException ex) {
            for (Field field : Mob.class.getDeclaredFields()) {
                if (field.getType() == GoalSelector.class) candidates.add(field);
            }
        }
        for (Field field : candidates) {
            try {
                field.setAccessible(true);
                GoalSelector selector = (GoalSelector) field.get(creeper);
                Goal swell = null;
                for (var wrapped : selector.getAvailableGoals()) {
                    if (wrapped.getGoal().getClass().getSimpleName().contains("Swell")) {
                        swell = wrapped.getGoal();
                        break;
                    }
                }
                if (swell != null) {
                    selector.removeGoal(swell);
                    return true;
                }
            } catch (ReflectiveOperationException | ClassCastException ex) {
                // Try the next candidate selector.
            }
        }
        return false;
    }
}
