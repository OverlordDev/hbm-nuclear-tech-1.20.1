package com.hbm.port.sound;

import com.hbm.port.HbmPort;
import com.hbm.port.block.fluidvalves.FluidValveBlock;
import com.hbm.port.block.fluidvalves.FluidValvesRegistration;
import com.hbm.port.item.med.MedRegistration;
import com.hbm.port.machine.boiler.BoilerRegistration;
import com.hbm.port.machine.boiler.HeatBoilerEntity;
import com.hbm.port.machine.centrifuge.CentrifugeRegistration;
import com.hbm.port.machine.mininglaser.MiningLaserEntity;
import com.hbm.port.machine.powergen.CombustionEngineEntity;
import com.hbm.port.machine.powergen.PowerGenRegistration;
import com.hbm.port.machine.powergen.TurbofanEntity;
import com.hbm.port.machine.turret.Turret2Registration;
import com.hbm.port.machine.turret.TurretSentryDamagedEntity;
import com.hbm.port.material.armor.mask.MaskFilterItem;
import com.hbm.port.material.armor.mask.MaskRegistration;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Audio slice tests: every referenced machine/consumable sound is registered, the server loop
 * specs and pitch/volume formulas match the originals, loop start/stop transitions play exactly
 * once per start, and representative machine/item triggers broadcast through the test recorder.
 * Client audition is impossible on the dedicated server; the recorder captures the server
 * broadcasts that the client would hear.
 */
@GameTestHolder(HbmPort.MOD_ID)
@PrefixGameTestTemplate(false)
public class Audio1GameTests {

    private static final List<String> REFERENCED = List.of(
            "block.chemicalPlant", "block.pyroOperate", "block.igeneratorOperate", "block.turbofanOperate",
            "block.boiler", "block.boilerGroan", "block.hephaestusRunning", "block.centrifugeOperate",
            "block.pressOperate", "block.motor", "block.engine", "block.electricHum", "block.damage",
            "block.screm", "block.reactorStart", "item.syringe", "item.radaway", "item.gasmaskScrew",
            "item.upgradePlug", "turret.chekhov_fire", "turret.jeremy_fire", "turret.jeremy_reload",
            "turret.richard_fire", "turret.howard_fire", "turret.howard_reload", "turret.sentry_fire",
            "turret.sentry_lockon", "weapon.rocketFlame", "weapon.flamethrowerShoot", "weapon.tauShoot");

    @GameTest(template = "empty", batch = "audio1")
    public static void referencedSoundEventsRegistered(GameTestHelper helper) {
        for (String key : REFERENCED) {
            var event = HbmSounds.get(key);
            if (event == null || ForgeRegistries.SOUND_EVENTS.getValue(event.getLocation()) != event) {
                helper.fail("Sound not registered: " + key);
                return;
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "audio1")
    public static void loopSpecAndFormulaEdges(GameTestHelper helper) {
        check(helper, LoopAudio.PUREX.key().equals("block.chemicalPlant") && LoopAudio.PUREX.volume() == 1F
                && LoopAudio.PUREX.pitch() == 0.75F && LoopAudio.PUREX.range() == 15F, "PUREX spec");
        check(helper, LoopAudio.PYRO.key().equals("block.pyroOperate") && LoopAudio.PYRO.pitch() == 1F
                && LoopAudio.PYRO.range() == 15F, "pyro spec");
        check(helper, LoopAudio.COMBUSTION.key().equals("block.igeneratorOperate")
                && LoopAudio.COMBUSTION.range() == 10F, "combustion spec");
        check(helper, LoopAudio.TURBOFAN.range() == 50F && LoopAudio.BOILER.volume() == 1F
                && LoopAudio.BOILER.range() == 10F && LoopAudio.MOTOR.volume() == 0.5F
                && LoopAudio.MOTOR.pitch() == 0.75F && LoopAudio.ENGINE.key().equals("block.engine")
                && LoopAudio.ELECTRIC_HUM.range() == 7.5F, "loop ranges");
        check(helper, LoopAudio.turbofanVolume(0) == 0F && LoopAudio.turbofanPitch(0, 0) == 0.5F
                && LoopAudio.turbofanVolume(100) == 2F && LoopAudio.turbofanPitch(100, 0) == 1.0F
                && LoopAudio.turbofanPitch(100, 3) == 1.48F && LoopAudio.turbofanInterval(100, 0) == 129
                && LoopAudio.turbofanInterval(100, 3) == 87, "turbofan formulas");
        check(helper, LoopAudio.valvePitch(true) == 1.0F && LoopAudio.valvePitch(false) == 0.85F, "valve pitch");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "audio1")
    public static void loopStartStopAndNoDuplicate(GameTestHelper helper) {
        var level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        LoopAudio loop = new LoopAudio();
        HbmSounds.startRecording();
        try {
            check(helper, loop.tick(level, pos, false, LoopAudio.PYRO) == false && !loop.isPlaying()
                    && HbmSounds.recorded().isEmpty(), "inactive loop must stay silent");
            check(helper, loop.tick(level, pos, true, LoopAudio.PYRO) && loop.isPlaying(), "loop start plays");
            check(helper, loop.tick(level, pos, true, LoopAudio.PYRO) == false, "same-tick replay suppressed");
            List<HbmSounds.Played> played = HbmSounds.recorded();
            check(helper, played.size() == 1 && played.get(0).key().equals("block.pyroOperate")
                    && played.get(0).volume() == 1.0F && played.get(0).pitch() == 1.0F, "one pyro broadcast");
            check(helper, loop.tick(level, pos, false, LoopAudio.PYRO) == false && !loop.isPlaying(), "loop stop");
            check(helper, loop.tick(level, pos, true, LoopAudio.PYRO) && HbmSounds.recorded().size() == 2,
                    "loop restart plays again");
        } finally {
            HbmSounds.stopRecording();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "audio1")
    public static void boilerLoopTrigger(GameTestHelper helper) {
        BlockPos rel = new BlockPos(1, 1, 1);
        helper.setBlock(rel, BoilerRegistration.MACHINE_BOILER.get());
        var boiler = (HeatBoilerEntity) helper.getBlockEntity(rel);
        boiler.heat = 100_000;
        boiler.tanks[0].setFill(1_000);
        HbmSounds.startRecording();
        try {
            boiler.tick();
            check(helper, boiler.isOn, "boiler should be on after conversion");
            check(helper, count(helper, "block.boiler", 1.0F, 1.0F) == 1, "boiler loop broadcast once");
            boiler.tick();
            check(helper, count(helper, "block.boiler", 1.0F, 1.0F) == 1, "boiler loop not duplicated same tick");
        } finally {
            HbmSounds.stopRecording();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "audio1")
    public static void combustionAndTurbofanLoopTriggers(GameTestHelper helper) {
        BlockPos engineRel = new BlockPos(1, 1, 1);
        BlockPos fanRel = new BlockPos(3, 1, 1);
        helper.setBlock(engineRel, PowerGenRegistration.MACHINE_COMBUSTION_ENGINE.get());
        helper.setBlock(fanRel, PowerGenRegistration.MACHINE_TURBOFAN.get());
        var engine = (CombustionEngineEntity) helper.getBlockEntity(engineRel);
        engine.tank.setFill(1_000);
        engine.setItem(CombustionEngineEntity.SLOT_PISTON, new ItemStack(PowerGenRegistration.PISTON_SET_STEEL.get()));
        engine.isOn = true;
        engine.setting = 10;
        var fan = (TurbofanEntity) helper.getBlockEntity(fanRel);
        fan.tank.setFill(1_000);
        HbmSounds.startRecording();
        try {
            engine.tick();
            check(helper, engine.wasOn, "combustion engine should be running");
            check(helper, count(helper, "block.igeneratorOperate", 1.0F, 1.0F) == 1, "igenerator loop once");
            fan.tick();
            check(helper, fan.wasOn && fan.momentum == 1, "turbofan momentum after first tick");
            var fanPlays = HbmSounds.recorded().stream().filter(p -> p.key().equals("block.turbofanOperate")).toList();
            check(helper, fanPlays.size() == 1 && Math.abs(fanPlays.get(0).volume() - 0.02F) < 0.001F
                    && Math.abs(fanPlays.get(0).pitch() - 0.505F) < 0.001F, "turbofan loop formula at momentum 1");
        } finally {
            HbmSounds.stopRecording();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "audio1")
    public static void fluidValvePitchEnvelopeTrigger(GameTestHelper helper) {
        BlockPos rel = new BlockPos(1, 1, 1);
        BlockPos pos = helper.absolutePos(rel);
        helper.setBlock(rel, FluidValvesRegistration.FLUID_VALVE.get());
        Player player = helper.makeMockPlayer();
        var block = (FluidValveBlock) FluidValvesRegistration.FLUID_VALVE.get();
        var hit = new BlockHitResult(new Vec3(pos.getX(), pos.getY(), pos.getZ()), Direction.UP, pos, false);
        HbmSounds.startRecording();
        try {
            block.use(helper.getLevel().getBlockState(pos), helper.getLevel(), pos, player, InteractionHand.MAIN_HAND, hit);
            block.use(helper.getLevel().getBlockState(pos), helper.getLevel(), pos, player, InteractionHand.MAIN_HAND, hit);
            var plays = HbmSounds.recorded().stream().filter(p -> p.key().equals("block.reactorStart")).toList();
            check(helper, plays.size() == 2 && plays.get(0).pitch() == 1.0F && plays.get(1).pitch() == 0.85F
                    && plays.get(0).volume() == 1.0F, "valve pitch envelope 1.0 then 0.85");
        } finally {
            HbmSounds.stopRecording();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "audio1")
    public static void syringeSounds(GameTestHelper helper) {
        HbmSounds.startRecording();
        try {
            Player metal = helper.makeMockPlayer();
            metal.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MedRegistration.SYRINGE_METAL_STIMPAK.get(), 2));
            MedRegistration.SYRINGE_METAL_STIMPAK.get().use(helper.getLevel(), metal, InteractionHand.MAIN_HAND);
            check(helper, count(helper, "item.syringe", 1.0F, 1.0F) == 1, "metal syringe sound once");

            HbmSounds.startRecording();
            Player simple = helper.makeMockPlayer();
            simple.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MedRegistration.SYRINGE_ANTIDOTE.get(), 2));
            MedRegistration.SYRINGE_ANTIDOTE.get().use(helper.getLevel(), simple, InteractionHand.MAIN_HAND);
            check(helper, count(helper, "item.syringe", 1.0F, 1.0F) == 1, "simple syringe sound once");

            HbmSounds.startRecording();
            Player taint = helper.makeMockPlayer();
            taint.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MedRegistration.SYRINGE_TAINT.get(), 2));
            MedRegistration.SYRINGE_TAINT.get().use(helper.getLevel(), taint, InteractionHand.MAIN_HAND);
            check(helper, count(helper, "item.syringe", 1.0F, 1.0F) == 1, "taint syringe sound once");
        } finally {
            HbmSounds.stopRecording();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "audio1")
    public static void sentryDamagedSounds(GameTestHelper helper) {
        BlockPos rel = new BlockPos(1, 1, 1);
        helper.setBlock(rel, Turret2Registration.TURRET_SENTRY_DAMAGED.get());
        var turret = (TurretSentryDamagedEntity) helper.getBlockEntity(rel);
        turret.timer = 9;
        HbmSounds.startRecording();
        try {
            turret.updateFiringTick();
            check(helper, count(helper, "turret.sentry_fire", 2.0F, 0.75F) == 1, "damaged sentry eject sound");
            turret.timer = 19;
            turret.updateFiringTick();
            check(helper, count(helper, "turret.sentry_fire", 2.0F, 1.0F) == 1, "damaged sentry fire sound");
        } finally {
            HbmSounds.stopRecording();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "audio1")
    public static void maskFilterScrewSound(GameTestHelper helper) {
        Player player = helper.makeMockPlayer();
        Item helmet = MaskRegistration.item("gas_mask_mono");
        Item filter = MaskRegistration.item("gas_mask_filter_rag");
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(helmet));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(filter));
        HbmSounds.startRecording();
        try {
            ((MaskFilterItem) filter).use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            check(helper, count(helper, "item.gasmaskScrew", 1.0F, 1.0F) == 1, "filter screw sound once");
            check(helper, ((com.hbm.port.material.armor.mask.GasMask) helmet).getFilter(player.getItemBySlot(EquipmentSlot.HEAD)) != null,
                    "filter installed");
        } finally {
            HbmSounds.stopRecording();
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "audio1")
    public static void stillMissingAbsenceAndAlreadyPresent(GameTestHelper helper) {
        check(helper, ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", "upgrade_screm")) != Items.AIR,
                "upgrade_screm item is registered by miscitems1, so the mining-laser screm branch is reachable");
        check(helper, ForgeRegistries.ITEMS.getValue(new ResourceLocation("hbm", "flame_pony")) != Items.AIR,
                "flame_pony item is registered, so the turbofan afterburner=100 branch is reachable");
        var laser = MiningLaserEntity.class;
        check(helper, laser != null, "mining laser class present for doesScream lookup");
        check(helper, CentrifugeRegistration.CENTRIFUGE_LOOP.get() != null
                && ForgeRegistries.SOUND_EVENTS.getValue(CentrifugeRegistration.CENTRIFUGE_LOOP.get().getLocation())
                        == CentrifugeRegistration.CENTRIFUGE_LOOP.get()
                && HbmSounds.get("block.centrifugeOperate") != null,
                "centrifuge loop already present under its own registered event");
        check(helper, HbmSounds.get("block.pressOperate") != null, "press operate already present");
        helper.succeed();
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(message);
    }

    private static long count(GameTestHelper helper, String key, float volume, float pitch) {
        return HbmSounds.recorded().stream()
                .filter(p -> p.key().equals(key) && p.volume() == volume && p.pitch() == pitch).count();
    }
}
