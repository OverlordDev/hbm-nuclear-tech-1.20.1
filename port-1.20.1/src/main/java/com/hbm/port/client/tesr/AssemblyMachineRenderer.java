package com.hbm.port.client.tesr;

import com.hbm.port.machine.assembly.AssemblyEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of {@code RenderAssemblyMachine}: Base, Frame when something is built on top, the turning
 * ring and both striking arms. The animation state of the 1.7.10 tile entity was client-only and
 * lives here; it advances once per game tick while the machine processes. The floating recipe
 * icon is not ported.
 */
final class AssemblyMachineRenderer extends Render3BaseRenderer<AssemblyEntity> {
    private static final TesrObjMesh MESH = TesrObjMesh.get("models/machines/assembly_machine.obj");
    private static final ResourceLocation TEX = tex("textures/models/machines/assembly_machine.png");

    private final Map<AssemblyEntity, Animation> animations = new WeakHashMap<>();

    @Override
    public void render(AssemblyEntity tile, float partial, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        Animation anim = this.animations.computeIfAbsent(tile, t -> new Animation());
        if (tile.getLevel() != null) anim.advance(tile.getLevel().getGameTime(), tile.didProcess());

        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        rotY(pose, 90);
        faceY(pose, horizontalFacing(tile.getBlockState()), 0, 180, 90, 270);
        part(MESH, "Base", pose, buffers, TEX, light, overlay);
        if (blockAbove(tile, 3)) part(MESH, "Frame", pose, buffers, TEX, light, overlay);

        rotY(pose, lerp(anim.prevRing, anim.ring, partial));
        part(MESH, "Ring", pose, buffers, TEX, light, overlay);
        arm(anim.arms[0].positions(partial), 1, "1", pose, buffers, light, overlay);
        arm(anim.arms[1].positions(partial), -1, "2", pose, buffers, light, overlay);
        pose.popPose();
    }

    private static void arm(double[] at, int side, String suffix, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        pose.pushPose();
        pivot(pose, 1.625, 0.9375 * side, at[0] * side);
        part(MESH, "ArmLower" + suffix, pose, buffers, TEX, light, overlay);
        pivot(pose, 2.375, 0.9375 * side, at[1] * side);
        part(MESH, "ArmUpper" + suffix, pose, buffers, TEX, light, overlay);
        pivot(pose, 2.375, 0.4375 * side, at[2] * side);
        part(MESH, "Head" + suffix, pose, buffers, TEX, light, overlay);
        pose.translate(0, at[3], 0);
        part(MESH, "Spike" + suffix, pose, buffers, TEX, light, overlay);
        pose.popPose();
    }

    private static void pivot(PoseStack pose, double y, double z, double degrees) {
        pose.translate(0, y, z);
        rotX(pose, degrees);
        pose.translate(0, -y, -z);
    }

    private static final class Animation {
        final Arm[] arms = {new Arm(), new Arm()};
        final Random random = new Random();
        double ring, prevRing, ringTarget, ringSpeed;
        int ringDelay;
        long lastTick = Long.MIN_VALUE;

        void advance(long gameTime, boolean working) {
            if (this.lastTick == Long.MIN_VALUE) this.lastTick = gameTime;
            long steps = Math.min(5L, gameTime - this.lastTick);
            this.lastTick = gameTime;
            for (long i = 0; i < steps; i++) tick(working);
        }

        private void tick(boolean working) {
            for (Arm arm : this.arms) {
                System.arraycopy(arm.angles, 0, arm.previous, 0, 4);
                if (working) arm.update();
                else arm.returnToRest();
            }
            this.prevRing = this.ring;
            if (!working) return;
            if (this.ring != this.ringTarget) {
                if (Math.abs(this.ringTarget - this.ring) <= this.ringSpeed) this.ring = this.ringTarget;
                if (this.ringTarget > this.ring) this.ring += this.ringSpeed;
                if (this.ringTarget < this.ring) this.ring -= this.ringSpeed;
                if (this.ringTarget == this.ring) {
                    double sub = this.ringTarget >= 360 ? -360D : 360D;
                    this.ringTarget += sub;
                    this.ring += sub;
                    this.prevRing += sub;
                    this.ringDelay = 20 + this.random.nextInt(21);
                }
            } else {
                if (this.ringDelay > 0) this.ringDelay--;
                if (this.ringDelay <= 0) {
                    this.ringTarget += (this.random.nextDouble() * 2 - 1) * 135;
                    this.ringSpeed = 10D + this.random.nextDouble() * 5D;
                }
            }
        }
    }

    private static final class Arm {
        private static final double[][] POSITIONS = {
                {45, -15, -5}, {15, 15, -15}, {25, 10, -15}, {30, 0, -10}, {70, -10, -25}};

        final double[] angles = new double[4];
        final double[] previous = new double[4];
        final double[] targets = new double[4];
        final double[] speed = new double[4];
        final Random random = new Random();
        int state;
        int delay;

        void returnToRest() {
            for (int i = 0; i < 4; i++) this.targets[i] = 0;
            for (int i = 0; i < 3; i++) this.speed[i] = 3;
            this.speed[3] = 0.25;
            this.state = 2;
            move();
        }

        void update() {
            this.speed[0] = this.speed[1] = this.speed[2] = 15;
            this.speed[3] = 0.5;
            if (this.delay > 0) {
                this.delay--;
                return;
            }
            if (!move()) return;
            switch (this.state) {
                case 0 -> {
                    this.delay = 2;
                    this.state = 1;
                    this.targets[3] = -0.75D;
                }
                case 1 -> {
                    this.state = 2;
                    this.targets[3] = 0D;
                }
                default -> {
                    this.delay = 2 + this.random.nextInt(5);
                    double[] next = POSITIONS[this.random.nextInt(POSITIONS.length)];
                    System.arraycopy(next, 0, this.targets, 0, 3);
                    this.state = 0;
                }
            }
        }

        /** @return true when every joint already sits on its target */
        private boolean move() {
            boolean done = true;
            for (int i = 0; i < 4; i++) {
                if (this.angles[i] == this.targets[i]) continue;
                done = false;
                if (Math.abs(this.angles[i] - this.targets[i]) <= this.speed[i]) this.angles[i] = this.targets[i];
                else this.angles[i] += this.angles[i] < this.targets[i] ? this.speed[i] : -this.speed[i];
            }
            return done;
        }

        double[] positions(float partial) {
            double[] out = new double[4];
            for (int i = 0; i < 4; i++) out[i] = lerp(this.previous[i], this.angles[i], partial);
            return out;
        }

        private static double lerp(double a, double b, float t) {
            return a + (b - a) * t;
        }
    }
}
