package com.hbm.port.block.pneumatic;

import com.hbm.port.HbmPort;
import com.hbm.port.block.pneumatic.PneumaticRegistration.Kind;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PneumaticClient implements BlockEntityRenderer<PneumaticEntity> {
    private static ResourceLocation model(String part) { return ResourceLocation.fromNamespaceAndPath("hbm", "block/pneumatic_tube_" + part); }

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(PneumaticRegistration.MENU.get(), PneumaticScreen::new));
    }
    @SubscribeEvent public static void models(ModelEvent.RegisterAdditional event) {
        for (String part : List.of("core", "arm", "straight", "in", "out", "connector", "paintable",
                "paintable_overlay", "paintable_overlay_in", "paintable_overlay_out")) event.register(model(part));
    }
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(PneumaticRegistration.ENTITY.get(), ctx -> new PneumaticClient());
    }

    @Override public void render(PneumaticEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!be.kind.tube() || be.getLevel() == null) return;
        Minecraft client = Minecraft.getInstance();
        if (be.kind == Kind.PAINT) {
            if (be.paint != null) client.getBlockRenderer().renderSingleBlock(be.paint, pose, buffers, light, overlay);
            else draw(be, "paintable", Direction.UP, pose, buffers, light, overlay);
            if (!be.hidden) for (Direction dir : Direction.values()) {
                String suffix = dir == be.output ? "_in" : dir == be.input ? "_out" : "";
                draw(be, "paintable_overlay" + suffix, dir, pose, buffers, light, overlay);
            }
            return;
        }
        EnumSet<Direction> arms = EnumSet.noneOf(Direction.class);
        for (Direction dir : Direction.values()) {
            if (PneumaticBlock.Tube.connects(be.getLevel(), be.getBlockPos(), dir, be)) arms.add(dir);
        }
        if (be.input == null && be.output == null && arms.size() == 2 && arms.contains(arms.iterator().next().getOpposite())) {
            draw(be, "straight", arms.iterator().next(), pose, buffers, light, overlay);
            return;
        }
        draw(be, "core", Direction.UP, pose, buffers, light, overlay);
        for (Direction dir : Direction.values()) {
            if (!arms.contains(dir) && dir != be.input && dir != be.output) continue;
            draw(be, "arm", dir, pose, buffers, light, overlay);
            String part = dir == be.input ? "in" : dir == be.output ? "out" : "connector";
            if (dir == be.input || dir == be.output || !(be.getLevel().getBlockEntity(be.getBlockPos().relative(dir)) instanceof PneumaticEntity)
                    && be.input != null && be.getLevel().getBlockEntity(be.getBlockPos().relative(dir)) instanceof com.hbm.port.api.fluid.IFluidConnector) {
                draw(be, part, dir, pose, buffers, light, overlay);
            }
        }
    }

    private void draw(PneumaticEntity be, String part, Direction dir, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft client = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(dir.getRotation());
        if (part.startsWith("paintable_overlay")) pose.translate(0, 0.0001, 0);
        pose.translate(-0.5, -0.5, -0.5);
        client.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(RenderType.cutout()),
                be.getBlockState(), client.getModelManager().getModel(model(part)), 1, 1, 1, light, overlay);
        pose.popPose();
    }
}
