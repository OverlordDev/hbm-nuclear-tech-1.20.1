package com.hbm.port.item.armormods2;

import com.google.common.collect.Multimap;
import com.hbm.port.HbmPort;
import com.hbm.port.armor.ArmorModHandler;
import com.hbm.port.armor.ArmorModItem;
import com.hbm.port.radiation.EntityRadiation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Game tests for the second armor mod slice: values and behaviors of the original ItemMod* classes. */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ArmorMods2GameTests {
    private static ArmorModItem mod(String id) {
        return (ArmorModItem) ArmorMods2.item(id);
    }

    @GameTest(template = "empty")
    public static void modsAreRegisteredInTheirOriginalSlots(GameTestHelper helper) {
        Object[][] rows = {
                { "bathwater", ArmorModHandler.extra, 1111 }, { "bathwater_mk2", ArmorModHandler.extra, 1111 },
                { "heart_container", ArmorModHandler.extra, 100 }, { "heart_booster", ArmorModHandler.extra, 100 },
                { "heart_fab", ArmorModHandler.extra, 100 }, { "black_diamond", ArmorModHandler.extra, 100 },
                { "morning_glory", ArmorModHandler.extra, 1111 }, { "quartz_plutonium", ArmorModHandler.extra, 1111 },
                { "spider_milk", ArmorModHandler.extra, 1111 }, { "ink", ArmorModHandler.extra, 1111 },
                { "pads_rubber", ArmorModHandler.boots_only, 1 }, { "pads_slime", ArmorModHandler.boots_only, 1 },
                { "pads_static", ArmorModHandler.boots_only, 1 },
                { "horseshoe_magnet", ArmorModHandler.extra, 1111 }, { "industrial_magnet", ArmorModHandler.extra, 1111 },
                { "lodestone", ArmorModHandler.extra, 1111 },
                { "meteor_charm", ArmorModHandler.helmet_only, 1100 }, { "protection_charm", ArmorModHandler.helmet_only, 1100 },
                { "medal_liquidator", ArmorModHandler.plate_only, 1100 },
                { "servo_set", ArmorModHandler.servos, 110 }, { "servo_set_desh", ArmorModHandler.servos, 110 } };
        for (Object[] row : rows) {
            ArmorModItem item = mod((String) row[0]);
            if (item == null) { helper.fail("Missing armor mod " + row[0]); return; }
            if (item.type != (int) row[1]) { helper.fail(row[0] + " has slot " + item.type); return; }
            // helmet, chestplate, leggings, boots as the digits of a number
            int mask = (item.helmet ? 1000 : 0) + (item.chestplate ? 100 : 0) + (item.leggings ? 10 : 0) + (item.boots ? 1 : 0);
            int expected = (int) row[2];
            boolean all = expected == 1111;
            if (mask != expected && !(all && mask == 1111)) {
                helper.fail(row[0] + " applies to " + mask + ", expected " + expected); return;
            }
            if (new ItemStack(item).getMaxStackSize() != 1) { helper.fail(row[0] + " stacks"); return; }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void healthAndServoModifiersMatchTheOriginal(GameTestHelper helper) {
        ItemStack chest = new ItemStack(Items.IRON_CHESTPLATE);
        ItemStack legs = new ItemStack(Items.IRON_LEGGINGS);
        Object[][] health = { { "heart_container", 20D }, { "heart_booster", 40D }, { "heart_fab", 60D }, { "black_diamond", 40D } };
        for (Object[] row : health) {
            Multimap<String, AttributeModifier> mods = mod((String) row[0]).getModifiers(chest);
            var list = mods.get(Attributes.MAX_HEALTH.getDescriptionId());
            if (list.size() != 1 || list.iterator().next().getAmount() != (double) row[1]
                    || list.iterator().next().getOperation() != AttributeModifier.Operation.ADDITION) {
                helper.fail(row[0] + " health modifier is wrong: " + list); return;
            }
        }
        double[][] servo = { { 0.5D, 0.25D }, { 1.5D, 0.5D } };
        String[] ids = { "servo_set", "servo_set_desh" };
        for (int i = 0; i < 2; i++) {
            var attack = mod(ids[i]).getModifiers(chest).get(Attributes.ATTACK_DAMAGE.getDescriptionId());
            var speed = mod(ids[i]).getModifiers(legs).get(Attributes.MOVEMENT_SPEED.getDescriptionId());
            if (attack.size() != 1 || attack.iterator().next().getAmount() != servo[i][0]
                    || attack.iterator().next().getOperation() != AttributeModifier.Operation.MULTIPLY_TOTAL
                    || speed.size() != 1 || speed.iterator().next().getAmount() != servo[i][1]) {
                helper.fail(ids[i] + " servo modifiers are wrong"); return;
            }
        }
        Zombie wearer = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        mod("servo_set").modUpdate(wearer, chest);
        mod("servo_set_desh").modUpdate(wearer, legs);
        MobEffectInstance haste = wearer.getEffect(MobEffects.DIG_SPEED);
        MobEffectInstance jump = wearer.getEffect(MobEffects.JUMP);
        if (haste == null || haste.getAmplifier() != 0 || jump == null || jump.getAmplifier() != 2) {
            helper.fail("Servo effects are wrong: haste " + haste + ", jump " + jump); return;
        }
        helper.succeed();
    }

    private static DamageSource broadcast(GameTestHelper helper) {
        return new DamageSource(helper.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(HbmPort.MOD_ID, "broadcast"))));
    }

    @GameTest(template = "empty")
    public static void damageModsChangeTheDamage(GameTestHelper helper) {
        Zombie wearer = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 2, 1));
        net.minecraft.world.entity.animal.Pig attacker = helper.spawn(EntityType.PIG, new BlockPos(2, 2, 1));
        ItemStack armor = new ItemStack(Items.IRON_CHESTPLATE);
        // Pads: fall damage only.
        LivingHurtEvent fall = new LivingHurtEvent(wearer, helper.getLevel().damageSources().fall(), 10F);
        mod("pads_slime").modDamage(fall, armor);
        LivingHurtEvent cactus = new LivingHurtEvent(wearer, helper.getLevel().damageSources().cactus(), 10F);
        mod("pads_slime").modDamage(cactus, armor);
        if (fall.getAmount() != 2.5F || cactus.getAmount() != 10F) {
            helper.fail("Slime pads: fall " + fall.getAmount() + ", cactus " + cactus.getAmount()); return;
        }
        // Charms: broadcaster damage.
        LivingHurtEvent half = new LivingHurtEvent(wearer, broadcast(helper), 8F);
        mod("protection_charm").modDamage(half, armor);
        LivingHurtEvent none = new LivingHurtEvent(wearer, broadcast(helper), 8F);
        mod("meteor_charm").modDamage(none, armor);
        LivingHurtEvent other = new LivingHurtEvent(wearer, helper.getLevel().damageSources().cactus(), 8F);
        mod("meteor_charm").modDamage(other, armor);
        if (half.getAmount() != 4F || none.getAmount() != 0F || other.getAmount() != 8F) {
            helper.fail("Charms: " + half.getAmount() + "/" + none.getAmount() + "/" + other.getAmount()); return;
        }
        // Bathwater: the attacker is poisoned or withered for ten seconds.
        LivingHurtEvent hit = new LivingHurtEvent(wearer, helper.getLevel().damageSources().mobAttack(attacker), 2F);
        mod("bathwater").modDamage(hit, armor);
        MobEffectInstance poison = attacker.getEffect(MobEffects.POISON);
        if (poison == null || poison.getAmplifier() != 2 || poison.getDuration() != 200) {
            helper.fail("Bathwater did not apply poison III for 200 ticks: " + poison); return;
        }
        mod("bathwater_mk2").modDamage(hit, armor);
        MobEffectInstance wither = attacker.getEffect(MobEffects.WITHER);
        if (wither == null || wither.getAmplifier() != 4) { helper.fail("Bathwater MK2 did not wither: " + wither); return; }
        // Quartz: -10 rad per hit; medal: -0.5 rad per tick.
        EntityRadiation.setRadiation(wearer, 100F);
        mod("quartz_plutonium").modDamage(hit, armor);
        if (Math.abs(EntityRadiation.getRadiation(wearer) - 90F) > 0.01F) { helper.fail("Quartz rad " + EntityRadiation.getRadiation(wearer)); return; }
        mod("medal_liquidator").modUpdate(wearer, armor);
        if (Math.abs(EntityRadiation.getRadiation(wearer) - 89.5F) > 0.01F) { helper.fail("Medal rad " + EntityRadiation.getRadiation(wearer)); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void updateModsActOnTheWearer(GameTestHelper helper) {
        net.minecraft.world.entity.animal.Pig wearer = helper.spawn(EntityType.PIG, new BlockPos(1, 2, 1));
        ItemStack armor = new ItemStack(Items.IRON_CHESTPLATE);
        wearer.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 0));
        mod("morning_glory").modUpdate(wearer, armor);
        if (wearer.hasEffect(MobEffects.WITHER)) { helper.fail("Morning glory kept the wither effect"); return; }
        wearer.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 0));
        wearer.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0));
        mod("spider_milk").modUpdate(wearer, armor);
        if (wearer.hasEffect(MobEffects.POISON) || !wearer.hasEffect(MobEffects.MOVEMENT_SPEED)) {
            helper.fail("Spider milk must remove bad effects only"); return;
        }
        ItemEntity drop = new ItemEntity(helper.getLevel(), wearer.getX() + 4D, wearer.getY(), wearer.getZ(), new ItemStack(Items.STICK));
        drop.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        helper.getLevel().addFreshEntity(drop);
        mod("horseshoe_magnet").modUpdate(wearer, armor);
        if (drop.getDeltaMovement().x >= 0D) { helper.fail("The magnet did not pull the item toward the wearer: " + drop.getDeltaMovement()); return; }
        ItemEntity far = new ItemEntity(helper.getLevel(), wearer.getX() + 7D, wearer.getY(), wearer.getZ(), new ItemStack(Items.STICK));
        far.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
        helper.getLevel().addFreshEntity(far);
        mod("lodestone").modUpdate(wearer, armor);
        if (far.getDeltaMovement().x != 0D) { helper.fail("The lodestone range is 5, an item 7 blocks away moved"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipesExist(GameTestHelper helper) {
        String[] names = { "servo_set", "servo_set_desh", "pads_rubber", "pads_slime", "pads_static", "horseshoe_magnet",
                "industrial_magnet", "heart_container", "heart_booster", "heart_fab", "ink", "bathwater_mk2",
                "medal_liquidator", "black_diamond", "protection_charm", "meteor_charm" };
        for (String name : names) {
            if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, name)).isEmpty()) {
                helper.fail("Missing recipe " + name); return;
            }
        }
        helper.succeed();
    }
}
