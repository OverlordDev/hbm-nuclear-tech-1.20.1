package com.hbm.port.material.armor;

import com.hbm.port.HbmPort;
import java.util.List;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge-bus half of {@link ArmorAbilities}: the port of {@code ArmorFSB.handleTick},
 * {@code ArmorFSB.handleFall} and {@code ArmorFSBFueled.onArmorTick}'s drain.
 *
 * <p>The original hooked {@code TickEvent.PlayerTickEvent} for the effects, {@code LivingFallEvent}
 * and {@code PlayerFlyableFallEvent} for the hard landing, and ran the fuel drain from the item's
 * {@code onArmorTick}. 1.20.1 has no item armour tick, so the drain runs from the same player tick.
 * Effects are re-applied every tick with their configured 20-tick (night vision 300-tick) duration,
 * which is exactly how {@code handleTick} kept them running while the set was worn, and the
 * vanilla {@code addEffect} strength rule keeps a longer or stronger potion in place.</p>
 *
 * <p>The original's step/jump/fall sounds, its {@code hbm:step.powered} easter egg for two player
 * UUIDs, the geiger sound loop and the client step-height reconciler are not ported; see
 * {@link ArmorAbilities}. The step height still is: 1.7.10 wrote
 * {@code player.stepHeight = stepSize + 0.003} and this port writes the same value through
 * {@code setMaxUpStep}, restoring the 1.20.1 default of 0.6 when the set is taken off.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ArmorAbilityHandler {
    /** {@code ModEventHandlerClient}'s discriminator between "set" and vanilla step heights. */
    private static final float STEP_DISCRIMINATOR = 0.003F;
    /** 1.7.10 restored 0.5; the 1.20.1 player default is 0.6. */
    private static final float DEFAULT_STEP = 0.6F;
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        applyAbilities(event.player);
        tickFuel(event.player);
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player) applyHardLanding(player);
    }

    /** {@code ArmorFSB.handleTick}: the worn set's potion effects plus its step height. */
    public static void applyAbilities(Player player) {
        applyAbilities(player, ArmorAbilities.wornSet(player));
    }

    /** The body of {@code handleTick} for an explicit set; {@code null} means no complete set. */
    public static void applyAbilities(Player player, ArmorAbilities set) {
        if (set == null) {
            applyStepSize(player, 0);
            return;
        }
        for (ArmorAbilities.Effect effect : set.effects()) {
            // The original PotionEffect(id, duration, amplifier): not ambient, with particles.
            player.addEffect(new MobEffectInstance(effect.effect(), effect.duration(), effect.amplifier(),
                    false, true));
        }
        applyStepSize(player, set.stepSize());
    }

    /** {@code ModEventHandlerClient.onRenderTickEvent}'s START phase step height block. */
    private static void applyStepSize(Player player, int stepSize) {
        if (stepSize > 0) {
            player.setMaxUpStep(stepSize + STEP_DISCRIMINATOR);
            return;
        }
        for (int size = 1; size < 4; size++) {
            if (player.maxUpStep() == size + STEP_DISCRIMINATOR) {
                player.setMaxUpStep(DEFAULT_STEP);
                return;
            }
        }
    }

    /** {@code ArmorFSBFueled.onArmorTick}: every worn piece loses {@code drain} every ten ticks. */
    public static void tickFuel(Player player) {
        if (player.level().isClientSide || player.isCreative()) return;
        if (player.level().getGameTime() % 10L != 0L) return;
        drainWornFuel(player);
    }

    /** The drain step without the ten-tick clock, i.e. one {@code onArmorTick} call per piece. */
    public static void drainWornFuel(Player player) {
        if (ArmorAbilities.wornSet(player) == null) return;
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.getItem() instanceof FueledArmorItem fueled) fueled.drain(stack);
        }
    }

    /**
     * {@code ArmorFSB.handleFall}: after a fall of more than ten blocks everything within three
     * blocks is shoved outwards and hurt for {@code (3 - distance) * 10}, items excluded. The
     * original damage bypassed armour; {@code indirectMagic} is the 1.20.1 damage type that keeps
     * that and still credits the player, at the cost of the protection enchantment applying.
     */
    public static void applyHardLanding(Player player) {
        applyHardLanding(player, ArmorAbilities.wornSet(player));
    }

    /** The body of {@code handleFall}'s hard landing for an explicit set. */
    public static void applyHardLanding(Player player, ArmorAbilities set) {
        if (player.level().isClientSide) return;
        if (set == null || !set.hardLanding() || player.fallDistance <= 10F) return;
        List<Entity> entities = player.level().getEntities(player, player.getBoundingBox().inflate(3D, 0D, 3D));
        for (Entity entity : entities) {
            if (entity instanceof ItemEntity) continue;
            Vec3 vec = new Vec3(player.getX() - entity.getX(), 0D, player.getZ() - entity.getZ());
            double distance = vec.length();
            if (distance >= 3D) continue;
            double intensity = 3D - distance;
            entity.push(vec.x * intensity * -2D, 0.1D * intensity, vec.z * intensity * -2D);
            entity.hurt(player.damageSources().indirectMagic(player, player), (float) (intensity * 10D));
        }
    }

    private ArmorAbilityHandler() { }
}
