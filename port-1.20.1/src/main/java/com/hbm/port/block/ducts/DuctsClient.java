package com.hbm.port.block.ducts;

import com.hbm.port.HbmPort;
import com.hbm.port.api.fluid.HbmFluid;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumSet;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
public final class DuctsClient {
    private static final AABB FULL = new AABB(0, 0, 0, 1, 1, 1);
    private static final String[] FINISH = {"silver", "copper", "white"};

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            for (var block : DuctsRegistration.BLOCKS.getEntries()) {
                if (!(block.get() instanceof DuctBlock.Box)) continue;
                ItemProperties.register(block.get().asItem(), ResourceLocation.fromNamespaceAndPath("hbm", "duct_variant"), (stack, level, owner, seed) -> {
                    var tag = stack.getTagElement("BlockStateTag");
                    return tag == null ? 0 : DuctBlock.Box.VARIANT.getValue(tag.getString("variant")).orElse(0) / 16F;
                });
            }
        });
    }

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(DuctsRegistration.ENTITY.get(), context -> DuctsClient::render);
    }

    private static void render(DuctEntity duct, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        var state = duct.getBlockState();
        if (state.getBlock() instanceof DuctBlock.Paint) light = com.hbm.port.client.tesr.OccludedLight.around(duct, light);
        Surface surface = new Surface(pose.last(), buffers, light, overlay);
        if (state.getBlock() instanceof DuctBlock.Paint) {
            var base = duct.paint == null ? state : duct.paint;
            var dispatcher = Minecraft.getInstance().getBlockRenderer();
            dispatcher.getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.cutout()), base,
                    dispatcher.getBlockModel(base), 1, 1, 1, light, overlay);
            boolean bare = duct.paint == null;
            if (bare ? duct.exhaust() : state.getValue(DuctBlock.Paint.HIDDEN)) return;
            for (Direction face : Direction.values()) surface.quad(face, FULL.inflate(0.000625),
                    "fluid_duct_paintable_" + (bare ? "color" : "overlay"), bare ? duct.getFluidType().getColor() : -1);
        } else if (state.getBlock() instanceof DuctBlock.Box box) {
            var sides = box.connections(duct.getLevel(), duct.getBlockPos());
            int meta = box.meta(state), size = meta / 3;
            String prefix = "boxduct_" + (duct.exhaust() ? "exhaust" : FINISH[meta % 3]) + "_";
            int tint = meta % 3 == 2 ? lighten(duct.getFluidType().getColor()) : -1;
            double inset = (2 + size) / 16D;
            AABB core = FULL.deflate(inset);
            boolean junction = sides.size() != 2;
            for (Direction face : Direction.values()) {
                if (junction) surface.quad(face, core.inflate(1 / 16D), prefix + "junction_" + size, tint);
                else if (!sides.contains(face)) surface.quad(face, core, prefix + texture(face, sides), tint);
                if (!sides.contains(face)) continue;
                Vec3 normal = Vec3.atLowerCornerOf(face.getNormal());
                AABB arm = core.move(normal.scale(1 - 2 * inset)).expandTowards(normal.scale(inset)).intersect(FULL);
                for (Direction side : Direction.values()) {
                    if (side == face.getOpposite()) continue;
                    String texture = side == face ? "end" : junction ? "straight" : texture(side, sides);
                    surface.quad(side, arm, prefix + texture, tint);
                }
            }
        }
    }

    private static int lighten(int color) {
        int result = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            int component = color >> shift & 255;
            result |= (component + (255 - component) / 4) << shift;
        }
        return result;
    }

    private static Direction right(Direction face) { return face.getAxis().isVertical() ? Direction.EAST : face.getCounterClockWise(); }
    private static Direction down(Direction face) { return face.getAxis().isVertical() ? Direction.SOUTH : Direction.DOWN; }

    private static String texture(Direction face, EnumSet<Direction> sides) {
        if (sides.contains(face)) return "end";
        if (sides.contains(face.getOpposite()) || sides.contains(sides.iterator().next().getOpposite())) return "straight";
        return "curve_" + (sides.contains(down(face)) ? "b" : "t") + (sides.contains(right(face)) ? "r" : "l");
    }

    private record Surface(PoseStack.Pose pose, MultiBufferSource buffers, int light, int overlay) {
        void quad(Direction face, AABB part, String texture, int color) {
            var out = buffers.getBuffer(RenderType.entityCutoutNoCull(ResourceLocation.fromNamespaceAndPath("hbm", "textures/block/" + texture + ".png")));
            var normal = face.getNormal();
            for (int i = 0; i < 4; i++) {
                boolean r = i >= 2, b = i == 1 || i == 2;
                var offset = normal.relative(right(face), r ? 1 : -1).relative(down(face), b ? 1 : -1);
                out.vertex(pose.pose(), (float) (offset.getX() > 0 ? part.maxX : part.minX),
                        (float) (offset.getY() > 0 ? part.maxY : part.minY), (float) (offset.getZ() > 0 ? part.maxZ : part.minZ))
                        .color(color | 0xff000000).uv(uv(part, right(face), r), uv(part, down(face), b)).overlayCoords(overlay).uv2(light)
                        .normal(pose.normal(), normal.getX(), normal.getY(), normal.getZ()).endVertex();
            }
        }

        private float uv(AABB part, Direction direction, boolean high) {
            boolean positive = direction.getAxisDirection() == Direction.AxisDirection.POSITIVE;
            double value = high == positive ? part.max(direction.getAxis()) : part.min(direction.getAxis());
            return (float) Math.max(0, Math.min(1, positive ? value : 1 - value));
        }
    }

    @Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, value = Dist.CLIENT)
    public static final class Overlay {
        @SubscribeEvent public static void draw(RenderGuiOverlayEvent.Post event) {
            Minecraft mc = Minecraft.getInstance();
            if (!event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id()) || mc.level == null || mc.options.hideGui
                    || !(mc.hitResult instanceof BlockHitResult hit) || !(mc.level.getBlockEntity(hit.getBlockPos()) instanceof DuctEntity duct)) return;
            var g = event.getGuiGraphics();
            int x = g.guiWidth() / 2 + 10, y = g.guiHeight() / 2;
            var title = duct.getBlockState().getBlock().getName();
            g.drawString(mc.font, title, x + 1, y - 9, 0x404000, false);
            g.drawString(mc.font, title, x, y - 10, 0xffff00, false);
            for (HbmFluid fluid : duct.exhaust() ? DuctEntity.SMOKES : new HbmFluid[] {duct.getFluidType()}) {
                g.drawString(mc.font, Component.translatableWithFallback(fluid.getUnlocalizedName(), fluid.getName()), x, y,
                        duct.exhaust() ? 0xffffff : fluid.getColor());
                y += 10;
            }
            if (duct.getBlockState().getBlock() instanceof DuctBlock.Gauge) {
                g.drawString(mc.font, String.format(Locale.US, "%,d mB/t", duct.deltaTick), x, y, 0xffffff);
                g.drawString(mc.font, String.format(Locale.US, "%,d mB/s", duct.deltaLastSecond), x, y + 10, 0xffffff);
            }
        }
    }
}
