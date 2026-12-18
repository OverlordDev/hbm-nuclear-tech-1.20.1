package com.hbm.port.entity.glyphid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import com.hbm.port.HbmPort;

/**
 * Contract tests for the glyphid stage: registration ids, the original stat table, hitboxes and
 * scales, the digging reach values, melee and ranged damage, the scout and infected on-hit
 * effects, the behemoth breath and death mist, the acid damage types, the meat drop counts, the
 * armour plate threshold, NBT persistence, the waypoint task hand-out, the spawn rules and the
 * despawn rule.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class GlyphidGameTests {
    private static final float EPSILON = 1.0E-4F;
    private static final BlockPos POS = new BlockPos(2, 2, 2);

    /** type, id, width, height, scale, health, speed, damage, digSize, digResistance. */
    private record Expect(EntityType<? extends EntityGlyphid> type, String id, float width, float height,
                          double scale, double health, double speed, double damage, int digSize,
                          int digResistance) { }

    private static final Expect[] TABLE = {
            new Expect(GlyphidRegistration.GLYPHID.get(), "entity_glyphid", 1.75F, 1.0F, 1.0D, 20D, 1.0D, 2D, 1, 100),
            new Expect(GlyphidRegistration.GLYPHID_SCOUT.get(), "entity_glyphid_scout", 1.25F, 0.75F, 0.75D, 20D, 1.5D, 5D, 1, 75),
            new Expect(GlyphidRegistration.GLYPHID_BRAWLER.get(), "entity_glyphid_brawler", 2F, 1.125F, 1.25D, 35D, 1.0D, 10D, 1, 125),
            new Expect(GlyphidRegistration.GLYPHID_BOMBARDIER.get(), "entity_glyphid_bombardier", 1.75F, 1.0F, 1.0D, 15D, 1.0D, 2D, 1, 100),
            new Expect(GlyphidRegistration.GLYPHID_DIGGER.get(), "entity_glyphid_digger", 1.75F, 1.0F, 1.3D, 50D, 1.0D, 10D, 1, 130),
            new Expect(GlyphidRegistration.GLYPHID_BEHEMOTH.get(), "entity_glyphid_behemoth", 2.5F, 1.5F, 1.5D, 125D, 0.8D, 25D, 2, 150)};

    @GameTest(template = "empty")
    public static void typesAreRegisteredWithTheOriginalIds(GameTestHelper helper) {
        for (Expect expect : TABLE) {
            ResourceLocation id = new ResourceLocation(HbmPort.MOD_ID, expect.id());
            if (BuiltInRegistries.ENTITY_TYPE.get(id) != expect.type()) {
                helper.fail("Glyphid type is not registered under " + id); return;
            }
            if (expect.type().getCategory() != net.minecraft.world.entity.MobCategory.MONSTER) {
                helper.fail(expect.id() + " is not a monster"); return;
            }
        }
        for (String id : new String[] {"entity_waypoint", "entity_acid_bomb", "entity_chemthrower_splash", "entity_mist"}) {
            if (BuiltInRegistries.ENTITY_TYPE.getOptional(new ResourceLocation(HbmPort.MOD_ID, id)).isEmpty()) {
                helper.fail("Auxiliary glyphid entity type is missing: " + id); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void spawnEggsAndEggItemAreRegistered(GameTestHelper helper) {
        for (Expect expect : TABLE) {
            String eggId = expect.id().replace("entity_", "") + "_spawn_egg";
            Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, eggId));
            if (!(item instanceof SpawnEggItem egg)) {
                helper.fail("Spawn egg is missing or not a SpawnEggItem: " + eggId); return;
            }
            if (!egg.spawnsEntity(new CompoundTag(), expect.type())) {
                helper.fail(eggId + " does not spawn " + expect.id()); return;
            }
        }
        Item eggItem = BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, "egg_glyphid"));
        if (eggItem == Items.AIR || eggItem instanceof SpawnEggItem) {
            helper.fail("egg_glyphid must be the original plain item"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void spawnEggSpawnsTheMob(GameTestHelper helper) {
        Item item = GlyphidRegistration.GLYPHID_SPAWN_EGG.get();
        BlockPos floor = helper.absolutePos(new BlockPos(2, 1, 2));
        var player = helper.makeMockSurvivalPlayer();
        ItemStack stack = new ItemStack(item);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(floor), Direction.UP, floor, false);
        item.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));

        AABB area = new AABB(floor).inflate(3D);
        if (helper.getLevel().getEntitiesOfClass(EntityGlyphid.class, area).isEmpty()) {
            helper.fail("The glyphid spawn egg did not spawn a glyphid"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void attributesMatchTheOriginalStatTable(GameTestHelper helper) {
        for (Expect expect : TABLE) {
            EntityGlyphid mob = spawn(helper, expect.type());
            if (mob == null) { helper.fail("Could not create " + expect.id()); return; }
            if (Math.abs(mob.getMaxHealth() - expect.health()) > EPSILON) {
                helper.fail(expect.id() + " health is " + mob.getMaxHealth()); return;
            }
            if (Math.abs(mob.getAttributeValue(Attributes.MOVEMENT_SPEED) - expect.speed() * GlyphidStats.MOVEMENT_SCALE) > EPSILON) {
                helper.fail(expect.id() + " speed is " + mob.getAttributeValue(Attributes.MOVEMENT_SPEED)); return;
            }
            if (Math.abs(mob.getAttributeValue(Attributes.ATTACK_DAMAGE) - expect.damage()) > EPSILON) {
                helper.fail(expect.id() + " attack damage is " + mob.getAttributeValue(Attributes.ATTACK_DAMAGE)); return;
            }
            if (mob.getExperienceReward() != 5) { helper.fail(expect.id() + " xp reward is " + mob.getExperienceReward()); return; }
            if (mob.getMobType() != net.minecraft.world.entity.MobType.ARTHROPOD) {
                helper.fail(expect.id() + " is not an arthropod"); return;
            }
            if (mob.getHealth() != mob.getMaxHealth()) { helper.fail(expect.id() + " did not spawn at full health"); return; }
            mob.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hitboxesScalesAndDigValuesMatch(GameTestHelper helper) {
        for (Expect expect : TABLE) {
            EntityGlyphid mob = spawn(helper, expect.type());
            if (mob == null) { helper.fail("Could not create " + expect.id()); return; }
            if (Math.abs(mob.getBbWidth() - expect.width()) > EPSILON
                    || Math.abs(mob.getBbHeight() - expect.height()) > EPSILON) {
                helper.fail(expect.id() + " hitbox is " + mob.getBbWidth() + " x " + mob.getBbHeight()); return;
            }
            if (Math.abs(mob.getGlyphidScale() - expect.scale()) > 1.0E-9D) {
                helper.fail(expect.id() + " scale is " + mob.getGlyphidScale()); return;
            }
            if (mob.blastSize != expect.digSize() || mob.blastResToDig != expect.digResistance()) {
                helper.fail(expect.id() + " dig values are " + mob.blastSize + " / " + mob.blastResToDig); return;
            }
            if (mob.getGlyphidArmor() != 5) { helper.fail(expect.id() + " did not spawn with five armour plates"); return; }
            mob.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void meleeAttackValuesMatch(GameTestHelper helper) {
        for (Expect expect : TABLE) {
            EntityGlyphid mob = spawn(helper, expect.type());
            if (mob == null) { helper.fail("Could not create " + expect.id()); return; }
            Zombie victim = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 3));
            victim.getAttribute(Attributes.ARMOR).setBaseValue(0D);
            victim.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200D);
            victim.setHealth(200F);
            float before = victim.getHealth();
            boolean hit = mob.doHurtTarget(victim);
            float dealt = before - victim.getHealth();
            if (!hit || Math.abs(dealt - expect.damage()) > EPSILON) {
                helper.fail(expect.id() + " melee hit dealt " + dealt); return;
            }
            // The swing gate: a second hit during the swing animation is refused.
            if (mob.doHurtTarget(victim)) {
                helper.fail(expect.id() + " attacked twice during one swing"); return;
            }
            victim.discard();
            mob.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void scoutAndInfectedHitsApplyTheOriginalEffects(GameTestHelper helper) {
        EntityGlyphid scout = spawn(helper, GlyphidRegistration.GLYPHID_SCOUT.get());
        Cow victim = helper.spawn(EntityType.COW, new BlockPos(3, 2, 3));
        if (scout == null || !scout.doHurtTarget(victim)) { helper.fail("The scout did not hit"); return; }
        MobEffectInstance poison = victim.getEffect(MobEffects.POISON);
        if (poison == null || poison.getDuration() != 10 * 20 || poison.getAmplifier() != 3) {
            helper.fail("Scout poison is not 200 ticks at amplifier 3"); return;
        }
        victim.discard();
        scout.discard();

        EntityGlyphid infected = spawn(helper, GlyphidRegistration.GLYPHID.get());
        infected.setSubtype(EntityGlyphid.TYPE_INFECTED);
        Cow second = helper.spawn(EntityType.COW, new BlockPos(3, 2, 3));
        if (!infected.doHurtTarget(second)) { helper.fail("The infected glyphid did not hit"); return; }
        MobEffectInstance infectedPoison = second.getEffect(MobEffects.POISON);
        MobEffectInstance confusion = second.getEffect(MobEffects.CONFUSION);
        if (infectedPoison == null || infectedPoison.getDuration() != 100 || infectedPoison.getAmplifier() != 2
                || confusion == null || confusion.getDuration() != 100 || confusion.getAmplifier() != 0) {
            helper.fail("Infected subtype effects changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bombardierRangedValuesMatch(GameTestHelper helper) {
        EntityGlyphidBombardier bombardier = spawn(helper, GlyphidRegistration.GLYPHID_BOMBARDIER.get());
        if (bombardier == null) { helper.fail("Could not create the bombardier"); return; }
        if (bombardier.getBombDamage() != 5F || bombardier.getBombCount() != 5
                || bombardier.getSpreadMult() != 1F || bombardier.getV0() != 1D) {
            helper.fail("Bombardier salvo values changed"); return;
        }
        GlyphidAcidBombEntity bomb = new GlyphidAcidBombEntity(GlyphidRegistration.ACID_BOMB.get(),
                bombardier.getX(), bombardier.getY() + 1, bombardier.getZ(), helper.getLevel());
        if (bomb.damage != 1.5F) { helper.fail("Acid bomb default damage is " + bomb.damage); return; }
        if (GlyphidAcidSplashEntity.CORROSIVE_DAMAGE != 1F
                || GlyphidAcidSplashEntity.LIQUID_MAX_AGE != 600
                || GlyphidAcidSplashEntity.THROW_FORCE != 1.5F) {
            helper.fail("Acid splash constants changed"); return;
        }
        // The original throwables integrate their own motion: bomb gravity 0.04 and no air drag,
        // splash gravity 0.03, air drag 0.99, water drag 0.8.
        if (bomb.getGravity() != 0.04F || bomb.getAirDrag() != 1F) {
            helper.fail("Acid bomb physics changed: " + bomb.getGravity() + " / " + bomb.getAirDrag()); return;
        }
        GlyphidAcidSplashEntity splash = new GlyphidAcidSplashEntity(GlyphidRegistration.ACID_SPLASH.get(),
                bombardier, helper.getLevel());
        if (splash.getGravity() != 0.03F || splash.getAirDrag() != 0.99F || splash.getWaterDrag() != 0.8F) {
            helper.fail("Acid splash physics changed: " + splash.getGravity() + " / " + splash.getAirDrag()); return;
        }
        if (bomb.getMaxAge() != 0 || splash.getMaxAge() != 600) {
            helper.fail("Acid projectile lifetime changed"); return;
        }
        bomb.discard();
        splash.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void behemothBreathAndDeathMistMatch(GameTestHelper helper) {
        EntityGlyphidBehemoth behemoth = spawn(helper, GlyphidRegistration.GLYPHID_BEHEMOTH.get());
        if (behemoth == null) { helper.fail("Could not create the behemoth"); return; }
        if (behemoth.swingDuration() != 100) { helper.fail("Behemoth swing duration is not 100"); return; }
        if (behemoth.timer != 120) { helper.fail("Behemoth breath timer is not 120"); return; }

        Zombie victim = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 2));
        behemoth.setTarget(victim);
        behemoth.acidAttack();
        MobEffectInstance slow = behemoth.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        if (slow == null || slow.getDuration() != 40 || slow.getAmplifier() != 6) {
            helper.fail("Behemoth acid breath did not apply the original slowdown"); return;
        }
        AABB area = box(behemoth.position()).inflate(3D);
        if (helper.getLevel().getEntitiesOfClass(GlyphidAcidSplashEntity.class, area).isEmpty()) {
            helper.fail("Behemoth acid breath did not spawn the spray"); return;
        }
        int before = helper.getLevel().getEntitiesOfClass(GlyphidAcidMistEntity.class, box(behemoth.position()).inflate(6D)).size();
        behemoth.hurt(helper.getLevel().damageSources().genericKill(), 10_000F);
        int after = helper.getLevel().getEntitiesOfClass(GlyphidAcidMistEntity.class, box(behemoth.position()).inflate(6D)).size();
        if (after != before + 1) { helper.fail("Behemoth death did not leave the acid mist"); return; }
        GlyphidAcidMistEntity mist = helper.getLevel().getEntitiesOfClass(GlyphidAcidMistEntity.class,
                box(behemoth.position()).inflate(6D)).get(0);
        if (mist.getBbWidth() != 10F || mist.getBbHeight() != 4F) {
            helper.fail("Acid mist area is " + mist.getBbWidth() + " x " + mist.getBbHeight()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void acidDamageTypesAreLoaded(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        if (!registry.containsKey(GlyphidDamage.ACID) || !registry.containsKey(GlyphidDamage.ACID_PLAYER)) {
            helper.fail("The acid damage types are not loaded"); return;
        }
        if (!GlyphidDamage.isAcid(GlyphidDamage.acid(helper.getLevel()))
                || !GlyphidDamage.isAcid(GlyphidDamage.acidPlayer(helper.getLevel(), null, null))) {
            helper.fail("Acid damage source detection changed"); return;
        }
        // The cloud and spray damage bypass i-frames, as EntityDamageUtil did.
        Zombie victim = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 3));
        victim.getAttribute(Attributes.ARMOR).setBaseValue(0D);
        float before = victim.getHealth();
        GlyphidDamage.attackIgnoreIFrame(victim, GlyphidDamage.acid(helper.getLevel()), 1F);
        GlyphidDamage.attackIgnoreIFrame(victim, GlyphidDamage.acid(helper.getLevel()), 1F);
        if (Math.abs((before - victim.getHealth()) - 2F) > EPSILON) {
            helper.fail("Repeated acid hits did not bypass the i-frame window"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void meatDropCountsMatch(GameTestHelper helper) {
        int[] expected = {2, 0, 2, 2, 2, 2};
        for (int i = 0; i < TABLE.length; i++) {
            Expect expect = TABLE[i];
            EntityGlyphid mob = spawn(helper, expect.type());
            if (mob == null) { helper.fail("Could not create " + expect.id()); return; }
            if (mob.meatDropCount(0) != expected[i] || mob.meatDropCount(3) != expected[i] + 3) {
                helper.fail(expect.id() + " meat drop count changed: " + mob.meatDropCount(0)); return;
            }
            mob.discard();
        }
        // A killed glyphid drops the item itself; the 50 % roll is repeated until it happens.
        EntityGlyphid grunt = spawn(helper, GlyphidRegistration.GLYPHID.get());
        Item meat = BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, "glyphid_meat"));
        boolean dropped = false;
        for (int i = 0; i < 20 && !dropped; i++) {
            grunt.dropCustomDeathLoot(helper.getLevel().damageSources().generic(), 0, true);
            dropped = !helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                    box(grunt.position()).inflate(4D)).isEmpty();
        }
        if (!dropped) { helper.fail("Glyphids never dropped meat in 20 rolls"); return; }
        for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                box(grunt.position()).inflate(4D))) {
            if (!item.getItem().is(meat) || item.getItem().getCount() != 2) {
                helper.fail("Unexpected glyphid drop: " + item.getItem()); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armorPlatesProvideTheOriginalThreshold(GameTestHelper helper) {
        EntityGlyphid grunt = spawn(helper, GlyphidRegistration.GLYPHID.get());
        if (grunt == null) { helper.fail("Could not create the glyphid"); return; }
        var player = helper.makeMockSurvivalPlayer();
        var melee = helper.getLevel().damageSources().playerAttack(player);
        float[] dtdr = grunt.getCurrentDTDR(melee, 10F, 0F, 0F);
        if (Math.abs(dtdr[0] - 1F) > EPSILON || Math.abs(dtdr[1] - 0.1F) > EPSILON) {
            helper.fail("Full armour DT/DR is " + dtdr[0] + " / " + dtdr[1]); return;
        }
        float[] absolute = grunt.getCurrentDTDR(helper.getLevel().damageSources().genericKill(), 10F, 0F, 0F);
        if (absolute[0] != 0F || absolute[1] != 0F) {
            helper.fail("Absolute damage still uses DT/DR: " + absolute[0] + " / " + absolute[1]); return;
        }
        float[] fire = grunt.getCurrentDTDR(helper.getLevel().damageSources().inFire(), 10F, 0F, 0F);
        if (Math.abs(fire[0]) > EPSILON || Math.abs(fire[1] - 0.02F) > EPSILON) {
            helper.fail("Fire DT/DR is " + fire[0] + " / " + fire[1]); return;
        }
        grunt.setArmorBits(0b11111);
        float health = grunt.getHealth();
        if (grunt.hurt(melee, 0.5F)) {
            helper.fail("A hit below the damage threshold was not cancelled"); return;
        }
        if (grunt.getHealth() != health) { helper.fail("The cancelled hit still dealt damage"); return; }
        grunt.setHealth(grunt.getMaxHealth());
        if (!grunt.hurt(melee, 10F)) {
            helper.fail("A hit above the threshold was refused"); return;
        }
        if (Math.abs((health - grunt.getHealth()) - 8.1F) > EPSILON) {
            helper.fail("Ten damage with full armour dealt " + (health - grunt.getHealth())); return;
        }
        // A big enough hit always breaks a plate; the roll is (amount * 0.6)^2 clamped at 100%.
        if (!grunt.isArmorBroken(100F)) { helper.fail("A 100 damage hit did not always break armour"); return; }
        grunt.setArmorBits(0b11111);
        grunt.breakOffArmor();
        if (grunt.getGlyphidArmor() != 4) {
            helper.fail("breakOffArmor left " + grunt.getGlyphidArmor() + " plates"); return;
        }

        // Glyphids never hurt each other.
        EntityGlyphid attacker = spawn(helper, GlyphidRegistration.GLYPHID.get());
        float before = grunt.getHealth();
        if (grunt.hurt(helper.getLevel().damageSources().mobAttack(attacker), 5F) || grunt.getHealth() != before) {
            helper.fail("Glyphids damaged each other"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void taskStateAndArmorSurviveNbt(GameTestHelper helper) {
        EntityGlyphid grunt = spawn(helper, GlyphidRegistration.GLYPHID.get());
        if (grunt == null) { helper.fail("Could not create the glyphid"); return; }
        grunt.setArmorBits(0b10101);
        grunt.setSubtype(EntityGlyphid.TYPE_INFECTED);
        grunt.hasHome = true;
        grunt.homeX = 12;
        grunt.homeY = 34;
        grunt.homeZ = -56;
        grunt.hasWaypoint = true;
        grunt.taskX = 7;
        grunt.taskY = 8;
        grunt.taskZ = 9;
        grunt.currentTask = EntityGlyphid.TASK_DIG;

        CompoundTag tag = new CompoundTag();
        grunt.saveWithoutId(tag);
        EntityGlyphid copy = GlyphidRegistration.GLYPHID.get().create(helper.getLevel());
        if (copy == null) { helper.fail("Could not create the NBT copy"); return; }
        copy.load(tag);

        if (copy.getArmorBits() != 0b10101 || copy.getSubtype() != EntityGlyphid.TYPE_INFECTED) {
            helper.fail("Armour or subtype did not survive NBT"); return;
        }
        if (!copy.hasHome || copy.homeX != 12 || copy.homeY != 34 || copy.homeZ != -56) {
            helper.fail("Home position did not survive NBT"); return;
        }
        if (!copy.hasWaypoint || copy.taskX != 7 || copy.taskY != 8 || copy.taskZ != 9
                || copy.getCurrentTask() != EntityGlyphid.TASK_DIG) {
            helper.fail("Task state did not survive NBT"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void waypointHandsOutItsTask(GameTestHelper helper) {
        EntityGlyphid grunt = helper.spawnWithNoFreeWill(GlyphidRegistration.GLYPHID.get(), POS);
        GlyphidWaypoint waypoint = new GlyphidWaypoint(GlyphidRegistration.WAYPOINT.get(), helper.getLevel());
        waypoint.moveTo(grunt.getX(), grunt.getY(), grunt.getZ(), 0F, 0F);
        waypoint.setWaypointType(EntityGlyphid.TASK_BUILD_HIVE);
        waypoint.radius = 3;
        helper.getLevel().addFreshEntity(waypoint);
        grunt.setCurrentTask(EntityGlyphid.TASK_FOLLOW, waypoint);
        for (int i = 0; i < 40; i++) {
            if (waypoint.isRemoved()) break;
            waypoint.tick();
        }
        if (grunt.getCurrentTask() != EntityGlyphid.TASK_BUILD_HIVE) {
            helper.fail("The waypoint did not hand out its task: " + grunt.getCurrentTask()); return;
        }
        if (waypoint.isRemoved()) { helper.fail("A build-hive waypoint removed itself on a grunt"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void spawnAndDespawnRulesMatch(GameTestHelper helper) {
        EntityGlyphid grunt = spawn(helper, GlyphidRegistration.GLYPHID.get());
        if (grunt == null) { helper.fail("Could not create the glyphid"); return; }
        ServerLevel level = helper.getLevel();
        if (!grunt.checkSpawnRules(level, net.minecraft.world.entity.MobSpawnType.NATURAL)) {
            helper.fail("A glyphid cannot spawn in open air"); return;
        }
        BlockPos feet = BlockPos.containing(grunt.position());
        level.setBlockAndUpdate(feet, Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(feet.above(), Blocks.STONE.defaultBlockState());
        if (grunt.checkSpawnRules(level, net.minecraft.world.entity.MobSpawnType.NATURAL)) {
            helper.fail("A glyphid may spawn inside solid blocks"); return;
        }
        level.setBlockAndUpdate(feet, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(feet.above(), Blocks.AIR.defaultBlockState());

        grunt.tickCount = 50;
        grunt.setTarget(null);
        grunt.setCurrentTask(EntityGlyphid.TASK_IDLE, null);
        if (grunt.removeWhenFarAway(128D)) { helper.fail("A young idle glyphid despawned early"); return; }
        grunt.tickCount = 101;
        if (!grunt.removeWhenFarAway(128D)) { helper.fail("An old idle glyphid does not despawn"); return; }
        grunt.setTarget(helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(3, 2, 3)));
        if (grunt.removeWhenFarAway(128D)) { helper.fail("A glyphid with a target despawned"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void scoutLightRuleNeedsDarkness(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos absolute = helper.absolutePos(new BlockPos(1, 2, 1));
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    boolean shell = x != 0 || y != 0 || z != 0;
                    if (shell) level.setBlockAndUpdate(absolute.offset(x, y, z), Blocks.STONE.defaultBlockState());
                }
            }
        }
        // Light updates are queued, so the pocket is only reliably dark after a few ticks.
        helper.startSequence().thenIdle(5).thenExecute(() -> {
            int light = level.getMaxLocalRawBrightness(absolute);
            if (light > 7) {
                helper.fail("The sealed pocket is not dark: " + light); return;
            }
            if (!EntityGlyphidScout.checkScoutSpawnRules(GlyphidRegistration.GLYPHID_SCOUT.get(), level,
                    net.minecraft.world.entity.MobSpawnType.NATURAL, absolute, level.random)) {
                helper.fail("The scout light rule rejects a dark position"); return;
            }
            if (!EntityGlyphid.checkGlyphidSpawnRules(GlyphidRegistration.GLYPHID.get(), level,
                    net.minecraft.world.entity.MobSpawnType.NATURAL, absolute, level.random)) {
                helper.fail("The glyphid spawn predicate rejects a valid position"); return;
            }
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void brawlerLeapAndDiggerGroundSlam(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        EntityGlyphidBrawler brawler = helper.spawnWithNoFreeWill(GlyphidRegistration.GLYPHID_BRAWLER.get(), new BlockPos(2, 2, 2));
        Zombie victim = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(2, 2, 5));
        brawler.setTarget(victim);
        brawler.leap();
        if (brawler.getDeltaMovement().length() < 0.5D) {
            helper.fail("The brawler did not leap: " + brawler.getDeltaMovement().length()); return;
        }

        EntityGlyphidDigger digger = helper.spawnWithNoFreeWill(GlyphidRegistration.GLYPHID_DIGGER.get(), new BlockPos(1, 2, 1));
        digger.setYRot(0F);
        digger.setYHeadRot(0F);
        digger.setXRot(0F);
        digger.setTarget(victim);
        BlockPos wall = helper.absolutePos(new BlockPos(1, 2, 3));
        level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        digger.groundSlam();
        if (!level.getBlockState(wall).isAir()) {
            helper.fail("The digger ground slam did not remove the stone block"); return;
        }
        helper.succeed();
    }

    /**
     * The hunt goal must keep a living target after it leaves the search range. The original only
     * ran findPlayerToAttack while entityToAttack was null; re-resolving every 20 ticks cleared
     * the target and stopped the melee goal mid-chase. The search is stubbed so the test does not
     * need a networked ServerPlayer in the level.
     */
    @GameTest(template = "empty")
    public static void acquiredTargetSurvivesLeavingTheSearchRange(GameTestHelper helper) {
        Player[] searched = new Player[1];
        EntityGlyphid grunt = new EntityGlyphid(GlyphidRegistration.GLYPHID.get(), helper.getLevel()) {
            @Override
            protected Player findPlayerToAttack() {
                return searched[0];
            }
        };
        BlockPos abs = helper.absolutePos(POS);
        grunt.moveTo(abs.getX() + 0.5D, abs.getY(), abs.getZ() + 0.5D, 0F, 0F);
        helper.getLevel().addFreshEntity(grunt);
        Player player = helper.makeMockSurvivalPlayer();
        player.setInvulnerable(true);
        searched[0] = player;
        for (int i = 0; i < 5 && grunt.getTarget() != player; i++) grunt.tick();
        if (grunt.getTarget() != player) {
            helper.fail("The hunt goal did not acquire the searched player"); return;
        }
        searched[0] = null;
        for (int i = 0; i < 40; i++) grunt.tick();
        if (grunt.getTarget() != player) {
            helper.fail("An acquired living target was dropped after leaving the search range"); return;
        }
        helper.succeed();
    }

    private static AABB box(Vec3 center) {
        return new AABB(center.x, center.y, center.z, center.x, center.y, center.z);
    }

    private static <T extends EntityGlyphid> T spawn(GameTestHelper helper, EntityType<T> type) {
        T mob = type.create(helper.getLevel());
        if (mob == null) return null;
        mob.moveTo(helper.absolutePos(POS).getX() + 0.5D, helper.absolutePos(POS).getY(),
                helper.absolutePos(POS).getZ() + 0.5D, 0F, 0F);
        helper.getLevel().addFreshEntity(mob);
        return mob;
    }
}
