package com.hbm.port.client.overlay;

import com.hbm.port.block.crate.DroneCrateEntity;
import com.hbm.port.block.drone.WaypointEntity;
import com.hbm.port.overlay.DroneLines;
import com.hbm.port.overlay.DroneLinkerHud;
import com.hbm.port.overlay.InformClientState;
import com.hbm.port.overlay.InformHud;
import com.hbm.port.overlay.LookOverlayFormat;
import com.hbm.port.overlay.LookOverlayProviders;
import com.hbm.port.overlay.OverlayData;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import org.joml.Vector3f;

/**
 * Client renderer for the look-overlay and inform HUD systems.
 *
 * <p>{@code printGeneric} port: title drawn twice (background colour offset by one pixel,
 * then title colour) at centre+8 / centre-10, lines drawn with shadow every 10 pixels,
 * each honouring the original {@code &[color&]} prefix. The inform panel replicates
 * {@code RenderInfoSystem} at its default position (top-left, 15/15) with the 0.25-grey
 * translucent backdrop and the alpha ramp. Registered explicitly from
 * {@code OverlayRegistration} (client dist only); there is deliberately no
 * {@code @Mod.EventBusSubscriber} here.</p>
 */
public final class LookOverlayClient {
    private static boolean registered;

    private LookOverlayClient() { }

    public static synchronized void register() {
        if (registered) return;
        registered = true;
        MinecraftForge.EVENT_BUS.addListener(LookOverlayClient::render);
    }

    public static void render(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.options.hideGui) return;
        GuiGraphics graphics = event.getGuiGraphics();
        long now = System.currentTimeMillis();

        refreshDroneLinker(mc);
        drawInform(graphics, mc, now);
        drawLookOverlay(graphics, mc);
    }

    /** The original client-side ItemDroneLinker.onUpdate, refreshed every frame. */
    private static void refreshDroneLinker(Minecraft mc) {
        ItemStack held = mc.player.getMainHandItem();
        String line = DroneLinkerHud.line(held);
        if (line != null) {
            InformClientState.push(Component.literal(line), InformHud.ID_DRONE, DroneLinkerHud.MILLIS,
                    System.currentTimeMillis());
        }
    }

    private static void drawInform(GuiGraphics graphics, Minecraft mc, long now) {
        List<InformClientState.Entry> entries = InformClientState.active(now);
        if (entries.isEmpty()) return;
        int longest = 0;
        for (var entry : entries) {
            longest = Math.max(longest, mc.font.width(entry.text()));
        }
        int pX = 15;
        int pZ = 15;
        int side = pX + 5 + longest;
        int height = entries.size() * 10 + pZ + 2;
        graphics.fill(pX - 5, pZ - 5, side, height, 0x40202020);
        int off = 0;
        for (var entry : entries) {
            int alpha = entry.alpha(now);
            int color = (alpha << 24) | (entry.color() & 0xffffff);
            graphics.drawString(mc.font, entry.text(), pX, pZ + off, color, false);
            off += 10;
        }
    }

    private static void drawLookOverlay(GuiGraphics graphics, Minecraft mc) {
        if (mc.hitResult instanceof BlockHitResult hit) {
            BlockPos pos = hit.getBlockPos();
            OverlayData data = LookOverlayProviders.dataFor(mc.level, pos, mc.player.getMainHandItem());
            if (data != null) drawGeneric(graphics, mc, data);
            drawDroneLine(mc, pos);
        } else if (mc.hitResult instanceof EntityHitResult hit) {
            OverlayData data = LookOverlayProviders.dataForEntity(hit.getEntity(), mc.level, hit.getEntity().blockPosition());
            if (data != null) drawGeneric(graphics, mc, data);
        }
    }

    /** The original printGeneric drawing, pixel for pixel where the API allows. */
    public static void drawGeneric(GuiGraphics graphics, Minecraft mc, OverlayData data) {
        int pX = graphics.guiWidth() / 2 + 8;
        int pZ = graphics.guiHeight() / 2;
        graphics.drawString(mc.font, data.title(), pX + 1, pZ - 9, data.backgroundColor() | 0xff000000, false);
        graphics.drawString(mc.font, data.title(), pX, pZ - 10, data.titleColor() | 0xff000000, false);
        try {
            for (String line : data.lines()) {
                var parsed = LookOverlayFormat.parseColorPrefix(line);
                graphics.drawString(mc.font, parsed.text(), pX, pZ, parsed.color() | 0xff000000, true);
                pZ += 10;
            }
        } catch (Exception ex) {
            graphics.drawString(mc.font, ex.getClass().getSimpleName(), pX, pZ + 10, 0xffff0000, true);
        }
    }

    /** Client particle line for drone waypoints (blue) and crates (cyan), every 2 ticks. */
    private static void drawDroneLine(Minecraft mc, BlockPos pos) {
        if (mc.level.getGameTime() % 2 != 0) return;
        DroneLines.Line line = null;
        boolean waypoint = false;
        var blockEntity = mc.level.getBlockEntity(pos);
        if (blockEntity instanceof WaypointEntity.Transport waypointEntity) {
            BlockPos next = waypointEntity.overlayNext();
            line = next == null ? null : DroneLines.waypointLine(waypointEntity.getPoint(),
                    next.getX(), next.getY(), next.getZ());
            waypoint = line != null;
        } else if (blockEntity instanceof DroneCrateEntity crate) {
            line = DroneLines.crateLine(crate.getPoint(), crate.nextX, crate.nextY, crate.nextZ);
        }
        if (line == null) return;
        if (waypoint) {
            // The original spawned one red dust puff at the offset point beside the line.
            mc.level.addParticle(new DustParticleOptions(new Vector3f(1, 0, 0), 1F),
                    line.from().x, line.from().y, line.from().z, 0, 0, 0);
        }
        Vec3 delta = line.delta();
        double length = delta.length();
        int steps = Math.max(2, (int) (length * 2));
        float r = (line.color() >> 16 & 255) / 255F;
        float g = (line.color() >> 8 & 255) / 255F;
        float b = (line.color() & 255) / 255F;
        var options = new DustParticleOptions(new Vector3f(r, g, b), 1F);
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            mc.level.addParticle(options,
                    line.from().x + delta.x * t, line.from().y + delta.y * t, line.from().z + delta.z * t, 0, 0, 0);
        }
    }
}
