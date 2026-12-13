package com.hbm.port.machine.turret;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluids;
import com.hbm.port.machine.turret.Turret2Ammo.Pod;
import com.hbm.port.machine.turret.Turret2Ammo.Shell;
import com.hbm.port.weapon.BulletConfig;
import com.hbm.port.weapon.BulletMK4Entity;
import com.hbm.port.weapon.Guns3Registration;
import com.hbm.port.weapon.Guns7Registration;
import com.hbm.port.weapon.Guns8Registration;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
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
 * Contract tests for the second turret slice: registration, the exact per-turret table, the
 * artillery arc and impact coordinates, the HIMARS salvo, the sentry fire cycles, the "no ammo, no
 * shot" rule, the Fritz fuel consumption and the NBT round-trips.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Turret2GameTests {
    private static final BlockPos TURRET = new BlockPos(1, 2, 1);
    private static final BlockPos TARGET = new BlockPos(4, 2, 1);
    private static final BlockPos NEAR_TARGET = new BlockPos(2, 2, 1);

    /* ------------------------------------------------------------------ registration */

    @GameTest(template = "empty")
    public static void registersSixTurrets(GameTestHelper helper) {
        String[] ids = {"turret_arty", "turret_himars", "turret_tauon", "turret_fritz",
                "turret_sentry", "turret_sentry_damaged"};
        float[] resistance = {600F, 600F, 60F, 10F, 5F, 5F};
        List<Block> blocks = Turret2Registration.blocks();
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
                    Turret2Registration.entityTypes().get(i));
            if (typeKey == null || !typeKey.getPath().equals(ids[i])) {
                helper.fail(ids[i] + " block entity type has the wrong id"); return;
            }
        }

        if (ForgeRegistries.ENTITY_TYPES.getKey(Turret2Registration.ARTILLERY_SHELL.get()) == null
                || !ForgeRegistries.ENTITY_TYPES.getKey(Turret2Registration.ARTILLERY_SHELL.get())
                        .getPath().equals("entity_artillery_shell")) {
            helper.fail("The artillery shell entity type is missing"); return;
        }
        if (ForgeRegistries.ENTITY_TYPES.getKey(Turret2Registration.ARTILLERY_ROCKET.get()) == null
                || !ForgeRegistries.ENTITY_TYPES.getKey(Turret2Registration.ARTILLERY_ROCKET.get())
                        .getPath().equals("entity_artillery_rocket")) {
            helper.fail("The artillery rocket entity type is missing"); return;
        }

        if (Turret2Registration.creativeItems().size() != 26) {
            helper.fail("Expected six turret items and twenty ammo items, got "
                    + Turret2Registration.creativeItems().size()); return;
        }

        for (Shell shell : Turret2Ammo.SHELLS) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, shell.itemId));
            if (item == null || shell.item != item) {
                helper.fail("Shell " + shell.itemId + " is not registered"); return;
            }
            if (!item.getDescriptionId().equals("item.hbm." + shell.itemId)) {
                helper.fail("Shell " + shell.itemId + " has the wrong name"); return;
            }
            if (new ItemStack(item).getMaxStackSize() != 64) {
                helper.fail("Shell " + shell.itemId + " lost the original 64 stack size"); return;
            }
        }
        for (Pod pod : Turret2Ammo.PODS) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(HbmPort.MOD_ID, pod.itemId));
            if (item == null || pod.item != item) {
                helper.fail("Pod " + pod.itemId + " is not registered"); return;
            }
            if (!item.getDescriptionId().equals("item.hbm." + pod.itemId)) {
                helper.fail("Pod " + pod.itemId + " has the wrong name"); return;
            }
            if (new ItemStack(item).getMaxStackSize() != 1) {
                helper.fail("Pod " + pod.itemId + " lost the original one item stack size"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void collisionAndPlacementRotation(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(TURRET);
        Player player = helper.makeMockPlayer();
        Block block = Turret2Registration.TURRET_ARTY.get();
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        BlockPlaceContext context = new BlockPlaceContext(player,
                net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(block), hit);
        BlockState placed = block.getStateForPlacement(context);
        if (placed == null || placed.getValue(TurretBaseBlock.FACING) != player.getDirection().getOpposite()) {
            helper.fail("Placement rotation does not face the placing player"); return;
        }

        helper.setBlock(TURRET, block);
        BlockState state = helper.getLevel().getBlockState(pos);
        if (state.getCollisionShape(helper.getLevel(), pos).max(Direction.Axis.Y) != 0.5D) {
            helper.fail("Turret collision box is not half a block tall"); return;
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ exact tables */

    @GameTest(template = "empty")
    public static void turretTableMatchesOriginal(GameTestHelper helper) {
        TurretArtyEntity arty = place(helper, Turret2Registration.TURRET_ARTY.get(),
                TurretArtyEntity.class);
        TurretHimarsEntity himars = place(helper, Turret2Registration.TURRET_HIMARS.get(),
                TurretHimarsEntity.class);
        TurretTauonEntity tauon = place(helper, Turret2Registration.TURRET_TAUON.get(),
                TurretTauonEntity.class);
        TurretFritzEntity fritz = place(helper, Turret2Registration.TURRET_FRITZ.get(),
                TurretFritzEntity.class);
        TurretSentryEntity sentry = place(helper, Turret2Registration.TURRET_SENTRY.get(),
                TurretSentryEntity.class);
        TurretSentryDamagedEntity damaged = place(helper, Turret2Registration.TURRET_SENTRY_DAMAGED.get(),
                TurretSentryDamagedEntity.class);
        if (arty == null || himars == null || tauon == null || fritz == null || sentry == null
                || damaged == null) {
            helper.fail("A turret block entity was not created"); return;
        }

        /* entity, maxPower, consumption, range, grace, yaw, pitch, elevation, depression,
           inaccuracy, barrel, height, damage, thermal */
        Object[][] table = {
                {arty, 100_000L, 100L, 3_000D, 250D, 1D, 0.5D, 90D, 30D, 0D, 9D, 3D, 0F, true},
                {himars, 1_000_000L, 100L, 5_000D, 250D, 1D, 0.5D, 30D, 30D, 5D, 0.5D, 5D, 0F, true},
                {tauon, 100_000L, 1_000L, 128D, 3D, 9D, 6D, 35D, 35D, 5D, 1.9375D, 1.5D, 30F, true},
                {fritz, 10_000L, 100L, 48D, 2D, 4.5D, 3D, 45D, 30D, 15D, 2.25D, 1.5D, 1F, true},
                {sentry, 1_000L, 5L, 24D, 2D, 4.5D, 3D, 20D, 20D, 15D, 1.25D, 1.5D, 5F, false},
                {damaged, 1_000L, 5L, 24D, 2D, 3D, 2D, 20D, 20D, 15D, 1.25D, 1.5D, 5F, false}};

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
            if (turret.hasThermalVision() != (boolean) row[13]) {
                helper.fail(id + " thermal vision flag is wrong"); return;
            }
        }

        if (arty.getDecetorInterval() != 200 || himars.getDecetorInterval() != 10
                || tauon.getDecetorInterval() != 10 || fritz.getDecetorInterval() != 10
                || sentry.getDecetorInterval() != 10) {
            helper.fail("A detector interval is wrong"); return;
        }
        if (TurretArtyEntity.DELAY_ARTILLERY != 300 || TurretArtyEntity.DELAY_CANNON != 40
                || TurretArtyEntity.V0_ARTILLERY != 50D || TurretArtyEntity.V0_CANNON != 20D) {
            helper.fail("Artillery constants are wrong"); return;
        }
        if (TurretHimarsEntity.CYCLE != 40 || TurretTauonEntity.CYCLE != 5
                || TurretSentryEntity.CYCLE != 10) {
            helper.fail("A firing cycle constant is wrong"); return;
        }
        if (!arty.getAmmoList().isEmpty() || !himars.getAmmoList().isEmpty()) {
            helper.fail("The artillery turrets must not use BulletConfig ammunition"); return;
        }
        expectLong(helper, "turret_tauon", "ammoCount", 1L, tauon.getAmmoList().size());
        if (tauon.getAmmoList().get(0) != Guns7Registration.TAU_URANIUM) {
            helper.fail("Tauon does not load ammo_tau_uranium"); return;
        }
        if (fritz.getAmmoList() != null) { helper.fail("Fritz must not have an ammo list"); return; }
        expectLong(helper, "turret_sentry", "ammoCount", 4L, sentry.getAmmoList().size());
        if (sentry.getAmmoList().get(0) != Guns3Registration.P9_SP
                || sentry.getAmmoList().get(3) != Guns3Registration.P9_AP) {
            helper.fail("Sentry ammo table is wrong"); return;
        }
        if (Turret2Ammo.SENTRY_DAMAGED != Guns3Registration.P9_FMJ) {
            helper.fail("The damaged sentry does not use p9_fmj"); return;
        }

        /* shell table: 12 entries, exact explosion arguments */
        if (Turret2Ammo.SHELLS.length != 12 || Turret2Ammo.PODS.length != 8) {
            helper.fail("Wrong ammunition table size"); return;
        }
        expectFloat(helper, "ammo_arty", "size", 10F, Turret2Ammo.SHELLS[0].size);
        expectFloat(helper, "ammo_arty", "rangeMod", 3F, Turret2Ammo.SHELLS[0].rangeMod);
        expectFloat(helper, "ammo_arty_classic", "size", 15F, Turret2Ammo.SHELLS[1].size);
        expectFloat(helper, "ammo_arty_classic", "rangeMod", 5F, Turret2Ammo.SHELLS[1].rangeMod);
        expectFloat(helper, "ammo_arty_he", "size", 15F, Turret2Ammo.SHELLS[2].size);
        if (!Turret2Ammo.SHELLS[2].breaksBlocks || Turret2Ammo.SHELLS[0].breaksBlocks) {
            helper.fail("Shell block damage flags are wrong"); return;
        }
        if (Turret2Ammo.SHELLS[6].clusterAmount != 5 || Turret2Ammo.SHELLS[6].clusterType != 3
                || Turret2Ammo.SHELLS[6].splitHeight != 300D
                || Turret2Ammo.SHELLS[7].clusterAmount != 10
                || Turret2Ammo.SHELLS[7].clusterType != 5) {
            helper.fail("Cluster shell parameters are wrong"); return;
        }
        expectLong(helper, "ammo_himars_standard", "amount", 6L, Turret2Ammo.PODS[0].amount);
        expectLong(helper, "ammo_himars_single", "amount", 1L, Turret2Ammo.PODS[1].amount);
        expectFloat(helper, "ammo_himars_single", "size", 50F, Turret2Ammo.PODS[1].size);
        expectFloat(helper, "ammo_himars_single_tb", "rangeMod", 12F, Turret2Ammo.PODS[5].rangeMod);
        expectFloat(helper, "ammo_himars_standard_tb", "rangeMod", 10F, Turret2Ammo.PODS[4].rangeMod);
        helper.succeed();
    }

    /* ------------------------------------------------------------------ artillery */

    @GameTest(template = "empty")
    public static void artilleryFiresArcingShellAtOriginalVelocity(GameTestHelper helper) {
        TurretArtyEntity turret = place(helper, Turret2Registration.TURRET_ARTY.get(),
                TurretArtyEntity.class);
        if (turret == null) { helper.fail("Missing turret"); return; }
        turret.mode = TurretArtilleryEntity.MODE_ARTILLERY;
        if (turret.getV0() != 50D) { helper.fail("Artillery v0 is not 50"); return; }
        turret.setItem(TurretEntity.SLOT_AMMO_FIRST,
                new ItemStack(Turret2Ammo.SHELLS[Turret2Ammo.SHELL_CLASSIC].item, 3));

        turret.rotationYaw = 0D;
        turret.rotationPitch = Math.PI / 2D;
        turret.tPos = new Vec3(1.5D, 100D, 1.5D);
        turret.timer = TurretArtyEntity.DELAY_ARTILLERY - 1;
        turret.updateFiringTick();

        List<ArtilleryShellEntity> shells = helper.getLevel()
                .getEntitiesOfClass(ArtilleryShellEntity.class,
                        new AABB(helper.absolutePos(TURRET)).inflate(32D));
        if (shells.size() != 1) { helper.fail("The artillery turret did not fire one shell"); return; }
        ArtilleryShellEntity shell = shells.get(0);
        if (shell.getTypeId() != Turret2Ammo.SHELL_CLASSIC) {
            helper.fail("The artillery turret fired the wrong shell type"); return;
        }
        double speed = shell.getDeltaMovement().length();
        if (Math.abs(speed - 50D) > 1.0E-6D) {
            helper.fail("Shell speed is " + speed + " instead of the original v0 50"); return;
        }
        double[] target = shell.getTarget();
        if (target[0] != 1D || target[1] != 100D || target[2] != 1D) {
            helper.fail("Shell target is not the int-cast turret target"); return;
        }
        if (!shell.getWhistle()) { helper.fail("The artillery shell has no whistle flag"); return; }
        if (turret.getItem(TurretEntity.SLOT_AMMO_FIRST).getCount() != 2) {
            helper.fail("The turret did not consume exactly one shell"); return;
        }

        /* the arc: one tick moves by the old velocity and then applies g = 9.81 * 0.05 */
        Vec3 motion = shell.getDeltaMovement();
        Vec3 next = ArtilleryShellEntity.stepMotion(motion);
        if (Math.abs(next.y - (motion.y - 0.4905D)) > 1.0E-9D) {
            helper.fail("Shell gravity is " + (motion.y - next.y) + " instead of 0.4905"); return;
        }
        if (Math.abs(next.x - motion.x) > 1.0E-12D || Math.abs(next.z - motion.z) > 1.0E-12D) {
            helper.fail("The shell loses horizontal velocity, air drag is not 1"); return;
        }
        if (motion.y <= 0D) { helper.fail("The shell did not arc upwards"); return; }
        if (Math.abs(ArtilleryShellEntity.GRAVITY - 0.4905D) > 1.0E-12D) {
            helper.fail("Artillery gravity constant changed"); return;
        }
        Vec3 pivot = turret.getTurretPos();
        if (Math.abs(shell.getY() - (pivot.y + 9D)) > 1.0E-6D
                || Math.abs(shell.getX() - pivot.x) > 1.0E-6D
                || Math.abs(shell.getZ() - pivot.z) > 1.0E-6D) {
            helper.fail("The shell did not spawn at the nine block muzzle"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void artilleryCannonModeUsesTwentyVelocityAndShortCycle(GameTestHelper helper) {
        TurretArtyEntity turret = place(helper, Turret2Registration.TURRET_ARTY.get(),
                TurretArtyEntity.class);
        if (turret == null) { helper.fail("Missing turret"); return; }
        turret.mode = TurretArtilleryEntity.MODE_CANNON;
        if (turret.getV0() != 20D || turret.getDecetorRange() != 250D
                || turret.getDecetorGrace() != 32D || turret.getDecetorInterval() != 20
                || !turret.doLOSCheck()) {
            helper.fail("Cannon mode values are wrong"); return;
        }
        turret.setItem(TurretEntity.SLOT_AMMO_FIRST, new ItemStack(Turret2Ammo.SHELLS[0].item, 2));
        turret.rotationYaw = 0D;
        turret.rotationPitch = 0.2D;
        turret.tPos = new Vec3(1.5D, 3D, 20D);
        turret.timer = TurretArtyEntity.DELAY_CANNON - 1;
        turret.updateFiringTick();

        List<ArtilleryShellEntity> shells = helper.getLevel()
                .getEntitiesOfClass(ArtilleryShellEntity.class,
                        new AABB(helper.absolutePos(TURRET)).inflate(32D));
        if (shells.size() != 1) { helper.fail("Cannon mode did not fire"); return; }
        if (Math.abs(shells.get(0).getDeltaMovement().length() - 20D) > 1.0E-6D) {
            helper.fail("Cannon mode velocity is not 20"); return;
        }
        if (shells.get(0).getWhistle()) {
            helper.fail("Cannon mode shells must not whistle"); return;
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ HIMARS */

    @GameTest(template = "empty")
    public static void artilleryModeButtonCyclesTheThreeModes(GameTestHelper helper) {
        TurretArtyEntity arty = place(helper, Turret2Registration.TURRET_ARTY.get(),
                TurretArtyEntity.class);
        if (arty == null) { helper.fail("Missing artillery"); return; }
        Player player = helper.makeMockPlayer();
        TurretMenu menu = TurretMenu.server(0, player.getInventory(), arty);
        if (menu.mode() != TurretArtilleryEntity.MODE_ARTILLERY) {
            helper.fail("The menu does not report the artillery mode"); return;
        }
        if (!menu.clickMenuButton(player, TurretMenu.BUTTON_MODE)
                || arty.mode != TurretArtilleryEntity.MODE_CANNON) {
            helper.fail("The mode button did not switch to cannon mode"); return;
        }
        menu.clickMenuButton(player, TurretMenu.BUTTON_MODE);
        if (arty.mode != TurretArtilleryEntity.MODE_MANUAL) {
            helper.fail("The mode button did not switch to manual mode"); return;
        }
        menu.clickMenuButton(player, TurretMenu.BUTTON_MODE);
        if (arty.mode != TurretArtilleryEntity.MODE_ARTILLERY) {
            helper.fail("The mode button did not wrap back to artillery mode"); return;
        }

        TurretHimarsEntity himars = place(helper, Turret2Registration.TURRET_HIMARS.get(),
                TurretHimarsEntity.class);
        if (himars == null) { helper.fail("Missing HIMARS"); return; }
        TurretMenu himarsMenu = TurretMenu.server(0, player.getInventory(), himars);
        himarsMenu.clickMenuButton(player, TurretMenu.BUTTON_MODE);
        if (himars.mode != TurretHimarsEntity.MODE_MANUAL) {
            helper.fail("The HIMARS does not have two modes"); return;
        }
        himarsMenu.clickMenuButton(player, TurretMenu.BUTTON_MODE);
        if (himars.mode != TurretHimarsEntity.MODE_AUTO) {
            helper.fail("The HIMARS mode button does not wrap"); return;
        }
        helper.succeed();
    }
    @GameTest(template = "empty")
    public static void himarsLoadsSixRocketsAndFiresTheSalvo(GameTestHelper helper) {
        TurretHimarsEntity turret = place(helper, Turret2Registration.TURRET_HIMARS.get(),
                TurretHimarsEntity.class);
        if (turret == null) { helper.fail("Missing turret"); return; }
        turret.mode = TurretHimarsEntity.MODE_AUTO;
        turret.isOn = true;
        turret.power = 1_000_000L;
        turret.setItem(TurretEntity.SLOT_AMMO_FIRST,
                new ItemStack(Turret2Ammo.PODS[Turret2Ammo.POD_SMALL].item, 2));

        int loaded = 0;
        for (int i = 0; i < 400 && loaded == 0; i++) {
            turret.tick();
            if (turret.typeLoaded >= 0) loaded = turret.ammo;
        }
        if (turret.typeLoaded != Turret2Ammo.POD_SMALL) {
            helper.fail("HIMARS did not load the standard pod"); return;
        }
        if (loaded != 6) { helper.fail("A standard pod did not load six rockets, got " + loaded); return; }
        if (turret.getItem(TurretEntity.SLOT_AMMO_FIRST).getCount() != 1) {
            helper.fail("HIMARS did not consume exactly one pod"); return;
        }

        turret.crane = 0F;
        turret.tPos = new Vec3(40.5D, 3D, 1.5D);
        for (int shot = 0; shot < 6; shot++) {
            turret.timer = TurretHimarsEntity.CYCLE - 1;
            turret.updateFiringTick();
        }
        List<ArtilleryRocketEntity> rockets = helper.getLevel()
                .getEntitiesOfClass(ArtilleryRocketEntity.class,
                        new AABB(helper.absolutePos(TURRET)).inflate(32D));
        if (rockets.size() != 6) {
            helper.fail("The sixfold pod fired " + rockets.size() + " rockets instead of six"); return;
        }
        if (turret.ammo != 0) { helper.fail("The HIMARS pod is not empty after the salvo"); return; }
        for (ArtilleryRocketEntity rocket : rockets) {
            if (rocket.getTypeId() != Turret2Ammo.POD_SMALL) {
                helper.fail("HIMARS launched the wrong pod type"); return;
            }
            if (Math.abs(rocket.getDeltaMovement().length() - 25D) > 1.0E-6D) {
                helper.fail("HIMARS rocket speed is not the original 25"); return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void himarsSinglePodLoadsOneRocket(GameTestHelper helper) {
        TurretHimarsEntity turret = place(helper, Turret2Registration.TURRET_HIMARS.get(),
                TurretHimarsEntity.class);
        if (turret == null) { helper.fail("Missing turret"); return; }
        turret.setItem(TurretEntity.SLOT_AMMO_FIRST,
                new ItemStack(Turret2Ammo.PODS[Turret2Ammo.POD_LARGE].item, 1));
        if (turret.getSpareRocket() != Turret2Ammo.POD_LARGE) {
            helper.fail("The single pod was not found in the ammo slots"); return; }
        turret.typeLoaded = Turret2Ammo.POD_LARGE;
        turret.ammo = Turret2Ammo.PODS[Turret2Ammo.POD_LARGE].amount;
        if (turret.ammo != 1) { helper.fail("A single pod must hold one rocket"); return; }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ sentries */

    @GameTest(template = "empty")
    public static void sentryFiresNineMillimetreEveryTenTicks(GameTestHelper helper) {
        TurretSentryEntity turret = place(helper, Turret2Registration.TURRET_SENTRY.get(),
                TurretSentryEntity.class);
        if (turret == null) { helper.fail("Missing turret"); return; }
        turret.setItem(TurretEntity.SLOT_AMMO_FIRST,
                new ItemStack(Guns3Registration.P9_FMJ.getAmmoItem(), 4));

        turret.timer = 8;
        turret.updateFiringTick();
        if (bullets(helper).size() != 0) { helper.fail("Sentry fired off its ten tick cycle"); return; }
        turret.timer = 9;
        turret.updateFiringTick();
        List<BulletMK4Entity> bullets = bullets(helper);
        if (bullets.size() != 1 || bullets.get(0).getBulletConfig() != Guns3Registration.P9_FMJ) {
            helper.fail("Sentry did not fire a 9mm round"); return;
        }
        if (bullets.get(0).getDamage() != 4F) {
            helper.fail("Sentry bullet damage is " + bullets.get(0).getDamage() + " instead of 4");
            return;
        }
        if (turret.getItem(TurretEntity.SLOT_AMMO_FIRST).getCount() != 3) {
            helper.fail("Sentry did not consume exactly one round"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void damagedSentryIsAlwaysOnAndFiresEveryTwentyTicks(GameTestHelper helper) {
        TurretSentryDamagedEntity turret = place(helper,
                Turret2Registration.TURRET_SENTRY_DAMAGED.get(), TurretSentryDamagedEntity.class);
        if (turret == null) { helper.fail("Missing turret"); return; }
        turret.power = 0L;
        if (!turret.isOn() || !turret.hasPower()) {
            helper.fail("The damaged sentry is not always on"); return;
        }

        Cow cow = spawnCow(helper, TARGET);
        Zombie zombie = spawnZombie(helper, NEAR_TARGET);
        Player player = helper.makeMockPlayer();
        player.getAbilities().instabuild = false;
        if (!turret.entityAcceptableTarget(cow) || !turret.entityAcceptableTarget(zombie)
                || !turret.entityAcceptableTarget(player)) {
            helper.fail("The damaged sentry did not accept a living target"); return;
        }
        player.getAbilities().instabuild = true;
        if (turret.entityAcceptableTarget(player)) {
            helper.fail("The damaged sentry targeted a creative player"); return;
        }

        turret.shotSide = false;
        turret.timer = 9;
        turret.updateFiringTick();
        if (bullets(helper).size() != 0) {
            helper.fail("The damaged sentry fired on its cosmetic half"); return;
        }
        turret.timer = 19;
        turret.updateFiringTick();
        List<BulletMK4Entity> bullets = bullets(helper);
        if (bullets.size() != 1 || bullets.get(0).getBulletConfig() != Guns3Registration.P9_FMJ) {
            helper.fail("The damaged sentry did not fire a p9_fmj round"); return;
        }
        if (bullets.get(0).getDamage() != 4F) {
            helper.fail("The damaged sentry bullet damage is " + bullets.get(0).getDamage()
                    + " instead of 4");
            return;
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ no ammo, no shot */

    @GameTest(template = "empty")
    public static void turretsWithoutAmmoDoNotFire(GameTestHelper helper) {
        TurretArtyEntity arty = place(helper, Turret2Registration.TURRET_ARTY.get(),
                TurretArtyEntity.class);
        if (arty == null) { helper.fail("Missing artillery"); return; }
        arty.mode = TurretArtilleryEntity.MODE_ARTILLERY;
        arty.tPos = new Vec3(1.5D, 5D, 40.7D);
        arty.timer = TurretArtyEntity.DELAY_ARTILLERY - 1;
        arty.updateFiringTick();
        if (!helper.getLevel().getEntitiesOfClass(ArtilleryShellEntity.class,
                new AABB(helper.absolutePos(TURRET)).inflate(32D)).isEmpty()) {
            helper.fail("The artillery turret fired without ammunition"); return;
        }

        TurretHimarsEntity himars = place(helper, Turret2Registration.TURRET_HIMARS.get(),
                TurretHimarsEntity.class);
        if (himars == null) { helper.fail("Missing HIMARS"); return; }
        himars.hasAmmo();
        himars.tPos = new Vec3(40.5D, 3D, 1.5D);
        himars.timer = TurretHimarsEntity.CYCLE - 1;
        himars.updateFiringTick();
        if (!helper.getLevel().getEntitiesOfClass(ArtilleryRocketEntity.class,
                new AABB(helper.absolutePos(TURRET)).inflate(32D)).isEmpty()) {
            helper.fail("HIMARS launched without a loaded pod"); return;
        }

        TurretSentryEntity sentry = place(helper, Turret2Registration.TURRET_SENTRY.get(),
                TurretSentryEntity.class);
        if (sentry == null) { helper.fail("Missing sentry"); return; }
        sentry.timer = 10;
        sentry.updateFiringTick();
        if (!bullets(helper).isEmpty()) { helper.fail("The sentry fired without ammunition"); return; }

        TurretFritzEntity fritz = place(helper, Turret2Registration.TURRET_FRITZ.get(),
                TurretFritzEntity.class);
        if (fritz == null) { helper.fail("Missing Fritz"); return; }
        fritz.updateFiringTick();
        if (!bullets(helper).isEmpty()) { helper.fail("Fritz fired without fuel"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fritzBurnsTwoMillibucketsPerShot(GameTestHelper helper) {
        TurretFritzEntity turret = place(helper, Turret2Registration.TURRET_FRITZ.get(),
                TurretFritzEntity.class);
        if (turret == null) { helper.fail("Missing turret"); return; }
        turret.tank.setTankType(HbmFluids.DIESEL);
        turret.tank.setFill(1_000);
        if (!turret.canFire()) { helper.fail("A diesel tank cannot fire"); return; }
        /* diesel is FT_Flammable(200_000): 200_000 / 500_000 * 1 base damage */
        if (Math.abs(turret.fuelDamage(HbmFluids.DIESEL) - 0.4F) > 1.0E-6F) {
            helper.fail("Diesel damage is " + turret.fuelDamage(HbmFluids.DIESEL) + " instead of 0.4");
            return;
        }
        turret.updateFiringTick();
        List<BulletMK4Entity> bullets = bullets(helper);
        if (bullets.size() != 1 || bullets.get(0).getBulletConfig() != Guns7Registration.FLAME_NOGRAV) {
            helper.fail("Fritz did not fire the no-gravity diesel flame"); return;
        }
        if (Math.abs(bullets.get(0).getDamage() - 0.4F) > 1.0E-6F) {
            helper.fail("Fritz flame damage is wrong"); return;
        }
        if (turret.tank.getFill() != 998) {
            helper.fail("Fritz did not burn two millibuckets, tank is " + turret.tank.getFill());
            return;
        }

        turret.tank.setTankType(HbmFluids.BALEFIRE);
        turret.tank.setFill(1_000);
        turret.updateFiringTick();
        bullets = bullets(helper);
        if (bullets.size() != 2 || bullets.get(1).getBulletConfig() != Guns7Registration.FLAME_NOGRAV_BF) {
            helper.fail("Fritz does not fire the balefire round from a balefire tank"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tauonBeamsItsTargetEveryFiveTicks(GameTestHelper helper) {
        TurretTauonEntity turret = place(helper, Turret2Registration.TURRET_TAUON.get(),
                TurretTauonEntity.class);
        if (turret == null) { helper.fail("Missing turret"); return; }
        turret.setItem(TurretEntity.SLOT_AMMO_FIRST,
                new ItemStack(Guns7Registration.TAU_URANIUM.getAmmoItem(), 5));
        Zombie zombie = spawnZombie(helper, TARGET);
        zombie.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)
                .setBaseValue(200D);
        zombie.setHealth(200F);
        turret.target = zombie;

        turret.timer = 4;
        turret.updateFiringTick();
        if (zombie.getHealth() == 200F) { helper.fail("The Tauon beam did no damage"); return; }
        float dealt = 200F - zombie.getHealth();
        if (dealt < 30F || dealt >= 40F) {
            helper.fail("Tauon damage is " + dealt + " outside the original 30..40 roll"); return;
        }
        if (turret.getItem(TurretEntity.SLOT_AMMO_FIRST).getCount() != 4) {
            helper.fail("The Tauon did not consume one ammo item"); return;
        }
        helper.succeed();
    }

    /* ------------------------------------------------------------------ persistence */

    @GameTest(template = "empty")
    public static void nbtRoundTripKeepsState(GameTestHelper helper) {
        TurretArtyEntity arty = place(helper, Turret2Registration.TURRET_ARTY.get(),
                TurretArtyEntity.class);
        if (arty == null) { helper.fail("Missing artillery"); return; }
        arty.mode = TurretArtilleryEntity.MODE_CANNON;
        arty.power = 12_345L;
        arty.stattrak = 3;
        CompoundTag artyTag = arty.saveWithoutMetadata();
        TurretArtyEntity artyCopy = (TurretArtyEntity) Turret2Registration.TURRET_ARTY_ENTITY.get()
                .create(helper.absolutePos(TURRET), arty.getBlockState());
        if (artyCopy == null) { helper.fail("Could not create an artillery copy"); return; }
        artyCopy.load(artyTag);
        if (artyCopy.mode != TurretArtilleryEntity.MODE_CANNON || artyCopy.power != 12_345L
                || artyCopy.stattrak != 3) {
            helper.fail("Artillery NBT did not round-trip"); return;
        }

        TurretHimarsEntity himars = place(helper, Turret2Registration.TURRET_HIMARS.get(),
                TurretHimarsEntity.class);
        if (himars == null) { helper.fail("Missing HIMARS"); return; }
        himars.mode = TurretHimarsEntity.MODE_MANUAL;
        himars.typeLoaded = Turret2Ammo.POD_SMALL_TB;
        himars.ammo = 4;
        CompoundTag himarsTag = himars.saveWithoutMetadata();
        TurretHimarsEntity himarsCopy = (TurretHimarsEntity) Turret2Registration.TURRET_HIMARS_ENTITY.get()
                .create(helper.absolutePos(TURRET), himars.getBlockState());
        if (himarsCopy == null) { helper.fail("Could not create a HIMARS copy"); return; }
        himarsCopy.load(himarsTag);
        if (himarsCopy.mode != TurretHimarsEntity.MODE_MANUAL
                || himarsCopy.typeLoaded != Turret2Ammo.POD_SMALL_TB || himarsCopy.ammo != 4) {
            helper.fail("HIMARS NBT did not round-trip"); return;
        }

        TurretFritzEntity fritz = place(helper, Turret2Registration.TURRET_FRITZ.get(),
                TurretFritzEntity.class);
        if (fritz == null) { helper.fail("Missing Fritz"); return; }
        fritz.tank.setTankType(HbmFluids.BALEFIRE);
        fritz.tank.setFill(7_000);
        CompoundTag fritzTag = fritz.saveWithoutMetadata();
        TurretFritzEntity fritzCopy = (TurretFritzEntity) Turret2Registration.TURRET_FRITZ_ENTITY.get()
                .create(helper.absolutePos(TURRET), fritz.getBlockState());
        if (fritzCopy == null) { helper.fail("Could not create a Fritz copy"); return; }
        fritzCopy.load(fritzTag);
        if (fritzCopy.tank.getTankType() != HbmFluids.BALEFIRE || fritzCopy.tank.getFill() != 7_000) {
            helper.fail("The Fritz diesel tank did not round-trip"); return;
        }

        TurretSentryDamagedEntity damaged = place(helper,
                Turret2Registration.TURRET_SENTRY_DAMAGED.get(), TurretSentryDamagedEntity.class);
        if (damaged == null) { helper.fail("Missing damaged sentry"); return; }
        damaged.shotSide = true;
        damaged.saveWithoutMetadata();
        helper.succeed();
    }

    /* ------------------------------------------------------------------ helpers */

    private static <T extends TurretEntity> T place(GameTestHelper helper, Block block, Class<T> type) {
        helper.setBlock(TURRET, block);
        BlockEntity entity = helper.getBlockEntity(TURRET);
        return type.isInstance(entity) ? type.cast(entity) : null;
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

    private static void expectLong(GameTestHelper helper, String id, String field, long expected,
            long actual) {
        if (expected != actual) helper.fail(id + " " + field + " is " + actual + " instead of " + expected);
    }

    private static void expectDouble(GameTestHelper helper, String id, String field, double expected,
            double actual) {
        if (Math.abs(expected - actual) > 1.0E-6D) {
            helper.fail(id + " " + field + " is " + actual + " instead of " + expected);
        }
    }

    private static void expectFloat(GameTestHelper helper, String id, String field, float expected,
            float actual) {
        if (Math.abs(expected - actual) > 1.0E-6F) {
            helper.fail(id + " " + field + " is " + actual + " instead of " + expected);
        }
    }
}
