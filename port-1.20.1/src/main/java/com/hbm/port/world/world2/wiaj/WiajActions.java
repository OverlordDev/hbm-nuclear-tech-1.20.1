package com.hbm.port.world.world2.wiaj;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/** The original {@code com.hbm.wiaj.actions} package, merged into one holder class. */
public final class WiajActions {
    private WiajActions() { }

    public interface IJarAction {
        int getDuration();
        void act(WorldInAJar world, JarScene scene);
    }

    public static final class Wait implements IJarAction {
        private final int ticks;
        public Wait(int ticks) { this.ticks = ticks; }
        @Override public int getDuration() { return this.ticks; }
        @Override public void act(WorldInAJar world, JarScene scene) { }
    }

    public static final class SetBlock implements IJarAction {
        private final int x;
        private final int y;
        private final int z;
        private final BlockState state;
        public SetBlock(int x, int y, int z, BlockState state) {
            this.x = x; this.y = y; this.z = z; this.state = state;
        }
        public int x() { return x; }
        public int y() { return y; }
        public int z() { return z; }
        public BlockState state() { return state; }
        @Override public int getDuration() { return 0; }
        @Override public void act(WorldInAJar world, JarScene scene) { world.setBlock(x, y, z, state); }
    }

    public static final class SetTile implements IJarAction {
        private final int x;
        private final int y;
        private final int z;
        private final Object tile;
        public SetTile(int x, int y, int z, Object tile) {
            this.x = x; this.y = y; this.z = z; this.tile = tile;
        }
        @Override public int getDuration() { return 0; }
        @Override public void act(WorldInAJar world, JarScene scene) { world.setTile(x, y, z, tile); }
    }

    public static final class CreateActor implements IJarAction {
        private final int id;
        private final WiajActor actor;
        public CreateActor(int id, WiajActor actor) { this.id = id; this.actor = actor; }
        public int id() { return id; }
        public WiajActor actor() { return actor; }
        @Override public int getDuration() { return 0; }
        @Override public void act(WorldInAJar world, JarScene scene) { scene.script.actors.put(id, actor); }
    }

    public static final class RemoveActor implements IJarAction {
        private final int id;
        public RemoveActor(int id) { this.id = id; }
        @Override public int getDuration() { return 0; }
        @Override public void act(WorldInAJar world, JarScene scene) { scene.script.actors.remove(id); }
    }

    public static final class SetActorData implements IJarAction {
        private final int id;
        private final CompoundTag data;
        public SetActorData(int id, CompoundTag data) { this.id = id; this.data = data; }
        @Override public int getDuration() { return 0; }
        @Override public void act(WorldInAJar world, JarScene scene) {
            WiajActor actor = scene.script.actors.get(id);
            if (actor != null) actor.setActorData(data.copy());
        }
    }

    public static final class UpdateActor implements IJarAction {
        private final int id;
        private final String key;
        private final Object data;
        public UpdateActor(int id, String key, Object data) { this.id = id; this.key = key; this.data = data; }
        @Override public int getDuration() { return 0; }
        @Override public void act(WorldInAJar world, JarScene scene) {
            WiajActor actor = scene.script.actors.get(id);
            if (actor != null) actor.setDataPoint(key, data);
        }
    }

    public static final class SetZoom implements IJarAction {
        private final int time;
        private final double zoom;
        public SetZoom(double zoom, int time) { this.zoom = zoom / (time + 1); this.time = time; }
        @Override public int getDuration() { return this.time; }
        @Override public void act(WorldInAJar world, JarScene scene) {
            if (this.getDuration() == 0) {
                scene.script.lastZoom = scene.script.zoom = this.zoom;
            } else {
                scene.script.zoom += this.zoom;
            }
        }
    }

    public static final class RotateBy implements IJarAction {
        private final int time;
        private final double velYaw;
        private final double velPitch;
        public RotateBy(double yaw, double pitch, int time) {
            this.velYaw = yaw / (time + 1);
            this.velPitch = pitch / (time + 1);
            this.time = time;
        }
        @Override public int getDuration() { return this.time; }
        @Override public void act(WorldInAJar world, JarScene scene) {
            scene.script.rotationPitch += this.velPitch;
            scene.script.rotationYaw += this.velYaw;
        }
    }

    public static final class OffsetBy implements IJarAction {
        private final int time;
        private final double motionX, motionY, motionZ;
        public OffsetBy(double x, double y, double z, int time) {
            this.motionX = x / (time + 1);
            this.motionY = y / (time + 1);
            this.motionZ = z / (time + 1);
            this.time = time;
        }
        @Override public int getDuration() { return this.time; }
        @Override public void act(WorldInAJar world, JarScene scene) {
            scene.script.offsetX += this.motionX;
            scene.script.offsetY += this.motionY;
            scene.script.offsetZ += this.motionZ;
            if (this.time == 0) {
                scene.script.lastOffsetX = scene.script.offsetX;
                scene.script.lastOffsetY = scene.script.offsetY;
                scene.script.lastOffsetZ = scene.script.offsetZ;
            }
        }
    }
}
