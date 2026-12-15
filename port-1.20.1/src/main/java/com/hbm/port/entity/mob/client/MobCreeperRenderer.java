package com.hbm.port.entity.mob.client;

import net.minecraft.client.renderer.entity.CreeperRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Creeper;

/**
 * Port of {@code com.hbm.render.entity.mob.RenderCreeperUniversal} restricted to its texture
 * parameter: the vanilla creeper renderer (swell scale and powered flash included) with the
 * variant skin.
 *
 * <p>Original texture/overlay pairs (ClientProxy): nuclear {@code creeper.png} +
 * {@code creeper_armor.png} with swell multiplier 5, tainted {@code creeper_tainted.png} +
 * {@code creeper_armor_taint.png}, and phosgene/volatile/gold with the flavour skins plus the
 * overlay path {@code textures/entity/creeper/creeper_armor.png} (no mod prefix, a path that
 * does not exist in the original assets, so powered variant creepers showed a missing texture
 * there). The swell multiplier and the animated powered overlay pass have no 1.20.1 hooks on
 * the vanilla renderer and are not reproduced; the powered flash itself is vanilla.</p>
 */
public class MobCreeperRenderer extends CreeperRenderer {
    private final ResourceLocation texture;

    public MobCreeperRenderer(EntityRendererProvider.Context context, ResourceLocation texture) {
        super(context);
        this.texture = texture;
    }

    @Override
    public ResourceLocation getTextureLocation(Creeper creeper) {
        return this.texture;
    }
}
