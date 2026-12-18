package com.hbm.port.entity.glyphid;

import com.hbm.port.HbmPort;
import com.hbm.port.block.glyphid.GlyphidBaseBlock;
import com.hbm.port.block.glyphid.GlyphidHive;
import com.hbm.port.block.glyphid.GlyphidSpawnerBlock;
import com.hbm.port.block.glyphid.GlyphidSpawnerBlockEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for glyphid stage 2: registration ids and spawn eggs, the original stat table,
 * hitboxes and scales, the nuclear fuse, buff and crater behaviour, the blaster salvo, Brenda's
 * pheromone mist and twelve grunts, the hive blocks and their exact loot, the spawner wave and
 * its deterministic swarm roll, the hive schematic and the scout build sequence, and NBT.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Glyphid2GameTests {
    private static final float EPSILON = 1.0E-4F;
    private static final BlockPos POS = new BlockPos(2, 2, 2);
    private static final int FAR_BASE = 200_000;
    private static final int FAR_STEP = 128;

    /** type, id, width, height, scale, health, speed, damage, fire immune. */
    private record Expect(EntityType<? extends EntityGlyphid> type, String id, float width,
                          float height, double scale, double health, double speed, double damage,
                          boolean fireImmune) { }

    private static final Expect[] TABLE = {
            new Expect(Glyphid2Registration.GLYPHID_NUCLEAR.get(), "entity_glyphid_nuclear",
                    2.5F, 1.75F, 2D, 100D, 0.8D, 50D, true),
            new Expect(Glyphid2Registration.GLYPHID_BLASTER.get(), "entity_glyphid_blaster",
                    2F, 1.125F, 1.25D, 35D, 1D, 10D, false),
            new Expect(Glyphid2Registration.GLYPHID_BRENDA.get(), "entity_glyphid_brenda",
                    2.5F, 1.75F, 2D, 250D, 1.2D, 50D, true)};

    @GameTest(template = "empty")
    public static void typesAndSpawnEggsAreRegistered(GameTestHelper helper) {
        for (Expect expect : TABLE) {
            ResourceLocation id = new ResourceLocation(HbmPort.MOD_ID, expect.id());
            if (BuiltInRegistries.ENTITY_TYPE.get(id) != expect.type()) {
                helper.fail("Glyphid type is not registered under " + id); return;
            }
            if (expect.type().getCategory() != net.minecraft.world.entity.MobCategory.MONSTER) {
                helper.fail(expect.id() + " is not a monster"); return;
            }
            String eggId = expect.id().replace("entity_", "") + "_spawn_egg";
            Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, eggId));
            if (!(item instanceof SpawnEggItem egg) || !egg.spawnsEntity(new CompoundTag(), expect.type())) {
                helper.fail("Spawn egg is missing or spawns the wrong type: " + eggId); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void attributesHitboxesAndDigValuesMatch(GameTestHelper helper) {
        for (Expect expect : TABLE) {
            EntityGlyphid mob = spawn(helper, expect.type());
            if (mob == null) { helper.fail("Could not create " + expect.id()); return; }
            if (Math.abs(mob.getMaxHealth() - expect.health()) > EPSILON
                    || Math.abs(mob.getAttributeValue(Attributes.MOVEMENT_SPEED) - expect.speed() * GlyphidStats.MOVEMENT_SCALE) > EPSILON
                    || Math.abs(mob.getAttributeValue(Attributes.ATTACK_DAMAGE) - expect.damage()) > EPSILON) {
                helper.fail(expect.id() + " attributes changed: " + mob.getMaxHealth() + " / "
                        + mob.getAttributeValue(Attributes.MOVEMENT_SPEED) + " / "
                        + mob.getAttributeValue(Attributes.ATTACK_DAMAGE)); return;
            }
            if (mob.getExperienceReward() != 5 || mob.getMobType() != MobType.ARTHROPOD) {
                helper.fail(expect.id() + " lost its xp reward or arthropod type"); return;
            }
            if (mob.fireImmune() != expect.fireImmune()) {
                helper.fail(expect.id() + " fire immunity changed"); return;
            }
            if (Math.abs(mob.getBbWidth() - expect.width()) > EPSILON
                    || Math.abs(mob.getBbHeight() - expect.height()) > EPSILON) {
                helper.fail(expect.id() + " hitbox is " + mob.getBbWidth() + " x " + mob.getBbHeight()); return;
            }
            if (Math.abs(mob.getGlyphidScale() - expect.scale()) > 1.0E-9D) {
                helper.fail(expect.id() + " scale is " + mob.getGlyphidScale()); return;
            }
            if (mob.getGlyphidArmor() != 5) { helper.fail(expect.id() + " has no armour plates"); return; }
            if (!mob.isArmorBroken(100F)) {
                helper.fail(expect.id() + " cannot break armour on a 100 damage hit"); return;
            }
            mob.discard();
        }

        EntityGlyphidNuclear nuclear = spawn(helper, Glyphid2Registration.GLYPHID_NUCLEAR.get());
        EntityGlyphidBlaster blaster = spawn(helper, Glyphid2Registration.GLYPHID_BLASTER.get());
        EntityGlyphidBrenda brenda = spawn(helper, Glyphid2Registration.GLYPHID_BRENDA.get());
        if (nuclear == null || blaster == null || brenda == null) {
            helper.fail("Could not create the stage 2 mobs"); return;
        }
        if (nuclear.getStats() != GlyphidStats.getNuclear()
                || blaster.getStats() != GlyphidStats.getBlaster()
                || brenda.getStats() != GlyphidStats.getBrenda()) {
            helper.fail("A glyphid uses the wrong stat bundle"); return;
        }
        if (nuclear.blastSize != 3 || nuclear.blastResToDig != 150
                || blaster.blastSize != 1 || blaster.blastResToDig != 125
                || brenda.blastSize != 3 || brenda.blastResToDig != 150) {
            helper.fail("Dig reach changed: " + nuclear.blastSize + "/" + nuclear.blastResToDig
                    + " " + blaster.blastSize + "/" + blaster.blastResToDig
                    + " " + brenda.blastSize + "/" + brenda.blastResToDig); return;
        }

        Zombie victim = helper.spawn(EntityType.ZOMBIE, new BlockPos(3, 2, 3));
        victim.getAttribute(Attributes.ARMOR).setBaseValue(0D);
        victim.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500D);
        victim.setHealth(500F);
        float before = victim.getHealth();
        if (!brenda.doHurtTarget(victim)) { helper.fail("Brenda did not hit"); return; }
        if (Math.abs((before - victim.getHealth()) - 50F) > EPSILON) {
            helper.fail("Brenda melee damage is " + (before - victim.getHealth())); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nuclearFuseAndDeathBuffMatch(GameTestHelper helper) {
        if (EntityGlyphidNuclear.FUSE_TICKS != 100 || EntityGlyphidNuclear.BUFF_TICK != 90
                || EntityGlyphidNuclear.BUFF_RADIUS != 8
                || EntityGlyphidNuclear.EXPLOSION_RADIUS != 25F
                || EntityGlyphidNuclear.ALLOCATOR_RESOLUTION != 24) {
            helper.fail("Nuclear constants changed"); return;
        }

        ServerLevel level = helper.getLevel();
        BlockPos base = far(level, 10, 200);
        EntityGlyphidNuclear nuclear = Glyphid2Registration.GLYPHID_NUCLEAR.get().create(level);
        EntityGlyphidScout scout = GlyphidRegistration.GLYPHID_SCOUT.get().create(level);
        if (nuclear == null || scout == null) { helper.fail("Could not create the nuclear"); return; }
        nuclear.moveTo(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D, 0F, 0F);
        scout.moveTo(base.getX() + 2.5D, base.getY(), base.getZ() + 0.5D, 0F, 0F);
        level.addFreshEntity(scout);

        nuclear.hurt(level.damageSources().genericKill(), 10_000F);
        if (nuclear.isRemoved()) { helper.fail("The nuclear was removed before its fuse"); return; }

        for (int i = 0; i < 89; i++) nuclear.tickDeath();
        if (nuclear.deathTicks != 89 || nuclear.isRemoved()
                || nuclear.hasEffect(MobEffects.HEALTH_BOOST)) {
            helper.fail("The nuclear fuse advanced wrongly at 89 ticks"); return;
        }

        nuclear.tickDeath();
        MobEffectInstance boost = nuclear.getEffect(MobEffects.HEALTH_BOOST);
        MobEffectInstance fire = nuclear.getEffect(MobEffects.FIRE_RESISTANCE);
        if (nuclear.deathTicks != 90 || boost == null || boost.getDuration() != 20
                || boost.getAmplifier() != 6 || fire == null || fire.getDuration() != 15 * 20
                || fire.getAmplifier() != 1) {
            helper.fail("The original tick-90 death buff is missing"); return;
        }

        for (int i = 90; i < 99; i++) nuclear.tickDeath();
        if (nuclear.isRemoved()) { helper.fail("The nuclear exploded before tick 100"); return; }
        nuclear.tickDeath();
        if (!nuclear.isRemoved()) { helper.fail("The nuclear survived its fuse"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nuclearExplosionCratersAndDamages(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = far(level, 12, 200);
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                level.setBlockAndUpdate(centre.offset(x, -1, z), Blocks.STONE.defaultBlockState());
            }
        }
        BlockPos target = centre.offset(10, 0, 0);
        level.setBlockAndUpdate(target, Blocks.STONE.defaultBlockState());
        BlockPos untouched = centre.offset(40, 0, 0);
        level.setBlockAndUpdate(untouched, Blocks.STONE.defaultBlockState());

        Zombie victim = EntityType.ZOMBIE.create(level);
        if (victim == null) { helper.fail("Could not create the victim"); return; }
        victim.moveTo(centre.getX() + 4.5D, centre.getY(), centre.getZ() + 0.5D, 0F, 0F);
        victim.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1_000D);
        victim.setHealth(1_000F);
        victim.getAttribute(Attributes.ARMOR).setBaseValue(0D);
        level.addFreshEntity(victim);

        EntityGlyphidNuclear nuclear = Glyphid2Registration.GLYPHID_NUCLEAR.get().create(level);
        if (nuclear == null) { helper.fail("Could not create the nuclear"); return; }
        nuclear.moveTo(centre.getX() + 0.5D, centre.getY(), centre.getZ() + 0.5D, 0F, 0F);
        nuclear.hurt(level.damageSources().genericKill(), 10_000F);
        for (int i = 0; i < 100; i++) nuclear.tickDeath();

        if (!level.getBlockState(target).isAir()) {
            helper.fail("The radius 25 explosion did not remove a block ten blocks away"); return;
        }
        if (!level.getBlockState(untouched).is(Blocks.STONE)) {
            helper.fail("The explosion reached beyond its radius"); return;
        }
        float health = victim.getHealth();
        if (health >= 1_000F || health <= 0F) {
            helper.fail("The explosion dealt no entity damage: " + health); return;
        }

        // The infected subtype keeps the crater and only runs the entity processor.
        BlockPos infectedCentre = far(level, 13, 200);
        BlockPos infectedBlock = infectedCentre.offset(5, 0, 0);
        level.setBlockAndUpdate(infectedBlock, Blocks.STONE.defaultBlockState());
        EntityGlyphidNuclear infected = Glyphid2Registration.GLYPHID_NUCLEAR.get().create(level);
        if (infected == null) { helper.fail("Could not create the infected nuclear"); return; }
        infected.setSubtype(EntityGlyphid.TYPE_INFECTED);
        infected.moveTo(infectedCentre.getX() + 0.5D, infectedCentre.getY(), infectedCentre.getZ() + 0.5D, 0F, 0F);
        infected.hurt(level.damageSources().genericKill(), 10_000F);
        for (int i = 0; i < 100; i++) infected.tickDeath();
        if (!level.getBlockState(infectedBlock).is(Blocks.STONE)) {
            helper.fail("The infected nuclear destroyed blocks"); return;
        }
        if (!infected.isRemoved()) { helper.fail("The infected nuclear survived"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blasterFiresTheOriginalSalvo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = far(level, 14, 200);
        level.setBlockAndUpdate(base.below(), Blocks.STONE.defaultBlockState());
        EntityGlyphidBlaster blaster = Glyphid2Registration.GLYPHID_BLASTER.get().create(level);
        Zombie target = EntityType.ZOMBIE.create(level);
        if (blaster == null || target == null) { helper.fail("Could not create the blaster"); return; }
        blaster.moveTo(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D, 0F, 0F);
        target.moveTo(base.getX() + 10.5D, base.getY(), base.getZ() + 0.5D, 0F, 0F);
        level.addFreshEntity(target);
        level.addFreshEntity(blaster);
        blaster.setTarget(target);

        if (blaster.getBombDamage() != 15F || blaster.getBombCount() != 10
                || blaster.getSpreadMult() != 0.5F || blaster.getV0() != 1.25D) {
            helper.fail("Blaster salvo values changed"); return;
        }

        blaster.setNoAi(true);
        blaster.lastTarget = target;
        blaster.lastX = target.getX();
        blaster.lastY = target.getY();
        blaster.lastZ = target.getZ();
        blaster.fireSalvo(target);

        List<GlyphidAcidBombEntity> bombs = level.getEntitiesOfClass(GlyphidAcidBombEntity.class,
                new AABB(base).inflate(8D));
        if (bombs.size() != 10) {
            helper.fail("The blaster fired " + bombs.size() + " bombs instead of 10 (tick "
                    + blaster.tickCount + ", target " + blaster.getTarget() + ", removed "
                    + blaster.isRemoved() + ")"); return;
        }
        for (GlyphidAcidBombEntity bomb : bombs) {
            if (bomb.damage != 15F) { helper.fail("A blaster bomb deals " + bomb.damage); return; }
        }
        for (GlyphidAcidBombEntity bomb : bombs) bomb.discard();
        blaster.discard();
        target.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void brendaDeathLeavesPheromonesAndGrunts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = far(level, 15, 200);
        EntityGlyphidBrenda brenda = Glyphid2Registration.GLYPHID_BRENDA.get().create(level);
        if (brenda == null) { helper.fail("Could not create Brenda"); return; }
        brenda.moveTo(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D, 0F, 0F);
        level.addFreshEntity(brenda);
        brenda.hurt(level.damageSources().genericKill(), 10_000F);

        AABB area = new AABB(base).inflate(12D);
        List<GlyphidAcidMistEntity> mists = level.getEntitiesOfClass(GlyphidAcidMistEntity.class, area);
        if (mists.size() != 1) { helper.fail("Brenda left " + mists.size() + " mists"); return; }
        GlyphidAcidMistEntity mist = mists.get(0);
        if (!mist.isPheromone() || mist.getDuration() != 80
                || Math.abs(mist.getBbWidth() - 14F) > EPSILON
                || Math.abs(mist.getBbHeight() - 6F) > EPSILON) {
            helper.fail("The pheromone mist is wrong: " + mist.isPheromone() + " / "
                    + mist.getDuration() + " / " + mist.getBbWidth() + " x " + mist.getBbHeight());
            return;
        }
        int grunts = level.getEntitiesOfClass(EntityGlyphid.class, area,
                bug -> bug.getClass() == EntityGlyphid.class).size();
        if (grunts != 12) { helper.fail("Brenda spawned " + grunts + " grunts instead of 12"); return; }

        EntityGlyphid buffed = GlyphidRegistration.GLYPHID.get().create(level);
        if (buffed == null) { helper.fail("Could not create the buff target"); return; }
        buffed.moveTo(mist.getX(), mist.getY(), mist.getZ(), 0F, 0F);
        level.addFreshEntity(buffed);
        mist.tick();

        int[][] expected = {
                {60 * 20, 1}, {60 * 20, 1}, {2 * 20, 0}, {60 * 20, 0}, {60 * 20, 1}, {60 * 20, 0}};
        net.minecraft.world.effect.MobEffect[] effects = {
                MobEffects.MOVEMENT_SPEED, MobEffects.DIG_SPEED, MobEffects.REGENERATION,
                MobEffects.DAMAGE_RESISTANCE, MobEffects.DAMAGE_BOOST, MobEffects.FIRE_RESISTANCE};
        for (int i = 0; i < effects.length; i++) {
            MobEffectInstance effect = buffed.getEffect(effects[i]);
            if (effect == null || effect.getDuration() != expected[i][0]
                    || effect.getAmplifier() != expected[i][1]) {
                helper.fail("Pheromone effect " + i + " changed"); return;
            }
        }

        for (EntityGlyphid bug : level.getEntitiesOfClass(EntityGlyphid.class, area,
                bug -> bug.getClass() == EntityGlyphid.class || bug == brenda)) bug.discard();
        mist.discard();
        buffed.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hiveBlocksLootAndSpawnerWaveMatch(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        String[] ids = {"glyphid_base", "glyphid_base_infested", "glyphid_base_rad",
                "glyphid_spawner", "glyphid_spawner_infested", "glyphid_spawner_rad"};
        Block[] blocks = {Glyphid2Registration.GLYPHID_BASE.get(),
                Glyphid2Registration.GLYPHID_BASE_INFESTED.get(),
                Glyphid2Registration.GLYPHID_BASE_RAD.get(),
                Glyphid2Registration.GLYPHID_SPAWNER.get(),
                Glyphid2Registration.GLYPHID_SPAWNER_INFESTED.get(),
                Glyphid2Registration.GLYPHID_SPAWNER_RAD.get()};
        for (int i = 0; i < ids.length; i++) {
            if (BuiltInRegistries.BLOCK.get(new ResourceLocation(HbmPort.MOD_ID, ids[i])) != blocks[i]) {
                helper.fail("Hive block is not registered: " + ids[i]); return;
            }
            if (Math.abs(blocks[i].defaultDestroyTime() - 0.5F) > EPSILON
                    || blocks[i].getExplosionResistance() != 0F) {
                helper.fail(ids[i] + " hardness/resistance changed: "
                        + blocks[i].defaultDestroyTime() + " / " + blocks[i].getExplosionResistance());
                return;
            }
            Item item = BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, ids[i]));
            if (!(item instanceof net.minecraft.world.item.BlockItem)) {
                helper.fail(ids[i] + " has no block item"); return;
            }
        }

        // Exact original loot: base drops nothing, the spawner 1-3 eggs plus the fortune level.
        BlockState baseState = Glyphid2Registration.GLYPHID_BASE.get().defaultBlockState();
        if (!Glyphid2Registration.GLYPHID_BASE.get().getDrops(baseState,
                new LootParams.Builder(level)).isEmpty()) {
            helper.fail("The hive wall dropped an item"); return;
        }
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        pick.enchant(Enchantments.BLOCK_FORTUNE, 2);
        BlockState spawnerState = Glyphid2Registration.GLYPHID_SPAWNER.get().defaultBlockState();
        List<ItemStack> drops = Glyphid2Registration.GLYPHID_SPAWNER.get().getDrops(spawnerState,
                new LootParams.Builder(level).withParameter(LootContextParams.TOOL, pick));
        if (drops.size() != 1 || !drops.get(0).is(GlyphidRegistration.EGG_GLYPHID.get())
                || drops.get(0).getCount() < 3 || drops.get(0).getCount() > 5) {
            helper.fail("Spawner loot changed: " + drops); return;
        }

        BlockPos base = far(level, 16, 250);
        // Every glyphid of the wave lands at a gaussian offset around the spawner and is dropped if it collides
        // with terrain, so a wall of stone beside the hive made the wave size depend on the seed: clear the area.
        for (BlockPos cell : BlockPos.betweenClosed(base.offset(-14, -2, -14), base.offset(14, 8, 14))) {
            level.setBlock(cell, Blocks.AIR.defaultBlockState(), 2 | 16);
        }
        // The original spawnMax counts every loaded glyphid; clear the leftovers of the other
        // game tests so this wave starts from an empty hive, like a fresh server would.
        List<Entity> loaded = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) loaded.add(entity);
        for (Entity entity : loaded) {
            if (entity instanceof EntityGlyphid) entity.discard();
        }
        level.setBlockAndUpdate(base.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(base, Glyphid2Registration.GLYPHID_SPAWNER.get().defaultBlockState());
        if (!(level.getBlockEntity(base) instanceof GlyphidSpawnerBlockEntity spawner)) {
            helper.fail("The spawner has no block entity"); return;
        }
        if (spawner.variant() != 0 || !spawner.initialSpawn) {
            helper.fail("The spawner block entity starts in the wrong state"); return;
        }
        EntityGlyphid probe = GlyphidRegistration.GLYPHID.get().create(level);
        if (probe == null) { helper.fail("Could not create the probe"); return; }
        probe.moveTo(base.getX() + 0.5D, base.getY() + 2, base.getZ() + 0.5D, 0F, 0F);
        if (!spawner.canSpawnHere(probe)) {
            helper.fail("The spawner rejects an empty hive column at " + base); return;
        }
        spawner.tick();
        AABB waveArea = new AABB(base).inflate(12D);
        List<EntityGlyphid> wave = level.getEntitiesOfClass(EntityGlyphid.class, waveArea);
        if (wave.size() < 6) {
            helper.fail("The spawner produced " + wave.size() + " glyphids"); return;
        }
        if (spawner.initialSpawn) { helper.fail("The spawner did not clear initialSpawn"); return; }
        for (EntityGlyphid bug : wave) bug.discard();
        level.removeBlock(base, false);

        // The deterministic swarm: soot 0 can only produce grunts (every other type has a
        // minimum soot of at least 1) and the subtype is applied from the block metadata.
        GlyphidSpawnerBlockEntity swarm = new GlyphidSpawnerBlockEntity(base,
                Glyphid2Registration.GLYPHID_SPAWNER.get().defaultBlockState());
        swarm.setLevel(level);
        List<EntityGlyphid> normal = swarm.createSwarm(0F, 0, new Random(0));
        if (normal.size() < 6 || normal.size() > 13) {
            helper.fail("The soot-0 swarm size is " + normal.size()); return;
        }
        for (EntityGlyphid bug : normal) {
            if (bug.getClass() != EntityGlyphid.class || bug.getSubtype() != EntityGlyphid.TYPE_NORMAL) {
                helper.fail("A soot-0 swarm entry is not a normal grunt"); return;
            }
            bug.discard();
        }
        List<EntityGlyphid> infected = swarm.createSwarm(0F, 1, new Random(0));
        for (EntityGlyphid bug : infected) {
            if (bug.getSubtype() != EntityGlyphid.TYPE_INFECTED) {
                helper.fail("An infested swarm entry is not infected"); return;
            }
            bug.discard();
        }
        List<EntityGlyphid> rich = swarm.createSwarm(100F, 0, new Random(0));
        for (EntityGlyphid bug : rich) {
            if (!(bug instanceof EntityGlyphidBombardier || bug instanceof EntityGlyphidBrawler
                    || bug instanceof EntityGlyphidDigger || bug instanceof EntityGlyphidBlaster
                    || bug instanceof EntityGlyphidBehemoth || bug instanceof EntityGlyphidBrenda
                    || bug instanceof EntityGlyphidNuclear) && bug.getClass() != EntityGlyphid.class) {
                helper.fail("The spawn table produced an unknown glyphid: " + bug.getClass()); return;
            }
            bug.discard();
        }

        BlockPos infestedBase = far(level, 17, 250);
        level.setBlockAndUpdate(infestedBase.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(infestedBase,
                Glyphid2Registration.GLYPHID_SPAWNER_INFESTED.get().defaultBlockState());
        if (!(level.getBlockEntity(infestedBase) instanceof GlyphidSpawnerBlockEntity infestedSpawner)) {
            helper.fail("The infested spawner has no block entity"); return;
        }
        if (infestedSpawner.variant() != 1) {
            helper.fail("The infested spawner variant is " + infestedSpawner.variant()); return;
        }
        infestedSpawner.tick();
        List<EntityGlyphid> infestedWave = level.getEntitiesOfClass(EntityGlyphid.class,
                new AABB(infestedBase).inflate(12D));
        if (infestedWave.isEmpty()) { helper.fail("The infested spawner produced nothing"); return; }
        for (EntityGlyphid bug : infestedWave) {
            if (bug.getSubtype() != EntityGlyphid.TYPE_INFECTED) {
                helper.fail("An infested spawner wave is not infected"); return;
            }
            bug.discard();
        }
        level.removeBlock(infestedBase, false);

        BlockPos radioactiveBase = far(level, 21, 250);
        level.setBlockAndUpdate(radioactiveBase.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(radioactiveBase,
                Glyphid2Registration.GLYPHID_SPAWNER_RAD.get().defaultBlockState());
        if (!(level.getBlockEntity(radioactiveBase) instanceof GlyphidSpawnerBlockEntity radioactiveSpawner)) {
            helper.fail("The radioactive spawner has no block entity"); return;
        }
        if (radioactiveSpawner.variant() != 2) {
            helper.fail("The radioactive spawner variant is " + radioactiveSpawner.variant()); return;
        }
        radioactiveSpawner.tick();
        List<EntityGlyphid> radioactiveWave = level.getEntitiesOfClass(EntityGlyphid.class,
                new AABB(radioactiveBase).inflate(12D));
        if (radioactiveWave.isEmpty()) { helper.fail("The radioactive spawner produced nothing"); return; }
        for (EntityGlyphid bug : radioactiveWave) {
            if (bug.getSubtype() != EntityGlyphid.TYPE_RADIOACTIVE) {
                helper.fail("A radioactive spawner wave is not radioactive"); return;
            }
            bug.discard();
        }
        level.removeBlock(radioactiveBase, false);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hiveSchematicAndScoutExpansionMatch(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos normal = far(level, 18, 250);
        GlyphidHive.generateSmall(level, normal.getX(), normal.getY(), normal.getZ(),
                net.minecraft.util.RandomSource.create(0), false, true);
        int baseBlocks = 0;
        int spawners = 0;
        int nonAir = 0;
        for (int x = -5; x <= 5; x++) {
            for (int y = -2; y <= 2; y++) {
                for (int z = -5; z <= 5; z++) {
                    BlockState state = level.getBlockState(normal.offset(x, y, z));
                    if (state.isAir()) continue;
                    nonAir++;
                    if (state.getBlock() instanceof GlyphidBaseBlock) baseBlocks++;
                    if (state.getBlock() instanceof GlyphidSpawnerBlock) spawners++;
                }
            }
        }
        if (nonAir != 229) { helper.fail("The hive generated " + nonAir + " blocks instead of 229"); return; }
        if (baseBlocks == 0 || spawners == 0) {
            helper.fail("The hive has no wall or no spawner: " + baseBlocks + " / " + spawners); return;
        }

        BlockPos infected = far(level, 19, 250);
        GlyphidHive.generateSmall(level, infected.getX(), infected.getY(), infected.getZ(),
                net.minecraft.util.RandomSource.create(1), true, false);
        for (int x = -5; x <= 5; x++) {
            for (int y = -2; y <= 2; y++) {
                for (int z = -5; z <= 5; z++) {
                    BlockState state = level.getBlockState(infected.offset(x, y, z));
                    if (state.isAir() || state.is(Blocks.SKELETON_SKULL)
                            || state.is(com.hbm.port.block.ladders.LaddersRegistration.LOOT.get())) continue;
                    if (!(state.getBlock() instanceof GlyphidBaseBlock)
                            && !(state.getBlock() instanceof GlyphidSpawnerBlock)) {
                        helper.fail("The infested hive placed " + state); return;
                    }
                    if (state.is(Glyphid2Registration.GLYPHID_BASE.get())
                            || state.is(Glyphid2Registration.GLYPHID_SPAWNER.get())) {
                        helper.fail("The infested hive used a normal subtype"); return;
                    }
                }
            }
        }

        // Scout expansion: a flat platform, a shrunk search radius, then the original timer.
        BlockPos centre = far(level, 20, 250);
        for (int x = -10; x <= 10; x++) {
            for (int z = -10; z <= 10; z++) {
                level.setBlockAndUpdate(centre.offset(x, -1, z), Blocks.STONE.defaultBlockState());
            }
        }
        EntityGlyphidScout scout = GlyphidRegistration.GLYPHID_SCOUT.get().create(level);
        if (scout == null) { helper.fail("Could not create the scout"); return; }
        scout.moveTo(centre.getX() + 0.5D, centre.getY(), centre.getZ() + 0.5D, 0F, 0F);
        level.addFreshEntity(scout);
        scout.setNoAi(true);
        scout.hasHome = true;
        scout.homeX = centre.getX();
        scout.homeY = centre.getY();
        scout.homeZ = centre.getZ();
        scout.scoutingRange = 4;
        scout.minDistanceToHive = 0;
        scout.setCurrentTask(EntityGlyphid.TASK_BUILD_HIVE, null);

        boolean expanded = false;
        for (int i = 0; i < 20 && !expanded; i++) expanded = scout.expandHive();
        if (!expanded) { helper.fail("The scout never found a hive spot"); return; }
        if (scout.getWaypoint() == null || scout.getWaypoint().radius != 5) {
            helper.fail("The scout nest waypoint is missing or has the wrong radius"); return;
        }
        // tick() sets this when it calls expandHive; the test called it directly.
        scout.hasTarget = true;

        scout.moveTo(scout.getWaypoint().getX(), scout.getWaypoint().getY() + 1,
                scout.getWaypoint().getZ(), 0F, 0F);
        scout.tickHiveBuild();
        if (scout.timer != 1) {
            helper.fail("The hive timer is " + scout.timer + " (task " + scout.getCurrentTask()
                    + ", atDestination " + scout.isAtDestination() + ", waypoint " + scout.getWaypoint()
                    + ", position " + scout.position() + ", task position " + scout.taskX + "/"
                    + scout.taskY + "/" + scout.taskZ + ", canBuild " + scout.canBuildHiveHere() + ")");
            return;
        }
        MobEffectInstance slow = scout.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        if (slow == null || slow.getDuration() != 40 * 20 || slow.getAmplifier() != 10) {
            helper.fail("The hive build slow-down changed"); return;
        }

        scout.timer = 4;
        scout.tickHiveBuild();
        if (!scout.isRemoved()) { helper.fail("The scout did not finish the hive"); return; }
        int built = 0;
        for (int x = -5; x <= 5; x++) {
            for (int y = -2; y <= 2; y++) {
                for (int z = -5; z <= 5; z++) {
                    BlockState state = level.getBlockState(scout.blockPosition().offset(x, y, z));
                    if (state.getBlock() instanceof GlyphidBaseBlock
                            || state.getBlock() instanceof GlyphidSpawnerBlock) built++;
                }
            }
        }
        if (built < 200) { helper.fail("The scout built only " + built + " hive blocks"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void hiveStateSurvivesNbt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(POS);
        GlyphidSpawnerBlockEntity spawner = new GlyphidSpawnerBlockEntity(pos,
                Glyphid2Registration.GLYPHID_SPAWNER.get().defaultBlockState());
        spawner.initialSpawn = false;
        CompoundTag tag = spawner.saveWithoutMetadata();

        GlyphidSpawnerBlockEntity copy = new GlyphidSpawnerBlockEntity(pos,
                Glyphid2Registration.GLYPHID_SPAWNER.get().defaultBlockState());
        copy.load(tag);
        if (copy.initialSpawn) { helper.fail("The spawner initialSpawn flag did not survive NBT"); return; }

        GlyphidAcidMistEntity mist = GlyphidRegistration.ACID_MIST.get().create(level);
        if (mist == null) { helper.fail("Could not create the mist"); return; }
        mist.setPheromone();
        mist.setArea(14F, 6F);
        CompoundTag mistTag = new CompoundTag();
        mist.saveWithoutId(mistTag);
        GlyphidAcidMistEntity mistCopy = GlyphidRegistration.ACID_MIST.get().create(level);
        if (mistCopy == null) { helper.fail("Could not create the mist copy"); return; }
        mistCopy.load(mistTag);
        if (!mistCopy.isPheromone() || Math.abs(mistCopy.getBbWidth() - 14F) > EPSILON) {
            helper.fail("The pheromone mist type did not survive NBT"); return;
        }
        mist.discard();
        mistCopy.discard();
        helper.succeed();
    }

    /**
     * Far test position, chunk centred so that a hive (11 wide), a platform (21 wide) and the
     * gaussian spawn offsets stay in the same or the pre-loaded neighbour chunks. The nine
     * surrounding chunks are force-loaded before the test entities are created, otherwise
     * 1.20.1 keeps the entities pending and {@code getEntitiesOfClass} cannot see them.
     */
    private static BlockPos far(ServerLevel level, int index, int y) {
        BlockPos pos = new BlockPos(FAR_BASE + index * FAR_STEP + 8, y, FAR_BASE + 8);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                level.getChunkAt(new BlockPos(pos.getX() + dx * 16, y, pos.getZ() + dz * 16));
            }
        }
        return pos;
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
