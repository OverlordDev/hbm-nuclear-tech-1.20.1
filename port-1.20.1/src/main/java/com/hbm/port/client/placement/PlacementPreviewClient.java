package com.hbm.port.client.placement;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.MinecraftForge;

/**
 * The placement outline of the original {@code BlockDummyable.drawPlacementHighlight}: holding a
 * machine, a pulsing wireframe of the whole footprint is drawn where it would go, green when it
 * fits and red when something is in the way. The vanilla block outline is hidden meanwhile.
 * Registered explicitly from {@code OverlayRegistration} (client dist only).
 */
public final class PlacementPreviewClient {
    private static boolean registered;

    private PlacementPreviewClient() { }

    public static synchronized void register() {
        if (registered) return;
        registered = true;
        MinecraftForge.EVENT_BUS.addListener(PlacementPreviewClient::onStage);
        MinecraftForge.EVENT_BUS.addListener(PlacementPreviewClient::onHighlight);
    }

    private record Active(Set<BlockPos> cells, boolean fits) { }

    private static Active active() {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (mc.level == null || player == null || player.isSpectator() || mc.screen != null) return null;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return null;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (!(stack.getItem() instanceof BlockItem item)) continue;
            if (!"hbm".equals(BuiltInRegistries.BLOCK.getKey(item.getBlock()).getNamespace())) return null;
            PlacementPreview.Footprint footprint = PlacementPreview.footprint(mc.level, player, hand, stack, item, hit);
            if (footprint == null || footprint.cells().size() < 2) return null;
            return new Active(footprint.cells(), PlacementPreview.fits(mc.level, footprint.cells(), stack, player, hand, item, hit));
        }
        return null;
    }

    private static void onHighlight(RenderHighlightEvent.Block event) {
        if (active() != null) event.setCanceled(true);
    }

    private static void onStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Active active = active();
        if (active == null) return;
        Minecraft mc = Minecraft.getInstance();
        Camera camera = event.getCamera();
        Vec3 cam = camera.getPosition();
        // The original pulse: a sine of the clock between 50% and 100% of the colour channel.
        double timer = (System.currentTimeMillis() % (long) (1000D * Math.PI)) / 250D;
        int level = (int) (255 * (Math.sin(timer) * 0.25 + 0.75));
        int r = active.fits() ? 0 : level, g = active.fits() ? level : 0;

        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        PoseStack stack = event.getPoseStack();
        stack.pushPose();
        stack.translate(-cam.x, -cam.y, -cam.z);
        PoseStack.Pose pose = stack.last();
        for (long[] seg : outline(active.cells())) {
            float x0 = seg[0], y0 = seg[1], z0 = seg[2], x1 = seg[3], y1 = seg[4], z1 = seg[5];
            float nx = x1 - x0, ny = y1 - y0, nz = z1 - z0;
            lines.vertex(pose.pose(), x0, y0, z0).color(r, g, 0, 255).normal(pose.normal(), nx, ny, nz).endVertex();
            lines.vertex(pose.pose(), x1, y1, z1).color(r, g, 0, 255).normal(pose.normal(), nx, ny, nz).endVertex();
        }
        stack.popPose();
        buffers.endBatch(RenderType.lines());
    }

    /**
     * The edges of the union of the cells: for every exposed face, each of its edges that has no
     * neighbouring cell in the face's own plane, exactly the rule of the original highlight. Each
     * segment is {x0, y0, z0, x1, y1, z1}, de-duplicated where two faces share an edge.
     */
    static java.util.List<long[]> outline(Set<BlockPos> cells) {
        java.util.List<long[]> out = new java.util.ArrayList<>();
        Set<java.util.List<Integer>> seen = new HashSet<>();
        for (BlockPos c : cells) {
            for (Direction face : Direction.values()) {
                if (cells.contains(c.relative(face))) continue;
                for (Direction edge : Direction.values()) {
                    if (edge.getAxis() == face.getAxis() || cells.contains(c.relative(edge))) continue;
                    // The edge lies on the face plane at the cell side toward `edge`, running along the third axis.
                    int[] a = {c.getX(), c.getY(), c.getZ()}, b = {c.getX(), c.getY(), c.getZ()};
                    int fa = face.getAxis().ordinal(), ea = edge.getAxis().ordinal();
                    int ta = 3 - fa - ea;
                    int fp = a[fa] + (face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0);
                    int ep = a[ea] + (edge.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0);
                    a[fa] = b[fa] = fp;
                    a[ea] = b[ea] = ep;
                    b[ta] = a[ta] + 1;
                    if (!seen.add(java.util.List.of(a[0], a[1], a[2], b[0], b[1], b[2]))) continue;
                    out.add(new long[] {a[0], a[1], a[2], b[0], b[1], b[2]});
                }
            }
        }
        return out;
    }
}
