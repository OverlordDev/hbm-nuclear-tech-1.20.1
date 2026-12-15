package com.hbm.port.item.deton;

import com.hbm.port.block.bomb.BombExplosion;
import com.hbm.port.entity.glyphid.EntityGlyphidNuclear;
import com.hbm.port.HbmPort;
import com.hbm.port.material.tool.special.SpecialToolItem;
import com.hbm.port.material.tool.special.SpecialToolType;
import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.EnumAmmo;
import java.lang.reflect.Field;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code com.hbm.items.tool.ItemDefuser}: {@code new ItemDefuser(ToolType.DEFUSER, 100)},
 * stack size 1, full-3D. Block use goes through the {@link SpecialToolItem} dispatch (one
 * durability point per successful {@code ISpecialToolable} action, crafting remainder with one
 * extra point of wear, no anvil repair), exactly like the original {@code ItemTooling} /
 * {@code ItemCraftingDegradation} chain. The original has no tooltip lines.
 *
 * <p>Entity interactions are the original {@code itemInteractionForEntity} branches and do not
 * wear the tool: creepers are castrated (swell goal removed, one {@code safety_fuse} dropped, 1
 * damage, weakness) and a dying {@code EntityGlyphidNuclear} is finished off with its radius-5
 * smooth-damage explosion (no block destruction, as in the original where no block processor is
 * set) and drops one {@code ammo_standard} NUKE_DEMO round. {@code ConfettiUtil.gib} particles are
 * not ported; the generic explosion effect stands in.</p>
 */
public class DefuserItem extends SpecialToolItem {

    public DefuserItem() {
        super(SpecialToolType.DEFUSER, 100);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target,
            InteractionHand hand) {
        if (target instanceof Creeper creeper) {
            return castrateCreeper(creeper, player) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (target instanceof EntityGlyphidNuclear john) {
            if (!player.level().isClientSide && john.deathTicks > 0) {
                double x = john.getX();
                double y = john.getY();
                double z = john.getZ();
                // ExplosionVNT(x, y, z, 5) with EntityProcessorCrossSmooth(1, 20) only: no blocks.
                BombExplosion.hurtSmooth(player.level(), john, x, y, z, 5F, 1F, 20F, 1D);
                BombExplosion.effects(player.level(), x, y, z, 5F);
                player.level().addFreshEntity(new ItemEntity(player.level(), x, y + 1.5D, z,
                        new ItemStack(EnumAmmo.NUKE_DEMO.asItem())));
                john.discard();
            }
            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }
        return super.interactLivingEntity(stack, player, target, hand);
    }

    /**
     * Port of {@code ItemModDefuser.castrateCreeper(creeper, entity, true)}. Returns false on the
     * client and when the creeper has no swell goal to remove, exactly like the original.
     */
    static boolean castrateCreeper(Creeper creeper, Player player) {
        creeper.setSwellDir(-1);
        if (creeper.level().isClientSide) return false;
        if (!removeSwellGoal(creeper)) return false;
        HbmSounds.play(creeper.level(), creeper.getX(), creeper.getY(), creeper.getZ(), "item.pinBreak", 1.0F, 1.0F);
        creeper.level().addFreshEntity(new ItemEntity(creeper.level(), creeper.getX(), creeper.getY(), creeper.getZ(),
                new ItemStack(BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, "safety_fuse")))));
        creeper.hurt(creeper.damageSources().mobAttack(player), 1.0F);
        creeper.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 0, 200));
        creeper.getPersistentData().putBoolean("hfr_defused", true);
        return true;
    }

    /** Removes the creeper's swell goal; {@code goalSelector} is protected, so reflection is used. */
    private static boolean removeSwellGoal(Creeper creeper) {
        java.util.List<Field> candidates = new java.util.ArrayList<>();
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
                // Try the next candidate selector (targetSelector has no swell goal).
            }
        }
        return false;
    }
}
