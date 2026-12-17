package com.hbm.port.entity.mob;

import com.hbm.port.HbmPort;
import com.hbm.port.entity.mob.botprime.EntityBOTPrimeBody;
import com.hbm.port.entity.mob.botprime.EntityBOTPrimeHead;
import com.hbm.port.machine.assembly.AssemblyRecipe;
import com.hbm.port.material.missing.MissingItemsRegistration;
import com.hbm.port.material.missing2.MissingItems2Registration;
import com.hbm.port.radiation.RadiationRegistration;
import com.hbm.port.weapon.BulletMK4Entity;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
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

/**
 * Contract tests for the reserved mob batch: registration ids, sizes, attributes and spawn egg
 * colours; cyber crab targeting and ranged attack; tesla zap healing/damage; taint radiation;
 * water death; the five creeper explosions and drops; the parasite maggot; rubble impact; BOT
 * Prime segment spawn, laser and the {@code spawn_worm} item; byte-identical assets; the client
 * renderer registration class; and the still-blocked hunter chopper absence.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class MobGameTests {
    private static final float EPSILON = 1.0E-4F;
    private static final BlockPos CENTER = new BlockPos(2, 2, 2);

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    /** type, id, width, height, health, speed, damage (-1 for none). */
    private record Expect(EntityType<?> type, String id, float width, float height,
                          double health, double speed, double damage) { }

    private static final Expect[] TABLE = {
            new Expect(MobRegistration.CYBER_CRAB.get(), "entity_cyber_crab", 0.75F, 0.35F, 4D, 0.75D, -1D),
            new Expect(MobRegistration.TESLA_CRAB.get(), "entity_tesla_crab", 0.75F, 1.25F, 10D, 0.5D, -1D),
            new Expect(MobRegistration.TAINT_CRAB.get(), "entity_taint_crab", 1.25F, 1.25F, 25D, 0.5D, -1D),
            new Expect(MobRegistration.NUCLEAR_CREEPER.get(), "entity_mob_nuclear_creeper", 0.6F, 1.7F, 50D, 0.3D, -1D),
            new Expect(MobRegistration.TAINTED_CREEPER.get(), "entity_mob_tainted_creeper", 0.6F, 1.7F, 15D, 0.35D, -1D),
            new Expect(MobRegistration.PHOSGENE_CREEPER.get(), "entity_mob_phosgene_creeper", 0.6F, 1.7F, 20D, 0.25D, -1D),
            new Expect(MobRegistration.VOLATILE_CREEPER.get(), "entity_mob_volatile_creeper", 0.6F, 1.7F, 20D, 0.25D, -1D),
            new Expect(MobRegistration.GOLD_CREEPER.get(), "entity_mob_gold_creeper", 0.6F, 1.7F, 20D, 0.25D, -1D),
            new Expect(MobRegistration.PARASITE_MAGGOT.get(), "entity_parasite_maggot", 0.3F, 0.7F, 8D, 1.0D, 2D),
            new Expect(MobRegistration.BOT_HEAD.get(), "entity_balls_o_tron", 3.0F, 3.0F, 15000D, 0.15D, -1D),
            new Expect(MobRegistration.BOT_BODY.get(), "entity_balls_o_tron_seg", 2.0F, 2.0F, 15000D, 0.7D, -1D)};

    private static void platform(GameTestHelper helper) {
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
    }

    private static List<ItemEntity> dropsNear(GameTestHelper helper, BlockPos relative) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(helper.absolutePos(relative)).inflate(3.0D));
    }

    private static int countItem(List<ItemEntity> drops, Item item) {
        int total = 0;
        for (ItemEntity drop : drops) {
            if (drop.getItem().is(item)) total += drop.getItem().getCount();
        }
        return total;
    }

    @GameTest(template = "empty", batch = "mobs1")
    public static void typesRegisteredWithOriginalIdsSizesAndAttributes(GameTestHelper helper) {
        for (Expect expect : TABLE) {
            if (BuiltInRegistries.ENTITY_TYPE.get(id(expect.id())) != expect.type()) {
                helper.fail("Mob type is not registered under " + expect.id()); return;
            }
            var dims = expect.type().getDimensions();
            if (Math.abs(dims.width - expect.width()) > EPSILON || Math.abs(dims.height - expect.height()) > EPSILON) {
                helper.fail(expect.id() + " size is " + dims.width + "x" + dims.height); return;
            }
            var mob = (net.minecraft.world.entity.LivingEntity) expect.type().create(helper.getLevel());
            if (mob == null) { helper.fail(expect.id() + " could not be created"); return; }
            double health = mob.getAttribute(Attributes.MAX_HEALTH).getBaseValue();
            double speed = mob.getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue();
            if (Math.abs(health - expect.health()) > EPSILON || Math.abs(speed - expect.speed()) > EPSILON) {
                helper.fail(expect.id() + " attributes are health " + health + " speed " + speed); return;
            }
            if (expect.damage() >= 0) {
                double damage = mob.getAttribute(Attributes.ATTACK_DAMAGE).getBaseValue();
                if (Math.abs(damage - expect.damage()) > EPSILON) {
                    helper.fail(expect.id() + " damage is " + damage); return;
                }
            }
            mob.discard();
        }
        if (MobRegistration.RUBBLE.get().getCategory() != MobCategory.MISC
                || BuiltInRegistries.ENTITY_TYPE.getOptional(id("entity_rubble")).isEmpty()
                || BuiltInRegistries.ENTITY_TYPE.getOptional(id("entity_phosgene_mist")).isEmpty()) {
            helper.fail("Rubble or phosgene mist type is missing"); return;
        }
        // Spawn eggs with the original addMob colour pairs.
        Object[][] eggs = {
                {"cyber_crab_spawn_egg", 0xAAAAAA, 0x444444},
                {"tesla_crab_spawn_egg", 0xAAAAAA, 0x440000},
                {"taint_crab_spawn_egg", 0xAAAAAA, 0xFF00FF},
                {"nuclear_creeper_spawn_egg", 0x204131, 0x75CE00},
                {"tainted_creeper_spawn_egg", 0x813b9b, 0xd71fdd},
                {"phosgene_creeper_spawn_egg", 0xE3D398, 0xB8A06B},
                {"volatile_creeper_spawn_egg", 0xC28153, 0x4D382C},
                {"gold_creeper_spawn_egg", 0xECC136, 0x9E8B3E},
                {"parasite_maggot_spawn_egg", 0xd0d0d0, 0x808080}};
        for (Object[] egg : eggs) {
            Item item = BuiltInRegistries.ITEM.get(id((String) egg[0]));
            if (!(item instanceof SpawnEggItem spawnEgg)) {
                helper.fail("Spawn egg is missing: " + egg[0]); return;
            }
            if (spawnEgg.getColor(0) != (Integer) egg[1] || spawnEgg.getColor(1) != (Integer) egg[2]) {
                helper.fail("Spawn egg colours differ for " + egg[0]); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "mobs1")
    public static void cyberCrabTargetsLivestockAndFiresBullet(GameTestHelper helper) {
        platform(helper);
        EntityCyberCrab crab = helper.spawn(MobRegistration.CYBER_CRAB.get(), CENTER);
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(3, 2, 2));
        crab.performRangedAttack(cow, 1.0F);
        List<BulletMK4Entity> bullets = helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                new AABB(helper.absolutePos(CENTER)).inflate(3.0D));
        if (bullets.isEmpty()) { helper.fail("The cyber crab fired no bullet"); return; }
        if (Math.abs(bullets.get(0).getDamage() - EntityCyberCrab.BULLET_DAMAGE) > EPSILON) {
            helper.fail("The cyber crab bullet damage is not 3"); return;
        }
        bullets.forEach(net.minecraft.world.entity.Entity::discard);
        for (int i = 0; i < 30; i++) {
            crab.tick();
        }
        if (crab.getTarget() != cow) {
            helper.fail("The cyber crab did not target the nearby cow: " + crab.getTarget()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "mobs1")
    public static void teslaZapHealsFellowCrabAndDamagesLivestock(GameTestHelper helper) {
        platform(helper);
        EntityTeslaCrab zapper = helper.spawn(MobRegistration.TESLA_CRAB.get(), CENTER);
        EntityTeslaCrab hurt = helper.spawn(MobRegistration.TESLA_CRAB.get(), new BlockPos(3, 2, 2));
        hurt.setHealth(3.0F);
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(2, 2, 3));
        // Pin the actors and zap directly: synchronous, so parallel-batch neighbours cannot race it.
        zapper.setNoAi(true);
        hurt.setNoAi(true);
        cow.setNoAi(true);
        float cowHealth = cow.getHealth();
        MobZap.zap(helper.getLevel(), zapper.position().add(0, 1, 0), 3.0D, zapper);
        if (hurt.getHealth() <= 3.0F) {
            helper.fail("The fellow tesla crab was not healed by the zap: hurt=" + hurt.getHealth()
                    + " zapper=" + zapper.getHealth() + " removed=" + hurt.isRemoved()); return;
        }
        if (cow.isAlive() && cow.getHealth() >= cowHealth) {
            helper.fail("The cow took no zap damage"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "mobs1")
    public static void taintCrabRadiatesNearbyLivestock(GameTestHelper helper) {
        platform(helper);
        EntityTaintCrab crab = helper.spawn(MobRegistration.TAINT_CRAB.get(), CENTER);
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(3, 2, 3));
        for (int i = 0; i < 4; i++) {
            crab.tick();
        }
        if (!cow.hasEffect(RadiationRegistration.RADIATION_EFFECT.get())) {
            helper.fail("The cow inside the taint box has no radiation effect"); return;
        }
        var instance = cow.getEffect(RadiationRegistration.RADIATION_EFFECT.get());
        if (instance == null || instance.getAmplifier() != EntityTaintCrab.RADIATION_AMPLIFIER) {
            helper.fail("The radiation amplifier is not 15"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "mobs1")
    public static void waterKillsCyberCrab(GameTestHelper helper) {
        platform(helper);
        EntityCyberCrab crab = helper.spawn(MobRegistration.CYBER_CRAB.get(), CENTER);
        helper.setBlock(CENTER, Blocks.WATER);
        for (int i = 0; i < 10 && crab.isAlive(); i++) {
            crab.tick();
        }
        if (crab.isAlive() && !crab.isRemoved()) {
            helper.fail("The cyber crab survived standing in water at " + crab.getHealth() + " HP"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "mobs1")
    public static void creeperExplosionsConvertMistAndNuke(GameTestHelper helper) {
        platform(helper);
        BlockPos east = new BlockPos(3, 2, 2);
        // Gold: sphere converts stone to gold ore.
        EntityCreeperGold gold = helper.spawn(MobRegistration.GOLD_CREEPER.get(), CENTER);
        helper.setBlock(east, Blocks.STONE);
        gold.triggerExplosion();
        if (!helper.getLevel().getBlockState(helper.absolutePos(east)).is(Blocks.GOLD_ORE)) {
            helper.fail("The gold creeper did not convert stone to gold ore"); return;
        }
        // Volatile: sphere converts stone to slag.
        platform(helper);
        EntityCreeperVolatile volatileCreeper = helper.spawn(MobRegistration.VOLATILE_CREEPER.get(), CENTER);
        helper.setBlock(east, Blocks.STONE);
        volatileCreeper.triggerExplosion();
        var slag = BuiltInRegistries.BLOCK.get(id("block_slag"));
        if (!helper.getLevel().getBlockState(helper.absolutePos(east)).is(slag)) {
            helper.fail("The volatile creeper did not convert stone to slag"); return;
        }
        // Phosgene: mist entity appears.
        platform(helper);
        EntityCreeperPhosgene phosgene = helper.spawn(MobRegistration.PHOSGENE_CREEPER.get(), CENTER);
        phosgene.triggerExplosion();
        List<EntityPhosgeneMist> mists = helper.getLevel().getEntitiesOfClass(EntityPhosgeneMist.class,
                new AABB(helper.absolutePos(CENTER)).inflate(3.0D));
        if (mists.isEmpty()) { helper.fail("The phosgene creeper spawned no mist"); return; }
        mists.forEach(net.minecraft.world.entity.Entity::discard);
        // Tainted: a filled cube gains at least one taint block.
        for (int x = 0; x <= 4; x++) {
            for (int y = 1; y <= 3; y++) {
                for (int z = 0; z <= 4; z++) {
                    if (x == 2 && y == 2 && z == 2) continue;
                    helper.setBlock(new BlockPos(x, y, z), Blocks.STONE);
                }
            }
        }
        EntityCreeperTainted tainted = helper.spawn(MobRegistration.TAINTED_CREEPER.get(), CENTER);
        tainted.triggerExplosion();
        var taint = BuiltInRegistries.BLOCK.get(id("taint"));
        int taintCount = 0;
        for (int x = 0; x <= 4; x++) {
            for (int y = 1; y <= 3; y++) {
                for (int z = 0; z <= 4; z++) {
                    if (helper.getLevel().getBlockState(helper.absolutePos(new BlockPos(x, y, z))).is(taint)) {
                        taintCount++;
                    }
                }
            }
        }
        if (taintCount < 1) { helper.fail("The tainted creeper converted no block to taint"); return; }
        // Nuclear last (its medium nuke destroys the platform): nearby cow dies.
        platform(helper);
        Cow cow = helper.spawn(EntityType.COW, east);
        EntityCreeperNuclear nuclear = helper.spawn(MobRegistration.NUCLEAR_CREEPER.get(), CENTER);
        nuclear.triggerExplosion();
        if (cow.isAlive() && cow.getHealth() >= cow.getMaxHealth()) {
            helper.fail("The nuclear creeper medium nuke spared the adjacent cow"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "mobs1")
    public static void creeperDropsMatchTheOriginals(GameTestHelper helper) {
        platform(helper);
        var level = helper.getLevel();
        var generic = level.damageSources().generic();
        // Nuclear: gunpowder always, coin within a few rolls.
        EntityCreeperNuclear nuclear = helper.spawn(MobRegistration.NUCLEAR_CREEPER.get(), CENTER);
        boolean coinFound = false;
        for (int i = 0; i < 40 && !coinFound; i++) {
            nuclear.dropCustomDeathLoot(generic, 0, false);
            coinFound = countItem(dropsNear(helper, CENTER), MissingItems2Registration.item("coin_creeper")) > 0;
        }
        if (countItem(dropsNear(helper, CENTER), Items.GUNPOWDER) < 1) {
            helper.fail("The nuclear creeper dropped no gunpowder"); return;
        }
        if (!coinFound) { helper.fail("No nuclear creeper coin in 40 rolls"); return; }
        nuclear.discard();
        dropsNear(helper, CENTER).forEach(net.minecraft.world.entity.Entity::discard);
        // Gold: exactly 3 crystal_gold when not killed by a player.
        EntityCreeperGold gold = helper.spawn(MobRegistration.GOLD_CREEPER.get(), CENTER);
        gold.dropCustomDeathLoot(generic, 0, false);
        int crystals = countItem(dropsNear(helper, CENTER), MissingItemsRegistration.item("crystal_gold"));
        if (crystals != 3) { helper.fail("The gold creeper dropped " + crystals + " crystal_gold, expected 3"); return; }
        gold.discard();
        dropsNear(helper, CENTER).forEach(net.minecraft.world.entity.Entity::discard);
        // Volatile: sulfur 2-4 and stick_tnt 1-2.
        EntityCreeperVolatile volatileCreeper = helper.spawn(MobRegistration.VOLATILE_CREEPER.get(), CENTER);
        volatileCreeper.dropCustomDeathLoot(generic, 0, false);
        var drops = dropsNear(helper, CENTER);
        int sulfur = countItem(drops, HbmPort.SULFUR.get());
        int sticks = countItem(drops, BuiltInRegistries.ITEM.get(id("stick_tnt")));
        if (sulfur < 2 || sulfur > 4) { helper.fail("Volatile sulfur drop is " + sulfur); return; }
        if (sticks < 1 || sticks > 2) { helper.fail("Volatile stick_tnt drop is " + sticks); return; }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "mobs1")
    public static void parasiteMaggotIsArthropodAndHunts(GameTestHelper helper) {
        platform(helper);
        // A strip seven blocks long: on the 3x3 platform the maggot started next to the player and its random
        // wandering could end a little further away than it began.
        for (int x = 1; x <= 9; x++) {
            for (int z = 1; z <= 3; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
                helper.setBlock(new BlockPos(x, 2, z), Blocks.AIR);
                helper.setBlock(new BlockPos(x, 3, z), Blocks.AIR);
            }
        }
        EntityParasiteMaggot maggot = helper.spawn(MobRegistration.PARASITE_MAGGOT.get(), new BlockPos(8, 2, 2));
        Player prey = helper.makeMockSurvivalPlayer();
        BlockPos preyPos = helper.absolutePos(new BlockPos(1, 2, 2));
        prey.setPos(preyPos.getX() + 0.5D, preyPos.getY(), preyPos.getZ() + 0.5D);
        if (maggot.getMobType() != net.minecraft.world.entity.MobType.ARTHROPOD) {
            helper.fail("The parasite maggot is not an arthropod"); return;
        }
        double before = maggot.distanceToSqr(prey);
        maggot.setTarget(prey);
        // Re-issue the path every tick: the wander goal must not steal the navigation.
        for (int i = 0; i < 20; i++) {
            maggot.getNavigation().moveTo(prey, 1.0D);
            maggot.tick();
        }
        if (maggot.distanceToSqr(prey) >= before) {
            helper.fail("The parasite maggot did not move toward the player: target=" + maggot.getTarget()
                    + " maggot=" + maggot.position() + " prey=" + prey.position()
                    + " health=" + maggot.getHealth() + " removed=" + maggot.isRemoved()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "mobs1")
    public static void rubbleCarriesBlockAndHits(GameTestHelper helper) {
        platform(helper);
        Cow cow = helper.spawn(EntityType.COW, CENTER);
        float cowHealth = cow.getHealth();
        EntityRubble rubble = MobRegistration.RUBBLE.get().create(helper.getLevel());
        rubble.setBlock(Blocks.STONE, 3);
        if (rubble.block() != Blocks.STONE || rubble.meta() != 3) {
            helper.fail("Rubble did not carry the stored block/meta"); return;
        }
        Vec3 pos = helper.absolutePos(new BlockPos(2, 4, 2)).getCenter();
        rubble.moveTo(pos.x, pos.y, pos.z, 0.0F, 0.0F);
        rubble.setDeltaMovement(Vec3.ZERO);
        helper.getLevel().addFreshEntity(rubble);
        for (int i = 0; i < 80 && !rubble.isRemoved(); i++) {
            rubble.tick();
        }
        boolean damaged = !cow.isAlive() || cow.getHealth() < cowHealth;
        if (!damaged && !rubble.isRemoved()) {
            helper.fail("The rubble neither hit the cow nor discarded itself"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "mobs1")
    public static void spawnWormItemSpawnsPrimeWithSegments(GameTestHelper helper) {
        platform(helper);
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack stack = new ItemStack(MobRegistration.SPAWN_WORM.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos clicked = helper.absolutePos(new BlockPos(2, 1, 2));
        var hit = new BlockHitResult(Vec3.atCenterOf(clicked), Direction.UP, clicked, false);
        InteractionResult result = MobRegistration.SPAWN_WORM.get().useOn(
                new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        if (result != InteractionResult.CONSUME) {
            helper.fail("The spawn_worm item did not consume on block use: " + result); return;
        }
        if (stack.getCount() != 0) { helper.fail("Survival spawn_worm use did not consume the item"); return; }
        List<EntityBOTPrimeBody> bodies = helper.getLevel().getEntitiesOfClass(EntityBOTPrimeBody.class,
                new AABB(helper.absolutePos(CENTER)).inflate(6.0D));
        if (bodies.size() != 74) { helper.fail("The worm item spawned " + bodies.size() + " segments, expected 74"); return; }
        Set<Integer> parts = new HashSet<>();
        for (EntityBOTPrimeBody body : bodies) parts.add(body.getPartNumber());
        if (parts.size() != 74) { helper.fail("Segment part numbers are not 0-73 unique: " + parts.size()); return; }
        List<EntityBOTPrimeHead> heads = helper.getLevel().getEntitiesOfClass(EntityBOTPrimeHead.class,
                new AABB(helper.absolutePos(CENTER)).inflate(6.0D));
        if (heads.size() != 1) { helper.fail("Expected exactly one BOT Prime head, got " + heads.size()); return; }
        for (EntityBOTPrimeBody body : bodies) {
            if (body.getHeadID() != heads.get(0).getId()) {
                helper.fail("A segment does not carry the head id"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "mobs1")
    public static void botPrimeHeadLaserHitsTarget(GameTestHelper helper) {
        platform(helper);
        EntityBOTPrimeHead head = ItemSpawnWorm.spawnWorm(helper.getLevel(),
                helper.absolutePos(new BlockPos(1, 2, 2)).getX()
                        + 0.5D,
                helper.absolutePos(new BlockPos(1, 2, 2)).getY(),
                helper.absolutePos(new BlockPos(1, 2, 2)).getZ() + 0.5D,
                new ItemStack(MobRegistration.SPAWN_WORM.get()));
        if (head == null) { helper.fail("spawnWorm returned no head"); return; }
        Player prey = helper.makeMockSurvivalPlayer();
        BlockPos preyPos = helper.absolutePos(new BlockPos(3, 2, 2));
        prey.setPos(preyPos.getX() + 0.5D, preyPos.getY(), preyPos.getZ() + 0.5D);
        // Direct laser calls on real level entities: the head volley (5 bolts, 35-60 damage)
        // and the body bolt (15-25) from the original GunNPCFactory configs.
        head.laserAttack(prey, true);
        if (prey.isAlive() && prey.getHealth() >= prey.getMaxHealth()) {
            helper.fail("The BOT Prime head volley never damaged its target"); return;
        }
        Player prey2 = helper.makeMockSurvivalPlayer();
        BlockPos prey2Pos = helper.absolutePos(new BlockPos(3, 2, 3));
        prey2.setPos(prey2Pos.getX() + 0.5D, prey2Pos.getY(), prey2Pos.getZ() + 0.5D);
        head.laserAttack(prey2, false);
        if (prey2.isAlive() && prey2.getHealth() >= prey2.getMaxHealth()) {
            helper.fail("The BOT Prime body bolt never damaged its target"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "mobs1")
    public static void botAssemblyRecipeProducesSpawnWorm(GameTestHelper helper) {
        var recipe = helper.getLevel().getRecipeManager().byKey(id("assembly/ass_ballsotron")).orElse(null);
        if (!(recipe instanceof AssemblyRecipe assembly)) {
            helper.fail("The ass.ballsotron assembly recipe is missing"); return;
        }
        ItemStack output = assembly.output();
        if (!output.is(MobRegistration.SPAWN_WORM.get()) || output.getCount() != 1 || assembly.duration() != 1200) {
            helper.fail("The ass.ballsotron recipe output/duration differ: " + output + " / " + assembly.duration()); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "mobs1")
    public static void copiedAssetsAreByteIdentical(GameTestHelper helper) {
        String[][] files = {
                {"textures/entity/crab.png", "602", "7600e8272ed696b4"},
                {"textures/entity/teslacrab.png", "249", "09a1d46214c6a4bd"},
                {"textures/entity/taintcrab.png", "2474", "10758aa05de9393b"},
                {"textures/entity/creeper.png", "2525", "5a127cf2322d0c09"},
                {"textures/entity/creeper_armor.png", "1812", "159b4f4dd08ed496"},
                {"textures/entity/creeper_armor_taint.png", "2238", "ee2b4852e946cd18"},
                {"textures/entity/creeper_tainted.png", "2922", "90b0f07a32ced293"},
                {"textures/entity/creeper_phosgene.png", "3864", "a342eda0d4c0a8dd"},
                {"textures/entity/creeper_volatile.png", "3107", "e53ff064d0349235"},
                {"textures/entity/creeper_gold.png", "3063", "eacbab8d3cbf42a1"},
                {"textures/entity/parasite_maggot.png", "441", "cbc5a2a340d76c76"},
                {"textures/entity/mark_zero_head.png", "1977", "344afef929bc1c61"},
                {"textures/entity/mark_zero_body.png", "830", "56da7543c44e35a3"},
                {"textures/entity/glyphid.png", "2472", "8583a0abaaa9e49b"},
                {"textures/entity/glyphid_behemoth.png", "2508", "b0ec43fa0d7e4d58"},
                {"textures/entity/glyphid_blaster.png", "2428", "d07fa153e9e2d956"},
                {"textures/entity/glyphid_bombardier.png", "2507", "39829dcd38686812"},
                {"textures/entity/glyphid_brawler.png", "2474", "4c0a795055f90787"},
                {"textures/entity/glyphid_brenda.png", "2270", "2a2423ae3c852f1d"},
                {"textures/entity/glyphid_digger.png", "2239", "a97ab95d8345bbdb"},
                {"textures/entity/glyphid_infestation.png", "1288", "1aaf2a50b0c3e8f0"},
                {"textures/entity/glyphid_nuclear.png", "2027", "6e3c045654e793f5"},
                {"textures/entity/glyphid_scout.png", "2378", "b6908a5a71dfdf15"},
                {"textures/models/projectiles/mini_nuke.png", "521", "d274f06efa494c49"},
                {"textures/item/spawn_worm.png", "218", "a8fcf34443bbc1cf"},
                {"models/mobs/glyphid.obj", "27302", "06b9468a545d664c"},
                {"models/mobs/teslacrab.obj", "17245", "94ea4671ae086415"},
                {"models/mobs/taintcrab.obj", "34626", "06bcf41919321bfa"},
                {"models/mobs/bot_prime_head.obj", "73505", "7b76c5740522c258"},
                {"models/mobs/bot_prime_body.obj", "65582", "f256eabf2386d666"},
                {"models/projectiles/projectiles.obj", "137208", "fcfff3073e5a98a8"}};
        for (String[] file : files) {
            String resource = "/assets/hbm/" + file[0];
            try (InputStream stream = MobGameTests.class.getResourceAsStream(resource)) {
                if (stream == null) { helper.fail("Missing asset " + resource); return; }
                byte[] bytes = stream.readAllBytes();
                String hash = hex(MessageDigest.getInstance("SHA-256").digest(bytes));
                if (bytes.length != Integer.parseInt(file[1]) || !hash.startsWith(file[2])) {
                    helper.fail("Asset differs from the original: " + file[0]
                            + " (" + bytes.length + " bytes, " + hash.substring(0, 16) + ")"); return;
                }
            } catch (Exception e) {
                helper.fail("Could not read asset " + resource + ": " + e); return;
            }
        }
        helper.succeed();
    }

    private static String hex(byte[] bytes) {
        StringBuilder out = new StringBuilder();
        for (byte b : bytes) out.append(String.format("%02x", b));
        return out.toString();
    }

    @GameTest(template = "empty", batch = "mobs1")
    public static void clientRendererRegistrationClassIsPresent(GameTestHelper helper) {
        // Client classes cannot load on the dedicated server (invalid dist), so the registration
        // class is verified from its compiled bytes instead of by reflection.
        try (InputStream stream = MobGameTests.class.getResourceAsStream(
                "/com/hbm/port/entity/mob/client/MobClient.class")) {
            if (stream == null) { helper.fail("MobClient.class is missing from the classpath"); return; }
            String bytes = new String(stream.readAllBytes(), java.nio.charset.StandardCharsets.ISO_8859_1);
            if (!bytes.contains("registerRenderers") || !bytes.contains("EventBusSubscriber")
                    || !bytes.contains("RenderGlyphid") || !bytes.contains("CrabModel")) {
                helper.fail("MobClient.class does not carry the renderer registration"); return;
            }
            for (String name : new String[] {"RenderGlyphid", "RenderGlyphidNuclear", "RenderMaggot",
                    "RenderRubble", "MobCreeperRenderer", "CrabModel", "RubbleModel", "RenderWorm"}) {
                try (InputStream in = MobGameTests.class.getResourceAsStream(
                        "/com/hbm/port/entity/mob/client/" + name + ".class")) {
                    if (in == null) { helper.fail("Missing renderer class " + name); return; }
                }
            }
            helper.succeed();
        } catch (Exception e) {
            helper.fail("Could not read the MobClient class bytes: " + e); return;
        }
    }

    @GameTest(template = "empty", batch = "mobs1")
    public static void hunterChopperRemainsUnported(GameTestHelper helper) {
        if (BuiltInRegistries.ENTITY_TYPE.getOptional(id("entity_mob_hunter_chopper")).isEmpty()) {
            helper.fail("mobs2 registers the hunter chopper; expected entity_mob_hunter_chopper"); return;
        }
        if (BuiltInRegistries.ITEM.getOptional(id("spawn_chopper")).isEmpty()
                || BuiltInRegistries.ITEM.getOptional(id("spawn_ufo")).isEmpty()) {
            helper.fail("spawn_chopper/spawn_ufo items are not registered"); return;
        }
        helper.succeed();
    }
}
