package com.hbm.port.machine.satellite;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.trait.PollutionType;
import com.hbm.port.nuke.NukeExplosion;
import com.hbm.port.pollution.PollutionHandler;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the twelve satellite effect classes: the launch-id/class table, the original
 * cooldowns, ranges, damage, mining and science values, the death-ray blast, the precision laser
 * strike, the miner cargo and its dock delivery, the ASAT hit, the detector and mapper replies, the
 * one-shot Horizons flag, the resonator target height, the dock command API and the NBT keys.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class SatelliteFxGameTests {
    @GameTest(template = "empty")
    public static void effectClassesMatchTheOriginalIds(GameTestHelper helper) {
        Object[][] table = {
                {0, SatelliteMapper.class, "NOT_A_SPY_SATELLITE_:)", true, SatelliteType.SPY},
                {1, SatelliteScanner.class, "DEPTH_SCANNER", true, SatelliteType.SCANNER},
                {3, SatelliteDeathRay.class, "ORBITAL_FUN_PLATFORM_:)", true, SatelliteType.DEATH_RAY},
                {4, SatelliteResonator.class, "XEN_RELAY", true, SatelliteType.XENIUM_RESONATOR},
                {5, SatelliteRelay.class, "DIMENSIONAL_RELAY", true, SatelliteType.RELAY},
                {6, SatelliteMiner.class, "ASTEROID_MINER", false, SatelliteType.MINER_ASTRO},
                {7, SatelliteLunarMiner.class, "LUNAR_MINER", false, SatelliteType.MINER_LUNAR},
                {8, SatelliteHorizons.class, "PAYLOAD_UNKNOWN", false, null},
                {9, SatellitePrecisionLaser.class, "ORBITAL_TATOO_REMOVER", true, SatelliteType.PRECISION_LASER},
                {10, SatelliteDetector.class, "UWB_EMISSION_DETECTOR", true, SatelliteType.DETECTOR},
                {12, SatelliteScience.class, "SCIENCE_PROBE", true, SatelliteType.SCIENCE},
                {13, SatelliteASAT.class, "ORBITAL_MISSILE_PLATFORM", true, SatelliteType.ASAT}
        };
        for (Object[] row : table) {
            SatelliteBase satellite = SatelliteRegistry.createFromId((Integer) row[0]);
            if (satellite == null || !((Class<?>) row[1]).isInstance(satellite)) {
                helper.fail("Registry id " + row[0] + " is not a " + ((Class<?>) row[1]).getSimpleName()); return;
            }
            if (satellite.getID() != (Integer) row[0] || !satellite.getType().equals(row[2])) {
                helper.fail("Registry id " + row[0] + " lost its id/type"); return;
            }
            if (satellite.isTrackable() != (Boolean) row[3]) {
                helper.fail("Registry id " + row[0] + " changed isTrackable"); return;
            }
            if (row[4] != null) {
                SatelliteType type = (SatelliteType) row[4];
                if (!((Class<?>) row[1]).isInstance(SatelliteRegistry.createFromItem(
                        new ItemStack(SatelliteRegistration.satellite(type))))) {
                    helper.fail(type.id() + " does not launch " + ((Class<?>) row[1]).getSimpleName()); return;
                }
                if (SatelliteRegistry.idOf(type) != (Integer) row[0]) {
                    helper.fail(type.id() + " lost its registry id"); return;
                }
            }
        }
        /* SatelliteRadar and SatelliteRayScan are out of this slice and stay plain entries. */
        if (SatelliteRegistry.createFromId(2).getClass() != SatelliteBase.class
                || SatelliteRegistry.createFromId(11).getClass() != SatelliteBase.class) {
            helper.fail("The radar/ray-scan placeholders changed class"); return;
        }
        if (SatelliteRegistry.createFromId(14) != null) { helper.fail("Id 14 launched a satellite"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deathRayChargesFiveMinutesAndBlasts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos base = new BlockPos(origin.getX() + 4, 250, origin.getZ() + 4);
        level.getChunk((base.getX() - 4) >> 4, (base.getZ() - 4) >> 4);
        level.getChunk((base.getX() + 4) >> 4, (base.getZ() + 4) >> 4);
        buildPlate(level, base.below(), 4);

        if (SatelliteDeathRay.CHARGE_TIME != 6_000 || SatelliteDeathRay.BLAST_RADIUS != 40
                || SatelliteDeathRay.BLAST_DELAY != 60) {
            helper.fail("The death ray constants changed"); return;
        }
        int x = base.getX();
        int z = base.getZ();
        int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        if (surface != base.getY()) { helper.fail("The test plate is not at y " + base.getY()); return; }

        SatelliteDeathRay ray = new SatelliteDeathRay();
        ray.lastShot = level.getGameTime() - SatelliteDeathRay.CHARGE_TIME - 1L;
        ray.setTarget(x, z);
        if (!ray.canFire(level)) { helper.fail("The death ray cannot fire after a full charge"); return; }
        ray.onCommand(level, SatelliteDeathRay.CMD_FIRE);
        long shot = level.getGameTime();
        if (ray.lastShot != shot) { helper.fail("The death ray did not record its shot"); return; }

        AABB box = new AABB(x - 8, surface - 8, z - 8, x + 8, surface + 8, z + 8);
        List<SatelliteDeathBlastEntity> blasts = level.getEntitiesOfClass(SatelliteDeathBlastEntity.class, box);
        if (blasts.size() != 1) { helper.fail("The death ray spawned " + blasts.size() + " blast entities"); return; }
        SatelliteDeathBlastEntity blast = blasts.get(0);
        if (blast.getY() != surface || blast.getX() != x || blast.getZ() != z) {
            helper.fail("The death blast is not at the target surface"); return;
        }

        ray.onCommand(level, SatelliteDeathRay.CMD_FIRE);
        if (ray.lastShot != shot) { helper.fail("The death ray fired during its charge"); return; }
        ray.onCommand(level, SatelliteDeathRay.CMD_CANFIRE);
        if (!"FALSE".equals(ray.tx)) { helper.fail("canfire did not report the charge: " + ray.tx); return; }

        Cow cow = new Cow(EntityType.COW, level);
        cow.setPos(x + 1.5D, surface, z + 0.5D);
        level.addFreshEntity(cow);

        for (int i = 0; i < SatelliteDeathBlastEntity.MAX_AGE; i++) blast.tick();
        if (!blast.isRemoved()) { helper.fail("The death blast did not expire after 60 ticks"); return; }
        List<NukeExplosion> nukes = level.getEntitiesOfClass(NukeExplosion.class, box);
        if (nukes.size() != 1) { helper.fail("The death blast spawned " + nukes.size() + " nukes"); return; }
        NukeExplosion nuke = nukes.get(0);
        if (nuke.strength != 80 || nuke.length != 40 || nuke.fallout) {
            helper.fail("The death blast is not the dry radius 40 MK5: " + nuke.strength + "/"
                    + nuke.length + "/" + nuke.fallout); return;
        }

        nuke.tick();
        if (!cow.isDeadOrDying()) { helper.fail("The death blast did not damage the cow"); return; }
        for (int i = 0; i < 400 && !nuke.isRemoved(); i++) nuke.tick();
        int remaining = 0;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                if (!level.getBlockState(base.offset(dx, -1, dz)).isAir()) remaining++;
            }
        }
        if (remaining == 81) { helper.fail("The death blast did not destroy any plate blocks"); return; }
        nuke.discard();

        ray.lastShot = 123_456L;
        CompoundTag tag = new CompoundTag();
        ray.writeToNBT(tag);
        SatelliteDeathRay copy = new SatelliteDeathRay();
        copy.readFromNBT(tag);
        if (copy.lastShot != 123_456L) { helper.fail("The death ray lastShot NBT changed"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void precisionLaserKeepsTheOriginalChargeRangeAndDamage(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        BlockPos base = new BlockPos(origin.getX() + 40, 250, origin.getZ() + 40);
        level.getChunk(base.getX() >> 4, base.getZ() >> 4);

        if (SatellitePrecisionLaser.CHARGE_TIME != 100 || SatellitePrecisionLaser.MAX_TARGET_RANGE != 1_000
                || SatellitePrecisionLaser.BLAST_SIZE != 5F || SatellitePrecisionLaser.FIXED_DAMAGE != 1_000F
                || SatellitePrecisionLaser.NODE_DIST != 1D) {
            helper.fail("The precision laser constants changed"); return;
        }

        Cow cow = new Cow(EntityType.COW, level);
        cow.setPos(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D);
        level.addFreshEntity(cow);

        SatellitePrecisionLaser laser = new SatellitePrecisionLaser();
        laser.lastShot = level.getGameTime() - SatellitePrecisionLaser.CHARGE_TIME - 1L;
        laser.setTarget(base.getX(), base.getZ());
        laser.onCommand(level, SatellitePrecisionLaser.CMD_SETENTITYTARGET, "" + cow.getId());
        if (laser.targetedEntity != cow.getId()) { helper.fail("setentitytarget did not store the id"); return; }

        laser.onCommand(level, SatellitePrecisionLaser.CMD_FIRE);
        if (laser.targetedEntity != -1) { helper.fail("fire did not clear the entity target"); return; }
        if (laser.lastShot != level.getGameTime()) { helper.fail("The precision laser did not record its shot"); return; }
        if (!cow.isDeadOrDying()) { helper.fail("The 1,000 damage laser did not kill the cow"); return; }

        laser.onCommand(level, SatellitePrecisionLaser.CMD_CANFIRE);
        if (!"FALSE".equals(laser.tx)) { helper.fail("The precision laser fired during its charge"); return; }

        laser.targetedEntity = 77;
        CompoundTag tag = new CompoundTag();
        laser.writeToNBT(tag);
        SatellitePrecisionLaser copy = new SatellitePrecisionLaser();
        copy.readFromNBT(tag);
        if (copy.targetedEntity != 77 || copy.lastShot != laser.lastShot) {
            helper.fail("The precision laser NBT changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void minerFillsTenToFifteenStacksAfterFifteenMinutes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        if (SatelliteMiner.SPEED != 1D / (15D * 60D * 20D) || SatelliteMiner.ITEM_MIN != 10
                || SatelliteMiner.ITEM_BOUND != 6) {
            helper.fail("The miner constants changed"); return;
        }

        SatelliteMiner miner = new SatelliteMiner();
        if (!SatelliteCargo.POOL_SAT_MINER.equals(miner.getCargo())) {
            helper.fail("The asteroid miner uses " + miner.getCargo()); return;
        }
        for (int i = 0; i < 18_000; i++) miner.onUpdateTick(level);
        if (miner.progress != 0D) { helper.fail("The miner progress did not reset"); return; }
        if (miner.requestableSlots.length < 10 || miner.requestableSlots.length > 15) {
            helper.fail("The miner filled " + miner.requestableSlots.length + " slots"); return;
        }
        for (ItemStack stack : miner.requestableSlots) assertFromPool(helper, SatelliteCargo.MINER, stack);

        SatelliteLunarMiner lunar = new SatelliteLunarMiner();
        if (!SatelliteCargo.POOL_SAT_LUNAR.equals(lunar.getCargo())) {
            helper.fail("The lunar miner uses " + lunar.getCargo()); return;
        }
        for (int i = 0; i < 18_000; i++) lunar.onUpdateTick(level);
        if (lunar.requestableSlots.length < 10 || lunar.requestableSlots.length > 15) {
            helper.fail("The lunar miner filled " + lunar.requestableSlots.length + " slots"); return;
        }
        for (ItemStack stack : lunar.requestableSlots) assertFromPool(helper, SatelliteCargo.LUNAR, stack);

        miner.progress = 0.5D;
        CompoundTag tag = new CompoundTag();
        miner.writeToNBT(tag);
        SatelliteMiner copy = new SatelliteMiner();
        copy.readFromNBT(tag);
        if (copy.progress != 0.5D) { helper.fail("The miner progress NBT changed"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void minerCargoLandsInTheDock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SatDockEntity dock = buildDock(helper, helper.absolutePos(BlockPos.ZERO).offset(2, 1, 2));
        if (dock == null) { helper.fail("The dock core was not created"); return; }

        SatelliteMiner miner = new SatelliteMiner();
        miner.requestableSlots = new ItemStack[]{new ItemStack(Items.IRON_INGOT, 3), new ItemStack(Items.GOLD_INGOT, 2)};
        if (!miner.tryRequestItems(level, dock.getBlockPos())) {
            helper.fail("tryRequestItems did not spawn a cargo pod"); return;
        }
        if (miner.requestableSlots.length != 0) { helper.fail("The miner cargo was not cleared"); return; }

        BlockPos core = dock.getBlockPos();
        AABB sky = new AABB(core.getX() - 1, SatelliteCargoPodEntity.SPAWN_HEIGHT - 1D, core.getZ() - 1,
                core.getX() + 1, SatelliteCargoPodEntity.SPAWN_HEIGHT + 1D, core.getZ() + 1);
        List<SatelliteCargoPodEntity> pods = level.getEntitiesOfClass(SatelliteCargoPodEntity.class, sky);
        if (pods.size() != 1) { helper.fail("Expected one cargo pod at y 300, got " + pods.size()); return; }
        SatelliteCargoPodEntity pod = pods.get(0);
        if (pod.getY() != SatelliteCargoPodEntity.SPAWN_HEIGHT) { helper.fail("The pod did not spawn at y 300"); return; }

        pod.setPos(core.getX() + 0.5D, core.getY() + 1D, core.getZ() + 0.5D);
        pod.unloadItems();
        if (!dock.getItem(0).is(Items.IRON_INGOT) || dock.getItem(0).getCount() != 3
                || !dock.getItem(1).is(Items.GOLD_INGOT) || dock.getItem(1).getCount() != 2) {
            helper.fail("The cargo pod did not fill the dock storage"); return;
        }
        if (!pod.isRemoved()) { helper.fail("The cargo pod did not unload and despawn"); return; }

        CompoundTag tag = new CompoundTag();
        pod.addAdditionalSaveData(tag);
        SatelliteCargoPodEntity copy = new SatelliteCargoPodEntity(level);
        copy.readAdditionalSaveData(tag);
        if (copy.cargo.length != 0) { helper.fail("The emptied pod kept cargo in NBT"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void asatFiresMissilesAndRemovesTheTarget(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack ammo = new ItemStack(SatelliteRegistration.satellite(SatelliteType.ASAT_AMMO));

        SatelliteASAT asat = new SatelliteASAT();
        if (SatelliteASAT.MAX_MISSILES != 4 || SatelliteASAT.MISSILES_PER_DELIVERY != 2) {
            helper.fail("The ASAT constants changed"); return;
        }
        asat.onPartDelivered(level, ammo);
        if (asat.missilesLoaded != 2) { helper.fail("ASAT ammo did not add 2 missiles"); return; }
        asat.onPartDelivered(level, ammo);
        if (asat.missilesLoaded != 4) { helper.fail("ASAT ammo did not reach 4 missiles"); return; }
        asat.onPartDelivered(level, ammo);
        if (asat.missilesLoaded != 4) { helper.fail("ASAT missiles exceeded the clamp of 4"); return; }

        asat.onCommand(level, SatelliteASAT.CMD_GETMISSILECOUNT);
        if (!"4".equals(asat.tx)) { helper.fail("getmissilecount replied " + asat.tx); return; }

        CompoundTag tag = new CompoundTag();
        asat.writeToNBT(tag);
        SatelliteASAT copy = new SatelliteASAT();
        copy.readFromNBT(tag);
        if (copy.missilesLoaded != 4) { helper.fail("The ASAT missile NBT changed"); return; }

        asat.posX = 123;
        asat.posY = 456;
        asat.posZ = 789;
        int freq = 990_001;
        SatelliteSavedData data = SatelliteSavedData.get(level);
        data.put(freq, asat);
        asat.onCommand(level, SatelliteASAT.CMD_FIRE, asat.getPositionData());
        if (data.isFreqTaken(freq) || !"TARGET DESTROYED".equals(asat.tx) || asat.missilesLoaded != 3) {
            helper.fail("The ASAT did not remove its target: " + asat.tx + " / " + asat.missilesLoaded); return;
        }
        asat.missilesLoaded = 0;
        asat.tx = "";
        asat.onCommand(level, SatelliteASAT.CMD_FIRE, "1-2-3");
        if (!"NO AMMO".equals(asat.tx) || asat.missilesLoaded != 0) {
            helper.fail("The empty ASAT did not reply NO AMMO"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void detectorSurveysReportedBursts(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SatelliteDetector.bursts.clear();
        if (SatelliteDetector.DURATION_LOW != 300 || SatelliteDetector.DURATION_MEDIUM != 10
                || SatelliteDetector.DURATION_HIGH != 1_200 || SatelliteDetector.INACCURACY_LOW != 10_000D
                || SatelliteDetector.INACCURACY_MEDIUM != 2_500D || SatelliteDetector.INACCURACY_HIGH != 500D) {
            helper.fail("The detector constants changed"); return;
        }

        SatelliteDetector.reportEvent(level, SatelliteDetector.DURATION_HIGH,
                SatelliteDetector.BurstIntensity.HIGH, 1_000D, 2_000D);
        SatelliteDetector.RadiationBurst burst = SatelliteDetector.bursts.get(0);
        if (Math.abs(burst.x - 1_000D) > SatelliteDetector.INACCURACY_HIGH
                || Math.abs(burst.z - 2_000D) > SatelliteDetector.INACCURACY_HIGH) {
            helper.fail("The burst inaccuracy exceeds the HIGH limit"); return;
        }

        SatelliteDetector detector = new SatelliteDetector();
        detector.onCommand(level, SatelliteDetector.CMD_SURVEY);
        if (detector.cachedResults.size() != 1) { helper.fail("survey cached no burst"); return; }
        detector.onCommand(level, SatelliteDetector.CMD_COUNT);
        if (!"1".equals(detector.tx)) { helper.fail("count replied " + detector.tx); return; }
        detector.onCommand(level, SatelliteDetector.CMD_GETTYPE, "1");
        if (!"HIGH".equals(detector.tx)) { helper.fail("gettype replied " + detector.tx); return; }
        detector.onCommand(level, SatelliteDetector.CMD_GETPOSITION, "1");
        if (!(burst.x + ";" + burst.z).equals(detector.tx)) { helper.fail("getposition replied " + detector.tx); return; }
        detector.onCommand(level, SatelliteDetector.CMD_GETTYPE, "2");
        if (!detector.tx.isEmpty()) { helper.fail("An out-of-range index replied " + detector.tx); return; }

        SatelliteDetector.reportEvent(level, -1, SatelliteDetector.BurstIntensity.LOW, 0D, 0D);
        SatelliteDetector.updateSystem(level);
        if (SatelliteDetector.bursts.size() != 1) { helper.fail("updateSystem did not expire the burst"); return; }
        SatelliteDetector.bursts.clear();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mapperReportsChunksSmogAndPlayers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(BlockPos.ZERO).offset(6, 4, 6);

        SatelliteMapper mapper = new SatelliteMapper();
        if (SatelliteMapper.SPOT_PLAYER_MAX_RANGE != 250) { helper.fail("The mapper range changed"); return; }
        mapper.setTarget(base.getX(), base.getZ());
        mapper.onCommand(level, SatelliteMapper.CMD_TARGET_LOADED);
        if (!"TRUE".equals(mapper.tx)) { helper.fail("targetloaded replied " + mapper.tx); return; }

        mapper.setTarget(1_000_000, 1_000_000);
        mapper.onCommand(level, SatelliteMapper.CMD_TARGET_LOADED);
        if (!"FALSE".equals(mapper.tx)) { helper.fail("An unloaded chunk replied " + mapper.tx); return; }

        mapper.setTarget(base.getX(), base.getZ());
        PollutionHandler.setPollution(level, base.getX(), 255, base.getZ(), PollutionType.SOOT, 12.5F);
        mapper.onCommand(level, SatelliteMapper.CMD_GETSMOG);
        if (!"13".equals(mapper.tx)) { helper.fail("getsmog replied " + mapper.tx); return; }
        PollutionHandler.setPollution(level, base.getX(), 255, base.getZ(), PollutionType.SOOT, 0F);

        mapper.onCommand(level, SatelliteMapper.CMD_SPOT_PLAYER);
        if (!"NONE".equals(mapper.tx)) { helper.fail("spotplayers replied " + mapper.tx); return; }
        mapper.onCommand(level, SatelliteMapper.CMD_FIND_PLAYER, "nobody");
        if (!"NOT FOUND".equals(mapper.tx)) { helper.fail("findplayer replied " + mapper.tx); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void scienceKeepsTheOriginalCooldownsAndState(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        if (SatelliteScience.COOLDOWN != 18_000 || SatelliteScience.SENSOR_DURATION != 7_200_000) {
            helper.fail("The science constants changed"); return;
        }

        SatelliteScience science = new SatelliteScience();
        science.onPartDelivered(level, new ItemStack(SatelliteRegistration.satellite(SatelliteType.SCIENCE_SENSOR)));
        science.onPartDelivered(level, new ItemStack(SatelliteRegistration.satellite(SatelliteType.SCIENCE_SENSOR)));
        science.onPartDelivered(level, new ItemStack(SatelliteRegistration.satellite(SatelliteType.SCIENCE_ASSEMBLER)));
        if (science.sensorCount != 2 || science.assemblerCount != 1) {
            helper.fail("Science parts were not counted"); return;
        }
        science.onUpdateTick(level);
        if (science.sensorProgress != 2) { helper.fail("The sensor relay did not progress"); return; }

        science.lastScience = level.getGameTime() - SatelliteScience.COOLDOWN - 1L;
        if (!science.hasData(level) || science.driveOutput != SatelliteDriveType.DISK_FLIGHTDATA) {
            helper.fail("The science probe did not produce flight data"); return;
        }
        if (science.lastScience != level.getGameTime()) { helper.fail("hasData did not stamp lastScience"); return; }
        science.consumeData();

        science.sensorProgress = SatelliteScience.SENSOR_DURATION;
        science.onUpdateTick(level);
        if (science.sensorProgress != 0 || science.driveOutput != SatelliteDriveType.DISK_ORBITDATA) {
            helper.fail("The completed sensor relay did not produce orbit data"); return;
        }

        science.assemblerProgress = 0.25D;
        science.assemblerTasks.add(new SatelliteScience.AssemblerTask("recipe_a", 40));
        CompoundTag tag = new CompoundTag();
        science.writeToNBT(tag);
        SatelliteScience copy = new SatelliteScience();
        copy.readFromNBT(tag);
        if (copy.sensorCount != 2 || copy.assemblerCount != 1 || copy.assemblerProgress != 0.25D
                || copy.assemblerTasks.size() != 1 || !"recipe_a".equals(copy.assemblerTasks.get(0).recipe)
                || copy.driveOutput != SatelliteDriveType.DISK_ORBITDATA) {
            helper.fail("The science NBT changed"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void horizonsIsOneShotAndUntrackable(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SatelliteHorizons horizons = new SatelliteHorizons();
        if (horizons.isTrackable() || horizons.used) { helper.fail("Horizons starts used or trackable"); return; }

        List<Component> ready = horizons.getInfo(level);
        if (ready.size() != 2 || !(ready.get(1).getContents() instanceof TranslatableContents readyLine)
                || !"satellite.ready".equals(readyLine.getKey())) {
            helper.fail("Horizons did not report READY"); return;
        }

        horizons.setTarget(10, 20);
        horizons.onCommand(level, SatelliteHorizons.CMD_FIRE);
        if (!horizons.used) { helper.fail("Horizons did not consume its one shot"); return; }
        /* fxentities1: fire now spawns the original EntityTom payload at y=600; discard it so it
           cannot reach the ground and crater the shared test world during later batches. */
        List<com.hbm.port.entity.fx.TomEntity> toms = level.getEntitiesOfClass(
                com.hbm.port.entity.fx.TomEntity.class,
                new AABB(10.5D - 4D, 590D, 20.5D - 4D, 10.5D + 4D, 610D, 20.5D + 4D));
        if (toms.size() != 1 || Math.abs(toms.get(0).getX() - 10.5D) > 1.0E-4D
                || Math.abs(toms.get(0).getY() - 600D) > 1.0E-4D
                || Math.abs(toms.get(0).getZ() - 20.5D) > 1.0E-4D) {
            helper.fail("Horizons did not spawn the EntityTom payload at (x+0.5, 600, z+0.5): " + toms.size());
            return;
        }
        toms.forEach(com.hbm.port.entity.fx.TomEntity::discard);
        horizons.onCommand(level, SatelliteHorizons.CMD_CANFIRE);
        if (!"FALSE".equals(horizons.tx)) { helper.fail("A spent Horizons still reports ready"); return; }

        CompoundTag tag = new CompoundTag();
        horizons.writeToNBT(tag);
        if (tag.contains("targetX")) { helper.fail("Horizons started writing the base NBT"); return; }
        SatelliteHorizons copy = new SatelliteHorizons();
        copy.readFromNBT(tag);
        if (!copy.used) { helper.fail("The Horizons used flag did not round trip"); return; }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void resonatorResolvesTheSurfaceHeight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos base = helper.absolutePos(BlockPos.ZERO).offset(12, 6, 12);
        if (SatelliteResonator.targetY(level, base.getX(), -1, base.getZ())
                != level.getHeight(Heightmap.Types.MOTION_BLOCKING, base.getX(), base.getZ())) {
            helper.fail("A negative resonator y did not resolve to the surface"); return;
        }
        if (SatelliteResonator.targetY(level, base.getX(), 42, base.getZ()) != 42) {
            helper.fail("An explicit resonator y was overwritten"); return;
        }

        FakePlayer player = new FakePlayer(level,
                new GameProfile(UUID.fromString("00000000-0000-0000-0000-0000000000a1"), "SatResonator"));
        player.setPos(base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D);
        if (!SatelliteResonator.teleport(level, player, base.getX(), base.getY() + 20, base.getZ())) {
            helper.fail("The resonator did not accept a server player"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void dockCommandsReachTheLinkedSatellite(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SatDockEntity dock = buildDock(helper, helper.absolutePos(BlockPos.ZERO).offset(2, 1, 2));
        if (dock == null) { helper.fail("The dock core was not created"); return; }
        if (dock.sendCommand(SatelliteDeathRay.CMD_CANFIRE)) {
            helper.fail("The unlinked dock forwarded a command"); return;
        }

        SatelliteDeathRay ray = new SatelliteDeathRay();
        ray.lastShot = level.getGameTime() - SatelliteDeathRay.CHARGE_TIME - 1L;
        int freq = 991_001;
        SatelliteSavedData data = SatelliteSavedData.get(level);
        data.put(freq, ray);
        ItemStack chip = new ItemStack(SatelliteRegistration.SAT_CHIP.get());
        SatChip.setFrequency(chip, freq);
        dock.setItem(SatDockEntity.SLOT_CHIP, chip);

        if (!dock.sendCommand(SatelliteDeathRay.CMD_CANFIRE)) { helper.fail("The dock did not reach its satellite"); return; }
        if (!"TRUE".equals(ray.tx)) { helper.fail("The dock command replied " + ray.tx); return; }

        FakePlayer player = new FakePlayer(level,
                new GameProfile(UUID.fromString("00000000-0000-0000-0000-0000000000a2"), "SatDock"));
        player.setPos(dock.getBlockPos().getX() + 0.5D, dock.getBlockPos().getY() + 1D,
                dock.getBlockPos().getZ() + 0.5D);
        BlockPos target = dock.getBlockPos().offset(6, 0, 0);
        if (!dock.coordinateAction(player, target.getX(), target.getY(), target.getZ())) {
            helper.fail("The dock did not forward the coordinate action"); return;
        }
        if (ray.lastShot != level.getGameTime()) { helper.fail("The dock coordinate action did not fire"); return; }

        data.remove(freq);
        for (SatelliteDeathBlastEntity blast : level.getEntitiesOfClass(SatelliteDeathBlastEntity.class,
                new AABB(target.getX() - 2, 0, target.getZ() - 2, target.getX() + 2, 320, target.getZ() + 2))) {
            blast.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void worldTickAdvancesMinersAndClearsDirty(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SatelliteMiner miner = new SatelliteMiner();
        int freq = 992_001;
        SatelliteSavedData data = SatelliteSavedData.get(level);
        data.put(freq, miner);

        double before = miner.progress;
        miner.markDirty();
        SatelliteFxEvents.tickLevel(level);
        if (miner.progress <= before) { helper.fail("The level satellite pass did not tick the miner"); return; }
        if (miner.isDirty) { helper.fail("The level satellite pass did not flush isDirty"); return; }

        data.remove(freq);
        helper.succeed();
    }

    private static void buildPlate(ServerLevel level, BlockPos base, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                level.setBlockAndUpdate(base.offset(dx, 0, dz), Blocks.STONE.defaultBlockState());
            }
        }
    }

    private static void assertFromPool(GameTestHelper helper, SatelliteCargo pool, ItemStack stack) {
        if (stack.isEmpty()) { helper.fail("The miner produced an empty stack"); return; }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        boolean ok = false;
        for (SatelliteCargo.Entry entry : pool.entries()) {
            if (entry.item().equals(id) && stack.getCount() >= entry.min() && stack.getCount() <= entry.max()) {
                ok = true;
                break;
            }
        }
        if (!ok) helper.fail("The miner produced " + stack.getCount() + " x " + id + ", not from " + pool);
    }

    private static SatDockEntity buildDock(GameTestHelper helper, BlockPos core) {
        BlockState state = SatelliteRegistration.SAT_DOCK.get().defaultBlockState()
                .setValue(SatelliteMultiblockBlock.FACING, Direction.NORTH);
        helper.getLevel().setBlockAndUpdate(core, state);
        SatelliteMultiblockBlock.createParts(helper.getLevel(), core, Direction.NORTH,
                SatelliteMultiblockBlock.Shape.DOCK);
        return helper.getLevel().getBlockEntity(core) instanceof SatDockEntity dock ? dock : null;
    }
}
