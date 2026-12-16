package com.hbm.port.item.loot2;

import com.hbm.port.radiation.EntityRadiation;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.FakePlayer;

/**
 * Port of {@code com.hbm.items.food.ItemEnergy}: the timed drink consumable behind the cola
 * bottles ({@code makeBottle}) and the energy cans ({@code makeCan}).
 *
 * <p>The original is not an {@code ItemFood}: it has no nutrition, uses the drink action for
 * 32 ticks, applies its potion effects and healing when finished, adds radiation through
 * {@code ContaminationUtil.contaminate(..., RAD_BYPASS, n)} (the port's direct
 * {@link EntityRadiation#incrementRadiation} call), and returns both the container item and the
 * cap (the original added the cap and container to the inventory; with a single item the
 * container replaces the emptied hand stack). Bottles require a {@code bottle_opener} anywhere
 * in the main inventory; cans do not. The potion-sickness gate and FakePlayer explosion mirror
 * the original branch; the port has no potion-sickness config (default off), and the FakePlayer
 * branch uses a vanilla TNT-interaction explosion.</p>
 */
public class DrinkItem extends Item {
    public record Effect(MobEffect effect, int duration, int amplifier) { }

    public record Spec(String id, String container, String cap, boolean requiresOpener, float heal,
                       float radiation, List<Effect> effects, List<String> tooltip) { }

    private static List<Effect> effects(Effect... effects) {
        return List.of(effects);
    }

    private static Effect effect(MobEffect effect, int seconds, int amplifier) {
        return new Effect(effect, seconds * 20, amplifier);
    }

    public static final Spec BOTTLE_NUKA = new Spec("bottle_nuka", "bottle_empty", "cap_nuka", true, 4F, 5F,
            effects(effect(MobEffects.MOVEMENT_SPEED, 30, 1), effect(MobEffects.DIG_SPEED, 30, 1)),
            List.of("Contains about 210 kcal and 1500 mSv."));
    public static final Spec BOTTLE_QUANTUM = new Spec("bottle_quantum", "bottle_empty", "cap_quantum", true, 10F, 15F,
            effects(effect(MobEffects.MOVEMENT_SPEED, 30, 1), effect(MobEffects.DAMAGE_RESISTANCE, 30, 2),
                    effect(MobEffects.DAMAGE_BOOST, 30, 1)),
            List.of("Comes with a colorful mix of over 70 isotopes!"));
    public static final Spec BOTTLE_SPARKLE = new Spec("bottle_sparkle", "bottle_empty", "cap_sparkle", true, 10F, 5F,
            effects(effect(MobEffects.MOVEMENT_SPEED, 120, 1), effect(MobEffects.DAMAGE_RESISTANCE, 120, 2),
                    effect(MobEffects.DAMAGE_BOOST, 120, 2), effect(MobEffects.DIG_SPEED, 120, 1)),
            List.of("The most delicious beverage in the wasteland!"));
    public static final Spec BOTTLE_RAD = new Spec("bottle_rad", "bottle_empty", "cap_rad", true, 10F, 15F,
            effects(effect(MobEffects.MOVEMENT_SPEED, 120, 1), effect(MobEffects.DAMAGE_RESISTANCE, 120, 2),
                    effect(MobEffects.FIRE_RESISTANCE, 120, 0), effect(MobEffects.DAMAGE_BOOST, 120, 4),
                    effect(MobEffects.DIG_SPEED, 120, 1)),
            List.of("Tastes like radish and radiation."));
    public static final Spec CAN_SMART = new Spec("can_smart", "can_empty", "ring_pull", false, 0F, 0F,
            effects(effect(MobEffects.MOVEMENT_SPEED, 30, 1), effect(MobEffects.DAMAGE_RESISTANCE, 30, 2),
                    effect(MobEffects.DAMAGE_BOOST, 30, 0)),
            List.of("Cheap and full of bubbles"));
    public static final Spec CAN_CREATURE = new Spec("can_creature", "can_empty", "ring_pull", false, 0F, 0F,
            effects(effect(MobEffects.MOVEMENT_SPEED, 30, 0), effect(MobEffects.DAMAGE_RESISTANCE, 30, 2),
                    effect(MobEffects.REGENERATION, 30, 1)),
            List.of("Basically gasoline in a tin can"));
    public static final Spec CAN_REDBOMB = new Spec("can_redbomb", "can_empty", "ring_pull", false, 0F, 0F,
            effects(effect(MobEffects.MOVEMENT_SPEED, 30, 0), effect(MobEffects.ABSORPTION, 30, 2),
                    effect(MobEffects.JUMP, 30, 1)),
            List.of("Liquefied explosives"));
    public static final Spec CAN_MRSUGAR = new Spec("can_mrsugar", "can_empty", "ring_pull", false, 0F, 0F,
            effects(effect(MobEffects.MOVEMENT_SPEED, 30, 0), effect(MobEffects.DIG_SPEED, 30, 1),
                    effect(MobEffects.JUMP, 30, 2)),
            List.of("An intellectual drink, for the chosen ones!"));
    public static final Spec CAN_OVERCHARGE = new Spec("can_overcharge", "can_empty", "ring_pull", false, 0F, 0F,
            effects(effect(MobEffects.MOVEMENT_SPEED, 30, 1), effect(MobEffects.DAMAGE_RESISTANCE, 30, 2),
                    effect(MobEffects.DAMAGE_BOOST, 30, 0)),
            List.of("Possible side effects include heart attacks, seizures or zombification"));
    public static final Spec CAN_LUNA = new Spec("can_luna", "can_empty", "ring_pull", false, 0F, 0F,
            effects(effect(MobEffects.MOVEMENT_SPEED, 30, 1), effect(MobEffects.DAMAGE_RESISTANCE, 30, 2),
                    effect(MobEffects.DAMAGE_BOOST, 30, 1), effect(MobEffects.REGENERATION, 30, 2)),
            List.of("Contains actual selenium and star metal. Tastes like night."));
    public static final Spec CAN_BEPIS = new Spec("can_bepis", "can_empty", "ring_pull", false, 0F, 0F,
            effects(effect(MobEffects.MOVEMENT_SPEED, 30, 3), effect(MobEffects.DAMAGE_RESISTANCE, 30, 3)),
            List.of("beppp"));
    public static final Spec CAN_BREEN = new Spec("can_breen", "can_empty", "ring_pull", false, 0F, 0F,
            effects(effect(MobEffects.CONFUSION, 30, 0)),
            List.of("Don't drink the water. They put something in it, to make you forget.",
                    "I don't even know how I got here."));

    private final Spec spec;

    public DrinkItem(Spec spec) {
        super(new Item.Properties());
        this.spec = spec;
    }

    public Spec spec() {
        return this.spec;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (this.spec.requiresOpener() && !hasOpener(player)) return InteractionResultHolder.pass(stack);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 32;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.DRINK;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(entity instanceof Player player)) return stack;
        boolean creative = player.getAbilities().instabuild;
        if (!creative) stack.shrink(1);
        if (level.isClientSide) return stack;

        if (player instanceof FakePlayer) {
            level.explode(player, player.getX(), player.getY() + player.getEyeHeight() / 2D, player.getZ(),
                    5F, true, Level.ExplosionInteraction.TNT);
            return stack;
        }

        if (this.spec.heal() > 0F) player.heal(this.spec.heal());
        for (Effect effect : this.spec.effects()) {
            player.addEffect(new MobEffectInstance(effect.effect(), effect.duration(), effect.amplifier()));
        }
        if (this.spec.radiation() > 0F) EntityRadiation.incrementRadiation(player, this.spec.radiation());

        if (!creative) {
            give(player, item(this.spec.cap()));
            Item container = item(this.spec.container());
            if (stack.isEmpty()) {
                return container == null ? stack : new ItemStack(container);
            }
            give(player, container);
        }
        return stack;
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return item(this.spec.container()) != null;
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        Item container = item(this.spec.container());
        return container == null ? ItemStack.EMPTY : new ItemStack(container);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        for (String line : this.spec.tooltip()) tooltip.add(Component.literal(line));
        if (this.spec.requiresOpener()) tooltip.add(Component.literal("[Requires bottle opener]"));
    }

    private static boolean hasOpener(Player player) {
        Item opener = item("bottle_opener");
        if (opener == null) return false;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.is(opener)) return true;
        }
        return false;
    }

    private static void give(Player player, Item item) {
        if (item == null) return;
        ItemStack stack = new ItemStack(item);
        if (!player.getInventory().add(stack)) player.drop(stack, false);
    }

    private static Item item(String path) {
        if (path == null) return null;
        Item item = BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", path));
        return item == null || item == net.minecraft.world.item.Items.AIR ? null : item;
    }
}
