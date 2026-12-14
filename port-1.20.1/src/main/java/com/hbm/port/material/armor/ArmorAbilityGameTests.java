package com.hbm.port.material.armor;

import com.hbm.port.HbmPort;
import com.hbm.port.material.hazmat.HazmatProtection;
import com.hbm.port.material.hazmat.HazmatRegistration;
import java.util.List;
import java.util.Objects;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for the {@code ArmorFSB} / {@code ArmorFSBFueled} abilities of the eight ported sets.
 *
 * <p>Every value is compared against the configuration of the original
 * {@code ModItemsArmor}/{@code ModItems} registrations: PaA's missing helmet and haste, bismuth's
 * four effects and three dashes, the liquidator's three sound ids, the diesel suit's speed, jump,
 * reinforced chest and {@code 64_000/500/50/1} tank, and the empty configurations of security,
 * advanced alloy, robes, zirconium, steel, titanium and cobalt. The generic half of the system
 * (rad resistance shares, hard landing and step height) is driven through the explicit-descriptor
 * overloads, because none of the ported sets configures it and 1.20.1 forbids creating items once
 * the item registry is frozen.</p>
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ArmorAbilityGameTests {
    private static final EquipmentSlot[] SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    @GameTest(template = "empty")
    public static void abilityValuesMatchOriginal(GameTestHelper helper) {
        checkSet(helper, "paa", List.of(effect(MobEffects.DIG_SPEED, 20, 0)),
                0D, true, false, false, 0, 0, null, null, null);
        checkSet(helper, "security", List.of(), 0D, false, false, false, 0, 0, null, null, null);
        checkSet(helper, "bismuth", List.of(
                effect(MobEffects.JUMP, 20, 6), effect(MobEffects.MOVEMENT_SPEED, 20, 6),
                effect(MobEffects.REGENERATION, 20, 1), effect(MobEffects.NIGHT_VISION, 300, 0)),
                0D, false, false, false, 3, 0, null, null, null);
        checkSet(helper, "liquidator", List.of(), 0D, false, false, false, 0, 0,
                "hbm:step.metal", "hbm:step.iron_jump", "hbm:step.iron_land");
        checkSet(helper, "dieselsuit", List.of(
                effect(MobEffects.MOVEMENT_SPEED, 20, 2), effect(MobEffects.JUMP, 20, 2)),
                0D, false, false, true, 0, 0, null, null, null);
        for (String empty : new String[]{"alloy", "robes", "zirconium"}) {
            if (!ArmorSetRegistration.abilities(empty).isEmpty()) {
                helper.fail("The " + empty + " set invented a full-set bonus");
                return;
            }
        }
        for (String empty : new String[]{"steel", "titanium", "cobalt"}) {
            for (String piece : new String[]{"helmet", "plate", "legs", "boots"}) {
                Item item = item(empty + "_" + piece);
                if (item == null || !((HbmArmorItem) item).getAbilities().isEmpty()) {
                    helper.fail(empty + "_" + piece + " invented a full-set bonus");
                    return;
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fullSetDetectionNeedsEveryPiece(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        wearSet(player, "security_helmet", "security_plate", "security_legs", "security_boots");
        if (!ArmorAbilities.hasFullSet(player)) {
            helper.fail("A complete security set is not detected");
            return;
        }
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        if (ArmorAbilities.wornSet(player) != null) {
            helper.fail("Security without its helmet is still a full set");
            return;
        }
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(item("security_helmet")));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(item("steel_boots")));
        if (ArmorAbilities.wornSet(player) != null) {
            helper.fail("A security set with steel boots is still a full set");
            return;
        }

        player = helper.makeMockPlayer();
        wearSet(player, "paa_plate", "paa_legs", "paa_boots");
        ArmorAbilities paa = ArmorAbilities.wornSet(player);
        if (paa == null || paa != ArmorSetRegistration.abilities("paa")) {
            helper.fail("The three-piece PaA set is not detected as its own set");
            return;
        }
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(item("security_helmet")));
        if (ArmorAbilities.wornSet(player) != paa) {
            helper.fail("PaA stopped ignoring the helmet slot");
            return;
        }
        player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        if (ArmorAbilities.wornSet(player) != null) {
            helper.fail("PaA without its boots is still a full set");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bismuthEffectsApplied(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        wearSet(player, "bismuth_helmet", "bismuth_plate", "bismuth_legs", "bismuth_boots");
        ArmorAbilityHandler.applyAbilities(player);
        if (!hasEffect(player, MobEffects.JUMP, 6, 20) || !hasEffect(player, MobEffects.MOVEMENT_SPEED, 6, 20)
                || !hasEffect(player, MobEffects.REGENERATION, 1, 20)
                || !hasEffect(player, MobEffects.NIGHT_VISION, 0, 300)) {
            helper.fail("The bismuth full set does not apply its four original effects");
            return;
        }
        if (player.getActiveEffects().size() != 4) {
            helper.fail("The bismuth set applied " + player.getActiveEffects().size() + " effects instead of 4");
            return;
        }
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.removeAllEffects();
        ArmorAbilityHandler.applyAbilities(player);
        if (!player.getActiveEffects().isEmpty()) {
            helper.fail("A partial bismuth set still applies effects");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void paaHasteWithoutHelmet(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        wearSet(player, "paa_plate", "paa_legs", "paa_boots");
        ArmorAbilityHandler.applyAbilities(player);
        if (!hasEffect(player, MobEffects.DIG_SPEED, 0, 20) || player.getActiveEffects().size() != 1) {
            helper.fail("The PaA set does not apply exactly its original haste");
            return;
        }
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(item("security_helmet")));
        player.removeAllEffects();
        ArmorAbilityHandler.applyAbilities(player);
        if (!hasEffect(player, MobEffects.DIG_SPEED, 0, 20)) {
            helper.fail("A foreign helmet turned the PaA haste off");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dieselFuelTankAndGating(GameTestHelper helper) {
        ItemStack helmet = new ItemStack(item("dieselsuit_helmet"));
        if (!(helmet.getItem() instanceof FueledArmorItem fueled)) {
            helper.fail("The diesel helmet is not a fueled armor piece");
            return;
        }
        int fuel = fueled.getFuel(helmet);
        if (fuel != 64_000 || !helmet.hasTag() || fueled.getMaxFuel() != 64_000) {
            helper.fail("A fresh diesel piece holds " + fuel + "/" + fueled.getMaxFuel()
                    + " fuel (tag " + helmet.getTag() + ") instead of a full 64000 tank");
            return;
        }
        if (fueled.getFillRate() != 500 || fueled.getConsumption() != 50 || fueled.getDrain() != 1) {
            helper.fail("The diesel tank lost its 500/50/1 fuel speeds");
            return;
        }
        fueled.setFuel(helmet, 63_000);
        if (fueled.tryFill(helmet, 1_000) != 500 || fueled.getFuel(helmet) != 63_500) {
            helper.fail("A fill did not move exactly one fill rate step");
            return;
        }
        fueled.setFuel(helmet, 32_000);
        if (fueled.getBarWidth(helmet) != 7 || !fueled.isBarVisible(helmet)) {
            helper.fail("The fuel bar does not follow the tank");
            return;
        }

        Player player = helper.makeMockPlayer();
        wearSet(player, "dieselsuit_helmet", "dieselsuit_plate", "dieselsuit_legs", "dieselsuit_boots");
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            ((FueledArmorItem) stack.getItem()).setFuel(stack, 10);
        }
        if (!ArmorAbilities.hasFullSet(player)) {
            helper.fail("A fueled diesel set is not detected");
            return;
        }
        ArmorAbilityHandler.drainWornFuel(player);
        for (EquipmentSlot slot : SLOTS) {
            ItemStack stack = player.getItemBySlot(slot);
            if (((FueledArmorItem) stack.getItem()).getFuel(stack) != 9) {
                helper.fail("The diesel drain is not one unit per worn piece");
                return;
            }
        }
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        ((FueledArmorItem) chest.getItem()).setFuel(chest, 0);
        if (ArmorAbilities.wornSet(player) != null) {
            helper.fail("An empty diesel chest still completes the set");
            return;
        }
        player.removeAllEffects();
        ArmorAbilityHandler.applyAbilities(player);
        if (!player.getActiveEffects().isEmpty()) {
            helper.fail("An empty diesel tank still applies the suit effects");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radiationResistanceMatchesOriginal(GameTestHelper helper) {
        for (String set : new String[]{"paa", "security", "bismuth", "liquidator", "dieselsuit",
                "alloy", "robes", "zirconium"}) {
            if (ArmorSetRegistration.abilities(set).radiationResistance() != 0D) {
                helper.fail("The " + set + " set invented a rad resistance");
                return;
            }
        }
        for (Item item : ArmorSetRegistration.creativeItems()) {
            if (HazmatRegistration.getRadiationResistance(new ItemStack(item)) != 0D) {
                helper.fail(item + " carries radiation resistance");
                return;
            }
        }
        Player player = helper.makeMockPlayer();
        wearSet(player, "bismuth_helmet", "bismuth_plate", "bismuth_legs", "bismuth_boots");
        if (HazmatProtection.getRadiationResistance(player) != 0D) {
            helper.fail("A bismuth set protects against radiation");
            return;
        }

        ArmorAbilities resisted = ArmorAbilities.builder().setRadResist(2D).build();
        double total = 0D;
        for (ArmorItem.Type type : ArmorItem.Type.values()) {
            double share = resisted.resistanceFor(type);
            total += share;
        }
        if (Math.abs(total - 2D) > 1E-9 || Math.abs(resisted.resistanceFor(ArmorItem.Type.HELMET) - 0.4D) > 1E-9) {
            helper.fail("The slot shares of a rad resistance of 2 total " + total);
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hardLandingAndStepSize(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        ArmorAbilities landing = ArmorAbilities.builder().setHasHardLanding(true).setStepSize(1).build();
        ArmorAbilityHandler.applyAbilities(player, landing);
        if (player.maxUpStep() != 1F + 0.003F) {
            helper.fail("The step size of the set is " + player.maxUpStep() + " instead of 1.003");
            return;
        }

        ServerLevel level = helper.getLevel();
        Zombie near = zombie(level, player.getX() + 2D, player.getY(), player.getZ());
        Zombie far = zombie(level, player.getX() + 5D, player.getY(), player.getZ());
        ItemEntity item = new ItemEntity(level, player.getX() + 1D, player.getY(), player.getZ(),
                new ItemStack(Items.STICK));
        item.setDeltaMovement(Vec3.ZERO);
        level.addFreshEntity(item);

        player.fallDistance = 12F;
        ArmorAbilityHandler.applyHardLanding(player, landing);
        if (Math.abs(near.getHealth() - 10F) > 1E-4F) {
            helper.fail("The hard landing dealt " + (20F - near.getHealth()) + " instead of 10 damage");
            return;
        }
        if (near.getDeltaMovement().lengthSqr() == 0D) {
            helper.fail("The hard landing did not shove the nearby entity");
            return;
        }
        if (far.getHealth() != 20F || far.getDeltaMovement().lengthSqr() != 0D) {
            helper.fail("The hard landing reached past three blocks");
            return;
        }
        if (item.isRemoved() || item.getDeltaMovement().lengthSqr() != 0D) {
            helper.fail("The hard landing shoved an item entity");
            return;
        }

        near.setHealth(20F);
        player.fallDistance = 10F;
        ArmorAbilityHandler.applyHardLanding(player, landing);
        if (near.getHealth() != 20F) {
            helper.fail("A ten block fall triggered the hard landing");
            return;
        }

        ArmorAbilityHandler.applyAbilities(player);
        if (player.maxUpStep() != 0.6F) {
            helper.fail("The step height was not restored to 0.6");
            return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void emptySetStillDetectedWithoutBonus(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        wearSet(player, "steel_helmet", "steel_plate", "steel_legs", "steel_boots");
        ArmorAbilities steel = ArmorAbilities.wornSet(player);
        if (steel == null || !steel.isEmpty()) {
            helper.fail("A steel full set is not detected as an ability-less set");
            return;
        }
        ArmorAbilityHandler.applyAbilities(player);
        if (!player.getActiveEffects().isEmpty()) {
            helper.fail("The steel set applies an effect");
            return;
        }
        helper.succeed();
    }

    private record ExpectedEffect(MobEffect effect, int duration, int amplifier) { }

    private static ExpectedEffect effect(MobEffect effect, int duration, int amplifier) {
        return new ExpectedEffect(effect, duration, amplifier);
    }

    private static void checkSet(GameTestHelper helper, String set, List<ExpectedEffect> effects,
            double radResist, boolean noHelmet, boolean hardLanding, boolean reinforcedChest, int dashCount,
            int stepSize, String step, String jump, String fall) {
        ArmorAbilities abilities = ArmorSetRegistration.abilities(set);
        if (abilities == null) {
            helper.fail("Missing ability configuration for " + set);
            return;
        }
        if (abilities.effects().size() != effects.size()) {
            helper.fail("The " + set + " set has " + abilities.effects().size() + " effects instead of "
                    + effects.size());
            return;
        }
        for (int i = 0; i < effects.size(); i++) {
            ArmorAbilities.Effect actual = abilities.effects().get(i);
            ExpectedEffect expected = effects.get(i);
            if (actual.effect() != expected.effect || actual.duration() != expected.duration
                    || actual.amplifier() != expected.amplifier) {
                helper.fail("Effect " + i + " of the " + set + " set does not match the original");
                return;
            }
        }
        if (abilities.radiationResistance() != radResist || abilities.noHelmet() != noHelmet
                || abilities.hardLanding() != hardLanding || abilities.reinforcedChest() != reinforcedChest
                || abilities.dashCount() != dashCount || abilities.stepSize() != stepSize
                || !Objects.equals(abilities.stepSound(), step)
                || !Objects.equals(abilities.jumpSound(), jump)
                || !Objects.equals(abilities.fallSound(), fall)
                || !abilities.hazardClasses().isEmpty()) {
            helper.fail("A non-effect ability field of the " + set + " set does not match the original");
        }
    }

    private static boolean hasEffect(Player player, MobEffect effect, int amplifier, int duration) {
        MobEffectInstance instance = player.getEffect(effect);
        return instance != null && instance.getAmplifier() == amplifier && instance.getDuration() == duration;
    }

    private static void wearSet(Player player, String... names) {
        for (String name : names) {
            ArmorItem armor = (ArmorItem) item(name);
            player.setItemSlot(armor.getEquipmentSlot(), new ItemStack(armor));
        }
    }

    private static Item item(String name) {
        Item item = ArmorSetRegistration.item(name);
        return item != null ? item : ArmorRegistration.item(name);
    }

    private static Zombie zombie(ServerLevel level, double x, double y, double z) {
        Zombie zombie = Objects.requireNonNull(EntityType.ZOMBIE.create(level), "zombie");
        zombie.moveTo(x, y, z);
        level.addFreshEntity(zombie);
        return zombie;
    }
}
