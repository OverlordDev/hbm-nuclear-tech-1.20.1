package com.hbm.port.client.items1;

import com.hbm.port.HbmPort;
import com.hbm.port.weapon.Guns8Registration;
import com.hbm.port.weapon.ItemGunBase;
import com.hbm.port.weapon.MagazineStandard;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Base {@link BlockEntityWithoutLevelRenderer} for the ported 1.7.10
 * {@code IItemRenderer} family: draws the byte-identical original OBJ models through
 * {@link ClientItemObjMesh}. GL-only effects of the originals (custom first-person
 * projection/FOV, viewbob sway, smoke nodes, muzzle/laser flashes and gun-part animations)
 * have no 1.20.1 equivalent here and are dropped, as documented in
 * {@code merge/clientitems1/NOTES.md}; every static transform is applied literally.
 *
 * <p>When the OBJ resource is missing the mesh loads empty and the renderer falls back to
 * the item sprite quad ({@link #drawSprite}), so a missing asset degrades to the flat item
 * picture instead of crashing the client.</p>
 */
public abstract class ItemObjRenderer extends BlockEntityWithoutLevelRenderer {
    protected ItemObjRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    protected static ResourceLocation tex(String path) {
        return ResourceLocation.fromNamespaceAndPath(HbmPort.MOD_ID, path);
    }

    protected static VertexConsumer buffer(MultiBufferSource buffers, ResourceLocation texture) {
        return buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
    }

    /** 1.7.10 drew GUI items in pixels, origin at the top left of the slot, Y down. */
    protected static void legacyGuiSpace(PoseStack pose) {
        pose.translate(0D, 1D, 0.5D);
        pose.scale(1F / 16F, -1F / 16F, 1F / 16F);
    }

    /**
     * Moves the pose from the 1.20.1 third-person hand into the space a 1.7.10
     * {@code IItemRenderer} got for {@code EQUIPPED}: the player renderer's flat-item transform
     * followed by Forge's {@code renderEquippedItem}.
     */
    protected static void legacyThirdPersonSpace(PoseStack pose, boolean left) {
        float side = left ? -1F : 1F;
        pose.translate(0.5D, 0.5D, 0.5D);
        pose.translate(-side / 16D, -0.125D, 0.625D);
        pose.mulPose(Axis.YP.rotationDegrees(-180F));
        pose.mulPose(Axis.XP.rotationDegrees(90F));
        pose.translate(-side / 16D, 0.4375D, 0.0625D);
        pose.translate(0.25D, 0.1875D, -0.1875D);
        pose.scale(0.375F, 0.375F, 0.375F);
        pose.mulPose(Axis.ZP.rotationDegrees(60F));
        pose.mulPose(Axis.XP.rotationDegrees(-90F));
        pose.mulPose(Axis.ZP.rotationDegrees(20F));
        legacyEquippedItem(pose);
    }

    /** The same for {@code EQUIPPED_FIRST_PERSON}. */
    protected static void legacyFirstPersonSpace(PoseStack pose) {
        pose.translate(0.5D, 0.5D, 0.5D);
        pose.mulPose(Axis.YP.rotationDegrees(45F));
        pose.scale(0.4F, 0.4F, 0.4F);
        legacyEquippedItem(pose);
    }

    private static void legacyEquippedItem(PoseStack pose) {
        pose.translate(0D, -0.3D, 0D);
        pose.scale(1.5F, 1.5F, 1.5F);
        pose.mulPose(Axis.YP.rotationDegrees(50F));
        pose.mulPose(Axis.ZP.rotationDegrees(335F));
        pose.translate(-0.9375D, -0.0625D, 0D);
    }

    /** Undoes the resting hand offset: the original guns were placed in camera space. */
    protected static void cameraSpace(PoseStack pose, boolean left) {
        pose.translate(0.5D, 0.5D, 0.5D);
        pose.translate(left ? 0.56D : -0.56D, 0.52D, 0.72D);
    }

    /** Generated-model style sprite quad (front and back faces) used as the no-mesh fallback. */
    protected static void drawSprite(PoseStack pose, MultiBufferSource buffers, ResourceLocation texture,
            int light, int overlay) {
        var out = buffer(buffers, texture);
        var p = pose.last();
        // Front face (z = 15/16) and back face (z = 1/16), UVs covering the whole sprite.
        quad(p, out, light, overlay, 0F, 0F, 15F / 16F, 0F, 1F, 15F / 16F, 1F, 1F, 15F / 16F, 1F, 0F, 15F / 16F);
        quad(p, out, light, overlay, 1F, 0F, 1F / 16F, 0F, 0F, 1F / 16F, 0F, 1F, 1F / 16F, 1F, 1F, 1F / 16F);
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer out, int light, int overlay,
            float x0, float y0, float z0, float x1, float y1, float z1,
            float x2, float y2, float z2, float x3, float y3, float z3) {
        vertex(pose, out, light, overlay, x0, y0, z0, 0F, 1F);
        vertex(pose, out, light, overlay, x1, y1, z1, 1F, 1F);
        vertex(pose, out, light, overlay, x2, y2, z2, 1F, 0F);
        vertex(pose, out, light, overlay, x3, y3, z3, 0F, 0F);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, int light, int overlay,
            float x, float y, float z, float u, float v) {
        out.vertex(pose.pose(), x, y, z).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(overlay).uv2(light).normal(pose.normal(), 0F, 0F, 1F).endVertex();
    }

    /** The port equivalent of the original {@code ItemRenderWeaponBase} gun renderer. */
    public static final class Gun extends ItemObjRenderer {
        private final GunSpec spec;
        private boolean paInventory;
        private final GunAnimator animator = new GunAnimator();
        /** View-space matrix of the current first-person draw, for the muzzle flash. */
        private final org.joml.Matrix4f viewSpace = new org.joml.Matrix4f();

        public Gun(GunSpec spec) {
            this.spec = spec;
        }

        private ClientItemObjMesh mesh() {
            return ClientItemObjMesh.load(this.spec.model);
        }

        private ResourceLocation texture(boolean left) {
            return tex(left && this.spec.textureLeft != null ? this.spec.textureLeft : this.spec.texture);
        }

        private boolean loaded(ItemStack stack) {
            return this.spec.loadedPart != null && MagazineStandard.getMagCount(stack, 0) > 0;
        }

        private void drawParts(PoseStack pose, MultiBufferSource buffers, ItemStack stack,
                int light, int overlay, boolean left) {
            var mesh = this.mesh();
            if (mesh.isEmpty()) {
                drawSprite(pose, buffers, tex("textures/item/" + this.spec.id + ".png"), light, overlay);
                return;
            }
            boolean loaded = loaded(stack);
            ResourceLocation texture = this.spec.kind == GunSpec.Kind.FATMAN && loaded
                    && fatmanBalefire(stack)
                    ? tex("textures/models/weapons/fatman_balefire.png")
                    : this.texture(left);
            if (spec.kind == GunSpec.Kind.FIREEXT) {
                var type = stack.getItem() instanceof ItemGunBase gun && gun.getConfigCount() > 0
                        ? gun.getConfig(stack, 0).getReceivers(stack)[0].getMagazine(stack).getType(stack, null)
                        : null;
                String ammoId = type == null || type.ammoId == null ? "" : type.ammoId;
                if (spec.altTexture1 != null && ammoId.equals("ammo_fireext_foam")) {
                    texture = tex(spec.altTexture1);
                } else if (spec.altTexture2 != null && ammoId.equals("ammo_fireext_sand")) {
                    texture = tex(spec.altTexture2);
                }
            }
            var out = buffer(buffers, texture);
            if (this.spec.parts == null) {
                mesh.drawAll(pose.last(), out, light, overlay, -1);
                return;
            }
            if (this.spec.kind == GunSpec.Kind.PA_MELEE && this.spec.parts.length == 2) {
                boolean posed = this.animator.partPose(this.spec.parts[0], stack, pose);
                mesh.draw(this.spec.parts[0], pose.last(), out, light, overlay, -1);
                if (posed) pose.popPose();
                pose.pushPose();
                if (this.paInventory) {
                    pose.translate(7D, 1D, -1D);
                } else {
                    pose.translate(4D, 0D, 0D);
                }
                posed = this.animator.partPose(this.spec.parts[1], stack, pose);
                mesh.draw(this.spec.parts[1], pose.last(), out, light, overlay, -1);
                if (posed) pose.popPose();
                pose.popPose();
                return;
            }
            for (String part : this.spec.parts) {
                String name = part;
                if (left && this.spec.mirrorBase != null && part.equals(this.spec.mirrorBase)) {
                    name = this.spec.mirrorPart;
                }
                if (this.animator.hidesPart(name, stack)) continue;
                if (name.equals("Capacitor") && net.minecraft.core.registries.BuiltInRegistries.ITEM
                        .getKey(stack.getItem()).getPath().equals("gun_tesla_cannon")) {
                    drawTeslaCapacitors(pose, mesh, out, light, overlay, stack);
                    continue;
                }
                if (name.equals("Belt") && net.minecraft.core.registries.BuiltInRegistries.ITEM
                        .getKey(stack.getItem()).getPath().equals("gun_autoshotgun_sexy")) {
                    drawSexyBelt(pose, mesh, out, light, overlay, stack);
                    continue;
                }
                if (this.spec.kind == GunSpec.Kind.FATMAN && part.equals("Piston") && !loaded) {
                    pose.pushPose();
                    pose.translate(0D, 0D, 3D);
                    mesh.draw(name, pose.last(), out, light, overlay, -1);
                    pose.popPose();
                } else {
                    boolean posed = this.animator.partPose(name, stack, pose);
                    mesh.draw(name, pose.last(), out, light, overlay, -1);
                    if (posed) pose.popPose();
                }
            }
            if (loaded) {
                String extra = this.spec.loadedPart;
                boolean extraPosed = this.animator.partPose(extra, stack, pose);
                if (this.spec.kind == GunSpec.Kind.FATMAN) {
                    var nukeOut = buffer(buffers, fatmanBalefire(stack)
                            ? tex("textures/models/weapons/fatman_balefire.png")
                            : tex("textures/models/weapons/fatman_mininuke.png"));
                    mesh.draw(extra, pose.last(), nukeOut, light, overlay, -1);
                } else {
                    mesh.draw(extra, pose.last(), out, light, overlay, -1);
                }
                if (extraPosed) pose.popPose();
            }
        }

        /** The original tesla renderer draws up to eight capacitor segments around the spinning cog. */
        private void drawTeslaCapacitors(PoseStack pose, ClientItemObjMesh mesh, VertexConsumer out,
                int light, int overlay, ItemStack stack) {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            int slot = mc.player == null ? 0 : mc.player.getInventory().selected;
            String key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            double cogAngle = com.hbm.port.client.anim.GunAnimations
                    .getTransformation("CYCLE", slot, 0, key, net.minecraft.Util.getMillis())[2];
            int amount = GunAnimator.magazineCount(stack);
            pose.pushPose();
            pose.translate(0D, -1.625D, 0D);
            pose.mulPose(Axis.ZP.rotationDegrees((float) cogAngle));
            pose.translate(0D, 1.625D, 0D);
            for (int i = 0; i < Math.min(amount, 8); i++) {
                mesh.draw("Capacitor", pose.last(), out, light, overlay, -1);
                if (i < 4) {
                    pose.translate(0D, -1.625D, 0D);
                    pose.mulPose(Axis.ZP.rotationDegrees(-22.5F));
                    pose.translate(0D, 1.625D, 0D);
                } else {
                    if (i == 4) {
                        pose.translate(0D, -1.625D, 0D);
                        pose.mulPose(Axis.ZP.rotationDegrees((float) -cogAngle));
                        pose.translate(0D, 1.625D, 0D);
                        pose.translate(-cogAngle * 0.5D / 22.5D, 0D, 0D);
                    }
                    pose.translate(0.5D, 0D, 0D);
                }
            }
            pose.popPose();
        }

        /**
         * {@code ItemRenderSexy}'s procedural belt: the seven-shell chain, interpolated by the
         * reload and cycle buses, with one shell slot drawn per segment.
         */
        private void drawSexyBelt(PoseStack pose, ClientItemObjMesh mesh, VertexConsumer out,
                int light, int overlay, ItemStack stack) {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            int slot = mc.player == null ? 0 : mc.player.getInventory().selected;
            String key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            long now = net.minecraft.Util.getMillis();
            boolean reloading = ItemGunBase.getState(stack, 0) == ItemGunBase.GunState.RELOADING;
            boolean animating = com.hbm.port.client.anim.GunAnimations.get(slot, 0, key, now) != null;
            double beltValue = com.hbm.port.client.anim.GunAnimations
                    .getTransformation("BELT", slot, 0, key, now)[0];
            double cycleValue = com.hbm.port.client.anim.GunAnimations
                    .getTransformation("CYCLE", slot, 0, key, now)[0];
            double reloadProgress = reloading ? beltValue : 1D;
            double cycleProgress = (!animating || cycleValue == 0D) ? 1D : cycleValue;
            double[][] shells = com.hbm.port.weapon.GunPartAnimation.shellChain(reloadProgress);
            int shellAmount = GunAnimator.magazineCount(stack);
            for (int i = 0; i < shells.length - 1; i++) {
                double[] previous = shells[i];
                double[] next = shells[i + 1];
                double x = net.minecraft.util.Mth.lerp((float) cycleProgress, (float) previous[0], (float) next[0]);
                double y = net.minecraft.util.Mth.lerp((float) cycleProgress, (float) previous[1], (float) next[1]);
                double rot = net.minecraft.util.Mth.lerp((float) cycleProgress, (float) previous[2], (float) next[2]);
                pose.pushPose();
                pose.translate(x, 0.375D + y, 0D);
                pose.mulPose(Axis.ZP.rotationDegrees((float) rot));
                pose.translate(0D, -0.375D, 0D);
                mesh.draw("Belt", pose.last(), out, light, overlay, -1);
                if (shells.length - i < shellAmount + 2) {
                    mesh.draw("Shell", pose.last(), out, light, overlay, -1);
                }
                pose.popPose();
            }
        }

        private static boolean fatmanBalefire(ItemStack stack) {
            if (!(stack.getItem() instanceof ItemGunBase gun)) return false;
            var magazine = gun.getConfig(stack, 0).getReceivers(stack)[0].getMagazine(stack);
            return magazine != null && magazine.getType(stack, null) == Guns8Registration.NUKE_BALEFIRE;
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                MultiBufferSource buffers, int light, int overlay) {
            var spec = this.spec;
            boolean left = context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND
                    || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
            this.paInventory = context == ItemDisplayContext.GUI;
            pose.pushPose();
            if (spec.kind == GunSpec.Kind.FIREEXT) {
                fireExt(context, pose);
                drawParts(pose, buffers, stack, light, overlay, left);
                pose.popPose();
                return;
            }
            switch (context) {
                case FIRST_PERSON_RIGHT_HAND, FIRST_PERSON_LEFT_HAND -> firstPerson(stack, pose, left);
                case THIRD_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND -> thirdPerson(pose, left);
                case GUI -> gui(pose);
                case GROUND, FIXED -> {
                    pose.scale(0.125F, 0.125F, 0.125F);
                    pose.mulPose(Axis.YP.rotationDegrees(-90F));
                    if (spec.otherRotY != 0F) pose.mulPose(Axis.YP.rotationDegrees(spec.otherRotY));
                    if (spec.kind == GunSpec.Kind.PA_MELEE) paPose(pose, false);
                }
                default -> { }
            }
            drawParts(pose, buffers, stack, light, overlay, left);
            if ((context == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND || context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND)
                    && spec.kind != GunSpec.Kind.PA_MELEE && !mesh().isEmpty()) {
                animator.flash(spec, mesh(), viewSpace, pose, buffers, ItemGunBase.getIsAiming(stack), left);
            }
            pose.popPose();
        }

        private void firstPerson(ItemStack stack, PoseStack pose, boolean left) {
            var spec = this.spec;
            if (spec.kind == GunSpec.Kind.PA_MELEE) {
                paPose(pose, false);
                return;
            }
            // Original setupTransformsAndRender yaw (its projection/viewbob/sway are dropped).
            cameraSpace(pose, left);
            animator.apply(stack, pose, left, spec.fpScale);
            viewSpace.set(pose.last().pose());
            pose.mulPose(Axis.YP.rotationDegrees(180F));
            pose.translate(0D, 0D, spec.fpZ);
            boolean aiming = ItemGunBase.getIsAiming(stack);
            if (aiming) {
                pose.translate(spec.aimAx, spec.aimAy, spec.aimAz);
            } else {
                pose.translate(spec.aimSx, spec.aimSy, spec.aimSz);
            }
            if (aiming && spec.aimRotX != 0F) pose.mulPose(Axis.XP.rotationDegrees(spec.aimRotX));
            if (aiming && spec.aimRotZ != 0F) pose.mulPose(Axis.ZP.rotationDegrees(spec.aimRotZ));
            pose.scale(spec.fpScale, spec.fpScale, spec.fpScale);
            if (spec.fpRotY != 0F) pose.mulPose(Axis.YP.rotationDegrees(spec.fpRotY));
        }

        private void thirdPerson(PoseStack pose, boolean left) {
            var spec = this.spec;
            if (spec.kind == GunSpec.Kind.PA_MELEE) {
                paPose(pose, false);
                return;
            }
            boolean akimboLeft = left && spec.akimbo;
            legacyThirdPersonSpace(pose, left);
            pose.scale(0.125F, 0.125F, 0.125F);
            pose.mulPose(Axis.ZP.rotationDegrees(15F));
            pose.mulPose(Axis.YP.rotationDegrees(12.5F));
            pose.mulPose(Axis.XP.rotationDegrees(akimboLeft && !spec.tpAkimboNormalBase ? 10F : 15F));
            pose.translate(akimboLeft && !spec.tpAkimboNormalBase ? 5D : 3.5D, 0D, 0D);
            float[] t = akimboLeft && spec.tpAkimboTrans != null ? spec.tpAkimboTrans
                    : new float[] {spec.tpx, spec.tpy, spec.tpz};
            if (spec.tpTranslateFirst) {
                pose.translate(t[0], t[1], t[2]);
                pose.scale(spec.tpScale, spec.tpScale, spec.tpScale);
            } else {
                pose.scale(spec.tpScale, spec.tpScale, spec.tpScale);
                pose.translate(t[0], t[1], t[2]);
            }
            if (spec.tpRotY180) pose.mulPose(Axis.YP.rotationDegrees(180F));
            if (spec.otherRotY != 0F) pose.mulPose(Axis.YP.rotationDegrees(spec.otherRotY));
        }

        /** {@code setupInv} of the originals, run in their 1.7.10 GUI space. */
        private void gui(PoseStack pose) {
            var spec = this.spec;
            legacyGuiSpace(pose);
            pose.scale(1F, 1F, -1F);
            if (spec.kind == GunSpec.Kind.PA_MELEE) {
                pose.translate(8D, 8D, 0D);
                pose.scale(2.5F, 2.5F, 2.5F);
                pose.scale(0.3125F, 0.3125F, 0.3125F);
                pose.mulPose(Axis.ZP.rotationDegrees(135F));
                pose.mulPose(Axis.YP.rotationDegrees(135F));
                pose.translate(0D, -5.5D, 0D);
                pose.translate(-3.5D, 0D, 0D);
                return;
            }
            if (spec.invCustom) {
                pose.translate(8D, spec.invTy, 0D);
                pose.scale(spec.invScale, spec.invScale, spec.invScale);
                return;
            }
            pose.translate(8D, 8D, 0D);
            pose.mulPose(Axis.ZP.rotationDegrees(225F));
            pose.mulPose(Axis.YP.rotationDegrees(90F));
            pose.scale(spec.invScale, spec.invScale, spec.invScale);
            pose.mulPose(Axis.XP.rotationDegrees(25F));
            pose.mulPose(Axis.YP.rotationDegrees(spec.invRotY));
            pose.translate(spec.invx, spec.invy, spec.invz);
            if (spec.otherRotY != 0F) pose.mulPose(Axis.YP.rotationDegrees(spec.otherRotY));
        }

        /** Exact static transforms of the original {@code ItemRenderFireExt} (non-Sedna renderer). */
        private void fireExt(ItemDisplayContext context, PoseStack pose) {
            switch (context) {
                case FIRST_PERSON_RIGHT_HAND, FIRST_PERSON_LEFT_HAND -> {
                    legacyFirstPersonSpace(pose);
                    pose.mulPose(Axis.ZP.rotationDegrees(25F));
                    pose.translate(0.5D, -0.5D, -0.5D);
                    pose.mulPose(Axis.YP.rotationDegrees(80F));
                    pose.scale(0.35F, 0.35F, 0.35F);
                }
                case THIRD_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND -> {
                    legacyThirdPersonSpace(pose, context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND);
                    pose.scale(0.5F, 0.5F, 0.5F);
                    pose.mulPose(Axis.ZP.rotationDegrees(20F));
                    pose.mulPose(new org.joml.Quaternionf().rotationAxis(
                            (float) Math.toRadians(-5F), 0F, (float) Math.sqrt(0.5D), (float) Math.sqrt(0.5D)));
                    pose.mulPose(Axis.YP.rotationDegrees(10F));
                    pose.mulPose(Axis.XP.rotationDegrees(15F));
                    pose.translate(0.75D, -2.75D, 0.5D);
                }
                case GUI -> {
                    legacyGuiSpace(pose);
                    pose.scale(1F, 1F, -1F);
                    pose.translate(2D, 14D, 0D);
                    pose.mulPose(Axis.YP.rotationDegrees(-90F));
                    pose.mulPose(Axis.XP.rotationDegrees(-135F));
                    pose.mulPose(Axis.YP.rotationDegrees(System.currentTimeMillis() / 10L % 360L));
                    pose.scale(4.5F, 4.5F, -4.5F);
                }
                default -> pose.scale(0.3F, 0.3F, 0.3F);
            }
        }

        /** The PA-melee arms pose from {@code ItemRenderPAMelee.renderOther}. */
        private void paPose(PoseStack pose, boolean inventory) {
            var mesh = this.mesh();
            pose.scale(0.3125F, 0.3125F, 0.3125F);
            if (inventory) {
                pose.mulPose(Axis.ZP.rotationDegrees(135F));
                pose.mulPose(Axis.YP.rotationDegrees(135F));
                pose.translate(0D, -5.5D, 0D);
                pose.translate(-3.5D, 0D, 0D);
            } else {
                pose.mulPose(Axis.XP.rotationDegrees(90F));
                pose.translate(0D, -5.5D, 0D);
                pose.translate(-2D, 0D, 0D);
            }
        }
    }
}
