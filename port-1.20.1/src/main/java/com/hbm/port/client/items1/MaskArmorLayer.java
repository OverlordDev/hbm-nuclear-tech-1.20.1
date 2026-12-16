package com.hbm.port.client.items1;

import com.hbm.port.HbmPort;
import com.hbm.port.material.armor.mask.GasMaskFilters;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Worn-mask layer replacing {@code ArmorGasMask.getArmorModel}: {@code gas_mask} wears
 * {@code ModelGasMask} at 1.15 scale, the three M65 masks wear {@code ModelM65} at
 * 18/16 * 1.01 with the filter shapes only when a filter is fitted. The vanilla armor
 * layer still draws underneath (the originals replaced it); the mask textures supplied
 * here are the byte-identical originals.
 */
public final class MaskArmorLayer extends RenderLayer<LivingEntity, HumanoidModel<LivingEntity>> {
    private final LivingEntityRenderer<LivingEntity, HumanoidModel<LivingEntity>> parent;
    private MaskModels.MaskModel gasModel;
    private MaskModels.MaskModel m65Model;

    public MaskArmorLayer(LivingEntityRenderer<LivingEntity, HumanoidModel<LivingEntity>> renderer) {
        super(renderer);
        this.parent = renderer;
    }

    private static ResourceLocation tex(String path) {
        return ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, path);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity entity,
            float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
            float netHeadYaw, float headPitch) {
        ItemStack head = entity.getItemBySlot(EquipmentSlot.HEAD);
        if (head.isEmpty()) return;
        var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(head.getItem());
        if (id == null) return;
        MaskModels.MaskModel model;
        ResourceLocation texture;
        float scale;
        boolean withFilter = false;
        switch (id.getPath()) {
            case "gas_mask" -> {
                if (this.gasModel == null) {
                    this.gasModel = new MaskModels.MaskModel(
                            Minecraft.getInstance().getEntityModels().bakeLayer(ClientItems1Client.GAS_MASK_LAYER));
                }
                model = this.gasModel;
                texture = tex("textures/models/GasMask.png");
                scale = 1.15F;
            }
            case "gas_mask_m65", "gas_mask_mono", "gas_mask_olde" -> {
                if (this.m65Model == null) {
                    this.m65Model = new MaskModels.MaskModel(
                            Minecraft.getInstance().getEntityModels().bakeLayer(ClientItems1Client.M65_LAYER));
                }
                model = this.m65Model;
                texture = switch (id.getPath()) {
                    case "gas_mask_mono" -> tex("textures/models/ModelM65Mono.png");
                    case "gas_mask_olde" -> tex("textures/armor/mask_olde.png");
                    default -> tex("textures/models/ModelM65.png");
                };
                scale = 18F / 16F * 1.01F;
                withFilter = GasMaskFilters.get(head) != null;
            }
            default -> { return; }
        }
        model.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);
        this.parent.getModel().copyPropertiesTo(model);
        var buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        model.renderMask(pose, buffer, light, OverlayTexture.NO_OVERLAY, scale, withFilter);
    }
}
