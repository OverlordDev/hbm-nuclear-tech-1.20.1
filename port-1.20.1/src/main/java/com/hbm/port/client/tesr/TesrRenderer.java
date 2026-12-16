package com.hbm.port.client.tesr;

import com.hbm.port.HbmPort;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Shared base of the clienttesr1 TESR ports. Facing tables transcribe the original
 * {@code BlockDummyable} metadata switches under the identification case 2 = NORTH,
 * 3 = SOUTH, 4 = WEST, 5 = EAST (the 1.7.10 {@code ForgeDirection} ordinals the dummyable
 * offset was built on); blocks without a {@code FACING} property keep the NORTH row, which
 * the per-renderer notes call out. Draws use {@code entityCutoutNoCull}, matching the
 * originals' disabled face culling for these models.
 */
abstract class TesrRenderer<T extends BlockEntity> implements BlockEntityRenderer<T> {
    protected static final int FULL = 15728640;

    /** Multiblock models stay visible when the chunk section holding the core is off screen. */
    @Override
    public boolean shouldRenderOffScreen(T entity) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    protected static ResourceLocation tex(String path) {
        return ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, path);
    }

    protected static Direction facing(BlockState state) {
        return state.hasProperty(BlockStateProperties.FACING)
                ? state.getValue(BlockStateProperties.FACING) : Direction.NORTH;
    }

    /** Applies the original switch's Y rotation for the block's facing (degrees, N/S/W/E rows). */
    protected static void faceY(PoseStack pose, Direction dir, int north, int south, int west, int east) {
        int deg = switch (dir) {
            case SOUTH -> south;
            case WEST -> west;
            case EAST -> east;
            default -> north;
        };
        if (deg != 0) pose.mulPose(Axis.YP.rotationDegrees(deg));
    }

    protected static void rotY(PoseStack pose, double degrees) {
        pose.mulPose(Axis.YP.rotationDegrees((float) degrees));
    }

    protected static void rotX(PoseStack pose, double degrees) {
        pose.mulPose(Axis.XP.rotationDegrees((float) degrees));
    }

    protected static void rotZ(PoseStack pose, double degrees) {
        pose.mulPose(Axis.ZP.rotationDegrees((float) degrees));
    }

    protected static double lerp(double prev, double cur, float partial) {
        return prev + (cur - prev) * partial;
    }

    /** {@code BobMathUtil.sps}: sin(pi/2 * cos(x)). */
    protected static double sps(double x) {
        return Math.sin(Math.PI / 2D * Math.cos(x));
    }

    /** Partial-tick corrected world time of the entity, for the originals' free-running clocks. */
    protected static <E extends BlockEntity> double time(E entity, float partial) {
        return entity.getLevel() == null ? partial : entity.getLevel().getGameTime() + partial;
    }

    protected static void part(TesrObjMesh mesh, String name, PoseStack pose, MultiBufferSource buffers,
                               ResourceLocation texture, int light, int overlay) {
        part(mesh, name, pose, buffers, texture, light, overlay, -1);
    }

    protected static void part(TesrObjMesh mesh, String name, PoseStack pose, MultiBufferSource buffers,
                               ResourceLocation texture, int light, int overlay, int color) {
        mesh.draw(name, pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, overlay, color);
    }

    protected static void all(TesrObjMesh mesh, PoseStack pose, MultiBufferSource buffers,
                              ResourceLocation texture, int light, int overlay) {
        mesh.drawAll(pose.last(), buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, overlay, -1);
    }

    /** The originals' "is a frame block placed above" test, used for Frame/Supports parts. */
    protected static <E extends BlockEntity> boolean blockAbove(E entity, int dy) {
        return entity.getLevel() != null
                && !entity.getLevel().getBlockState(entity.getBlockPos().above(dy)).is(Blocks.AIR);
    }
}
