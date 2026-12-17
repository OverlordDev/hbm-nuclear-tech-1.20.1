package com.hbm.port.entity.mob2;

import com.hbm.port.HbmPort;
import com.hbm.port.block.rad2.Rad2Registration;
import com.hbm.port.material.armor.mask.GasMaskFilters;
import com.hbm.port.radiation.EntityRadiation;
import com.hbm.port.radiation.EntityRadiationHandler;
import com.hbm.port.radiation.RadiationContamination;
import com.hbm.port.radiation.RadiationData;
import com.hbm.port.sound.HbmSounds;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.BulletMK4Entity;
import com.hbm.port.weapon.grenade.EntityGrenadeUniversal;
import com.hbm.port.weapon.grenade.GrenadeFilling;
import com.hbm.port.weapon.grenade.GrenadeFuze;
import com.hbm.port.weapon.grenade.ItemGrenadeUniversal;
import com.hbm.port.item.bobmazon.BobmazonOffers;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Mob2GameTests {
    private static final float EPS = 1.0E-4F;
    private static final BlockPos CENTER = new BlockPos(2, 2, 2);

    private static ResourceLocation id(String path) {
        return new ResourceLocation(HbmPort.MOD_ID, path);
    }

    private static void platform(GameTestHelper h) {
        for (int x = 1; x <= 5; x++) for (int z = 1; z <= 5; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
    }

    private static List<ItemEntity> drops(GameTestHelper h, BlockPos around) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(h.absolutePos(around)).inflate(5.0D));
    }

    private static int countItem(List<ItemEntity> drops, String id) {
        Item item = Mob2Hooks.item(id);
        int n = 0;
        if (item == null) return 0;
        for (ItemEntity e : drops) if (e.getItem().is(item)) n += e.getItem().getCount();
        return n;
    }

    private static byte[] resource(String path) throws Exception {
        try (InputStream in = Mob2GameTests.class.getResourceAsStream(path)) {
            if (in == null) throw new IllegalStateException("missing " + path);
            return in.readAllBytes();
        }
    }

    private static String hex(byte[] bytes) throws Exception {
        StringBuilder sb = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(bytes)) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    @GameTest(template = "empty", batch = "mobs2")
    public static void registrationIdsSizesAttributesAndEggs(GameTestHelper h) {
        Object[][] types = {
                {"entity_mob_mask_man", Mob2Registration.MASK_MAN.get(), 2.0F, 5.0F, MobCategory.MONSTER},
                {"entity_fucc_a_ducc", Mob2Registration.DUCK.get(), 0.4F, 0.7F, MobCategory.CREATURE},
                {"entity_elder_one", Mob2Registration.QUACKOS.get(), 7.5F, 17.5F, MobCategory.CREATURE},
                {"entity_pigeon", Mob2Registration.PIGEON.get(), 0.5F, 1.0F, MobCategory.CREATURE},
                {"entity_ntm_fbi", Mob2Registration.FBI.get(), 0.6F, 1.8F, MobCategory.MONSTER},
                {"entity_ntm_fbi_drone", Mob2Registration.FBI_DRONE.get(), 0.6F, 1.8F, MobCategory.MONSTER},
                {"entity_ntm_radiation_blaze", Mob2Registration.RAD_BEAST.get(), 0.6F, 1.8F, MobCategory.MONSTER},
                {"entity_plastic_bag", Mob2Registration.PLASTIC_BAG.get(), 0.45F, 0.45F, MobCategory.WATER_CREATURE},
                {"entity_ntm_undead_soldier", Mob2Registration.UNDEAD_SOLDIER.get(), 0.6F, 1.8F, MobCategory.MONSTER},
                {"entity_ntm_ghost", Mob2Registration.GHOST.get(), 0.6F, 1.8F, MobCategory.CREATURE},
                {"entity_mass", Mob2Registration.MASS.get(), 3.0F, 3.0F, MobCategory.MONSTER},
                {"entity_ntm_siege_laser", Mob2Registration.SIEGE_LASER.get(), 0.25F, 0.25F, MobCategory.MISC},
                {"entity_mob_hunter_chopper", Mob2Registration.HUNTER_CHOPPER.get(), 8.25F, 3.0F, MobCategory.MONSTER},
                {"entity_ntm_ufo", Mob2Registration.UFO.get(), 15.0F, 4.0F, MobCategory.MONSTER},
                {"entity_chopper_mine", Mob2Registration.CHOPPER_MINE.get(), 12.0F, 12.0F, MobCategory.MISC},
                {"entity_boxcar", Mob2Registration.BOXCAR.get(), 0.25F, 0.25F, MobCategory.MISC},
                {"entity_torpedo", Mob2Registration.TORPEDO.get(), 0.25F, 0.25F, MobCategory.MISC},
                {"entity_duchessgambit", Mob2Registration.DUCHESS_GAMBIT.get(), 0.25F, 0.25F, MobCategory.MISC}};
        for (Object[] row : types) {
            EntityType<?> type = (EntityType<?>) row[1];
            if (BuiltInRegistries.ENTITY_TYPE.get(id((String) row[0])) != type) {
                h.fail("Entity id mismatch: " + row[0]); return;
            }
            var d = type.getDimensions();
            if (Math.abs(d.width - (Float) row[2]) > EPS || Math.abs(d.height - (Float) row[3]) > EPS
                    || type.getCategory() != row[4]) {
                h.fail("Size/category mismatch for " + row[0]); return;
            }
        }
        EntityMaskMan mask = Mob2Registration.MASK_MAN.get().create(h.getLevel());
        if (mask == null || mask.getMaxHealth() != 1000F || mask.getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue() != 0.25D
                || mask.getAttribute(Attributes.ATTACK_DAMAGE).getBaseValue() != 15D
                || mask.getAttribute(Attributes.FOLLOW_RANGE).getBaseValue() != 100D
                || mask.getAttribute(Attributes.KNOCKBACK_RESISTANCE).getBaseValue() != 1D) {
            h.fail("MaskMan attributes differ"); return;
        }
        EntityRADBeast rad = Mob2Registration.RAD_BEAST.get().create(h.getLevel());
        if (rad == null || rad.getMaxHealth() != 120F || rad.getAttribute(Attributes.ATTACK_DAMAGE).getBaseValue() != 16D
                || rad.getAttribute(Attributes.ARMOR).getBaseValue() != 8D) {
            h.fail("RADBeast attributes differ"); return;
        }
        EntityFBI fbi = Mob2Registration.FBI.get().create(h.getLevel());
        if (fbi == null || fbi.getAttribute(Attributes.ARMOR).getBaseValue() != 20D
                || fbi.getAttribute(Attributes.KNOCKBACK_RESISTANCE).getBaseValue() != 0.5D
                || fbi.getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue() != 0.3D) {
            h.fail("FBI attributes differ"); return;
        }
        EntityFBIDrone drone = Mob2Registration.FBI_DRONE.get().create(h.getLevel());
        EntityUFO ufo = Mob2Registration.UFO.get().create(h.getLevel());
        EntityHunterChopper chopper = Mob2Registration.HUNTER_CHOPPER.get().create(h.getLevel());
        EntityUndeadSoldier soldier = Mob2Registration.UNDEAD_SOLDIER.get().create(h.getLevel());
        if (drone == null || drone.getMaxHealth() != 35F || ufo == null
                || ufo.getAttribute(Attributes.MAX_HEALTH).getBaseValue() != 20000D
                || chopper == null || chopper.getMaxHealth() != 750F || soldier == null
                || soldier.getAttribute(Attributes.ATTACK_DAMAGE).getBaseValue() != 5D
                || soldier.getAttribute(Attributes.FOLLOW_RANGE).getBaseValue() != 40D) {
            h.fail("Flying/undead attributes differ: drone=" + (drone == null ? "null" : drone.getMaxHealth())
                    + " ufo=" + (ufo == null ? "null" : ufo.getAttribute(Attributes.MAX_HEALTH).getBaseValue())
                    + " chopper=" + (chopper == null ? "null" : chopper.getMaxHealth())
                    + " soldierAtk=" + (soldier == null ? "null" : soldier.getAttribute(Attributes.ATTACK_DAMAGE).getBaseValue())
                    + " soldierFollow=" + (soldier == null ? "null" : soldier.getAttribute(Attributes.FOLLOW_RANGE).getBaseValue()));
            return;
        }
        EntityGhost ghost = Mob2Registration.GHOST.get().create(h.getLevel());
        EntityPigeon pigeon = Mob2Registration.PIGEON.get().create(h.getLevel());
        if (ghost == null || ghost.getMaxHealth() != 8F || ghost.getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue() != 0.2D
                || pigeon == null || pigeon.getMaxHealth() != 20F) {
            h.fail("Ghost/pigeon attributes differ"); return;
        }
        Object[][] eggs = {
                {"mask_man_spawn_egg", 0x818572, 0xC7C1B7}, {"duck_spawn_egg", 0xd0d0d0, 0xFFBF00},
                {"elder_one_spawn_egg", 0xd0d0d0, 0xFFBF00}, {"pigeon_spawn_egg", 0xC8C9CD, 0x858894},
                {"fbi_spawn_egg", 0x008000, 0x404040}, {"fbi_drone_spawn_egg", 0x008000, 0x404040},
                {"radiation_blaze_spawn_egg", 0x303030, 0x008000}, {"plastic_bag_spawn_egg", 0xd0d0d0, 0x808080},
                {"undead_soldier_spawn_egg", 0x749F30, 0x6C5B44}, {"hunter_chopper_spawn_egg", 0x000020, 0x2D2D72}};
        for (Object[] egg : eggs) {
            Item item = BuiltInRegistries.ITEM.get(id((String) egg[0]));
            if (!(item instanceof SpawnEggItem spawnEgg) || spawnEgg.getColor(0) != (Integer) egg[1]
                    || spawnEgg.getColor(1) != (Integer) egg[2]) {
                h.fail("Spawn egg mismatch: " + egg[0]); return;
            }
        }
        Item duck = BuiltInRegistries.ITEM.get(id("spawn_duck"));
        if (duck != Mob2Registration.SPAWN_DUCK.get() || new ItemStack(duck).getMaxStackSize() != 16
                || !(duck instanceof ItemSpawnMob)) {
            h.fail("spawn_duck item mismatch"); return;
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "mobs2")
    public static void assetsTexturesModelsAndLangFragments(GameTestHelper h) throws Exception {
        String[][] files = {
                {"textures/entity/maskman.png", "4458", "b79df4cb0391d172"},
                {"textures/entity/iou.png", "3723", "d45c4d4b9686c0fc"},
                {"textures/entity/chopper.png", "1073", "42a7bccd806c91f3"},
                {"textures/entity/duck.png", "420", "dff1082552260b59"},
                {"textures/entity/pigeon.png", "771", "44cd87e02baabff3"},
                {"textures/entity/plasticbag.png", "567", "def6396bc29c5ac5"},
                {"textures/entity/fbi.png", "2331", "8ad0808f3a95f8b2"},
                {"textures/entity/radbeast.png", "624", "7de1b541eb1db9f3"},
                {"textures/entity/ghost.png", "1864", "a51e3625da2cc5a7"},
                {"textures/entity/ufo.png", "1602", "3cbeed87e2953111"},
                {"textures/entity/quadcopter.png", "334", "23b82bc457defbc9"},
                {"textures/entity/mass.png", "6386", "dd302dac2fed0803"},
                {"textures/models/boxcar.png", "39171", "e6a627b1ef128801"},
                {"textures/models/duchessgambit.png", "75285", "7a695f302208c084"},
                {"textures/models/weapons/torpedo.png", "632", "6e3b265805a02744"},
                {"textures/models/modelm65blaze.png", "758", "a0b3f9f6b34b51af"},
                {"textures/models/chopperbomb.png", "404", "96aa291efb807bb5"},
                {"textures/item/spawn_duck.png", "317", "8230e0df0c75f3a1"},
                {"models/mobs/maskman.obj", "94941", "bbca18b61ec20e96"},
                {"models/mobs/mass.obj", "39146", "7053bce257a1db77"},
                {"models/mobs/plasticbag.obj", "2500", "d7dcd10613d9b840"},
                {"models/mobs/ufo.obj", "291291", "67abcd6f1e881000"},
                {"models/mobs/quadcopter.obj", "9465", "f05ef012ebe27274"},
                {"models/boxcar.obj", "116030", "d97872b0e730366b"},
                {"models/duchessgambit.obj", "49979", "24e6384e11fe8094"},
                {"models/weapons/torpedo.obj", "63745", "dccb76b005e0a85c"}};
        for (String[] f : files) {
            byte[] bytes = resource("/assets/hbm/" + f[0]);
            if (bytes.length != Integer.parseInt(f[1]) || !hex(bytes).startsWith(f[2])) {
                h.fail("Asset differs from original: " + f[0]); return;
            }
        }
        Path root = Files.isDirectory(Path.of("merge")) ? Path.of("") : Path.of("..");
        String[] codes = {"de_de", "en_us", "fr_fr", "it_it", "ja_jp", "pl_pl", "pt_br", "ru_ru", "uk_ua", "zh_cn"};
        for (String code : codes) {
            String json = Files.readString(root.resolve("merge/mobs2/lang_" + code + ".json"), StandardCharsets.UTF_8);
            if (!json.contains("entity.hbm.entity_mob_mask_man.name")
                    || !json.contains("entity.hbm.entity_chopper_mine.name")
                    || !json.contains("item.hbm.spawn_duck")
                    || !json.contains("item.hbm.mask_man_spawn_egg")) {
                h.fail("Lang fragment missing keys for " + code); return;
            }
        }
        String en = Files.readString(root.resolve("merge/mobs2/lang_en_us.json"), StandardCharsets.UTF_8);
        if (!en.contains("Quackos The Elder One") || !en.contains("Golden Egg")
                || !en.contains("Martian Invasion Ship") || !en.contains("Meltdown Elemental")) {
            h.fail("en_us lang fragment lost original names"); return;
        }
        if (!new String(resource("/assets/hbm/models/item/spawn_duck.json"), StandardCharsets.UTF_8)
                .contains("hbm:item/spawn_duck")) {
            h.fail("spawn_duck item model missing"); return;
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "mobs2")
    public static void maskmanResistancesEggAndDrops(GameTestHelper h) {
        platform(h);
        ServerLevel level = h.getLevel();
        Player player = h.makeMockSurvivalPlayer();
        EntityMaskMan man = h.spawn(Mob2Registration.MASK_MAN.get(), CENTER);
        man.setNoAi(true);
        if (man.modifyIncomingDamage(level.damageSources().inFire(), 80F) != 0F
                || man.modifyIncomingDamage(level.damageSources().indirectMagic(man, player), 80F) != 0F) {
            h.fail("MaskMan fire/magic immunity failed"); return;
        }
        if (Math.abs(man.modifyIncomingDamage(level.damageSources().mobAttack(new Zombie(EntityType.ZOMBIE, level)), 100F) - 75F) > EPS
                || Math.abs(man.modifyIncomingDamage(level.damageSources().explosion(null), 100F) - 50F) > EPS) {
            h.fail("MaskMan damage caps failed"); return;
        }
        var egg = new net.minecraft.world.entity.projectile.ThrownEgg(level, player);
        boolean executed = false;
        for (int i = 0; i < 600; i++) {
            man.setHealth(1000F);
            man.hurt(level.damageSources().thrown(egg, player), 1F);
            if (man.getHealth() == 0F && man.xpRewardValue() == 0) { executed = true; break; }
        }
        if (!executed) { h.fail("MaskMan egg execution never fired"); return; }
        man.discard();
        EntityMaskMan victim = h.spawn(Mob2Registration.MASK_MAN.get(), new BlockPos(3, 2, 3));
        victim.setNoAi(true);
        victim.hurt(level.damageSources().playerAttack(player), 5000F);
        List<ItemEntity> drops = drops(h, new BlockPos(3, 2, 3));
        long skulls = drops.stream().filter(e -> e.getItem().is(Items.SKELETON_SKULL))
                .mapToLong(e -> e.getItem().getCount()).sum();
        if (countItem(drops, "coin_maskman") != 1 || skulls != 1) {
            h.fail("MaskMan drops missing coin/skull: " + drops); return;
        }
        ItemStack mask = null;
        for (ItemEntity e : drops) {
            if (e.getItem().is(Mob2Hooks.item("gas_mask_m65"))) mask = e.getItem();
        }
        if (mask == null) { h.fail("MaskMan did not drop the M65 mask"); return; }
        ItemStack filter = GasMaskFilters.get(mask);
        if (filter == null || !filter.is(Mob2Hooks.item("gas_mask_filter_combo"))) {
            h.fail("MaskMan mask has no fitted combo filter"); return;
        }
        player.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "mobs2")
    public static void fbiBreaksBlocksBurnsItemsAndDroneGrenades(GameTestHelper h) {
        platform(h);
        ServerLevel level = h.getLevel();
        Player player = h.makeMockSurvivalPlayer();
        EntityFBI fbi = h.spawn(Mob2Registration.FBI.get(), CENTER);
        fbi.setNoAi(true);
        fbi.finalizeSpawn(level, level.getCurrentDifficultyAt(fbi.blockPosition()), MobSpawnType.SPAWN_EGG, null, null);
        ItemStack gun = fbi.getItemBySlot(EquipmentSlot.MAINHAND);
        if (!gun.is(Mob2Hooks.item("gun_heavy_revolver")) && !gun.is(Mob2Hooks.item("gun_spas12"))) {
            h.fail("FBI main hand gun missing: " + gun); return;
        }
        fbi.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        if (fbi.canBeAffected(new net.minecraft.world.effect.MobEffectInstance(
                net.minecraft.world.effect.MobEffects.MOVEMENT_SPEED))) {
            h.fail("FBI accepted a potion effect"); return;
        }
        if (!fbi.getItemBySlot(EquipmentSlot.HEAD).is(Mob2Hooks.item("gas_mask_m65"))) {
            h.fail("FBI potion check did not fit the M65 mask"); return;
        }
        EntityFBI other = new EntityFBI(Mob2Registration.FBI.get(), level);
        float before = fbi.getHealth();
        if (fbi.hurt(level.damageSources().mobAttack(other), 5F) || fbi.getHealth() != before) {
            h.fail("FBI was hurt by an FBI-owned source"); return;
        }
        ItemEntity item = new ItemEntity(level, fbi.getX(), fbi.getY(), fbi.getZ(), new ItemStack(Items.STONE));
        level.addFreshEntity(item);
        for (int i = 0; i < 5; i++) fbi.customServerAiStep();
        if (item.getRemainingFireTicks() <= 0) { h.fail("FBI did not ignite a nearby item"); return; }
        item.discard();
        // Surround with chests and verify the 40 tick raid attempt destroys one.
        BlockPos base = h.absolutePos(CENTER);
        int[][] offsets = {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {1, 0, 1}, {-1, 0, -1}};
        for (int[] o : offsets) level.setBlockAndUpdate(base.offset(o[0], o[1], o[2]), Blocks.CHEST.defaultBlockState());
        boolean broke = false;
        for (int i = 0; i < 200 && !broke; i++) broke = fbi.raidBreakOnce();
        if (!broke) { h.fail("FBI raid never broke a chest"); return; }
        fbi.discard();

        EntityFBIDrone drone = h.spawn(Mob2Registration.FBI_DRONE.get(), new BlockPos(2, 6, 2));
        drone.setNoAi(true);
        Cow cow = h.spawn(EntityType.COW, new BlockPos(2, 2, 2));
        cow.setNoAi(true);
        drone.scanCooldown = 50;
        drone.target = cow;
        drone.updateEntityActionState();
        List<EntityGrenadeUniversal> grenades = level.getEntitiesOfClass(EntityGrenadeUniversal.class,
                new AABB(h.absolutePos(new BlockPos(2, 6, 2))).inflate(3.0D));
        if (grenades.isEmpty()) { h.fail("FBI drone did not drop a grenade"); return; }
        ItemStack g = grenades.get(0).getGrenadeItem();
        if (!ItemGrenadeUniversal.getShell(g).equals(com.hbm.port.weapon.grenade.GrenadeShell.FRAG)
                || !ItemGrenadeUniversal.getFilling(g).equals(GrenadeFilling.HE)
                || !ItemGrenadeUniversal.getFuze(g).equals(GrenadeFuze.S7)) {
            h.fail("FBI drone grenade assembly is not FRAG/HE/S7"); return;
        }
        if (drone.attackCooldown() != 60) { h.fail("FBI drone cooldown is not 60"); return; }
        player.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "mobs2")
    public static void radBeastLeadershipRadiationAndLoot(GameTestHelper h) {
        platform(h);
        ServerLevel level = h.getLevel();
        EntityRADBeast beast = h.spawn(Mob2Registration.RAD_BEAST.get(), CENTER);
        beast.setNoAi(true);
        Cow cow = h.spawn(EntityType.COW, new BlockPos(4, 2, 2));
        cow.setNoAi(true);
        beast.setTarget(cow);
        float cowBefore = cow.getHealth();
        beast.resetAttackTimeForTest();
        beast.tick();
        if (cow.isAlive() && cow.getHealth() > cowBefore - 15F) {
            h.fail("RADBeast ranged attack did not deal 16 radiation: " + cowBefore + " -> " + cow.getHealth()); return;
        }
        if (RadiationData.get(level, (int) Math.floor(beast.getX()), (int) Math.floor(beast.getY()),
                (int) Math.floor(beast.getZ())) < 100F) {
            h.fail("RADBeast did not add 100 chunk radiation"); return;
        }
        if (!RadiationContamination.isRadImmune(beast)) { h.fail("RADBeast is not radiation immune"); return; }
        beast.makeLeader();
        if (beast.getMaxHealth() != 360F || Math.abs(beast.getHealth() - 360F) > EPS
                || !beast.getMainHandItem().is(Mob2Hooks.item("coin_radiation"))) {
            h.fail("RADBeast leader state differs"); return;
        }
        Player player = h.makeMockSurvivalPlayer();
        beast.setHealth(1F);
        beast.hurt(level.damageSources().playerAttack(player), 100F);
        List<ItemEntity> drops = drops(h, CENTER);
        int rods = countItem(drops, "rod_zirnox_uranium_fuel_depleted")
                + countItem(drops, "rod_zirnox_mox_fuel_depleted")
                + countItem(drops, "rod_zirnox_plutonium_fuel_depleted");
        if (rods < 1 || rods > 3 || countItem(drops, "coin_radiation") != 1) {
            h.fail("RADBeast drops mismatch: rods=" + rods + " drops=" + drops); return;
        }
        player.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "mobs2")
    public static void duckDigammaQuackosTransformationAndDespawn(GameTestHelper h) {
        platform(h);
        ServerLevel level = h.getLevel();
        EntityDuck duck = h.spawn(Mob2Registration.DUCK.get(), CENTER);
        duck.setNoAi(true);
        if (duck.getAmbientSound() != HbmSounds.get("entity.ducc")) {
            h.fail("Duck ambient sound is not entity.ducc"); return;
        }
        Cow cow = h.spawn(EntityType.COW, new BlockPos(3, 2, 2));
        cow.setNoAi(true);
        Block digammaFire = BuiltInRegistries.BLOCK.get(id("fire_digamma"));
        digammaFire.entityInside(digammaFire.defaultBlockState(), level, h.absolutePos(new BlockPos(1, 2, 1)), duck);
        digammaFire.entityInside(digammaFire.defaultBlockState(), level, h.absolutePos(new BlockPos(1, 2, 1)), cow);
        if (duck.getPersistentData().getFloat("hfr_digamma") != 0F
                || Math.abs(cow.getPersistentData().getFloat("hfr_digamma") - 0.05F) > EPS) {
            h.fail("Duck zero-dose digamma case failed: duck=" + duck.getPersistentData().getFloat("hfr_digamma")
                    + " cow=" + cow.getPersistentData().getFloat("hfr_digamma")); return;
        }
        duck.discard();
        EntityDuck victim = h.spawn(Mob2Registration.DUCK.get(), new BlockPos(3, 2, 3));
        victim.setNoAi(true);
        EntityRadiation.setRadiation(victim, 250F);
        EntityRadiationHandler.tick(victim);
        List<EntityQuackos> quackos = level.getEntitiesOfClass(EntityQuackos.class,
                new AABB(h.absolutePos(new BlockPos(3, 2, 3))).inflate(3.0D));
        if (quackos.isEmpty() || !victim.isRemoved()) {
            h.fail("Duck at 200+ RAD did not transform into Quackos"); return;
        }
        EntityQuackos q = quackos.get(0);
        if (!RadiationContamination.isRadImmune(q) || q.hurt(level.damageSources().playerAttack(h.makeMockSurvivalPlayer()), 99F)) {
            h.fail("Quackos accepted damage or is not radiation immune"); return;
        }
        q.setHealth(0F);
        if (q.getHealth() != q.getMaxHealth()) { h.fail("Quackos setHealth did not restore max"); return; }
        q.despawn();
        if (!q.isRemoved()) { h.fail("Quackos despawn did not remove it"); return; }
        List<ItemEntity> drops = drops(h, new BlockPos(3, 2, 3));
        if (countItem(drops, "spawn_duck") < 3) {
            h.fail("Quackos despawn did not drop 3 spawn_duck: " + drops); return;
        }
        // spawn_duck item use spawns a duck and consumes one.
        BlockPos stone = h.absolutePos(new BlockPos(4, 1, 4));
        Player player = h.makeMockSurvivalPlayer();
        ItemStack stack = new ItemStack(Mob2Registration.SPAWN_DUCK.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var ctx = new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(stone), Direction.UP, stone, false));
        stack.getItem().useOn(ctx);
        if (stack.getCount() != 1 || level.getEntitiesOfClass(EntityDuck.class,
                new AABB(stone.above())).isEmpty()) {
            h.fail("spawn_duck did not spawn a duck or consume one"); return;
        }
        player.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "mobs2")
    public static void pigeonBagGhostAndUndeadSoldier(GameTestHelper h) {
        platform(h);
        ServerLevel level = h.getLevel();
        EntityPigeon pigeon = h.spawn(Mob2Registration.PIGEON.get(), CENTER);
        pigeon.setNoAi(true);
        pigeon.setFlyingState(1);
        pigeon.pigeonAiTick();
        if (pigeon.getFlyingState() != 1) {
            h.fail("Pigeon flying state changed unexpectedly"); return;
        }
        pigeon.setFat(true);
        if (!pigeon.isFat()) { h.fail("Pigeon fat flag not synced"); return; }
        pigeon.setFlyingState(0);
        pigeon.setHealth(pigeon.getMaxHealth());
        pigeon.hurt(level.damageSources().generic(), pigeon.getMaxHealth() * 2F + 1F);
        long feathers = level.getEntitiesOfClass(ItemEntity.class,
                new AABB(h.absolutePos(CENTER)).inflate(3.0D)).stream()
                .filter(e -> e.getItem().is(Items.FEATHER)).count();
        if (!pigeon.isRemoved() || feathers < 10) {
            h.fail("Pigeon burst did not spawn 10 feathers: " + feathers); return;
        }
        EntityPigeon loot = h.spawn(Mob2Registration.PIGEON.get(), new BlockPos(4, 2, 4));
        loot.setNoAi(true);
        loot.setHealth(1F);
        loot.hurt(level.damageSources().playerAttack(h.makeMockSurvivalPlayer()), 5F);
        List<ItemEntity> lootDrops = drops(h, new BlockPos(4, 2, 4));
        if (lootDrops.stream().noneMatch(e -> e.getItem().is(Items.CHICKEN))) {
            h.fail("Pigeon did not drop raw chicken"); return;
        }

        EntityPlasticBag bag = h.spawn(Mob2Registration.PLASTIC_BAG.get(), new BlockPos(2, 2, 2));
        if (!bag.hurt(level.damageSources().generic(), 1F) || !bag.isRemoved()) {
            h.fail("Plastic bag did not die on hit"); return;
        }
        boolean yOk = false;
        for (int seed = 0; seed < 100 && !yOk; seed++) {
            var rng = net.minecraft.util.RandomSource.create(seed);
            if (EntityPlasticBag.checkPlasticBagSpawnRules(Mob2Registration.PLASTIC_BAG.get(),
                    level, MobSpawnType.NATURAL, new BlockPos(4, 50, 4), rng)) yOk = true;
        }
        if (!yOk || EntityPlasticBag.checkPlasticBagSpawnRules(Mob2Registration.PLASTIC_BAG.get(), level,
                MobSpawnType.NATURAL, new BlockPos(4, 70, 4), net.minecraft.util.RandomSource.create(0))) {
            h.fail("Plastic bag Y 45-63 spawn window failed"); return;
        }

        EntityGhost ghost = h.spawn(Mob2Registration.GHOST.get(), new BlockPos(3, 2, 3));
        ghost.setNoAi(true);
        if (ghost.hurt(level.damageSources().generic(), 5F) || !ghost.isInvulnerableTo(level.damageSources().generic())) {
            h.fail("Ghost was damageable"); return;
        }
        ghost.setHealth(0F);
        if (ghost.getHealth() != 8F) { h.fail("Ghost setHealth did not restore max"); return; }

        EntityUndeadSoldier soldier = h.spawn(Mob2Registration.UNDEAD_SOLDIER.get(), new BlockPos(1, 2, 4));
        soldier.setNoAi(true);
        soldier.finalizeSpawn(level, level.getCurrentDifficultyAt(soldier.blockPosition()), MobSpawnType.SPAWN_EGG, null, null);
        if (soldier.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
                || soldier.getItemBySlot(EquipmentSlot.CHEST).isEmpty()
                || soldier.getItemBySlot(EquipmentSlot.LEGS).isEmpty()
                || soldier.getItemBySlot(EquipmentSlot.FEET).isEmpty()
                || soldier.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()
                || soldier.getMobType() != net.minecraft.world.entity.MobType.UNDEAD) {
            h.fail("Undead soldier did not receive taurun armor and a gun"); return;
        }
        if (soldier.getSoldierType() != EntityUndeadSoldier.TYPE_ZOMBIE
                && soldier.getSoldierType() != EntityUndeadSoldier.TYPE_SKELETON) {
            h.fail("Undead soldier type byte invalid"); return;
        }
        level.getEntitiesOfClass(ItemEntity.class, soldier.getBoundingBox().inflate(2.0D)).forEach(Entity::discard);
        soldier.hurt(level.damageSources().playerAttack(h.makeMockSurvivalPlayer()), 100F);
        long soldierDrops = level.getEntitiesOfClass(ItemEntity.class,
                soldier.getBoundingBox().inflate(1.0D)).size();
        if (soldierDrops != 0) { h.fail("Undead soldier dropped items: " + soldierDrops); return; }
        if (!EntityUndeadSoldier.checkSpawnHere(level, soldier) && !soldier.isRemoved()) {
            h.fail("Undead soldier spawn check basic"); return;
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "mobs2")
    public static void chopperUfoSpawnItemsAndCombat(GameTestHelper h) {
        platform(h);
        ServerLevel level = h.getLevel();
        Player player = h.makeMockSurvivalPlayer();
        BlockPos stone = h.absolutePos(new BlockPos(1, 1, 1));
        ItemStack chopperItem = new ItemStack(BuiltInRegistries.ITEM.get(id("spawn_chopper")));
        player.setItemInHand(InteractionHand.MAIN_HAND, chopperItem);
        chopperItem.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(stone), Direction.UP, stone, false)));
        List<EntityHunterChopper> choppers = level.getEntitiesOfClass(EntityHunterChopper.class,
                new AABB(h.absolutePos(new BlockPos(1, 2, 1))).inflate(3.0D));
        if (choppers.isEmpty() || chopperItem.getCount() != 0) {
            h.fail("spawn_chopper did not spawn a Hunter Chopper / consume the stack"); return;
        }
        EntityHunterChopper chopper = choppers.get(0);
        EntityUFO spawnedUfo = null;
        ItemStack ufoItem = new ItemStack(BuiltInRegistries.ITEM.get(id("spawn_ufo")));
        player.setItemInHand(InteractionHand.MAIN_HAND, ufoItem);
        ufoItem.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(stone), Direction.UP, stone, false)));
        List<EntityUFO> ufos = level.getEntitiesOfClass(EntityUFO.class,
                new AABB(h.absolutePos(new BlockPos(1, 2, 1))).inflate(3.0D, 40.0D, 3.0D));
        if (ufos.isEmpty() || ufoItem.getCount() != 0 || ufos.get(0).scanCooldown != 100
                || Math.abs(ufos.get(0).getY() - (h.absolutePos(new BlockPos(1, 2, 1)).getY() + 35D)) > 1.0D) {
            h.fail("spawn_ufo did not spawn a UFO 35 blocks higher with scanCooldown 100"); return;
        }
        spawnedUfo = ufos.get(0);
        chopper.discard();
        spawnedUfo.discard();

        EntityHunterChopper test = new EntityHunterChopper(Mob2Registration.HUNTER_CHOPPER.get(), level);
        test.setPos(stone.getX() + 0.5, stone.getY() + 20, stone.getZ() + 0.5);
        if (test.hurt(level.damageSources().mobAttack(new Zombie(EntityType.ZOMBIE, level)), 100F) || test.getHealth() != 750F) {
            h.fail("Chopper accepted direct entity damage"); return;
        }
        if (!test.hurt(level.damageSources().explosion(null), 100F) || Math.abs(test.getHealth() - 650F) > EPS) {
            h.fail("Chopper explosion damage mismatch: " + test.getHealth()); return;
        }
        test.invulnerableTime = 0;
        if (!test.hurt(level.damageSources().generic(), 100F) || Math.abs(test.getHealth() - 640F) > EPS) {
            h.fail("Chopper non-explosion 10% reduction mismatch: " + test.getHealth()); return;
        }
        test.initDeath();
        if (!test.isDying) { h.fail("Chopper initDeath did not set dying"); return; }
        test.discard();
        EntityHunterChopper dropTest = new EntityHunterChopper(Mob2Registration.HUNTER_CHOPPER.get(), level);
        dropTest.setPos(stone.getX() + 0.5, stone.getY() + 20, stone.getZ() + 0.5);
        dropTest.dropItems();
        List<ItemEntity> chopperDrops = level.getEntitiesOfClass(ItemEntity.class,
                new AABB(stone.getX() + 0.5, stone.getY() + 20, stone.getZ() + 0.5, stone.getX() + 0.5,
                        stone.getY() + 20, stone.getZ() + 0.5).inflate(3));
        if (countItem(chopperDrops, "combine_scrap") < 1 || countItem(chopperDrops, "plate_combine_steel") < 1) {
            h.fail("Chopper crash dropItems missing"); return;
        }
        dropTest.discard();

        // Spawned entities are only visible to queries inside the chunk the test keeps loaded.
        BlockPos mid = new BlockPos((stone.getX() & ~15) + 6, stone.getY(), (stone.getZ() & ~15) + 6);
        // Chopper bullet and mine trigger via chopperAiTick.
        EntityHunterChopper gunner = new EntityHunterChopper(Mob2Registration.HUNTER_CHOPPER.get(), level);
        gunner.setPos(mid.getX() + 0.5, mid.getY() + 20, mid.getZ() + 0.5);
        Cow target = new Cow(EntityType.COW, level);
        target.setPos(mid.getX() + 6.5, mid.getY() + 20, mid.getZ() + 0.5);
        level.addFreshEntity(target);
        gunner.targetedEntity = target;
        gunner.attackCounter = 119;
        int bulletsBefore = level.getEntitiesOfClass(BulletMK4Entity.class,
                new AABB(mid.getX(), mid.getY() + 20, mid.getZ(), mid.getX(), mid.getY() + 20,
                        mid.getZ()).inflate(8)).size();
        gunner.chopperAiTick();
        int bulletsAfter = level.getEntitiesOfClass(BulletMK4Entity.class,
                new AABB(mid.getX(), mid.getY() + 20, mid.getZ(), mid.getX(), mid.getY() + 20,
                        mid.getZ()).inflate(8)).size();
        if (bulletsAfter <= bulletsBefore) { h.fail("Chopper attack counter did not fire a bullet"); return; }
        boolean mineSpawned = false;
        for (int i = 0; i < 200 && !mineSpawned; i++) {
            gunner.setPos(mid.getX() + 0.5, mid.getY() + 20, mid.getZ() + 0.5);
            gunner.targetedEntity = target;
            gunner.attackCounter = 150;
            gunner.mineDropCounter = 101;
            gunner.chopperAiTick();
            mineSpawned = !level.getEntitiesOfClass(EntityChopperMine.class,
                    new AABB(mid.getX(), mid.getY() + 20, mid.getZ(), mid.getX(), mid.getY() + 20,
                            mid.getZ()).inflate(8)).isEmpty();
        }
        if (!mineSpawned) { h.fail("Chopper never dropped a mine"); return; }
        gunner.discard();
        target.discard();

        // UFO attacks and death sequence.
        EntityUFO ufo = new EntityUFO(Mob2Registration.UFO.get(), level);
        BlockPos sky = new BlockPos(mid.getX(), 285, mid.getZ());
        ufo.setPos(sky.getX() + 0.5, sky.getY(), sky.getZ() + 0.5);
        level.addFreshEntity(ufo);
        Cow ufoTarget = new Cow(EntityType.COW, level);
        ufoTarget.setPos(sky.getX() + 3.5, sky.getY(), sky.getZ() + 0.5);
        level.addFreshEntity(ufoTarget);
        float hp = ufoTarget.getHealth();
        ufo.laserAttack(ufoTarget);
        if (ufoTarget.isAlive() && ufoTarget.getHealth() > hp - 34F) {
            h.fail("UFO laser did not deal 35-60 damage: " + hp + " -> " + ufoTarget.getHealth()); return;
        }
        int rockets = level.getEntitiesOfClass(BulletMK4Entity.class,
                new AABB(sky).inflate(5)).size();
        ufo.rocketAttack(ufoTarget);
        if (level.getEntitiesOfClass(BulletMK4Entity.class, new AABB(sky).inflate(5)).size() <= rockets) {
            h.fail("UFO rocketAttack did not spawn a projectile"); return;
        }
        ufo.setHealth(0.5F);
        ufo.hurt(level.damageSources().genericKill(), 50F);
        if (!ufo.isDeadOrDying()) { h.fail("UFO did not enter death state"); return; }
        for (int i = 0; i < 60; i++) {
            if (!ufo.isRemoved()) ufo.tickDeath();
        }
        if (!ufo.isRemoved()) { h.fail("UFO death sequence did not finish"); return; }
        ufoTarget.discard();
        player.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "mobs2")
    public static void siegeLaserAndVehicleImpacts(GameTestHelper h) {
        platform(h);
        ServerLevel level = h.getLevel();
        EntitySiegeLaser laser = new EntitySiegeLaser(Mob2Registration.SIEGE_LASER.get(), level);
        laser.setDamage(5F).setExplosive(0F).setBreakChance(1F).setIncendiary().setColor(0x112233);
        CompoundTag tag = new CompoundTag();
        laser.addAdditionalSaveData(tag);
        EntitySiegeLaser restored = new EntitySiegeLaser(Mob2Registration.SIEGE_LASER.get(), level);
        restored.readAdditionalSaveData(tag);
        if (restored.damage() != 5F || restored.breakChance() != 1F || !restored.incendiary()
                || restored.getColor() != 0x112233 || restored.explosive() != 0F) {
            h.fail("SiegeLaser NBT round trip failed"); return;
        }
        // Entity hit: 5 damage and 3 seconds of fire.
        Cow cow = h.spawn(EntityType.COW, new BlockPos(4, 2, 2));
        cow.setNoAi(true);
        EntitySiegeLaser shot = new EntitySiegeLaser(Mob2Registration.SIEGE_LASER.get(), level);
        shot.setPos(h.absolutePos(new BlockPos(1, 2, 2)).getX() + 0.5, h.absolutePos(new BlockPos(1, 2, 2)).getY() + 0.5,
                h.absolutePos(new BlockPos(1, 2, 2)).getZ() + 0.5);
        shot.setDamage(5F).setIncendiary().setBreakChance(0F);
        shot.shoot(1.0D, 0.0D, 0.0D, 1.0F, 0.0F);
        float cowHp = cow.getHealth();
        for (int i = 0; i < 20 && !shot.isRemoved(); i++) shot.tick();
        if (cow.getHealth() > cowHp - 4F || !cow.isOnFire() || !shot.isRemoved()) {
            h.fail("SiegeLaser entity impact failed: hp " + cowHp + " -> " + cow.getHealth()
                    + " fire=" + cow.isOnFire() + " removed=" + shot.isRemoved()); return;
        }
        // Block hit: breakChance 1 removes the block.
        BlockPos wall = h.absolutePos(new BlockPos(4, 3, 4));
        level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
        EntitySiegeLaser shot2 = new EntitySiegeLaser(Mob2Registration.SIEGE_LASER.get(), level);
        shot2.setPos(wall.getX() - 1.5, wall.getY() + 0.5, wall.getZ() + 0.5);
        shot2.setDamage(1F).setBreakChance(1F);
        shot2.shoot(1.0D, 0.0D, 0.0D, 1.0F, 0.0F);
        for (int i = 0; i < 10 && !shot2.isRemoved(); i++) shot2.tick();
        if (!level.getBlockState(wall).isAir() || !shot2.isRemoved()) {
            h.fail("SiegeLaser block impact did not break the block"); return;
        }

        // EQUESTRIAN bullet hook spawns ported vehicles at the impact point.
        Vec3 sky = new Vec3(wall.getX() + 0.5, 285.0, wall.getZ() + 0.5);
        Entity box = Mob2Vehicles.equestrianImpact(level, BulletConfig.ImpactEffect.EQUESTRIAN_BOXCAR, sky);
        Entity torp = Mob2Vehicles.equestrianImpact(level, BulletConfig.ImpactEffect.EQUESTRIAN_TORPEDO, sky);
        Entity boat = Mob2Vehicles.equestrianImpact(level, BulletConfig.ImpactEffect.EQUESTRIAN_BOAT, sky);
        Entity building = Mob2Vehicles.equestrianImpact(level, BulletConfig.ImpactEffect.EQUESTRIAN_BUILDING, sky);
        if (!(box instanceof EntityBoxcar) || !(torp instanceof EntityTorpedo)
                || !(boat instanceof EntityDuchessGambit) || building != null) {
            h.fail("EQUESTRIAN impact hook did not spawn Boxcar/Torpedo/DuchessGambit"); return;
        }
        box.discard(); torp.discard(); boat.discard();

        // Boxcar impact: places the boxcar block and deals 1000 boxcar damage.
        BlockPos floorB = new BlockPos(wall.getX(), 284, wall.getZ());
        level.setBlockAndUpdate(floorB, Blocks.STONE.defaultBlockState());
        Cow cowB = new Cow(EntityType.COW, level);
        cowB.setPos(floorB.getX() + 0.5, floorB.getY() + 1.0, floorB.getZ() + 0.5);
        level.addFreshEntity(cowB);
        EntityBoxcar realBox = new EntityBoxcar(Mob2Registration.BOXCAR.get(), level);
        realBox.setPos(floorB.getX() + 0.5, floorB.getY() + 1.9, floorB.getZ() + 0.5);
        level.addFreshEntity(realBox);
        for (int i = 0; i < 30 && !realBox.isRemoved(); i++) realBox.tick();
        if (!realBox.isRemoved() || !level.getBlockState(floorB.above()).is(Mob2Hooks.block("boxcar"))
                || cowB.isAlive()) {
            h.fail("Boxcar impact state wrong: removed=" + realBox.isRemoved() + " block="
                    + level.getBlockState(floorB.above()) + " cow=" + cowB.isAlive()); return;
        }
        // Torpedo impact: runs the 20 strength standard ExplosionVNT in the sky and removes itself.
        BlockPos floorT = new BlockPos(wall.getX() + 20, 284, wall.getZ());
        level.setBlockAndUpdate(floorT, Blocks.STONE.defaultBlockState());
        EntityTorpedo realTorp = new EntityTorpedo(Mob2Registration.TORPEDO.get(), level);
        realTorp.setPos(floorT.getX() + 0.5, floorT.getY() + 1.9, floorT.getZ() + 0.5);
        level.addFreshEntity(realTorp);
        for (int i = 0; i < 30 && !realTorp.isRemoved(); i++) realTorp.tick();
        if (!realTorp.isRemoved()) { h.fail("Torpedo did not impact"); return; }
        // DuchessGambit impact: boat block and boat damage.
        BlockPos floorD = new BlockPos(wall.getX() + 20, 284, wall.getZ() + 20);
        level.setBlockAndUpdate(floorD, Blocks.STONE.defaultBlockState());
        Cow cowD = new Cow(EntityType.COW, level);
        cowD.setPos(floorD.getX() + 0.5, floorD.getY() + 1.0, floorD.getZ() + 0.5);
        level.addFreshEntity(cowD);
        EntityDuchessGambit realBoat = new EntityDuchessGambit(Mob2Registration.DUCHESS_GAMBIT.get(), level);
        realBoat.setPos(floorD.getX() + 0.5, floorD.getY() + 1.9, floorD.getZ() + 0.5);
        level.addFreshEntity(realBoat);
        for (int i = 0; i < 30 && !realBoat.isRemoved(); i++) realBoat.tick();
        if (!realBoat.isRemoved()) { h.fail("DuchessGambit did not impact"); return; }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "mobs2")
    public static void hooksMarkFbiRadioExclusionAndSpawnerLookups(GameTestHelper h) throws Exception {
        ServerLevel level = h.getLevel();
        Player player = h.makeMockSurvivalPlayer();
        long now = level.getGameTime();
        Mob2Hooks.markFBI(player);
        if (Mob2Hooks.fbiMark(player) != now + 24000L) {
            h.fail("markFBI did not set fbiMark = time + 24000: " + Mob2Hooks.fbiMark(player)); return;
        }
        Mob2Hooks.markRad(player);
        if (!Mob2Hooks.hasRadMark(player)) { h.fail("markRad did not set radMark"); return; }
        EntityFBI fbi = new EntityFBI(Mob2Registration.FBI.get(), level);
        EntityFBIDrone drone = new EntityFBIDrone(Mob2Registration.FBI_DRONE.get(), level);
        Zombie zombie = new Zombie(EntityType.ZOMBIE, level);
        if (!Mob2Hooks.radioboxExempt(fbi) || !Mob2Hooks.radioboxExempt(drone) || Mob2Hooks.radioboxExempt(zombie)) {
            h.fail("Radiobox FBI exemption predicate failed"); return;
        }
        if (!BuiltInRegistries.ENTITY_TYPE.getOptional(id("entity_ntm_undead_soldier")).isPresent()
                || BuiltInRegistries.ENTITY_TYPE.get(id("entity_ntm_undead_soldier")) != Mob2Registration.UNDEAD_SOLDIER.get()) {
            h.fail("Final1 spawner undead soldier lookup fails"); return;
        }
        String[] wired = {"machine/slopperradiolysis/RadiolysisBlock", "missile/assembly/MissileAssemblyBlock",
                "block/soyuz/SoyuzBlock", "machine/zirnox/ZirnoxBlock", "machine/zirnox/ZirnoxPartBlock",
                "machine/reactorlegacy/LegacyReactorBlock", "machine/rbmk/RbmkPanelBlock",
                "machine/rbmk/RbmkRodBlock", "machine/rbmk/RbmkAuxColumnBlock"};
        for (String path : wired) {
            byte[] bytes = resource("/com/hbm/port/" + path + ".class");
            String constantPool = new String(bytes, StandardCharsets.ISO_8859_1);
            if (!constantPool.contains("markFBI")) {
                h.fail("markFBI hook missing from " + path); return;
            }
        }
        String zirnox = new String(resource("/com/hbm/port/machine/zirnox/ZirnoxEntity.class"),
                StandardCharsets.ISO_8859_1);
        if (!zirnox.contains("markRad")) { h.fail("Zirnox meltdown markRad hook missing"); return; }
        String rad = new String(resource("/com/hbm/port/block/rad2/Digamma.class"),
                StandardCharsets.ISO_8859_1);
        if (!rad.contains("EntityDuck")) { h.fail("Digamma duck zero-dose hook missing"); return; }
        String handler = new String(resource("/com/hbm/port/radiation/EntityRadiationHandler.class"),
                StandardCharsets.ISO_8859_1);
        if (!handler.contains("EntityQuackos")) { h.fail("Radiation handler duck transformation hook missing"); return; }
        player.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "mobs2")
    public static void countsAndSkippedBoundaries(GameTestHelper h) throws Exception {
        if (BobmazonOffers.STANDARD.size() != 34 || BobmazonOffers.SPECIAL.size() != 55
                || !BobmazonOffers.STANDARD_SKIPPED.isEmpty() || !BobmazonOffers.SPECIAL_SKIPPED.isEmpty()
                || BobmazonOffers.originalCount(BobmazonOffers.CatalogKind.STANDARD) != 34
                || BobmazonOffers.originalCount(BobmazonOffers.CatalogKind.SPECIAL) != 55) {
            h.fail("Bobmazon counts changed unexpectedly"); return;
        }
        BobmazonOffers.Offer chopper = BobmazonOffers.SPECIAL.stream()
                .filter(o -> o.itemId().equals("hbm:spawn_chopper")).findFirst().orElse(null);
        BobmazonOffers.Offer ufo = BobmazonOffers.SPECIAL.stream()
                .filter(o -> o.itemId().equals("hbm:spawn_ufo")).findFirst().orElse(null);
        if (chopper == null || ufo == null || chopper.sourceIndex() != 38 || ufo.sourceIndex() != 40
                || chopper.count() != 1 || ufo.count() != 1 || chopper.requirement() != BobmazonOffers.Requirement.STEEL
                || !(chopper.stack().getItem() instanceof ItemSpawnMob) || !(ufo.stack().getItem() instanceof ItemSpawnMob)) {
            h.fail("Bobmazon chopper/UFO offers not wired to spawn items"); return;
        }
        for (String absent : new String[]{"entity_ntm_siege_craft", "entity_ntm_siege_tunneler",
                "entity_meteor", "entity_bomber", "entity_c130"}) {
            if (BuiltInRegistries.ENTITY_TYPE.getOptional(id(absent)).isPresent()) {
                h.fail("Skipped entity unexpectedly registered: " + absent); return;
            }
        }
        if (BuiltInRegistries.ENTITY_TYPE.getOptional(id("entity_ntm_siege_laser")).isEmpty()
                || BuiltInRegistries.ITEM.getOptional(id("spawn_worm")).isEmpty()
                || BuiltInRegistries.ITEM.getOptional(id("bottled_cloud")).isEmpty()
                || BuiltInRegistries.ITEM.getOptional(id("plastic_bag")).isPresent()) {
            h.fail("Scope boundary items/types changed unexpectedly"); return;
        }
        // Natural spawn modifiers for the two original addSpawn rows.
        String bag = new String(java.util.Objects.requireNonNull(
                Mob2GameTests.class.getResourceAsStream("/data/hbm/forge/biome_modifier/spawn_plastic_bag.json"))
                .readAllBytes(), StandardCharsets.UTF_8);
        String pigeon = new String(java.util.Objects.requireNonNull(
                Mob2GameTests.class.getResourceAsStream("/data/hbm/forge/biome_modifier/spawn_pigeon.json"))
                .readAllBytes(), StandardCharsets.UTF_8);
        if (!bag.contains("hbm:entity_plastic_bag") || !bag.contains("\"maxCount\": 3")
                || !pigeon.contains("hbm:entity_pigeon") || !pigeon.contains("\"minCount\": 5")
                || !pigeon.contains("\"maxCount\": 10")) {
            h.fail("Natural spawn biome modifiers mismatch"); return;
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "mobs2")
    public static void clientRenderersAndSoundPins(GameTestHelper h) throws Exception {
        try {
            byte[] client = resource("/com/hbm/port/entity/mob2/client/Mob2Client.class");
            String constants = new String(client, StandardCharsets.ISO_8859_1);
            if (!constants.contains("registerRenderers") || !constants.contains("EventBusSubscriber")
                    || !constants.contains("RenderMaskMan") || !constants.contains("RenderUFO")
                    || !constants.contains("RenderHunterChopper")) {
                h.fail("Mob2Client does not carry the renderer registration"); return;
            }
            for (String name : new String[]{"RenderMaskMan", "RenderMass", "RenderHunterChopper",
                    "RenderFBI", "RenderRADBeast", "RenderDuck", "RenderQuackos", "RenderPigeon",
                    "RenderPlasticBag", "RenderGhost", "RenderUndeadSoldier", "RenderUFO", "RenderDrone",
                    "RenderSiegeLaser", "RenderChopperMine", "RenderBoxcar", "RenderTorpedo",
                    "RenderDuchessGambit", "HunterChopperModel", "PigeonModel", "ChopperMineModel",
                    "RadBeastModel", "Mob2ObjMesh"}) {
                if (Mob2GameTests.class.getResourceAsStream(
                        "/com/hbm/port/entity/mob2/client/" + name + ".class") == null) {
                    h.fail("Missing renderer class " + name); return;
                }
            }
            String reg = new String(resource("/com/hbm/port/entity/mob2/Mob2Registration.class"),
                    StandardCharsets.ISO_8859_1);
            String hbmPort = new String(resource("/com/hbm/port/HbmPort.class"), StandardCharsets.ISO_8859_1);
            if (!reg.contains("register") || reg.contains("FMLConstructModEvent")
                    || !hbmPort.contains("Mob2Registration")) {
                h.fail("Mob2Registration is not wired through HbmPort"); return;
            }
            for (String key : new String[]{"entity.ducc", "entity.megaquacc", "entity.chopperCharge",
                    "entity.chopperDrop", "entity.chopperDamage", "entity.ufoBeam", "entity.ufoBlast",
                    "misc.nullChopper", "misc.nullCrashing", "misc.nullMine", "weapon.ballsLaser",
                    "weapon.calShoot", "weapon.hkShoot", "weapon.teslaShoot", "alarm.gambit",
                    "weapon.trainImpact", "entity.massScream", "step.iron", "item.geiger1", "item.geiger6"}) {
                if (HbmSounds.get(key) == null) { h.fail("Sound key missing: " + key); return; }
            }
            // Renderer classes are client-only; the dedicated server never loads them.
            for (String name : new String[]{"com.hbm.port.entity.mob2.EntityMaskMan",
                    "com.hbm.port.entity.mob2.EntityHunterChopper"}) {
                if (Class.forName(name) == null) { h.fail("Mob class missing " + name); return; }
            }
        } catch (Exception e) {
            h.fail("Client pin check failed: " + e); return;
        }
        h.succeed();
    }
}
