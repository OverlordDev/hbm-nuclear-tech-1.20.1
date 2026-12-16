package com.hbm.port.item.armorfood;

import com.hbm.port.HbmPort;
import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.radiation.EntityRadiation;
import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.BulletMK4Entity;
import com.hbm.port.weapon.Guns2Registration;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge-bus handlers of the original {@code ModEventHandler} branches for this slice:
 * <ul>
 *   <li>{@code ArmorHat} ({@code nossy_hat}): non-bypassing damage reduced by 2 DT and attacks
 *       of at most 2 cancelled with the original {@code random.break} sound (pitch 1..1.5,
 *       volume 5);</li>
 *   <li>{@code ArmorNo9} ({@code no9}): non-bypassing damage reduced by 0.5 DT and attacks of
 *       at most 0.5 cancelled;</li>
 *   <li>{@code ItemModShackles} ({@code shackles}) in the extra slot of any worn armor:
 *       {@code LivingDeathEvent} (HIGHEST) cancels a lethal hit while radiation is under
 *       1000 RAD, heals to full and increments the shackle damage, adding {@code damage^2} RAD
 *       through {@link EntityRadiation};</li>
 *   <li>the {@code ballistic_gauntlet} chest servo: {@code AttackEntityEvent} on the server,
 *       only when the held item has no attack-damage attribute, consumes one 12 gauge shell in
 *       the original {@code XFactory12ga} config order and fires the config's projectile count
 *       as MK4 bullets with damage 15, spread 0 and offsets (-0.1875, -0.0625, 0.5), then plays
 *       {@code weapon.shotgunShoot}.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ArmorFoodEvents {
    /** {@code ModEventHandler.onPlayerPunch}'s {@code gauntletConfigs}. */
    public static final BulletConfig[] GAUNTLET_CONFIGS = {
            Guns2Registration.G12_BP, Guns2Registration.G12_BP_MAGNUM, Guns2Registration.G12_BP_SLUG,
            Guns2Registration.G12, Guns2Registration.G12_SLUG, Guns2Registration.G12_FLECHETTE,
            Guns2Registration.G12_MAGNUM, Guns2Registration.G12_EXPLOSIVE,
            Guns2Registration.G12_PHOSPHORUS, Guns2Registration.G12_ANTHRAX};

    private ArmorFoodEvents() { }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) return;
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        if (head.getItem() instanceof NossyHatItem) {
            event.setAmount(Math.max(0F, event.getAmount() - 2F));
        } else if (head.getItem() instanceof No9ArmorItem) {
            event.setAmount(Math.max(0F, event.getAmount() - 0.5F));
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) return;
        ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
        if (head.getItem() instanceof NossyHatItem && event.getAmount() <= 2F) {
            float pitch = 1.0F + player.getRandom().nextFloat() * 0.5F;
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 5F, pitch);
            event.setCanceled(true);
        } else if (head.getItem() instanceof No9ArmorItem && event.getAmount() <= 0.5F) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        EquipmentSlot[] slots = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
        for (EquipmentSlot slot : slots) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (!(stack.getItem() instanceof ArmorItem) || !ArmorModHandler.hasMods(stack)) continue;
            ItemStack revive = ArmorModHandler.pryMods(stack)[ArmorModHandler.extra];
            if (revive == null || !(revive.getItem() instanceof ShacklesItem)) continue;
            if (EntityRadiation.getRadiation(entity) >= 1000F) continue;
            int damage = revive.getDamageValue() + 1;
            revive.setDamageValue(damage);
            ArmorModHandler.applyMod(stack, revive);
            entity.setHealth(entity.getMaxHealth());
            EntityRadiation.incrementRadiation(entity, damage * damage);
            event.setCanceled(true);
            return;
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) return;
        ItemStack held = player.getMainHandItem();
        boolean hasSword = !held.isEmpty()
                && held.getAttributeModifiers(EquipmentSlot.MAINHAND).containsKey(Attributes.ATTACK_DAMAGE);
        if (hasSword) return;
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!ArmorModHandler.hasMods(chest)) return;
        ItemStack servo = ArmorModHandler.pryMods(chest)[ArmorModHandler.servos];
        if (servo == null || !(servo.getItem() instanceof BallisticGauntletItem)) return;
        BulletConfig fired = null;
        for (BulletConfig config : GAUNTLET_CONFIGS) {
            Item ammo = config.getAmmoItem();
            if (ammo != null && consumeOne(player, ammo)) {
                fired = config;
                break;
            }
        }
        if (fired == null) return;
        int bullets = fired.projectilesMin;
        if (fired.projectilesMax > fired.projectilesMin) {
            bullets += player.getRandom().nextInt(fired.projectilesMax - fired.projectilesMin);
        }
        for (int i = 0; i < bullets; i++) {
            BulletMK4Entity bullet = new BulletMK4Entity(player.level(), player, fired, 15F, 0F,
                    -0.1875D, -0.0625D, 0.5D);
            player.level().addFreshEntity(bullet);
        }
        HbmSounds.playAt(player, "weapon.shotgunShoot", 1.0F, 1.0F);
    }

    /** {@code InventoryUtil.doesPlayerHaveAStack(player, ammo, true, true)}: removes one item. */
    static boolean consumeOne(Player player, Item ammo) {
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty() && stack.is(ammo)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }
}
