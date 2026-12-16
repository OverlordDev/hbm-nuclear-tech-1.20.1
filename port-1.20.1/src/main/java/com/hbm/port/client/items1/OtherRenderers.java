package com.hbm.port.client.items1;

import com.hbm.port.item.battpack.ItemBatteryPack;
import com.hbm.port.material.tool.special.ChainsawItem;
import com.hbm.port.weapon.grenade.GrenadeShell;
import com.hbm.port.weapon.grenade.ItemGrenadeUniversal;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * The non-Sedna {@code ItemRender*} ports with plain-transform setups: grenade (layered
 * tinted parts), generic missiles, battery packs, boltgun, chainsaw and the sprite-pose
 * transformer tools. Animation-driven offsets rest at their identity values; the chainsaw
 * tooth run and the inventory missile spin are time-driven in the originals and kept.
 */
public final class OtherRenderers {
    private OtherRenderers() { }

    private static int tint(int rgb) {
        return 0xFF000000 | rgb;
    }

    /** Port of {@code ItemRenderGrenade}. */
    public static final class Grenade extends ItemObjRenderer {
        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            var mesh = ClientItemObjMesh.load("models/weapons/grenades.obj");
            var shell = ItemGrenadeUniversal.getShell(stack);
            var filling = ItemGrenadeUniversal.getFilling(stack);
            var fuze = ItemGrenadeUniversal.getFuze(stack);
            boolean first = context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                    || context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
            boolean gui = context == ItemDisplayContext.GUI;
            pose.pushPose();
            if (first) {
                legacyFirstPersonSpace(pose);
                pose.scale(0.125F, 0.125F, 0.125F);
                pose.translate(3D, 1D, -3D);
                pose.mulPose(Axis.YP.rotationDegrees(180F));
            } else if (gui) {
                legacyGuiSpace(pose);
                pose.translate(8D, 8D, 0D);
                pose.scale(-1F, -1F, -1F);
                pose.mulPose(Axis.ZP.rotationDegrees(45F));
                pose.mulPose(Axis.YP.rotationDegrees(150F));
                pose.mulPose(Axis.XP.rotationDegrees(15F));
                switch (shell) {
                    case FRAG -> { pose.scale(3F, 3F, 3F); pose.translate(0D, -2D, 0D); }
                    case STICK -> { pose.scale(2F, 2F, 2F); pose.translate(0D, -4.5D, 0D); }
                    case TECH -> { pose.scale(3.5F, 3.5F, 3.5F); pose.translate(0D, -1.75D, 0D); }
                    case NUKE -> { pose.scale(2.5F, 2.5F, 2.5F); pose.translate(0D, -2.75D, 0D); }
                }
            } else {
                pose.scale(0.125F, 0.125F, 0.125F);
                if (context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                        || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
                    pose.translate(-3D, -1D, 0.5D);
                    legacyThirdPersonSpace(pose, context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND);
                    pose.translate(3D, 1D, -0.5D);
                }
                switch (shell) {
                    case STICK -> { if (context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                            || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND) pose.translate(0D, -2D, 0D); }
                    case TECH -> {
                        pose.scale(1.5F, 1.5F, 1.5F);
                        if (context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                                || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
                            pose.translate(0.5D, -1D, 0.5D);
                        } else {
                            pose.translate(0D, -1D, 0D);
                        }
                    }
                    case NUKE -> {
                        pose.scale(1.5F, 1.5F, 1.5F);
                        if (context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                                || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
                            pose.translate(0.5D, -3D, 0.5D);
                        } else {
                            pose.translate(0D, -3D, 0D);
                        }
                    }
                    default -> { }
                }
            }
            if (mesh.isEmpty()) {
                drawSprite(pose, buffers, tex("textures/item/grenade_universal.png"), light, overlay);
                pose.popPose();
                return;
            }
            String base = switch (shell) {
                case FRAG -> "frag";
                case STICK -> "stick";
                case TECH -> "tech";
                case NUKE -> "nuka";
            };
            String part = switch (shell) {
                case FRAG -> "Frag";
                case STICK -> "Stick";
                case TECH -> "Tech";
                case NUKE -> "Nuka";
            };
            var baseBuf = buffer(buffers, tex("textures/models/grenades/" + base + ".png"));
            mesh.draw(part, pose.last(), baseBuf, light, overlay, -1);
            // Tint layers (original additive blend passes with per-part vertex colour).
            layer(buffers, mesh, part, pose, "textures/models/grenades/" + base + "_body.png", tint(filling.bodyColor()), light, overlay);
            if (shell == GrenadeShell.TECH) {
                layer(buffers, mesh, part, pose, "textures/models/grenades/tech_fuze.png", tint(fuze.bandColor()), light, overlay);
                layer(buffers, mesh, part, pose, "textures/models/grenades/tech_lights.png", tint(filling.labelColor()), 15728880, overlay);
            } else {
                layer(buffers, mesh, part, pose, "textures/models/grenades/" + base + "_label.png", tint(filling.labelColor()), light, overlay);
                layer(buffers, mesh, part, pose, "textures/models/grenades/" + base + "_fuze.png", tint(fuze.bandColor()), light, overlay);
            }
            if (!first) {
                switch (shell) {
                    case FRAG -> {
                        var out = buffer(buffers, tex("textures/models/grenades/frag.png"));
                        mesh.draw("FragSpoon", pose.last(), out, light, overlay, -1);
                        mesh.draw("FragRing", pose.last(), out, light, overlay, -1);
                    }
                    case STICK -> layer(buffers, mesh, "StickCap", pose, "textures/models/grenades/stick_body.png", tint(filling.bodyColor()), light, overlay);
                    case TECH -> mesh.draw("TechRing", pose.last(), buffer(buffers, tex("textures/models/grenades/tech.png")), light, overlay, -1);
                    case NUKE -> {
                        var out = buffer(buffers, tex("textures/models/grenades/nuka.png"));
                        mesh.draw("NukaSpoon", pose.last(), out, light, overlay, -1);
                        mesh.draw("NukaRing", pose.last(), out, light, overlay, -1);
                    }
                }
            } else if (shell == GrenadeShell.FRAG || shell == GrenadeShell.NUKE) {
                String spoon = shell == GrenadeShell.FRAG ? "FragSpoon" : "NukaSpoon";
                mesh.draw(spoon, pose.last(), buffer(buffers, tex("textures/models/grenades/" + base + ".png")), light, overlay, -1);
            }
            pose.popPose();
        }

        private static void layer(MultiBufferSource buffers, ClientItemObjMesh mesh, String part, PoseStack pose,
                String texture, int color, int light, int overlay) {
            var out = buffers.getBuffer(RenderType.entityTranslucent(tex(texture)));
            mesh.draw(part, pose.last(), out, light, overlay, color);
        }
    }

    /** Port of {@code ItemRenderMissileGeneric} for the missile items the port registers. */
    public static final class Missile extends ItemObjRenderer {
        private record Spec(String model, String texture, float scale, float guiScale, float guiOffset) { }

        private static final Map<String, Spec> SPECS = Map.ofEntries(
                Map.entry("missile_test", new Spec("models/missile_micro.obj", "textures/models/missile/missile_test.png", 1F, 3.75F, 10.75F)),
                Map.entry("missile_generic", new Spec("models/missile_v2.obj", "textures/models/missile/missile_v2.png", 1F, 2.5F, 8.5F)),
                Map.entry("missile_incendiary", new Spec("models/missile_v2.obj", "textures/models/missile/missile_v2_inc.png", 1F, 2.5F, 8.5F)),
                Map.entry("missile_cluster", new Spec("models/missile_v2.obj", "textures/models/missile/missile_v2_cl.png", 1F, 2.5F, 8.5F)),
                Map.entry("missile_buster", new Spec("models/missile_v2.obj", "textures/models/missile/missile_v2_bu.png", 1F, 2.5F, 8.5F)),
                Map.entry("missile_decoy", new Spec("models/missile_v2.obj", "textures/models/missile/missile_v2_decoy.png", 1F, 2.5F, 8.5F)),
                Map.entry("missile_strong", new Spec("models/missile_strong.obj", "textures/models/missile/missile_strong.png", 1.5F, 2F, 6.5F)),
                Map.entry("missile_incendiary_strong", new Spec("models/missile_strong.obj", "textures/models/missile/missile_strong_inc.png", 1.5F, 2F, 6.5F)),
                Map.entry("missile_cluster_strong", new Spec("models/missile_strong.obj", "textures/models/missile/missile_strong_cl.png", 1.5F, 2F, 6.5F)),
                Map.entry("missile_buster_strong", new Spec("models/missile_strong.obj", "textures/models/missile/missile_strong_bu.png", 1.5F, 2F, 6.5F)),
                Map.entry("missile_burst", new Spec("models/missile_huge.obj", "textures/models/missile/missile_huge.png", 1F, 1.25F, 1F)),
                Map.entry("missile_inferno", new Spec("models/missile_huge.obj", "textures/models/missile/missile_huge_inc.png", 1F, 1.25F, 1F)),
                Map.entry("missile_rain", new Spec("models/missile_huge.obj", "textures/models/missile/missile_huge_cl.png", 1F, 1.25F, 1F)),
                Map.entry("missile_drill", new Spec("models/missile_huge.obj", "textures/models/missile/missile_huge_bu.png", 1F, 1.25F, 1F)),
                Map.entry("missile_nuclear", new Spec("models/missile_atlas.obj", "textures/models/missile/missile_atlas_nuclear.png", 1F, 1.375F, 1.5F)),
                Map.entry("missile_nuclear_cluster", new Spec("models/missile_atlas.obj", "textures/models/missile/missile_atlas_thermo.png", 1F, 1.375F, 1.5F)),
                Map.entry("missile_volcano", new Spec("models/missile_atlas.obj", "textures/models/missile/missile_atlas_tectonic.png", 1F, 1.375F, 1.5F)),
                Map.entry("missile_doomsday", new Spec("models/missile_atlas.obj", "textures/models/missile/missile_atlas_doomsday.png", 1F, 1.375F, 1.5F)),
                Map.entry("missile_doomsday_rusted", new Spec("models/missile_atlas.obj", "textures/models/missile/missile_atlas_doomsday_weathered.png", 1F, 1.375F, 1.5F)),
                Map.entry("missile_taint", new Spec("models/missile_micro.obj", "textures/models/missile/missile_micro_taint.png", 1F, 3.75F, 10.75F)),
                Map.entry("missile_micro", new Spec("models/missile_micro.obj", "textures/models/missile/missile_micro.png", 1F, 3.75F, 10.75F)),
                Map.entry("missile_bhole", new Spec("models/missile_micro.obj", "textures/models/missile/missile_micro_bhole.png", 1F, 3.75F, 10.75F)),
                Map.entry("missile_schrabidium", new Spec("models/missile_micro.obj", "textures/models/missile/missile_micro_schrab.png", 1F, 3.75F, 10.75F)),
                Map.entry("missile_emp", new Spec("models/missile_micro.obj", "textures/models/missile/missile_micro_emp.png", 1F, 3.75F, 10.75F)),
                Map.entry("missile_anti_ballistic", new Spec("models/missile_abm.obj", "textures/models/missile/missile_abm.png", 1F, 2.25F, 7F)),
                Map.entry("missile_stealth", new Spec("models/missile_stealth.obj", "textures/models/missile/missile_stealth.png", 1F, 1.75F, 4.75F)),
                Map.entry("missile_emp_strong", new Spec("models/missile_strong.obj", "textures/models/missile/missile_strong_emp.png", 1.5F, 2F, 6.5F)),
                Map.entry("missile_shuttle", new Spec("models/missileshuttle.obj", "textures/models/missile/missile_shuttle.png", 1F, 1.25F, 2F)));

        public static boolean hasSpec(String id) {
            return SPECS.containsKey(id);
        }

        public static int count() {
            return SPECS.size();
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
            var spec = id == null ? null : SPECS.get(id.getPath());
            if (spec == null) return;
            var mesh = ClientItemObjMesh.load(spec.model());
            pose.pushPose();
            switch (context) {
                case THIRD_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND -> {
                    legacyThirdPersonSpace(pose, context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND);
                    pose.translate(0.5D, -0.25D, 0D);
                    pose.scale(0.15F * spec.scale(), 0.15F * spec.scale(), 0.15F * spec.scale());
                }
                case FIRST_PERSON_RIGHT_HAND, FIRST_PERSON_LEFT_HAND -> {
                    legacyFirstPersonSpace(pose);
                    pose.translate(0.5D, 0.25D, 0D);
                    pose.scale(0.1F * spec.scale(), 0.1F * spec.scale(), 0.1F * spec.scale());
                }
                case GROUND, FIXED -> pose.scale(0.15F * spec.scale(), 0.15F * spec.scale(), 0.15F * spec.scale());
                case GUI -> {
                    legacyGuiSpace(pose);
                    pose.scale(spec.guiScale(), spec.guiScale(), spec.guiScale());
                    pose.mulPose(Axis.ZP.rotationDegrees(135F));
                    pose.mulPose(Axis.YP.rotationDegrees((float) (System.currentTimeMillis() / 15 % 360)));
                    pose.translate(0D, -16D + spec.guiOffset(), 0D);
                    pose.scale(spec.scale(), spec.scale(), spec.scale());
                }
                default -> { }
            }
            if (mesh.isEmpty()) {
                drawSprite(pose, buffers, tex("textures/item/" + id.getPath() + ".png"), light, overlay);
            } else {
                mesh.drawAll(pose.last(), buffer(buffers, tex(spec.texture())), light, overlay, -1);
            }
            pose.popPose();
        }
    }

    /** Port of {@code ItemRenderBatteryPack} on the {@code ItemRenderBase} transforms. */
    public static final class Battery extends ItemObjRenderer {
        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            var mesh = ClientItemObjMesh.load("models/machines/battery.obj");
            var variant = stack.getItem() instanceof ItemBatteryPack pack ? pack.variant() : null;
            pose.pushPose();
            if (context == ItemDisplayContext.GUI) {
                legacyGuiSpace(pose);
                pose.translate(8D, 10D, 0D);
                pose.mulPose(Axis.XP.rotationDegrees(-30F));
                pose.mulPose(Axis.YP.rotationDegrees(45F));
                pose.scale(-1F, -1F, -1F);
                pose.translate(0D, -3D, 0D);
                pose.scale(5F, 5F, 5F);
            } else {
                if (context == ItemDisplayContext.GROUND || context == ItemDisplayContext.FIXED) {
                    pose.scale(1.5F, 1.5F, 1.5F);
                } else {
                    pose.translate(0.5D, 0.25D, 0D);
                }
                pose.scale(0.25F, 0.25F, 0.25F);
                if (context != ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                        && context != ItemDisplayContext.THIRD_PERSON_LEFT_HAND) {
                    pose.mulPose(Axis.YP.rotationDegrees(90F));
                }
            }
            if (mesh.isEmpty() || variant == null) {
                drawSprite(pose, buffers, tex("textures/item/" + (variant == null ? "battery_pack" : variant.id) + ".png"), light, overlay);
            } else {
                var out = buffer(buffers, tex("textures/models/machines/" + variant.texture + ".png"));
                mesh.draw(variant.isCapacitor() ? "Capacitor" : "Battery", pose.last(), out, light, overlay, -1);
            }
            pose.popPose();
        }
    }

    /** Port of {@code ItemRenderBoltgun} (the port's boltgun is the watz tool item). */
    public static final class Boltgun extends ItemObjRenderer {
        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            var mesh = ClientItemObjMesh.load("models/weapons/boltgun.obj");
            pose.pushPose();
            switch (context) {
                case FIRST_PERSON_RIGHT_HAND, FIRST_PERSON_LEFT_HAND -> {
                    legacyFirstPersonSpace(pose);
                    pose.translate(0.5D, 0.35D, -0.25D);
                    pose.mulPose(Axis.ZP.rotationDegrees(15F));
                    pose.mulPose(Axis.YP.rotationDegrees(80F));
                    pose.scale(0.15F, 0.15F, 0.15F);
                }
                case THIRD_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND -> {
                    legacyThirdPersonSpace(pose, context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND);
                    pose.scale(0.25F, 0.25F, 0.25F);
                    pose.mulPose(Axis.YP.rotationDegrees(10F));
                    pose.mulPose(Axis.ZP.rotationDegrees(10F));
                    pose.mulPose(Axis.XP.rotationDegrees(10F));
                    pose.translate(1.5D, -0.25D, 1D);
                }
                case GROUND, FIXED -> pose.scale(0.1F, 0.1F, 0.1F);
                case GUI -> {
                    legacyGuiSpace(pose);
                    pose.translate(7D, 10D, 0D);
                    pose.mulPose(Axis.YP.rotationDegrees(-90F));
                    pose.mulPose(Axis.XP.rotationDegrees(-135F));
                    pose.scale(1.75F, 1.75F, -1.75F);
                }
                default -> { }
            }
            if (mesh.isEmpty()) {
                drawSprite(pose, buffers, tex("textures/item/boltgun.png"), light, overlay);
            } else {
                var out = buffer(buffers, tex("textures/models/weapons/boltgun.png"));
                mesh.draw("Gun", pose.last(), out, light, overlay, -1);
                mesh.draw("Barrel", pose.last(), out, light, overlay, -1);
            }
            pose.popPose();
        }
    }

    /** Port of {@code ItemRenderChainsaw} including the animated tooth ring. */
    public static final class Chainsaw extends ItemObjRenderer {
        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            var mesh = ClientItemObjMesh.load("models/weapons/chainsaw.obj");
            pose.pushPose();
            switch (context) {
                case FIRST_PERSON_RIGHT_HAND, FIRST_PERSON_LEFT_HAND -> {
                    legacyFirstPersonSpace(pose);
                    pose.translate(0.5D, 0.25D, -0.25D);
                    pose.mulPose(Axis.ZP.rotationDegrees(45F));
                    pose.mulPose(Axis.YP.rotationDegrees(80F));
                    pose.scale(0.35F, 0.35F, 0.35F);
                }
                case THIRD_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND -> {
                    legacyThirdPersonSpace(pose, context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND);
                    pose.scale(-0.375F, -0.375F, -0.375F);
                    pose.mulPose(Axis.YP.rotationDegrees(85F));
                    pose.mulPose(Axis.XP.rotationDegrees(135F));
                    pose.translate(-0.125D, -2D, 1.75D);
                }
                case GROUND, FIXED -> pose.scale(0.5F, 0.5F, 0.5F);
                case GUI -> {
                    legacyGuiSpace(pose);
                    pose.translate(8D, 10D, 0D);
                    pose.mulPose(Axis.YP.rotationDegrees(-90F));
                    pose.mulPose(Axis.XP.rotationDegrees(-135F));
                    pose.scale(4F, 4F, -4F);
                }
                default -> { }
            }
            if (mesh.isEmpty() || !(stack.getItem() instanceof ChainsawItem chainsaw)) {
                drawSprite(pose, buffers, tex("textures/item/chainsaw.png"), light, overlay);
                pose.popPose();
                return;
            }
            var out = buffer(buffers, tex("textures/models/weapons/chainsaw.png"));
            mesh.draw("Saw", pose.last(), out, light, overlay, -1);
            double run = chainsaw.canOperate(stack) ? System.currentTimeMillis() % 100D * 0.25D / 100D : 0.0625D;
            for (int i = 0; i < 20; i++) {
                double forward = i * 0.25 + run - 2.0625;
                pose.pushPose();
                pose.translate(0D, 0D, 1.9375D);
                pose.translate(0D, 0.375D, 0.5625D);
                double angle = Mth.clamp(forward, 0D, 0.25D * Math.PI);
                pose.mulPose(Axis.XP.rotationDegrees((float) (angle * 180D / (Math.PI * 0.25D))));
                pose.translate(0D, -0.375D, -0.5625D);
                if (forward < 0D) pose.translate(0D, 0D, forward);
                if (forward > Math.PI * 0.25D) pose.translate(0D, 0D, forward - Math.PI * 0.25D);
                mesh.draw("Tooth", pose.last(), out, light, overlay, -1);
                pose.popPose();
            }
            pose.popPose();
        }
    }

    /**
     * Port of {@code ItemRenderTransformer}: reposes the flat item sprite. The port tools
     * keep their generated sprite textures, drawn here as quads under the original poses.
     */
    public static final class Transformer extends ItemObjRenderer {
        private final float[] ttp;
        private final float[] sfp;

        public Transformer(float[] ttp, float[] sfp) {
            this.ttp = ttp;
            this.sfp = sfp;
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (id == null) return;
            pose.pushPose();
            switch (context) {
                case FIRST_PERSON_RIGHT_HAND, FIRST_PERSON_LEFT_HAND -> {
                    pose.mulPose(Axis.YP.rotationDegrees(180F));
                    pose.mulPose(Axis.ZP.rotationDegrees(-90F));
                    pose.translate(0.5D, 0.5D, 0D);
                    pose.scale(this.sfp[0] * 2F, this.sfp[1] * 2F, this.sfp[2] * 2F);
                    pose.translate(-0.5D, -0.5D, 0.25D);
                }
                case THIRD_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND -> {
                    pose.mulPose(Axis.YP.rotationDegrees(180F));
                    pose.mulPose(Axis.ZP.rotationDegrees(-90F));
                    pose.translate(this.ttp[0], this.ttp[1], this.ttp[2]);
                    pose.mulPose(Axis.ZP.rotationDegrees(45F));
                    pose.mulPose(Axis.YP.rotationDegrees(180F));
                    pose.mulPose(Axis.ZP.rotationDegrees(-45F));
                    pose.scale(1.7F, 1.7F, 0.85F);
                }
                case GUI -> {
                    pose.translate(0.5D, 0.5D, 0.5D);
                    pose.translate(0.5D, 0.5D, 0D);
                    pose.scale(1F, 1F, 1F);
                    pose.translate(-0.5D, -0.5D, 0D);
                }
                default -> { }
            }
            drawSprite(pose, buffers, tex("textures/item/" + id.getPath() + ".png"), light, overlay);
            pose.popPose();
        }
    }
}
