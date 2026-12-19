package com.hbm.port.client.ct;

import java.util.function.Function;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.model.geometry.IGeometryBakingContext;
import net.minecraftforge.client.model.geometry.IUnbakedGeometry;

/** Unbaked {@code hbm:ct} geometry: the base and connected-texture materials. */
public final class CTGeometry implements IUnbakedGeometry<CTGeometry> {
    private final Material base;
    private final Material connected;

    CTGeometry(Material base, Material connected) {
        this.base = base;
        this.connected = connected;
    }

    @Override
    public BakedModel bake(IGeometryBakingContext context, ModelBaker baker,
            Function<Material, TextureAtlasSprite> spriteGetter, ModelState modelState,
            net.minecraft.client.renderer.block.model.ItemOverrides overrides, ResourceLocation modelLocation) {
        return new CTModel(spriteGetter.apply(this.base), spriteGetter.apply(this.connected));
    }

    @Override
    public void resolveParents(Function<ResourceLocation, UnbakedModel> modelGetter, IGeometryBakingContext context) { }
}
