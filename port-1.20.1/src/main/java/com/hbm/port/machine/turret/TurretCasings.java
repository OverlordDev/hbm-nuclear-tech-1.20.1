package com.hbm.port.machine.turret;

import com.hbm.port.weapon.CasingEjector;
import com.hbm.port.weapon.SpentCasing;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.Level;

/**
 * Port of the two casing effect entry points used by the turrets: the base
 * {@code TileEntityTurretBaseNT.spawnCasing} ({@code "casing"} with an ejector id) and
 * {@code CasingCreator.composeEffect} ({@code "casingNT"} used by Jeremy and the artillery
 * turret). The exact payload of the original aux packet is sent to nearby clients and recorded
 * via the same test hook pattern as {@code HbmSounds}.
 */
public final class TurretCasings {
    public static final byte KIND_CASING = 0;
    public static final byte KIND_COMPOSE = 1;

    /** One casing spawn effect; fields mirror the original aux particle NBT payload. */
    public record Spawn(byte kind, String name, double x, double y, double z,
            float yaw, float pitch, boolean crouched, int ejectorId,
            double frontMotion, double heightMotion, double sideMotion, double motionVariance,
            float multPitch, float multYaw, boolean smoking, int smokeLife, double smokeLift,
            int nodeLife) { }

    private static final List<Spawn> RECORDED = new ArrayList<>();
    private static boolean recording;

    public static void startRecording() { RECORDED.clear(); recording = true; }
    public static void stopRecording() { recording = false; RECORDED.clear(); }
    public static List<Spawn> recorded() { return List.copyOf(RECORDED); }

    private static void record(Spawn spawn) {
        if (recording) RECORDED.add(spawn);
    }

    /** {@code TileEntityTurretBaseNT.spawnCasing} payload: pitch/yaw in radians, ejector id. */
    public static void spawnCasing(Level level, SpentCasing casing, CasingEjector ejector,
            double x, double y, double z, float pitch, float yaw) {
        if (casing == null) return;
        Spawn spawn = new Spawn(KIND_CASING, casing.getName(), x, y, z, yaw, pitch, false,
                ejector == null ? -1 : ejector.getId(), 0D, 0D, 0D, 0D, 0F, 0F, false, 0, 0D, 0);
        record(spawn);
        if (!level.isClientSide) TurretNetwork.sendCasing(level, x, y, z, spawn);
    }

    /**
     * {@code CasingCreator.composeEffect(World, double x, double y, double z, float yaw,
     * float pitch, double frontMotion, double heightMotion, double sideMotion,
     * double motionVariance, float mPitch, float mYaw, String casing, boolean smoking,
     * int smokeLife, double smokeLift, int nodeLife)}. Note that its yaw/pitch are degrees.
     */
    public static void composeEffect(Level level, double x, double y, double z, float yaw,
            float pitch, double frontMotion, double heightMotion, double sideMotion,
            double motionVariance, float multPitch, float multYaw, String casing,
            boolean smoking, int smokeLife, double smokeLift, int nodeLife) {
        Spawn spawn = new Spawn(KIND_COMPOSE, casing, x, y, z, yaw, pitch, false, -1,
                frontMotion, heightMotion, sideMotion, motionVariance, multPitch, multYaw,
                smoking, smokeLife, smokeLift, nodeLife);
        record(spawn);
        if (!level.isClientSide) TurretNetwork.sendCasing(level, x, y, z, spawn);
    }

    private TurretCasings() { }
}
