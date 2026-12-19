package com.hbm.port.client.items1;

import com.hbm.port.HbmPort;
import com.hbm.port.client.anim.BusAnimation;
import com.hbm.port.client.anim.BusAnimationKeyframe;
import com.hbm.port.client.anim.BusAnimationSequence;
import com.hbm.port.client.anim.GunAnimationData;
import com.hbm.port.client.anim.GunAnimations;
import com.hbm.port.weapon.GunPartAnimation;
import com.hbm.port.weapon.ItemGunBase;
import com.hbm.port.weapon.Receiver;
import com.hbm.port.weapon.ItemGunBase.GunAnimation;
import com.hbm.port.weapon.ItemGunBase.GunState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * First-person recoil, muzzle flash and reload motion, driven by the synced gun state machine.
 * One generic motion for every gun; the per-part Sedna animations of 1.7.10 are not ported.
 */
final class GunAnimator {
    private static final ResourceLocation PLUME = ResourceLocation.fromNamespaceAndPath(
            HbmPort.MOD_ID, "textures/models/weapons/lilmac_plume.png");
    private static final long FLASH_MS = 90;
    private static final float REACH = 7F;
    /** {@code XFactoryEnergy}'s standard RECOIL bus, now evaluated by the ported animation core. */
    private static final BusAnimation RECOIL = new BusAnimation().addBus("RECOIL",
            new BusAnimationSequence().addPos(0, 0, -1, 100, BusAnimationKeyframe.IType.SIN_DOWN)
                    .addPos(0, 0, 0, 250, BusAnimationKeyframe.IType.SIN_FULL));

    private static final class Hand {
        GunState state;
        GunAnimation anim;
        int timer;
        long shotAt = Long.MIN_VALUE / 2, frameAt;
        float reload;
    }

    /** Buses the original renderers apply as a translation of one named model part. */
    private static final java.util.Map<String, String> TRANSLATED_PARTS = java.util.Map.ofEntries(
            java.util.Map.entry("MAG", "Magazine"),
            java.util.Map.entry("SLIDE", "Slide"),
            java.util.Map.entry("STOCKFRONT", "StockFront"),
            java.util.Map.entry("STOCKBACK", "StockBack"),
            java.util.Map.entry("CLIP", "Clip"),
            java.util.Map.entry("BULLETS", "Bullets"),
            java.util.Map.entry("BULLET", "Bullet"),
            java.util.Map.entry("SHELL1", "Shell1"),
            java.util.Map.entry("SHELL2", "Shell2"),
            java.util.Map.entry("SHELL3", "Shell3"),
            java.util.Map.entry("SHELL4", "Shell4"));

    private final Hand[] hands = {new Hand(), new Hand()};
    private final Vector3f[] muzzles = new Vector3f[4];
    private int barrelAngle;
    private long spinAt;

    /**
     * Per-part motion, the port's first slice of the original {@code HbmAnimations} transforms.
     * The minigun's {@code Barrels} part spins around its local Z axis while the gun cycles. When
     * this returns true the caller must pop the pose after drawing the part.
     */
    boolean partPose(String part, ItemStack stack, PoseStack pose) {
        long now = Util.getMillis();
        int slot = net.minecraft.client.Minecraft.getInstance().player == null ? 0
                : net.minecraft.client.Minecraft.getInstance().player.getInventory().selected;
        String key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();

        if (part.equals("Barrels")) {
            double[] rotate = GunAnimations.getTransformation("ROTATE", slot, 0, key, now);
            float angle;
            if (rotate[2] != 0D) {
                angle = (float) rotate[2];
            } else {
                // Guns without a ported ROTATE bus keep the simple continuous spin while firing.
                float delta = Math.min((now - spinAt) / 1000F, 0.1F);
                spinAt = now;
                boolean firing = ItemGunBase.getState(stack, 0) == GunState.COOLDOWN;
                barrelAngle = GunPartAnimation.advanceSpin(barrelAngle, firing, delta);
                angle = barrelAngle;
            }
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(angle));
            return true;
        }
        if (part.equals("Stock")) {
            double[] stock = GunAnimations.getTransformation("STOCK", slot, 0, key, now);
            if (stock[0] == 0D && stock[1] == 0D && stock[2] == 0D) return false;
            pose.pushPose();
            if (key.endsWith(":gun_greasegun")) pose.translate(0D, 0D, (float) -stock[2]);
            else pose.translate((float) stock[0], (float) stock[1], (float) stock[2]);
            return true;
        }
        if (part.equals("Handle")) {
            double[] handle = GunAnimations.getTransformation("HANDLE", slot, 0, key, now);
            if (handle[0] == 0D) return false;
            pose.pushPose();
            pose.translate(0D, -1.4375D, -0.125D);
            pose.mulPose(Axis.XP.rotationDegrees((float) handle[0]));
            pose.translate(0D, 1.4375D, 0.125D);
            return true;
        }
        if (part.equals("Flap")) {
            double[] flap = GunAnimations.getTransformation("FLAP", slot, 0, key, now);
            if (flap[2] == 0D) return false;
            pose.pushPose();
            pose.translate(0D, 0.53125D, 0D);
            pose.mulPose(Axis.ZP.rotationDegrees((float) flap[2]));
            pose.translate(0D, -0.5125D, 0D);
            return true;
        }
        boolean shredder = key.endsWith(":gun_autoshotgun") || key.endsWith(":gun_autoshotgun_shredder");
        if (shredder && part.equals("Magazine")) {
            double[] mag = GunAnimations.getTransformation("MAG", slot, 0, key, now);
            double[] speen = GunAnimations.getTransformation("SPEEN", slot, 0, key, now);
            pose.pushPose();
            pose.translate((float) mag[0], (float) mag[1], (float) mag[2]);
            pose.translate(0D, -1D, -0.5D);
            pose.mulPose(Axis.XP.rotationDegrees((float) speen[0]));
            pose.translate(0D, 1D, 0.5D);
            return true;
        }
        if (shredder && part.equals("Shells")) {
            double[] mag = GunAnimations.getTransformation("MAG", slot, 0, key, now);
            double[] cycle = GunAnimations.getTransformation("CYCLE", slot, 0, key, now);
            pose.pushPose();
            pose.translate((float) mag[0], (float) mag[1], (float) mag[2]);
            pose.translate(0D, -1D, -0.5D);
            pose.mulPose(Axis.ZP.rotationDegrees((float) cycle[2]));
            pose.translate(0D, 1D, 0.5D);
            return true;
        }
        if (key.endsWith(":gun_autoshotgun_sexy")) {
            if (part.equals("RecoilSpring")) {
                double[] barrel = GunAnimations.getTransformation("BARREL", slot, 0, key, now);
                if (barrel[2] == 0D) return false;
                pose.pushPose();
                pose.translate(0D, 0D, -0.375D);
                pose.scale(1F, 1F, (float) (1D + 0.457247371D * barrel[2]));
                pose.translate(0D, 0D, 0.375D);
                return true;
            }
            if (part.equals("Hood")) {
                double[] hood = GunAnimations.getTransformation("HOOD", slot, 0, key, now);
                if (hood[0] == 0D) return false;
                pose.pushPose();
                pose.translate(0D, 0.4375D, -2.875D);
                pose.mulPose(Axis.XP.rotationDegrees((float) hood[0]));
                pose.translate(0D, -0.4375D, 2.875D);
                return true;
            }
            if (part.equals("Lever")) {
                double[] lever = GunAnimations.getTransformation("LEVER", slot, 0, key, now);
                if (lever[2] == 0D) return false;
                pose.pushPose();
                pose.translate(0D, 0.46875D, -6.875D);
                pose.mulPose(Axis.XP.rotationDegrees((float) (lever[2] * 60D)));
                pose.translate(0D, -0.46875D, 6.875D);
                return true;
            }
            if (part.equals("LockSpring")) {
                double[] lever = GunAnimations.getTransformation("LEVER", slot, 0, key, now);
                if (lever[2] == 0D) return false;
                pose.pushPose();
                pose.translate(0D, 0D, -6.75D);
                pose.scale(1F, 1F, (float) (1D - lever[2] * 0.25D));
                pose.translate(0D, 0D, 6.75D);
                return true;
            }
            if (part.equals("Magazine")) {
                double[] mag = GunAnimations.getTransformation("MAG", slot, 0, key, now);
                double[] magRot = GunAnimations.getTransformation("MAGROT", slot, 0, key, now);
                pose.pushPose();
                pose.translate((float) mag[0], (float) mag[1], (float) mag[2]);
                pose.translate(0D, -1D, 0D);
                pose.mulPose(Axis.ZP.rotationDegrees((float) magRot[2]));
                pose.translate(0D, 1D, 0D);
                return true;
            }
        }
        if (key.endsWith(":gun_maresleg")) {
            if (part.equals("Lever")) {
                double[] lever = GunAnimations.getTransformation("LEVER", slot, 0, key, now);
                if (lever[0] == 0D) return false;
                pose.pushPose();
                pose.translate(0D, 0.125D, -2.875D);
                pose.mulPose(Axis.XP.rotationDegrees((float) lever[0]));
                pose.translate(0D, -0.125D, 2.875D);
                return true;
            }
            if (part.equals("Shell")) {
                double[] shellValue = GunAnimations.getTransformation("SHELL", slot, 0, key, now);
                if (shellValue[0] == 0D && shellValue[1] == 0D && shellValue[2] == 0D) return false;
                pose.pushPose();
                pose.translate((float) shellValue[0], (float) shellValue[1] - 0.75F, (float) shellValue[2]);
                return true;
            }
        }
        if (key.endsWith(":gun_star_f") || key.endsWith(":gun_star_f_akimbo")) {
            if (part.equals("Hammer")) {
                double[] hammer = GunAnimations.getTransformation("HAMMER", slot, 0, key, now);
                if (hammer[0] == 0D) return false;
                pose.pushPose();
                pose.translate(0D, 1.75D, -4.25D);
                pose.mulPose(Axis.XP.rotationDegrees((float) (60D * (hammer[0] - 1D))));
                pose.translate(0D, -1.75D, 4.25D);
                return true;
            }
            if (part.equals("Mag") || part.equals("Bullet")) {
                double[] mag = GunAnimations.getTransformation("MAG", slot, 0, key, now);
                double[] bullet = GunAnimations.getTransformation("BULLET", slot, 0, key, now);
                pose.pushPose();
                pose.translate((float) mag[0], (float) mag[1], (float) mag[2]);
                if (part.equals("Bullet")) pose.translate((float) bullet[0], (float) bullet[1], (float) bullet[2]);
                return true;
            }
        }
        if (key.endsWith(":gun_hangman") && part.equals("Lid")) {
            double[] lid = GunAnimations.getTransformation("LID", slot, 0, key, now);
            return pivotRotate(pose, Axis.ZP, (float) lid[2], -2.1875D, -1.75D, 0D);
        }
        boolean doubleBarrel = key.endsWith(":gun_double_barrel") || key.endsWith(":gun_double_barrel_sacred_dragon");
        if (doubleBarrel && part.equals("Buckle")) {
            double[] buckle = GunAnimations.getTransformation("BUCKLE", slot, 0, key, now);
            if (buckle[1] == 0D) return false;
            pose.pushPose();
            pose.translate(0.75D, 0D, -0.6875D);
            pose.mulPose(Axis.YP.rotationDegrees((float) buckle[1]));
            pose.translate(-0.75D, 0D, 0.6875D);
            return true;
        }
        if (doubleBarrel && part.equals("Lever")) {
            double[] lever = GunAnimations.getTransformation("LEVER", slot, 0, key, now);
            if (lever[2] == 0D) return false;
            pose.pushPose();
            pose.translate(-0.3125D, 0.3125D, 0D);
            pose.mulPose(Axis.ZP.rotationDegrees((float) lever[2]));
            pose.translate(0.3125D, -0.3125D, 0D);
            return true;
        }
        if (doubleBarrel && part.equals("Shells")) {
            double[] shells = GunAnimations.getTransformation("SHELLS", slot, 0, key, now);
            double[] flip = GunAnimations.getTransformation("SHELL_FLIP", slot, 0, key, now);
            pose.pushPose();
            pose.translate((float) shells[0], (float) shells[1], (float) shells[2]);
            pose.translate(0D, 0D, -1D);
            pose.mulPose(Axis.XP.rotationDegrees((float) flip[0]));
            pose.translate(0D, 0D, 1D);
            return true;
        }
        if (key.endsWith(":gun_carbine") && part.equals("Bullet")) {
            double[] mag = GunAnimations.getTransformation("MAG", slot, 0, key, now);
            double[] rel = GunAnimations.getTransformation("REL", slot, 0, key, now);
            pose.pushPose();
            pose.translate((float) (mag[0] + rel[0]), (float) (mag[1] + rel[1]), (float) (mag[2] + rel[2]));
            return true;
        }
        if (key.endsWith(":gun_henry") || key.endsWith(":gun_henry_lincoln") || key.endsWith(":gun_henry_counter")) {
            if (part.equals("Sight")) {
                double[] sight = GunAnimations.getTransformation("SIGHT", slot, 0, key, now);
                return pivotRotate(pose, Axis.XP, (float) sight[0], 0D, 1.25D, -0.1875D);
            }
            if (part.equals("Hammer")) {
                double[] hammer = GunAnimations.getTransformation("HAMMER", slot, 0, key, now);
                return pivotRotate(pose, Axis.XP, (float) (-30D + hammer[0]), 0D, 0.625D, -3D);
            }
            if (part.equals("Lever")) {
                double[] lever = GunAnimations.getTransformation("LEVER", slot, 0, key, now);
                return pivotRotate(pose, Axis.XP, (float) lever[0], 0D, 0.25D, -2.3125D);
            }
            if (part.equals("Front")) {
                double[] twist = GunAnimations.getTransformation("TWIST", slot, 0, key, now);
                return pivotRotate(pose, Axis.ZP, (float) twist[2], 0D, 1D, 0D);
            }
            if (part.equals("Bullet")) {
                double[] bullet = GunAnimations.getTransformation("BULLET", slot, 0, key, now);
                pose.pushPose();
                pose.translate((float) bullet[0], (float) bullet[1], (float) (bullet[2] - 1D));
                return true;
            }
        }
        if (key.endsWith(":gun_g3")) {
            if (part.equals("Guide_And_Bolt")) {
                double[] bolt = GunAnimations.getTransformation("BOLT", slot, 0, key, now);
                if (bolt[2] == 0D) return false;
                pose.pushPose();
                pose.translate(0D, 0D, (float) bolt[2]);
                return true;
            }
            if (part.equals("Magazine")) {
                double[] mag = GunAnimations.getTransformation("MAG", slot, 0, key, now);
                double[] speen = GunAnimations.getTransformation("SPEEN", slot, 0, key, now);
                pose.pushPose();
                pose.translate((float) mag[0], (float) mag[1], (float) mag[2]);
                pose.translate(0D, -1.75D, -0.5D);
                pose.mulPose(Axis.ZP.rotationDegrees((float) speen[2]));
                pose.mulPose(Axis.YP.rotationDegrees((float) speen[1]));
                pose.translate(0D, 1.75D, 0.5D);
                return true;
            }
            if (part.equals("Handle")) {
                double[] handle = GunAnimations.getTransformation("HANDLE", slot, 0, key, now);
                double[] plug = GunAnimations.getTransformation("PLUG", slot, 0, key, now);
                if (handle[1] == 0D && handle[2] == 0D && plug[2] == 0D) return false;
                // Exact sequence of ItemRenderG3's handle block.
                pose.pushPose();
                pose.translate(0D, 0.625D, (float) plug[2]);
                pose.mulPose(Axis.ZP.rotationDegrees((float) handle[2]));
                pose.translate(0D, -0.625D, 0D);
                pose.translate(0D, 0.625D, 5.25D);
                pose.mulPose(Axis.ZP.rotationDegrees(22.5F));
                pose.mulPose(Axis.YP.rotationDegrees((float) handle[1]));
                pose.mulPose(Axis.ZP.rotationDegrees(-22.5F));
                pose.translate(0D, -0.625D, -5.25D);
                return true;
            }
        }
        if (key.endsWith(":gun_pepperbox")) {
            if (part.equals("Cylinder")) {
                double[] cylinder = GunAnimations.getTransformation("ROTATE", slot, 0, key, now);
                // The original rotates by the bus' X position value.
                if (cylinder[0] == 0D) return false;
                pose.pushPose();
                pose.mulPose(Axis.ZP.rotationDegrees((float) cylinder[0]));
                return true;
            }
            if (part.equals("Hammer")) {
                double[] hammer = GunAnimations.getTransformation("HAMMER", slot, 0, key, now);
                return pivotRotate(pose, Axis.XP, (float) hammer[0], 0D, 0.375D, -1.875D);
            }
            if (part.equals("Trigger")) {
                double[] trigger = GunAnimations.getTransformation("TRIGGER", slot, 0, key, now);
                if (trigger[0] == 0D) return false;
                pose.pushPose();
                pose.translate(0D, 0D, (float) (-trigger[0] * 0.5D));
                return true;
            }
            if (part.equals("Speedloader") || part.equals("Shot")) {
                double[] loader = GunAnimations.getTransformation("LOADER", slot, 0, key, now);
                if (loader[0] == 0D && loader[1] == 0D && loader[2] == 0D) return false;
                pose.pushPose();
                pose.translate((float) loader[0], (float) loader[1], (float) loader[2]);
                return true;
            }
        }
        if (key.endsWith(":gun_heavy_revolver") || key.endsWith(":gun_heavy_revolver_lilmac")
                || key.endsWith(":gun_debug")) {
            if (part.equals("Pivot")) {
                double[] flip = GunAnimations.getTransformation("RELOAD_CYLINDER", slot, 0, key, now);
                if (flip[0] == 0D) return false;
                pose.pushPose();
                pose.mulPose(Axis.XP.rotationDegrees((float) flip[0]));
                return true;
            }
            if (part.equals("Cylinder")) {
                double[] drum = GunAnimations.getTransformation("DRUM", slot, 0, key, now);
                if (drum[2] == 0D) return false;
                pose.pushPose();
                pose.translate(0D, 1.75D, 0D);
                pose.mulPose(Axis.XP.rotationDegrees((float) (drum[2] * -60D)));
                pose.translate(0D, -1.75D, 0D);
                return true;
            }
            if (part.equals("Hammer")) {
                double[] hammer = GunAnimations.getTransformation("HAMMER", slot, 0, key, now);
                return pivotRotate(pose, Axis.ZP, (float) (-30D + 30D * hammer[2]), 4D, 1.25D, 0D);
            }
            if (part.equals("Bullets") || part.equals("Casings")) {
                double[] bullets = GunAnimations.getTransformation("RELOAD_BULLETS", slot, 0, key, now);
                if (bullets[0] == 0D && bullets[1] == 0D && bullets[2] == 0D) return false;
                pose.pushPose();
                pose.translate((float) bullets[0], (float) bullets[1], (float) bullets[2]);
                return true;
            }
        }
        if (key.endsWith(":gun_light_revolver_atlas")) {
            if (part.equals("Barrel")) {
                double[] front = GunAnimations.getTransformation("FRONT", slot, 0, key, now);
                return pivotRotate(pose, Axis.XP, (float) front[2], 0D, 0D, 0D);
            }
            if (part.equals("Latch")) {
                double[] latch = GunAnimations.getTransformation("LATCH", slot, 0, key, now);
                return pivotRotate(pose, Axis.XP, (float) latch[2], 0D, 0D, 0D);
            }
            if (part.equals("Drum")) {
                double[] drum = GunAnimations.getTransformation("DRUM", slot, 0, key, now);
                double[] push = GunAnimations.getTransformation("DRUM_PUSH", slot, 0, key, now);
                pose.pushPose();
                pose.mulPose(Axis.ZP.rotationDegrees((float) (drum[2] * 60D)));
                pose.translate(0D, 0D, (float) push[2]);
                return true;
            }
            if (part.equals("Hammer")) {
                double[] hammer = GunAnimations.getTransformation("HAMMER", slot, 0, key, now);
                return pivotRotate(pose, Axis.XP, (float) (-45D + 45D * hammer[2]), 0D, 0D, 0D);
            }
        }
        if (key.endsWith(":gun_tesla_cannon") && part.equals("Cog")) {
            double[] cycle = GunAnimations.getTransformation("CYCLE", slot, 0, key, now);
            if (cycle[2] == 0D) return false;
            pose.pushPose();
            pose.translate(0D, -1.625D, 0D);
            pose.mulPose(Axis.ZP.rotationDegrees((float) cycle[2]));
            pose.translate(0D, 1.625D, 0D);
            return true;
        }
        if (key.endsWith(":gun_tau") && part.equals("Rotor")) {
            double[] rotate = GunAnimations.getTransformation("ROTATE", slot, 0, key, now);
            if (rotate[2] == 0D) return false;
            pose.pushPose();
            pose.translate(0D, -0.25D, 0D);
            pose.mulPose(Axis.ZP.rotationDegrees((float) rotate[2]));
            pose.translate(0D, 0.25D, 0D);
            return true;
        }
        if (key.endsWith(":gun_n_i_4_n_i") && (part.equals("Cylinder") || part.equals("CylinderHighlights"))) {
            double[] drum = GunAnimations.getTransformation("DRUM", slot, 0, key, now);
            if (drum[2] == 0D) return false;
            pose.pushPose();
            pose.translate(0D, 1.1875D, 0D);
            pose.mulPose(Axis.ZP.rotationDegrees((float) drum[2]));
            pose.translate(0D, -1.1875D, 0D);
            return true;
        }
        if (key.endsWith(":gun_fatman")) {
            if (part.equals("Handle")) {
                double[] handle = GunAnimations.getTransformation("HANDLE", slot, 0, key, now);
                if (handle[2] == 0D) return false;
                pose.pushPose();
                pose.translate(0D, 0D, (float) handle[2]);
                return true;
            }
            if (part.equals("Gauge")) {
                double[] gauge = GunAnimations.getTransformation("GAUGE", slot, 0, key, now);
                return pivotRotate(pose, Axis.ZP, (float) gauge[2], 0.4375D, -0.875D, 0D);
            }
            if (part.equals("Lid")) {
                double[] lid = GunAnimations.getTransformation("LID", slot, 0, key, now);
                return pivotRotate(pose, Axis.ZP, (float) lid[2], 0.25D, 0.125D, 0D);
            }
            if (part.equals("Piston")) {
                double[] piston = GunAnimations.getTransformation("PISTON", slot, 0, key, now);
                float z = (float) piston[2];
                if (magazineCount(stack) <= 0 && z == 0F) z = 3F;
                if (z == 0F) return false;
                pose.pushPose();
                pose.translate(0D, 0D, z);
                return true;
            }
            if (part.equals("MiniNuke")) {
                double[] nuke = GunAnimations.getTransformation("NUKE", slot, 0, key, now);
                if (nuke[0] == 0D && nuke[1] == 0D && nuke[2] == 0D) return false;
                pose.pushPose();
                pose.translate((float) nuke[0], (float) nuke[1], (float) nuke[2]);
                return true;
            }
        }
        if (key.endsWith(":gun_folly")) {
            if (part.equals("Barrel")) return translatedPose(pose, "RECOIL", slot, key, now);
            if (part.equals("Shell")) return translatedPose(pose, "SHELL", slot, key, now);
            if (part.equals("Cog")) {
                double[] breech = GunAnimations.getTransformation("BREECH", slot, 0, key, now);
                double[] screw = GunAnimations.getTransformation("SCREW", slot, 0, key, now);
                pose.pushPose();
                pose.translate((float) breech[0], (float) breech[1], (float) breech[2]);
                pose.translate(0D, 1D, 0D);
                pose.mulPose(Axis.ZP.rotationDegrees((float) screw[2]));
                pose.translate(0D, -1D, 0D);
                return true;
            }
            if (part.equals("Breech")) return translatedPose(pose, "BREECH", slot, key, now);
        }
        if (key.endsWith(":gun_panzerschreck") && part.equals("Rocket")) {
            return translatedPose(pose, "ROCKET", slot, key, now);
        }
        if (key.endsWith(":gun_quadro") && part.equals("Rockets")) {
            double[] push = GunAnimations.getTransformation("RELOAD_PUSH", slot, 0, key, now);
            if (push[0] == 0D && push[1] == 0D) return false;
            pose.pushPose();
            pose.translate(0D, -1D, 0D);
            pose.translate(0D, 3D, 0D);
            pose.mulPose(Axis.XP.rotationDegrees((float) (push[1] * 30D)));
            pose.translate(0D, -3D, 0D);
            pose.translate(0D, 0D, (float) (push[0] * 3D));
            return true;
        }
        if (key.endsWith(":gun_fliegerfaust") && (part.equals("Drum") || part.startsWith("Rocket"))) {
            double[] drum = GunAnimations.getTransformation("DRUM", slot, 0, key, now);
            double[] drumrot = GunAnimations.getTransformation("DRUMROT", slot, 0, key, now);
            pose.pushPose();
            pose.translate(0D, 0D, 2D);
            pose.translate((float) drum[0], (float) drum[1], (float) drum[2]);
            pose.translate(0D, 0D, -8.5D);
            pose.mulPose(Axis.XP.rotationDegrees((float) drumrot[0]));
            pose.translate(0D, 0D, 8.5D);
            return true;
        }
        if (key.endsWith(":gun_missile_launcher") || key.endsWith(":gun_missile_launcher_laser")) {
            if (part.equals("Front") || part.equals("Barrel") || part.equals("Missile")) {
                double[] open = GunAnimations.getTransformation("OPEN", slot, 0, key, now);
                double[] extra = GunAnimations.getTransformation(part.equals("Barrel") ? "BARREL"
                        : part.equals("Missile") ? "MISSILE" : "OPEN", slot, 0, key, now);
                pose.pushPose();
                pose.translate(0D, 0.25D, 1.6875D);
                pose.mulPose(Axis.XP.rotationDegrees((float) open[0]));
                pose.translate(0D, -0.25D, -1.6875D);
                if (!part.equals("Front")) {
                    pose.translate((float) extra[0], (float) extra[1], (float) extra[2]);
                }
                return true;
            }
        }
        if (key.endsWith(":gun_drill") && (part.startsWith("Piston") || part.equals("DrillBack")
                || part.equals("DrillFront"))) {
            double[] spin = GunAnimations.getTransformation("SPIN", slot, 0, key, now);
            double rot = spin[0];
            pose.pushPose();
            if (part.startsWith("Piston")) {
                int index = part.charAt(part.length() - 1) - '1';
                double phase = Math.PI * 2D * index / 3D;
                pose.translate(0D, Math.sin(rot * 5D * Math.PI / 180D + phase) * 0.125D - 0.125D, 0D);
            } else {
                pose.mulPose(Axis.ZP.rotationDegrees((float) (part.equals("DrillBack") ? -rot : rot)));
            }
            return true;
        }
        if (key.endsWith(":gun_flaregun")) {
            if (part.equals("Hammer")) {
                double[] hammer = GunAnimations.getTransformation("HAMMER", slot, 0, key, now);
                return pivotRotate(pose, Axis.XP, (float) (hammer[0] - 15D), 0D, 1.8125D, -4D);
            }
            if (part.equals("Barrel") || part.equals("Flare")) {
                double[] open = GunAnimations.getTransformation("OPEN", slot, 0, key, now);
                double[] shell = GunAnimations.getTransformation("SHELL", slot, 0, key, now);
                pose.pushPose();
                pose.translate(0D, 2.156D, 1.78D);
                pose.mulPose(Axis.XP.rotationDegrees((float) open[0]));
                pose.translate(0D, -2.156D, -1.78D);
                if (part.equals("Flare")) pose.translate((float) shell[0], (float) shell[1], (float) shell[2]);
                return true;
            }
        }
        if (key.endsWith(":gun_mk108")) {
            if (part.equals("Barrel")) {
                double[] barrel = GunAnimations.getTransformation("BARREL", slot, 0, key, now);
                if (barrel[2] == 0D) return false;
                pose.pushPose();
                pose.translate(0D, 0D, (float) (barrel[2] * 2D));
                return true;
            }
            if (part.equals("Lid")) {
                double[] lid = GunAnimations.getTransformation("LID", slot, 0, key, now);
                return pivotRotate(pose, Axis.XP, (float) lid[0], 0D, 0.6875D, -1D);
            }
            if (part.equals("Drum")) return translatedPose(pose, "DRUM", slot, key, now);
        }
        if (key.endsWith(":gun_amat")) {
            if (part.equals("Bolt")) {
                double[] turn = GunAnimations.getTransformation("BOLT_TURN", slot, 0, key, now);
                double[] pull = GunAnimations.getTransformation("BOLT_PULL", slot, 0, key, now);
                pose.pushPose();
                pose.translate(0D, 0.625D, 0D);
                pose.mulPose(Axis.ZP.rotationDegrees((float) turn[2]));
                pose.translate(0D, -0.625D, 0D);
                pose.translate(0D, 0D, (float) pull[2]);
                return true;
            }
            if (part.equals("BipodHingeLeft") || part.equals("BipodLeft")
                    || part.equals("BipodHingeRight") || part.equals("BipodRight")) {
                double[] bipod = GunAnimations.getTransformation("BIPOD", slot, 0, key, now);
                boolean right = part.endsWith("Right");
                pose.pushPose();
                pose.translate(right ? -0.3125D : 0.3125D, -0.625D, -1D);
                pose.mulPose(Axis.ZP.rotationDegrees((float) (right ? -bipod[1] : bipod[1])));
                pose.translate(right ? 0.3125D : -0.3125D, 0.625D, 1D);
                if (!part.startsWith("BipodHinge")) {
                    pose.translate(right ? -0.3125D : 0.3125D, -0.625D, -1D);
                    pose.mulPose(Axis.XP.rotationDegrees((float) bipod[0]));
                    pose.translate(right ? 0.3125D : -0.3125D, 0.625D, 1D);
                }
                return true;
            }
        }
        if (key.endsWith(":gun_bolter") && part.equals("Mag")) {
            return translatedPose(pose, "MAG", slot, key, now);
        }
        if (key.endsWith(":gun_pa_melee") && (part.equals("Leftarm") || part.equals("RightArm"))) {
            double equip = GunAnimations.getTransformation("EQUIP", slot, 0, key, now)[0];
            double swingRight = GunAnimations.getTransformation("SWINGRIGHT", slot, 0, key, now)[0];
            double swingLeft = GunAnimations.getTransformation("SWINGLEFT", slot, 0, key, now)[0];
            double sweepTurn = GunAnimations.getTransformation("SWEEPTURN", slot, 0, key, now)[0];
            double sweepCut = GunAnimations.getTransformation("SWEEPCUT", slot, 0, key, now)[0];
            double forwardTilt = 60D - 60D * equip;
            boolean left = part.equals("Leftarm");
            double swing = left ? swingLeft : swingRight;
            double other = left ? swingRight : swingLeft;
            double side = left ? 1D : -1D;
            pose.pushPose();
            pose.translate(side * 14D * swing + 4D * sweepTurn * (left ? -1D : 1D),
                    6D * sweepCut, 2D * swing + 8D * sweepCut);
            pose.mulPose(Axis.XP.rotationDegrees((float) (forwardTilt + other * 40D - 60D * sweepCut)));
            pose.translate(side * 3D, 0D, 0D);
            pose.translate(side * 6D, 8D, 0D);
            pose.mulPose(Axis.ZP.rotationDegrees((float) (side * 90D * swing)));
            pose.mulPose(Axis.YP.rotationDegrees((float) (side * 60D + side * 30D * swing - side * 90D * sweepTurn)));
            pose.translate(side * -6D, -8D, 0D);
            return true;
        }
        if (key.startsWith("hbm:gun_laser_pistol") && (part.equals("Latch") || part.equals("Battery"))) {
            double[] latch = GunAnimations.getTransformation("LATCH", slot, 0, key, now);
            double[] battery = GunAnimations.getTransformation("BATTERY", slot, 0, key, now);
            pose.pushPose();
            pose.translate(1.125D, 0D, -1.9125D);
            pose.mulPose(Axis.YP.rotationDegrees((float) latch[1]));
            pose.translate(-1.125D, 0D, 1.9125D);
            if (part.equals("Battery")) {
                pose.translate((float) battery[0], (float) battery[1], (float) battery[2]);
            }
            return true;
        }
        if (key.endsWith(":gun_lasrifle")) {
            if (part.equals("Lever")) {
                double[] lever = GunAnimations.getTransformation("LEVER", slot, 0, key, now);
                if (lever[0] == 0D) return false;
                pose.pushPose();
                pose.translate(0D, -0.375D, 2.375D);
                pose.mulPose(Axis.XP.rotationDegrees((float) lever[0]));
                pose.translate(0D, 0.375D, -2.375D);
                return true;
            }
            if (part.equals("Battery")) return translatedPose(pose, "MAG", slot, key, now);
        }
        for (java.util.Map.Entry<String, String> entry : TRANSLATED_PARTS.entrySet()) {
            if (!part.equals(entry.getValue())) continue;
            double[] transform = GunAnimations.getTransformation(entry.getKey(), slot, 0, key, now);
            if (transform[0] == 0D && transform[1] == 0D && transform[2] == 0D) return false;
            pose.pushPose();
            pose.translate((float) transform[0], (float) transform[1], (float) transform[2]);
            return true;
        }
        if (part.equals("Barrel")) {
            if (key.endsWith(":gun_liberator")) {
                double[] brk = GunAnimations.getTransformation("BREAK", slot, 0, key, now);
                if (brk[0] == 0D) return false;
                pose.pushPose();
                pose.translate(0D, -0.5D, 0.75D);
                pose.mulPose(Axis.XP.rotationDegrees((float) brk[0]));
                pose.translate(0D, 0.5D, -0.75D);
                return true;
            }
            if (key.endsWith(":gun_double_barrel") || key.endsWith(":gun_double_barrel_sacred_dragon")) {
                double[] barrel = GunAnimations.getTransformation("BARREL", slot, 0, key, now);
                if (barrel[0] == 0D) return false;
                pose.pushPose();
                pose.translate(0D, -0.4375D, -0.875D);
                pose.mulPose(Axis.XP.rotationDegrees((float) barrel[0]));
                pose.translate(0D, 0.4375D, 0.875D);
                return true;
            }
            if (key.endsWith(":gun_autoshotgun_sexy")) {
                double[] barrel = GunAnimations.getTransformation("BARREL", slot, 0, key, now);
                if (barrel[2] == 0D) return false;
                pose.pushPose();
                pose.translate(0D, 0D, (float) barrel[2]);
                return true;
            }
            return false;
        }
        if (part.equals("Latch")) {
            double[] latch = GunAnimations.getTransformation("LATCH", slot, 0, key, now);
            if (latch[0] == 0D) return false;
            pose.pushPose();
            pose.translate(0D, 1.15625D, 0.75D);
            pose.mulPose(Axis.XP.rotationDegrees((float) latch[0]));
            pose.translate(0D, -1.15625D, -0.75D);
            return true;
        }
        if (part.equals("Bolt")) {
            double[] turn = GunAnimations.getTransformation("BOLT_TURN", slot, 0, key, now);
            double[] pull = GunAnimations.getTransformation("BOLT_PULL", slot, 0, key, now);
            if (turn[2] == 0D && pull[2] == 0D) return false;
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees((float) turn[2]));
            pose.translate(0D, 0D, (float) pull[2]);
            return true;
        }
        // Last resort: a bus with exactly the part's name, applied like the original
        // HbmAnimations.applyRelevantTransformation (rotMode included).
        return applyBus(pose, part, slot, 0, key, now);
    }

    /**
     * Whole-gun motion in item space. The bus values are model units, so translations are
     * multiplied by the gun's model scale exactly like the original renderers, which apply them
     * after {@code glScaled(scale)}.
     */
    void apply(ItemStack stack, PoseStack pose, boolean left, float modelScale) {
        Hand hand = hands[left ? 1 : 0];
        long now = Util.getMillis();
        GunState state = ItemGunBase.getState(stack, 0);
        int timer = ItemGunBase.getTimer(stack, 0);
        boolean fresh = hand.state != null && now - hand.frameAt < 500;
        int slot = net.minecraft.client.Minecraft.getInstance().player == null ? 0
                : net.minecraft.client.Minecraft.getInstance().player.getInventory().selected;
        String key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        String path = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        int rail = left ? 1 : 0;
        GunAnimation lastAnim = ItemGunBase.getLastAnim(stack, 0);
        if (fresh && hand.state != state) {
            if (state == GunState.DRAWING) start(slot, rail, key, path, GunAnimationData.EQUIP, stack);
            if (state == GunState.RELOADING) start(slot, rail, key, path, GunAnimationData.RELOAD, stack);
            if (state == GunState.JAMMED) start(slot, rail, key, path, "JAMMED", stack);
            if (state == GunState.COOLDOWN) start(slot, rail, key, path,
                    lastAnim == GunAnimation.CYCLE_DRY ? GunAnimationData.CYCLE_DRY : GunAnimationData.CYCLE, stack);
        }
        // The reload decider cycles through RELOAD_CYCLE and ends on RELOAD_END.
        if (fresh && state == GunState.RELOADING && hand.anim != lastAnim) {
            if (lastAnim == GunAnimation.RELOAD_CYCLE) start(slot, rail, key, path, "RELOAD_CYCLE", stack);
            if (lastAnim == GunAnimation.RELOAD_END) start(slot, rail, key, path, "RELOAD_END", stack);
        }
        if (fresh && state == GunState.COOLDOWN && (hand.state != GunState.COOLDOWN || timer > hand.timer)
                && ItemGunBase.getLastAnim(stack, 0) != GunAnimation.CYCLE_DRY) {
            hand.shotAt = now;
        }
        float target = state == GunState.RELOADING ? 1F : 0F;
        float step = fresh ? 1F - (float) Math.exp(-(now - hand.frameAt) / 90D) : 1F;
        hand.reload += (target - hand.reload) * step;
        hand.state = state;
        hand.timer = timer;
        hand.anim = lastAnim;
        hand.frameAt = now;

        double[] recoil = GunAnimations.getTransformation("RECOIL", slot, rail, key, now);
        float scale = ItemGunBase.getIsAiming(stack) ? 0.5F : 1F;
        pose.translate((float) recoil[0] * modelScale * scale, (float) recoil[1] * modelScale * scale,
                (float) recoil[2] * modelScale * scale);
        double[] equip = GunAnimations.getTransformation("EQUIP", slot, rail, key, now);
        if (equip[0] != 0D) {
            // The original renderers rotate EQUIP around their own model-space pivot.
            double[] pivot = com.hbm.port.weapon.GunPartAnimation.equipPivot(path);
            pose.translate(pivot[0] * modelScale, pivot[1] * modelScale, pivot[2] * modelScale);
            applyRotation(pose, equip, com.hbm.port.weapon.GunPartAnimation.equipAxis(path),
                    com.hbm.port.weapon.GunPartAnimation.equipSign(path));
            pose.translate(-pivot[0] * modelScale, -pivot[1] * modelScale, -pivot[2] * modelScale);
        }
        double[] lift = GunAnimations.getTransformation("LIFT", slot, rail, key, now);
        if (lift[0] != 0D) {
            double[] pivot = com.hbm.port.weapon.GunPartAnimation.liftPivot(path);
            pose.translate(pivot[0] * modelScale, pivot[1] * modelScale, pivot[2] * modelScale);
            applyRotation(pose, lift, 0, 1D);
            pose.translate(-pivot[0] * modelScale, -pivot[1] * modelScale, -pivot[2] * modelScale);
        }
        if (key.endsWith(":gun_bolter")) {
            double[] tilt = GunAnimations.getTransformation("TILT", slot, rail, key, now);
            if (tilt[0] != 0D) pose.mulPose(Axis.XP.rotationDegrees((float) tilt[0]));
        }
        double[] yeet = GunAnimations.getTransformation("YEET", slot, rail, key, now);
        if (yeet[1] != 0D) pose.translate(0D, (float) yeet[1] * modelScale, 0D);
        double[] speen = GunAnimations.getTransformation("SPEEN", slot, rail, key, now);
        boolean speenOnPart = key.endsWith(":gun_autoshotgun") || key.endsWith(":gun_autoshotgun_shredder");
        if (hasRotation(speen)) applyRotation(pose, speen, 0, 1); // real rotation channels use rotMode
        // The shredder animates SPEEN on its magazine, handled in partPose.
        else if (speen[0] != 0D && !speenOnPart) pose.mulPose(Axis.XP.rotationDegrees((float) speen[0]));
        double[] turn = GunAnimations.getTransformation("TURN", slot, rail, key, now);
        if (!ItemGunBase.getIsAiming(stack)) {
            if (hasRotation(turn)) {
                applyRotation(pose, turn, 2, 1);
            } else {
                // Different renderers rotate around Z (Henry, greasegun) or Y (double barrel, hangman).
                if (turn[2] != 0D) pose.mulPose(Axis.ZP.rotationDegrees((float) turn[2]));
                if (turn[1] != 0D) pose.mulPose(Axis.YP.rotationDegrees((float) turn[1]));
            }
        }
        double[] flip = GunAnimations.getTransformation("FLIP", slot, rail, key, now);
        if (flip[0] != 0D) pose.mulPose(Axis.XP.rotationDegrees((float) flip[0]));
        if (key.endsWith(":gun_drill")) {
            double[] deploy = GunAnimations.getTransformation("DEPLOY", slot, rail, key, now);
            if (deploy[0] != 0D) pose.translate(0D, 0D, (float) deploy[0] * modelScale);
        }
        if (key.endsWith(":gun_fliegerfaust")) {
            double[] reload = GunAnimations.getTransformation("RELOAD", slot, rail, key, now);
            if (reload[0] != 0D) pose.mulPose(Axis.XP.rotationDegrees((float) reload[0]));
        }
        if (key.endsWith(":gun_quadro")) {
            double[] reload = GunAnimations.getTransformation("RELOAD_ROTATE", slot, rail, key, now);
            if (reload[2] != 0D) pose.mulPose(Axis.XP.rotationDegrees((float) reload[2]));
        }
        if (key.endsWith(":gun_panzerschreck")) {
            double[] reload = GunAnimations.getTransformation("RELOAD", slot, rail, key, now);
            if (reload[0] != 0D) pose.mulPose(Axis.XP.rotationDegrees((float) reload[0]));
        }
        if (key.endsWith(":gun_coilgun")) {
            double[] coil = GunAnimations.getTransformation("RELOAD", slot, rail, key, now);
            if (coil[0] != 0D) {
                // ItemRenderCoilgun pivots the reload rotation at x = -2.5.
                pose.translate(-2.5D * modelScale, 0D, 0D);
                pose.mulPose(Axis.ZP.rotationDegrees((float) (coil[0] * -45D)));
                pose.translate(2.5D * modelScale, 0D, 0D);
            }
        }
        if (key.endsWith(":gun_folly")) {
            double[] load = GunAnimations.getTransformation("LOAD", slot, rail, key, now);
            if (load[0] != 0D) {
                // ItemRenderFolly rotates LOAD around (0, -2, -2) in model space.
                pose.translate(0D, -2D * modelScale, -2D * modelScale);
                pose.mulPose(Axis.XP.rotationDegrees((float) load[0]));
                pose.translate(0D, 2D * modelScale, 2D * modelScale);
            }
        }
        double[] roll = GunAnimations.getTransformation("ROLL", slot, rail, key, now);
        if (hasRotation(roll)) applyRotation(pose, roll, 2, 1);
        else if (roll[2] != 0D) pose.mulPose(Axis.ZP.rotationDegrees((float) roll[2]));
        double[] stab = GunAnimations.getTransformation("STAB", slot, rail, key, now);
        if (stab[0] != 0D || stab[1] != 0D || stab[2] != 0D) {
            pose.translate((float) stab[0] * modelScale, (float) stab[1] * modelScale, (float) stab[2] * modelScale);
        }
        if (hand.reload > 0.001F) {
            float r = hand.reload;
            pose.translate((left ? 0.05F : -0.05F) * r, -0.16F * r, 0F);
            pose.mulPose(Axis.XP.rotationDegrees(-22F * r));
            pose.mulPose(Axis.ZP.rotationDegrees((left ? -28F : 28F) * r));
        }
    }

    /** Parts the original conditionally skips, e.g. the chambered bullet when the bus moves it away. */
    boolean hidesPart(String part, ItemStack stack) {
        long now = Util.getMillis();
        int slot = net.minecraft.client.Minecraft.getInstance().player == null ? 0
                : net.minecraft.client.Minecraft.getInstance().player.getInventory().selected;
        String key = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        String bus = part.equals("Bullet") ? "BULLET" : part.equals("Bullets") ? "BULLETS" : null;
        if (bus != null) {
            if (GunAnimations.getTransformation(bus, slot, 0, key, now)[0] == 1D) return true;
            // The bolter hides its chambered bullet when the magazine bus marks it seated.
            return part.equals("Bullet") && key.endsWith(":gun_bolter")
                    && GunAnimations.getTransformation("MAG", slot, 0, key, now)[2] == 1D;
        }
        if (part.equals("Shot")) return GunAnimations.getTransformation("SHOT", slot, 0, key, now)[0] == 0D;
        if (part.startsWith("Rocket") && part.length() > "Rocket".length()) {
            int number;
            try {
                number = Integer.parseInt(part.substring("Rocket".length()));
            } catch (NumberFormatException e) {
                return false;
            }
            double unloading = GunAnimations.getTransformation("UNLOADING", slot, 0, key, now)[0];
            int visible = unloading > 0D ? magazineCount(stack) : 9;
            return number > visible;
        }
        if (part.equals("Bullets")) {
            return GunAnimations.getTransformation("RELOAD_BULLETS_CON", slot, 0, key, now)[0] == 1D;
        }
        if (part.equals("Speedloader")) {
            double[] loader = GunAnimations.getTransformation("LOADER", slot, 0, key, now);
            return loader[0] == 0D && loader[1] == 0D && loader[2] == 0D;
        }
        return false;
    }

    /**
     * Applies the rotation of one bus. When the bus carries real rotation channels they are
     * applied in the bus' rotMode order; otherwise the 1.7.10 habit of storing the angle in the
     * position channels and reading a fixed axis is kept (X for EQUIP/LIFT).
     */
    /** True when the bus carries real rotation channels (as opposed to the position quirk). */
    private static boolean hasRotation(double[] transform) {
        return transform[3] != 0D || transform[4] != 0D || transform[5] != 0D;
    }

    private static void applyRotation(PoseStack pose, double[] transform, int fallbackAxis, double sign) {
        if (transform[3] != 0D || transform[4] != 0D || transform[5] != 0D) {
            for (int axis : new int[]{(int) transform[12], (int) transform[13], (int) transform[14]}) {
                float degrees = (float) transform[3 + axis];
                if (degrees == 0F) continue;
                pose.mulPose((axis == 0 ? Axis.XP : axis == 1 ? Axis.YP : Axis.ZP).rotationDegrees(degrees));
            }
        } else if (transform[0] != 0D) {
            Axis axis = fallbackAxis == 0 ? Axis.XP : fallbackAxis == 1 ? Axis.YP : Axis.ZP;
            pose.mulPose(axis.rotationDegrees((float) (transform[0] * sign)));
        }
    }

    /**
     * The port of {@code HbmAnimations.applyRelevantTransformation}: translation, rotation in
     * the bus' rotMode order, pivot offset and scale. Returns true when it pushed a pose.
     */
    private static boolean applyBus(PoseStack pose, String bus, int slot, int rail, String key, long now) {
        double[] t = GunAnimations.getTransformation(bus, slot, rail, key, now);
        boolean moved = false;
        for (int i = 0; i < 9; i++) {
            if (t[i] != (i >= 6 ? 1D : 0D)) { moved = true; break; }
        }
        if (!moved) return false;
        pose.pushPose();
        pose.translate(t[0], t[1], t[2]);
        for (int axis : new int[]{(int) t[12], (int) t[13], (int) t[14]}) {
            float degrees = (float) t[3 + axis];
            if (degrees == 0F) continue;
            pose.mulPose((axis == 0 ? Axis.XP : axis == 1 ? Axis.YP : Axis.ZP).rotationDegrees(degrees));
        }
        pose.translate(-t[9], -t[10], -t[11]);
        pose.scale((float) t[6], (float) t[7], (float) t[8]);
        return true;
    }

    /** Pushes a translation taken from one bus; returns true when it pushed. */
    private static boolean translatedPose(PoseStack pose, String bus, int slot, String key, long now) {
        double[] transform = GunAnimations.getTransformation(bus, slot, 0, key, now);
        if (transform[0] == 0D && transform[1] == 0D && transform[2] == 0D) return false;
        pose.pushPose();
        pose.translate((float) transform[0], (float) transform[1], (float) transform[2]);
        return true;
    }

    /** Pushes a pose rotated around a model-space pivot; returns true when it pushed. */
    private static boolean pivotRotate(PoseStack pose, Axis axis, float degrees,
            double pivotX, double pivotY, double pivotZ) {
        if (degrees == 0F) return false;
        pose.pushPose();
        pose.translate(pivotX, pivotY, pivotZ);
        pose.mulPose(axis.rotationDegrees(degrees));
        pose.translate(-pivotX, -pivotY, -pivotZ);
        return true;
    }

    /** Rounds left in the first receiver, used by the magazine-aware bullet buses. */
    static int magazineCount(ItemStack stack) {
        if (!(stack.getItem() instanceof ItemGunBase gun)) return 0;
        net.minecraft.world.entity.player.Player player = net.minecraft.client.Minecraft.getInstance().player;
        Receiver[] receivers = gun.getConfig(stack, 0).getReceivers(stack);
        if (player == null || receivers.length == 0) return 0;
        return receivers[0].getMagazine(stack).getAmount(stack, player.getInventory());
    }

    /** Starts the original animation for this gun, or the generic recoil for a plain cycle. */
    private static void start(int slot, int rail, String key, String path, String type, ItemStack stack) {
        long now = Util.getMillis();
        int ammo = type.equals(GunAnimationData.RELOAD_END)
                ? ItemGunBase.getAmountBeforeReload(stack, 0) : magazineCount(stack);
        BusAnimation animation;
        if (path.equals("gun_drill")) {
            // The original continues from the current DEPLOY/SPEED/SPIN state instead of rest.
            animation = GunAnimationData.drillAnimation(type,
                    GunAnimations.getTransformation("DEPLOY", slot, rail, key, now)[0],
                    GunAnimations.getTransformation("SPEED", slot, rail, key, now)[0],
                    GunAnimations.getTransformation("SPIN", slot, rail, key, now)[0]);
        } else {
            animation = GunAnimationData.forGun(path, type, ItemGunBase.getIsAiming(stack), ammo);
        }
        if (animation != null) GunAnimations.start(slot, rail, key, animation, false, now);
        else if (type.equals(GunAnimationData.CYCLE)) GunAnimations.start(slot, rail, key, RECOIL, false, now);
    }

    void flash(GunSpec spec, ClientItemObjMesh mesh, Matrix4f viewSpace, PoseStack pose,
            MultiBufferSource buffers, boolean aiming, boolean left) {
        long age = Util.getMillis() - hands[left ? 1 : 0].shotAt;
        if (age < 0 || age >= FLASH_MS || !hasFlash(spec.id)) return;
        int slot = (aiming ? 2 : 0) + (left ? 1 : 0);
        if (muzzles[slot] == null) {
            muzzles[slot] = findMuzzle(spec, mesh, new Matrix4f(viewSpace).invert().mul(pose.last().pose()));
        }
        Vector3f m = muzzles[slot];
        float grow = 0.55F + 0.45F * age / FLASH_MS;
        float depth = Math.max(0.4F, -m.z);
        float w = 0.11F * grow * depth, l = 0.38F * grow * depth;
        VertexConsumer out = buffers.getBuffer(RenderType.eyes(PLUME));
        Matrix4f at = viewSpace;
        plane(out, at, pose, m, w, 0F, l);
        plane(out, at, pose, m, 0F, w, l);
        // Seen from behind the gun the two planes are nearly edge on, so add one facing the camera.
        float[][] front = {{m.x - w, m.y - w, m.z, 1F, 1F}, {m.x + w, m.y - w, m.z, 0F, 1F},
                {m.x + w, m.y + w, m.z, 0F, 0F}, {m.x - w, m.y + w, m.z, 1F, 0F}};
        for (float[] corner : front) vertex(out, at, pose, corner);
    }

    private static boolean hasFlash(String id) {
        return !id.contains("drill") && !id.contains("chemthrower") && !id.contains("flamer") && !id.contains("charge_thrower");
    }

    /**
     * The barrel end is the point of the posed model that appears closest to the crosshair.
     * Some models park spare parts far ahead of the gun, so only points within reach count.
     */
    private static Vector3f findMuzzle(GunSpec spec, ClientItemObjMesh mesh, Matrix4f toView) {
        Vector3f best = new Vector3f(0.25F, -0.2F, -1F);
        float[] offCentre = {Float.MAX_VALUE};
        forEachPoint(spec, mesh, p -> {
            Vector3f v = toView.transformPosition(p[0], p[1], p[2], new Vector3f());
            if (v.z > -0.1F || v.z < -REACH) return;
            float d = (v.x * v.x + v.y * v.y) / (v.z * v.z);
            if (d < offCentre[0]) {
                offCentre[0] = d;
                best.set(v);
            }
        });
        return best;
    }

    private static void forEachPoint(GunSpec spec, ClientItemObjMesh mesh, java.util.function.Consumer<float[]> action) {
        if (spec.parts == null) mesh.forEachPoint(null, action);
        else for (String part : spec.parts) mesh.forEachPoint(part, action);
    }

    private static void plane(VertexConsumer out, Matrix4f at, PoseStack pose, Vector3f m, float wx, float wy, float l) {
        float back = l * 0.15F;
        float[][] corners = {
                {m.x - wx, m.y - wy, m.z + back, 1F, 1F}, {m.x + wx, m.y + wy, m.z + back, 0F, 1F},
                {m.x + wx, m.y + wy, m.z - l, 0F, 0F}, {m.x - wx, m.y - wy, m.z - l, 1F, 0F}};
        for (int i = 0; i < 4; i++) vertex(out, at, pose, corners[i]);
        for (int i = 3; i >= 0; i--) vertex(out, at, pose, corners[i]);
    }

    private static void vertex(VertexConsumer out, Matrix4f at, PoseStack pose, float[] c) {
        out.vertex(at, c[0], c[1], c[2]).color(-1).uv(c[3], c[4]).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(0xF000F0).normal(pose.last().normal(), 0F, 1F, 0F).endVertex();
    }
}
