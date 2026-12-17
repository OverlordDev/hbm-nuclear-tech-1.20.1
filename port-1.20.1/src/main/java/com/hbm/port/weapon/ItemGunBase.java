package com.hbm.port.weapon;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.List;
import com.hbm.port.client.items1.ClientItems1;
import com.hbm.port.weapon.mods.WeaponModManager;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Port of {@code com.hbm.items.weapon.sedna.ItemGunBaseNT}: the NBT state machine, key states,
 * wear, magazines, reload and the standard fire path. The Sedna animation buses, weapon mods,
 * keybind receivers, HUD components and protective-item hooks are not ported.
 *
 * <p>Every key string matches the original ({@code state_0}, {@code timer_0}, {@code wear_0},
 * {@code mode_0}, {@code mouse1_0}, ...). The B92 keeps its own {@code energy} and
 * {@code animation} keys, which is why both live side by side on the stack.</p>
 */
public class ItemGunBase extends Item {
    public static final String KEY_DRAWN = "drawn";
    public static final String KEY_AIMING = "aiming";
    public static final String KEY_MODE = "mode_";
    public static final String KEY_WEAR = "wear_";
    public static final String KEY_TIMER = "timer_";
    public static final String KEY_STATE = "state_";
    public static final String KEY_PRIMARY = "mouse1_";
    public static final String KEY_SECONDARY = "mouse2_";
    public static final String KEY_TERTIARY = "mouse3_";
    public static final String KEY_RELOAD = "reload_";
    public static final String KEY_LASTANIM = "lastanim_";
    public static final String KEY_ANIMTIMER = "animtimer_";
    public static final String KEY_CANCELRELOAD = "cancel";
    public static final String KEY_EQUIPPED = "eqipped";
    public static final String KEY_LOCKONTARGET = "lockontarget";
    public static final String KEY_LOCKEDON = "lockedon";

    public static final DecimalFormatSymbols SYMBOLS_US = new DecimalFormatSymbols(Locale.US);
    public static final DecimalFormat FORMAT_DMG = new DecimalFormat("#.##", SYMBOLS_US);

    public static enum WeaponQuality {
        A_SIDE("aside", ChatFormatting.YELLOW),
        B_SIDE("bside", ChatFormatting.GOLD),
        LEGENDARY("legendary", ChatFormatting.RED),
        SPECIAL("special", ChatFormatting.AQUA),
        UTILITY("utility", ChatFormatting.GREEN),
        CORRUPTED("corrupted", ChatFormatting.LIGHT_PURPLE),
        SECRET("secret", ChatFormatting.DARK_RED),
        DEBUG("debug", ChatFormatting.GOLD);

        public final String key;
        public final ChatFormatting color;

        WeaponQuality(String key, ChatFormatting color) {
            this.key = key;
            this.color = color;
        }
    }

    /** {@code ItemGunBaseNT.GunState}: the forced-delay states of the state machine. */
    public static enum GunState {
        DRAWING,
        IDLE,
        COOLDOWN,
        RELOADING,
        JAMMED
    }

    /** The animation slots the original tracked per config; only the state transitions are kept. */
    public static enum GunAnimation {
        CYCLE,
        CYCLE_DRY,
        RELOAD,
        RELOAD_CYCLE,
        RELOAD_END,
        EQUIP,
        INSPECT,
        JAMMED,
        /** {@code XFactoryFolly.LAMBDA_TOGGLE_AIM}: the Folly's 100 tick spin-up state. */
        SPINUP
    }

    protected GunConfig[] configs;
    public WeaponQuality quality = WeaponQuality.A_SIDE;
    /** Subclasses with their own original quality line (the B92) disable the generic one. */
    protected boolean qualityTooltip = true;

    public ItemGunBase(Properties properties, GunConfig... configs) {
        super(properties.stacksTo(1));
        this.configs = configs;
        for (int i = 0; i < configs.length; i++) configs[i].index = i;
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        if (FMLEnvironment.dist == Dist.CLIENT) ClientItems1.attach(this, consumer);
    }

    /** The state machine writes to the stack every tick; that must not replay the equip animation. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    @Override
    public boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) {
        return oldStack.getItem() != newStack.getItem();
    }

    public GunConfig getConfig(ItemStack stack, int index) { return configs[index]; }
    public int getConfigCount() { return configs.length; }

    /* ---------------- state machine ---------------- */

    /** Server side inventory tick; the B92 calls this from its own {@code inventoryTick}. */
    public void tickGunState(ItemStack stack, ServerLevel level, Player player, boolean selected, int index) {
        GunConfig config = getConfig(stack, index);
        LambdaContext ctx = new LambdaContext(config, player, player.getInventory(), index);

        if (!selected) {
            GunState state = getState(stack, index);
            if (state != GunState.JAMMED) {
                setState(stack, index, GunState.DRAWING);
                setTimer(stack, index, config.getDrawDuration(stack));
            }
            setLastAnim(stack, index, GunAnimation.CYCLE);
            setIsAiming(stack, false);
            setReloadCancel(stack, false);
            if (config.getReceivers(stack).length > 0 && config.getReceivers(stack)[0].getLockon(stack)) {
                setIsLockedOn(stack, false);
                setLockonTarget(stack, -1);
            }
            return;
        }

        setAnimTimer(stack, index, getAnimTimer(stack, index) + 1);
        int timer = getTimer(stack, index);
        if (timer > 0) setTimer(stack, index, timer - 1);
        if (timer <= 1) {
            /* the B92 overrides the decider with the legacy charge loop */
            if (config.getDecider(stack) != null) config.getDecider(stack).accept(stack, ctx);
            else standardDecider(stack, ctx);
        }
    }

    /**
     * Port of {@code GunStateDecider.LAMBDA_STANDARD_DECIDER}, reduced to the transitions this port
     * can perform without animations: finish drawing, clear a jam, run a reload cycle and refire.
     */
    public void standardDecider(ItemStack stack, LambdaContext ctx) {
        int index = ctx.configIndex;
        GunState state = getState(stack, index);
        Receiver receiver = ctx.config.getReceivers(stack)[0];

        if (state == GunState.DRAWING || state == GunState.JAMMED) {
            setState(stack, index, GunState.IDLE);
            setTimer(stack, index, 0);
            return;
        }

        if (state == GunState.RELOADING) {
            IMagazine magazine = receiver.getMagazine(stack);
            magazine.reloadAction(stack, ctx.inventory);
            boolean cancel = getReloadCancel(stack);
            if (!cancel && magazine.canReload(stack, ctx.inventory)) {
                setState(stack, index, GunState.RELOADING);
                setTimer(stack, index, receiver.getReloadCycleDuration(stack));
                setLastAnim(stack, index, GunAnimation.RELOAD_CYCLE);
            } else {
                setState(stack, index, GunState.DRAWING);
                setTimer(stack, index, receiver.getReloadEndDuration(stack));
                setLastAnim(stack, index, GunAnimation.RELOAD_END);
                setReloadCancel(stack, false);
            }
            return;
        }

        if (state == GunState.COOLDOWN) {
            boolean refire = receiver.getRefireOnHold(stack) && getPrimary(stack, index) && getMode(stack, index) == 0;
            if (refire) {
                if (canFire(stack, ctx, receiver)) {
                    fireReceiver(stack, ctx, receiver);
                    setState(stack, index, GunState.COOLDOWN);
                    setTimer(stack, index, receiver.getDelayAfterFire(stack));
                } else if (receiver.getDoesDryFireAfterAuto(stack)) {
                    setLastAnim(stack, index, GunAnimation.CYCLE_DRY);
                    setState(stack, index, receiver.getRefireAfterDry(stack) ? GunState.COOLDOWN : GunState.DRAWING);
                    setTimer(stack, index, receiver.getDelayAfterDryFire(stack));
                } else {
                    setState(stack, index, GunState.IDLE);
                    setTimer(stack, index, 0);
                }
            } else {
                IMagazine magazine = receiver.getMagazine(stack);
                /* GunStateDecider.deciderStandardReload: only non-refiring guns auto-reload on empty. */
                if (receiver.getReloadOnEmpty(stack) && magazine.getAmount(stack, ctx.inventory) <= 0) {
                    setIsAiming(stack, false);
                    if (magazine.canReload(stack, ctx.inventory)) {
                        int loaded = magazine.getAmount(stack, ctx.inventory);
                        setAmountBeforeReload(stack, index, loaded);
                        setState(stack, index, GunState.RELOADING);
                        setTimer(stack, index, receiver.getReloadBeginDuration(stack)
                                + (loaded <= 0 ? receiver.getReloadPreDuration(stack) : 0));
                        setLastAnim(stack, index, GunAnimation.RELOAD);
                    } else {
                        setState(stack, index, GunState.IDLE);
                        setTimer(stack, index, 0);
                    }
                } else {
                    setState(stack, index, GunState.IDLE);
                    setTimer(stack, index, 0);
                }
            }
        }
    }

    /* ---------------- input path ---------------- */

    /**
     * Keybind-free use path: right click fires, sneaking right click reloads. The original got
     * these actions from {@code HbmKeybinds}; the keybind layer is not ported (see NOTES.md).
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof ItemGunBase gun)) return InteractionResultHolder.pass(stack);
        int index = 0;
        if (getState(stack, index) != GunState.IDLE) return InteractionResultHolder.pass(stack);
        Receiver receiver = gun.getConfig(stack, index).getReceivers(stack)[0];
        LambdaContext ctx = new LambdaContext(gun.getConfig(stack, index), player, player.getInventory(), index);

        if (player.isShiftKeyDown()) {
            if (level.isClientSide) return InteractionResultHolder.success(stack);
            if (receiver.getMagazine(stack).canReload(stack, player.getInventory())) {
                setAmountBeforeReload(stack, index, receiver.getMagazine(stack).getAmount(stack, player.getInventory()));
                setState(stack, index, GunState.RELOADING);
                setTimer(stack, index, receiver.getReloadBeginDuration(stack));
                setLastAnim(stack, index, GunAnimation.RELOAD);
            }
            return InteractionResultHolder.success(stack);
        }

        if (level.isClientSide) return InteractionResultHolder.success(stack);
        if (receiver.getLockon(stack)) RocketGuidance.acquire(stack, player, receiver);
        if (canFire(stack, ctx, receiver)) {
            fireReceiver(stack, ctx, receiver);
            if (receiver.getLockon(stack)) setIsLockedOn(stack, false);
            if (receiver.getFireSound(stack) != null) {
                /* 1.7.10 resource locations were case-insensitive; 1.20.1 rejects uppercase. */
                SoundEvent sound = SoundEvent.createVariableRangeEvent(
                        new ResourceLocation(receiver.getFireSound(stack).toLowerCase(Locale.ROOT)));
                level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS,
                        receiver.getFireVolume(stack), receiver.getFirePitch(stack));
            }
            setState(stack, index, GunState.COOLDOWN);
            setTimer(stack, index, receiver.getDelayAfterFire(stack));
        } else if (receiver.getDoesDryFire(stack)) {
            setLastAnim(stack, index, GunAnimation.CYCLE_DRY);
            setState(stack, index, receiver.getRefireAfterDry(stack) ? GunState.COOLDOWN : GunState.DRAWING);
            setTimer(stack, index, receiver.getDelayAfterDryFire(stack));
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remainingTicks) {
        setPrimary(stack, 0, false);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!(entity instanceof Player player) || level.isClientSide) return;
        for (int i = 0; i < configs.length; i++) tickGunState(stack, (ServerLevel) level, player, selected, i);
    }

    /* ---------------- fire path ---------------- */

    protected boolean canFire(ItemStack stack, LambdaContext ctx, Receiver receiver) {
        if (receiver.getLockonRequired(stack) && !getIsLockedOn(stack)) return false;
        if (receiver.getCanFire(stack) != null) return receiver.getCanFire(stack).apply(stack, ctx);
        IMagazine magazine = receiver.getMagazine(stack);
        return magazine.getAmount(stack, ctx.inventory) > 0;
    }

    public float computeSpread(ItemStack stack, GunConfig config, Receiver receiver, BulletConfig bullet, int index) {
        float wear = getWear(stack, index);
        float maxDurability = config.getDurability(stack);
        float wearPercent = maxDurability <= 0F ? 0F : wear / maxDurability;
        float wearSpread = wearPercent < 0.5F ? 0F : (wearPercent - 0.5F) * 2F * receiver.getDurabilitySpread(stack);
        float hipfire = getIsAiming(stack) ? 0F : receiver.getHipfireSpread(stack);
        return receiver.getInnateSpread(stack) + bullet.spread * receiver.getAmmoSpread(stack) + hipfire + wearSpread;
    }

    /** Fire path shared by the use() click and the auto-refire state. */
    protected int fireReceiver(ItemStack stack, LambdaContext ctx, Receiver receiver) {
        IMagazine magazine = receiver.getMagazine(stack);
        /* Magazines without a BulletConfig (chemthrower fuel, drill engine) implement their firing
         * entirely in the receiver's original onFire lambda. */
        if (magazine.getType(stack, ctx.inventory) == null && receiver.getOnFire(stack) != null) {
            int fired = 0;
            int rounds = Math.max(1, receiver.getRoundsPerCycle(stack));
            for (int i = 0; i < rounds; i++) {
                if (!canFire(stack, ctx, receiver)) break;
                receiver.getOnFire(stack).accept(stack, ctx);
                fired++;
            }
            return fired;
        }
        return fireConfigured(stack, ctx, 0, 0);
    }

    /**
     * Spawns the projectile group of one trigger pull. The original {@code Lego.doStandardFire}
     * rolled {@code projectilesMin..projectilesMax}, multiplied by the receiver's split factor,
     * spawned all of them and then consumed exactly one round and added wear once. The B92's
     * single-projectile path behaves identically with its 1..1 bullet config.
     *
     * <p>{@code roundsPerCycle} repeats that whole group, exactly like
     * {@code Lego.clickReceiver} called {@code onFire} once per round and checked the magazine
     * between rounds; the laser pistol's five-round burst uses it.</p>
     *
     * <p>{@code divergence} holds the extra per-projectile perturbation used by the B92's charge
     * mechanic (0.2 per additional beam, capped at 1 in {@code ItemGunB92}).</p>
     */
    public int fireConfigured(ItemStack stack, LambdaContext ctx, int receiverIndex, float... divergence) {
        GunConfig config = ctx.config;
        int index = ctx.configIndex;
        if (receiverIndex >= config.getReceivers(stack).length) return 0;
        Receiver receiver = config.getReceivers(stack)[receiverIndex];
        IMagazine magazine = receiver.getMagazine(stack);
        int fired = 0;
        /* Lego.clickReceiver fired roundsPerCycle rounds per trigger pull, each consuming one round. */
        int rounds = Math.max(1, receiver.getRoundsPerCycle(stack));
        for (int round = 0; round < rounds; round++) {
            BulletConfig bullet = magazine.getType(stack, ctx.inventory);
            if (bullet == null || magazine.getAmount(stack, ctx.inventory) <= 0) break;

            int shots = bullet.projectilesMin;
            if (bullet.projectilesMax > bullet.projectilesMin) {
                shots += ctx.entity.getRandom().nextInt(bullet.projectilesMax - bullet.projectilesMin + 1);
            }
            shots = Math.max(1, (int) (shots * receiver.getSplitProjectiles(stack)));
            float wearDamage = getWearDamageFactor(stack, config, index);
            int spawned = 0;
            for (int i = 0; i < shots; i++) {
                float damage = receiver.getBaseDamage(stack) * wearDamage * bullet.damageMult
                        * bullet.rollDamage(ctx.entity.getRandom());
                float spread = computeSpread(stack, config, receiver, bullet, index);
                float extra = divergence.length == 0 ? 0F : divergence[Math.min(i, divergence.length - 1)];
                if (!spawnProjectile(stack, ctx, bullet, damage, spread, extra)) break;
                spawned++;
            }
            if (spawned == 0) break;
            fired += spawned;
            magazine.useUpAmmo(stack, ctx.inventory, 1);
            if (!receiver.getIgnoresWear(stack)) {
                setWear(stack, index, Math.min(getWear(stack, index) + bullet.wear, config.getDurability(stack)));
            }
            if (receiver.getOnFire(stack) != null) receiver.getOnFire(stack).accept(stack, ctx);
        }
        return fired;
    }

    /** {@code Lego.getStandardWearDamage}: no penalty below 75% wear, then up to 0.5 at 100%. */
    public float getWearDamageFactor(ItemStack stack, GunConfig config, int index) {
        float maxDurability = config.getDurability(stack);
        if (maxDurability <= 0F) return 1F;
        float percent = getWear(stack, index) / maxDurability;
        if (percent < 0.75F) return 1F;
        return Math.max(0F, 1F - (percent - 0.75F) * 2F);
    }

    /** Implemented by the concrete gun; returns false when the projectile could not be created. */
    protected boolean spawnProjectile(ItemStack stack, LambdaContext ctx, BulletConfig bullet, float damage,
            float spread, float divergence) {
        return false;
    }

    /** Called after a concrete gun spawned a projectile (charge-thrower hook tracking). */
    protected void onProjectileSpawned(ItemStack stack, LambdaContext ctx, BulletConfig bullet, Entity projectile) { }

    /* ---------------- NBT accessors (original key names) ---------------- */

    public static boolean getIsDrawn(ItemStack stack) { return getValueBool(stack, KEY_DRAWN); }
    public static void setIsDrawn(ItemStack stack, boolean value) { setValueBool(stack, KEY_DRAWN, value); }
    public static int getTimer(ItemStack stack, int index) { return getValueInt(stack, KEY_TIMER + index); }
    public static void setTimer(ItemStack stack, int index, int value) { setValueInt(stack, KEY_TIMER + index, value); }
    public static GunState getState(ItemStack stack, int index) {
        int ordinal = getValueByte(stack, KEY_STATE + index);
        GunState[] values = GunState.values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : GunState.DRAWING;
    }
    public static void setState(ItemStack stack, int index, GunState value) { setValueByte(stack, KEY_STATE + index, (byte) value.ordinal()); }
    public static int getMode(ItemStack stack, int index) { return getValueInt(stack, KEY_MODE + index); }
    public static void setMode(ItemStack stack, int index, int value) { setValueInt(stack, KEY_MODE + index, value); }
    public static boolean getIsAiming(ItemStack stack) { return getValueBool(stack, KEY_AIMING); }
    public static void setIsAiming(ItemStack stack, boolean value) { setValueBool(stack, KEY_AIMING, value); }
    public static float getWear(ItemStack stack, int index) { return getValueFloat(stack, KEY_WEAR + index); }
    public static void setWear(ItemStack stack, int index, float value) { setValueFloat(stack, KEY_WEAR + index, value); }
    public static GunAnimation getLastAnim(ItemStack stack, int index) {
        int ordinal = getValueInt(stack, KEY_LASTANIM + index);
        GunAnimation[] values = GunAnimation.values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : GunAnimation.CYCLE;
    }
    public static void setLastAnim(ItemStack stack, int index, GunAnimation value) { setValueInt(stack, KEY_LASTANIM + index, value.ordinal()); }
    public static int getAnimTimer(ItemStack stack, int index) { return getValueInt(stack, KEY_ANIMTIMER + index); }
    public static void setAnimTimer(ItemStack stack, int index, int value) { setValueInt(stack, KEY_ANIMTIMER + index, value); }
    public static boolean getPrimary(ItemStack stack, int index) { return getValueBool(stack, KEY_PRIMARY + index); }
    public static void setPrimary(ItemStack stack, int index, boolean value) { setValueBool(stack, KEY_PRIMARY + index, value); }
    public static boolean getSecondary(ItemStack stack, int index) { return getValueBool(stack, KEY_SECONDARY + index); }
    public static void setSecondary(ItemStack stack, int index, boolean value) { setValueBool(stack, KEY_SECONDARY + index, value); }
    public static boolean getTertiary(ItemStack stack, int index) { return getValueBool(stack, KEY_TERTIARY + index); }
    public static void setTertiary(ItemStack stack, int index, boolean value) { setValueBool(stack, KEY_TERTIARY + index, value); }
    public static boolean getReloadKey(ItemStack stack, int index) { return getValueBool(stack, KEY_RELOAD + index); }
    public static void setReloadKey(ItemStack stack, int index, boolean value) { setValueBool(stack, KEY_RELOAD + index, value); }
    public static boolean getReloadCancel(ItemStack stack) { return getValueBool(stack, KEY_CANCELRELOAD); }
    public static void setReloadCancel(ItemStack stack, boolean value) { setValueBool(stack, KEY_CANCELRELOAD, value); }
    public static boolean getIsEquipped(ItemStack stack) { return getValueBool(stack, KEY_EQUIPPED); }
    public static void setIsEquipped(ItemStack stack, boolean value) { setValueBool(stack, KEY_EQUIPPED, value); }
    public static int getLockonTarget(ItemStack stack) { return getValueInt(stack, KEY_LOCKONTARGET); }
    public static void setLockonTarget(ItemStack stack, int value) { setValueInt(stack, KEY_LOCKONTARGET, value); }
    public static boolean getIsLockedOn(ItemStack stack) { return getValueBool(stack, KEY_LOCKEDON); }
    public static void setIsLockedOn(ItemStack stack, boolean value) { setValueBool(stack, KEY_LOCKEDON, value); }

    /** Original {@code MagazineBelt} bookkeeping used by the reload decider; kept as one int. */
    public static void setAmountBeforeReload(ItemStack stack, int index, int value) { setValueInt(stack, "reload_amount_" + index, value); }
    public static int getAmountBeforeReload(ItemStack stack, int index) { return getValueInt(stack, "reload_amount_" + index); }

    public static int getValueInt(ItemStack stack, String name) { return stack.getTag() == null ? 0 : stack.getTag().getInt(name); }
    public static void setValueInt(ItemStack stack, String name, int value) { stack.getOrCreateTag().putInt(name, value); }
    public static float getValueFloat(ItemStack stack, String name) { return stack.getTag() == null ? 0F : stack.getTag().getFloat(name); }
    public static void setValueFloat(ItemStack stack, String name, float value) { stack.getOrCreateTag().putFloat(name, value); }
    public static byte getValueByte(ItemStack stack, String name) { return stack.getTag() == null ? 0 : stack.getTag().getByte(name); }
    public static void setValueByte(ItemStack stack, String name, byte value) { stack.getOrCreateTag().putByte(name, value); }
    public static boolean getValueBool(ItemStack stack, String name) { return stack.getTag() != null && stack.getTag().getBoolean(name); }
    public static void setValueBool(ItemStack stack, String name, boolean value) { stack.getOrCreateTag().putBoolean(name, value); }

    /* ---------------- tooltip ---------------- */

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        for (int i = 0; i < configs.length; i++) {
            GunConfig config = getConfig(stack, i);
            for (Receiver receiver : config.getReceivers(stack)) {
                IMagazine magazine = receiver.getMagazine(stack);
                if (magazine == null || magazine.isInfinite(stack)) continue;
                BulletConfig bullet = magazine.getType(stack, null);
                tooltip.add(Component.translatable("gui.weapon.ammo").append(": " + magazine.getAmount(stack, null)
                        + " / " + magazine.getCapacity(stack)));
                float damage = receiver.getBaseDamage(stack);
                tooltip.add(Component.translatable("gui.weapon.baseDamage").append(": " + FORMAT_DMG.format(damage)));
                if (bullet != null) {
                    tooltip.add(Component.translatable("gui.weapon.damageWithAmmo").append(": ")
                            .append(FORMAT_DMG.format(damage * bullet.damageMult * bullet.dmgMin)
                                    + (bullet.dmgMax > bullet.dmgMin ? " - " + FORMAT_DMG.format(damage * bullet.damageMult * bullet.dmgMax) : "")));
                }
            }
            float maxDurability = config.getDurability(stack);
            if (maxDurability > 0F) {
                int condition = (int) Math.max(0F, Math.min(100F, (maxDurability - getWear(stack, i)) * 100F / maxDurability));
                tooltip.add(Component.translatable("gui.weapon.condition").append(": " + condition + "%"));
            }
            for (ItemStack upgrade : WeaponModManager.getUpgradeItems(stack, i)) {
                if (upgrade != null && !upgrade.isEmpty()) {
                    tooltip.add(upgrade.getHoverName().copy().withStyle(ChatFormatting.YELLOW));
                }
            }
        }
        if (qualityTooltip) tooltip.add(Component.translatable("gui.weapon.quality." + quality.key).withStyle(quality.color));
    }
    /** Extra context for the config lambdas, mirroring {@code ItemGunBaseNT.LambdaContext}. */
    public static class LambdaContext {
        public final GunConfig config;
        public final LivingEntity entity;
        public final Inventory inventory;
        public final int configIndex;

        public LambdaContext(GunConfig config, LivingEntity entity, Inventory inventory, int configIndex) {
            this.config = config;
            this.entity = entity;
            this.inventory = inventory;
            this.configIndex = configIndex;
        }

        public Player getPlayer() { return entity instanceof Player player ? player : null; }
    }
}
