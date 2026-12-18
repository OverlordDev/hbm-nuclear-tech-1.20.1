package com.hbm.port.radiation;

import com.hbm.port.HbmPort;
import com.hbm.port.material.hazmat.HazmatProtection;
import com.hbm.port.material.hazmat.HazmatRegistration;
import com.hbm.port.sound.HbmSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for the radiation slice: chunk storage/diffusion, entity storage and bounds,
 * ambient exposure and hazmat resistance, creative/grace/immunity rules, the lethal threshold,
 * the serialized NBT keys and the registered effect/items. Ticks are driven directly through
 * {@link RadiationData#tick(Level)} and {@link EntityRadiationHandler#tick(LivingEntity)}.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class RadiationGameTests {
    private static final float EPSILON = 1.0E-4F;

    @GameTest(template = "empty")
    public static void itemsAndEffectRegistered(GameTestHelper helper) {
        Item geiger = RadiationRegistration.GEIGER_COUNTER.get();
        Item dosimeter = RadiationRegistration.DOSIMETER.get();
        if (BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "geiger_counter")) != geiger
                || BuiltInRegistries.ITEM.get(new ResourceLocation("hbm", "dosimeter")) != dosimeter) {
            helper.fail("Radiation meters are not registered under their original ids"); return;
        }
        if (!geiger.getDescriptionId().equals("item.hbm.geiger_counter")
                || !dosimeter.getDescriptionId().equals("item.hbm.dosimeter")) {
            helper.fail("Radiation meter translation keys changed"); return;
        }
        if (new ItemStack(geiger).getMaxStackSize() != 1 || new ItemStack(dosimeter).getMaxStackSize() != 1) {
            helper.fail("Radiation meters must stack to one"); return;
        }
        MobEffect effect = RadiationRegistration.RADIATION_EFFECT.get();
        if (BuiltInRegistries.MOB_EFFECT.get(new ResourceLocation("hbm", "radiation")) != effect) {
            helper.fail("Radiation mob effect is not registered"); return;
        }
        if (effect.getCategory() != MobEffectCategory.HARMFUL || effect.getColor() != 0x84C128) {
            helper.fail("Radiation mob effect lost its original category or colour"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void geigerCounterClicksFollowTheRadiationBuffer(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        // Below 1 RAD the original list is [0, 0, 1], so only sample 1 may ever play.
        EntityRadiation.setRadBuf(player, 0.5F);
        HbmSounds.startRecording();
        try {
            for (int i = 0; i < 100; i++) GeigerCounterItem.playGeigerSound(helper.getLevel(), player);
            if (HbmSounds.recorded().stream().anyMatch(p -> !p.key().equals("item.geiger1"))) {
                helper.fail("A sub-1 RAD buffer must only use sample 1"); return;
            }
        } finally {
            HbmSounds.stopRecording();
        }
        // At 20 RAD the original list is [4], so every click is sample 4.
        EntityRadiation.setRadBuf(player, 20F);
        HbmSounds.startRecording();
        try {
            for (int i = 0; i < 10; i++) GeigerCounterItem.playGeigerSound(helper.getLevel(), player);
            if (HbmSounds.recorded().size() != 10
                    || HbmSounds.recorded().stream().anyMatch(p -> !p.key().equals("item.geiger4"))) {
                helper.fail("The 20 RAD buffer must always click sample 4: " + HbmSounds.recorded()); return;
            }
        } finally {
            HbmSounds.stopRecording();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void geigerCounterRightClickBoops(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        ItemStack counter = new ItemStack(RadiationRegistration.GEIGER_COUNTER.get());
        HbmSounds.startRecording();
        try {
            counter.getItem().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            if (HbmSounds.recorded().stream().noneMatch(p -> p.key().equals("item.techBoop"))) {
                helper.fail("The geiger counter must boop on right click"); return;
            }
        } finally {
            HbmSounds.stopRecording();
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chunkSetGetAndCap(GameTestHelper helper) {
        Level level = helper.getLevel();
        RadiationData data = RadiationData.get(level);
        data.clear();

        RadiationData.set(level, 0, 64, 0, 1000F);
        if (!close(RadiationData.get(level, 0, 64, 0), 1000F)
                || !close(RadiationData.get(level, 3, 12, 3), 1000F)) {
            helper.fail("Chunk radiation set/get does not address the whole chunk"); return;
        }

        RadiationData.set(level, 3, 12, 3, -50F);
        if (RadiationData.get(level, 0, 64, 0) != 0F) {
            helper.fail("Negative chunk radiation was not clamped to zero"); return;
        }

        RadiationData.increment(level, 0, 64, 0, 500F);
        RadiationData.increment(level, 0, 64, 0, 200_000F);
        if (!close(RadiationData.get(level, 0, 64, 0), 100_000F)) {
            helper.fail("Chunk radiation did not cap at 100000: " + RadiationData.get(level, 0, 64, 0)); return;
        }
        RadiationData.decrement(level, 0, 64, 0, 150_000F);
        if (RadiationData.get(level, 0, 64, 0) != 0F) {
            helper.fail("Chunk radiation decrement did not floor at zero"); return;
        }
        RadiationData.set(level, 0, 64, 0, 200_000F);
        if (!close(RadiationData.get(level, 0, 64, 0), 100_000F)) {
            helper.fail("Chunk radiation set did not cap at 100000"); return;
        }
        data.clear();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chunkDiffusionMatchesOriginal(GameTestHelper helper) {
        Level level = helper.getLevel();
        RadiationData data = RadiationData.get(level);
        data.clear();

        RadiationData.set(level, 8, 64, 8, 1000F);
        data.tick();

        float self = 1000F * 0.6F;
        self = self * 0.99F - 0.05F;
        float orthogonal = 1000F * 0.075F;
        float diagonal = 1000F * 0.025F;

        if (!close(RadiationData.getChunk(level, 0, 0), self)) {
            helper.fail("Diffusion self share is " + RadiationData.getChunk(level, 0, 0)
                    + " instead of " + self); return;
        }
        for (int[] offset : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            if (!close(RadiationData.getChunk(level, offset[0], offset[1]), orthogonal)) {
                helper.fail("Orthogonal diffusion is " + RadiationData.getChunk(level, offset[0], offset[1])
                        + " instead of " + orthogonal); return;
            }
        }
        for (int[] offset : new int[][]{{1, 1}, {1, -1}, {-1, 1}, {-1, -1}}) {
            if (!close(RadiationData.getChunk(level, offset[0], offset[1]), diagonal)) {
                helper.fail("Diagonal diffusion is " + RadiationData.getChunk(level, offset[0], offset[1])
                        + " instead of " + diagonal); return;
            }
        }
        if (data.entryCount() != 9) {
            helper.fail("One source should diffuse into nine chunks, got " + data.entryCount()); return;
        }
        data.clear();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chunkDiffusionDecaysExistingNeighbour(GameTestHelper helper) {
        Level level = helper.getLevel();
        RadiationData data = RadiationData.get(level);
        data.clear();

        RadiationData.set(level, 8, 64, 8, 1000F);
        RadiationData.setChunk(level, 1, 0, 0F);
        data.tick();

        float self = 1000F * 0.6F;
        self = self * 0.99F - 0.05F;
        float orthogonalPresent = (0F + 1000F * 0.075F) * 0.99F - 0.05F;
        float orthogonalAbsent = 1000F * 0.075F;

        if (!close(RadiationData.getChunk(level, 0, 0), self)) {
            helper.fail("Diffusion self share with a populated map is wrong"); return;
        }
        if (!close(RadiationData.getChunk(level, 1, 0), orthogonalPresent)) {
            helper.fail("Existing neighbour did not receive the 0.99/0.05 decay: "
                    + RadiationData.getChunk(level, 1, 0) + " instead of " + orthogonalPresent); return;
        }
        if (!close(RadiationData.getChunk(level, 0, 1), orthogonalAbsent)
                || !close(RadiationData.getChunk(level, -1, 0), orthogonalAbsent)) {
            helper.fail("Fresh neighbours should receive the raw share without decay"); return;
        }
        data.clear();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chunkDataNbtRoundTrip(GameTestHelper helper) {
        Level level = helper.getLevel();
        RadiationData data = RadiationData.get(level);
        data.clear();

        RadiationData.set(level, 8, 64, 8, 1000F);
        RadiationData.setChunk(level, 1, 0, 0F);
        RadiationData.setChunk(level, -2, 3, 42.5F);

        CompoundTag tag = data.save(new CompoundTag());
        if (!tag.contains(RadiationData.NBT_CHUNKS)
                || tag.getList(RadiationData.NBT_CHUNKS, 10).size() != 3) {
            helper.fail("Chunk radiation NBT does not carry the three chunk entries"); return;
        }
        RadiationData loaded = RadiationData.load(tag);
        if (!close(loaded.getChunkValue(0, 0), 1000F) || !close(loaded.getChunkValue(1, 0), 0F)
                || !close(loaded.getChunkValue(-2, 3), 42.5F)) {
            helper.fail("Chunk radiation NBT round-trip changed the values"); return;
        }
        if (loaded.entryCount() != 3) {
            helper.fail("Chunk radiation NBT round-trip changed the entry count"); return;
        }
        if (RadiationData.load(new CompoundTag()).entryCount() != 0) {
            helper.fail("Empty chunk radiation NBT did not load as empty"); return;
        }
        data.clear();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void entityRadiationCapAndNbt(GameTestHelper helper) {
        Level level = helper.getLevel();
        Cow cow = new Cow(EntityType.COW, level);
        if (EntityRadiation.get(cow) == null) {
            helper.fail("Living entity did not receive the radiation capability"); return;
        }

        EntityRadiation.setRadiation(cow, 3000F);
        if (!close(EntityRadiation.getRadiation(cow), 2500F)) {
            helper.fail("Entity radiation did not cap at 2500"); return;
        }
        EntityRadiation.incrementRadiation(cow, 100F);
        if (!close(EntityRadiation.getRadiation(cow), 2500F)) {
            helper.fail("Entity radiation increment exceeded the cap"); return;
        }
        EntityRadiation.setRadiation(cow, -1F);
        if (EntityRadiation.getRadiation(cow) != 0F) {
            helper.fail("Entity radiation set did not floor at zero"); return;
        }
        EntityRadiation.incrementRadiation(cow, -5F);
        if (EntityRadiation.getRadiation(cow) != 0F) {
            helper.fail("Entity radiation decrement did not floor at zero"); return;
        }

        EntityRadiation.setRadiation(cow, 1234.5F);
        EntityRadiation.setRadEnv(cow, 7.5F);
        EntityRadiation.setRadBuf(cow, 3.5F);
        CompoundTag tag = EntityRadiation.get(cow).serializeNBT();
        if (!close(tag.getFloat(EntityRadiation.NBT_RADIATION), 1234.5F)
                || !tag.contains(EntityRadiation.NBT_RADIATION)) {
            helper.fail("Entity radiation NBT does not use the original hfr_radiation key"); return;
        }
        EntityRadiation loaded = new EntityRadiation();
        loaded.deserializeNBT(tag);
        if (!close(loaded.getRadiationValue(), 1234.5F)
                || loaded.getRadEnvValue() != 0F || loaded.getRadBufValue() != 0F) {
            helper.fail("Entity radiation NBT round-trip changed radiation or persisted transient buffers"); return;
        }
        cow.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void entityCapabilitySurvivesEntityNbt(GameTestHelper helper) {
        Level level = helper.getLevel();
        Cow cow = new Cow(EntityType.COW, level);
        EntityRadiation.setRadiation(cow, 777.5F);
        CompoundTag tag = new CompoundTag();
        cow.saveWithoutId(tag);

        Cow loaded = new Cow(EntityType.COW, level);
        loaded.load(tag);
        if (!close(EntityRadiation.getRadiation(loaded), 777.5F)) {
            helper.fail("Entity radiation did not survive entity NBT save/load: "
                    + EntityRadiation.getRadiation(loaded)); return;
        }
        if (EntityRadiation.getRadBuf(loaded) != 0F || EntityRadiation.getRadEnv(loaded) != 0F) {
            helper.fail("Transient radEnv/radBuf were persisted on entity load"); return;
        }
        cow.discard();
        loaded.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radEnvBuffersEveryTwentyTicks(GameTestHelper helper) {
        Level level = helper.getLevel();
        RadiationData.get(level).clear();
        Cow cow = new Cow(EntityType.COW, level);

        EntityRadiation.setRadEnv(cow, 4F);
        EntityRadiation.setRadBuf(cow, 1F);
        EntityRadiation.setRadiation(cow, 0F);
        cow.tickCount = 20;
        EntityRadiationHandler.tick(cow);

        if (!close(EntityRadiation.getRadBuf(cow), 4F) || EntityRadiation.getRadEnv(cow) != 0F) {
            helper.fail("The 20-tick rotation did not move radEnv into radBuf"); return;
        }

        EntityRadiation.setRadEnv(cow, 5F);
        cow.tickCount = 21;
        EntityRadiationHandler.tick(cow);
        if (!close(EntityRadiation.getRadBuf(cow), 4F) || !close(EntityRadiation.getRadEnv(cow), 5F)) {
            helper.fail("The buffer rotated off the 20-tick boundary"); return;
        }
        cow.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ambientExposureWithoutHazmat(GameTestHelper helper) {
        Level level = helper.getLevel();
        RadiationData.get(level).clear();
        Player player = helper.makeMockSurvivalPlayer();
        player.tickCount = 200;
        EntityRadiation.setRadiation(player, 0F);
        EntityRadiation.setRadEnv(player, 0F);
        EntityRadiation.setRadBuf(player, 0F);

        BlockPos pos = player.blockPosition();
        RadiationData.set(level, pos.getX(), 64, pos.getZ(), 1000F);
        EntityRadiationHandler.tick(player);

        if (!close(EntityRadiation.getRadiation(player), 50F)) {
            helper.fail("Unprotected exposure should add rad/20 = 50 RAD, got "
                    + EntityRadiation.getRadiation(player)); return;
        }
        if (!close(EntityRadiation.getRadEnv(player), 50F) || EntityRadiation.getRadBuf(player) != 0F) {
            helper.fail("Exposure did not land in radEnv before the next buffer rotation"); return;
        }
        RadiationData.get(level).clear();
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void ambientExposureWithFullHazmat(GameTestHelper helper) {
        Level level = helper.getLevel();
        RadiationData.get(level).clear();
        Player player = helper.makeMockSurvivalPlayer();
        player.tickCount = 200;
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(HazmatRegistration.item("hazmat_helmet")));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(HazmatRegistration.item("hazmat_plate")));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(HazmatRegistration.item("hazmat_legs")));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(HazmatRegistration.item("hazmat_boots")));

        double resistance = HazmatProtection.getRadiationResistance(player);
        if (Math.abs(resistance - 0.6D) > 1.0E-9D) {
            helper.fail("Full hazmat resistance is " + resistance + " instead of 0.6"); return;
        }
        float mod = RadiationContamination.calculateRadiationMod(player);
        if (Math.abs(mod - (float) Math.pow(10D, -0.6D)) > 1.0E-6F) {
            helper.fail("calculateRadiationMod is " + mod + " instead of 10^-0.6"); return;
        }

        BlockPos pos = player.blockPosition();
        RadiationData.set(level, pos.getX(), 64, pos.getZ(), 1000F);
        EntityRadiationHandler.tick(player);

        float expected = 50F * mod;
        if (!close(EntityRadiation.getRadiation(player), expected)) {
            helper.fail("Hazmat exposure should add " + expected + " RAD, got "
                    + EntityRadiation.getRadiation(player)); return;
        }
        if (!close(EntityRadiation.getRadEnv(player), 50F)) {
            helper.fail("Hazmat exposure changed the raw environmental reading"); return;
        }
        RadiationData.get(level).clear();
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void creativeAndGraceImmunity(GameTestHelper helper) {
        Level level = helper.getLevel();
        RadiationData.get(level).clear();

        Player creative = helper.makeMockPlayer();
        creative.tickCount = 200;
        EntityRadiation.setRadiation(creative, 0F);
        EntityRadiation.setRadEnv(creative, 0F);
        BlockPos creativePos = creative.blockPosition();
        RadiationData.set(level, creativePos.getX(), 64, creativePos.getZ(), 1000F);
        EntityRadiationHandler.tick(creative);
        if (EntityRadiation.getRadiation(creative) != 0F) {
            helper.fail("Creative mode did not block radiation contamination"); return;
        }
        if (!close(EntityRadiation.getRadEnv(creative), 50F)) {
            helper.fail("Creative mode should still record the environmental reading"); return;
        }

        Player young = helper.makeMockSurvivalPlayer();
        young.tickCount = 199;
        EntityRadiation.setRadiation(young, 0F);
        EntityRadiation.setRadEnv(young, 0F);
        BlockPos youngPos = young.blockPosition();
        RadiationData.set(level, youngPos.getX(), 64, youngPos.getZ(), 1000F);
        EntityRadiationHandler.tick(young);
        if (EntityRadiation.getRadiation(young) != 0F) {
            helper.fail("The original 200-tick grace period was not applied"); return;
        }
        RadiationData.get(level).clear();
        creative.discard();
        young.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radiationImmunity(GameTestHelper helper) {
        Level level = helper.getLevel();
        Cow cow = new Cow(EntityType.COW, level);
        ImmuneCow immuneCow = new ImmuneCow(level);
        Zombie zombie = new Zombie(level);
        if (RadiationContamination.isRadImmune(cow)) {
            helper.fail("A plain cow must not be radiation immune"); return;
        }
        if (!RadiationContamination.isRadImmune(immuneCow)) {
            helper.fail("IRadiationImmune is not checked"); return;
        }
        if (!RadiationContamination.isRadImmune(zombie)) {
            helper.fail("The original vanilla zombie immunity is missing"); return;
        }
        EntityRadiation.setRadiation(immuneCow, 0F);
        EntityRadiation.setRadEnv(immuneCow, 0F);
        if (RadiationContamination.contaminate(immuneCow, RadiationContamination.ContaminationType.CREATIVE, 50F)) {
            helper.fail("Immune entity accepted contamination"); return;
        }
        if (EntityRadiation.getRadiation(immuneCow) != 0F) {
            helper.fail("Immune entity received radiation"); return;
        }
        if (!close(EntityRadiation.getRadEnv(immuneCow), 50F)) {
            helper.fail("The environmental counter should be updated before the immunity check"); return;
        }
        cow.discard();
        immuneCow.discard();
        zombie.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void thousandRadiationKillsAndResets(GameTestHelper helper) {
        Level level = helper.getLevel();
        RadiationData.get(level).clear();
        Cow cow = new Cow(EntityType.COW, level);
        EntityRadiation.setRadiation(cow, 1000F);
        EntityRadiationHandler.tick(cow);

        if (!cow.isDeadOrDying() || cow.getHealth() > 0F) {
            helper.fail("1000 RAD did not kill the entity"); return;
        }
        if (EntityRadiation.getRadiation(cow) != 0F) {
            helper.fail("Lethal radiation did not reset the entity value"); return;
        }
        cow.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mobEffectContaminatesPerTick(GameTestHelper helper) {
        Level level = helper.getLevel();
        Cow cow = new Cow(EntityType.COW, level);
        EntityRadiation.setRadiation(cow, 0F);
        EntityRadiation.setRadEnv(cow, 0F);
        ((RadiationMobEffect) RadiationRegistration.RADIATION_EFFECT.get()).applyEffectTick(cow, 1);
        if (!close(EntityRadiation.getRadiation(cow), 0.1F) || !close(EntityRadiation.getRadEnv(cow), 0.1F)) {
            helper.fail("Radiation effect should apply (level + 1) * 0.05 RAD"); return;
        }
        cow.discard();
        helper.succeed();
    }

    private static boolean close(float actual, float expected) {
        return Math.abs(actual - expected) <= EPSILON;
    }

    private static final class ImmuneCow extends Cow implements IRadiationImmune {
        private ImmuneCow(Level level) {
            super(EntityType.COW, level);
        }
    }

    private RadiationGameTests() { }
}
