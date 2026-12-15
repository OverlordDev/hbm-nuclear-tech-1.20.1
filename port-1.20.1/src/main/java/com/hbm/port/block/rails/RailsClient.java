package com.hbm.port.block.rails;

import com.hbm.port.HbmPort;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client renderer for the dummyable rails: the core (and every narrow straight cell) draws the
 * original OBJ with the original renderWorld rotation/translation rules, and the items use the
 * original renderInventory transforms through a BEWLR.
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RailsClient {
    private RailsClient() { }

    @SubscribeEvent
    public static void reload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) resources -> RailMesh.reload());
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(RailsRegistration.RAIL_CORE.get(), RailsClient::createRenderer);
    }

    private static BlockEntityRenderer<RailCoreBlockEntity> createRenderer(BlockEntityRendererProvider.Context context) {
        return (be, partial, pose, buffers, light, overlay) -> renderCore(be, pose, buffers, light, overlay);
    }

    private static void renderCore(RailCoreBlockEntity be, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = be.getBlockState();
        if (!(state.getBlock() instanceof RailDummyBlock block)) return;
        RailVisual visual = block.visual();
        boolean part = state.getValue(RailDummyBlock.PART);
        if (part && !visual.rendersParts) return;
        Direction facing = state.getValue(RailDummyBlock.FACING);
        pose.pushPose();
        pose.translate(0.5D, 0.0D, 0.5D);
        if (visual.shift) {
            switch (facing) {
                case NORTH -> pose.translate(0.5D, 0.0D, 0.0D);
                case SOUTH -> pose.translate(-0.5D, 0.0D, 0.0D);
                case WEST -> pose.translate(0.0D, 0.0D, -0.5D);
                case EAST -> pose.translate(0.0D, 0.0D, 0.5D);
                default -> { }
            }
        }
        float rotation = worldRotation(visual, facing);
        if (rotation != 0.0F) pose.mulPose(Axis.YP.rotationDegrees(rotation));
        if (visual.isSwitch()) {
            draw(visual, "Rail", visual.texture, pose, buffers, light, overlay);
            draw(visual, be.isSwitched ? "SignTurn" : "SignStraight", visual.signTexture, pose, buffers, light, overlay);
        } else {
            draw(visual, null, visual.texture, pose, buffers, light, overlay);
        }
        pose.popPose();
    }

    private static float worldRotation(RailVisual visual, Direction facing) {
        if (visual == RailVisual.NARROW_CURVE) {
            return switch (facing) {
                case NORTH -> 90.0F;
                case SOUTH -> 270.0F;
                case WEST -> 180.0F;
                default -> 0.0F;
            };
        }
        if (visual == RailVisual.NARROW_STRAIGHT) {
            return facing == Direction.NORTH || facing == Direction.SOUTH ? 90.0F : 0.0F;
        }
        return switch (facing) {
            case NORTH -> 180.0F;
            case WEST -> 270.0F;
            case EAST -> 90.0F;
            default -> 0.0F;
        };
    }

    private static void draw(RailVisual visual, String part, String texture, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        ResourceLocation tex = ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "textures/" + texture + ".png");
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(tex));
        RailMesh.get(visual.mesh).draw(part, pose.last(), buffer, light, overlay);
    }

    private static final IClientItemExtensions ITEMS = new IClientItemExtensions() {
        private BlockEntityWithoutLevelRenderer renderer;

        @Override
        public BlockEntityWithoutLevelRenderer getCustomRenderer() {
            Minecraft client = Minecraft.getInstance();
            if (renderer == null) {
                renderer = new BlockEntityWithoutLevelRenderer(client.getBlockEntityRenderDispatcher(), client.getEntityModels()) {
                    @Override
                    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                            MultiBufferSource buffers, int light, int overlay) {
                        if (!(stack.getItem() instanceof BlockItem item) || !(item.getBlock() instanceof RailDummyBlock block)) return;
                        RailVisual visual = block.visual();
                        pose.pushPose();
                        pose.translate(0.5D, 0.5D, 0.5D);
                        inventoryTransform(visual, pose);
                        if (visual.isSwitch()) draw(visual, "Rail", visual.texture, pose, buffers, light, overlay);
                        else draw(visual, null, visual.texture, pose, buffers, light, overlay);
                        pose.popPose();
                    }
                };
            }
            return renderer;
        }
    };

    /** Original {@code renderInventory} GL transforms, in the original call order. */
    private static void inventoryTransform(RailVisual visual, PoseStack pose) {
        switch (visual) {
            case STRAIGHT, RAMP, BUFFER -> {
                pose.translate(0.0D, -0.0625D, 0.0D);
                pose.mulPose(Axis.YP.rotationDegrees(90.0F));
                pose.scale(0.3F, 0.3F, 0.3F);
            }
            case STRAIGHT_SHORT -> {
                pose.translate(0.0D, -0.0625D, 0.0D);
                pose.mulPose(Axis.YP.rotationDegrees(90.0F));
                pose.scale(0.7F, 0.7F, 0.7F);
            }
            case CURVE -> curveTransform(pose, 0.3F, 2.0F);
            case CURVE_WIDE7 -> curveTransform(pose, 0.225F, 3.0F);
            case CURVE_WIDE9 -> curveTransform(pose, 0.175F, 4.0F);
            case SWITCH -> {
                pose.translate(0.0D, -0.0625D, -0.1875D);
                pose.mulPose(Axis.YP.rotationDegrees(90.0F));
                pose.scale(0.1F, 0.1F, 0.1F);
            }
            case SWITCH_FLIPPED -> {
                pose.translate(0.0D, -0.0625D, 0.0D);
                pose.mulPose(Axis.YP.rotationDegrees(90.0F));
                pose.scale(0.1F, 0.1F, 0.1F);
            }
            case NARROW_STRAIGHT -> pose.translate(0.0D, -0.0625D, 0.0D);
            case NARROW_CURVE -> {
                pose.scale(0.2F, 0.2F, 0.2F);
                pose.translate(2.5D, -0.0625D, -1.5D);
            }
        }
    }

    private static void curveTransform(PoseStack pose, float scale, float offset) {
        pose.scale(scale, scale, scale);
        pose.mulPose(Axis.YP.rotationDegrees(45.0F));
        pose.mulPose(Axis.XP.rotationDegrees(60.0F));
        pose.translate(offset, 0.0D, offset);
    }

    static IClientItemExtensions items() {
        return ITEMS;
    }
}
