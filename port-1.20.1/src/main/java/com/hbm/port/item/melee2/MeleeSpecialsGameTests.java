package com.hbm.port.item.melee2;

import com.hbm.port.HbmPort;
import com.hbm.port.pollution.Pollution2Registration;
import com.hbm.port.sound.HbmSounds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Game tests for the plain sword class weapons ({@code WeaponSpecial}, {@code RedstoneSword}, {@code BigSword}). */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class MeleeSpecialsGameTests {
    private static double attackDamage(Item item) {
        double total = 0D;
        for (AttributeModifier modifier : item.getDefaultAttributeModifiers(EquipmentSlot.MAINHAND)
                .get(Attributes.ATTACK_DAMAGE)) total += modifier.getAmount();
        return total;
    }

    @GameTest(template = "empty")
    public static void materialsAndDamageMatchTheOriginal(GameTestHelper helper) {
        // id, uses, attack damage modifier (original total minus 1), rarity
        Object[][] rows = {
                { "wood_gavel", 59, 3D, Rarity.COMMON }, { "lead_gavel", 750, 5D, Rarity.COMMON },
                { "ullapool_caber", 750, 5D, Rarity.UNCOMMON }, { "memespoon", 750, 5D, Rarity.COMMON },
                { "wrench_flipped", 0, 15D, Rarity.COMMON }, { "stopsign", 2000, 8D, Rarity.COMMON },
                { "sopsign", 2000, 8D, Rarity.COMMON }, { "chernobylsign", 2000, 8D, Rarity.COMMON },
                { "redstone_sword", 131, 4D, Rarity.COMMON }, { "big_sword", 1561, 6D, Rarity.COMMON } };
        for (Object[] row : rows) {
            Item item = MeleeSpecials.item((String) row[0]);
            if (item == null) { helper.fail("Missing " + row[0]); return; }
            ItemStack stack = new ItemStack(item);
            if (stack.getMaxStackSize() != 1 || item.getMaxDamage() != (int) row[1]
                    || Math.abs(attackDamage(item) - (double) row[2]) > 1.0E-6D || stack.getRarity() != row[3]) {
                helper.fail(row[0] + ": stack " + stack.getMaxStackSize() + ", uses " + item.getMaxDamage()
                        + ", damage " + attackDamage(item) + ", rarity " + stack.getRarity()); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void gavelsAndSignsHitLikeTheOriginal(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(2, 2, 2));
        HbmSounds.startRecording();
        try {
            ItemStack wood = new ItemStack(MeleeSpecials.item("wood_gavel"));
            wood.getItem().hurtEnemy(wood, pig, player);
            ItemStack lead = new ItemStack(MeleeSpecials.item("lead_gavel"));
            lead.getItem().hurtEnemy(lead, pig, player);
            ItemStack stop = new ItemStack(MeleeSpecials.item("stopsign"));
            stop.getItem().hurtEnemy(stop, pig, player);
            ItemStack chernobyl = new ItemStack(MeleeSpecials.item("chernobylsign"));
            chernobyl.getItem().hurtEnemy(chernobyl, pig, player);
            long whacks = HbmSounds.recorded().stream().filter(p -> p.key().equals("weapon.whack")).count();
            long stops = HbmSounds.recorded().stream().filter(p -> p.key().equals("weapon.stop")).count();
            if (whacks != 2 || stops != 1) { helper.fail("Sounds: whack " + whacks + ", stop " + stops); return; }
            if (wood.getDamageValue() + lead.getDamageValue() + stop.getDamageValue() != 0) {
                helper.fail("Hitting must not wear a WeaponSpecial"); return;
            }
        } finally {
            HbmSounds.stopRecording();
        }
        MobEffectInstance poison = pig.getEffect(Pollution2Registration.leadEffect());
        if (poison == null || poison.getAmplifier() != 4 || poison.getDuration() != 15 * 20) {
            helper.fail("Lead gavel did not apply lead V for 300 ticks: " + poison); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ullapoolCaberBlowsUpAndBreaksAlmostHalfWay(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        Pig pig = helper.spawn(EntityType.PIG, new BlockPos(2, 2, 2));
        ItemStack caber = new ItemStack(MeleeSpecials.item("ullapool_caber"));
        caber.getItem().hurtEnemy(caber, pig, player);
        if (caber.getDamageValue() != 505 && !caber.isEmpty()) { helper.fail("The caber wore " + caber.getDamageValue() + " instead of 505"); return; }
        if (pig.isAlive() && pig.getHealth() >= pig.getMaxHealth()) { helper.fail("The explosion did not touch the target"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void memespoonNeedsAFallToCrit(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        ItemStack spoon = new ItemStack(MeleeSpecials.item("memespoon"));
        Pig grounded = helper.spawn(EntityType.PIG, new BlockPos(1, 2, 1));
        player.fallDistance = 0F;
        spoon.getItem().hurtEnemy(spoon, grounded, player);
        if (grounded.getHealth() != grounded.getMaxHealth()) { helper.fail("A grounded hit must not crit"); return; }
        Pig falling = helper.spawn(EntityType.PIG, new BlockPos(1, 2, 3));
        player.fallDistance = 3F;
        spoon.getItem().hurtEnemy(spoon, falling, player);
        if (falling.isAlive()) { helper.fail("A fall of 3 blocks must deal 50 damage"); return; }
        Pig target = helper.spawn(EntityType.PIG, new BlockPos(5, 2, 1));
        Pig bystander = helper.spawn(EntityType.PIG, new BlockPos(5, 2, 4));
        player.fallDistance = 25F;
        spoon.getItem().hurtEnemy(spoon, target, player);
        if (target.isAlive() || bystander.isAlive()) { helper.fail("The 20 block fall must blast the target and the bystander"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void redstoneSwordPlacesWire(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        BlockPos floor = new BlockPos(2, 1, 2);
        helper.setBlock(floor, Blocks.STONE);
        ItemStack sword = new ItemStack(MeleeSpecials.item("redstone_sword"));
        BlockPos abs = helper.absolutePos(floor);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false);
        sword.getItem().useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, sword, hit));
        if (!helper.getLevel().getBlockState(abs.above()).is(Blocks.REDSTONE_WIRE)) { helper.fail("No redstone wire was placed"); return; }
        if (sword.getDamageValue() != 14) { helper.fail("The sword wore " + sword.getDamageValue() + " instead of 14"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipesExist(GameTestHelper helper) {
        for (String name : List.of("wood_gavel", "lead_gavel", "ullapool_caber", "memespoon", "wrench_flipped",
                "redstone_sword", "big_sword")) {
            if (helper.getLevel().getRecipeManager().byKey(new ResourceLocation(HbmPort.MOD_ID, name)).isEmpty()) {
                helper.fail("Missing recipe " + name); return;
            }
        }
        helper.succeed();
    }
}
