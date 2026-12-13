package com.hbm.port.radiation.contamination;

import com.hbm.port.HbmPort;
import com.hbm.port.machine.radutil.DeconEntity;
import com.hbm.port.machine.radutil.RadUtilRegistration;
import com.hbm.port.material.hazmat.HazmatRegistration;
import com.hbm.port.material.medical.MedicalRegistration;
import com.hbm.port.material.medical.RadAwayMobEffect;
import com.hbm.port.radiation.EntityRadiation;
import com.hbm.port.radiation.EntityRadiationHandler;
import com.hbm.port.radiation.RadiationData;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/**
 * Game tests for the contamination slice: the effect profile and linear decay, the per-entity
 * list API, the original NBT keys and both serialization paths, per-tick rad/radEnv application,
 * armour resistance, the creative/grace rules, the lethal radiation threshold reached through an
 * effect, the decon clear and the radaway distinction.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class ContaminationGameTests {
    private static final float EPSILON = 1.0E-4F;

    @GameTest(template = "empty")
    public static void effectProfileAndDecayMatchOriginal(GameTestHelper helper) {
        ContaminationEffect effect = new ContaminationEffect(1F, 200, false);
        if (effect.getMaxRad() != 1F || effect.getMaxTime() != 200 || effect.getTime() != 200
                || effect.ignoresArmor()) {
            helper.fail("ContaminationEffect does not keep the original fields"); return;
        }
        if (effect.getRad() != 1F) {
            helper.fail("The first tick should apply the full maxRad, got " + effect.getRad()); return;
        }
        if (effect.tick()) {
            helper.fail("A 200 tick effect expired after one tick"); return;
        }
        if (effect.getTime() != 199 || effect.getRad() != 0.995F) {
            helper.fail("Linear decay is " + effect.getRad() + " at " + effect.getTime()
                    + " ticks instead of 0.995 at 199"); return;
        }

        ContaminationEffect bypass = new ContaminationEffect(2F, 100, true);
        if (!bypass.ignoresArmor() || bypass.getRad() != 2F) {
            helper.fail("ignoreArmor effect changed its full-rad value"); return;
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void addGetSetClear(GameTestHelper helper) {
        Cow cow = new Cow(EntityType.COW, helper.getLevel());
        Contamination.addContamination(cow, new ContaminationEffect(1F, 200, false));
        Contamination.addContamination(cow, new ContaminationEffect(0.5F, 100, true));

        List<ContaminationEffect> effects = Contamination.getContamination(cow);
        if (effects.size() != 2) {
            helper.fail("Two added effects produced " + effects.size()); return;
        }
        if (effects.get(0).getMaxRad() != 1F || effects.get(1).getMaxRad() != 0.5F
                || !effects.get(1).ignoresArmor()) {
            helper.fail("Contamination effects lost their order or values"); return;
        }

        Contamination.setContamination(cow, List.of(new ContaminationEffect(2F, 50, false)));
        if (Contamination.getContamination(cow).size() != 1
                || Contamination.getContamination(cow).get(0).getMaxRad() != 2F) {
            helper.fail("setContamination did not replace the list"); return;
        }

        Contamination.clearContamination(cow);
        if (!Contamination.getContamination(cow).isEmpty()) {
            helper.fail("clearContamination left effects behind"); return;
        }
        cow.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nbtUsesOriginalKeysAndRoundTrips(GameTestHelper helper) {
        Cow cow = new Cow(EntityType.COW, helper.getLevel());
        Contamination.addContamination(cow, new ContaminationEffect(1F, 200, false));
        Contamination.addContamination(cow, new ContaminationEffect(0.5F, 100, true));
        for (int i = 0; i < 50; i++) Contamination.tick(cow);

        EntityContamination data = EntityContamination.get(cow);
        if (data == null) { helper.fail("Cow has no contamination capability"); return; }
        CompoundTag tag = data.serializeNBT();
        if (tag.getInt(EntityContamination.NBT_COUNT) != 2) {
            helper.fail("Contamination NBT count is missing the original hfr_cont_count key"); return;
        }
        CompoundTag first = tag.getCompound("cont_0");
        if (first.getFloat(ContaminationEffect.NBT_MAX_RAD) != 1F
                || first.getInt(ContaminationEffect.NBT_MAX_TIME) != 200
                || first.getInt(ContaminationEffect.NBT_TIME) != 150
                || first.getBoolean(ContaminationEffect.NBT_IGNORE_ARMOR)) {
            helper.fail("cont_0 does not carry the original maxRad/maxTime/time/ignoreArmor keys"); return;
        }

        EntityContamination loaded = new EntityContamination();
        loaded.deserializeNBT(tag);
        if (loaded.getEffects().size() != 2
                || loaded.getEffects().get(0).getTime() != 150
                || loaded.getEffects().get(0).getRad() != 0.75F
                || !loaded.getEffects().get(1).ignoresArmor()) {
            helper.fail("Contamination NBT round-trip changed the effects"); return;
        }
        cow.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void contaminationSurvivesEntitySaveLoad(GameTestHelper helper) {
        Cow cow = new Cow(EntityType.COW, helper.getLevel());
        Contamination.addContamination(cow, new ContaminationEffect(1F, 200, false));
        for (int i = 0; i < 50; i++) Contamination.tick(cow);

        CompoundTag entityTag = new CompoundTag();
        cow.saveWithoutId(entityTag);
        Cow loaded = new Cow(EntityType.COW, helper.getLevel());
        loaded.load(entityTag);

        List<ContaminationEffect> effects = Contamination.getContamination(loaded);
        if (effects.size() != 1 || effects.get(0).getTime() != 150
                || effects.get(0).getMaxTime() != 200 || effects.get(0).getMaxRad() != 1F) {
            helper.fail("Contamination did not survive entity NBT save/load"); return;
        }
        cow.discard();
        loaded.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void tickAppliesRadsAndDecaysToRemoval(GameTestHelper helper) {
        Cow cow = new Cow(EntityType.COW, helper.getLevel());
        EntityRadiation.setRadiation(cow, 0F);
        EntityRadiation.setRadEnv(cow, 0F);
        Contamination.addContamination(cow, new ContaminationEffect(1F, 200, false));

        Contamination.tick(cow);
        if (!close(EntityRadiation.getRadiation(cow), 1F)
                || !close(EntityRadiation.getRadEnv(cow), 1F)) {
            helper.fail("The first contamination tick should add 1 RAD and 1 radEnv, got "
                    + EntityRadiation.getRadiation(cow)); return;
        }
        if (Contamination.getContamination(cow).get(0).getTime() != 199) {
            helper.fail("Contamination did not lose exactly one tick"); return;
        }

        for (int i = 0; i < 199; i++) Contamination.tick(cow);
        if (!Contamination.getContamination(cow).isEmpty()) {
            helper.fail("A 200 tick contamination effect did not expire"); return;
        }
        float expected = 100.5F;
        if (!close(EntityRadiation.getRadiation(cow), expected)
                || !close(EntityRadiation.getRadEnv(cow), expected)) {
            helper.fail("200 ticks of a 1 RAD/s effect should total " + expected + ", got "
                    + EntityRadiation.getRadiation(cow)); return;
        }
        cow.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void armorResistanceScalesNonBypassEffect(GameTestHelper helper) {
        Player player = helper.makeMockSurvivalPlayer();
        player.tickCount = 200;
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(HazmatRegistration.item("hazmat_helmet")));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(HazmatRegistration.item("hazmat_plate")));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(HazmatRegistration.item("hazmat_legs")));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(HazmatRegistration.item("hazmat_boots")));
        EntityRadiation.setRadiation(player, 0F);
        EntityRadiation.setRadEnv(player, 0F);

        Contamination.addContamination(player, new ContaminationEffect(1F, 100, false));
        Contamination.tick(player);
        float expected = (float) Math.pow(10D, -0.6D);
        if (!close(EntityRadiation.getRadiation(player), expected)) {
            helper.fail("Full hazmat should scale 1 RAD to " + expected + ", got "
                    + EntityRadiation.getRadiation(player)); return;
        }
        if (!close(EntityRadiation.getRadEnv(player), 1F)) {
            helper.fail("Armour resistance changed the raw radEnv reading"); return;
        }

        float before = EntityRadiation.getRadiation(player);
        Contamination.clearContamination(player);
        Contamination.addContamination(player, new ContaminationEffect(1F, 100, true));
        Contamination.tick(player);
        if (!close(EntityRadiation.getRadiation(player), before + 1F)) {
            helper.fail("ignoreArmor contamination was reduced by the hazmat suit"); return;
        }
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void creativeAndGraceStillTickEffectsDown(GameTestHelper helper) {
        Player creative = helper.makeMockPlayer();
        creative.tickCount = 200;
        EntityRadiation.setRadiation(creative, 0F);
        EntityRadiation.setRadEnv(creative, 0F);
        Contamination.addContamination(creative, new ContaminationEffect(1F, 100, false));
        Contamination.tick(creative);
        if (EntityRadiation.getRadiation(creative) != 0F) {
            helper.fail("Creative mode received contamination rads"); return;
        }
        if (!close(EntityRadiation.getRadEnv(creative), 1F)) {
            helper.fail("Creative mode should still record the raw environmental reading"); return;
        }
        if (Contamination.getContamination(creative).get(0).getTime() != 99) {
            helper.fail("Creative mode did not tick the contamination duration down"); return;
        }

        Player young = helper.makeMockSurvivalPlayer();
        young.tickCount = 199;
        EntityRadiation.setRadiation(young, 0F);
        EntityRadiation.setRadEnv(young, 0F);
        Contamination.addContamination(young, new ContaminationEffect(1F, 100, true));
        Contamination.tick(young);
        if (EntityRadiation.getRadiation(young) != 0F) {
            helper.fail("The 200 tick grace period did not block contamination"); return;
        }
        if (Contamination.getContamination(young).get(0).getTime() != 99) {
            helper.fail("The grace period did not tick the contamination duration down"); return;
        }
        creative.discard();
        young.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void contaminationReachesLethalThresholdSameTick(GameTestHelper helper) {
        RadiationData.get(helper.getLevel()).clear();
        Cow cow = new Cow(EntityType.COW, helper.getLevel());
        EntityRadiation.setRadiation(cow, 999F);
        EntityRadiation.setRadEnv(cow, 0F);
        Contamination.addContamination(cow, new ContaminationEffect(1F, 1, true));

        EntityRadiationHandler.tick(cow);
        if (!cow.isDeadOrDying()) {
            helper.fail("Contamination applying the 1000th RAD did not reach the lethal threshold"); return;
        }
        if (EntityRadiation.getRadiation(cow) != 0F) {
            helper.fail("The lethal threshold did not reset the dose"); return;
        }
        if (!Contamination.getContamination(cow).isEmpty()) {
            helper.fail("The one tick contamination effect did not expire"); return;
        }
        cow.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void deconClearsContamination(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, RadUtilRegistration.DECON.get());
        DeconEntity decon = (DeconEntity) helper.getBlockEntity(pos);
        if (decon == null) { helper.fail("Decon block entity was not created"); return; }

        Cow inside = new Cow(EntityType.COW, helper.getLevel());
        BlockPos absolute = helper.absolutePos(pos);
        inside.setPos(absolute.getX() + 0.5D, absolute.getY() + 0.1D, absolute.getZ() + 0.5D);
        helper.getLevel().addFreshEntity(inside);
        EntityRadiation.setRadiation(inside, 1.5F);
        Contamination.addContamination(inside, new ContaminationEffect(1F, 200, false));
        Contamination.addContamination(inside, new ContaminationEffect(0.5F, 100, true));

        decon.tick();
        if (!Contamination.getContamination(inside).isEmpty()) {
            helper.fail("Decon did not clear the contamination list"); return;
        }
        if (!close(EntityRadiation.getRadiation(inside), 1.0F)) {
            helper.fail("Decon dose changed from the original 0.5 RAD per tick"); return;
        }

        Cow outside = new Cow(EntityType.COW, helper.getLevel());
        outside.setPos(absolute.getX() + 4.5D, absolute.getY() + 0.1D, absolute.getZ() + 0.5D);
        helper.getLevel().addFreshEntity(outside);
        Contamination.addContamination(outside, new ContaminationEffect(1F, 200, false));
        EntityRadiation.setRadiation(outside, 1.0F);
        decon.tick();
        if (Contamination.getContamination(outside).size() != 1
                || !close(EntityRadiation.getRadiation(outside), 1.0F)) {
            helper.fail("Decon affected contamination outside its original box"); return;
        }
        inside.discard();
        outside.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void radawayReducesDoseButLeavesContamination(GameTestHelper helper) {
        Cow cow = new Cow(EntityType.COW, helper.getLevel());
        EntityRadiation.setRadiation(cow, 100F);
        Contamination.addContamination(cow, new ContaminationEffect(1F, 200, false));

        ((RadAwayMobEffect) MedicalRegistration.RADAWAY_EFFECT.get()).applyEffectTick(cow, 0);
        if (!close(EntityRadiation.getRadiation(cow), 99F)) {
            helper.fail("Radaway removed " + (100F - EntityRadiation.getRadiation(cow))
                    + " RAD instead of the original 1"); return;
        }
        if (Contamination.getContamination(cow).size() != 1
                || Contamination.getContamination(cow).get(0).getTime() != 200) {
            helper.fail("Radaway changed the contamination list"); return;
        }

        Contamination.tick(cow);
        if (!close(EntityRadiation.getRadiation(cow), 100F)) {
            helper.fail("The remaining contamination should add its 1 RAD back after radaway"); return;
        }
        cow.discard();
        helper.succeed();
    }

    private static boolean close(float actual, float expected) {
        return Math.abs(actual - expected) <= EPSILON;
    }

    private ContaminationGameTests() { }
}
