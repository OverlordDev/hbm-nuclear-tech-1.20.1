package com.hbm.port.client.tesr;

import com.hbm.port.HbmPort;
import com.hbm.port.missile.LaunchPadLargeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Port of {@code com.hbm.render.tileentity.RenderLaunchPadLarge}: the pad base, the per-missile
 * erector assembly (pad, rope, pivot and erector with the animated angle and lift) and the
 * carried missile rendered as its item model. The static "Pad only" entry in
 * {@link StaticMachineRenderers} is replaced by this dynamic renderer.
 */
public final class LaunchPadLargeRenderer implements BlockEntityRenderer<LaunchPadLargeEntity> {
    private static final String MODEL = "models/weapons/launch_pad_erector.obj";
    private static final String FOLDER = "textures/models/launchpad/";
    private static TesrObjMesh mesh;

    /** MissileFormFactor order: ABM, MICRO, V2, STRONG, HUGE, ATLAS, OTHER. */
    private static final String[] PAD = {"ABM_Pad", "Micro_Pad", "V2_Pad", "Strong_Pad", "Huge_Pad", "Atlas_Pad", "ABM_Pad"};
    private static final String[] ERECTOR = {"ABM_Erector", "Micro_Erector", "V2_Erector", "Strong_Erector", "Huge_Erector", "Atlas_Erector", "ABM_Erector"};
    private static final String[] PIVOT = {"ABM_Pivot", "Micro_Pivot", "V2_Pivot", "Strong_Pivot", "Huge_Pivot", "Atlas_Pivot", "ABM_Pivot"};
    private static final String[] ROPE = {"ABM_Rope", "Micro_Rope", "V2_Rope", "Strong_Rope", "Huge_Rope", "Atlas_Rope", "ABM_Rope"};
    private static final String[] TEXTURE = {"erector_abm", "erector_micro", "erector_v2", "erector_strong", "erector_huge", "erector_atlas", "erector_abm"};
    private static final double[] OFFSET_Y = {1.25D, 1.25D, 1.25D, 1.5D, 1.5D, 1.5D, 1.25D};
    private static final double[] OFFSET_Z = {1.5D, 1.5D, 1.75D, 3D, 3D, 4D, 1.5D};

    public LaunchPadLargeRenderer(BlockEntityRendererProvider.Context context) { }

    @Override
    public void render(LaunchPadLargeEntity pad, float partial, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        if (mesh == null) mesh = TesrObjMesh.get(MODEL);
        BlockState state = pad.getBlockState();

        pose.pushPose();
        pose.translate(0.5D, 0D, 0.5D);
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            int degrees = switch (state.getValue(BlockStateProperties.HORIZONTAL_FACING)) {
                case NORTH -> 90;
                case SOUTH -> 270;
                case WEST -> 180;
                default -> 0;
            };
            pose.mulPose(Axis.YP.rotationDegrees(degrees));
        }

        draw("Pad", "pad", pose, buffers, light, overlay);

        int formFactor = pad.formFactor;
        if (formFactor >= 0 && formFactor < PAD.length) {
            String texture = TEXTURE[formFactor];

            draw(PAD[formFactor], texture, pose, buffers, light, overlay);
            if (pad.erected) draw(ROPE[formFactor], texture, pose, buffers, light, overlay);

            pose.pushPose();
            pose.translate(0D, OFFSET_Y[formFactor], -OFFSET_Z[formFactor]);
            pose.mulPose(Axis.XP.rotationDegrees(-pad.erector));
            pose.translate(0D, -OFFSET_Y[formFactor], OFFSET_Z[formFactor]);
            draw(PIVOT[formFactor], texture, pose, buffers, light, overlay);
            pose.translate(0D, pad.lift, 0D);
            draw(ERECTOR[formFactor], texture, pose, buffers, light, overlay);

            ItemStack missile = pad.getItem(LaunchPadLargeEntity.SLOT_MISSILE);
            if (!missile.isEmpty() && (pad.erected || pad.readyToLoad)) {
                pose.pushPose();
                pose.translate(0D, 2D, 0D);
                Minecraft.getInstance().getItemRenderer().renderStatic(missile,
                        ItemDisplayContext.FIXED, light, overlay, pose, buffers, pad.getLevel(), 0);
                pose.popPose();
            }
            pose.popPose();
        }
        pose.popPose();
    }

    private static void draw(String part, String texture, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        var out = buffers.getBuffer(RenderType.entityCutoutNoCull(
                ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, FOLDER + texture + ".png")));
        mesh.draw(part, pose.last(), out, light, overlay, -1);
    }
}
