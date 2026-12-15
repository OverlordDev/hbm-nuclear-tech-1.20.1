package com.hbm.port.block.deco6;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.awt.Color;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

class EmitterParticle extends TextureSheetParticle {
    private float base, max, lift;

    private EmitterParticle(ClientLevel level, Vec3 pos, String texture) {
        super(level, pos.x, pos.y, pos.z);
        hasPhysics = false;
        setSprite(Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(new ResourceLocation("hbm", "block/" + texture)));
    }

    EmitterParticle(ClientLevel level, Vec3 pos, boolean large, boolean reduced) {
        this(level, pos, "particle/particle_base");
        base = large ? 1 : .25F;
        max = large ? 10 : 5;
        lift = large ? .5F : 5;
        lifetime = (large ? 750 + random.nextInt(250) : 560 + random.nextInt(20)) / (reduced ? 2 : 1);
        rCol = gCol = bCol = large ? .9F + random.nextFloat() * .05F : 64 / 255F;
    }

    @Override public ParticleRenderType getRenderType() { return ParticleRenderType.TERRAIN_SHEET; }

    @Override public void tick() {
        xo = x;
        yo = y;
        zo = z;
        float t = (float) age / lifetime;
        alpha = .25F - t * .25F;
        quadSize = base + (float) Math.pow(max * t - base, 2);
        if (yd < lift) yd += .01F;
        xd += random.nextGaussian() * .075F * t + .02 * t;
        zd += random.nextGaussian() * .075F * t - .01 * t;
        if (++age == lifetime) remove();
        move(xd, yd, zd);
        xd *= .925;
        yd *= .925;
        zd *= .925;
    }

    static final class Flame extends EmitterParticle {
        private final float brightness;

        Flame(ClientLevel level, Vec3 pos) {
            super(level, pos, "particle/particle_base");
            xd = random.nextGaussian() * .2;
            yd = .1 * 1.5;
            zd = random.nextGaussian() * .2;
            brightness = .8F + random.nextFloat() * .2F;
            lifetime = 30 + random.nextInt(13);
            quadSize = 6.5F * .1F;
            tint(0);
        }

        private void tint(float t) {
            Color c = Color.getHSBColor(Math.max((60 - t * 100) / 360, 0), 1 - t * .25F, 1 - t * .5F);
            setColor(c.getRed() / 255F * brightness, c.getGreen() / 255F * brightness, c.getBlue() / 255F * brightness);
        }

        @Override public int getLightColor(float partial) { return LightTexture.FULL_BRIGHT; }
        @Override public void tick() {
            xo = x;
            yo = y;
            zo = z;
            if (age++ >= lifetime) remove();
            move(xd, yd + .004, zd);
            xd *= .96 * .75;
            yd += .005;
            zd *= .96 * .75;
            tint((float) age / lifetime);
        }
    }

    static final class Plasma extends EmitterParticle {
        private final Direction dir;

        Plasma(ClientLevel level, Vec3 pos, Direction dir, int rgb, float scale) {
            super(level, pos, "deco6_shockwave");
            lifetime = 20;
            quadSize = scale;
            this.dir = dir;
            setColor((rgb >> 16 & 255) / 256F, (rgb >> 8 & 255) / 256F, (rgb & 255) / 256F);
        }

        @Override public void tick() { if (++age >= lifetime) remove(); }

        @Override public void render(VertexConsumer out, Camera camera, float partial) {
            Vec3 pos = new Vec3(x, y, z).subtract(camera.getPosition());
            float scale = (1 - (float) Math.exp((age + partial) * -.125)) * quadSize;
            for (int i = 0; i < 8; i++) {
                int k = i < 4 ? i : 7 - i;
                float dx = k < 2 ? -scale : scale, dz = k == 0 || k == 3 ? -scale : scale;
                Vector3f v = new Vector3f(dx, 0, dz).rotate(dir.getRotation());
                out.vertex(pos.x + v.x, pos.y + v.y, pos.z + v.z).uv(dx < 0 ? getU1() : getU0(), dz < 0 ? getV1() : getV0())
                        .color(rCol, gCol, bCol, 1 - (age + partial) / lifetime).uv2(LightTexture.FULL_BRIGHT).endVertex();
            }
        }
    }
}
