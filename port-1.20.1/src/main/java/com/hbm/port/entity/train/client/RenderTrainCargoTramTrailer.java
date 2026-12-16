package com.hbm.port.entity.train.client;

import com.hbm.port.HbmPort;
import com.hbm.port.block.crate.CrateRegistration;
import com.hbm.port.entity.train.TrainCargoTramTrailer;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Port of {@code RenderTrainCargoTramTrailer}: {@code tram_trailer.obj} with
 * {@code tram_trailer.png}, plus the original frame-rendered crate stacks whose
 * count (1..9) and positions follow the occupied-slot tiers of the original.
 */
public class RenderTrainCargoTramTrailer extends TrainRenderer<TrainCargoTramTrailer> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(HbmPort.MOD_ID, "textures/models/trains/tram_trailer.png");

    private static final List<double[][]> TIERS = List.of(
            new double[][] {{0.0D, 0.375D, 0.0D}},
            new double[][] {{0.1D, 0.375D, 0.25D}, {-0.1D, 0.375D, -0.25D}},
            new double[][] {{0.1D, 0.375D, 0.0D}, {-0.1D, 0.375D, 0.375D}, {-0.1D, 0.375D, -0.375D}},
            new double[][] {{0.2D, 0.375D, 0.3D}, {0.2D, 0.375D, -0.2D}, {-0.2D, 0.375D, 0.2D}, {-0.2D, 0.375D, -0.3D}},
            new double[][] {{0.2D, 0.375D, 0.6D}, {0.2D, 0.375D, 0.0D}, {0.2D, 0.375D, -0.5D},
                    {-0.2D, 0.375D, 0.0D}, {-0.2D, 0.375D, -0.3D}},
            new double[][] {{0.2D, 0.375D, 0.6D}, {0.2D, 0.375D, 0.0D}, {0.2D, 0.375D, -0.5D},
                    {0.2D, 0.375D, 0.5D}, {-0.2D, 0.375D, -0.2D}, {-0.2D, 0.375D, -0.6D}},
            new double[][] {{0.2D, 0.375D, 0.4D}, {0.2D, 0.375D, 0.0D}, {0.2D, 0.375D, -0.4D},
                    {-0.2D, 0.375D, 0.3D}, {-0.2D, 0.375D, -0.1D}, {-0.2D, 0.375D, -0.5D},
                    {0.0D, 0.6875D, -0.25D}},
            new double[][] {{0.2D, 0.375D, 0.4D}, {0.2D, 0.375D, 0.0D}, {0.2D, 0.375D, -0.4D},
                    {-0.2D, 0.375D, 0.3D}, {-0.2D, 0.375D, -0.1D}, {-0.2D, 0.375D, -0.5D},
                    {0.0D, 0.6875D, -0.25D}, {0.0D, 0.6875D, 0.15D}},
            new double[][] {{0.2D, 0.375D, 0.4D}, {0.2D, 0.375D, 0.0D}, {0.2D, 0.375D, -0.4D},
                    {-0.2D, 0.375D, 0.3D}, {-0.2D, 0.375D, -0.1D}, {-0.2D, 0.375D, -0.5D},
                    {0.0D, 0.6875D, -0.25D}, {0.0D, 0.6875D, 0.15D}, {-0.1D, 0.375D, 0.8D}});

    public RenderTrainCargoTramTrailer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override protected String meshFile() { return "vehicles/tram_trailer"; }
    @Override protected ResourceLocation texture() { return TEXTURE; }

    @Override
    protected void afterDraw(TrainCargoTramTrailer entity, PoseStack poses, MultiBufferSource buffers, int light) {
        int slots = entity.occupiedSlots();
        if (slots <= 0) return;
        int tier = Math.min(TIERS.size() - 1, (slots - 1) / 5);
        ItemStack crate = new ItemStack(CrateRegistration.CRATE.get());
        poses.pushPose();
        poses.scale(2.0F, 2.0F, 2.0F);
        for (double[] pos : TIERS.get(tier)) {
            poses.pushPose();
            poses.translate(pos[0], pos[1], pos[2]);
            Minecraft.getInstance().getItemRenderer().renderStatic(crate.copy(),
                    ItemDisplayContext.FIXED, light, 0, poses, buffers, entity.level(), 0);
            poses.popPose();
        }
        poses.popPose();
    }
}
