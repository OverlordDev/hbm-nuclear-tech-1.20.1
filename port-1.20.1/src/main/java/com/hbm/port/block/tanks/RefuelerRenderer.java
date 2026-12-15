package com.hbm.port.block.tanks;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

final class RefuelerRenderer implements BlockEntityRenderer<RefuelerEntity> {
    // X/Z cross-section of the Fluid group in models/blocks/refueler.obj.
    private static final float[] X = {-.4375F, -.31875F, -.231819F, -.2F, -.231819F, -.31875F, -.4375F};
    private static final float[] Z = {-.095F, -.063181F, .02375F, .1425F, .26125F, .348181F, .38F};

    static void tick(Level level, BlockPos pos, BlockState state, RefuelerEntity station) {
        station.previousFill = station.displayedFill;
        double target = (double) station.tank.getFill() / station.tank.getMaxFill();
        station.displayedFill += (target - station.displayedFill) * (target > station.displayedFill || !station.operating ? .1F : .01F);
        if (!station.operating) return;
        Direction back = state.getValue(RefuelerBlock.FACING).getOpposite();
        Direction rot = back.getClockWise();
        RandomSource random = level.random;
        double x = pos.getX() + .5 + random.nextDouble() * .0625 + back.getStepX() * .5 + rot.getStepX() * .25;
        double z = pos.getZ() + .5 + random.nextDouble() * .0625 + back.getStepZ() * .5 + rot.getStepZ() * .25;
        Particle particle = Minecraft.getInstance().particleEngine.createParticle(ParticleTypes.CRIT, x, pos.getY() + .375, z,
                -back.getStepX() + random.nextGaussian() * .1, 0, -back.getStepZ() + random.nextGaussian() * .1);
        int color = station.tank.getTankType().getColor();
        if (particle != null) particle.setColor((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F, (color & 255) / 255F);
    }

    @Override public void render(RefuelerEntity station, float partial, PoseStack poses, MultiBufferSource buffers, int light, int overlay) {
        float fill = (float) Mth.lerp(partial, station.previousFill, station.displayedFill);
        float top = .821132F - (1 - fill) * .625F;
        int color = station.tank.getTankType().getColor() | 0xBF000000;
        poses.pushPose();
        poses.translate(.5, 0, .5);
        poses.mulPose(Axis.YP.rotationDegrees(270 - station.getBlockState().getValue(RefuelerBlock.FACING).toYRot()));
        Matrix4f matrix = poses.last().pose();
        VertexConsumer out = buffers.getBuffer(RenderType.lightning());
        for (int i = 1; i < X.length; i++) {
            point(out, matrix, i - 1, top, color);
            point(out, matrix, i, top, color);
            point(out, matrix, i, .125F, color);
            point(out, matrix, i - 1, .125F, color);
            if (i > 1) {
                point(out, matrix, 0, top, color);
                point(out, matrix, i, top, color);
                point(out, matrix, i - 1, top, color);
                point(out, matrix, 0, top, color);
            }
        }
        poses.popPose();
    }

    private static void point(VertexConsumer out, Matrix4f matrix, int i, float y, int color) {
        out.vertex(matrix, X[i], y, Z[i]).color(color).endVertex();
    }
}
