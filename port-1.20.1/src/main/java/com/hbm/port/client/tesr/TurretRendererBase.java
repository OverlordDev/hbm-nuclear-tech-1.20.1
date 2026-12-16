package com.hbm.port.client.tesr;

import com.hbm.port.api.energy.IEnergyConnector;
import com.hbm.port.api.fluid.HbmFluid;
import com.hbm.port.api.fluid.IFluidConnector;
import com.hbm.port.machine.turret.TurretEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Shared base of the ported {@code RenderTurret*} family ({@code RenderTurretBase} plus the
 * yaw/pitch helpers every concrete renderer repeats). The render origin is the centre junction
 * of the port footprint ({@link TurretEntity#getRenderOffset()}), which replaces the original
 * metadata {@code getHorizontalOffset()} table: the port dummyable shapes place the core
 * differently, so the junction is recomputed from the placed cells. Connector stubs follow the
 * original eight-plug table, but the connection test is the port neighbour check used by
 * {@code RtgRenderer} (no client TilePort scan exists).
 */
abstract class TurretRendererBase<T extends TurretEntity> extends TesrRenderer<T> {
    protected static final TesrObjMesh CHEKHOV = TesrObjMesh.get("models/turrets/turret_chekhov.obj");
    protected static final ResourceLocation BASE_TEX = tex("textures/models/turrets/base.png");
    protected static final ResourceLocation CARRIAGE_TEX = tex("textures/models/turrets/carriage.png");
    protected static final ResourceLocation CONNECTOR_TEX = tex("textures/models/turrets/connector.png");

    /** {@code yaw = -deg(lerp(lastRotationYaw, rotationYaw)) - 90} of the originals. */
    protected static double yawDeg(TurretEntity turret, float partial) {
        return -Math.toDegrees(lerp(turret.lastRotationYaw, turret.rotationYaw, partial)) - 90D;
    }

    /** {@code pitch = deg(lerp(lastRotationPitch, rotationPitch))} of the originals. */
    protected static double pitchDeg(TurretEntity turret, float partial) {
        return Math.toDegrees(lerp(turret.lastRotationPitch, turret.rotationPitch, partial));
    }

    /** Translates the pose to the footprint centre junction and returns it for the plug table. */
    protected static double[] toCenter(PoseStack pose, TurretEntity turret) {
        var offset = turret.getRenderOffset();
        pose.translate(offset.x, 0, offset.z);
        return new double[]{offset.x, offset.z};
    }

    // dx, dz, rotY degrees, draw translate z (ox is always 0), neighbour direction from centre
    private static final double[][] PLUGS = {
            {-2, 0, 0, 0}, {-2, -1, 0, -1},
            {-1, 1, 90, -1}, {0, 1, 90, 0},
            {1, 0, 180, -1}, {1, -1, 180, 0},
            {0, -2, 270, -1}, {-1, -2, 270, 0}};

    /**
     * {@code RenderTurretBase.renderConnectors}: one {@code Connectors} stub per perimeter cell
     * whose block entity accepts this turret's energy (and fluid, for Fritz) connection.
     */
    protected void renderConnectors(T turret, PoseStack pose, MultiBufferSource buffers, int light, int overlay,
            boolean power, HbmFluid fluidType, double[] center) {
        var level = turret.getLevel();
        if (level == null) return;
        BlockPos junction = turret.getBlockPos().offset((int) center[0], 0, (int) center[1]);
        for (int i = 0; i < PLUGS.length; i++) {
            double[] plug = PLUGS[i];
            Direction dir = switch (i / 2) {
                case 0 -> Direction.WEST;
                case 1 -> Direction.SOUTH;
                case 2 -> Direction.EAST;
                default -> Direction.NORTH;
            };
            BlockPos cell = junction.offset((int) plug[0], 0, (int) plug[1]);
            BlockEntity neighbor = level.getBlockEntity(cell);
            boolean energy = power && neighbor instanceof IEnergyConnector connector
                    && connector.canConnect(dir.getOpposite());
            boolean fluid = fluidType != null && neighbor instanceof IFluidConnector connector
                    && connector.canConnect(fluidType, dir.getOpposite());
            if (!energy && !fluid) continue;
            pose.pushPose();
            rotY(pose, plug[2]);
            pose.translate(0, 0, plug[3]);
            part(CHEKHOV, "Connectors", pose, buffers, CONNECTOR_TEX, light, overlay);
            pose.popPose();
        }
    }
}
