package com.hbm.port.world.world2.wiaj;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Headless port of {@code com.hbm.wiaj.JarScript}: scene list, actors, camera values and the
 * original 50 ms/free-run tick loop. Playback uses the same wall-clock check as the original;
 * tests drive it with {@link #freeRun} = true so one {@link #run()} call is one tick.
 */
public final class JarScript {
    public final WorldInAJar world;
    public final List<JarScene> scenes = new ArrayList<>();
    public final Map<Integer, WiajActor> actors = new HashMap<>();
    public JarScene currentScene;
    public int sceneNumber = 0;

    public double lastRotationYaw = -45D, rotationYaw = -45D;
    public double lastRotationPitch = -30D, rotationPitch = -30D;
    public double lastOffsetX = 0, offsetX = 0;
    public double lastOffsetY = 0, offsetY = 0;
    public double lastOffsetZ = 0, offsetZ = 0;
    public double lastZoom = 1, zoom = 1;

    public float interp = 0F;

    public long lastTick = 0;
    public int ticksElapsed = 0;

    private boolean isPaused = false;
    private long pauseDelta;

    public static int ffwTarget = 0;
    public static boolean freeRun = false;

    public JarScript(WorldInAJar world) {
        this.world = world;
    }

    public JarScript addScene(JarScene scene) {
        if (this.currentScene == null) this.currentScene = scene;
        this.scenes.add(scene);
        return this;
    }

    /** The original {@code run()} with the wall-clock tick gate and interpolation. */
    public void run() {
        if (this.isPaused && !freeRun) return;

        long now = System.currentTimeMillis();
        boolean nextTick = false;
        if (this.lastTick == 0) {
            this.lastTick = now;
            nextTick = true;
        }
        if (this.lastTick + 50 < now || freeRun) {
            this.lastTick = now;
            this.ticksElapsed++;
            nextTick = true;
        }
        if (this.currentScene != null) {
            this.interp = Math.max(0F, Math.min(1F, (float) (now - this.lastTick) / 50F));
        } else {
            this.interp = 0F;
        }

        if (nextTick) {
            this.lastRotationPitch = this.rotationPitch;
            this.lastRotationYaw = this.rotationYaw;
            this.lastOffsetX = this.offsetX;
            this.lastOffsetY = this.offsetY;
            this.lastOffsetZ = this.offsetZ;
            this.lastZoom = this.zoom;

            if (this.currentScene != null) {
                for (WiajActor actor : this.actors.values()) actor.updateActor(this.currentScene);
                tickScene();
            }
        }
    }

    public void tickScene() {
        this.currentScene.tick();
        if (this.currentScene.currentAction == null) {
            this.sceneNumber++;
            if (this.sceneNumber < this.scenes.size()) {
                this.currentScene = this.scenes.get(this.sceneNumber);
                this.currentScene.reset();
            } else {
                this.currentScene = null;
            }
        }
    }

    public void pause() {
        this.isPaused = true;
        this.pauseDelta = System.currentTimeMillis() - this.lastTick;
    }

    public void unpause() {
        this.isPaused = false;
        this.lastTick = System.currentTimeMillis() - this.pauseDelta;
    }

    public boolean isPaused() {
        return this.isPaused;
    }

    public void reset() {
        this.actors.clear();
        this.world.nuke();
        this.currentScene = this.scenes.isEmpty() ? null : this.scenes.get(0);
        this.sceneNumber = 0;
        this.ticksElapsed = 0;
        this.lastTick = 0;
        this.lastOffsetX = this.offsetX = 0D;
        this.lastOffsetY = this.offsetY = 0D;
        this.lastOffsetZ = this.offsetZ = 0D;
        this.lastZoom = this.zoom = 1D;
        this.lastRotationYaw = this.rotationYaw = -45D;
        this.lastRotationPitch = this.rotationPitch = -30D;
        for (JarScene scene : this.scenes) scene.reset();
    }
}
