package com.hbm.port.block.ladders;

import com.hbm.port.HbmPort;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class LootPileRenderer implements BlockEntityRenderer<LootPile> {
    private final ItemRenderer renderer;

    private LootPileRenderer(ItemRenderer renderer) { this.renderer = renderer; }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(LaddersRegistration.PILE.get(), context -> new LootPileRenderer(context.getItemRenderer()));
    }

    @Override
    public void render(LootPile pile, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        for (LootPile.Entry entry : pile.items()) {
            pose.pushPose();
            pose.translate(entry.x() + 0.25, entry.y(), entry.z() + 0.25);
            pose.scale(0.5F, 0.5F, 0.5F);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.translate(0.5, 0.5, -0.03125);
            // The original drew the pile as dropped items. Plain sprites keep the flat NONE pose, but
            // items with a custom renderer (guns, missiles) only apply their size in the ground pose;
            // with NONE they were drawn at raw model scale, several blocks long.
            boolean custom = renderer.getModel(entry.stack(), pile.getLevel(), null, 0).isCustomRenderer();
            renderer.renderStatic(entry.stack(), custom ? ItemDisplayContext.GROUND : ItemDisplayContext.NONE,
                    light, overlay, pose, buffers, pile.getLevel(), 0);
            pose.popPose();
        }
    }
}
