package com.hbm.port.block.collect;

import com.hbm.port.HbmPort;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

final class CollectRenderer {
    private static final String MODEL = "trinkets/bobble";
    private static final String TEX = "models/trinkets/";
    private final CollectType type;
    private final PoseStack pose;
    private final MultiBufferSource buffers;
    private final int light, overlay;
    private final long time = System.currentTimeMillis();

    CollectRenderer(CollectType type, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        this.type = type;
        this.pose = pose;
        this.buffers = buffers;
        this.light = light;
        this.overlay = overlay;
    }

    private void x(float angle) { pose.mulPose(Axis.XP.rotationDegrees(angle)); }
    private void y(float angle) { pose.mulPose(Axis.YP.rotationDegrees(angle)); }
    private void z(float angle) { pose.mulPose(Axis.ZP.rotationDegrees(angle)); }
    private void scale(float size) { pose.scale(size, size, size); }

    private static ResourceLocation resource(String path) {
        return ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, "textures/" + path + ".png");
    }

    private abstract static class Glow extends RenderType {
        static final RenderType LAMP = additive("block/fluorescent_lamp");
        static final RenderType HALO = additive(TEX + "glow");

        private Glow() {
            super("collect_glow", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, false, () -> {}, () -> {});
        }

        private static RenderType additive(String path) {
            return create("collect_glow", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 256, false, false,
                    CompositeState.builder().setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
                            .setTextureState(new TextureStateShard(resource(path), false, false))
                            .setTransparencyState(LIGHTNING_TRANSPARENCY).setCullState(NO_CULL)
                            .setOverlayState(OVERLAY).createCompositeState(false));
        }
    }

    private void part(String model, String name, String texture, int brightness) {
        CollectMesh.get(model).draw(name, pose.last(), buffers.getBuffer(RenderType.entityTranslucent(resource(texture))), brightness, overlay, -1);
    }

    void draw(boolean squish) {
        if (type.plushie()) {
            switch (type) {
                case YOMI -> part("trinkets/yomi", "Plane", TEX + "yomi", light);
                case HUNDUN -> part("trinkets/hundun", "goober_posed", TEX + "hundun", light);
                case DERG -> {
                    part("trinkets/derg", "Derg", TEX + "derg", light);
                    part("trinkets/derg", squish ? "Blep" : "ColonThree", TEX + "derg", light);
                }
                case NUMBERNINE -> horse();
                default -> { }
            }
            return;
        }
        part(MODEL, "Socket", TEX + "socket", light);
        String skin = type == CollectType.BOBBLEHEAD ? "models/thegadget3_" : TEX + type.skin;
        switch (type) {
            case PU238 -> {
                part(MODEL, "Pellet", skin, LightTexture.FULL_BRIGHT);
                int alpha = (int) (255 * (.1 + Math.sin(time * .001) * .05));
                var white = RenderType.entityTranslucent(ResourceLocation.fromNamespaceAndPath("minecraft", "textures/misc/white.png"));
                CollectMesh.get(MODEL).draw("PelletShine", pose.last(), buffers.getBuffer(white), LightTexture.FULL_BRIGHT,
                        overlay, alpha << 24 | 0xffff00);
            }
            case DRILLGON -> part(MODEL, "Drillgon", skin, light);
            case UFFR -> {
                part(MODEL, "Fumo", skin, light);
                pose.pushPose();
                bob(.75);
                pose.translate(0, -.75, 0);
                part(MODEL, "FumoHead", skin, light);
                pose.popPose();
            }
            default -> figurine(skin, light);
        }
        pose.pushPose();
        accessories(skin);
        pose.popPose();
        Font font = Minecraft.getInstance().font;
        pose.translate(.63, .175, 0);
        pose.scale(.01F, -.01F, .01F);
        pose.translate(0, 0, font.width(type.label) * .5);
        y(90);
        font.drawInBatch(type.label, 0, 1, type == CollectType.VT ? 0xff0000 : 0xffffff, false,
                pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, light);
    }

    private void bob(double pivot) {
        pose.translate(0, pivot, 0);
        x((float) Math.sin(time * .005));
        z((float) Math.cos(time * .005));
    }

    private void limb(String name, double height, double offset, FigurinePose.Angles angles, String skin, int brightness) {
        pose.pushPose();
        pose.translate(0, height, offset);
        angles.apply(pose);
        pose.translate(0, -height, -offset);
        part(MODEL, name, skin, brightness);
        pose.popPose();
    }

    private void figurine(String skin, int brightness) {
        var angles = FigurinePose.of(type);
        String suffix = type.layers ? "" : "17";
        pose.pushPose();
        y(angles.body);
        if (type == CollectType.PEEP) part(MODEL, "PeepTail", skin, brightness);
        limb("LL" + suffix, 1, -.125, angles.leftLeg, skin, brightness);
        limb("RL" + suffix, 1, .125, angles.rightLeg, skin, brightness);
        limb("LA" + suffix, 1.625, -.25, angles.leftArm, skin, brightness);
        limb("RA" + suffix, 1.625, .25, angles.rightArm, skin, brightness);
        part(MODEL, "Body" + suffix, skin, brightness);
        bob(1.75);
        angles.head.apply(pose);
        pose.translate(0, -1.75, 0);
        part(MODEL, "Head" + suffix, skin, brightness);
        switch (type) {
            case VT -> part(MODEL, "Horn", skin, brightness);
            case PEEP -> part(MODEL, "PeepHat", skin, brightness);
            case VAER -> {
                pose.translate(.25, 1.9, .075);
                z(-60);
                scale(.5F);
                sprite("cigarette");
            }
            case NOS -> {
                pose.translate(0, 1.75, 0);
                x(180);
                scale(.095F);
                part("armor/hat", "Cube_Cube.001", "armor/hat", light);
            }
            default -> { }
        }
        pose.popPose();
    }

    private void accessories(String skin) {
        switch (type) {
            case BLUEHAT -> {
                pose.translate(0, .875, -.5);
                y(-90);
                z(-160);
                scale(.0625F);
                part("armor/hev", "Head", "armor/hev_helmet", light);
            }
            case FRIZZLE -> {
                pose.pushPose();
                pose.translate(.8, 1.6, .4);
                scale(.125F);
                y(90);
                x(10);
                for (String name : new String[]{"FrameDark", "Grip", "FrameLight", "Cylinder", "Barrel"}) {
                    part("weapons/n_i_4_n_i", name, "models/weapons/n_i_4_n_i", light);
                }
                pose.popPose();
                pose.translate(.3, 1.4, -.2);
                x(-100);
                scale(.5F);
                sprite("weapon_mod_special.doubloons");
            }
            case ADAM29 -> {
                pose.translate(.4, 1.15, .4);
                scale(.5F);
                sprite("can_redbomb");
            }
            case PHEO -> {
                pose.translate(.5, 1.15, .45);
                x(-60);
                scale(2);
                part("shimmer_axe", "Cylinder.001", "models/shimmer_axe", light);
            }
            case BOB -> {
                pose.pushPose();
                pose.translate(0, .6875, .625);
                x(-90);
                scale(.125F);
                pose.translate(-6, 0, 0);
                for (int i = 0; i < 3; i++) {
                    pose.translate(3, 0, 0);
                    part("weapons/fatman", "MiniNuke", "models/weapons/fatman_mininuke", light);
                }
                pose.popPose();
                pose.translate(.25, .3125, -.5);
                x(-90);
                y(90);
                scale(.1F);
                for (String name : new String[]{"Stock", "BarrelShort", "Buckle", "Lever"}) {
                    part("weapons/sacred_dragon", name, "models/weapons/double_barrel_sacred_dragon", light);
                }
            }
            case MELLOW, ABEL -> {
                figurine(skin + "_glow", LightTexture.FULL_BRIGHT);
                if (type == CollectType.MELLOW) {
                    CollectMesh.get(MODEL).draw("Fluoro", pose.last(), buffers.getBuffer(Glow.LAMP), LightTexture.FULL_BRIGHT, overlay, -1);
                    CollectMesh.get(MODEL).draw("Glow", pose.last(), buffers.getBuffer(Glow.HALO), LightTexture.FULL_BRIGHT, overlay, -1);
                }
            }
            default -> { }
        }
    }

    private void sprite(String name) {
        var buffer = buffers.getBuffer(RenderType.entityCutout(resource("item/" + name)));
        // Legacy renderItemIn2D extrudes each row and column of the 16x16 icon.
        for (int sign : new int[]{1, -1}) {
            for (int i = 0; i < 4; i++) {
                int x = i == 1 || i == 2 ? 1 : 0, y = i >= 2 ? 1 : 0;
                if (sign < 0) x = 1 - x;
                pixel(buffer, x, y, sign > 0 ? 0 : -1F / 16, x, y, 0, 0, sign);
            }
            for (int row = 0; row < 16; row++) {
                float edge = (row + (sign > 0 ? 1 : 0)) / 16F, center = (row + .5F) / 16;
                for (int i = 0; i < 4; i++) {
                    int along = i == 1 || i == 2 ? 1 : 0;
                    float depth = (i >= 2) == (sign > 0) ? 0 : -1F / 16;
                    pixel(buffer, edge, along, depth, center, along, sign, 0, 0);
                }
                for (int i = 0; i < 4; i++) {
                    int along = i == 1 || i == 2 ? 1 : 0;
                    float depth = (i >= 2) == (sign > 0) ? -1F / 16 : 0;
                    pixel(buffer, along, edge, depth, along, center, 0, sign, 0);
                }
            }
        }
    }

    private void pixel(VertexConsumer buffer, float x, float y, float z, float u, float v, int nx, int ny, int nz) {
        buffer.vertex(pose.last().pose(), x, y, z).color(-1).uv(1 - u, 1 - v).overlayCoords(overlay).uv2(light)
                .normal(pose.last().normal(), nx, ny, nz).endVertex();
    }

    private void horsePart(double dx, double dy, double dz, float pitch, float roll, String... parts) {
        pose.pushPose();
        pose.translate(dx, dy, dz);
        x(pitch);
        z(roll);
        pose.translate(-dx, -dy, -dz);
        for (String name : parts) part("mobs/horse", name, "models/horse/numbernine", light);
        pose.popPose();
    }

    private void horse() {
        y(90);
        x(-15);
        pose.translate(0, -.25, .75);
        pose.pushPose();
        x(-45);
        part("mobs/horse", "Body", "models/horse/numbernine", light);
        horsePart(0, 1.125, .375, 60, 0, "Head", "Mane", "NoseFemale");
        horsePart(.125, .75, .3125, 20, 5, "LeftFrontLeg");
        horsePart(-.125, .75, .3125, 20, -5, "RightFrontLeg");
        horsePart(.125, .75, -.25, -30, 35, "LeftBackLeg");
        horsePart(-.125, .75, -.25, -30, -35, "RightBackLeg");
        horsePart(0, 1.125, -.4375, 60, 90, "Tail");
        pose.popPose();
        x(15);
        pose.pushPose();
        pose.translate(0, 1, -.6875);
        scale(.0625F * 1.125F);
        x(180);
        part("armor/no9", "Helmet", "armor/no9", light);
        part("armor/no9", "Insignia", "armor/no9_insignia", light);
        pose.popPose();
        pose.translate(-.06, 1.13, -.42);
        scale(.25F);
        y(-90);
        z(-60);
        sprite("cigarette");
    }
}
