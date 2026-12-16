package com.hbm.port.item.med;

import com.hbm.port.sound.HbmSounds;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.FakePlayer;

/**
 * Port of the four IV bags from {@code ItemSimpleConsumable.init()}. All are instant server-side
 * consumables that spend the bag and return the counterpart into the inventory:
 * {@code iv_empty} drains 5 health (lethal at 5 or below, via the original magic death) into
 * {@code iv_blood}, {@code iv_blood} heals 5 back to {@code iv_empty}, {@code iv_xp_empty} stores
 * exactly 100 experience into {@code iv_xp} and {@code iv_xp} restores it. The donation branches
 * keep the original real-player guard (no fake players). Experience math replicates
 * {@code EnchantmentUtil} including its level-cap table; adding experience silently skips the
 * score increase and level-up sound of the original non-silent overload.
 */
public class IvItem extends Item {
    public enum Kind { DONATE_BLOOD, BLOOD, DRAIN_XP, XP }

    static final int XP_PER_BAG = 100;

    private final Kind kind;

    public IvItem(Kind kind) {
        super(new Item.Properties());
        this.kind = kind;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) return InteractionResultHolder.consume(stack);
        switch (kind) {
            case DONATE_BLOOD -> {
                if (player instanceof FakePlayer) return InteractionResultHolder.consume(stack);
                HbmSounds.playAt(player, "item.syringe", 1.0F, 1.0F);
                stack.shrink(1);
                MedRegistration.give(player, "iv_blood");
                float health = Math.max(player.getHealth() - 5F, 0F);
                player.setHealth(health);
                if (health <= 0F) player.die(player.damageSources().magic());
            }
            case BLOOD -> {
                HbmSounds.playAt(player, "item.radaway", 1.0F, 1.0F);
                stack.shrink(1);
                MedRegistration.give(player, "iv_empty");
                player.heal(5F);
            }
            case DRAIN_XP -> {
                if (player instanceof FakePlayer) return InteractionResultHolder.consume(stack);
                int total = getTotalExperience(player);
                if (total >= XP_PER_BAG) {
                    HbmSounds.playAt(player, "item.syringe", 1.0F, 1.0F);
                    stack.shrink(1);
                    MedRegistration.give(player, "iv_xp");
                    setExperience(player, total - XP_PER_BAG);
                }
            }
            case XP -> {
                HbmSounds.note("random.orb", player.getX(), player.getY(), player.getZ(), 1.0F, 1.0F);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        net.minecraft.sounds.SoundEvents.EXPERIENCE_ORB_PICKUP,
                        net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 1.0F);
                stack.shrink(1);
                MedRegistration.give(player, "iv_xp_empty");
                addExperienceSilent(player, XP_PER_BAG);
            }
        }
        return InteractionResultHolder.consume(stack);
    }

    static int xpBarCap(int level) {
        return level >= 30 ? 62 + (level - 30) * 7 : (level >= 15 ? 17 + (level - 15) * 3 : 17);
    }

    static int getTotalExperience(Player player) {
        int xp = 0;
        for (int i = 0; i < player.experienceLevel; i++) xp += xpBarCap(i);
        xp += (int) (xpBarCap(player.experienceLevel) * player.experienceProgress);
        return xp;
    }

    static void setExperience(Player player, int xp) {
        player.experienceLevel = 0;
        player.experienceProgress = 0F;
        player.totalExperience = 0;
        addExperienceSilent(player, xp);
    }

    static void addExperienceSilent(Player player, int xp) {
        // The original EnchantmentUtil loop: convert, level up, then divide back by the new cap.
        int room = Integer.MAX_VALUE - player.totalExperience;
        if (xp > room) xp = room;
        player.experienceProgress += (float) xp / (float) xpBarCap(player.experienceLevel);
        player.totalExperience += xp;
        while (player.experienceProgress >= 1.0F) {
            player.experienceProgress = (player.experienceProgress - 1.0F) * (float) xpBarCap(player.experienceLevel);
            player.experienceLevel++;
            player.experienceProgress /= (float) xpBarCap(player.experienceLevel);
        }
    }
}
