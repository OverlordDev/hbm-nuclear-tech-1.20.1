package com.hbm.port.block.machines5;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

final class TowerParticle extends TextureSheetParticle {
    private final float base, max, lift;

    TowerParticle(ClientLevel level, double x, double y, double z, boolean large) {
        super(level, x, y, z);
        base = large ? 1 : .5F;
        max = large ? 10 : 4;
        lift = large ? .5F : 1;
        lifetime = (large ? 750 : 250) + random.nextInt(250);
        hasPhysics = false;
        rCol = gCol = bCol = .9F + random.nextFloat() * .05F;
        setSprite(Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(new ResourceLocation("hbm", "block/particle/particle_base")));
    }

    @Override public ParticleRenderType getRenderType() { return ParticleRenderType.TERRAIN_SHEET; }

    @Override public void tick() {
        xo = x;
        yo = y;
        zo = z;
        float scale = (float) age / lifetime;
        alpha = .25F - scale * .25F;
        quadSize = base + (float) Math.pow(max * scale - base, 2);
        if (yd < lift) yd += .01F;
        xd += random.nextGaussian() * .075F * scale + .02 * scale;
        zd += random.nextGaussian() * .075F * scale - .01 * scale;
        if (++age == lifetime) remove();
        move(xd, yd, zd);
        xd *= .925;
        yd *= .925;
        zd *= .925;
    }
}
