package com.hbm.port.energy.wiring2;

import com.hbm.port.HbmPort;
import com.hbm.port.energy.wiring.WireRenderer;
import com.hbm.port.energy.wiring.WiringOverlay;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.EnumSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class Wiring2Client implements BlockEntityRenderer<Pylon.Entity> {
    private final WireRenderer wires = new WireRenderer();

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(Wiring2Registration.BOX.get().asItem(),
                ResourceLocation.fromNamespaceAndPath("hbm", "box_size"), (stack, world, owner, seed) -> {
                    var tag = stack.getTagElement("BlockStateTag");
                    return tag == null ? 0 : BranchCable.SIZE.getValue(tag.getString("size")).orElse(0) / 4F;
                }));
    }

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(Wiring2Registration.PYLON.get(), ctx -> new Wiring2Client());
        event.registerBlockEntityRenderer(Wiring2Registration.CABLE.get(), ctx -> Wiring2Client::cable);
    }

    @Override public boolean shouldRenderOffScreen(Pylon.Entity entity) { return true; }
    @Override public int getViewDistance() { return wires.getViewDistance(); }
    @Override public void render(Pylon.Entity e, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = e.getBlockState();
        boolean large = state.is(Wiring2Registration.LARGE.get());
        int angle = switch (state.getValue(BlockStateProperties.FACING)) {
            case NORTH -> large ? 90 : 180;
            case WEST -> large ? 135 : 270;
            case EAST -> large ? 45 : 90;
            default -> 0;
        };
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(angle));
        draw(state, pose, buffers, light, overlay);
        pose.popPose();
        wires.render(e, partial, pose, buffers, light, overlay);
    }

    private static void draw(BlockState state, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var dispatcher = Minecraft.getInstance().getBlockRenderer();
        dispatcher.getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.cutout()), state,
                dispatcher.getBlockModel(state), 1, 1, 1, light, overlay);
    }

    private static void cable(DistributionEntity e, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = e.getBlockState();
        if (e instanceof DistributionEntity.Gauge) return;
        if (state.is(Wiring2Registration.PAINT.get()) || state.is(Wiring2Registration.COATED.get())) {
            light = com.hbm.port.client.tesr.OccludedLight.around(e, light);
        }
        Surface surface = new Surface(pose.last(), buffers, light, overlay);
        if (state.is(Wiring2Registration.PAINT.get())) {
            draw(e.paint == null ? state : e.paint.defaultBlockState(), pose, buffers, light, overlay);
            if (e.paint != null && !state.getValue(DistributionBlock.Paint.HIDDEN)) {
                for (Direction face : Direction.values()) surface.quad(face, FULL.inflate(0.000625), "red_cable_overlay", 0, 0, 1, 1);
            }
        } else if (state.is(Wiring2Registration.COATED.get())) {
            for (Direction face : Direction.values()) surface.coated(e, face);
        } else {
            EnumSet<Direction> sides = BranchCable.connections(e.getLevel(), e.getBlockPos());
            boolean box = state.is(Wiring2Registration.BOX.get());
            if (box && sides.size() == 1) sides.add(sides.iterator().next().getOpposite());
            double inset = BranchCable.inset(state) / 16;
            AABB core = FULL.deflate(inset);
            for (Direction face : Direction.values()) {
                if (!sides.contains(face)) surface.branch(face, core, box, sides, state, false);
                else {
                    Vec3 normal = Vec3.atLowerCornerOf(face.getNormal());
                    AABB arm = core.move(normal.scale(1 - 2 * inset)).expandTowards(normal.scale(inset)).intersect(FULL);
                    for (Direction side : Direction.values()) {
                        if (side != face.getOpposite()) surface.branch(side, arm, box, sides, state, side != face);
                    }
                }
            }
        }
    }

    private static final AABB FULL = new AABB(0, 0, 0, 1, 1, 1);
    private static Direction right(Direction face) { return face.getAxis().isVertical() ? Direction.EAST : face.getCounterClockWise(); }
    private static Direction down(Direction face) { return face.getAxis().isVertical() ? Direction.SOUTH : Direction.DOWN; }

    private record Surface(PoseStack.Pose pose, MultiBufferSource buffers, int light, int overlay) {
        void branch(Direction face, AABB part, boolean box, EnumSet<Direction> sides, BlockState state, boolean arm) {
            if (!box) {
                quad(face, part, "red_cable_classic", arm ? 5 / 16f : 0, 0, 5 / 16f, 5 / 16f);
                return;
            }
            String name = "junction";
            if (sides.contains(face)) name = "end_" + state.getValue(BranchCable.SIZE);
            else if (sides.size() == 2) {
                if (sides.contains(face.getOpposite()) || sides.contains(sides.iterator().next().getOpposite())) name = "straight";
                else name = "curve_" + (sides.contains(down(face)) ? "b" : "t") + (sides.contains(right(face)) ? "r" : "l");
            }
            Direction.Axis u = right(face).getAxis(), v = down(face).getAxis();
            // The straight texture runs along its v axis. RenderBoxDuct turns it by 90 degrees (uvRotate*) on the faces of
            // a cable along x, where the face's u axis is the cable axis; without that the arms sampled the dark edge
            // columns of the texture and the cable looked broken at every joint.
            if (name.equals("straight") && sides.iterator().next().getAxis() == u) {
                quad(face, down(face), part, "boxduct_cable_" + name, start(part, down(face)), start(part, right(face)),
                        (float) (part.max(v) - part.min(v)), (float) (part.max(u) - part.min(u)), true);
                return;
            }
            quad(face, part, "boxduct_cable_" + name, start(part, right(face)), start(part, down(face)),
                    (float) (part.max(u) - part.min(u)), (float) (part.max(v) - part.min(v)));
        }

        private float start(AABB part, Direction dir) {
            return (float) (dir.getAxisDirection() == Direction.AxisDirection.POSITIVE ? part.min(dir.getAxis()) : 1 - part.max(dir.getAxis()));
        }

        void coated(DistributionEntity e, Direction face) {
            var pos = e.getBlockPos();
            var level = e.getLevel();
            var block = e.getBlockState().getBlock();
            if (level.getBlockState(pos.relative(face)).is(block)) return;
            for (int x = 0; x < 2; x++) for (int y = 0; y < 2; y++) {
                Direction dx = x == 1 ? right(face) : right(face).getOpposite();
                Direction bottom = face == Direction.DOWN ? Direction.NORTH : down(face);
                Direction dy = y == 1 ? bottom : bottom.getOpposite();
                boolean h = level.getBlockState(pos.relative(dx)).is(block);
                boolean v = level.getBlockState(pos.relative(dy)).is(block);
                boolean joined = h && v && level.getBlockState(pos.relative(dx).relative(dy)).is(block);
                Vec3 corner = Vec3.atLowerCornerOf(dx.getNormal()).add(Vec3.atLowerCornerOf(dy.getNormal()));
                AABB part = FULL.move(corner.scale(0.5)).intersect(FULL);
                if (!h && !v) quad(face, bottom, part, "red_wire_coated", x / 2f, y / 2f, 0.5f, 0.5f);
                else quad(face, bottom, part, "red_wire_coated_ct", x / 4f + (v && !joined ? 0.5f : 0),
                        y / 4f + (h && !joined ? 0.5f : 0), 0.25f, 0.25f);
            }
        }

        void quad(Direction face, AABB part, String texture, float u, float v, float w, float h) {
            quad(face, down(face), part, texture, u, v, w, h);
        }

        void quad(Direction face, Direction bottom, AABB part, String texture, float u, float v, float w, float h) {
            quad(face, bottom, part, texture, u, v, w, h, false);
        }

        void quad(Direction face, Direction bottom, AABB part, String texture, float u, float v, float w, float h, boolean swap) {
            var out = buffers.getBuffer(RenderType.entityCutoutNoCull(ResourceLocation.fromNamespaceAndPath("hbm", "textures/block/" + texture + ".png")));
            var normal = face.getNormal();
            for (int i = 0; i < 4; i++) {
                boolean r = i >= 2, b = i == 1 || i == 2;
                var offset = normal.relative(right(face), r ? 1 : -1).relative(bottom, b ? 1 : -1);
                out.vertex(pose.pose(), (float) (offset.getX() > 0 ? part.maxX : part.minX),
                        (float) (offset.getY() > 0 ? part.maxY : part.minY), (float) (offset.getZ() > 0 ? part.maxZ : part.minZ))
                        .color(-1).uv(swap ? (b ? u + w : u) : (r ? u + w : u), swap ? (r ? v + h : v) : (b ? v + h : v)).overlayCoords(overlay).uv2(light)
                        .normal(pose.normal(), normal.getX(), normal.getY(), normal.getZ()).endVertex();
            }
        }
    }

    @Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, value = Dist.CLIENT)
    public static final class GaugeOverlay {
        @SubscribeEvent public static void render(RenderGuiOverlayEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            if (!event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id()) || mc.level == null || mc.options.hideGui
                    || !(mc.hitResult instanceof BlockHitResult hit)
                    || !(mc.level.getBlockEntity(hit.getBlockPos()) instanceof DistributionEntity.Gauge gauge)) return;
            var g = event.getGuiGraphics();
            int x = g.guiWidth() / 2 + 10, y = g.guiHeight() / 2;
            var title = gauge.getBlockState().getBlock().getName();
            g.drawString(mc.font, title, x + 1, y - 9, 0x404000, false);
            g.drawString(mc.font, title, x, y - 10, 0xffff00, false);
            g.drawString(mc.font, WiringOverlay.number(gauge.deltaTick) + "HE/t", x, y, 0xffffff);
            g.drawString(mc.font, WiringOverlay.number(gauge.deltaLastSecond) + "HE/s", x, y + 10, 0xffffff);
        }
    }
}
