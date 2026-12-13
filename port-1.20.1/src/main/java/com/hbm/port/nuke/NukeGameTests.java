package com.hbm.port.nuke;

import com.hbm.port.HbmPort;
import com.hbm.port.missile.Missile3Type;
import com.hbm.port.missile.Missile4Type;
import com.hbm.port.missile.MissileEntity;
import com.hbm.port.missile.MissileItem;
import com.hbm.port.missile.MissileProfiles;
import com.hbm.port.missile.MissileType;
import com.hbm.port.radiation.EntityRadiation;
import com.hbm.port.radiation.RadiationData;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Contract tests for the nuclear stage: the MK5 explosion entity, its ray parameters, blast damage
 * and radiation math, the fallout rain and its fallout layer, the tier 4 missile table with the
 * original radii, fallout additions and debris, and the NBT round trips of the new entities.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class NukeGameTests {
    private static final BlockPos CORE = new BlockPos(2, 1, 2);
    private static final float EPSILON = 1.0E-4F;

    @GameTest(template = "empty")
    public static void nukeContentIsRegistered(GameTestHelper helper) {
        for (String id : new String[]{"entity_nuke_mk5", "entity_fallout", "entity_effect_torex"}) {
            if (BuiltInRegistries.ENTITY_TYPE.getOptional(new ResourceLocation(HbmPort.MOD_ID, id)).isEmpty()) {
                helper.fail("Entity type is not registered: " + id); return;
            }
        }
        for (String id : new String[]{"fallout", "volcano_core", "volcano_rad_core"}) {
            if (!BuiltInRegistries.BLOCK.containsKey(new ResourceLocation(HbmPort.MOD_ID, id))) {
                helper.fail("Block is not registered: " + id); return;
            }
        }
        for (String id : new String[]{"missile_nuclear", "missile_nuclear_cluster", "missile_mirv",
                "missile_volcano", "missile_doomsday", "volcano_core", "volcano_rad_core"}) {
            if (!BuiltInRegistries.ITEM.containsKey(new ResourceLocation(HbmPort.MOD_ID, id))) {
                helper.fail("Item is not registered: " + id); return;
            }
        }
        if (NukeRegistration.creativeMissiles().size() != Missile4Type.values().length + 1) {
            helper.fail("Expected the four tier 4 missiles plus the MIRV alias, got "
                    + NukeRegistration.creativeMissiles().size()); return;
        }
        if (BuiltInRegistries.ITEM.get(new ResourceLocation(HbmPort.MOD_ID, "warhead_nuclear"))
                != NukeRegistration.warheadNuclear()) {
            helper.fail("The nuclear warhead is not the existing missing-items item"); return;
        }
        if (NukeRegistration.item(Missile4Type.NUCLEAR).getMaxStackSize() != 1) {
            helper.fail("A tier 4 missile is not stack size 1"); return;
        }
        if (MissileProfiles.indexOf(Missile4Type.NUCLEAR)
                != MissileType.values().length + Missile3Type.values().length) {
            helper.fail("The tier 4 profiles do not follow the tier 3 range"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void statFacTableMatchesTheOriginal(GameTestHelper helper) {
        if (NukeExplosion.blastStrength(0) != 50 || NukeExplosion.blastStrength(25) != 50
                || NukeExplosion.blastStrength(100) != 200 || NukeExplosion.blastStrength(200) != 400) {
            helper.fail("The statFac radius step changed"); return;
        }
        if (NukeExplosion.blastSpeed(200) != 500 || NukeExplosion.blastSpeed(400) != 250
                || NukeExplosion.blastSpeed(76) != 1_316 || NukeExplosion.blastSpeed(50) != 2_000) {
            helper.fail("The statFac speed changed"); return;
        }
        if (NukeExplosion.blastLength(200) != 100 || NukeExplosion.blastLength(400) != 200
                || NukeExplosion.blastLength(76) != 38) {
            helper.fail("The statFac length changed"); return;
        }
        if (Math.abs(NukeEffects.damageAt(76D, 0D) - 250F) > EPSILON
                || Math.abs(NukeEffects.damageAt(76D, 38D) - 125F) > EPSILON
                || Math.abs(NukeEffects.damageAt(76D, 76D)) > EPSILON) {
            helper.fail("The 250F blast damage curve changed"); return;
        }
        if (Math.abs(NukeEffects.radiationAt(0) - 2_500_000F) > EPSILON
                || Math.abs(NukeEffects.radiationAt(1) - 2_500_000F / 6F) > EPSILON
                || Math.abs(NukeEffects.radiationAt(10) - 2_500_000F / 51F) > EPSILON) {
            helper.fail("The blast radiation curve changed"); return;
        }
        if (NukeExplosion.falloutScale(100, 0) != 250 || NukeExplosion.falloutScale(200, 0) != 500
                || NukeExplosion.falloutScale(100, 100) != 350 || NukeExplosion.falloutScale(200, 100) != 600) {
            helper.fail("The fallout radius formula changed"); return;
        }

        Level level = helper.getLevel();
        NukeExplosion nuke = NukeExplosion.statFac(level, 100, 2000.5D, 300D, 2000.5D);
        if (nuke.strength != 200 || nuke.speed != 500 || nuke.length != 100 || !nuke.fallout
                || nuke.falloutAdd != 0) {
            nuke.discard();
            helper.fail("statFac(100) is not strength 200 / speed 500 / length 100"); return;
        }
        if (nuke.moreFallout(100) != nuke || nuke.falloutAdd != 100) {
            nuke.discard();
            helper.fail("moreFallout(100) did not add the original 100 fallout units"); return;
        }
        nuke.discard();
        NukeExplosion noRad = NukeExplosion.statFacNoRad(level, 200, 2000.5D, 300D, 2000.5D);
        if (noRad.strength != 400 || noRad.fallout) {
            noRad.discard();
            helper.fail("statFacNoRad(200) is not a strength 400 dry explosion"); return;
        }
        noRad.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void explosionDestroysBlocksAndLeavesRadiation(GameTestHelper helper) {
        BlockPos base = blastBase(helper, 128, 128);
        Level level = helper.getLevel();
        clearBlast(level, base);
        RadiationData.get(level).clear();
        buildPlatform(helper, base, 20);

        Cow cow = new Cow(EntityType.COW, level);
        cow.setPos(base.getX() + 30.5D, base.getY(), base.getZ() + 0.5D);
        cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(10_000D);
        cow.setHealth(10_000F);
        level.addFreshEntity(cow);

        int before = countStone(level, base, 20);
        NukeExplosion nuke = NukeExplosion.statFac(level, 38, base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D);
        level.addFreshEntity(nuke);
        for (int i = 0; i < 200 && !nuke.isRemoved(); i++) nuke.tick();

        int after = countStone(level, base, 20);
        if (after >= before) {
            helper.fail("The MK5 explosion did not remove any of the " + before + " platform blocks"); return;
        }
        if (!nuke.isRemoved()) {
            helper.fail("The strength 76 explosion did not finish within 200 ticks"); return;
        }
        float chunkRad = RadiationData.getChunk(level, base.getX() >> 4, base.getZ() >> 4);
        if (chunkRad <= 0F) {
            helper.fail("The explosion left no chunk radiation at ground zero"); return;
        }
        float rad = EntityRadiation.getRadiation(cow);
        if (rad <= 100F) {
            helper.fail("The radiation of the blast did not contaminate the cow: " + rad); return;
        }
        helper.runAfterDelay(2, () -> {
            discardAll(level, base, FalloutRain.class);
            RadiationData.get(level).clear();
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void falloutRainStampsTheOriginalFalloutLayer(GameTestHelper helper) {
        BlockPos base = blastBase(helper, 176, 128);
        Level level = helper.getLevel();
        buildPlatform(helper, base, 4);
        FalloutRain rain = new FalloutRain(NukeRegistration.FALLOUT_RAIN.get(), level, 100);
        rain.setPos(base.getX() + 0.5D, base.getY() + 1D, base.getZ() + 0.5D);
        rain.tick();

        if (Math.abs(FalloutRain.falloutChance(70D) - 0.1D) > 1.0E-9D
                || Math.abs(FalloutRain.falloutChance(0D) + 0.39D) > 1.0E-9D
                || Math.abs(FalloutRain.falloutChance(100D) - 0.01D) > 1.0E-9D) {
            helper.fail("The fallout chance curve changed"); return;
        }

        for (int i = 0; i < 200; i++) rain.stomp(base.getX(), base.getZ(), 70D);
        if (!level.getBlockState(base).is(NukeRegistration.FALLOUT.get())) {
            helper.fail("200 central fallout stomps placed no fallout layer"); return;
        }
        BlockPos negative = base.offset(2, 0, 2);
        for (int i = 0; i < 50; i++) rain.stomp(negative.getX(), negative.getZ(), 0D);
        if (level.getBlockState(negative).is(NukeRegistration.FALLOUT.get())) {
            helper.fail("A column with a negative chance still received fallout"); return;
        }

        BlockPos core = base.offset(-2, 0, -2);
        level.setBlockAndUpdate(core, NukeRegistration.VOLCANO_CORE.get().defaultBlockState());
        rain.stomp(core.getX(), core.getZ(), 70D);
        if (!level.getBlockState(core).is(NukeRegistration.VOLCANO_RAD_CORE.get())) {
            helper.fail("The fallout rain did not convert the volcano core"); return;
        }
        if (rain.getScale() != 100 || rain.pendingChunks() == 0) {
            helper.fail("The fallout rain does not keep its scale / chunk queue"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nuclearMissileSpawnsTheMissileRadiusNuke(GameTestHelper helper) {
        BlockPos base = blastBase(helper, 128, 176);
        Level level = helper.getLevel();
        clearBlast(level, base);
        buildPlatform(helper, base, 2);
        MissileEntity missile = new MissileEntity(level, base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D,
                base.getX() + 1, base.getZ(), Missile4Type.NUCLEAR);
        missile.onMissileImpact();
        if (!missile.isRemoved()) {
            helper.fail("The nuclear missile did not detonate"); return;
        }
        helper.runAfterDelay(2, () -> {
            NukeExplosion nuke = first(level, base, NukeExplosion.class);
            if (nuke == null || nuke.strength != 200 || nuke.length != 100 || nuke.falloutAdd != 0) {
                String seen = nuke == null ? "none" : nuke.strength + "/" + nuke.length + "/" + nuke.falloutAdd;
                clearBlast(level, base);
                helper.fail("The nuclear missile did not spawn the 100 radius MK5: " + seen); return;
            }
            NukeTorex torex = first(level, base, NukeTorex.class);
            double expected = Math.min(5D, Math.max(0.5D, NukeTorex.squirt(1D) * 1.5D));
            if (torex == null || Math.abs(torex.getScale() - expected) > EPSILON) {
                clearBlast(level, base);
                helper.fail("The reduced torex cloud did not spawn with the original scale formula"); return;
            }
            nuke.discard();
            torex.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void mirvWarheadUsesTheDoubledRadius(GameTestHelper helper) {
        BlockPos base = blastBase(helper, 176, 176);
        Level level = helper.getLevel();
        clearBlast(level, base);
        buildPlatform(helper, base, 2);
        MissileEntity missile = new MissileEntity(level, base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D,
                base.getX() + 1, base.getZ(), Missile4Type.MIRV);
        missile.onMissileImpact();
        helper.runAfterDelay(2, () -> {
            NukeExplosion nuke = first(level, base, NukeExplosion.class);
            if (nuke == null || nuke.strength != 400 || nuke.length != 200) {
                String seen = nuke == null ? "none" : nuke.strength + "/" + nuke.length;
                clearBlast(level, base);
                helper.fail("The thermonuclear missile is not the doubled 200 radius blast: " + seen); return;
            }
            if (NukeExplosion.falloutScale(nuke.length, nuke.falloutAdd) != 500) {
                clearBlast(level, base);
                helper.fail("The thermonuclear fallout radius is not 500"); return;
            }
            clearBlast(level, base);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void doomsdayWarheadAddsOneHundredFalloutUnits(GameTestHelper helper) {
        BlockPos base = blastBase(helper, 224, 128);
        Level level = helper.getLevel();
        clearBlast(level, base);
        buildPlatform(helper, base, 2);
        MissileEntity missile = new MissileEntity(level, base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D,
                base.getX() + 1, base.getZ(), Missile4Type.DOOMSDAY);
        missile.onMissileImpact();
        helper.runAfterDelay(2, () -> {
            NukeExplosion nuke = first(level, base, NukeExplosion.class);
            if (nuke == null || nuke.strength != 200 || nuke.falloutAdd != 100) {
                String seen = nuke == null ? "none" : nuke.strength + "/" + nuke.falloutAdd;
                clearBlast(level, base);
                helper.fail("The doomsday missile is not statFac(100).moreFallout(100): " + seen); return;
            }
            if (NukeExplosion.falloutScale(nuke.length, nuke.falloutAdd) != 350) {
                clearBlast(level, base);
                helper.fail("The doomsday fallout radius is not 350"); return;
            }
            clearBlast(level, base);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void volcanoWarheadExplodesAndBuildsTheCore(GameTestHelper helper) {
        BlockPos base = blastBase(helper, 224, 176);
        Level level = helper.getLevel();
        clearBlast(level, base);
        buildPlatform(helper, base, 8);
        int before = countStone(level, base, 8);
        MissileEntity missile = new MissileEntity(level, base.getX() + 0.5D, base.getY(), base.getZ() + 0.5D,
                base.getX() + 1, base.getZ(), Missile4Type.VOLCANO);
        missile.onMissileImpact();

        if (!level.getBlockState(base).is(NukeRegistration.VOLCANO_CORE.get())) {
            helper.fail("The tectonic missile did not place the volcano core"); return;
        }
        int lava = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (level.getBlockState(base.offset(dx, dy, dz)).is(Blocks.LAVA)) lava++;
                }
            }
        }
        if (lava != 26) {
            helper.fail("The 3 x 3 x 3 lava cube is not the original 26 cells: " + lava); return;
        }
        if (countStone(level, base, 8) >= before) {
            helper.fail("The 10F volcano explosion did not remove any platform blocks"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nukeAndFalloutRoundTripThroughNbt(GameTestHelper helper) {
        Level level = helper.getLevel();
        NukeExplosion nuke = NukeExplosion.statFac(level, 25, 2000.5D, 300D, 2000.5D);
        nuke.moreFallout(40);
        nuke.fallout = false;
        nuke.tick();
        CompoundTag nukeTag = new CompoundTag();
        nuke.saveWithoutId(nukeTag);
        NukeExplosion loaded = new NukeExplosion(NukeRegistration.NUKE_EXPLOSION.get(), level);
        loaded.load(nukeTag);
        nuke.discard();
        if (loaded.strength != 50 || loaded.speed != 2_000 || loaded.length != 25
                || loaded.fallout || loaded.falloutAdd != 40 || loaded.tickCount != nuke.tickCount) {
            loaded.discard();
            helper.fail("The MK5 NBT round trip changed its state"); return;
        }
        loaded.discard();

        FalloutRain rain = new FalloutRain(NukeRegistration.FALLOUT_RAIN.get(), level, 123);
        rain.loadChunk(4, -4);
        CompoundTag rainTag = new CompoundTag();
        rain.saveWithoutId(rainTag);
        FalloutRain rainLoaded = new FalloutRain(NukeRegistration.FALLOUT_RAIN.get(), level);
        rainLoaded.load(rainTag);
        rain.clearChunkLoader();
        rainLoaded.clearChunkLoader();
        rain.discard();
        rainLoaded.discard();
        if (rainLoaded.getScale() != 123) {
            helper.fail("The fallout rain scale did not round trip"); return;
        }

        NukeTorex torex = new NukeTorex(NukeRegistration.TOREX.get(), level).setScale(2.5F);
        CompoundTag torexTag = new CompoundTag();
        torex.saveWithoutId(torexTag);
        NukeTorex torexLoaded = new NukeTorex(NukeRegistration.TOREX.get(), level);
        torexLoaded.load(torexTag);
        torex.discard();
        torexLoaded.discard();
        if (Math.abs(torexLoaded.getScale() - 2.5F) > EPSILON || torexLoaded.getMaxAge() != 2_250) {
            helper.fail("The torex scale / lifetime did not round trip"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tier4MissileTableMatchesTheOriginal(GameTestHelper helper) {
        if (Missile4Type.values().length != 4) {
            helper.fail("Expected four tier 4 missiles, got " + Missile4Type.values().length); return;
        }
        Expect[] table = {
                new Expect(Missile4Type.NUCLEAR, MissileType.Effect.NUKE, 100F, 0),
                new Expect(Missile4Type.MIRV, MissileType.Effect.MIRV, 200F, 0),
                new Expect(Missile4Type.VOLCANO, MissileType.Effect.VOLCANO, 10F, 0),
                new Expect(Missile4Type.DOOMSDAY, MissileType.Effect.NUKE, 100F, 100)};
        for (Expect expect : table) {
            Missile4Type type = expect.type;
            if (type.tier() != MissileItem.MissileTier.TIER4
                    || type.formFactor() != MissileItem.MissileFormFactor.ATLAS
                    || type.fuel() != MissileItem.MissileFuel.JETFUEL_LOXY
                    || type.fuelCap() != 16_000 || !type.launchable()) {
                helper.fail(type.id() + " tier/form/fuel data changed"); return;
            }
            if (type.effect() != expect.effect || Math.abs(type.radius() - expect.radius) > EPSILON
                    || type.falloutAdd() != expect.falloutAdd) {
                helper.fail(type.id() + " warhead values changed"); return;
            }
            ItemStack stack = new ItemStack(NukeRegistration.item(type));
            if (!(stack.getItem() instanceof MissileItem item) || item.profile != type || stack.getMaxStackSize() != 1) {
                helper.fail(type.id() + " does not carry its Missile4Type profile"); return;
            }
        }
        for (Missile4Type type : new Missile4Type[]{Missile4Type.NUCLEAR, Missile4Type.MIRV, Missile4Type.VOLCANO}) {
            List<ItemStack> debris = type.debris();
            if (debris.size() != 4 || debris.get(0).getCount() != 16 || debris.get(1).getCount() != 20
                    || debris.get(2).getCount() != 12 || debris.get(3).getCount() != 1) {
                helper.fail(type.id() + " debris list changed"); return;
            }
        }
        if (!Missile4Type.DOOMSDAY.debris().isEmpty() || !Missile4Type.DOOMSDAY.rareDrop().isEmpty()) {
            helper.fail("The doomsday missile must have the original empty debris and drop"); return;
        }
        String[] rare = {"warhead_nuclear", "warhead_mirv", "warhead_volcano"};
        Missile4Type[] rows = {Missile4Type.NUCLEAR, Missile4Type.MIRV, Missile4Type.VOLCANO};
        for (int i = 0; i < rows.length; i++) {
            ResourceLocation expected = new ResourceLocation(HbmPort.MOD_ID, rare[i]);
            if (!BuiltInRegistries.ITEM.getKey(rows[i].rareDrop().getItem()).equals(expected)) {
                helper.fail(rows[i].id() + " rare drop is not " + expected); return;
            }
        }
        if (!BuiltInRegistries.ITEM.getKey(NukeRegistration.MISSILE_MIRV_ALIAS.get())
                .equals(new ResourceLocation(HbmPort.MOD_ID, Missile4Type.MIRV_ALIAS))) {
            helper.fail("The MIRV alias item is not registered as missile_mirv"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tier4MissileRoundTripsThroughNbt(GameTestHelper helper) {
        BlockPos base = helper.absolutePos(CORE);
        Level level = helper.getLevel();
        MissileEntity missile = new MissileEntity(level, base.getX() + 0.5D, 200D, base.getZ() + 0.5D,
                base.getX() + 30, base.getZ() + 5, Missile4Type.MIRV);
        for (int i = 0; i < 5; i++) missile.tick();
        CompoundTag tag = new CompoundTag();
        missile.saveWithoutId(tag);
        MissileEntity loaded = new MissileEntity(level, 0.5D, 1D, 0.5D, 0, 0, MissileType.GENERIC);
        loaded.load(tag);
        if (loaded.getProfile() != Missile4Type.MIRV || loaded.targetX != base.getX() + 30
                || loaded.targetZ != base.getZ() + 5
                || Math.abs(loaded.velocity - missile.velocity) > 1.0E-9D) {
            helper.fail("The tier 4 missile NBT changed"); return;
        }
        if (MissileProfiles.byIndex(MissileType.values().length + Missile3Type.values().length) != Missile4Type.NUCLEAR) {
            helper.fail("The tier 4 profile indices are not stable"); return;
        }
        helper.succeed();
    }

    private record Expect(Missile4Type type, MissileType.Effect effect, float radius, int falloutAdd) { }

    private static <T extends Entity> T first(Level level, BlockPos base, Class<T> type) {
        List<T> list = level.getEntitiesOfClass(type, new AABB(base).inflate(6D));
        return list.isEmpty() ? null : list.get(0);
    }

    private static <T extends Entity> void discardAll(Level level, BlockPos base, Class<T> type) {
        for (T entity : level.getEntitiesOfClass(type, new AABB(base).inflate(16D))) entity.discard();
    }

    /** Open sky far above the test templates and the other slices' structures. */
    private static BlockPos blastBase(GameTestHelper helper, int dx, int dz) {
        BlockPos core = helper.absolutePos(CORE);
        return new BlockPos(core.getX() + dx, 250, core.getZ() + dz);
    }

    /** Removes nukes and clouds a previous run of the same area may have left behind. */
    private static void clearBlast(Level level, BlockPos base) {
        level.getChunk(base.getX() >> 4, base.getZ() >> 4);
        level.setBlockAndUpdate(base, Blocks.AIR.defaultBlockState());
        discardAll(level, base, NukeExplosion.class);
        discardAll(level, base, NukeTorex.class);
        discardAll(level, base, FalloutRain.class);
    }

    private static void buildPlatform(GameTestHelper helper, BlockPos base, int radius) {
        Level level = helper.getLevel();
        int y = base.getY() - 1;
        level.getChunk((base.getX() - radius) >> 4, (base.getZ() - radius) >> 4);
        level.getChunk((base.getX() + radius) >> 4, (base.getZ() + radius) >> 4);
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                for (int dy = 0; dy <= 24; dy++) {
                    level.setBlockAndUpdate(new BlockPos(base.getX() + dx, base.getY() + dy, base.getZ() + dz),
                            Blocks.AIR.defaultBlockState());
                }
                level.setBlockAndUpdate(new BlockPos(base.getX() + dx, y, base.getZ() + dz),
                        Blocks.STONE.defaultBlockState());
            }
        }
    }

    private static int countStone(Level level, BlockPos base, int radius) {
        int count = 0;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                BlockState state = level.getBlockState(new BlockPos(base.getX() + dx, base.getY() - 1, base.getZ() + dz));
                if (state.is(Blocks.STONE)) count++;
            }
        }
        return count;
    }
}
