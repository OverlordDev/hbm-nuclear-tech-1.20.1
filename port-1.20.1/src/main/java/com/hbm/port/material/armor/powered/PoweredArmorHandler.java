package com.hbm.port.material.armor.powered;

import com.hbm.port.HbmPort;
import com.hbm.port.material.armor.ArmorAbilities;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Forge half of {@link PoweredArmorItem}: the original {@code ArmorFSBPowered.onArmorTick} drain,
 * the {@code ArmorBJJetpack} / {@code ArmorDNT} flight code and the {@code ArmorBJ},
 * {@code ArmorDNT}, {@code ArmorEnvsuit} and {@code ArmorNCRPA} per-tick extras.
 *
 * <p>1.7.10 ran {@code onArmorTick} once per worn piece per player tick, so every powered piece
 * paid its {@code drain} each tick; this class does the same from one player-tick handler. Flight
 * is server-authoritative: the client only reports whether the jump key is held
 * ({@code HbmPlayerProps.isJetpackActive} = {@code enableBackpack && jump held}) and whether the
 * toggle was pressed. The C-key toggle keeps the original {@code enableBackpack} default of
 * {@code true} and is stored in the player's persistent data; the switch to a networked input is
 * the port's substitute for {@code HbmPlayerProps.getKeyPressed(EnumKeybind.JETPACK)}, which
 * cannot be read on a 1.20.1 server.</p>
 *
 * <p>The original {@code ArmorUtil.resetFlightTime} reset the 1.7.10 server's
 * {@code floatingTickCount} anti-fly counter. 1.20.1 has no such counter, so it has no
 * counterpart here. The particle packets, the immolator/flamethrower sounds, the VATS, thermal,
 * geiger and custom HEV overlays and the RPA/NCRPA weapon components are presentation or weapon
 * slices and are not part of this port.</p>
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class PoweredArmorHandler {
    public static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    /** {@code ArmorModHandler.fixedUUIDs[armorType]} used by the original sprint modifiers. */
    private static final UUID SPRINT_UUID = UUID.fromString("6ab858ba-d712-485c-bae9-e5e765fc555a");
    private static final String ENABLED_TAG = "hbm_powered_jetpack";
    private static final ResourceLocation RADX_ID = new ResourceLocation(HbmPort.MOD_ID, "radx");
    private static final Map<UUID, Boolean> JETPACK_HELD = new ConcurrentHashMap<>();
    /** Client copy of {@code enableBackpack}, synced from the server on login and on every toggle. */
    private static boolean clientJetpackEnabled = true;

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        tick(event.player);
    }

    /** One player tick: drain, flight, then the set extras, in the original {@code onArmorTick} order. */
    public static void tick(Player player) {
        if (player.level().isClientSide) return;
        tickDrain(player);
        applyFlight(player, isJetpackActive(player));
        tickExtras(player);
    }

    /** {@code ArmorFSBPowered.onArmorTick}: each worn piece loses its own {@code drain} every tick. */
    public static void tickDrain(Player player) {
        if (player.level().isClientSide || player.isCreative()) return;
        drainWornPowered(player);
    }

    /** The drain without the creative-mode guard, i.e. one non-creative {@code onArmorTick}. */
    public static void drainWornPowered(Player player) {
        if (player.level().isClientSide || wornSet(player) == null) return;
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.getItem() instanceof PoweredArmorItem item && item.set().drain() > 0) {
                item.dischargeBattery(stack, item.set().drain());
            }
        }
    }

    /** The chestplate's set when the whole set is worn, same material and still charged. */
    public static PoweredArmorSet wornSet(Player player) {
        if (ArmorAbilities.wornSet(player) == null) return null;
        return player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof PoweredArmorItem chest
                ? chest.set() : null;
    }

    /** {@code ArmorFSB.hasFSBArmorIgnoreCharge}, used by the HEV battery before the set is powered. */
    public static PoweredArmorSet wornSetIgnoreCharge(Player player) {
        if (!(player.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof PoweredArmorItem chest)) return null;
        for (EquipmentSlot slot : SLOTS) {
            if (!(player.getItemBySlot(slot).getItem() instanceof PoweredArmorItem piece)) return null;
            if (piece.getMaterial() != chest.getMaterial()) return null;
        }
        return chest.set();
    }

    /** The jetpack/glider physics of the chestplate, for an explicit "jetpack active" input. */
    public static void applyFlight(Player player, boolean jetpackActive) {
        ItemStack chestStack = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chestStack.getItem() instanceof PoweredArmorItem chest)) return;
        if (chest.flightMode() == PoweredArmorItem.FlightMode.NONE || wornSet(player) == null) return;
        if (chest.flightMode() == PoweredArmorItem.FlightMode.BJ_JETPACK) bjFlight(player, jetpackActive);
        else dntFlight(player, jetpackActive);
    }

    /** {@code ArmorBJJetpack.onArmorTick}: ion thrust to 0.4, sneak-glide otherwise. */
    private static void bjFlight(Player player, boolean jetpackActive) {
        Vec3 motion = player.getDeltaMovement();
        if (jetpackActive) {
            double y = motion.y < 0.4D ? motion.y + 0.1D : motion.y;
            player.setDeltaMovement(motion.x, y, motion.z);
            player.resetFallDistance();
            return;
        }
        if (!player.isShiftKeyDown() || motion.y >= -0.08D) return;
        double boost = motion.y * -0.4D;
        Vec3 look = player.getLookAngle();
        player.setDeltaMovement(motion.x + look.x * boost, motion.y + boost + look.y * boost,
                motion.z + look.z * boost);
    }

    /** {@code ArmorDNT.onArmorTick}: jet to 0.6, automatic glider, sneak descend. */
    private static void dntFlight(Player player, boolean jetpackActive) {
        Vec3 motion = player.getDeltaMovement();
        if (jetpackActive) {
            double y = motion.y < 0.6D ? motion.y + 0.2D : motion.y;
            player.setDeltaMovement(motion.x, y, motion.z);
            player.resetFallDistance();
        } else if (!player.isShiftKeyDown() && !player.onGround() && isJetpackEnabled(player)) {
            player.resetFallDistance();
            double y = motion.y;
            if (y < -1D) y += 0.4D;
            else if (y < -0.1D) y += 0.2D;
            else if (y < 0D) y = 0D;
            double x = motion.x * 1.05D;
            double z = motion.z * 1.05D;
            if (player.zza != 0F) {
                Vec3 look = player.getLookAngle();
                x += look.x * 0.25D * player.zza;
                z += look.z * 0.25D * player.zza;
            }
            player.setDeltaMovement(x, y, z);
        }
        if (player.isShiftKeyDown() && !player.onGround()) {
            player.setDeltaMovement(player.getDeltaMovement().x, player.getDeltaMovement().y - 0.1D,
                    player.getDeltaMovement().z);
        }
    }

    /** The per-set extras that were in each subclass's {@code onArmorTick}. */
    public static void tickExtras(Player player) {
        PoweredArmorSet set = wornSet(player);
        applySprintSpeed(player, set);
        if (set == null) return;
        switch (set.behavior()) {
            case BJ -> applyRadx(player);
            case ENVSUIT -> applyEnvsuit(player);
            case NCRPA -> applyNcrpa(player);
            default -> { }
        }
    }

    /** The speed attribute modifier shared by DNT (0.25), ENV (0.1) and NCRPA (0.1). */
    private static void applySprintSpeed(Player player, PoweredArmorSet set) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        speed.removeModifier(SPRINT_UUID);
        if (set == null || set.sprintSpeed() <= 0D || !player.isSprinting()) return;
        speed.addTransientModifier(new AttributeModifier(SPRINT_UUID, "Suit sprint", set.sprintSpeed(),
                Operation.MULTIPLY_BASE));
    }

    /** {@code ArmorBJ}'s {@code HbmPotion.radx} effect, 20 ticks at amplifier 0. */
    private static void applyRadx(Player player) {
        MobEffect radx = BuiltInRegistries.MOB_EFFECT.get(RADX_ID);
        if (radx == null) return;
        player.addEffect(new MobEffectInstance(radx, 20, 0, true, true, true));
    }

    /** {@code ArmorEnvsuit}: air refill and night vision in water, night vision removed on land. */
    private static void applyEnvsuit(Player player) {
        if (player.isInWater()) {
            player.setAirSupply(300);
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 15 * 20, 0, true, true, true));
        } else {
            player.removeEffect(MobEffects.NIGHT_VISION);
        }
    }

    /** {@code ArmorNCRPA}: night vision HUD, every 20 ticks at 300 ticks. */
    private static void applyNcrpa(Player player) {
        if (player.level().getGameTime() % 20L != 0L) return;
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, true, true));
    }

    /** {@code ArmorDNT.handleAttack}: everything except explosions is cancelled. */
    public static boolean isImmuneTo(PoweredArmorSet set, DamageSource source) {
        return set != null && set.behavior() == PoweredArmorSet.Behavior.DNT && !source.is(DamageTypeTags.IS_EXPLOSION);
    }

    /** {@code ArmorDNT.handleHurt}: explosions are multiplied by 0.001, everything else is nullified. */
    public static float adjustHurt(PoweredArmorSet set, DamageSource source, float amount) {
        if (set == null || set.behavior() != PoweredArmorSet.Behavior.DNT) return amount;
        return source.is(DamageTypeTags.IS_EXPLOSION) ? amount * 0.001F : 0F;
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!isImmuneTo(wornSet(player), event.getSource())) return;
        if (!player.level().isClientSide) {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ITEM_BREAK,
                    SoundSource.PLAYERS, 0.5F, 1.0F + player.getRandom().nextFloat() * 0.5F);
        }
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        PoweredArmorSet set = wornSet(player);
        if (set == null || set.behavior() != PoweredArmorSet.Behavior.DNT) return;
        event.setAmount(adjustHurt(set, event.getSource(), event.getAmount()));
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        JETPACK_HELD.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PoweredArmorNetwork.sendState(player, isJetpackEnabled(player));
        }
    }

    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        JETPACK_HELD.remove(event.getOriginal().getUUID());
        if (event.getOriginal().getPersistentData().contains(ENABLED_TAG)) {
            event.getEntity().getPersistentData().putBoolean(ENABLED_TAG,
                    event.getOriginal().getPersistentData().getBoolean(ENABLED_TAG));
        }
    }

    /** {@code HbmPlayerProps.enableBackpack}: default true, toggled by the C key. */
    public static boolean isJetpackEnabled(Player player) {
        if (player.level().isClientSide) return clientJetpackEnabled;
        return !player.getPersistentData().contains(ENABLED_TAG)
                || player.getPersistentData().getBoolean(ENABLED_TAG);
    }

    /** Client-side mirror of the server's {@code enableBackpack}, set by the state packet. */
    public static void setClientJetpackEnabled(boolean enabled) {
        clientJetpackEnabled = enabled;
    }

    public static void setJetpackEnabled(Player player, boolean enabled) {
        player.getPersistentData().putBoolean(ENABLED_TAG, enabled);
    }

    public static void toggleJetpack(Player player) {
        setJetpackEnabled(player, !isJetpackEnabled(player));
    }

    /** {@code HbmPlayerProps.getKeyPressed(EnumKeybind.JETPACK)}, fed by the client jump state. */
    public static void setJetpackInput(Player player, boolean held) {
        if (held) JETPACK_HELD.put(player.getUUID(), Boolean.TRUE);
        else JETPACK_HELD.remove(player.getUUID());
    }

    public static boolean isJetpackHeld(Player player) {
        return JETPACK_HELD.getOrDefault(player.getUUID(), Boolean.FALSE);
    }

    /** {@code HbmPlayerProps.isJetpackActive}. */
    public static boolean isJetpackActive(Player player) {
        return isJetpackEnabled(player) && isJetpackHeld(player);
    }

    private PoweredArmorHandler() { }
}
