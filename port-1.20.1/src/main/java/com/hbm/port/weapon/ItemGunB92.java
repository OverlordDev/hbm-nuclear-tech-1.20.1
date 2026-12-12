package com.hbm.port.weapon;

import java.util.List;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/**
 * Port of {@code com.hbm.items.weapon.GunB92} on top of the ported Sedna framework. The original
 * was a pre-Sedna "bow style" weapon, so its mechanics are reproduced verbatim rather than being
 * rewritten as a magazine gun:
 *
 * <ul>
 * <li>right click with charge and not sneaking starts a bow draw; releasing after at least ten
 * ticks fires one beam per stored charge;</li>
 * <li>right click with no charge, or while sneaking, starts the charge animation; the animation
 * runs 1..30 and adds one charge at tick 15, so one charge every 30 ticks;</li>
 * <li>the charge is kept in the original {@code energy} key and capped by the original
 * overcharge rule: an eleventh charge resets the gun to zero;</li>
 * <li>each beam deals the original {@code dmgMin = 16} .. {@code dmgMax = 28} and uses the
 * original 4.5 blocks/tick velocity with the original per-beam divergence.</li>
 * </ul>
 *
 * <p>The original eleventh-charge Fleija-50 blast and the beam impact Fleija-10 blast are omitted
 * because the nuclear explosion entities are not ported; see NOTES.md.</p>
 */
public class ItemGunB92 extends ItemGunBase {
    public static final String NBT_ANIMATION = "animation";
    public static final int MAX_CHARGE = 10;
    public static final int CHARGE_TICKS = 30;
    public static final int CHARGE_AT_TICK = 15;
    public static final int MIN_DRAW_TICKS = 10;
    public static final float DIVERGENCE_PER_BEAM = 0.2F;
    public static final float MAX_DIVERGENCE = 1.0F;
    public static final float ATTACK_DAMAGE = 3.5F;

    public ItemGunB92(Properties properties, GunConfig config) {
        super(properties.rarity(Rarity.UNCOMMON), config);
        this.quality = WeaponQuality.LEGENDARY;
        this.qualityTooltip = false;
    }

    public static IMagazine getMagazine(ItemStack stack) {
        return GunRegistration.B92_CONFIG.getReceivers(stack)[0].getMagazine(stack);
    }

    public static int getEnergy(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : Math.max(0, Math.min(MAX_CHARGE, tag.getInt(MagazineEnergy.NBT_ENERGY)));
    }

    public static void setEnergy(ItemStack stack, int value) {
        stack.getOrCreateTag().putInt(MagazineEnergy.NBT_ENERGY, Math.max(0, Math.min(MAX_CHARGE, value)));
    }

    public static int getAnim(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : tag.getInt(NBT_ANIMATION);
    }

    public static void setAnim(ItemStack stack, int value) {
        stack.getOrCreateTag().putInt(NBT_ANIMATION, Math.max(0, value));
    }

    @Override
    public int getUseDuration(ItemStack stack) { return 72000; }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.BOW; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int energy = getEnergy(stack);
        int anim = getAnim(stack);

        if (!player.isShiftKeyDown() && energy > 0) {
            if (anim == 0) player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }

        if (anim == 0) setAnim(stack, 1);
        return InteractionResultHolder.success(stack);
    }

    /** {@code onPlayerStoppedUsing}: at least ten ticks of draw, then one beam per charge. */
    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remainingTicks) {
        if (entity.isShiftKeyDown()) return;
        int draw = this.getUseDuration(stack) - remainingTicks;
        if (draw < MIN_DRAW_TICKS) return;
        if (level.isClientSide || !(entity instanceof Player player)) return;

        int power = getEnergy(stack);
        if (power <= 0) return;
        int fired = fireChargedBeams(stack, level, player, power);
        if (fired <= 0) return;

        playSound(level, player, "weapon.sparkshoot", 5.0F, 1.0F);
        setAnim(stack, 1);
        setEnergy(stack, 0);
        setPrimary(stack, 0, false);
    }

    /**
     * The original loop: {@code for(i = 0; i < getPower(stack); i++)} spawns one
     * {@code EntityB92Beam(world, player, 3.0F)} and perturbs it by
     * {@code rand.nextGaussian() * min(i * 0.2, 1)} on each axis for {@code i > 0}.
     */
    public int fireChargedBeams(ItemStack stack, Level level, Player player, int power) {
        GunConfig config = getConfig(stack, 0);
        Receiver receiver = config.getReceivers(stack)[0];
        BulletConfig bullet = receiver.getMagazine(stack).getType(stack, player.getInventory());
        if (bullet == null) return 0;
        int fired = 0;
        for (int i = 0; i < power; i++) {
            if (getEnergy(stack) <= 0) break;
            float damage = receiver.getBaseDamage(stack) * bullet.damageMult * bullet.rollDamage(player.getRandom());
            float spread = computeSpread(stack, config, receiver, bullet, 0);
            B92BeamEntity beam = new B92BeamEntity(level, player, bullet, damage, spread);
            float divergence = Math.min(i * DIVERGENCE_PER_BEAM, MAX_DIVERGENCE);
            if (divergence > 0F) {
                beam.push(player.getRandom().nextGaussian() * divergence,
                        player.getRandom().nextGaussian() * divergence,
                        player.getRandom().nextGaussian() * divergence);
            }
            level.addFreshEntity(beam);
            setEnergy(stack, getEnergy(stack) - 1);
            fired++;
        }
        if (fired > 0) setWear(stack, 0, Math.min(getWear(stack, 0) + bullet.wear * fired, config.getDurability(stack)));
        return fired;
    }

    @Override
    protected boolean spawnProjectile(ItemStack stack, LambdaContext ctx, BulletConfig bullet, float damage,
            float spread, float divergence) {
        if (!(ctx.entity instanceof Player player)) return false;
        B92BeamEntity beam = new B92BeamEntity(player.level(), player, bullet, damage, spread);
        if (divergence > 0F) beam.push(player.getRandom().nextGaussian() * divergence,
                player.getRandom().nextGaussian() * divergence,
                player.getRandom().nextGaussian() * divergence);
        player.level().addFreshEntity(beam);
        return true;
    }

    /** {@code onUpdate}: the original charge animation, including the overload reset. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        if (level.isClientSide || !(entity instanceof Player player)) return;

        int anim = getAnim(stack);
        if (anim <= 0) return;
        setAnim(stack, anim < CHARGE_TICKS ? anim + 1 : 0);
        if (anim != CHARGE_AT_TICK) return;

        playSound(level, player, "weapon.b92reload", 2.0F, 0.9F);
        int power = getEnergy(stack) + 1;
        if (power > MAX_CHARGE) {
            /* original: EntityNukeExplosionMK3.statFacFleija(world, x, y, z, 50); not ported */
            setEnergy(stack, 0);
        } else {
            setEnergy(stack, power);
        }
    }

    private static void playSound(Level level, Player player, String id, float volume, float pitch) {
        SoundEvent sound = SoundEvent.createVariableRangeEvent(new ResourceLocation("hbm", id));
        level.playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Stay away from me compootur!"));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("Projectiles explode on impact."));
        tooltip.add(Component.literal("Sneak while holding the right mouse button"));
        tooltip.add(Component.literal("to charge additional energy."));
        tooltip.add(Component.literal("The more energy is stored, the less accurate"));
        tooltip.add(Component.literal("the beams become."));
        tooltip.add(Component.literal("Only up to ten charges may be stored."));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("\"It's nerf or nothing!\""));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("Charge: " + getEnergy(stack) + " / " + MAX_CHARGE));
        tooltip.add(Component.literal("Damage: " + (int) GunRegistration.B92_BULLET.dmgMin + " - "
                + (int) GunRegistration.B92_BULLET.dmgMax));
        tooltip.add(Component.literal(""));
        tooltip.add(Component.literal("[LEGENDARY WEAPON]").withStyle(ChatFormatting.RED));
    }

    /** Original {@code getItemAttributeModifiers}: +3.5 attack damage. */
    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND) return super.getDefaultAttributeModifiers(slot);
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID, "Weapon modifier",
                ATTACK_DAMAGE, AttributeModifier.Operation.ADDITION));
        return builder.build();
    }

    @Override
    public int getEnchantmentValue() { return 1; }
}
