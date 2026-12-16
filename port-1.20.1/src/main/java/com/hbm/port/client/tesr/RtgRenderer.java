package com.hbm.port.client.tesr;

import com.hbm.port.api.energy.IEnergyConnector;
import com.hbm.port.machine.keyforgemisc.RtgEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderRTG}: the Gen body plus a Connector stub toward every side the
 * original's {@code Library.canConnect} accepted. The port has no TilePort scan for the
 * client; a side counts as connected when the neighbour block entity is an energy connector
 * accepting this side, which covers RTG-to-RTG links and approves the same stubs in the
 * common cases but not pipes/fluid-only neighbours.
 */
final class RtgRenderer extends TesrRenderer<RtgEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/rtg.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/rtg.png");

    @Override
    public void render(RtgEntity tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var level = tile.getLevel();
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        rotY(pose, 180);

        part(MESH, "Gen", pose, buffers, TEX, light, overlay);

        if (level != null) {
            for (Direction dir : new Direction[]{Direction.EAST, Direction.WEST, Direction.NORTH, Direction.SOUTH}) {
                var neighbor = level.getBlockEntity(tile.getBlockPos().relative(dir));
                if (!(neighbor instanceof IEnergyConnector connector) || !connector.canConnect(dir.getOpposite())) continue;
                pose.pushPose();
                rotY(pose, switch (dir) {
                    case WEST -> 180;
                    case NORTH -> 90;
                    case SOUTH -> -90;
                    default -> 0;
                });
                part(MESH, "Connector", pose, buffers, TEX, light, overlay);
                pose.popPose();
            }
        }

        pose.popPose();
    }
}
