package com.hbm.port.block.bombs2;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

final class MukeParticle extends TextureSheetParticle {
    private enum Part { WAVE, FLASH, CLOUD }
    private final Part part;
    private final boolean balefire;

    static MukeParticle create(SimpleParticleType type, ClientLevel level, double x, double y, double z,
            double vx, double vy, double vz) {
        boolean bf = type == Bombs2Registration.MUKE_BF.get();
        Minecraft.getInstance().particleEngine.add(new MukeParticle(level, x, y, z, Part.WAVE, bf));
        return new MukeParticle(level, x, y, z, Part.FLASH, bf);
    }

    private MukeParticle(ClientLevel level, double x, double y, double z, Part part, boolean bf) {
        super(level, x, y, z);
        this.part = part;
        balefire = bf;
        hasPhysics = false;
        String texture = switch (part) {
            case WAVE -> "shockwave";
            case FLASH -> "flare";
            case CLOUD -> bf ? "explosion_bf" : "explosion";
        };
        setSprite(Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(ResourceLocation.fromNamespaceAndPath("hbm", "block/bombs2/" + texture)));
        lifetime = part == Part.WAVE ? 25 : 20;
        if (part == Part.FLASH) setColor(1, 0.9F, 0.75F);
    }

    private void cloud(double offset, double vx, double vy, double vz) {
        var puff = new MukeParticle(level, x, y + offset, z, Part.CLOUD, balefire);
        puff.setParticleSpeed(vx, vy, vz);
        puff.quadSize = 3;
        puff.friction = vy > 0 ? 0.9F : vy == 0 ? 0.95F : 0.85F;
        if (vy < 0) {
            puff.age = 80;
            puff.lifetime = 122 + random.nextInt(31);
        } else {
            puff.lifetime = random.nextInt(11) + (vy > 0.1 ? 92 + (int) (vy * 20) : vy > 0 ? 72 : 52);
        }
        Minecraft.getInstance().particleEngine.add(puff);
    }

    @Override public void tick() {
        if (part == Part.CLOUD) {
            hasPhysics = age > 2;
            if (age >= lifetime - 2) remove();
            else super.tick();
            return;
        }
        if (++age >= lifetime) remove();
        if (part != Part.FLASH || age != 15) return;
        for (double d = 0; d <= 1.8; d += 0.1) {
            cloud(0, random.nextGaussian() * 0.05, d + random.nextGaussian() * 0.02, random.nextGaussian() * 0.05);
        }
        for (int i = 0; i < 100; i++) {
            cloud(0.5, random.nextGaussian() * 0.5, random.nextInt(5) == 0 ? 0.02 : 0, random.nextGaussian() * 0.5);
        }
        for (int i = 0; i < 75; i++) {
            double vx = random.nextGaussian() * 0.5, vz = random.nextGaussian() * 0.5;
            if (vx * vx + vz * vz > 1.5) {
                vx *= 0.5;
                vz *= 0.5;
            }
            double vy = 1.8 + (random.nextDouble() * 3 - 1.5) * (0.75 - vx * vx - vz * vz) * 0.5;
            cloud(0, vx, vy + random.nextGaussian() * 0.02, vz);
        }
    }

    @Override public ParticleRenderType getRenderType() { return ParticleRenderType.TERRAIN_SHEET; }
    @Override protected int getLightColor(float partial) { return LightTexture.FULL_BRIGHT; }
    @Override public boolean shouldCull() { return false; }
    private int frame() { return age * 25 / lifetime; }
    @Override protected float getU0() { return part == Part.CLOUD ? sprite.getU(frame() % 5 * 3.2) : super.getU0(); }
    @Override protected float getU1() { return part == Part.CLOUD ? sprite.getU((frame() % 5 + 1) * 3.2) : super.getU1(); }
    @Override protected float getV0() { return part == Part.CLOUD ? sprite.getV(frame() / 5 * 3.2) : super.getV0(); }
    @Override protected float getV1() { return part == Part.CLOUD ? sprite.getV((frame() / 5 + 1) * 3.2) : super.getV1(); }

    @Override public void render(VertexConsumer out, Camera camera, float partial) {
        float time = age + partial;
        if (part == Part.FLASH) {
            alpha = (1 - time / lifetime) * 0.5F;
            quadSize = time * 3 + 1;
        }
        if (part != Part.WAVE) {
            super.render(out, camera, partial);
            return;
        }
        var eye = camera.getPosition();
        double scale = (1 - Math.exp(-0.125 * time)) * 45;
        for (int i = 0; i < 8; i++) {
            int k = i < 4 ? i : 7 - i;
            double dx = k < 2 ? -scale : scale, dz = k == 0 || k == 3 ? -scale : scale;
            out.vertex(x - eye.x + dx, y - eye.y - 0.25, z - eye.z + dz)
                    .uv(dx < 0 ? getU1() : getU0(), dz < 0 ? getV1() : getV0())
                    .color(1F, 1F, 1F, 1 - time / lifetime).uv2(LightTexture.FULL_BRIGHT).endVertex();
        }
    }
}
