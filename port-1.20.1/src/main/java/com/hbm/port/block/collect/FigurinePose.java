package com.hbm.port.block.collect;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.EnumMap;

final class FigurinePose {
    record Angles(int x, int y, int z) {
        void apply(PoseStack pose) {
            if (x != 0) pose.mulPose(Axis.XP.rotationDegrees(x));
            if (y != 0) pose.mulPose(Axis.YP.rotationDegrees(y));
            if (z != 0) pose.mulPose(Axis.ZP.rotationDegrees(z));
        }
    }

    private static final Angles ZERO = new Angles(0, 0, 0);
    private static final EnumMap<CollectType, FigurinePose> POSES = new EnumMap<>(CollectType.class);
    static FigurinePose of(CollectType type) { return POSES.computeIfAbsent(type, FigurinePose::new); }
    Angles leftArm = ZERO, rightArm = ZERO, leftLeg = ZERO, rightLeg = ZERO, head = ZERO;
    int body;

    private FigurinePose(CollectType type) {
        switch (type) {
            case STRENGTH -> {
                leftArm = new Angles(0, 25, 135);
                rightArm = new Angles(0, -45, 135);
                leftLeg = new Angles(0, 0, -5);
                rightLeg = new Angles(0, 0, 5);
                head = new Angles(15, 0, 0);
            }
            case PERCEPTION -> {
                leftArm = new Angles(0, -15, 135);
                rightArm = new Angles(-5, 0, 0);
            }
            case ENDURANCE -> {
                body = 45;
                leftArm = new Angles(0, -25, 30);
                rightArm = new Angles(0, 45, 30);
                head = new Angles(0, -45, 0);
            }
            case CHARISMA -> {
                body = 45;
                rightArm = new Angles(0, -45, 90);
                leftLeg = new Angles(0, 0, -5);
                rightLeg = new Angles(0, 0, 5);
                head = new Angles(-5, -45, 0);
            }
            case INTELLIGENCE -> {
                head = new Angles(0, 30, 0);
                leftArm = new Angles(5, 0, 0);
                rightArm = new Angles(15, 0, 170);
            }
            case AGILITY -> {
                leftArm = new Angles(0, 0, 60);
                rightArm = new Angles(0, 0, -45);
                leftLeg = new Angles(0, 0, -15);
                rightLeg = new Angles(0, 0, 45);
            }
            case LUCK -> {
                leftArm = new Angles(135, 45, 0);
                rightArm = new Angles(-135, -45, 0);
                rightLeg = new Angles(-5, 0, 0);
            }
            case VT -> {
                leftArm = new Angles(0, -45, 60);
                rightArm = new Angles(0, 0, 45);
                leftLeg = new Angles(2, 0, 0);
                rightLeg = new Angles(-2, 0, 0);
            }
            case BLUEHAT -> {
                leftArm = new Angles(0, 90, 60);
            }
            case FRIZZLE -> {
                leftArm = new Angles(0, 15, 45);
                rightArm = new Angles(0, 0, 80);
                leftLeg = new Angles(0, 0, 2);
                rightLeg = new Angles(0, 0, -2);
            }
            case ADAM29 -> {
                rightArm = new Angles(0, 0, 60);
            }
            case PHEO -> {
                leftArm = new Angles(0, 0, 80);
                rightArm = new Angles(0, 0, 45);
            }
            case VAER -> {
                leftArm = new Angles(0, -5, 45);
                rightArm = new Angles(0, 15, 45);
            }
            case PEEP -> {
                leftArm = new Angles(0, 0, 1);
                rightArm = new Angles(0, 0, 1);
            }
            case MELLOW -> {
                leftArm = new Angles(0, 10, 0);
                rightArm = new Angles(0, -10, 0);
                leftLeg = new Angles(3, 5, 2);
                rightLeg = new Angles(-3, -5, 0);
            }
            case ABEL -> {
                leftArm = new Angles(0, 80, 90);
                rightArm = new Angles(0, -80, 90);
            }
            default -> { }
        }
    }
}
