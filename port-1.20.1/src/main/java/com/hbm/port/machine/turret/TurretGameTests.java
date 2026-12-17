package com.hbm.port.machine.turret;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.assembly.AssemblyRegistration;
import com.hbm.port.weapon.BulletMK4Entity;
import com.hbm.port.weapon.Guns4Registration;
import com.hbm.port.weapon.Guns8Registration;
import com.hbm.port.weapon.RocketEntity;
import com.hbm.port.weapon.RocketsRegistration;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Contract tests for the first turret slice: registration, the exact per-turret table, targeting
 * and owner behaviour, projectile selection and ammo consumption, reload/cycle timing, the Maxwell
 * energy drain and NBT round-trips.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class TurretGameTests {
    private static final BlockPos TURRET = new BlockPos(1, 1, 1);
    private static final BlockPos TARGET = new BlockPos(4, 1, 1);
    private static final BlockPos NEAR_TARGET = new BlockPos(2, 1, 1);

    /* ------------------------------------------------------------------ registration */

    @GameTest(template = "blast_layout")
    public static void registersSevenTurrets(GameTestHelper helper) {
        String[] ids = {"turret_chekhov", "turret_friendly", "turret_jeremy", "turret_richard",
                "turret_howard", "turret_howard_damaged", "turret_maxwell"};
        float[] resistance = {10F, 10F, 600F, 600F, 60F, 600F, 60F};
        List<Block> blocks = TurretRegistration.blocks();
        if (blocks.size() != ids.length) { helper.fail("Wrong number of turret blocks"); return; }

        for (int i = 0; i < ids.length; i++) {
            Block block = blocks.get(i);
            ResourceLocation key = ForgeRegistries.BLOCKS.getKey(block);
            if (key == null || !key.getPath().equals(ids[i])) {
                helper.fail("Block " + i + " has the wrong id"); return;
            }
            if (block.defaultBlockState().getDestroySpeed(helper.getLevel(),
                    helper.absolutePos(TURRET)) != 5F) {
                helper.fail(ids[i] + " hardness is not 5"); return;
            }
            if (block.getExplosionResistance() != resistance[i]) {
                helper.fail(ids[i] + " resistance is " + block.getExplosionResistance()); return;
            }
            if (!block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE)) {
                helper.fail(ids[i] + " is not in the pickaxe tag"); return;
            }
            if (!block.defaultBlockState().hasProperty(TurretBaseBlock.FACING)
                    || block.defaultBlockState().getValue(TurretBaseBlock.FACING) != Direction.NORTH) {
                helper.fail(ids[i] + " does not default to north facing"); return;
            }
            if (ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, ids[i])) == null) {
                helper.fail(ids[i] + " has no block item"); return;
            }
            ResourceLocation typeKey = ForgeRegistries.BLOCK_ENTITY_TYPES.getKey(
                    TurretRegistration.entityTypes().get(i));
            if (typeKey == null || !typeKey.getPath().equals(ids[i])) {
                helper.fail(ids[i] + " block entity type has the wrong id"); return;
            }
        }
        if (TurretRegistration.creativeItems().size() != 13) {
            helper.fail("Expected seven turret items, the AI chip and five .50 BMG ammo items"); return;
        }
        if (!TurretRegistration.TURRET_MENU.isPresent()) { helper.fail("Turret menu is not registered"); return; }
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void collisionAndPlacementRotation(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(TURRET);
        Player player = helper.makeMockPlayer();
        Block block = TurretRegistration.TURRET_CHEKHOV.get();
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        BlockPlaceContext context = new BlockPlaceContext(player, InteractionHand.MAIN_HAND,
                new ItemStack(block), hit);
        BlockState placed = block.getStateForPlacement(context);
        if (placed == null || placed.getValue(TurretBaseBlock.FACING) != player.getDirection().getOpposite()) {
            helper.fail("Placement rotation does not face the placing player"); return;
        }

        helper.setBlock(TURRET, block);
        BlockState state = helper.getLevel().getBlockState(pos);
        if (state.getCollisionShape(helper.getLevel(), pos).max(Direction.Axis.Y) != 0.5D) {
            helper.fail("Turret collision box is not half a block tall"); return;
        }
        if (state.getShape(helper.getLevel(), pos).max(Direction.Axis.Y) != 1D) {
            helper.fail("Turret outline shape should be a full block"); return;
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ exact tables */

    @GameTest(template = "blast_layout")
    public static void turretTableMatchesOriginal(GameTestHelper helper) {
        TurretChekhovEntity chekhov = place(helper, TurretRegistration.TURRET_CHEKHOV.get(),
                TurretChekhovEntity.class);
        TurretFriendlyEntity friendly = place(helper, TurretRegistration.TURRET_FRIENDLY.get(),
                TurretFriendlyEntity.class);
        TurretJeremyEntity jeremy = place(helper, TurretRegistration.TURRET_JEREMY.get(),
                TurretJeremyEntity.class);
        TurretRichardEntity richard = place(helper, TurretRegistration.TURRET_RICHARD.get(),
                TurretRichardEntity.class);
        TurretHowardEntity howard = place(helper, TurretRegistration.TURRET_HOWARD.get(),
                TurretHowardEntity.class);
        TurretHowardDamagedEntity damaged = place(helper, TurretRegistration.TURRET_HOWARD_DAMAGED.get(),
                TurretHowardDamagedEntity.class);
        TurretMaxwellEntity maxwell = place(helper, TurretRegistration.TURRET_MAXWELL.get(),
                TurretMaxwellEntity.class);
        if (chekhov == null || friendly == null || jeremy == null || richard == null || howard == null
                || damaged == null || maxwell == null) {
            helper.fail("A turret block entity was not created"); return;
        }

        /* entity, maxPower, consumption, range, grace, yaw, pitch, elevation, depression,
           inaccuracy, barrel, height, damage */
        Object[][] table = {
                {chekhov, 10_000L, 100L, 32D, 3D, 4.5D, 3D, 45D, 30D, 15D, 3.5D, 1.5D, 10F},
                {friendly, 10_000L, 100L, 32D, 3D, 4.5D, 3D, 45D, 30D, 15D, 3.5D, 1.5D, 5F},
                {jeremy, 10_000L, 100L, 80D, 16D, 4.5D, 3D, 30D, 45D, 5D, 4.25D, 1.5D, 50F},
                {richard, 10_000L, 100L, 64D, 8D, 4.5D, 3D, 25D, 25D, 5D, 1.25D, 1.5D, 30F},
                {howard, 50_000L, 500L, 250D, 3D, 12D, 8D, 90D, 50D, 5D, 3.25D, 2.25D, 2F},
                {damaged, 50_000L, 500L, 16D, 5D, 3D, 2D, 90D, 50D, 5D, 3.25D, 2.25D, 2F},
                {maxwell, 10_000_000L, 10_000L, 64D, 5D, 9D, 6D, 40D, 35D, 2D, 2.125D, 2D, 0.25F}};

        for (Object[] row : table) {
            TurretEntity turret = (TurretEntity) row[0];
            String id = turret.turretId();
            expectLong(helper, id, "maxPower", (long) row[1], turret.getMaxPower());
            expectLong(helper, id, "consumption", (long) row[2], turret.getConsumption());
            expectDouble(helper, id, "range", (double) row[3], turret.getDecetorRange());
            expectDouble(helper, id, "grace", (double) row[4], turret.getDecetorGrace());
            expectDouble(helper, id, "yawSpeed", (double) row[5], turret.getTurretYawSpeed());
            expectDouble(helper, id, "pitchSpeed", (double) row[6], turret.getTurretPitchSpeed());
            expectDouble(helper, id, "elevation", (double) row[7], turret.getTurretElevation());
            expectDouble(helper, id, "depression", (double) row[8], turret.getTurretDepression());
            expectDouble(helper, id, "inaccuracy", (double) row[9], turret.getAcceptableInaccuracy());
            expectDouble(helper, id, "barrel", (double) row[10], turret.getBarrelLength());
            expectDouble(helper, id, "height", (double) row[11], turret.getHeightOffset());
            expectFloat(helper, id, "damage", (float) row[12], turret.getBaseDamage());
            if (turret.getDecetorInterval() != 10) { helper.fail(id + " detector interval is not 10"); return; }
            if (turret.hasThermalVision() == id.equals("turret_howard_damaged")) {
                helper.fail(id + " thermal vision flag is wrong"); return;
            }
        }

        if (chekhov.getDelay() != 2 || friendly.getDelay() != 5) {
            helper.fail("Chekhov/Friendly delay is wrong"); return;
        }
        if (TurretJeremyEntity.CYCLE != 40) { helper.fail("Jeremy cycle is not 40"); return; }
        if (TurretRichardEntity.RELOAD != 100 || TurretRichardEntity.MAGAZINE != 17
                || TurretRichardEntity.CYCLE != 10) { helper.fail("Richard reload constants are wrong"); return; }
        if (TurretHowardEntity.BURST != 100 || TurretHowardEntity.CONSUMPTION != 500L) {
            helper.fail("Howard burst constants are wrong"); return;
        }
        expectLong(helper, "turret_chekhov", "ammoCount", 5L, chekhov.getAmmoList().size());
        expectLong(helper, "turret_friendly", "ammoCount", 4L, friendly.getAmmoList().size());
        expectLong(helper, "turret_jeremy", "ammoCount", 5L, jeremy.getAmmoList().size());
        expectLong(helper, "turret_richard", "ammoCount", 5L, richard.getAmmoList().size());
        expectLong(helper, "turret_howard", "ammoCount", 1L, howard.getAmmoList().size());
        if (maxwell.getAmmoList() != null) { helper.fail("Maxwell must not have an ammo list"); return; }
        if (chekhov.getAmmoList().get(0) != TurretAmmo.BMG50_SP
                || friendly.getAmmoList().get(0) != Guns4Registration.R556_SP
                || jeremy.getAmmoList().get(0) != Guns8Registration.SHELL_STOCK
                || richard.getAmmoList().get(0) != RocketsRegistration.ROCKET_ML[0]
                || howard.getAmmoList().get(0) != Guns8Registration.DGK_NORMAL) {
            helper.fail("Turret ammo tables do not use the original bullet configs"); return;
        }
        if (chekhov.getAmmoList().get(4) != TurretAmmo.BMG50_DU
                || friendly.getAmmoList().get(3) != Guns4Registration.R556_AP
                || jeremy.getAmmoList().get(4) != Guns8Registration.SHELL_W9) {
            helper.fail("Turret ammo table order is wrong"); return;
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ targeting */

    @GameTest(template = "blast_layout")
    public static void defaultTargetingAcceptsMobsButNotPlayers(GameTestHelper helper) {
        TurretChekhovEntity turret = place(helper, TurretRegistration.TURRET_CHEKHOV.get(),
                TurretChekhovEntity.class);
        if (turret == null) { helper.fail("Missing turret"); return; }
        if (turret.targetPlayers || turret.targetAnimals || !turret.targetMobs || !turret.targetMachines) {
            helper.fail("Default target flags do not match the original"); return;
        }

        Zombie zombie = spawnZombie(helper, TARGET);
        Cow cow = spawnCow(helper, TARGET);
        Player player = helper.makeMockPlayer();

        if (!turret.entityAcceptableTarget(zombie)) { helper.fail("Default turret rejected a hostile mob"); return; }
        if (turret.entityAcceptableTarget(player)) { helper.fail("Default turret accepted a player"); return; }
        if (turret.entityAcceptableTarget(cow)) { helper.fail("Default turret accepted a passive animal"); return; }

        turret.targetAnimals = true;
        if (!turret.entityAcceptableTarget(cow)) { helper.fail("Animal flag did not enable passive targets"); return; }
        turret.targetAnimals = false;

        turret.targetPlayers = true;
        if (!turret.entityAcceptableTarget(player)) { helper.fail("Player flag did not enable players"); return; }
        FakePlayer fake = new FakePlayer((ServerLevel) helper.getLevel(),
                new GameProfile(UUID.fromString("00000000-0000-0000-0000-000000000001"), "TurretTest"));
        if (turret.entityAcceptableTarget(fake)) { helper.fail("Turret accepted a fake player"); return; }
        turret.targetPlayers = false;

        turret.targetMobs = false;
        if (turret.entityAcceptableTarget(zombie)) { helper.fail("Mob flag toggle did not disable mobs"); return; }
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void seeksNearestTargetOutsideGrace(GameTestHelper helper) {
        TurretChekhovEntity turret = place(helper, TurretRegistration.TURRET_CHEKHOV.get(),
                TurretChekhovEntity.class);
        if (turret == null) { helper.fail("Missing turret"); return; }

        Zombie near = spawnZombie(helper, NEAR_TARGET);
        Zombie far = spawnZombie(helper, TARGET);
        if (turret.entityInLOS(near)) { helper.fail("A target inside the detector grace is visible"); return; }
        if (!turret.entityInLOS(far)) { helper.fail("The far target is not visible"); return; }

        turret.seekNewTarget();
        if (turret.target != far) { helper.fail("Turret did not pick the nearest valid target"); return; }

        far.discard();
        turret.seekNewTarget();
        if (turret.target == far || (turret.target != null && turret.target.isRemoved())) {
            helper.fail("Turret kept a discarded target"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void wallBlocksLineOfSight(GameTestHelper helper) {
        TurretChekhovEntity turret = place(helper, TurretRegistration.TURRET_CHEKHOV.get(),
                TurretChekhovEntity.class);
        if (turret == null) { helper.fail("Missing turret"); return; }
        Zombie zombie = spawnZombie(helper, TARGET);
        if (!turret.entityInLOS(zombie)) { helper.fail("Open line of sight is reported as blocked"); return; }

        helper.setBlock(new BlockPos(2, 1, 1), Blocks.STONE);
        helper.setBlock(new BlockPos(2, 2, 1), Blocks.STONE);
        if (turret.entityInLOS(zombie)) { helper.fail("A stone wall did not block line of sight"); return; }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ firing */

    @GameTest(template = "blast_layout")
    public static void chekhovFiresConsumesAmmoAndSpawnsBullets(GameTestHelper helper) {
        TurretChekhovEntity turret = place(helper, TurretRegistration.TURRET_CHEKHOV.get(),
                TurretChekhovEntity.class);
        if (turret == null) { helper.fail("Missing turret"); return; }
        turret.setItem(TurretEntity.SLOT_AMMO_FIRST, new ItemStack(TurretAmmo.BMG50_SP.getAmmoItem(), 5));
        turret.power = 10_000L;
        turret.isOn = true;
        Zombie zombie = spawnZombie(helper, TARGET);

        boolean spawned = false;
        int start = turret.getItem(TurretEntity.SLOT_AMMO_FIRST).getCount();
        for (int i = 0; i < 200 && !spawned; i++) {
            tickTurret(helper, turret);
            if (turret.getItem(TurretEntity.SLOT_AMMO_FIRST).getCount() < start) {
                List<BulletMK4Entity> bullets = bullets(helper);
                if (bullets.isEmpty()) { helper.fail("Ammo was consumed without spawning a bullet"); return; }
                BulletMK4Entity bullet = bullets.get(0);
                if (bullet.getBulletConfig() != TurretAmmo.BMG50_SP) {
                    helper.fail("Chekhov fired the wrong bullet config"); return;
                }
                if (bullet.getDamage() != 10F) {
                    helper.fail("Chekhov bullet damage is " + bullet.getDamage() + " instead of 10"); return;
                }
                spawned = true;
            }
        }
        if (!spawned) { helper.fail("Chekhov never fired at an aligned target"); return; }
        if (turret.power >= 10_000L) { helper.fail("Firing did not consume energy"); return; }
        if (zombie.isAlive() && turret.rotationYaw == 0D && turret.aligned) {
            helper.fail("Turret reports aligned at its initial rotation"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void friendlyFiresFiveFiveSixEveryFiveTicks(GameTestHelper helper) {
        TurretFriendlyEntity turret = place(helper, TurretRegistration.TURRET_FRIENDLY.get(),
                TurretFriendlyEntity.class);
        if (turret == null) { helper.fail("Missing turret"); return; }
        turret.setItem(TurretEntity.SLOT_AMMO_FIRST,
                new ItemStack(TurretAmmo.FRIENDLY.get(0).getAmmoItem(), 10));

        turret.timer = 20;
        turret.updateFiringTick();
        if (bullets(helper).size() != 0) { helper.fail("Friendly fired before its spin-up ended"); return; }
        turret.timer = 23;
        turret.updateFiringTick();
        if (bullets(helper).size() != 0) { helper.fail("Friendly fired off its five tick cycle"); return; }
        turret.timer = 24;
        turret.updateFiringTick();
        List<BulletMK4Entity> bullets = bullets(helper);
        if (bullets.size() != 1 || bullets.get(0).getBulletConfig() != Guns4Registration.R556_SP) {
            helper.fail("Friendly did not fire a 5.56mm round on its 5 tick cycle"); return;
        }
        if (turret.getItem(TurretEntity.SLOT_AMMO_FIRST).getCount() != 9) {
            helper.fail("Friendly did not consume exactly one round"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void jeremyFiresShellEveryFortyTicks(GameTestHelper helper) {
        TurretJeremyEntity turret = place(helper, TurretRegistration.TURRET_JEREMY.get(),
                TurretJeremyEntity.class);
        if (turret == null) { helper.fail("Missing turret"); return; }
        turret.setItem(TurretEntity.SLOT_AMMO_FIRST, new ItemStack(Guns8Registration.AMMO_SHELL.get(), 4));

        turret.timer = 38;
        turret.updateFiringTick();
        if (bullets(helper).size() != 0) { helper.fail("Jeremy fired before 40 ticks"); return; }
        turret.timer = 39;
        turret.updateFiringTick();
        List<BulletMK4Entity> bullets = bullets(helper);
        if (bullets.size() != 1 || bullets.get(0).getBulletConfig() != Guns8Registration.SHELL_STOCK) {
            helper.fail("Jeremy did not fire a stock 240mm shell"); return;
        }
        if (bullets.get(0).getDamage() != 50F) { helper.fail("Jeremy shell damage is not 50"); return; }
        if (turret.getItem(TurretEntity.SLOT_AMMO_FIRST).getCount() != 3 || turret.reload != 20) {
            helper.fail("Jeremy ammo or reload timer is wrong"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void richardReloadsSeventeenRocketsAndLocksOn(GameTestHelper helper) {
        TurretRichardEntity turret = place(helper, TurretRegistration.TURRET_RICHARD.get(),
                TurretRichardEntity.class);
        if (turret == null) { helper.fail("Missing turret"); return; }
        turret.setItem(TurretEntity.SLOT_AMMO_FIRST,
                new ItemStack(RocketsRegistration.ROCKET_ML[0].getAmmoItem(), 8));
        Zombie zombie = spawnZombie(helper, TARGET);

        turret.reloadTimer = 1;
        tickTurret(helper, turret);
        if (turret.loaded != 17) { helper.fail("Richard did not load 17 rockets after its reload"); return; }

        turret.target = zombie;
        turret.tPos = turret.getEntityPos(zombie);
        turret.reloadTimer = 0;
        turret.timer = 9;
        turret.updateFiringTick();
        List<RocketEntity> rockets = helper.getLevel().getEntitiesOfClass(RocketEntity.class,
                new AABB(helper.absolutePos(TURRET)).inflate(8D));
        if (rockets.size() != 1) { helper.fail("Richard did not launch exactly one rocket"); return; }
        RocketEntity rocket = rockets.get(0);
        if (rocket.getBulletConfig() != RocketsRegistration.ROCKET_ML[0]) {
            helper.fail("Richard launched the wrong rocket config"); return;
        }
        if (rocket.getLockonTargetId() != zombie.getId()) {
            helper.fail("Richard's rocket did not lock onto the turret target"); return;
        }
        if (turret.loaded != 16 || turret.getItem(TurretEntity.SLOT_AMMO_FIRST).getCount() != 7) {
            helper.fail("Richard did not decrement its magazine and ammo"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void howardLoadsABurstAndDamagesItsTarget(GameTestHelper helper) {
        TurretHowardEntity turret = place(helper, TurretRegistration.TURRET_HOWARD.get(),
                TurretHowardEntity.class);
        if (turret == null) { helper.fail("Missing turret"); return; }
        turret.setItem(TurretEntity.SLOT_AMMO_FIRST, new ItemStack(Guns8Registration.AMMO_DGK.get(), 2));

        tickTurret(helper, turret);
        if (turret.loaded != 100 || turret.getItem(TurretEntity.SLOT_AMMO_FIRST).getCount() != 1) {
            helper.fail("Howard did not load a 100 round burst from one ammo item"); return;
        }

        Zombie zombie = spawnZombie(helper, TARGET);
        turret.target = zombie;
        turret.tPos = turret.getEntityPos(zombie);
        for (int i = 0; i < 200; i++) turret.updateFiringTick();
        if (turret.loaded != 0) { helper.fail("Howard did not use up its burst"); return; }
        if (zombie.getHealth() >= 20F && !zombie.isDeadOrDying()) {
            helper.fail("Howard's burst did no damage"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void damagedHowardIsAlwaysOnAndTargetsAnyLiving(GameTestHelper helper) {
        TurretHowardDamagedEntity turret = place(helper, TurretRegistration.TURRET_HOWARD_DAMAGED.get(),
                TurretHowardDamagedEntity.class);
        if (turret == null) { helper.fail("Missing turret"); return; }
        turret.power = 0L;
        if (!turret.isOn() || !turret.hasPower()) { helper.fail("Damaged Howard is not always on"); return; }
        if (turret.getDecetorRange() != 16D || turret.getDecetorGrace() != 5D || turret.hasThermalVision()) {
            helper.fail("Damaged Howard detection values are wrong"); return;
        }

        Cow cow = spawnCow(helper, TARGET);
        Zombie zombie = spawnZombie(helper, NEAR_TARGET);
        Player player = helper.makeMockPlayer();
        player.getAbilities().instabuild = false;
        if (!turret.entityAcceptableTarget(cow) || !turret.entityAcceptableTarget(zombie)
                || !turret.entityAcceptableTarget(player)) {
            helper.fail("Damaged Howard did not accept a living target"); return;
        }
        player.getAbilities().instabuild = true;
        if (turret.entityAcceptableTarget(player)) {
            helper.fail("Damaged Howard targeted a creative player"); return;
        }

        Player clicker = helper.makeMockPlayer();
        BlockPos pos = helper.absolutePos(TURRET);
        InteractionResult result = TurretRegistration.TURRET_HOWARD_DAMAGED.get().use(
                helper.getLevel().getBlockState(pos), helper.getLevel(), pos, clicker,
                InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        if (result != InteractionResult.PASS) { helper.fail("Damaged Howard opened a GUI"); return; }
        helper.succeed();
    }

    @GameTest(template = "blast_layout")
    public static void maxwellDrainsPowerAndScalesWithUpgrades(GameTestHelper helper) {
        TurretMaxwellEntity turret = place(helper, TurretRegistration.TURRET_MAXWELL.get(),
                TurretMaxwellEntity.class);
        if (turret == null) { helper.fail("Missing turret"); return; }

        Zombie zombie = spawnZombie(helper, TARGET);
        turret.power = 1_000_000L;
        turret.target = zombie;
        turret.tPos = turret.getEntityPos(zombie);
        turret.updateFiringTick();
        if (turret.power != 900_000L) { helper.fail("Maxwell did not drain consumption * 10"); return; }
        if (Math.abs(zombie.getHealth() - 19.75F) > 0.001F) {
            helper.fail("Maxwell base damage left " + zombie.getHealth() + " HP instead of 19.75"); return;
        }

        turret.setItem(TurretEntity.SLOT_AMMO_FIRST,
                new ItemStack(AssemblyRegistration.UPGRADE_SPEED_3.get()));
        turret.setItem(TurretEntity.SLOT_AMMO_FIRST + 1,
                new ItemStack(AssemblyRegistration.UPGRADE_EFFECT_2.get()));
        turret.setItem(TurretEntity.SLOT_AMMO_FIRST + 2,
                new ItemStack(AssemblyRegistration.UPGRADE_POWER_1.get()));
        turret.scanUpgrades();
        if (turret.redLevel != 3 || turret.greenLevel != 2 || turret.blueLevel != 1
                || turret.blackLevel != 0) {
            helper.fail("Maxwell upgrade scan is wrong"); return;
        }
        if (turret.getDecetorRange() != 70D) { helper.fail("Maxwell range does not scale with green"); return; }
        if (turret.getConsumption() != 9_700L) { helper.fail("Maxwell consumption does not scale with blue"); return; }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ persistence */

    @GameTest(template = "blast_layout")
    public static void nbtRoundTripKeepsState(GameTestHelper helper) {
        TurretChekhovEntity turret = place(helper, TurretRegistration.TURRET_CHEKHOV.get(),
                TurretChekhovEntity.class);
        if (turret == null) { helper.fail("Missing turret"); return; }
        turret.power = 12_345L;
        turret.isOn = true;
        turret.targetPlayers = true;
        turret.targetAnimals = true;
        turret.targetMobs = false;
        turret.targetMachines = false;
        turret.stattrak = 7;
        turret.setItem(TurretEntity.SLOT_AMMO_FIRST, new ItemStack(TurretAmmo.BMG50_AP.getAmmoItem(), 3));

        CompoundTag tag = turret.saveWithoutMetadata();
        BlockState state = helper.getLevel().getBlockState(helper.absolutePos(TURRET));
        TurretChekhovEntity copy = (TurretChekhovEntity) TurretRegistration.TURRET_CHEKHOV_ENTITY.get()
                .create(helper.absolutePos(TURRET), state);
        if (copy == null) { helper.fail("Could not create a block entity for NBT loading"); return; }
        copy.load(tag);

        if (copy.power != 12_345L || !copy.isOn || !copy.targetPlayers || !copy.targetAnimals
                || copy.targetMobs || copy.targetMachines || copy.stattrak != 7) {
            helper.fail("Base turret NBT fields did not round-trip"); return;
        }
        if (copy.getItem(TurretEntity.SLOT_AMMO_FIRST).getItem() != TurretAmmo.BMG50_AP.getAmmoItem()
                || copy.getItem(TurretEntity.SLOT_AMMO_FIRST).getCount() != 3) {
            helper.fail("Turret inventory did not round-trip"); return;
        }

        TurretRichardEntity richard = place(helper, TurretRegistration.TURRET_RICHARD.get(),
                TurretRichardEntity.class);
        if (richard == null) { helper.fail("Missing Richard"); return; }
        richard.loaded = 9;
        CompoundTag richardTag = richard.saveWithoutMetadata();
        TurretRichardEntity richardCopy = (TurretRichardEntity) TurretRegistration.TURRET_RICHARD_ENTITY.get()
                .create(helper.absolutePos(TURRET), state);
        richardCopy.load(richardTag);
        if (richardCopy.loaded != 9) { helper.fail("Richard's loaded rockets did not round-trip"); return; }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ helpers */

    private static <T extends TurretEntity> T place(GameTestHelper helper, Block block, Class<T> type) {
        helper.setBlock(TURRET, block);
        BlockEntity entity = helper.getBlockEntity(TURRET);
        return type.isInstance(entity) ? type.cast(entity) : null;
    }

    private static void tickTurret(GameTestHelper helper, TurretEntity turret) {
        TurretEntity.serverTick(helper.getLevel(), helper.absolutePos(TURRET),
                helper.getLevel().getBlockState(helper.absolutePos(TURRET)), turret);
    }

    private static Zombie spawnZombie(GameTestHelper helper, BlockPos relative) {
        Zombie zombie = EntityType.ZOMBIE.create(helper.getLevel());
        BlockPos pos = helper.absolutePos(relative);
        zombie.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        zombie.setNoAi(true);
        helper.getLevel().addFreshEntity(zombie);
        return zombie;
    }

    private static Cow spawnCow(GameTestHelper helper, BlockPos relative) {
        Cow cow = EntityType.COW.create(helper.getLevel());
        BlockPos pos = helper.absolutePos(relative);
        cow.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
        cow.setNoAi(true);
        helper.getLevel().addFreshEntity(cow);
        return cow;
    }

    private static List<BulletMK4Entity> bullets(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(BulletMK4Entity.class,
                new AABB(helper.absolutePos(TURRET)).inflate(8D));
    }

    private static void expectLong(GameTestHelper helper, String id, String field, long expected, long actual) {
        if (expected != actual) helper.fail(id + " " + field + " is " + actual + " instead of " + expected);
    }
    private static void expectDouble(GameTestHelper helper, String id, String field, double expected, double actual) {
        if (Math.abs(expected - actual) > 1.0E-6D) {
            helper.fail(id + " " + field + " is " + actual + " instead of " + expected);
        }
    }
    private static void expectFloat(GameTestHelper helper, String id, String field, float expected, float actual) {
        if (Math.abs(expected - actual) > 1.0E-6F) {
            helper.fail(id + " " + field + " is " + actual + " instead of " + expected);
        }
    }
}
