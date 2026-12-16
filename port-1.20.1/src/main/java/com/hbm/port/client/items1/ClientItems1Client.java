package com.hbm.port.client.items1;

import com.hbm.port.HbmPort;
import com.hbm.port.block.final1.ObjTesterBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Client registration for the clientitems1 slice, following the {@code MobClient}
 * pattern: a {@code Dist.CLIENT} mod-bus subscriber for the B92/mask layer definitions,
 * the ObjTester block-entity renderer, the worn-mask player layer and the helmet blur
 * overlay. Self-subscribing, so no {@code HbmPort} merge call is required for this
 * isolated worktree (see {@code merge/clientitems1/NOTES.md}).
 */
@Mod.EventBusSubscriber(modid = HbmPort.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class ClientItems1Client {
    public static final ModelLayerLocation B92_LAYER =
            new ModelLayerLocation(new ResourceLocation(HbmPort.MOD_ID, "b92_gun"), "main");
    public static final ModelLayerLocation GAS_MASK_LAYER =
            new ModelLayerLocation(new ResourceLocation(HbmPort.MOD_ID, "gas_mask"), "main");
    public static final ModelLayerLocation M65_LAYER =
            new ModelLayerLocation(new ResourceLocation(HbmPort.MOD_ID, "m65_mask"), "main");

    private ClientItems1Client() { }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(B92_LAYER, B92Model::createLayer);
        event.registerLayerDefinition(GAS_MASK_LAYER, MaskModels::gasMaskLayer);
        event.registerLayerDefinition(M65_LAYER, MaskModels::m65Layer);
    }

    @SuppressWarnings("unchecked")
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        var type = ForgeRegistries.BLOCK_ENTITY_TYPES.getValue(
                new ResourceLocation(HbmPort.MOD_ID, "obj_tester"));
        if (type != null) {
            event.registerBlockEntityRenderer(
                    (net.minecraft.world.level.block.entity.BlockEntityType<ObjTesterBlockEntity>) type,
                    ObjTesterRenderer::new);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            var renderer = (LivingEntityRenderer) event.<LivingEntityRenderer<net.minecraft.world.entity.player.Player,
                            HumanoidModel<net.minecraft.world.entity.player.Player>>>getSkin(skin);
            renderer.addLayer(new MaskArmorLayer(
                    (LivingEntityRenderer<LivingEntity, HumanoidModel<LivingEntity>>) renderer));
        }
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("hbm_mask_blur",
                (IGuiOverlay) (gui, graphics, partialTick, width, height) -> renderBlur(graphics, width, height));
    }

    private static void renderBlur(net.minecraft.client.gui.GuiGraphics graphics, int guiWidth, int guiHeight) {
        var player = Minecraft.getInstance().player;
        if (player == null) return;
        ItemStack head = player.getInventory().armor.get(3);
        if (head.isEmpty()) return;
        var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(head.getItem());
        if (id == null) return;
        ResourceLocation texture = switch (id.getPath()) {
            case "gas_mask" -> blur("overlay_gasmask_", head);
            case "gas_mask_m65", "hazmat_helmet_red", "hazmat_helmet_grey" -> blur("overlay_goggles_", head);
            case "hazmat_helmet", "hazmat_paa_helmet" ->
                    new ResourceLocation(HbmPort.MOD_ID, "textures/misc/overlay_hazmat.png");
            case "asbestos_helmet" ->
                    new ResourceLocation(HbmPort.MOD_ID, "textures/misc/overlay_asbestos.png");
            default -> null;
        };
        if (texture == null) return;
        graphics.blit(texture, 0, 0, guiWidth, guiHeight, 0F, 0F, 256, 256, 256, 256);
    }

    private static ResourceLocation blur(String prefix, ItemStack stack) {
        int max = stack.getMaxDamage();
        int index = max <= 0 ? 0 : Math.min(5, (int) ((double) stack.getDamageValue() / (double) max * 6D));
        return new ResourceLocation(HbmPort.MOD_ID, "textures/misc/" + prefix + index + ".png");
    }
}
